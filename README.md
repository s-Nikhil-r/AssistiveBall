# Assistive Ball

A lightweight (~65 KB), zero-dependency Android assistive touch floating ball inspired by classic Realme/ColorOS navigation gestures.

## Gestures
- **Single tap:** Back
- **Double tap:** Recents
- **Long press:** Home
- **Drag:** Move smoothly and snap to the nearest screen edge

## Features
- Live **Bubble Intensity (Opacity)** slider (`15%–100%`)
- Live **Bubble Size** slider (`32 dp–96 dp`)
- Toggleable **Snap to screen edge** and **Haptic feedback**
- **Starts immediately after reboot** (`directBootAware` `AccessibilityService` + `BootReceiver`)
- **Minimal battery & RAM usage** — no external libraries, no polling, no screen-reading permissions (`canRetrieveWindowContent="false"`)
- Adaptive launcher icon + PNG fallbacks for all screen densities

## Build with GitHub Actions (No Laptop Needed)
Every push to `main` (or manual run from the **Actions** tab) compiles, aligns, signs, and uploads `AssistiveBall.apk` as a downloadable artifact in `.github/workflows/build-apk.yml`.

## Build Locally (Windows)
Requires JDK 17 and Android SDK Build-Tools 34 (`android-34`):
```powershell
.\build_apk.ps1
```

## Setup on Android
1. Install `AssistiveBall.apk`.
2. Open **Assistive Ball** → **Enable Accessibility Service** → enable **Assistive Ball**.
3. *(Optional)* Tap **Allow Auto-Start / Ignore Battery Limits** so aggressive battery managers don't stop it after a restart.

## License
MIT License — see [LICENSE](LICENSE).
