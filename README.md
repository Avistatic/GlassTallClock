# GlassTall Clock

A lightweight, standalone native Android home-screen clock & date widget (**minSdk 26**, **targetSdk 35**) built in Kotlin with a tall, ultra-condensed translucent glass aesthetic and a strict zero-battery-drain architecture.

![GlassTall Clock Preview](docs/preview.png)

> **Download APK:** Grab the latest shrunk, installable APK from the [Releases](https://github.com/Avistatic/GlassTallClock/releases) page.

## Highlights

- **Ultra-tall condensed glass typography**: Custom optically compensated stretched variants (`1.0x`–`1.8x` in `res/font/clock_tall_*.ttf`, ~4 KB each) derived from Google OFL **Big Shoulders Display** with tight vertical metrics and perfectly centered circular colon dots, paired with **Barlow Condensed SemiBold** (`res/font/barlow_condensed_semibold.ttf`) for the date line.
- **Two Glass Styles**:
  - **Mild Clear Glass**: Semi-transparent white digits (15%–95%) with a gentle top-to-bottom alpha gradient.
  - **Frosted Glass**: Cool white-tinted digits with a soft outer drop shadow and subtle top-left specular inner-edge highlight (`shadowColor`/`shadowRadius` + layered rim `<TextClock>`).
- **Bottom Horizon Fade**: Optional smooth linear alpha fade along the bottom ~28% of the digits using 9 vertically clipped native `<TextClock>` bands solved with exact `SRC_OVER` compositing—no dark smudges, no live shaders, works over *any* wallpaper.
- **Flexible Date Placement**: Dedicated RemoteViews XML layouts for **Date Above Time**, **Date Below Time**, and **Hidden**, with `EEE, dd MMM`, `EEEE, MMM d`, and `dd/MM/yyyy` formats plus linked or independent Date Opacity and System / 12h / 24h time format.
- **Live Wallpaper Preview**: Interactive configuration activity with built-in *Dusk*, *Night*, and *Dawn* mountain-horizon preview scenes and instant live updates before tapping **Apply to Widget**.

## Strict Zero-Drain Architecture

- **Zero `<uses-permission>` entries** in `AndroidManifest.xml` (fully offline, zero network/location/storage/notification/alarm permissions).
- **Zero services, alarms, workers, or timers** (no foreground service, `AlarmManager`, `SCHEDULE_EXACT_ALARM`, `WorkManager`, `JobScheduler`, or `Handler` loops).
- **Native `<TextClock>` only**: The Android launcher/system process handles minute ticks natively once per minute—no seconds display, no wake-locks, Doze-mode safe on Motorola Hello UI / MyUX, MIUI, ColorOS, One UI, and Pixel Launcher.
- **`android:updatePeriodMillis="0"`**: `AppWidgetManager.updateAppWidget()` runs only when saving settings, placing, or resizing the widget.
- **Per-widget persistence**: `SharedPreferences` keyed by `appWidgetId`, automatically cleaned up in `onDeleted`.

## Building

```bash
cd GlassTallClock
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
