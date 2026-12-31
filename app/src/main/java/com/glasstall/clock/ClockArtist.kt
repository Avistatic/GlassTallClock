package com.glasstall.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Draws the clock and date into a transparent bitmap with the bundled fonts.
 *
 * Launchers do not load an app's bundled fonts inside RemoteViews, so the text has to be
 * drawn here, in our own process. The widget and the in-app preview both use this.
 */
object ClockArtist {

    private val CLOCK_FONTS = intArrayOf(
        R.font.clock_tall_10,
        R.font.clock_tall_11,
        R.font.clock_tall_12,
        R.font.clock_tall_13,
        R.font.clock_tall_14,
        R.font.clock_tall_15,
        R.font.clock_tall_16,
        R.font.clock_tall_17,
        R.font.clock_tall_18
    )

    /** Fine white noise that gives the frosted style its grain. */
    private val grain: Bitmap by lazy {
        val size = 128
        val random = Random(7)
        val pixels = IntArray(size * size) { Color.argb(random.nextInt(80), 255, 255, 255) }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    /** Target opacity [0..1] at normalized glyph height y in [0..1]. */
    fun targetAlphaAt(yNorm: Float, config: ClockConfig): Float {
        val base = config.digitOpacity.coerceIn(15, 95) / 100f
        val y = yNorm.coerceIn(0f, 1f)

        val styleMultiplier = if (config.glassStyle == GlassStyle.CLEAR_GLASS) {
            1.0f - 0.24f * y.pow(1.25f)
        } else {
            1.0f
        }

        val fadeStart = 0.70f
        val fadeMultiplier = if (config.bottomFadeEnabled && y > fadeStart) {
            val strength = config.bottomFadeStrength.coerceIn(0, 100) / 100f
            val t = ((y - fadeStart) / (1.0f - fadeStart)).coerceIn(0f, 1f)
            1.0f - strength * 0.94f * t * t * (3f - 2f * t)
        } else {
            1.0f
        }

        return (base * styleMultiplier * fadeMultiplier).coerceIn(0f, 1f)
    }

    fun timeText(context: Context, config: ClockConfig, now: Date = Date()): String {
        val use24h = when (config.timeFormat) {
            TimeFormatOption.HOUR_24 -> true
            TimeFormatOption.HOUR_12 -> false
            TimeFormatOption.SYSTEM -> DateFormat.is24HourFormat(context)
        }
        return SimpleDateFormat(if (use24h) "HH:mm" else "hh:mm", Locale.getDefault()).format(now)
    }

    fun dateText(config: ClockConfig, now: Date = Date()): String {
        val raw = SimpleDateFormat(config.dateFormat.pattern, Locale.getDefault()).format(now)
        return if (config.dateFormat.uppercase) raw.uppercase(Locale.getDefault()) else raw
    }

    fun draw(
        context: Context,
        config: ClockConfig,
        width: Int,
        height: Int,
        pxPerDp: Float,
        now: Date = Date()
    ): Bitmap {
        val c = config.normalized()
        val dp = pxPerDp
        val w = width.toFloat()
        val h = height.toFloat()

        val showDate = c.datePosition != DatePosition.HIDDEN
        val dateSize = (w / dp * 0.047f).coerceIn(12f, 20f) * dp
        val dateReserve = if (showDate) dateSize * 1.45f + 10f * dp else 0f
        val sidePad = 6f * dp
        val edgePad = 8f * dp

        // Fit "00:00" so the digit size does not jump from minute to minute
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(context, CLOCK_FONTS[c.stretchStep - 10])
            textSize = 200f
        }
        val zero = Rect()
        paint.getTextBounds("0", 0, 1, zero)
        val refWidth = max(1f, paint.measureText("00:00"))
        val refHeight = max(1, zero.height())
        val scale = min(
            max(1f, w - 2f * sidePad) / refWidth,
            max(1f, h - dateReserve - 2f * edgePad) / refHeight
        )
        paint.textSize = 200f * scale
        val glyphHeight = zero.height() * scale

        val blockTop = (h - glyphHeight - dateReserve) / 2f
        val clockTop = if (c.datePosition == DatePosition.ABOVE) blockTop + dateReserve else blockTop
        val baseline = clockTop - zero.top * scale

        val time = timeText(context, c, now)
        val glyphs = Path()
        paint.getTextPath(time, 0, time.length, (w - paint.measureText(time)) / 2f, baseline, glyphs)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        if (c.glassStyle == GlassStyle.FROSTED_GLASS) {
            drawFrosted(canvas, glyphs, c.textColor, w, clockTop, glyphHeight, dp)
        } else {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.textColor }
            canvas.drawPath(glyphs, fill)
        }
        applyOpacity(canvas, c, clockTop, clockTop + glyphHeight, w, h)

