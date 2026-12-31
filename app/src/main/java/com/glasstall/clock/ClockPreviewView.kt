package com.glasstall.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Preview card at the top of ClockConfigActivity: the widget bitmap from [ClockArtist]
 * over a drawn mountain-horizon scene.
 */
class ClockPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var config: ClockConfig = ClockConfig()
    private var art: Bitmap? = null

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridgePath = Path()

    fun setConfig(newConfig: ClockConfig) {
        config = newConfig.normalized()
        art = null
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        art = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        drawBackdrop(canvas, w, h, config.previewScene)

        val artHeight = (height * 0.82f).toInt().coerceAtLeast(1)
        val bitmap = art ?: ClockArtist.draw(
            context, config, width, artHeight, resources.displayMetrics.density
        ).also { art = it }
        canvas.drawBitmap(bitmap, 0f, 0f, null)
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
