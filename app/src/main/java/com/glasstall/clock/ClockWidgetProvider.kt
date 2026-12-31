package com.glasstall.clock

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/**
 * Zero-drain AppWidgetProvider.
 *
 * Because updatePeriodMillis="0" and all time/date rendering is delegated to Android's
 * native <TextClock>, this receiver is ONLY invoked when:
 *  - a widget is first placed or restored (onUpdate)
 *  - the user resizes the widget (onAppWidgetOptionsChanged)
 *  - the user removes the widget (onDeleted, cleans up SharedPreferences)
 *  - the user explicitly taps "Apply to Widget" in ClockConfigActivity
 */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            ClockWidgetRenderer.updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val config = ClockPrefs.load(context, appWidgetId)
        val views = ClockWidgetRenderer.buildRemoteViews(context, appWidgetId, config, newOptions)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            ClockPrefs.delete(context, appWidgetId)
        }
    }
}
