package com.omer.cards.qr

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import com.omer.cards.model.QrDotStyle
import kotlin.math.min

object QrEngine {

    fun renderQrBitmap(
        content: String,
        sizePx: Int = 900,
        fgColor: Int = 0xFF0F172A.toInt(),
        bgColor: Int = 0xFFFFFFFF.toInt(),
        dotStyle: QrDotStyle = QrDotStyle.ROUNDED,
        centerAvatar: Bitmap? = null,
        centerInitials: String? = null,
        accentColor: Int = fgColor
    ): Bitmap {
        val safeContent = content.ifBlank { "https://example.com" }
        var allowCenterBadge = centerAvatar != null || !centerInitials.isNullOrBlank()
        val preferredLevel = if (allowCenterBadge) ErrorCorrectionLevel.Q else ErrorCorrectionLevel.M
        val qrCode = try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to preferredLevel
            )
            Encoder.encode(safeContent, preferredLevel, hints)
        } catch (_: Exception) {
            allowCenterBadge = false
            val fallbackHints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L
            )
            runCatching {
                Encoder.encode(safeContent.take(1800), ErrorCorrectionLevel.L, fallbackHints)
            }.getOrElse {
                Encoder.encode("https://example.com", ErrorCorrectionLevel.M, fallbackHints)
            }
        }
        val matrix = qrCode.matrix
        val mSize = matrix.width

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val outerRadius = sizePx * 0.06f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), outerRadius, outerRadius, bgPaint)

        val quietModules = 2.2f
        val cell = sizePx / (mSize + quietModules * 2f)
        val offset = quietModules * cell

        val hasCenterBadge = allowCenterBadge
        val centerMin = (mSize * 0.38f).toInt()
        val centerMax = (mSize * 0.62f).toInt()

        fun isFinderArea(x: Int, y: Int): Boolean {
            val topLeft = x < 7 && y < 7
            val topRight = x >= mSize - 7 && y < 7
            val bottomLeft = x < 7 && y >= mSize - 7
            return topLeft || topRight || bottomLeft
        }

        fun isCenterReserved(x: Int, y: Int): Boolean {
            if (!hasCenterBadge) return false
            return x in centerMin..centerMax && y in centerMin..centerMax
        }

        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            style = Paint.Style.FILL
        }

        // Draw data modules
        for (y in 0 until mSize) {
            for (x in 0 until mSize) {
                if (matrix.get(x, y).toInt() != 1) continue
                if (isFinderArea(x, y) || isCenterReserved(x, y)) continue

                val left = offset + x * cell
                val top = offset + y * cell
                when (dotStyle) {
                    QrDotStyle.CLASSIC -> {
                        canvas.drawRect(left, top, left + cell + 0.4f, top + cell + 0.4f, fgPaint)
                    }
                    QrDotStyle.ROUNDED -> {
                        val inset = cell * 0.07f
                        val r = cell * 0.34f
                        canvas.drawRoundRect(
                            RectF(left + inset, top + inset, left + cell - inset, top + cell - inset),
                            r,
                            r,
                            fgPaint
                        )
                    }
                    QrDotStyle.DOTS -> {
                        val cx = left + cell * 0.5f
                        val cy = top + cell * 0.5f
                        canvas.drawCircle(cx, cy, cell * 0.42f, fgPaint)
                    }
                }
            }
        }

        // Draw custom styled 7x7 finder patterns
        fun drawFinder(startX: Int, startY: Int) {
            val left = offset + startX * cell
            val top = offset + startY * cell
            val full = 7f * cell
            val cornerOuter = when (dotStyle) {
                QrDotStyle.CLASSIC -> 0f
                QrDotStyle.ROUNDED -> cell * 1.6f
                QrDotStyle.DOTS -> full * 0.5f
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                style = Paint.Style.STROKE
                strokeWidth = cell
            }
            val halfStroke = cell * 0.5f
            canvas.drawRoundRect(
                RectF(left + halfStroke, top + halfStroke, left + full - halfStroke, top + full - halfStroke),
                cornerOuter,
                cornerOuter,
                strokePaint
            )

            val innerLeft = left + 2f * cell
            val innerTop = top + 2f * cell
            val innerSize = 3f * cell
            val cornerInner = when (dotStyle) {
                QrDotStyle.CLASSIC -> 0f
                QrDotStyle.ROUNDED -> cell * 0.85f
                QrDotStyle.DOTS -> innerSize * 0.5f
            }
            val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(
                RectF(innerLeft, innerTop, innerLeft + innerSize, innerTop + innerSize),
                cornerInner,
                cornerInner,
                eyePaint
            )
        }

        drawFinder(0, 0)
        drawFinder(mSize - 7, 0)
        drawFinder(0, mSize - 7)

        // Draw center avatar or initials badge
        if (hasCenterBadge) {
            val cx = sizePx * 0.5f
            val cy = sizePx * 0.5f
            val badgeRadius = sizePx * 0.115f

            // Quiet ring in QR background color
            canvas.drawCircle(cx, cy, badgeRadius + cell * 0.75f, bgPaint)

            if (centerAvatar != null) {
                drawCircularBitmap(canvas, centerAvatar, cx, cy, badgeRadius)
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.01f
                }
                canvas.drawCircle(cx, cy, badgeRadius, ringPaint)
            } else if (!centerInitials.isNullOrBlank()) {
                val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, badgeRadius, badgeFill)

                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = badgeRadius * 0.95f
                }
                val fm = txtPaint.fontMetrics
                val baseline = cy - (fm.ascent + fm.descent) / 2f
                canvas.drawText(centerInitials.take(2), cx, baseline, txtPaint)
            }
        }

        return bmp
    }

    fun drawCircularBitmap(canvas: Canvas, src: Bitmap, cx: Float, cy: Float, radius: Float) {
        val diameter = radius * 2f
        val scale = maxOf(diameter / src.width.toFloat(), diameter / src.height.toFloat())
        val shaderMatrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(cx - (src.width * scale) / 2f, cy - (src.height * scale) / 2f)
        }
        val shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(shaderMatrix)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
        }
        val clipPath = Path().apply {
            addCircle(cx, cy, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawCircle(cx, cy, radius, paint)
        canvas.restore()
    }

    private fun buildReader(): MultiFormatReader {
        val formats = listOf(
            BarcodeFormat.QR_CODE,
            BarcodeFormat.AZTEC,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.PDF_417,
            BarcodeFormat.EAN_13,
            BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A,
            BarcodeFormat.CODE_128,
            BarcodeFormat.CODE_39
        )
        return MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to formats,
                    DecodeHintType.CHARACTER_SET to "UTF-8",
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    fun decodeFromBitmap(bitmap: Bitmap): String? {
        return try {
            val maxDim = 1200
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = min(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val w = scaled.width
            val h = scaled.height
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val binary = BinaryBitmap(HybridBinarizer(source))
            buildReader().decodeWithState(binary).text
        } catch (_: Exception) {
            null
        }
    }

    fun decodeFromYuv(yuvBytes: ByteArray, width: Int, height: Int): String? {
        return try {
            val source = PlanarYUVLuminanceSource(
                yuvBytes,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            val binary = BinaryBitmap(HybridBinarizer(source))
            buildReader().decodeWithState(binary).text
        } catch (_: Exception) {
            null
        }
    }
}
