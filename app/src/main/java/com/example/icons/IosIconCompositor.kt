package com.example.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates crisp Classic Colorful iOS 18 full rounded-square bitmaps on a background thread.
 * Handles both curated core app glyphs and universal auto-framing for every third-party app.
 */
object IosIconCompositor {

    private enum class CoreGlyph(val topColor: Int, val bottomColor: Int) {
        PHONE(0xFF4CD964.toInt(), 0xFF1DB954.toInt()),
        MESSAGES(0xFF5EE875.toInt(), 0xFF28CD41.toInt()),
        CAMERA(0xFFE5E5EA.toInt(), 0xFF8E8E93.toInt()),
        PHOTOS(0xFFFFFBF2.toInt(), 0xFFF2F2F7.toInt()),
        BROWSER(0xFF5AC8FA.toInt(), 0xFF007AFF.toInt()),
        MAIL(0xFF3FA9F5.toInt(), 0xFF0061FF.toInt()),
        SETTINGS(0xFFAEAEB2.toInt(), 0xFF636366.toInt()),
        CLOCK(0xFF2C2C2E.toInt(), 0xFF0B0B0D.toInt()),
        CALENDAR(0xFFFFFFFF.toInt(), 0xFFF2F2F7.toInt()),
        CALCULATOR(0xFF2C2C2E.toInt(), 0xFF111113.toInt()),
        MAPS(0xFF5AC8FA.toInt(), 0xFF34C759.toInt()),
        MUSIC(0xFFFF5E7E.toInt(), 0xFFFA233B.toInt()),
        NOTES(0xFFFFDE59.toInt(), 0xFFF5B700.toInt()),
        FILES(0xFF5AC8FA.toInt(), 0xFF0A84FF.toInt()),
        CONTACTS(0xFFBEBEC2.toInt(), 0xFF8E8E93.toInt()),
        WEATHER(0xFF39A0FF.toInt(), 0xFF005BEA.toInt()),
        STORE(0xFF47B0FF.toInt(), 0xFF007AFF.toInt()),
        VIDEO(0xFFFF453A.toInt(), 0xFFD70015.toInt()),
        RECORDER(0xFF2C2C2E.toInt(), 0xFF000000.toInt()),
        DOWNLOADS(0xFF64D2FF.toInt(), 0xFF0A84FF.toInt()),
        WALLET(0xFF2C2C2E.toInt(), 0xFF141416.toInt()),
        COMPASS(0xFF2C2C2E.toInt(), 0xFF0C0C0E.toInt()),
        CONTROL_SETTINGS(0xFF505C73.toInt(), 0xFF1E232E.toInt())
    }

    fun renderControlSettingsIcon(sizePx: Int, withGloss: Boolean): Bitmap =
        renderCoreGlyph(CoreGlyph.CONTROL_SETTINGS, sizePx, withGloss)

    fun matchCoreIcon(packageName: String, label: String, sizePx: Int, withGloss: Boolean): Bitmap? {
        val key = "$packageName $label".lowercase(Locale.ROOT)
        val glyph = when {
            packageName == "abrar.builtin" && matchesAny(key, "control") -> CoreGlyph.CONTROL_SETTINGS
            matchesAny(key, "dialer", "telecom", "phone", "call") && !matchesAny(key, "headphone", "microphone") -> CoreGlyph.PHONE
            matchesAny(key, "messaging", "messages", "sms", "mms") -> CoreGlyph.MESSAGES
            matchesAny(key, "camera", "opencamera") -> CoreGlyph.CAMERA
            matchesAny(key, "gallery", "photos", "pictures") -> CoreGlyph.PHOTOS
            matchesAny(key, "chrome", "browser", "firefox", "edge", "brave", "opera", "safari") -> CoreGlyph.BROWSER
            matchesAny(key, "gmail", "email", "mail", "outlook") -> CoreGlyph.MAIL
            matchesAny(key, "settings", "preferences") -> CoreGlyph.SETTINGS
            matchesAny(key, "deskclock", "alarm", "clock") -> CoreGlyph.CLOCK
            matchesAny(key, "calendar") -> CoreGlyph.CALENDAR
            matchesAny(key, "calculator", "calc") -> CoreGlyph.CALCULATOR
            matchesAny(key, "maps", "navigation", "waze") -> CoreGlyph.MAPS
            matchesAny(key, "music", "spotify", "ytmusic", "audio player") -> CoreGlyph.MUSIC
            matchesAny(key, "notes", "keep", "notepad", "memo") -> CoreGlyph.NOTES
            matchesAny(key, "documentsui", "files", "file manager", "explorer") -> CoreGlyph.FILES
            matchesAny(key, "contacts", "people") -> CoreGlyph.CONTACTS
            matchesAny(key, "weather") -> CoreGlyph.WEATHER
            matchesAny(key, "vending", "play store", "app store") -> CoreGlyph.STORE
            matchesAny(key, "youtube", "video", "movies", "vlc", "netflix") -> CoreGlyph.VIDEO
            matchesAny(key, "recorder", "voice memo") -> CoreGlyph.RECORDER
            matchesAny(key, "download") -> CoreGlyph.DOWNLOADS
            matchesAny(key, "wallet", "pay") -> CoreGlyph.WALLET
            matchesAny(key, "compass") -> CoreGlyph.COMPASS
            else -> return null
        }
        return renderCoreGlyph(glyph, sizePx, withGloss)
    }

