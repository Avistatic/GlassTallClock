package com.glasstall.clock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure zero-drain RemoteViews builder.
 *
 * Uses strictly Android's native <TextClock> so the launcher/system process updates
 * time and date once per minute with zero app wake-ups, zero alarms, zero services,
 * zero Handler loops, and zero runtime Bitmap redraws.
 */
object ClockWidgetRenderer {

    private data class FontMetrics(val emOverHeight: Float, val maxWidthOverHeight: Float)

    private data class BandSpec(val wrapId: Int, val textId: Int, val bottomEdge: Float, val midpoint: Float)

    /**
     * Exact precomputed ratios measured from our generated res/font/clock_tall_*.ttf files.
     * Index = stretchStep - 10 (covering 1.0x .. 1.8x).
     */
    private val FONT_METRICS = arrayOf(
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.8750f), // 1.0x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.7325f), // 1.1x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.6227f), // 1.2x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.5245f), // 1.3x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.4410f), // 1.4x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.3662f), // 1.5x
        FontMetrics(emOverHeight = 1.1682f, maxWidthOverHeight = 1.3008f), // 1.6x
        FontMetrics(emOverHeight = 1.1669f, maxWidthOverHeight = 1.2550f), // 1.7x
        FontMetrics(emOverHeight = 1.1669f, maxWidthOverHeight = 1.2089f)  // 1.8x
    )

    private val CLEAR_FACE_LAYOUTS = intArrayOf(
        R.layout.clock_face_clear_10,
        R.layout.clock_face_clear_11,
        R.layout.clock_face_clear_12,
        R.layout.clock_face_clear_13,
        R.layout.clock_face_clear_14,
        R.layout.clock_face_clear_15,
        R.layout.clock_face_clear_16,
        R.layout.clock_face_clear_17,
        R.layout.clock_face_clear_18
    )

    private val FROSTED_FACE_LAYOUTS = intArrayOf(
        R.layout.clock_face_frosted_10,
        R.layout.clock_face_frosted_11,
        R.layout.clock_face_frosted_12,
        R.layout.clock_face_frosted_13,
        R.layout.clock_face_frosted_14,
        R.layout.clock_face_frosted_15,
        R.layout.clock_face_frosted_16,
        R.layout.clock_face_frosted_17,
        R.layout.clock_face_frosted_18
    )

    /**
     * Ordered bottom-to-top so our SRC_OVER alpha solver guarantees the exact
     * monotonic vertical fade curve without dark seams or over-brightening.
     */
    private val BANDS = arrayOf(
        BandSpec(R.id.band_wrap_100, R.id.clock_band_100, 1.00f, 0.975f),
        BandSpec(R.id.band_wrap_95, R.id.clock_band_95, 0.95f, 0.925f),
        BandSpec(R.id.band_wrap_90, R.id.clock_band_90, 0.90f, 0.875f),
        BandSpec(R.id.band_wrap_85, R.id.clock_band_85, 0.85f, 0.825f),
        BandSpec(R.id.band_wrap_80, R.id.clock_band_80, 0.80f, 0.775f),
        BandSpec(R.id.band_wrap_75, R.id.clock_band_75, 0.75f, 0.715f),
        BandSpec(R.id.band_wrap_68, R.id.clock_band_68, 0.68f, 0.600f),
        BandSpec(R.id.band_wrap_52, R.id.clock_band_52, 0.52f, 0.420f),
        BandSpec(R.id.band_wrap_32, R.id.clock_band_32, 0.32f, 0.160f)
    )

    /**
     * Evaluates the target total opacity [0..1] at normalized glyph height y ∈ [0..1].
     * Shared identically by both RemoteViews band rendering and ClockPreviewView.
     */
    fun targetAlphaAt(yNorm: Float, config: ClockConfig): Float {
        val base = (config.digitOpacity.coerceIn(15, 95)) / 100f
        val y = yNorm.coerceIn(0f, 1f)

        // Mild Clear Glass includes a subtle top-to-bottom atmospheric gradient
        val styleMultiplier = if (config.glassStyle == GlassStyle.CLEAR_GLASS) {
            1.0f - 0.24f * y.pow(1.25f)
        } else {
            1.0f
        }

        // Optional Bottom Horizon Fade: smooth melt across the bottom 28% into wallpaper horizon
        val fadeMultiplier = if (config.bottomFadeEnabled && config.bottomFadeStrength > 0) {
            val strength = config.bottomFadeStrength.coerceIn(0, 100) / 100f
            val fadeStart = 0.70f
            if (y <= fadeStart) {
                1.0f
            } else {
                val t = ((y - fadeStart) / (1.0f - fadeStart)).coerceIn(0f, 1f)
                // Smooth ease-in-out curve for natural mist dissolve
                val eased = t * t * (3f - 2f * t)
                1.0f - strength * 0.94f * eased
            }
        } else {
            1.0f
        }

        return (base * styleMultiplier * fadeMultiplier).coerceIn(0f, 1f)
    }

    fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val config = ClockPrefs.load(context, appWidgetId)
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val remoteViews = buildRemoteViews(context, appWidgetId, config, options)
        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: ClockConfig,
        options: Bundle?
    ): RemoteViews {
        val c = config.normalized()
        val rootLayoutId = when (c.datePosition) {
            DatePosition.ABOVE -> R.layout.widget_clock_date_above
            DatePosition.BELOW -> R.layout.widget_clock_date_below
            DatePosition.HIDDEN -> R.layout.widget_clock_date_hidden
        }

        val root = RemoteViews(context.packageName, rootLayoutId)

        // Tap anywhere on widget opens configuration activity for this specific widget
        val tapIntent = Intent(context, ClockConfigActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, appWidgetId, tapIntent, pendingFlags)
        root.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        // Measure target widget box in dp for crisp edge-to-edge digit sizing
        val (widthDp, heightDp) = resolveWidgetSizeDp(context, options)
        val metrics = context.resources.displayMetrics
        val density = metrics.density

        // Subtle horizontal margin inside widget bounds so digits span nearly edge-to-edge
        val availWidthDp = max(120f, widthDp - 8f)
        val dateReserveDp = if (c.datePosition == DatePosition.HIDDEN) {
            4f
        } else {
            val dateTextSp = (widthDp * 0.044f).coerceIn(12f, 20f)
            configureDateViews(root, c, dateTextSp)
            dateTextSp * 1.45f + 10f
        }
        val availHeightDp = max(80f, heightDp - dateReserveDp)

        val stepIndex = (c.stretchStep - 10).coerceIn(0, FONT_METRICS.lastIndex)
        val fm = FONT_METRICS[stepIndex]

        // Pick largest glyph height that fits cleanly inside BOTH width and height
        val maxHByWidthDp = (availWidthDp / fm.maxWidthOverHeight) * 0.99f
        val maxHByHeightDp = availHeightDp * 0.96f
        val glyphHeightDp = min(maxHByWidthDp, maxHByHeightDp)
        val textSizePx = glyphHeightDp * fm.emOverHeight * density

        // Align clock_slot padding so the 100%..32% fade bands slice EXACTLY through the digits
        val extraVDp = max(0f, availHeightDp - glyphHeightDp)
        val padTopPx = (extraVDp * 0.25f * density).roundToInt()
        val padBottomPx = (extraVDp * 0.75f * density).roundToInt()
        root.setViewPadding(R.id.clock_slot, 0, padTopPx, 0, padBottomPx)

        // Attach the single matching stretch/style clock face layout
        val faceLayoutId = when (c.glassStyle) {
            GlassStyle.CLEAR_GLASS -> CLEAR_FACE_LAYOUTS[stepIndex]
            GlassStyle.FROSTED_GLASS -> FROSTED_FACE_LAYOUTS[stepIndex]
        }
        val face = RemoteViews(context.packageName, faceLayoutId)

        val (format12, format24) = resolveTimeFormats(c.timeFormat)
        // Subtle cool-white tint for Frosted Glass vs crisp soft white for Clear Glass
        val (r, g, b) = if (c.glassStyle == GlassStyle.FROSTED_GLASS) {
            Triple(246, 249, 255)
        } else {
            Triple(255, 255, 255)
        }

        // Solve exact per-band SRC_OVER alpha values bottom-to-top
        var accumulated = 0f
        for (band in BANDS) {
            val target = targetAlphaAt(band.midpoint, c)
            val layerAlpha = if (target <= accumulated + 0.004f || accumulated >= 0.998f) {
                0f
            } else {
                ((target - accumulated) / (1f - accumulated)).coerceIn(0f, 1f)
            }

            if (layerAlpha < 0.008f) {
                face.setViewVisibility(band.wrapId, View.GONE)
            } else {
                accumulated = layerAlpha + (1f - layerAlpha) * accumulated
                val alphaInt = (layerAlpha * 255f).roundToInt().coerceIn(0, 255)
                face.setViewVisibility(band.wrapId, View.VISIBLE)
                face.setCharSequence(band.textId, "setFormat12Hour", format12)
                face.setCharSequence(band.textId, "setFormat24Hour", format24)
                face.setTextViewTextSize(band.textId, TypedValue.COMPLEX_UNIT_PX, textSizePx)
                face.setTextColor(band.textId, Color.argb(alphaInt, r, g, b))
            }
        }

        // Configure Frosted Glass top-left specular inner rim highlight
        if (c.glassStyle == GlassStyle.FROSTED_GLASS) {
            val fadeFactor = if (c.bottomFadeEnabled) 1f - (c.bottomFadeStrength / 100f) * 0.35f else 1f
            val rimAlpha = ((c.digitOpacity / 100f) * 0.42f * fadeFactor * 255f).roundToInt().coerceIn(0, 255)
            face.setCharSequence(R.id.clock_rim, "setFormat12Hour", format12)
            face.setCharSequence(R.id.clock_rim, "setFormat24Hour", format24)
            face.setTextViewTextSize(R.id.clock_rim, TypedValue.COMPLEX_UNIT_PX, textSizePx)
            face.setTextColor(R.id.clock_rim, Color.argb(rimAlpha, 255, 255, 255))
        }

        root.removeAllViews(R.id.clock_slot)
        root.addView(R.id.clock_slot, face)

        return root
    }

    private fun configureDateViews(root: RemoteViews, config: ClockConfig, textSizeSp: Float) {
        val alphaInt = ((config.effectiveDateOpacity / 100f) * 255f).roundToInt().coerceIn(0, 255)
        val dateColor = if (config.glassStyle == GlassStyle.FROSTED_GLASS) {
            Color.argb(alphaInt, 245, 248, 255)
        } else {
            Color.argb(alphaInt, 255, 255, 255)
        }
        val activeId = if (config.dateFormat.uppercase) R.id.widget_date_caps else R.id.widget_date_normal
        val hiddenId = if (config.dateFormat.uppercase) R.id.widget_date_normal else R.id.widget_date_caps

        root.setViewVisibility(activeId, View.VISIBLE)
        root.setViewVisibility(hiddenId, View.GONE)
        root.setCharSequence(activeId, "setFormat12Hour", config.dateFormat.pattern)
        root.setCharSequence(activeId, "setFormat24Hour", config.dateFormat.pattern)
        root.setTextViewTextSize(activeId, TypedValue.COMPLEX_UNIT_SP, textSizeSp)
        root.setTextColor(activeId, dateColor)
    }

    private fun resolveTimeFormats(option: TimeFormatOption): Pair<String, String> = when (option) {
        TimeFormatOption.SYSTEM -> "hh:mm" to "HH:mm"
        TimeFormatOption.HOUR_12 -> "hh:mm" to "hh:mm"
        TimeFormatOption.HOUR_24 -> "HH:mm" to "HH:mm"
    }

    private fun resolveWidgetSizeDp(context: Context, options: Bundle?): Pair<Float, Float> {
        if (options == null) return 320f to 220f

        val isLandscape =
            context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes: ArrayList<SizeF>? =
                options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            if (!sizes.isNullOrEmpty()) {
                val chosen = if (isLandscape) {
                    sizes.maxByOrNull { it.width } ?: sizes.first()
                } else {
                    sizes.minByOrNull { it.width } ?: sizes.first()
                }
                if (chosen.width > 0f && chosen.height > 0f) {
                    return chosen.width to chosen.height
                }
            }
        }

        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280).toFloat()
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320).toFloat()
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180).toFloat()
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 240).toFloat()

        return if (isLandscape) {
            max(maxW, 200f) to max(minH, 110f)
        } else {
            max(minW, 180f) to max(maxH, 150f)
        }
    }
}
