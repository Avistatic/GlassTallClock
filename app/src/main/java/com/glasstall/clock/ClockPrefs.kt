package com.glasstall.clock

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight per-widget SharedPreferences store keyed strictly by appWidgetId.
 * Cleans up entries when a widget instance is removed from the home screen.
 */
object ClockPrefs {

    private const val PREFS_NAME = "glasstall_clock_prefs"

    private const val KEY_GLASS_STYLE = "glass_style"
    private const val KEY_DIGIT_OPACITY = "digit_opacity"
    private const val KEY_BOTTOM_FADE_ENABLED = "bottom_fade_enabled"
    private const val KEY_BOTTOM_FADE_STRENGTH = "bottom_fade_strength"
    private const val KEY_DATE_POSITION = "date_position"
    private const val KEY_DATE_FORMAT = "date_format"
    private const val KEY_LINK_DATE_OPACITY = "link_date_opacity"
    private const val KEY_DATE_OPACITY = "date_opacity"
    private const val KEY_TIME_FORMAT = "time_format"
    private const val KEY_STRETCH_STEP = "stretch_step"
    private const val KEY_PREVIEW_SCENE = "preview_scene"
    private const val KEY_TEXT_COLOR = "text_color"
    private const val KEY_DATE_COLOR = "date_color"
    private const val KEY_DATE_OUTLINE_COLOR = "date_outline_color"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(base: String, appWidgetId: Int): String = "w_${appWidgetId}_$base"

    fun save(context: Context, appWidgetId: Int, config: ClockConfig) {
        val c = config.normalized()
        prefs(context).edit()
            .putString(key(KEY_GLASS_STYLE, appWidgetId), c.glassStyle.key)
            .putInt(key(KEY_DIGIT_OPACITY, appWidgetId), c.digitOpacity)
            .putBoolean(key(KEY_BOTTOM_FADE_ENABLED, appWidgetId), c.bottomFadeEnabled)
            .putInt(key(KEY_BOTTOM_FADE_STRENGTH, appWidgetId), c.bottomFadeStrength)
            .putString(key(KEY_DATE_POSITION, appWidgetId), c.datePosition.key)
            .putString(key(KEY_DATE_FORMAT, appWidgetId), c.dateFormat.key)
            .putBoolean(key(KEY_LINK_DATE_OPACITY, appWidgetId), c.linkDateOpacity)
            .putInt(key(KEY_DATE_OPACITY, appWidgetId), c.dateOpacity)
            .putString(key(KEY_TIME_FORMAT, appWidgetId), c.timeFormat.key)
            .putInt(key(KEY_STRETCH_STEP, appWidgetId), c.stretchStep)
            .putString(key(KEY_PREVIEW_SCENE, appWidgetId), c.previewScene.key)
            .putInt(key(KEY_TEXT_COLOR, appWidgetId), c.textColor)
            .putInt(key(KEY_DATE_COLOR, appWidgetId), c.dateColor)
            .putInt(key(KEY_DATE_OUTLINE_COLOR, appWidgetId), c.dateOutlineColor)
            .apply()
    }

    fun load(context: Context, appWidgetId: Int): ClockConfig {
        val p = prefs(context)
        val defaults = ClockConfig()
        val textColor = p.getInt(key(KEY_TEXT_COLOR, appWidgetId), defaults.textColor)
        return ClockConfig(
            glassStyle = GlassStyle.fromKey(
                p.getString(key(KEY_GLASS_STYLE, appWidgetId), defaults.glassStyle.key)
            ),
            digitOpacity = p.getInt(key(KEY_DIGIT_OPACITY, appWidgetId), defaults.digitOpacity),
            bottomFadeEnabled = p.getBoolean(
                key(KEY_BOTTOM_FADE_ENABLED, appWidgetId),
                defaults.bottomFadeEnabled
            ),
            bottomFadeStrength = p.getInt(
                key(KEY_BOTTOM_FADE_STRENGTH, appWidgetId),
                defaults.bottomFadeStrength
            ),
            datePosition = DatePosition.fromKey(
                p.getString(key(KEY_DATE_POSITION, appWidgetId), defaults.datePosition.key)
            ),
            dateFormat = DateFormatOption.fromKey(
                p.getString(key(KEY_DATE_FORMAT, appWidgetId), defaults.dateFormat.key)
            ),
            linkDateOpacity = p.getBoolean(
                key(KEY_LINK_DATE_OPACITY, appWidgetId),
                defaults.linkDateOpacity
            ),
            dateOpacity = p.getInt(key(KEY_DATE_OPACITY, appWidgetId), defaults.dateOpacity),
            timeFormat = TimeFormatOption.fromKey(
                p.getString(key(KEY_TIME_FORMAT, appWidgetId), defaults.timeFormat.key)
            ),
            stretchStep = p.getInt(key(KEY_STRETCH_STEP, appWidgetId), defaults.stretchStep),
            previewScene = PreviewScene.fromKey(
                p.getString(key(KEY_PREVIEW_SCENE, appWidgetId), defaults.previewScene.key)
            ),
            textColor = textColor,
            dateColor = p.getInt(key(KEY_DATE_COLOR, appWidgetId), textColor),
            dateOutlineColor = p.getInt(
                key(KEY_DATE_OUTLINE_COLOR, appWidgetId),
                defaults.dateOutlineColor
            )
        ).normalized()
    }

    fun delete(context: Context, appWidgetId: Int) {
        prefs(context).edit()
            .remove(key(KEY_GLASS_STYLE, appWidgetId))
            .remove(key(KEY_DIGIT_OPACITY, appWidgetId))
            .remove(key(KEY_BOTTOM_FADE_ENABLED, appWidgetId))
            .remove(key(KEY_BOTTOM_FADE_STRENGTH, appWidgetId))
            .remove(key(KEY_DATE_POSITION, appWidgetId))
            .remove(key(KEY_DATE_FORMAT, appWidgetId))
            .remove(key(KEY_LINK_DATE_OPACITY, appWidgetId))
            .remove(key(KEY_DATE_OPACITY, appWidgetId))
            .remove(key(KEY_TIME_FORMAT, appWidgetId))
            .remove(key(KEY_STRETCH_STEP, appWidgetId))
            .remove(key(KEY_PREVIEW_SCENE, appWidgetId))
            .remove(key(KEY_TEXT_COLOR, appWidgetId))
            .remove(key(KEY_DATE_COLOR, appWidgetId))
            .remove(key(KEY_DATE_OUTLINE_COLOR, appWidgetId))
            .apply()
    }
}
