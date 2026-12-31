package com.glasstall.clock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Puts the [ClockArtist] bitmap on each placed widget. */
object ClockWidgetRenderer {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
        if (ids.isEmpty()) {
            ClockTicker.cancel(context)
            return
        }
        for (id in ids) updateWidget(context, manager, id)
    }

    fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        // Schedule first, so one failed draw cannot stop the clock for good
        ClockTicker.schedule(context)
        val config = ClockPrefs.load(context, appWidgetId)
        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val remoteViews = buildRemoteViews(context, appWidgetId, config, options)
        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }

    private fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: ClockConfig,
        options: Bundle?
    ): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.widget_clock)

        // Tap anywhere on widget opens configuration activity for this specific widget
        val tapIntent = Intent(context, ClockConfigActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        root.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, appWidgetId, tapIntent, pendingFlags)
        )

        val (widthDp, heightDp) = resolveWidgetSizeDp(context, options)
        val metrics = context.resources.displayMetrics
        var pxPerDp = metrics.density

        // Android rejects oversized widget bitmaps, so stay within one screen of pixels
        val pixels = widthDp * pxPerDp * heightDp * pxPerDp
        val maxPixels = metrics.widthPixels.toFloat() * metrics.heightPixels
        if (pixels > maxPixels) pxPerDp *= sqrt(maxPixels / pixels)

        val bitmap = ClockArtist.draw(
            context,
            config,
            max(1, (widthDp * pxPerDp).roundToInt()),
            max(1, (heightDp * pxPerDp).roundToInt()),
            pxPerDp
        )
        root.setImageViewBitmap(R.id.widget_image, bitmap)
        root.setContentDescription(R.id.widget_image, ClockArtist.timeText(context, config))

        return root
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
