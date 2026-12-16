<p align="center">
	<img src="design/logo-yakuza0-wrapper.png" width="720" alt="Yakuza 0 Wrapper Logo" />
</p>

# Yakuza 0 Wrapper

Yakuza 0 Wrapper is an Android launcher for running Yakuza 0 on phones. It is built on Winlator and packs the settings, controls, and presets that Yakuza 0 needs.

Current version: **v0 Beta** (`com.yakuza0.wrapper`)

## Features

- One-tap launch from a simple home screen.
- Auto-detects the phone hardware and picks a graphics preset.
- Six graphics quality presets, from Performance to Quality.
- 30 FPS and 60 FPS switch on the home screen.
- Touch controls for Yakuza 0, plus gamepad support.
- Locked in-game Winlator menu. The Android back arrow opens a pause menu with **RESUME** and **EXIT TO HOME**.
- Hidden cursor in game.
- Cutscene fix, VSync, and DXVK shader cache for smoother play.
- Works on Adreno, Mali, MediaTek, and Dimensity phones where the driver allows it.

## Installation

1. Download the latest APK from the **Releases** page.
2. Install the APK and open Yakuza 0 Wrapper.
3. Select the folder that holds your game files.
4. Tap **LAUNCH YAKUZA 0**.

Yakuza 0 Wrapper does not include game files. You must own a legal copy of the game and copy its files to your phone.

## Requirements

- Android 8.0 or newer (minSdk 26)
- ARM64 device (arm64-v8a)
- Yakuza 0 PC game files

## Build from source

You need Android Studio or the Android SDK with:

- JDK 17
- Android SDK 34
- NDK 27.0.12077973
- Git (for the submodules)

Steps:

1. Clone the repo with submodules:
   ```
   git clone --recursive <your-repo-url>
   ```
2. Put your `local.properties` file in the project root, or let Android Studio make it. It needs `sdk.dir`.
3. Add the runtime archives to `app/src/main/assets/`. The app needs `imagefs.txz` and a `proton-*.txz` or `wine-*.txz` archive. They are not in the repo because they are large.
   - Option A: use `-PwinlatorSource=<path-or-url>`, for example:
     ```
     gradlew.bat assembleDebug -PwinlatorSource=C:\path\to\winlator.apk
     ```
   - Option B: run `tools/populate-runtime-assets.ps1` or copy the archives into `app/src/main/assets/`.
4. Build the APK:
   ```
   gradlew.bat assembleDebug
   ```
   The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project layout

- `app/` - Android app source, resources, and assets
- `app/src/main/java/com/winlator/cmod/wrapper/` - auto profile, presets, and device detection
- `app/src/main/cpp/` - native code and submodules
- `design/` - logo, icon, and font source files
- `tools/` - helper scripts to fetch runtime assets

## Credits

Yakuza 0 Wrapper is based on Winlator by BrunoSX and the Winlator CMOD project. Many thanks to:

- Wine (winehq.org)
- Box86/Box64 by ptitSeb
- PRoot
- Mesa (Turnip/Zink/VirGL)
- DXVK, VKD3D, and D8VK
- CNC DDraw
- Android GLibc / Winlator community contributors

Yakuza 0 is a trademark of SEGA. This project is not affiliated with SEGA.

## License

MIT License. See [LICENSE](LICENSE).
