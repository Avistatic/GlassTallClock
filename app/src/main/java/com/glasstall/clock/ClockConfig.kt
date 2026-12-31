package com.glasstall.clock

/**
 * Visual rendering mode for the glass clock digits.
 */
enum class GlassStyle(val key: String) {
    CLEAR_GLASS("clear"),
    FROSTED_GLASS("frosted");

    companion object {
        fun fromKey(key: String?): GlassStyle =
            entries.firstOrNull { it.key == key } ?: CLEAR_GLASS
    }
}

/**
 * Placement of the date line relative to the tall clock digits.
 */
enum class DatePosition(val key: String) {
    ABOVE("above"),
    BELOW("below"),
    HIDDEN("hidden");

    companion object {
        fun fromKey(key: String?): DatePosition =
            entries.firstOrNull { it.key == key } ?: ABOVE
    }
}

/**
 * Date format patterns rendered directly by Android's native TextClock.
 */
enum class DateFormatOption(val key: String, val pattern: String, val uppercase: Boolean, val previewSample: String) {
    SHORT_DAY_DATE("short", "EEE, dd MMM", true, "THU, 31 DEC"),
    FULL_DAY_DATE("full", "EEEE, MMM d", false, "Thursday, Dec 31"),
    NUMERIC_DATE("numeric", "dd/MM/yyyy", false, "31/12/2026");

    companion object {
        fun fromKey(key: String?): DateFormatOption =
            entries.firstOrNull { it.key == key } ?: SHORT_DAY_DATE
    }
}

/**
 * 12-hour vs 24-hour clock format.
 * Strictly excludes seconds so TextClock updates only once per minute.
 */
enum class TimeFormatOption(val key: String) {
    SYSTEM("system"),
    HOUR_12("12h"),
    HOUR_24("24h");

    companion object {
        fun fromKey(key: String?): TimeFormatOption =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * Built-in offline preview wallpaper scenes shown only in the Configuration Activity.
 */
enum class PreviewScene(val key: String) {
    DUSK_RIDGE("dusk"),
    DEEP_NIGHT("night"),
    DAWN_MIST("dawn");

    companion object {
        fun fromKey(key: String?): PreviewScene =
            entries.firstOrNull { it.key == key } ?: DUSK_RIDGE
    }
}

/**
 * Immutable configuration persisted per appWidgetId via SharedPreferences.
 */
data class ClockConfig(
    val glassStyle: GlassStyle = GlassStyle.CLEAR_GLASS,
    /** Digit opacity in percent: 15..95 */
    val digitOpacity: Int = 82,
    /** Enables smooth alpha fade along the bottom ~28% of the digits */
    val bottomFadeEnabled: Boolean = true,
    /** Bottom horizon fade strength in percent: 0..100 */
    val bottomFadeStrength: Int = 78,
    /** Date line placement: ABOVE / BELOW / HIDDEN */
    val datePosition: DatePosition = DatePosition.ABOVE,
    /** Date format pattern */
    val dateFormat: DateFormatOption = DateFormatOption.SHORT_DAY_DATE,
    /** Whether date opacity tracks digit opacity */
    val linkDateOpacity: Boolean = true,
    /** Independent date opacity in percent: 15..95 */
    val dateOpacity: Int = 82,
    /** Time format: SYSTEM / HOUR_12 / HOUR_24 */
    val timeFormat: TimeFormatOption = TimeFormatOption.SYSTEM,
    /** Vertical stretch step in tenths: 10 (1.0x) .. 18 (1.8x) */
    val stretchStep: Int = 14,
    /** Preview wallpaper backdrop (config screen only, never sent to widget) */
    val previewScene: PreviewScene = PreviewScene.DUSK_RIDGE,
    /** Color of the time digits, always fully opaque (opacity is set separately) */
    val textColor: Int = -1,
    /** Color of the date text */
    val dateColor: Int = -1,
    /** Color of the date outline */
    val dateOutlineColor: Int = -0x1000000
) {
    val stretchFactor: Float get() = stretchStep.coerceIn(10, 18) / 10f

    val effectiveDateOpacity: Int
        get() = (if (linkDateOpacity) digitOpacity else dateOpacity).coerceIn(15, 95)

    fun normalized(): ClockConfig = copy(
        digitOpacity = digitOpacity.coerceIn(15, 95),
        bottomFadeStrength = bottomFadeStrength.coerceIn(0, 100),
        dateOpacity = dateOpacity.coerceIn(15, 95),
        stretchStep = stretchStep.coerceIn(10, 18),
        textColor = textColor or -0x1000000,
        dateColor = dateColor or -0x1000000,
        dateOutlineColor = dateOutlineColor or -0x1000000
    )
}
