# EdgeVolume

Lightweight, event-driven Android utility that replaces broken physical volume buttons with a **Docked Edge Handle** on the left or right screen edge.

## Key Features
- **Native Volume Panel:** Triggers the system volume UI (`AudioManager.ADJUST_SAME | FLAG_SHOW_UI`) so built-in features like MIUI's silent timer remain accessible.
- **Docked Edge Handle:** Thin, unobtrusive pill docked on the Left or Right edge (never top/bottom no-touch zones).
- **Zero-Polling & Battery Friendly:** 100% event-driven Pure Kotlin + Native Android SDK. No timers, no `UsageStatsManager`, no `AccessibilityService`, no `BOOT_COMPLETED`, and `START_NOT_STICKY`.
- **Intuitive Gestures:**
  - **Tap 1x** (or Double-Tap in Landscape / Always Double-Tap): Opens the native volume panel with subtle haptic feedback.
  - **Long-Press (~450ms):** Vibrates and lets you drag along the vertical rail; crossing the horizontal midpoint switches between Left and Right edges.
  - **Independent Orientation Memory:** Saves Portrait and Landscape positions separately.
- **Notification Control Center (3 Actions):**
  - `Pause` / `Resume` (detaches/re-attaches overlay via `WindowManager.removeViewImmediate`)
  - `Locate` (uses a transparent trampoline Activity to close the shade cleanly and highlights + vibrates the handle for 3 seconds)
  - `Stop` (stops service and removes notification)
- **Lockscreen Suppression:** Uses `Notification.VISIBILITY_SECRET` on both `NotificationChannel` and `NotificationCompat.Builder` (effective on secured lockscreens with PIN/Pattern/Password/Biometrics).
- **Quick Settings Tile:** Optional tile to toggle/pause EdgeVolume from Quick Settings.

## Tech Stack & Build
- **Language:** Pure Kotlin + Native Android SDK
- **SDK:** `minSdk = 26` (Android 8.0), `targetSdk = 34` (Android 14)
- **CI/CD:** GitHub Actions (`.github/workflows/android.yml`) builds `app-debug.apk` automatically on push/PR.

## Permissions
- `SYSTEM_ALERT_WINDOW` (Display over other apps)
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE`
- `POST_NOTIFICATIONS` (Android 13+)
- `VIBRATE`
