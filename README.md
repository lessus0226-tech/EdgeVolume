# Edge Volume

**One lightweight volume utility that adapts to you** — from an invisible edge handle for power users to a high-contrast orb for effortless visibility.

`Android 8.0+ (API 26)` • `Pure Kotlin` • `No AccessibilityService` • `No Internet Permission` • `14 Languages` • `Apache 2.0`

---

## Download Latest APK (No GitHub Account Needed)

- **[Download EdgeVolume-latest.apk](../../releases/latest/download/EdgeVolume-latest.apk)** *(or browse all versions on the [Releases page](../../releases))*

1. Tap the download link above on your Android phone.
2. Open the downloaded **`EdgeVolume-latest.apk`** file.
3. If prompted, allow **Install from this source**, then open **Edge Volume** and grant **Display over other apps**.

---

## Why Edge Volume?

- **Preserve Physical Button Lifespan:** Reduces mechanical wear on hardware volume keys from daily use.
- **One-Handed Ergonomics:** Brings volume control directly to the natural thumb zone on large screens or rugged/thick-cased devices.
- **Adaptive Ergonomics (Inclusive Design):** Switch seamlessly between a nearly invisible **Straight / Curved** edge handle and a high-contrast **Ball** orb with a clear speaker icon and thick contrasting border—ideal for seniors or anyone who prefers high visibility.
- **100% Native System Panel:** Triggers the OS volume UI directly (`ADJUST_SAME | FLAG_SHOW_UI`), keeping OEM features intact (e.g., MIUI Silent Timer, One UI Separate App Sound, automatic In-Call stream).
- **Hardware Lifesaver:** Restores full usability for devices with worn/broken physical buttons and accommodates partially damaged touchscreens via *Tap-to-Dock* or *Free-Floating* placement.

---

## Key Features

- **3 Handle Shapes:**
  - **Curved** *(Default)* — slim at the ends, gently curved in the center as a thumb rest.
  - **Straight** — classic ultra-slim vertical pill.
  - **Ball** — circular orb with a speaker glyph and contrasting outer border, plus an optional **Free-Floating Mode** to drag anywhere on screen.
- **Easy / High-Contrast Preset:** One-tap confirmation preset that configures **Ball (52 dp)**, **Single-Tap**, **85% Opacity**, and **Keyboard Safe Zone**—great for setting up a parent's phone without cluttering the UI for everyday users.
- **4 Color Presets & Realtime Sliders:** `Light`, `Dark`, `Cyan`, and `Amber` presets with realtime width/bulge (`3–20 dp`), height (`40–84 dp`), ball size (`36–64 dp`), and opacity (`0%–90%`) sliders.
- **Configurable Long-Press Drag (`200–550 ms`):** Long-press is required to reposition so scrolling never moves the handle accidentally.
- **Smart Landscape Inheritance:** Landscape automatically inherits Portrait's edge and vertical ratio until manually dragged in Landscape.
- **3-Way Double-Tap Guard (`Off` | `Landscape` | `Always`):** Prevents accidental volume triggers while gaming.
- **Keyboard Safe Zone (Top 60%):** Keeps Portrait placement above the soft keyboard (`12%–60%`), or disable it (`10%–88%`) for damaged upper touchscreens.
- **3-Mode Haptics + Gear (`⚙`) Config:** `Off`, `On`, or `Custom` (5 independent triggers; 1st tap in Double-Tap mode never vibrates).
- **Lockscreen-Private 3-Action Notification:** Uses `IMPORTANCE_MIN` and `VISIBILITY_SECRET` (hidden on PIN/Pattern/Biometric lockscreens) with `Pause`/`Resume` (detaches view completely), `Locate` (collapses shade and flashes for 3s), and `Stop`.
- **Quick Settings Tile:** Native Control Center **Start / Stop** switch.
- **14 Languages (i18n):** English, Indonesian, Japanese, Chinese (Simplified & Traditional), Korean, Russian, Arabic (RTL-safe), Spanish, Portuguese (BR), French, German, Hindi, and Turkish.

---

## Privacy & Permissions

| Permission | Purpose |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Draws the Edge Volume handle/ball over other apps. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the overlay responsive without background polling. |
| `POST_NOTIFICATIONS` | Displays the silent `Pause` / `Locate` / `Stop` control notification (Android 13+). |
| `VIBRATE` | Optional tactile feedback for configured triggers. |

- **Zero `INTERNET` permission** (100% offline).
- **Zero `AccessibilityService`**.
- **Zero `BOOT_COMPLETED`** (manual activation after device reboot).
- **Zero background CPU polling, timers, `UsageStatsManager`, or wake locks**.

---

## OEM Battery Notes (MIUI / HyperOS / ColorOS / One UI)

Because Edge Volume does **not** use `AccessibilityService`, OEM ROMs like MIUI may aggressively kill foreground services when you clear Recents (`X`). Use **Battery Settings** inside the app to set Battery saver to **No restrictions** so the OS can safely restore your handle.

---

## Building & Signing Releases (GitHub Actions)

1. Every push to `main` or tag `v*` runs `.github/workflows/android.yml` and publishes **`EdgeVolume-latest.apk`** to **GitHub Releases**.
2. **Recommended — Enable Persistent Release Signing** (so users can update without uninstalling):
   Generate a keystore once on your PC:
   ```bash
   keytool -genkey -v -keystore edgevolume-release.keystore -alias edgevolume -keyalg RSA -keysize 2048 -validity 10000
   ```
   Encode it to Base64 and add these 4 secrets under **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64`
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS`
   - `KEY_PASSWORD`

   *(If secrets are not set yet, the workflow automatically falls back to building a debug APK so public downloads still work immediately.)*

---

## License

Licensed under the **Apache License 2.0**. Free for personal and commercial use with mandatory copyright/license attribution and notice of changes. See [LICENSE](LICENSE).
