package com.glasstall.clock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Companion Configuration Activity for GlassTall Clock.
 *
 * Launched both when the widget is placed on the home screen (APPWIDGET_CONFIGURE)
 * and when tapped on the home screen to reconfigure.
 */
class ClockConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var config: ClockConfig = ClockConfig()

    private lateinit var previewView: ClockPreviewView
    private lateinit var btnApply: MaterialButton
    private lateinit var tvSubtitle: TextView

    // Preview scene pills
    private lateinit var pillDusk: TextView
    private lateinit var pillNight: TextView
    private lateinit var pillDawn: TextView

    // Glass Style
    private lateinit var segClear: TextView
    private lateinit var segFrosted: TextView

    private enum class ColorTarget { TIME, DATE, OUTLINE }
    private var colorTarget = ColorTarget.TIME
    private lateinit var segColorTime: TextView
    private lateinit var segColorDate: TextView
    private lateinit var segColorOutline: TextView

    // Color picker
    private lateinit var layoutSwatches: LinearLayout
    private lateinit var etHex: EditText
    private lateinit var sliderHue: Slider
    private lateinit var sliderSaturation: Slider
    private lateinit var sliderBrightness: Slider
    private var syncingHex = false
    private val swatchColors = intArrayOf(
        0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFFF5A5F.toInt(), 0xFFFF9F43.toInt(),
        0xFFFFD93D.toInt(), 0xFF6BE38F.toInt(), 0xFF4DD8E6.toInt(), 0xFF5B8CFF.toInt(),
        0xFFB184FF.toInt(), 0xFFFF79C6.toInt()
    )

    // Opacity & Fade
    private lateinit var tvDigitOpacity: TextView
    private lateinit var sliderDigitOpacity: Slider
    private lateinit var switchBottomFade: MaterialSwitch
    private lateinit var layoutFadeStrength: LinearLayout
    private lateinit var tvFadeStrength: TextView
    private lateinit var sliderFadeStrength: Slider

    // Date Position
    private lateinit var segDateAbove: TextView
    private lateinit var segDateBelow: TextView
    private lateinit var segDateHidden: TextView

    // Date Format
    private lateinit var layoutDateOptions: LinearLayout
    private lateinit var segFmtShort: TextView
    private lateinit var segFmtFull: TextView
    private lateinit var segFmtNumeric: TextView

    // Date Opacity
    private lateinit var switchLinkDateOpacity: MaterialSwitch
    private lateinit var layoutDateOpacitySlider: LinearLayout
    private lateinit var tvDateOpacity: TextView
    private lateinit var sliderDateOpacity: Slider

    // Time Format
    private lateinit var segTimeSystem: TextView
    private lateinit var segTime12: TextView
    private lateinit var segTime24: TextView

    // Vertical Stretch
    private lateinit var tvStretch: TextView
    private lateinit var sliderStretch: Slider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Default to CANCELED if user backs out while adding a brand-new widget
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val prefsKey = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) appWidgetId else 0
        config = ClockPrefs.load(this, prefsKey)

        setContentView(R.layout.activity_config)
        bindViews()
        wireListeners()
        syncUiFromConfig()

        // Restarts the minute tick if Android stopped it (for example after a force stop)
        ClockWidgetRenderer.updateAll(this)
    }

    private fun bindViews() {
        previewView = findViewById(R.id.preview_view)
        btnApply = findViewById(R.id.btn_apply)
        tvSubtitle = findViewById(R.id.tv_subtitle)

        pillDusk = findViewById(R.id.pill_dusk)
        pillNight = findViewById(R.id.pill_night)
        pillDawn = findViewById(R.id.pill_dawn)

        segClear = findViewById(R.id.seg_clear)
        segFrosted = findViewById(R.id.seg_frosted)

        segColorTime = findViewById(R.id.seg_color_time)
        segColorDate = findViewById(R.id.seg_color_date)
        segColorOutline = findViewById(R.id.seg_color_outline)
        layoutSwatches = findViewById(R.id.layout_swatches)
        etHex = findViewById(R.id.et_hex_color)
        sliderHue = findViewById(R.id.slider_hue)
        sliderSaturation = findViewById(R.id.slider_saturation)
        sliderBrightness = findViewById(R.id.slider_brightness)
        addSwatches()

        tvDigitOpacity = findViewById(R.id.tv_digit_opacity_value)
        sliderDigitOpacity = findViewById(R.id.slider_digit_opacity)
        switchBottomFade = findViewById(R.id.switch_bottom_fade)
        layoutFadeStrength = findViewById(R.id.layout_fade_strength)
        tvFadeStrength = findViewById(R.id.tv_fade_strength_value)
        sliderFadeStrength = findViewById(R.id.slider_fade_strength)

        segDateAbove = findViewById(R.id.seg_date_above)
        segDateBelow = findViewById(R.id.seg_date_below)
        segDateHidden = findViewById(R.id.seg_date_hidden)

        layoutDateOptions = findViewById(R.id.layout_date_options)
        segFmtShort = findViewById(R.id.seg_fmt_short)
        segFmtFull = findViewById(R.id.seg_fmt_full)
        segFmtNumeric = findViewById(R.id.seg_fmt_numeric)

        switchLinkDateOpacity = findViewById(R.id.switch_link_date_opacity)
        layoutDateOpacitySlider = findViewById(R.id.layout_date_opacity_slider)
        tvDateOpacity = findViewById(R.id.tv_date_opacity_value)
        sliderDateOpacity = findViewById(R.id.slider_date_opacity)

        segTimeSystem = findViewById(R.id.seg_time_system)
        segTime12 = findViewById(R.id.seg_time_12)
        segTime24 = findViewById(R.id.seg_time_24)

        tvStretch = findViewById(R.id.tv_stretch_value)
        sliderStretch = findViewById(R.id.slider_stretch)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            val existingIds = getExistingWidgetIds()
            if (existingIds.isNotEmpty()) {
                tvSubtitle.text = getString(R.string.subtitle_edit_all, existingIds.size)
                btnApply.text = getString(R.string.apply_to_all_widgets)
            } else {
                tvSubtitle.text = getString(R.string.subtitle_launcher_mode)
                btnApply.text = getString(R.string.add_widget_to_home)
            }
        } else {
            tvSubtitle.text = getString(R.string.subtitle_configure_widget)
            btnApply.text = getString(R.string.apply_to_widget)
        }
    }

    private fun wireListeners() {
        // Preview backdrop switcher
        pillDusk.setOnClickListener { updateConfig(config.copy(previewScene = PreviewScene.DUSK_RIDGE)) }
        pillNight.setOnClickListener { updateConfig(config.copy(previewScene = PreviewScene.DEEP_NIGHT)) }
        pillDawn.setOnClickListener { updateConfig(config.copy(previewScene = PreviewScene.DAWN_MIST)) }

        // Glass Style
        segClear.setOnClickListener { updateConfig(config.copy(glassStyle = GlassStyle.CLEAR_GLASS)) }
        segFrosted.setOnClickListener { updateConfig(config.copy(glassStyle = GlassStyle.FROSTED_GLASS)) }

        // Color target
        segColorTime.setOnClickListener { selectColorTarget(ColorTarget.TIME) }
        segColorDate.setOnClickListener { selectColorTarget(ColorTarget.DATE) }
        segColorOutline.setOnClickListener { selectColorTarget(ColorTarget.OUTLINE) }
        sliderHue.addOnChangeListener { _, _, fromUser -> if (fromUser) applyHsvSliders() }
        sliderSaturation.addOnChangeListener { _, _, fromUser -> if (fromUser) applyHsvSliders() }
        sliderBrightness.addOnChangeListener { _, _, fromUser -> if (fromUser) applyHsvSliders() }
        etHex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (syncingHex) return
                val digits = s.toString().trim().removePrefix("#")
                if (digits.length != 6) return
                val rgb = digits.toIntOrNull(16) ?: return
                updateConfig(withTargetColor(rgb or -0x1000000), fromHex = true)
            }
        })

        // Digit Opacity
        sliderDigitOpacity.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val pct = value.roundToInt().coerceIn(15, 95)
                val newDateOpacity = if (config.linkDateOpacity) pct else config.dateOpacity
                updateConfig(config.copy(digitOpacity = pct, dateOpacity = newDateOpacity), fromSlider = true)
            }
        }

        // Bottom Horizon Fade
        switchBottomFade.setOnCheckedChangeListener { _, isChecked ->
            if (config.bottomFadeEnabled != isChecked) {
                updateConfig(config.copy(bottomFadeEnabled = isChecked))
            }
        }
        sliderFadeStrength.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                updateConfig(config.copy(bottomFadeStrength = value.roundToInt().coerceIn(0, 100)), fromSlider = true)
            }
        }

        // Date Position (Above / Below / Hidden)
        segDateAbove.setOnClickListener { updateConfig(config.copy(datePosition = DatePosition.ABOVE)) }
        segDateBelow.setOnClickListener { updateConfig(config.copy(datePosition = DatePosition.BELOW)) }
        segDateHidden.setOnClickListener { updateConfig(config.copy(datePosition = DatePosition.HIDDEN)) }

        // Date Format
        segFmtShort.setOnClickListener { updateConfig(config.copy(dateFormat = DateFormatOption.SHORT_DAY_DATE)) }
        segFmtFull.setOnClickListener { updateConfig(config.copy(dateFormat = DateFormatOption.FULL_DAY_DATE)) }
        segFmtNumeric.setOnClickListener { updateConfig(config.copy(dateFormat = DateFormatOption.NUMERIC_DATE)) }

        // Date Opacity Link / Independent Slider
        switchLinkDateOpacity.setOnCheckedChangeListener { _, isChecked ->
            if (config.linkDateOpacity != isChecked) {
                val nextDateOpacity = if (isChecked) config.digitOpacity else config.dateOpacity
                updateConfig(config.copy(linkDateOpacity = isChecked, dateOpacity = nextDateOpacity))
            }
        }
        sliderDateOpacity.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                updateConfig(config.copy(dateOpacity = value.roundToInt().coerceIn(15, 95)), fromSlider = true)
            }
        }

        // Time Format
        segTimeSystem.setOnClickListener { updateConfig(config.copy(timeFormat = TimeFormatOption.SYSTEM)) }
        segTime12.setOnClickListener { updateConfig(config.copy(timeFormat = TimeFormatOption.HOUR_12)) }
        segTime24.setOnClickListener { updateConfig(config.copy(timeFormat = TimeFormatOption.HOUR_24)) }

        // Vertical Stretch (1.0x .. 1.8x)
        sliderStretch.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val step = (value * 10f).roundToInt().coerceIn(10, 18)
                if (step != config.stretchStep) {
                    updateConfig(config.copy(stretchStep = step), fromSlider = true)
                }
            }
        }

        // Apply CTA
        btnApply.setOnClickListener { applyAndClose() }
    }

    private fun updateConfig(next: ClockConfig, fromSlider: Boolean = false, fromHex: Boolean = false) {
        config = next.normalized()
        previewView.setConfig(config)
        updateLabelsAndStates(updateSliders = !fromSlider, updateHex = !fromHex)
    }

    private fun applyHsvSliders() {
        val hsv = floatArrayOf(sliderHue.value, sliderSaturation.value / 100f, sliderBrightness.value / 100f)
        updateConfig(withTargetColor(Color.HSVToColor(hsv)), fromSlider = true)
    }

    private fun selectColorTarget(target: ColorTarget) {
        colorTarget = target
        updateLabelsAndStates(updateSliders = true)
    }

    private fun targetColor(): Int = when (colorTarget) {
        ColorTarget.TIME -> config.textColor
        ColorTarget.DATE -> config.dateColor
        ColorTarget.OUTLINE -> config.dateOutlineColor
    }

    private fun withTargetColor(color: Int): ClockConfig = when (colorTarget) {
        ColorTarget.TIME -> config.copy(textColor = color)
        ColorTarget.DATE -> config.copy(dateColor = color)
        ColorTarget.OUTLINE -> config.copy(dateOutlineColor = color)
    }

    private fun addSwatches() {
        val size = dp(34)
        for (color in swatchColors) {
            val swatch = View(this)
            swatch.layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = dp(10) }
            swatch.contentDescription = hexOf(color)
            swatch.setOnClickListener { updateConfig(withTargetColor(color)) }
            layoutSwatches.addView(swatch)
        }
    }

    private fun updateColorControls(updateSliders: Boolean, updateHex: Boolean) {
        setSegmentActive(segColorTime, colorTarget == ColorTarget.TIME)
        setSegmentActive(segColorDate, colorTarget == ColorTarget.DATE)
        setSegmentActive(segColorOutline, colorTarget == ColorTarget.OUTLINE)

        val current = targetColor()
        for (i in swatchColors.indices) {
            val selected = swatchColors[i] == current
            layoutSwatches.getChildAt(i).background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(swatchColors[i])
                setStroke(dp(if (selected) 3 else 1), if (selected) 0xFF5B8CFF.toInt() else 0xFF747D8C.toInt())
            }
        }
        if (updateSliders) {
            val hsv = FloatArray(3)
            Color.colorToHSV(current, hsv)
            sliderHue.value = hsv[0].roundToInt().coerceIn(0, 360).toFloat()
            sliderSaturation.value = (hsv[1] * 100f).roundToInt().coerceIn(0, 100).toFloat()
            sliderBrightness.value = (hsv[2] * 100f).roundToInt().coerceIn(0, 100).toFloat()
        }
        if (updateHex) {
            syncingHex = true
            etHex.setText(hexOf(current))
            syncingHex = false
        }
    }

    private fun hexOf(color: Int): String = String.format(Locale.US, "#%06X", color and 0xFFFFFF)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun syncUiFromConfig() {
        previewView.setConfig(config)
        updateLabelsAndStates(updateSliders = true)
    }

    private fun updateLabelsAndStates(updateSliders: Boolean, updateHex: Boolean = true) {
        updateColorControls(updateSliders, updateHex)

        // Preview scenes
        setSegmentActive(pillDusk, config.previewScene == PreviewScene.DUSK_RIDGE)
        setSegmentActive(pillNight, config.previewScene == PreviewScene.DEEP_NIGHT)
        setSegmentActive(pillDawn, config.previewScene == PreviewScene.DAWN_MIST)

        // Glass Style
        setSegmentActive(segClear, config.glassStyle == GlassStyle.CLEAR_GLASS)
        setSegmentActive(segFrosted, config.glassStyle == GlassStyle.FROSTED_GLASS)

        // Digit opacity
        tvDigitOpacity.text = getString(R.string.percent_format, config.digitOpacity)
        if (updateSliders) {
            sliderDigitOpacity.value = config.digitOpacity.toFloat()
        }

        // Bottom Horizon Fade
        if (switchBottomFade.isChecked != config.bottomFadeEnabled) {
            switchBottomFade.isChecked = config.bottomFadeEnabled
        }
        layoutFadeStrength.alpha = if (config.bottomFadeEnabled) 1f else 0.4f
        sliderFadeStrength.isEnabled = config.bottomFadeEnabled
        tvFadeStrength.text = getString(R.string.percent_format, config.bottomFadeStrength)
        if (updateSliders) {
            sliderFadeStrength.value = config.bottomFadeStrength.toFloat()
        }

        // Date position
        setSegmentActive(segDateAbove, config.datePosition == DatePosition.ABOVE)
        setSegmentActive(segDateBelow, config.datePosition == DatePosition.BELOW)
        setSegmentActive(segDateHidden, config.datePosition == DatePosition.HIDDEN)

        val dateVisible = config.datePosition != DatePosition.HIDDEN
        layoutDateOptions.visibility = if (dateVisible) View.VISIBLE else View.GONE

        // Date format
        setSegmentActive(segFmtShort, config.dateFormat == DateFormatOption.SHORT_DAY_DATE)
        setSegmentActive(segFmtFull, config.dateFormat == DateFormatOption.FULL_DAY_DATE)
        setSegmentActive(segFmtNumeric, config.dateFormat == DateFormatOption.NUMERIC_DATE)

        // Date opacity
        if (switchLinkDateOpacity.isChecked != config.linkDateOpacity) {
            switchLinkDateOpacity.isChecked = config.linkDateOpacity
        }
        layoutDateOpacitySlider.alpha = if (config.linkDateOpacity) 0.4f else 1f
        sliderDateOpacity.isEnabled = !config.linkDateOpacity
        tvDateOpacity.text = getString(R.string.percent_format, config.effectiveDateOpacity)
        if (updateSliders) {
            sliderDateOpacity.value = config.effectiveDateOpacity.toFloat()
        }

        // Time format
        setSegmentActive(segTimeSystem, config.timeFormat == TimeFormatOption.SYSTEM)
        setSegmentActive(segTime12, config.timeFormat == TimeFormatOption.HOUR_12)
        setSegmentActive(segTime24, config.timeFormat == TimeFormatOption.HOUR_24)

        // Stretch
        tvStretch.text = String.format(Locale.US, "%.1fx", config.stretchFactor)
        if (updateSliders) {
            sliderStretch.value = config.stretchFactor
        }
    }

    private fun setSegmentActive(view: TextView, active: Boolean) {
        view.isSelected = active
        if (active) {
            view.setBackgroundResource(R.drawable.bg_segmented_selected)
            view.setTextColor(getColor(R.color.text_on_active))
        } else {
            view.background = null
            view.setTextColor(getColor(R.color.text_secondary))
        }
    }

    private fun applyAndClose() {
        val manager = AppWidgetManager.getInstance(this)
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            ClockPrefs.save(this, appWidgetId, config)
            ClockWidgetRenderer.updateWidget(this, manager, appWidgetId)

            val resultValue = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(RESULT_OK, resultValue)
            finish()
        } else {
            // Opened directly from launcher icon
            ClockPrefs.save(this, 0, config)
            val existingIds = getExistingWidgetIds()
            if (existingIds.isNotEmpty()) {
                for (id in existingIds) {
                    ClockPrefs.save(this, id, config)
                    ClockWidgetRenderer.updateWidget(this, manager, id)
                }
                Toast.makeText(this, R.string.toast_updated_all, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                // Offer native pin-widget sheet when supported (API 26+)
                val provider = ComponentName(this, ClockWidgetProvider::class.java)
                if (manager.isRequestPinAppWidgetSupported) {
                    val requested = manager.requestPinAppWidget(provider, null, null)
                    if (!requested) {
                        Toast.makeText(this, R.string.toast_add_manually, Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(this, R.string.toast_add_manually, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun getExistingWidgetIds(): IntArray {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, ClockWidgetProvider::class.java)
        return manager.getAppWidgetIds(provider)
    }
}
