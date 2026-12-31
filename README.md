# GlassTall Clock

A lightweight, standalone native Android home-screen clock & date widget (**minSdk 26**, **targetSdk 35**) built in Kotlin with a tall, ultra-condensed translucent glass aesthetic.

![GlassTall Clock Preview](docs/preview.png)

> **Download APK:** Grab the latest shrunk, installable APK from the [Releases](https://github.com/Avistatic/GlassTallClock/releases) page.

## Highlights

- **Ultra-tall condensed glass typography**: Custom optically compensated stretched variants (`1.0x`–`1.8x` in `res/font/clock_tall_*.ttf`, ~4 KB each) derived from Google OFL **Big Shoulders Display** with tight vertical metrics and perfectly centered circular colon dots, paired with **Barlow Condensed SemiBold** (`res/font/barlow_condensed_semibold.ttf`) for the date line.
- **Two Glass Styles**:
  - **Mild Clear Glass**: Semi-transparent digits (15%–95%) with a gentle top-to-bottom alpha gradient.
  - **Frosted Glass**: Translucent body with grain, diagonal sheen, inner glow, bright rim and soft shadow. It is painted on the digits; a widget cannot blur the wallpaper behind it.
- **Any Color**: Separate colors for the time, date text and date outline, using swatches, hex code, or Hue / Saturation / Brightness sliders.
- **Bottom Horizon Fade**: Optional smooth fade along the bottom of the digits.
- **Flexible Date Placement**: Above, below, or hidden, in three formats, with linked or independent opacity.
- **Live Preview**: Drawn by the same code as the widget, over *Dusk*, *Night*, and *Dawn* scenes.

## How It Updates

Launchers do not load an app's bundled fonts in widget layouts, so the app draws the clock into a bitmap itself.

- A non-wakeup alarm redraws it at the start of each minute while the phone is awake. It never wakes a sleeping phone.
- Permissions: exact alarm only. No services, network, location or storage.
- If the time lags on your phone, set the app's battery usage to **Unrestricted**.

## Building

```bash
cd GlassTallClock
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