        if (showDate) {
            val dateBaseline = if (c.datePosition == DatePosition.ABOVE) {
                blockTop + dateSize
            } else {
                clockTop + glyphHeight + 10f * dp + dateSize
            }
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = font(context, R.font.barlow_condensed_semibold)
                textSize = dateSize
                textAlign = Paint.Align.LEFT
                color = c.dateColor
            }
            val outlinePaint = Paint(datePaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = dateSize * 0.12f
                strokeJoin = Paint.Join.ROUND
                color = withAlpha(c.dateOutlineColor, 175)
                setShadowLayer(2f * dp, 0f, dp, 0x55000000)
            }
            val dateLine = dateText(c, now)
            val spacing = dateSize * if (c.dateFormat.uppercase) 0.18f else 0.14f

            val alpha = (c.effectiveDateOpacity * 2.55f).roundToInt()
            val layer = canvas.saveLayerAlpha(0f, 0f, w, h, alpha)
            drawCenteredSpacedText(canvas, dateLine, w / 2f, dateBaseline, outlinePaint, spacing)
            drawCenteredSpacedText(canvas, dateLine, w / 2f, dateBaseline, datePaint, spacing)
            canvas.restoreToCount(layer)
        }

        return bitmap
    }

    /**
     * A widget cannot blur the wallpaper behind it, so the frost is painted onto the digits:
     * translucent body, grain, diagonal sheen, soft inner glow, bright rim and outer shadow.
     */
    private fun drawFrosted(
        canvas: Canvas,
        glyphs: Path,
        textColor: Int,
        width: Float,
        top: Float,
        glyphHeight: Float,
        dp: Float
    ) {
        val atop = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)

        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(textColor, 145) }
        canvas.drawPath(glyphs, body)

        val noise = Paint().apply {
            shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            xfermode = atop
        }
        canvas.drawPaint(noise)

        val sheen = Paint().apply {
            shader = LinearGradient(
                0f, top, width * 0.6f, top + glyphHeight,
                intArrayOf(0x8CFFFFFF.toInt(), 0x00FFFFFF, 0x46FFFFFF),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            xfermode = atop
        }
        canvas.drawPaint(sheen)

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f * dp
            color = 0xAAFFFFFF.toInt()
            maskFilter = BlurMaskFilter(3f * dp, BlurMaskFilter.Blur.NORMAL)
            xfermode = atop
        }
        canvas.drawPath(glyphs, glow)

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * dp
            color = 0xEBFFFFFF.toInt()
            xfermode = atop
        }
        canvas.drawPath(glyphs, rim)

        // Shadow only outside the digits, so it does not muddy the translucent body
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x73000000
            maskFilter = BlurMaskFilter(7f * dp, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.clipOutPath(glyphs)
        canvas.translate(0f, 3f * dp)
        canvas.drawPath(glyphs, shadow)
        canvas.restore()
    }

    private fun applyOpacity(
        canvas: Canvas,
        config: ClockConfig,
        top: Float,
        bottom: Float,
        width: Float,
        height: Float
    ) {
        val stops = 24
        val positions = FloatArray(stops) { it.toFloat() / (stops - 1) }
        val colors = IntArray(stops) {
            Color.argb((targetAlphaAt(positions[it], config) * 255f).roundToInt(), 255, 255, 255)
        }
        val mask = Paint().apply {
            shader = LinearGradient(0f, top, 0f, bottom, colors, positions, Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        canvas.drawRect(0f, 0f, width, height, mask)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun drawCenteredSpacedText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baseline: Float,
        paint: Paint,
        letterSpacing: Float
    ) {
        var width = 0f
        var index = 0
        var glyphCount = 0
        while (index < text.length) {
            val end = index + Character.charCount(text.codePointAt(index))
            width += paint.measureText(text, index, end)
            index = end
            glyphCount++
        }
        width += letterSpacing * (glyphCount - 1).coerceAtLeast(0)

        var x = centerX - width / 2f
        index = 0
        while (index < text.length) {
            val end = index + Character.charCount(text.codePointAt(index))
            canvas.drawText(text, index, end, x, baseline, paint)
            x += paint.measureText(text, index, end) + letterSpacing
            index = end
        }
    }

    private fun font(context: Context, id: Int): Typeface = try {
        ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }
}
