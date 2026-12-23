# BRAVIA Video Key

[简体中文](README.zh-CN.md)

A lightweight Android TV utility for remapping the dedicated Video key on compatible Sony BRAVIA remotes. Tested on Sony BRAVIA running Android 12.

## Installation and use

1. Download the APK from [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) and sideload it on your TV.
2. Open **BRAVIA Video Key** and enable its service in **Accessibility settings**. Disable other key-filtering services, such as Key Mapper, to avoid conflicts.
3. Press the Video key to open Apple TV. Use the settings screen with the TV remote to choose another app, pause or enable mapping, or restore the Apple TV binding.

The default binding is `com.apple.atve.androidtv.appletv/com.apple.atve.androidtv.appletv.MainActivity`. The app picker includes both `LAUNCHER` and `LEANBACK_LAUNCHER` activities and prefers TV launchers when an app has both. The saved binding and mapping status are restored automatically when Android reconnects the authorized accessibility service after reboot.

To return to the original Video key behavior, pause mapping or disable the service. To uninstall via ADB:

```sh
adb uninstall local.bravia.keyremap
```

## Implementation and privacy

- Uses Java and native Android APIs, with English and Simplified Chinese settings navigable via a TV remote.
- `AccessibilityService.onKeyEvent()` with `FLAG_REQUEST_FILTER_KEY_EVENTS` matches Android KeyCode 203 and Linux ScanCode 595. Gamepad and joystick sources are excluded.
- Consumes both DOWN and UP for mapped presses. Long presses and rapid consecutive presses are suppressed, with an 800 ms quiet interval before another launch.
- Stores preferences on the device. No internet permission, advertising, telemetry, third-party runtime libraries, or screen-content retrieval.
- Requires only Android accessibility authorization. Root, Shizuku, modification of system apps or key layouts, and a persistent ADB connection are unnecessary.

## Build from source

Requirements include JDK 17 or later compatible with Gradle 8.13, Android SDK Platform 36, and Build Tools 36.1.0. Set `ANDROID_HOME` and `JAVA_HOME` for your environment or configure them in Android Studio. The Gradle wrapper uses Android Gradle Plugin 8.13.2.

```sh
./gradlew :app:assembleDebug :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, run `gradlew.bat` instead of `./gradlew`. A cached environment can use `--offline`. The project targets API 31 and supports API 26 and later. It is intended for sideloading.

The GitHub Release APK uses a dedicated release signing key. If a debug-signed build is already installed, uninstall it first and re-enable the accessibility service after installing the release APK.

## Compatibility and validation

The following checks passed on the tested television using its physical remote:

| Check | Result |
| --- | --- |
| Video key opens Apple TV | Passed |
| Sony shortcut toast suppressed | Passed |
| Directional, OK, Back, Home and volume keys | Passed |
| Alternate target and default restoration | Passed |
| Standard and Leanback app picker entries | Passed |
| Original shortcut restored when paused | Passed |
| Long press and rapid press suppression | Passed |
| Mapping restored after reboot with ADB disconnected | Passed |

The actual Android event reports ScanCode 595 and source `0x301`. Physical gamepad compatibility, additional TV models and firmware versions, and the English TV interface have not been tested. The APK contains English and Simplified Chinese resources.

## License

[MIT](LICENSE)
