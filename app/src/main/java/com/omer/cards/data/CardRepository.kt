package com.omer.cards.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import com.omer.cards.model.AppUiTheme
import com.omer.cards.model.BusinessCard
import com.omer.cards.model.CardQrTarget
import com.omer.cards.model.CardTemplate
import com.omer.cards.model.CardThemePreset
import com.omer.cards.model.QrColorPalette
import com.omer.cards.model.QrDotStyle
import com.omer.cards.model.QrKind
import com.omer.cards.model.SavedQrItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

class CardRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("business_card_maker_v2", Context.MODE_PRIVATE)

    fun getLanguage(): String = prefs.getString("lang", "ar") ?: "ar"

    fun setLanguage(lang: String) {
        prefs.edit().putString("lang", lang).apply()
    }

    fun getAppTheme(): AppUiTheme {
        val raw = prefs.getString("ui_theme", AppUiTheme.LIGHT.name) ?: AppUiTheme.LIGHT.name
        return runCatching { AppUiTheme.valueOf(raw) }.getOrDefault(AppUiTheme.LIGHT)
    }

    fun setAppTheme(theme: AppUiTheme) {
        prefs.edit().putString("ui_theme", theme.name).apply()
    }

    fun loadCards(): List<BusinessCard> {
        val raw = prefs.getString("cards_json", null)
        if (raw.isNullOrBlank()) {
            val starter = emptyStarterCard()
            saveCards(listOf(starter))
            return listOf(starter)
        }
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<BusinessCard>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    BusinessCard(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        cardTitle = o.optString("cardTitle", ""),
                        fullName = o.optString("fullName", ""),
                        jobTitle = o.optString("jobTitle", ""),
                        company = o.optString("company", ""),
                        headlineBio = o.optString("headlineBio", ""),
                        location = o.optString("location", ""),
                        phone = o.optString("phone", ""),
                        whatsapp = o.optString("whatsapp", ""),
                        email = o.optString("email", ""),
                        linkedin = o.optString("linkedin", ""),
                        website = o.optString("website", ""),
                        avatarPath = o.optString("avatarPath", "").ifBlank { null },
                        template = runCatching { CardTemplate.valueOf(o.optString("template")) }
                            .getOrDefault(CardTemplate.LINKEDIN_CLASSIC),
                        theme = runCatching { CardThemePreset.valueOf(o.optString("theme")) }
                            .getOrDefault(CardThemePreset.LINKEDIN_LIGHT),
                        qrDotStyle = runCatching { QrDotStyle.valueOf(o.optString("qrDotStyle")) }
                            .getOrDefault(QrDotStyle.ROUNDED),
                        qrTarget = runCatching { CardQrTarget.valueOf(o.optString("qrTarget")) }
                            .getOrDefault(CardQrTarget.VCARD),
                        centerBadgeInQr = o.optBoolean("centerBadgeInQr", true)
                    )
                )
            }
            if (list.isEmpty()) listOf(emptyStarterCard()) else list
        } catch (_: Exception) {
            listOf(emptyStarterCard())
        }
    }

    fun saveCards(cards: List<BusinessCard>) {
        val arr = JSONArray()
        cards.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("cardTitle", c.cardTitle)
                    put("fullName", c.fullName)
                    put("jobTitle", c.jobTitle)
                    put("company", c.company)
                    put("headlineBio", c.headlineBio)
                    put("location", c.location)
                    put("phone", c.phone)
                    put("whatsapp", c.whatsapp)
                    put("email", c.email)
                    put("linkedin", c.linkedin)
                    put("website", c.website)
                    put("avatarPath", c.avatarPath ?: "")
                    put("template", c.template.name)
                    put("theme", c.theme.name)
                    put("qrDotStyle", c.qrDotStyle.name)
                    put("qrTarget", c.qrTarget.name)
                    put("centerBadgeInQr", c.centerBadgeInQr)
                }
            )
        }
        prefs.edit().putString("cards_json", arr.toString()).apply()
    }

    fun copyPickedAvatar(uri: Uri, cardId: String): String? {
        return try {
            // 1. Read EXIF orientation from input stream (and fallback to MediaStore orientation column)
            val exifOrientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_UNDEFINED

            val mediaStoreDegrees = if (
                exifOrientation == ExifInterface.ORIENTATION_UNDEFINED ||
                exifOrientation == ExifInterface.ORIENTATION_NORMAL
            ) {
                queryMediaStoreRotation(uri)
            } else 0

            // 2. Decode bounds safely
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > 1280 || boundsOpts.outHeight / sampleSize > 1280) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            // 3. Apply EXIF rotation / flip matrix so portrait selfies & camera shots are always upright
            val oriented = applyOrientation(rawBitmap, exifOrientation, mediaStoreDegrees)

            // 4. Scale cleanly to 640px max dimension
            val maxDim = 640
            val ratio = min(maxDim.toFloat() / oriented.width, maxDim.toFloat() / oriented.height).coerceAtMost(1f)
            val scaled = Bitmap.createScaledBitmap(
                oriented,
                (oriented.width * ratio).toInt().coerceAtLeast(1),
                (oriented.height * ratio).toInt().coerceAtLeast(1),
                true
            )

            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(dir, "avatar_${cardId}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun rotateAvatar90(currentPath: String?, cardId: String): String? {
        if (currentPath.isNullOrBlank()) return null
        return try {
            val src = BitmapFactory.decodeFile(currentPath) ?: return null
            val matrix = Matrix().apply { postRotate(90f) }
            val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(dir, "avatar_${cardId}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                rotated.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            runCatching { File(currentPath).delete() }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun queryMediaStoreRotation(uri: Uri): Int {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.ImageColumns.ORIENTATION),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun applyOrientation(src: Bitmap, exifOrientation: Int, fallbackDegrees: Int): Bitmap {
        val matrix = Matrix()
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> {
                if (fallbackDegrees != 0) {
                    matrix.postRotate(fallbackDegrees.toFloat())
                } else {
                    return src
                }
            }
        }
        return runCatching {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        }.getOrDefault(src)
    }

    fun loadQrHistory(): List<SavedQrItem> {
        val raw = prefs.getString("qr_history_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SavedQrItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    SavedQrItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        kind = runCatching { QrKind.valueOf(o.optString("kind")) }.getOrDefault(QrKind.URL),
                        label = o.optString("label", ""),
                        payload = o.optString("payload", ""),
                        dotStyle = runCatching { QrDotStyle.valueOf(o.optString("dotStyle")) }.getOrDefault(QrDotStyle.ROUNDED),
                        palette = runCatching { QrColorPalette.valueOf(o.optString("palette")) }.getOrDefault(QrColorPalette.CLASSIC_BLACK),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveQrHistory(items: List<SavedQrItem>) {
        val arr = JSONArray()
        items.take(30).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("kind", item.kind.name)
                    put("label", item.label)
                    put("payload", item.payload)
                    put("dotStyle", item.dotStyle.name)
                    put("palette", item.palette.name)
                    put("createdAt", item.createdAt)
                }
            )
        }
        prefs.edit().putString("qr_history_json", arr.toString()).apply()
    }

    private fun emptyStarterCard(): BusinessCard {
        return BusinessCard(
            id = UUID.randomUUID().toString(),
            template = CardTemplate.LINKEDIN_CLASSIC,
            theme = CardThemePreset.LINKEDIN_LIGHT,
            qrDotStyle = QrDotStyle.ROUNDED,
            qrTarget = CardQrTarget.VCARD,
            centerBadgeInQr = true
        )
    }
}
