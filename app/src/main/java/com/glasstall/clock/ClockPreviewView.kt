package com.glasstall.clock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive offline preview card shown at the top of ClockConfigActivity.
 * Renders the exact bundled stretched clock fonts, date font, frosted shadow/rim,
 * Clear Glass vertical alpha gradient, and Bottom Horizon Fade over a drawn
 * mountain-horizon landscape scene inspired by the reference aesthetic.
 */
class ClockPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var config: ClockConfig = ClockConfig()

    private val clockTypefaces = arrayOfNulls<Typeface>(9)
    private var dateTypeface: Typeface? = null

    private val clockFontRes = intArrayOf(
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

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridgePath = Path()

    private val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }
    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }

    init {
        dateTypeface = try {
            ResourcesCompat.getFont(context, R.font.barlow_condensed_semibold)
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
    }

    fun setConfig(newConfig: ClockConfig) {
        config = newConfig.normalized()
        invalidate()
    }

    private fun getClockTypeface(stretchStep: Int): Typeface {
        val idx = (stretchStep - 10).coerceIn(0, clockFontRes.lastIndex)
        clockTypefaces[idx]?.let { return it }
        val tf = try {
            ResourcesCompat.getFont(context, clockFontRes[idx]) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
        clockTypefaces[idx] = tf
        return tf
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        drawBackdrop(canvas, w, h, config.previewScene)
        drawClockAndDate(canvas, w, h)
    }

    private fun drawBackdrop(canvas: Canvas, w: Float, h: Float, scene: PreviewScene) {
        val (skyColors, farRidge, midRidge, nearGround, mistColor, lightColor, hasLights) = when (scene) {
            PreviewScene.DUSK_RIDGE -> ScenePalette(
                sky = intArrayOf(0xFF7D7B87.toInt(), 0xFFB0A9AE.toInt(), 0xFFCBC1B9.toInt(), 0xFF7B7F88.toInt()),
                farRidge = 0xFF5D636E.toInt(),
                midRidge = 0xFF3E454E.toInt(),
                nearGround = 0xFF1A1E24.toInt(),
                mist = 0x44DCD5CE,
                lights = 0xAAFFE2B0.toInt(),
                hasLights = true
            )
            PreviewScene.DEEP_NIGHT -> ScenePalette(
                sky = intArrayOf(0xFF0A1020.toInt(), 0xFF18243E.toInt(), 0xFF283755.toInt(), 0xFF151F30.toInt()),
                farRidge = 0xFF121A2B.toInt(),
                midRidge = 0xFF0C121E.toInt(),
                nearGround = 0xFF070A11.toInt(),
                mist = 0x266B88BA,
                lights = 0x99FFF0C9.toInt(),
                hasLights = true
            )
            PreviewScene.DAWN_MIST -> ScenePalette(
                sky = intArrayOf(0xFF6A84A8.toInt(), 0xFFB8C4D4.toInt(), 0xFFEAD4C8.toInt(), 0xFFD9C7BE.toInt()),
                farRidge = 0xFF8392A6.toInt(),
                midRidge = 0xFF5B6778.toInt(),
                nearGround = 0xFF303846.toInt(),
                mist = 0x55FFF4EC,
                lights = 0x00FFFFFF,
                hasLights = false
            )
        }

        // Sky gradient
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            skyColors,
            floatArrayOf(0f, 0.38f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, skyPaint)

        // Subtle atmospheric horizon glow behind the ridge
        mistPaint.shader = LinearGradient(
            0f, h * 0.42f, 0f, h * 0.78f,
            intArrayOf(Color.TRANSPARENT, mistColor, Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h * 0.42f, w, h * 0.78f, mistPaint)

        // Far mountain silhouette (clock bottom melts into this exact horizon!)
        ridgePath.reset()
        ridgePath.moveTo(0f, h)
        ridgePath.lineTo(0f, h * 0.70f)
        ridgePath.cubicTo(w * 0.14f, h * 0.63f, w * 0.24f, h * 0.70f, w * 0.38f, h * 0.67f)
        ridgePath.cubicTo(w * 0.50f, h * 0.64f, w * 0.62f, h * 0.72f, w * 0.78f, h * 0.68f)
        ridgePath.cubicTo(w * 0.88f, h * 0.66f, w * 0.94f, h * 0.71f, w, h * 0.69f)
        ridgePath.lineTo(w, h)
        ridgePath.close()
        ridgePaint.color = farRidge
        canvas.drawPath(ridgePath, ridgePaint)

        // Distant water/valley band
        ridgePaint.color = midRidge
        canvas.drawRect(0f, h * 0.79f, w, h, ridgePaint)

        // Foreground hillside
        ridgePath.reset()
        ridgePath.moveTo(0f, h)
        ridgePath.lineTo(0f, h * 0.83f)
        ridgePath.cubicTo(w * 0.22f, h * 0.79f, w * 0.42f, h * 0.86f, w * 0.65f, h * 0.84f)
        ridgePath.cubicTo(w * 0.82f, h * 0.82f, w * 0.92f, h * 0.87f, w, h * 0.85f)
        ridgePath.lineTo(w, h)
        ridgePath.close()
        ridgePaint.color = nearGround
        canvas.drawPath(ridgePath, ridgePaint)

        // Soft distant city/harbor lights
        if (hasLights) {
            lightPaint.color = lightColor
            val seeds = floatArrayOf(
                0.08f, 0.82f, 0.14f, 0.80f, 0.19f, 0.84f, 0.26f, 0.81f,
                0.34f, 0.85f, 0.42f, 0.82f, 0.48f, 0.86f, 0.56f, 0.84f,
                0.63f, 0.87f, 0.71f, 0.85f, 0.79f, 0.88f, 0.86f, 0.86f,
                0.92f, 0.89f, 0.16f, 0.89f, 0.30f, 0.91f, 0.52f, 0.92f,
                0.68f, 0.93f, 0.83f, 0.92f, 0.22f, 0.94f, 0.45f, 0.95f
            )
            val dp = resources.displayMetrics.density
            var i = 0
            while (i < seeds.size) {
                val lx = w * seeds[i]
                val ly = h * seeds[i + 1]
                val r = (0.9f + (i % 3) * 0.45f) * dp
                canvas.drawCircle(lx, ly, r, lightPaint)
                i += 2
            }
        }
    }

    private fun drawClockAndDate(canvas: Canvas, w: Float, h: Float) {
        val now = Date()
        val use24h = when (config.timeFormat) {
            TimeFormatOption.HOUR_24 -> true
            TimeFormatOption.HOUR_12 -> false
            TimeFormatOption.SYSTEM -> DateFormat.is24HourFormat(context)
        }
        val timePattern = if (use24h) "HH:mm" else "hh:mm"
        val timeText = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)

        val dateRaw = SimpleDateFormat(config.dateFormat.pattern, Locale.getDefault()).format(now)
        val dateText = if (config.dateFormat.uppercase) dateRaw.uppercase(Locale.getDefault()) else dateRaw

        val dp = resources.displayMetrics.density
        val padX = w * 0.06f
        val availW = max(1f, w - padX * 2f)

        // Reserve top portion of wallpaper so digits end right along the mountain ridge (~72% down)
        val topMargin = h * 0.06f
        val horizonBottom = h * 0.72f
        val regionH = max(1f, horizonBottom - topMargin)

        val dateTextSize = (w * 0.042f).coerceIn(11f * dp, 17f * dp)
        val dateReserve = if (config.datePosition == DatePosition.HIDDEN) 0f else dateTextSize * 1.65f
        val maxClockH = max(1f, regionH - dateReserve)

        // Configure tall font & fit cleanly inside availW x maxClockH
        val tf = getClockTypeface(config.stretchStep)
        digitPaint.typeface = tf
        rimPaint.typeface = tf

        digitPaint.textSize = 200f
        val refWidth = max(1f, digitPaint.measureText("00:00"))
        val refMetrics = digitPaint.fontMetrics
        val refCapH = max(1f, -(refMetrics.ascent))

        val scaleByW = availW / refWidth
        val scaleByH = maxClockH / refCapH
        val finalSize = 200f * min(scaleByW, scaleByH) * 0.96f

        digitPaint.textSize = finalSize
        rimPaint.textSize = finalSize

        val fm = digitPaint.fontMetrics
        val glyphH = -(fm.ascent)

        val clockTop = when (config.datePosition) {
            DatePosition.ABOVE -> topMargin + dateReserve + (maxClockH - glyphH) * 0.35f
            DatePosition.BELOW -> topMargin + (maxClockH - glyphH) * 0.35f
            DatePosition.HIDDEN -> topMargin + (maxClockH - glyphH) * 0.50f
        }
        val clockBaseline = clockTop + glyphH
        val clockBottom = clockBaseline
        val cx = w * 0.5f

        val isFrosted = config.glassStyle == GlassStyle.FROSTED_GLASS
        val tintColor = if (isFrosted) Color.rgb(246, 249, 255) else Color.WHITE

        // Render clock into a cached offscreen layer so DST_IN applies the EXACT
        // ClockWidgetRenderer.targetAlphaAt() curve cleanly over any sky/mountain pixel.
        val layerSave = canvas.saveLayer(0f, clockTop - 24f * dp, w, clockBottom + 24f * dp, null)

        if (isFrosted) {
            // Top-left specular inner-edge highlight
            rimPaint.clearShadowLayer()
            rimPaint.color = Color.argb(170, 255, 255, 255)
            rimPaint.setShadowLayer(2.5f * dp, -0.6f * dp, -0.6f * dp, 0xA8FFFFFF.toInt())
            canvas.drawText(timeText, cx - 0.8f * dp, clockBaseline - 1.0f * dp, rimPaint)

            // Main frosted white body with soft outer drop shadow
            digitPaint.color = tintColor
            digitPaint.setShadowLayer(9.5f * dp, 0f, 2.8f * dp, 0x85000000.toInt())
            canvas.drawText(timeText, cx, clockBaseline, digitPaint)
            digitPaint.clearShadowLayer()
        } else {
            digitPaint.clearShadowLayer()
            digitPaint.color = tintColor
            canvas.drawText(timeText, cx, clockBaseline, digitPaint)
        }

        // Apply exact vertical opacity gradient + bottom horizon fade mask
        val stops = 12
        val colors = IntArray(stops)
        val positions = FloatArray(stops)
        for (i in 0 until stops) {
            val yNorm = i.toFloat() / (stops - 1)
            val a = ClockWidgetRenderer.targetAlphaAt(yNorm, config)
            colors[i] = Color.argb((a * 255f).roundToInt().coerceIn(0, 255), 255, 255, 255)
            positions[i] = yNorm
        }
        maskPaint.shader = LinearGradient(
            0f, clockTop, 0f, clockBottom,
            colors, positions, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, clockTop - 24f * dp, w, clockBottom + 24f * dp, maskPaint)
        canvas.restoreToCount(layerSave)

        // Draw matching condensed date line (Above or Below)
        if (config.datePosition != DatePosition.HIDDEN) {
            datePaint.typeface = dateTypeface
            datePaint.textSize = dateTextSize
            datePaint.letterSpacing = if (config.dateFormat.uppercase) 0.09f else 0.06f
            val dateAlpha = ((config.effectiveDateOpacity / 100f) * 255f).roundToInt().coerceIn(0, 255)
            datePaint.color = Color.argb(dateAlpha, 255, 255, 255)
            datePaint.setShadowLayer(3f * dp, 0f, 1f * dp, 0x70000000)

            val dateY = when (config.datePosition) {
                DatePosition.ABOVE -> clockTop - dateTextSize * 0.45f
                DatePosition.BELOW -> min(h - dateTextSize * 0.6f, clockBottom + dateTextSize * 1.18f)
                DatePosition.HIDDEN -> 0f
            }
            canvas.drawText(dateText, cx, dateY, datePaint)
            datePaint.clearShadowLayer()
        }
    }

    private data class ScenePalette(
        val sky: IntArray,
        val farRidge: Int,
        val midRidge: Int,
        val nearGround: Int,
        val mist: Int,
        val lights: Int,
        val hasLights: Boolean
    )
}