    fun renderPreviewTiles(sizePx: Int = 128, withGloss: Boolean = true): List<Bitmap> = listOf(
        renderCoreGlyph(CoreGlyph.PHONE, sizePx, withGloss),
        renderCoreGlyph(CoreGlyph.MESSAGES, sizePx, withGloss),
        renderCoreGlyph(CoreGlyph.BROWSER, sizePx, withGloss),
        renderCoreGlyph(CoreGlyph.MUSIC, sizePx, withGloss),
        renderCoreGlyph(CoreGlyph.CAMERA, sizePx, withGloss)
    )

    /**
     * Universally frames any Android drawable into a crisp full-bleed square canvas
     * so when masked by Abrar's SquircleShape, every single app becomes a uniform
     * iOS 18 rounded-square icon with zero circular cutouts or awkward gaps.
     */
    fun autoFrameDrawable(drawable: Drawable, sizePx: Int, withGloss: Boolean): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            // Render adaptive layers zoomed slightly so foreground fills cleanly without shrinking
            val inset = (-sizePx * 0.16f).toInt()
            drawable.background?.let { bg ->
                bg.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                bg.draw(canvas)
            } ?: run {
                canvas.drawColor(0xFF1C1C1E.toInt())
            }
            drawable.foreground?.let { fg ->
                fg.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                fg.draw(canvas)
            }
        } else {
            val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val rawCanvas = Canvas(raw)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(rawCanvas)

            val hasTransparency = hasSignificantTransparency(raw)
            if (hasTransparency) {
                val (topCol, bottomCol) = sampleGradientBackdrop(raw)
                drawVerticalGradient(canvas, sizePx, topCol, bottomCol)
                val pad = (sizePx * 0.14f).toInt()
                val dst = RectF(pad.toFloat(), pad.toFloat(), (sizePx - pad).toFloat(), (sizePx - pad).toFloat())
                canvas.drawBitmap(raw, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } else {
                canvas.drawBitmap(raw, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
            raw.recycle()
        }

        if (withGloss) drawIosGlossOverlay(canvas, sizePx)
        return out
    }

    fun applyGlossIfNeeded(bitmap: Bitmap, sizePx: Int, withGloss: Boolean): Bitmap {
        val scaled = if (bitmap.width != sizePx || bitmap.height != sizePx) {
            Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, true)
        }
        if (withGloss) {
            val canvas = Canvas(scaled)
            drawIosGlossOverlay(canvas, sizePx)
        }
        return scaled
    }

    private fun renderCoreGlyph(glyph: CoreGlyph, sizePx: Int, withGloss: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        drawVerticalGradient(c, sizePx, glyph.topColor, glyph.bottomColor)

        val s = sizePx.toFloat()
        val cx = s / 2f
        val cy = s / 2f
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (glyph) {
            CoreGlyph.PHONE -> {
                val p = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.13f
                }
                val arc = RectF(s * 0.25f, s * 0.24f, s * 0.78f, s * 0.78f)
                c.save()
                c.rotate(-42f, cx, cy)
                c.drawArc(arc, 145f, 115f, false, p)
                c.restore()
                c.drawCircle(s * 0.34f, s * 0.31f, s * 0.085f, white)
                c.drawCircle(s * 0.68f, s * 0.67f, s * 0.085f, white)
            }
            CoreGlyph.MESSAGES -> {
                c.drawOval(RectF(s * 0.17f, s * 0.20f, s * 0.83f, s * 0.74f), white)
                val tail = Path().apply {
                    moveTo(s * 0.34f, s * 0.66f)
                    lineTo(s * 0.24f, s * 0.81f)
                    lineTo(s * 0.48f, s * 0.70f)
                    close()
                }
                c.drawPath(tail, white)
            }
            CoreGlyph.CAMERA -> {
                val body = Paint(white).apply { color = 0xFF2C2C2E.toInt() }
                c.drawRoundRect(RectF(s * 0.16f, s * 0.31f, s * 0.84f, s * 0.75f), s * 0.09f, s * 0.09f, body)
                c.drawRoundRect(RectF(s * 0.36f, s * 0.22f, s * 0.64f, s * 0.36f), s * 0.05f, s * 0.05f, body)
                c.drawCircle(cx, s * 0.53f, s * 0.17f, white)
                val lens = Paint(white).apply { color = 0xFF1C1C1E.toInt() }
                c.drawCircle(cx, s * 0.53f, s * 0.115f, lens)
                val dot = Paint(white).apply { color = 0xFF0A84FF.toInt() }
                c.drawCircle(s * 0.46f, s * 0.49f, s * 0.032f, dot)
                val flash = Paint(white).apply { color = 0xFFFFD60A.toInt() }
                c.drawCircle(s * 0.74f, s * 0.40f, s * 0.03f, flash)
            }
            CoreGlyph.PHOTOS -> {
                val petalColors = intArrayOf(
                    0xFFFF9F0A.toInt(), 0xFFFF3B30.toInt(), 0xFFAF52DE.toInt(), 0xFF5856D6.toInt(),
                    0xFF007AFF.toInt(), 0xFF32ADE6.toInt(), 0xFF34C759.toInt(), 0xFFFFD60A.toInt()
                )
                for (i in 0 until 8) {
                    c.save()
                    c.rotate(i * 45f, cx, cy)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = (petalColors[i] and 0x00FFFFFF) or 0xCC000000.toInt()
                    }
                    c.drawOval(RectF(cx - s * 0.085f, s * 0.16f, cx + s * 0.085f, cy - s * 0.02f), p)
                    c.restore()
                }
            }
            CoreGlyph.BROWSER -> {
                val ring = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.06f
                    color = 0xE6FFFFFF.toInt()
                }
                c.drawCircle(cx, cy, s * 0.34f, ring)
                c.save()
                c.rotate(38f, cx, cy)
                val north = Path().apply {
                    moveTo(cx, s * 0.21f)
                    lineTo(cx - s * 0.075f, cy)
                    lineTo(cx + s * 0.075f, cy)
                    close()
                }
                val south = Path().apply {
                    moveTo(cx, s * 0.79f)
                    lineTo(cx - s * 0.075f, cy)
                    lineTo(cx + s * 0.075f, cy)
                    close()
                }
                val red = Paint(white).apply { color = 0xFFFF3B30.toInt() }
                c.drawPath(north, red)
                c.drawPath(south, white)
                c.restore()
            }
            CoreGlyph.MAIL -> {
                c.drawRoundRect(RectF(s * 0.17f, s * 0.28f, s * 0.83f, s * 0.72f), s * 0.06f, s * 0.06f, white)
                val fold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF0A84FF.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.045f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val flap = Path().apply {
                    moveTo(s * 0.20f, s * 0.32f)
                    lineTo(cx, s * 0.54f)
                    lineTo(s * 0.80f, s * 0.32f)
                }
                c.drawPath(flap, fold)
            }
            CoreGlyph.SETTINGS -> {
                val outer = Paint(white).apply {
                    color = 0xFFE5E5EA.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.11f
                }
                c.drawCircle(cx, cy, s * 0.25f, outer)
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    val tx = cx + cos(rad).toFloat() * s * 0.32f
                    val ty = cy + sin(rad).toFloat() * s * 0.32f
                    c.drawCircle(tx, ty, s * 0.06f, Paint(white).apply { color = 0xFFE5E5EA.toInt() })
                }
                c.drawCircle(cx, cy, s * 0.12f, Paint(white).apply { color = 0xFF3A3A3C.toInt() })
            }
            CoreGlyph.CLOCK -> {
                c.drawCircle(cx, cy, s * 0.37f, white)
                val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF1C1C1E.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.05f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(cx, cy, cx, s * 0.27f, hand)
                c.drawLine(cx, cy, s * 0.68f, s * 0.56f, hand)
                val sec = Paint(hand).apply { color = 0xFFFF9F0A.toInt(); strokeWidth = s * 0.028f }
                c.drawLine(cx, cy, s * 0.32f, s * 0.64f, sec)
                c.drawCircle(cx, cy, s * 0.045f, Paint(sec).apply { style = Paint.Style.FILL })
            }
            CoreGlyph.CALENDAR -> {
                val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(Date()).uppercase(Locale.ROOT)
                val dayNum = SimpleDateFormat("d", Locale.getDefault()).format(Date())
                val redText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFF3B30.toInt()
                    textSize = s * 0.16f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                val numText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF1C1C1E.toInt()
                    textSize = s * 0.44f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText(dayName, cx, s * 0.33f, redText)
                c.drawText(dayNum, cx, s * 0.74f, numText)
            }
            CoreGlyph.CALCULATOR -> {
                val darkBtn = Paint(white).apply { color = 0xFF48484A.toInt() }
                val lightBtn = Paint(white).apply { color = 0xFFD1D1D6.toInt() }
                val orangeBtn = Paint(white).apply { color = 0xFFFF9F0A.toInt() }
                c.drawRoundRect(RectF(s * 0.20f, s * 0.18f, s * 0.80f, s * 0.36f), s * 0.05f, s * 0.05f, darkBtn)
                c.drawCircle(s * 0.30f, s * 0.50f, s * 0.09f, lightBtn)
                c.drawCircle(s * 0.50f, s * 0.50f, s * 0.09f, lightBtn)
                c.drawCircle(s * 0.70f, s * 0.50f, s * 0.09f, orangeBtn)
                c.drawRoundRect(RectF(s * 0.21f, s * 0.65f, s * 0.59f, s * 0.81f), s * 0.09f, s * 0.09f, darkBtn)
                c.drawCircle(s * 0.70f, s * 0.73f, s * 0.09f, orangeBtn)
            }
            CoreGlyph.MAPS -> {
                val road = Paint(white).apply { color = 0xFFFFD60A.toInt() }
                c.drawRect(s * 0.44f, 0f, s * 0.56f, s, road)
                c.drawRect(0f, s * 0.50f, s, s * 0.62f, white)
                val pin = Paint(white).apply { color = 0xFFFF3B30.toInt() }
                c.drawCircle(s * 0.50f, s * 0.38f, s * 0.14f, pin)
                c.drawCircle(s * 0.50f, s * 0.38f, s * 0.06f, white)
            }
            CoreGlyph.MUSIC -> {
                val stem = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.07f
                }
                c.drawLine(s * 0.41f, s * 0.68f, s * 0.41f, s * 0.28f, stem)
                c.drawLine(s * 0.70f, s * 0.62f, s * 0.70f, s * 0.22f, stem)
                c.drawLine(s * 0.39f, s * 0.28f, s * 0.72f, s * 0.22f, Paint(stem).apply { strokeWidth = s * 0.09f })
                c.drawOval(RectF(s * 0.25f, s * 0.60f, s * 0.45f, s * 0.76f), white)
                c.drawOval(RectF(s * 0.54f, s * 0.54f, s * 0.74f, s * 0.70f), white)
            }
            CoreGlyph.NOTES -> {
                c.drawRect(0f, s * 0.28f, s, s, white)
                val line = Paint(white).apply { color = 0xFFD1D1D6.toInt(); strokeWidth = s * 0.025f }
                c.drawLine(s * 0.14f, s * 0.47f, s * 0.86f, s * 0.47f, line)
                c.drawLine(s * 0.14f, s * 0.64f, s * 0.86f, s * 0.64f, line)
                c.drawLine(s * 0.14f, s * 0.81f, s * 0.86f, s * 0.81f, line)
            }
            CoreGlyph.FILES -> {
                val folder = Path().apply {
                    moveTo(s * 0.18f, s * 0.32f)
                    lineTo(s * 0.42f, s * 0.32f)
                    lineTo(s * 0.48f, s * 0.38f)
                    lineTo(s * 0.82f, s * 0.38f)
                    lineTo(s * 0.82f, s * 0.74f)
                    lineTo(s * 0.18f, s * 0.74f)
                    close()
                }
                c.drawPath(folder, white)
            }
            CoreGlyph.CONTACTS -> {
                c.drawCircle(cx, s * 0.37f, s * 0.14f, white)
                c.drawArc(RectF(s * 0.24f, s * 0.53f, s * 0.76f, s * 0.94f), 180f, 180f, true, white)
            }
            CoreGlyph.WEATHER -> {
                val sun = Paint(white).apply { color = 0xFFFFD60A.toInt() }
                c.drawCircle(s * 0.61f, s * 0.39f, s * 0.16f, sun)
                c.drawOval(RectF(s * 0.20f, s * 0.46f, s * 0.64f, s * 0.74f), white)
                c.drawOval(RectF(s * 0.34f, s * 0.38f, s * 0.76f, s * 0.74f), white)
                c.drawRect(s * 0.30f, s * 0.58f, s * 0.66f, s * 0.74f, white)
            }
            CoreGlyph.STORE -> {
                val stroke = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.085f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(cx, s * 0.22f, s * 0.27f, s * 0.72f, stroke)
                c.drawLine(cx, s * 0.22f, s * 0.73f, s * 0.72f, stroke)
                c.drawLine(s * 0.23f, s * 0.60f, s * 0.77f, s * 0.60f, stroke)
            }
            CoreGlyph.VIDEO -> {
                c.drawRoundRect(RectF(s * 0.16f, s * 0.28f, s * 0.84f, s * 0.72f), s * 0.12f, s * 0.12f, white)
                val play = Path().apply {
                    moveTo(s * 0.44f, s * 0.39f)
                    lineTo(s * 0.64f, cy)
                    lineTo(s * 0.44f, s * 0.61f)
                    close()
                }
                c.drawPath(play, Paint(white).apply { color = 0xFFFF3B30.toInt() })
            }
            CoreGlyph.RECORDER -> {
                val red = Paint(white).apply { color = 0xFFFF3B30.toInt(); strokeWidth = s * 0.04f; strokeCap = Paint.Cap.ROUND }
                val bars = floatArrayOf(0.18f, 0.34f, 0.22f, 0.46f, 0.62f, 0.36f, 0.50f, 0.26f)
                bars.forEachIndexed { idx, h ->
                    val x = s * (0.22f + idx * 0.08f)
                    c.drawLine(x, cy - s * h * 0.45f, x, cy + s * h * 0.45f, if (idx == 4) red else Paint(white).apply { strokeWidth = s * 0.04f; strokeCap = Paint.Cap.ROUND })
                }
            }
            CoreGlyph.DOWNLOADS -> {
                val p = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.085f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(cx, s * 0.24f, cx, s * 0.62f, p)
                c.drawLine(s * 0.34f, s * 0.48f, cx, s * 0.64f, p)
                c.drawLine(s * 0.66f, s * 0.48f, cx, s * 0.64f, p)
                c.drawLine(s * 0.26f, s * 0.74f, s * 0.74f, s * 0.74f, p)
            }
            CoreGlyph.WALLET -> {
                val colors = intArrayOf(0xFF0A84FF.toInt(), 0xFFFFD60A.toInt(), 0xFF34C759.toInt(), 0xFFFF453A.toInt())
                colors.forEachIndexed { i, col ->
                    val top = s * (0.24f + i * 0.09f)
                    c.drawRoundRect(
                        RectF(s * 0.18f, top, s * 0.82f, s * 0.76f),
                        s * 0.06f, s * 0.06f,
                        Paint(white).apply { color = col }
                    )
                }
                c.drawRoundRect(RectF(s * 0.16f, s * 0.56f, s * 0.84f, s * 0.80f), s * 0.06f, s * 0.06f, white)
            }
            CoreGlyph.COMPASS -> {
                val ring = Paint(white).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = s * 0.035f
                    color = 0xAAFFFFFF.toInt()
                }
                c.drawCircle(cx, cy, s * 0.34f, ring)
                val needle = Path().apply {
                    moveTo(cx, s * 0.22f)
                    lineTo(cx - s * 0.07f, cy)
                    lineTo(cx + s * 0.07f, cy)
                    close()
                }
                c.drawPath(needle, Paint(white).apply { color = 0xFFFF453A.toInt() })
                val needleSouth = Path().apply {
                    moveTo(cx, s * 0.78f)
                    lineTo(cx - s * 0.07f, cy)
                    lineTo(cx + s * 0.07f, cy)
                    close()
                }
                c.drawPath(needleSouth, white)
            }
            CoreGlyph.CONTROL_SETTINGS -> {
                val trackDark = Paint(white).apply { color = 0x55FFFFFF }
                val trackBlue = Paint(white).apply { color = 0xFF0A84FF.toInt() }
                val knobDark = Paint(white).apply { color = 0xFF1C2029.toInt() }
                val topRect = RectF(s * 0.18f, s * 0.24f, s * 0.82f, s * 0.46f)
                val botRect = RectF(s * 0.18f, s * 0.54f, s * 0.82f, s * 0.76f)
                c.drawRoundRect(topRect, s * 0.11f, s * 0.11f, trackDark)
                c.drawCircle(s * 0.30f, s * 0.35f, s * 0.085f, white)
                c.drawRoundRect(botRect, s * 0.11f, s * 0.11f, trackBlue)
                c.drawCircle(s * 0.70f, s * 0.65f, s * 0.085f, white)
                c.drawCircle(s * 0.70f, s * 0.65f, s * 0.025f, knobDark)
            }
        }

        if (withGloss) drawIosGlossOverlay(c, sizePx)
        return bmp
    }

    private fun drawVerticalGradient(canvas: Canvas, sizePx: Int, topColor: Int, bottomColor: Int) {
        val paint = Paint(Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, sizePx.toFloat(),
                topColor, bottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), paint)
    }

    private fun drawIosGlossOverlay(canvas: Canvas, sizePx: Int) {
        val gloss = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, sizePx * 0.42f,
                0x36FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx * 0.42f, gloss)
    }

    private fun hasSignificantTransparency(bmp: Bitmap): Boolean {
        val w = bmp.width
        val h = bmp.height
        val coords = listOf(
            3 to 3, w - 4 to 3, 3 to h - 4, w - 4 to h - 4,
            w / 2 to 3, w / 2 to h - 4, 3 to h / 2, w - 4 to h / 2
        )
        var transparentCount = 0
        for ((x, y) in coords) {
            if (x in 0 until w && y in 0 until h) {
                if (Color.alpha(bmp.getPixel(x, y)) < 200) transparentCount++
            }
        }
        return transparentCount >= 2
    }

    private fun sampleGradientBackdrop(bmp: Bitmap): Pair<Int, Int> {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val step = (min(bmp.width, bmp.height) / 10).coerceAtLeast(4)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val p = bmp.getPixel(x, y)
                if (Color.alpha(p) > 200) {
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)
                    // Avoid washing out with pure black/white
                    if (r + g + b in 60..700) {
                        rSum += r; gSum += g; bSum += b; count++
                    }
                }
                x += step
            }
            y += step
        }
        if (count == 0L) return 0xFF2C2C34.toInt() to 0xFF17171C.toInt()
        val avg = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        val hsv = FloatArray(3)
        Color.colorToHSV(avg, hsv)
        hsv[1] = (hsv[1] * 0.85f).coerceIn(0.18f, 0.78f)
        hsv[2] = 0.94f
        val top = Color.HSVToColor(hsv)
        hsv[2] = 0.68f
        val bottom = Color.HSVToColor(hsv)
        return top to bottom
    }

    private fun matchesAny(haystack: String, vararg terms: String): Boolean =
        terms.any { haystack.contains(it) }
}
