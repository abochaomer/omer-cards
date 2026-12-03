package com.omer.cards.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.omer.cards.i18n.AppStrings
import com.omer.cards.model.BusinessCard
import com.omer.cards.model.CardTemplate
import com.omer.cards.model.QrColorPalette
import com.omer.cards.model.QrDotStyle
import com.omer.cards.qr.QrEngine
import java.io.File
import java.io.FileOutputStream

private enum class ContactIconKind {
    PHONE,
    EMAIL,
    LINKEDIN,
    WEB
}

private data class ContactChipItem(
    val kind: ContactIconKind,
    val label: String
)

object CardRenderer {

    fun loadAvatarBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } catch (_: Exception) {
            null
        }
    }

    fun renderBusinessCardBitmap(
        card: BusinessCard,
        strings: AppStrings,
        avatarBitmap: Bitmap? = loadAvatarBitmap(card.avatarPath)
    ): Bitmap {
        return when (card.template) {
            CardTemplate.LINKEDIN_CLASSIC -> renderLinkedInClassic(card, strings, avatarBitmap)
            CardTemplate.EXECUTIVE_SPLIT -> renderExecutiveSplit(card, strings, avatarBitmap)
            CardTemplate.CONFERENCE_BADGE -> renderConferenceBadge(card, strings, avatarBitmap)
        }
    }

    private fun renderLinkedInClassic(
        card: BusinessCard,
        strings: AppStrings,
        avatar: Bitmap?
    ): Bitmap {
        val w = 1200
        val h = 760
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val theme = card.theme
        val isRtl = strings.isArabic
        val isPlaceholder = card.isEmptyCard()

        val cardRadius = 48f
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.clipPath(clip)

        // Card background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardBg.toInt() }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // LinkedIn-style top banner
        val bannerH = 206f
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), bannerH,
                theme.bannerStart.toInt(), theme.bannerEnd.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), bannerH, bannerPaint)

        // Decorative subtle glow on banner
        val glowColorInt: Int = (theme.accent.toInt() and 0x00FFFFFF) or 0x40000000
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                if (isRtl) 220f else w - 220f,
                56f,
                340f,
                glowColorInt,
                0x00000000,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), bannerH, glowPaint)

        // Company pill on banner
        val bannerCompany = card.company.ifBlank { if (isPlaceholder) strings.sampleCompany else "" }
        if (bannerCompany.isNotBlank()) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xF2FFFFFF.toInt()
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val displayComp = ellipsizeSingle(bannerCompany, pillTextPaint, 480f)
            val textW = pillTextPaint.measureText(displayComp)
            val padH = 28f
            val pillW = textW + padH * 2
            val pillLeft = if (isRtl) 56f else w - 56f - pillW
            val pillRect = RectF(pillLeft, 48f, pillLeft + pillW, 106f)
            canvas.drawRoundRect(pillRect, 29f, 29f, pillPaint)
            val tx = if (isRtl) pillRect.right - padH else pillRect.left + padH
            pillTextPaint.textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            canvas.drawText(displayComp, tx, 86f, pillTextPaint)
        }

        // Overlapping circular avatar
        val avatarRadius = 90f
        val avatarCx = if (isRtl) w - 148f else 148f
        val avatarCy = bannerH - 12f
        val initials = card.initials(isRtl)
        drawAvatarWithBorder(
            canvas = canvas,
            avatar = avatar,
            initials = initials,
            cx = avatarCx,
            cy = avatarCy,
            radius = avatarRadius,
            borderColor = theme.cardBg.toInt(),
            accentColor = theme.accent.toInt()
        )

        // QR Code Box on the opposite side
        val qrBoxSize = 308f
        val qrBoxLeft = if (isRtl) 56f else w - 56f - qrBoxSize
        val qrBoxTop = bannerH + 46f
        val qrSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.surfaceBg.toInt()
        }
        val qrFrameRect = RectF(qrBoxLeft, qrBoxTop, qrBoxLeft + qrBoxSize, qrBoxTop + qrBoxSize + 56f)
        canvas.drawRoundRect(qrFrameRect, 32f, 32f, qrSurfacePaint)

        val qrStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ((theme.accent.toInt() and 0x00FFFFFF) or 0x38000000)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(qrFrameRect, 32f, 32f, qrStroke)

        val qrBmp = QrEngine.renderQrBitmap(
            content = card.buildQrPayload(),
            sizePx = 560,
            fgColor = theme.qrFg.toInt(),
            bgColor = theme.qrBg.toInt(),
            dotStyle = card.qrDotStyle,
            centerAvatar = if (card.centerBadgeInQr) avatar else null,
            centerInitials = if (card.centerBadgeInQr && avatar == null) initials else null,
            accentColor = theme.accent.toInt()
        )
        val qrInset = 20f
        canvas.drawBitmap(
            qrBmp,
            null,
            RectF(
                qrBoxLeft + qrInset,
                qrBoxTop + qrInset,
                qrBoxLeft + qrBoxSize - qrInset,
                qrBoxTop + qrBoxSize - qrInset
            ),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent.toInt()
            textSize = 21f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            strings.qrCaptionForTarget(card.qrTarget),
            qrFrameRect.centerX(),
            qrBoxTop + qrBoxSize + 34f,
            capPaint
        )

        // Profile text column
        val textStartX = if (isRtl) w - 64f else 64f
        val maxTextW = w - qrBoxSize - 180f
        var curY = avatarCy + avatarRadius + 48f

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (card.fullName.isBlank()) theme.secondaryText.toInt() else theme.primaryText.toInt()
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        val displayName = card.fullName.ifBlank { strings.sampleName }
        canvas.drawText(ellipsizeSingle(displayName, namePaint, maxTextW), textStartX, curY, namePaint)

        val displayJob = card.jobTitle.ifBlank { if (isPlaceholder) strings.sampleJob else "" }
        if (displayJob.isNotBlank()) {
            curY += 44f
            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accent.toInt()
                textSize = 29f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            canvas.drawText(ellipsizeSingle(displayJob, rolePaint, maxTextW), textStartX, curY, rolePaint)
        }

        val subLine = if (isPlaceholder) {
            "${strings.sampleCompany}  •  ${strings.sampleLocation}"
        } else {
            listOf(card.company, card.location).filter { it.isNotBlank() }.joinToString("  •  ")
        }
        if (subLine.isNotBlank()) {
            curY += 36f
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.secondaryText.toInt()
                textSize = 24f
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            canvas.drawText(ellipsizeSingle(subLine, subPaint, maxTextW), textStartX, curY, subPaint)
        }

        if (card.headlineBio.isNotBlank()) {
            curY += 18f
            curY = drawMultiline(
                canvas = canvas,
                text = card.headlineBio,
                x = if (isRtl) textStartX - maxTextW else textStartX,
                y = curY,
                width = maxTextW.toInt(),
                color = theme.secondaryText.toInt(),
                textSize = 22f,
                isRtl = isRtl,
                maxLines = 2
            )
        }

        // Crisp vector-icon contact pills
        val contacts = buildContactItems(card, isPlaceholder)
        drawContactStrip(
            canvas = canvas,
            items = contacts.take(4),
            startX = textStartX,
            startY = curY + 26f,
            maxWidth = maxTextW,
            isRtl = isRtl,
            surfaceColor = theme.surfaceBg.toInt(),
            textColor = if (isPlaceholder) theme.secondaryText.toInt() else theme.primaryText.toInt(),
            accentColor = theme.accent.toInt()
        )

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDark) 0x30FFFFFF else 0x1E0F172A
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), cardRadius, cardRadius, borderPaint)

        return bmp
    }

    private fun renderExecutiveSplit(
        card: BusinessCard,
        strings: AppStrings,
        avatar: Bitmap?
    ): Bitmap {
        val w = 1200
        val h = 700
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val theme = card.theme
        val isRtl = strings.isArabic
        val isPlaceholder = card.isEmptyCard()
        val initials = card.initials(isRtl)

        val radius = 44f
        canvas.clipPath(Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, Path.Direction.CW)
        })

        canvas.drawColor(theme.cardBg.toInt())

        val qrPanelW = 430f
        val panelLeft = if (isRtl) 0f else w - qrPanelW
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                panelLeft, 0f, panelLeft + qrPanelW, h.toFloat(),
                theme.bannerStart.toInt(), theme.bannerEnd.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(panelLeft, 0f, panelLeft + qrPanelW, h.toFloat(), panelPaint)

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accent.toInt() }
        if (isRtl) {
            canvas.drawRect(w - 14f, 0f, w.toFloat(), h.toFloat(), stripePaint)
        } else {
            canvas.drawRect(0f, 0f, 14f, h.toFloat(), stripePaint)
        }

        val qrSize = 308f
        val qrLeft = panelLeft + (qrPanelW - qrSize) / 2f
        val qrTop = 140f
        val qrBmp = QrEngine.renderQrBitmap(
            content = card.buildQrPayload(),
            sizePx = 600,
            fgColor = theme.qrFg.toInt(),
            bgColor = theme.qrBg.toInt(),
            dotStyle = card.qrDotStyle,
            centerAvatar = if (card.centerBadgeInQr) avatar else null,
            centerInitials = if (card.centerBadgeInQr && avatar == null) initials else null,
            accentColor = theme.accent.toInt()
        )
        canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), Paint(Paint.FILTER_BITMAP_FLAG))

        val scanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            strings.qrCaptionForTarget(card.qrTarget),
            panelLeft + qrPanelW / 2f,
            qrTop + qrSize + 52f,
            scanPaint
        )

        val contentPadding = 68f
        val infoStartX = if (isRtl) w - contentPadding else contentPadding
        val maxInfoW = w - qrPanelW - contentPadding * 1.8f

        val avatarR = 66f
        val avatarCx = if (isRtl) infoStartX - avatarR else infoStartX + avatarR
        val avatarCy = 126f
        drawAvatarWithBorder(
            canvas = canvas,
            avatar = avatar,
            initials = initials,
            cx = avatarCx,
            cy = avatarCy,
            radius = avatarR,
            borderColor = theme.surfaceBg.toInt(),
            accentColor = theme.accent.toInt()
        )

        var y = avatarCy + avatarR + 54f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (card.fullName.isBlank()) theme.secondaryText.toInt() else theme.primaryText.toInt()
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }
        canvas.drawText(
            ellipsizeSingle(card.fullName.ifBlank { strings.sampleName }, namePaint, maxInfoW),
            infoStartX,
            y,
            namePaint
        )

        val displayJob = card.jobTitle.ifBlank { if (isPlaceholder) strings.sampleJob else "" }
        if (displayJob.isNotBlank()) {
            y += 42f
            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accent.toInt()
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            canvas.drawText(ellipsizeSingle(displayJob, rolePaint, maxInfoW), infoStartX, y, rolePaint)
        }

        val meta = if (isPlaceholder) {
            "${strings.sampleCompany}  •  ${strings.sampleLocation}"
        } else {
            listOf(card.company, card.location).filter { it.isNotBlank() }.joinToString("  •  ")
        }
        if (meta.isNotBlank()) {
            y += 36f
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.secondaryText.toInt()
                textSize = 23f
                textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            canvas.drawText(ellipsizeSingle(meta, metaPaint, maxInfoW), infoStartX, y, metaPaint)
        }

        val contacts = buildContactItems(card, isPlaceholder)
        drawContactStrip(
            canvas = canvas,
            items = contacts.take(4),
            startX = infoStartX,
            startY = y + 34f,
            maxWidth = maxInfoW,
            isRtl = isRtl,
            surfaceColor = theme.surfaceBg.toInt(),
            textColor = if (isPlaceholder) theme.secondaryText.toInt() else theme.primaryText.toInt(),
            accentColor = theme.accent.toInt()
        )

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDark) 0x30FFFFFF else 0x1E0F172A
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), radius, radius, borderPaint)

        return bmp
    }

    private fun renderConferenceBadge(
        card: BusinessCard,
        strings: AppStrings,
        avatar: Bitmap?
    ): Bitmap {
        val w = 900
        val h = 1320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val theme = card.theme
        val isPlaceholder = card.isEmptyCard()
        val initials = card.initials(strings.isArabic)

        val radius = 52f
        canvas.clipPath(Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, Path.Direction.CW)
        })

        canvas.drawColor(theme.cardBg.toInt())

        val bannerH = 290f
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), bannerH,
                theme.bannerStart.toInt(), theme.bannerEnd.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), bannerH, bannerPaint)

        val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44000000 }
        canvas.drawRoundRect(RectF(w / 2f - 65f, 28f, w / 2f + 65f, 48f), 10f, 10f, slotPaint)

        val avatarR = 104f
        val cx = w / 2f
        val avatarCy = bannerH - 10f
        drawAvatarWithBorder(
            canvas = canvas,
            avatar = avatar,
            initials = initials,
            cx = cx,
            cy = avatarCy,
            radius = avatarR,
            borderColor = theme.cardBg.toInt(),
            accentColor = theme.accent.toInt()
        )

        var y = avatarCy + avatarR + 62f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (card.fullName.isBlank()) theme.secondaryText.toInt() else theme.primaryText.toInt()
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(ellipsizeSingle(card.fullName.ifBlank { strings.sampleName }, namePaint, w - 120f), cx, y, namePaint)

        val displayJob = card.jobTitle.ifBlank { if (isPlaceholder) strings.sampleJob else "" }
        if (displayJob.isNotBlank()) {
            y += 46f
            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accent.toInt()
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsizeSingle(displayJob, rolePaint, w - 120f), cx, y, rolePaint)
        }

        val orgLine = if (isPlaceholder) {
            "${strings.sampleCompany}  •  ${strings.sampleLocation}"
        } else {
            listOf(card.company, card.location).filter { it.isNotBlank() }.joinToString("  •  ")
        }
        if (orgLine.isNotBlank()) {
            y += 38f
            val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.secondaryText.toInt()
                textSize = 25f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsizeSingle(orgLine, orgPaint, w - 120f), cx, y, orgPaint)
        }

        val qrSize = 460f
        val qrTop = y + 48f
        val qrLeft = cx - qrSize / 2f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.surfaceBg.toInt() }
        canvas.drawRoundRect(
            RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 70f),
            38f,
            38f,
            framePaint
        )

        val qrBmp = QrEngine.renderQrBitmap(
            content = card.buildQrPayload(),
            sizePx = 760,
            fgColor = theme.qrFg.toInt(),
            bgColor = theme.qrBg.toInt(),
            dotStyle = card.qrDotStyle,
            centerAvatar = if (card.centerBadgeInQr) avatar else null,
            centerInitials = if (card.centerBadgeInQr && avatar == null) initials else null,
            accentColor = theme.accent.toInt()
        )
        canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), Paint(Paint.FILTER_BITMAP_FLAG))

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accent.toInt()
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(strings.qrCaptionForTarget(card.qrTarget), cx, qrTop + qrSize + 44f, capPaint)

        val footerItems = if (isPlaceholder) {
            "+000 00 000 0000   |   email@domain.com"
        } else {
            listOf(card.phone, card.email, card.website).filter { it.isNotBlank() }.take(2).joinToString("   |   ")
        }
        if (footerItems.isNotBlank()) {
            val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.secondaryText.toInt()
                textSize = 23f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsizeSingle(footerItems, footPaint, w - 100f), cx, h - 48f, footPaint)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDark) 0x30FFFFFF else 0x1E0F172A
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), radius, radius, borderPaint)

        return bmp
    }

    fun renderCustomQrPoster(
        payload: String,
        caption: String,
        dotStyle: QrDotStyle,
        palette: QrColorPalette
    ): Bitmap {
        val w = 1080
        val h = if (caption.isNotBlank()) 1220 else 1080
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val paintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.bg.toInt() }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 56f, 56f, paintBg)

        val qrBmp = QrEngine.renderQrBitmap(
            content = payload,
            sizePx = 920,
            fgColor = palette.fg.toInt(),
            bgColor = palette.bg.toInt(),
            dotStyle = dotStyle,
            accentColor = palette.fg.toInt()
        )
        canvas.drawBitmap(qrBmp, null, RectF(80f, 70f, 1000f, 990f), Paint(Paint.FILTER_BITMAP_FLAG))

        if (caption.isNotBlank()) {
            val txtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.fg.toInt()
                textSize = 46f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(ellipsizeSingle(caption, txtPaint, 920f), w / 2f, 1110f, txtPaint)
        }

        return bmp
    }

    private fun drawAvatarWithBorder(
        canvas: Canvas,
        avatar: Bitmap?,
        initials: String,
        cx: Float,
        cy: Float,
        radius: Float,
        borderColor: Int,
        accentColor: Int
    ) {
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor }
        canvas.drawCircle(cx, cy, radius + 10f, outerBorder)

        if (avatar != null) {
            QrEngine.drawCircularBitmap(canvas, avatar, cx, cy, radius)
        } else {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            canvas.drawCircle(cx, cy, radius, fill)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = radius * 0.78f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = txt.fontMetrics
            canvas.drawText(initials, cx, cy - (fm.ascent + fm.descent) / 2f, txt)
        }

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawCircle(cx, cy, radius + 2f, ring)
    }

    private fun buildContactItems(card: BusinessCard, isPlaceholder: Boolean): List<ContactChipItem> {
        if (isPlaceholder) {
            return listOf(
                ContactChipItem(ContactIconKind.PHONE, "+000 50 000 0000"),
                ContactChipItem(ContactIconKind.EMAIL, "name@company.com"),
                ContactChipItem(ContactIconKind.LINKEDIN, "linkedin.com/in/username")
            )
        }
        val list = mutableListOf<ContactChipItem>()
        if (card.phone.isNotBlank()) list.add(ContactChipItem(ContactIconKind.PHONE, card.phone))
        if (card.email.isNotBlank()) list.add(ContactChipItem(ContactIconKind.EMAIL, card.email))
        if (card.linkedin.isNotBlank()) {
            val shortLi = card.linkedin
                .removePrefix("https://www.linkedin.com/")
                .removePrefix("https://linkedin.com/")
                .trimEnd('/')
            list.add(ContactChipItem(ContactIconKind.LINKEDIN, shortLi))
        }
        if (card.website.isNotBlank()) {
            val shortWeb = card.website.removePrefix("https://").removePrefix("http://").trimEnd('/')
            list.add(ContactChipItem(ContactIconKind.WEB, shortWeb))
        }
        return list
    }

    private fun drawContactStrip(
        canvas: Canvas,
        items: List<ContactChipItem>,
        startX: Float,
        startY: Float,
        maxWidth: Float,
        isRtl: Boolean,
        surfaceColor: Int,
        textColor: Int,
        accentColor: Int
    ) {
        var y = startY
        val pillH = 44f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surfaceColor }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 22f
            textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        }

        items.forEach { item ->
            val cleanVal = ellipsizeSingle(item.label, valPaint, maxWidth - 82f)
            val textW = valPaint.measureText(cleanVal)
            val pillW = (textW + 82f).coerceAtMost(maxWidth)
            val left = if (isRtl) startX - pillW else startX
            val rect = RectF(left, y, left + pillW, y + pillH)
            canvas.drawRoundRect(rect, 14f, 14f, badgePaint)

            val iconCx = if (isRtl) rect.right - 26f else rect.left + 26f
            val iconCy = y + pillH / 2f
            drawCleanContactIcon(canvas, item.kind, iconCx, iconCy, accentColor)

            val valX = if (isRtl) rect.right - 52f else rect.left + 52f
            canvas.drawText(cleanVal, valX, y + 30f, valPaint)

            y += pillH + 10f
        }
    }

    private fun drawCleanContactIcon(
        canvas: Canvas,
        kind: ContactIconKind,
        cx: Float,
        cy: Float,
        color: Int
    ) {
        val tintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = (color and 0x00FFFFFF) or 0x22000000
        }
        canvas.drawCircle(cx, cy, 14f, tintBg)

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (kind) {
            ContactIconKind.PHONE -> {
                canvas.drawRoundRect(RectF(cx - 5.5f, cy - 8.5f, cx + 5.5f, cy + 8.5f), 2.2f, 2.2f, stroke)
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                canvas.drawCircle(cx, cy + 5.5f, 1.3f, dot)
            }
            ContactIconKind.EMAIL -> {
                val r = RectF(cx - 8f, cy - 5.5f, cx + 8f, cy + 5.5f)
                canvas.drawRoundRect(r, 2f, 2f, stroke)
                val flap = Path().apply {
                    moveTo(r.left + 1f, r.top + 1f)
                    lineTo(cx, cy + 1f)
                    lineTo(r.right - 1f, r.top + 1f)
                }
                canvas.drawPath(flap, stroke)
            }
            ContactIconKind.LINKEDIN -> {
                val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    textSize = 15.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val fm = txt.fontMetrics
                canvas.drawText("in", cx, cy - (fm.ascent + fm.descent) / 2f, txt)
            }
            ContactIconKind.WEB -> {
                canvas.drawCircle(cx, cy, 7.8f, stroke)
                canvas.drawOval(RectF(cx - 3.8f, cy - 7.8f, cx + 3.8f, cy + 7.8f), stroke)
                canvas.drawLine(cx - 7.5f, cy, cx + 7.5f, cy, stroke)
            }
        }
    }

    private fun drawMultiline(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        color: Int,
        textSize: Float,
        isRtl: Boolean,
        maxLines: Int
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
        }
        val align = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, width.coerceAtLeast(100))
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    private fun ellipsizeSingle(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}

object ExportHelper {

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filePrefix: String = "BusinessCard"): Boolean {
        return try {
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/BusinessCards")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "card_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
        }
    }

    fun shareVcf(context: Context, card: BusinessCard, chooserTitle: String) {
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeFile = card.fullName.ifBlank { "contact" }.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            val vcfFile = File(exportDir, "$safeFile.vcf")
            vcfFile.writeText(card.buildVCardPayload(), Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", vcfFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/x-vcard"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: Exception) {
        }
    }
}
