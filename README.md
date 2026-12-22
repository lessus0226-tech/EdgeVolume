# Edge Volume

- **Android 8.0+ (API 26+)** | **Kotlin** | **No AccessibilityService** | **No Internet Permission** | **Apache 2.0**

A lightweight, native-first ergonomic edge volume handle for Android.

---

## Why Edge Volume?

Edge Volume is built as an everyday ergonomic utility as well as a hardware helper:

1. **Preserve Physical Button Lifespan:** Reduces mechanical wear on hardware volume keys from daily use.
2. **One-Handed Ergonomics:** Brings volume control directly to the natural thumb zone on large screens or thick-cased devices (Left or Right edge).
3. **100% Native System Panel:** Calls the OS volume UI directly (`AudioManager.ADJUST_SAME | FLAG_SHOW_UI`), keeping OEM features intact (MIUI Silent Timer, One UI Separate App Sound, automatic In-Call volume stream during phone/VoIP calls).
4. **Hardware & Touchscreen Lifesaver:** Restores full usability for devices with worn or broken physical buttons and accommodates partially damaged touchscreens via **Tap-to-Dock**.

---

## Key Features

- **Tap-to-Dock + Use Last Position:** Tap anywhere on the screen to dock the handle to the nearest Left or Right edge; subsequent launches offer `Use Last Position`.
- **Smart Landscape Inheritance:** Rotating to Landscape inherits your Portrait edge and vertical ratio until you explicitly drag the handle in Landscape.
- **3-Way Double-Tap Guard:** Choose `Off`, `Landscape` (default, prevents accidental taps while gaming), or `Always`.
- **60% Keyboard Safe Zone:** `Keep above Keyboard (Top 60%)` keeps the Portrait handle above the typing zone by default, or opens to `10%–88%` when disabled.
- **0%–90% Realtime Sliders:** Adjust handle thickness (`3–10 dp`), height (`40–84 dp`), and opacity (`0%–90%`) in realtime.
- **3-Mode + Gear Custom Haptics:** Choose `Off`, `On`, or `Custom` (default). Tap the Gear (`⚙`) icon to configure 5 independent haptic triggers (the 1st tap in Double-Tap mode never vibrates).
- **Lockscreen-Private 3-Action Notification:** `Pause` / `Resume` (`removeViewImmediate`), `Locate` (shade-collapsing trampoline + 3-second visual beacon), and `Stop`. Hidden on secured lockscreens via `VISIBILITY_SECRET`.
- **Quick Settings Start/Stop Tile:** Toggle Edge Volume completely ON or OFF from Control Center, or long-press the tile to open settings.
- **Manual Dark / Light Mode:** Defaults to Dark Mode with a manual header toggle independent of system theme.

---

## Privacy & Permissions

Edge Volume is **100% offline and event-driven**: zero `INTERNET` permission, zero `AccessibilityService`, zero `BOOT_COMPLETED` autostart, and zero background CPU polling, timers, `UsageStatsManager`, or wake locks.

| Permission | Purpose |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Displays the docked edge handle and Tap-to-Dock overlay over other apps. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the overlay service running reliably while active or paused. |
| `POST_NOTIFICATIONS` | Shows the silent 3-action control center notification on Android 13+. |
| `VIBRATE` | Provides optional tactile feedback for drag unlock, edge snap, and locate beacon. |

---

## OEM Battery Notes (MIUI / HyperOS / ColorOS / One UI)

Because Edge Volume intentionally avoids `AccessibilityService` and background polling, OEM battery managers can aggressively stop foreground services when you tap **Clear All (`X`)** in Recents.

- Open **Battery Settings** from inside the app and set Battery saver to **No restrictions** (MIUI / HyperOS) or **Unrestricted** (One UI / Pixel / ColorOS).
- When `No restrictions` is enabled, clearing Recents will not permanently drop your docked handle or re-trigger Tap-to-Dock.

---

## Building from Source

### Cloud Build (GitHub Actions)
1. Push this repository to GitHub on branch `main`.
2. Open the **Actions** tab and wait for **Android CI Build** (`.github/workflows/android.yml`) to complete.
3. Download **`EdgeVolume-debug-apk`** from the workflow run's **Artifacts** section.

> **Upgrade Note:** Ephemeral GitHub Actions runners generate a fresh debug signing key per run. When upgrading from an older debug build, uninstall the previous debug APK first (unless configured with a persistent release keystore).

### Local Build
```bash
gradle assembleDebug --stacktrace
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

Licensed under the **Apache License 2.0**. Free for personal and commercial use with mandatory copyright/license attribution and notice of changes. See [`LICENSE`](LICENSE) for details.
