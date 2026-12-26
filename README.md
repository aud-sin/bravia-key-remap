# BRAVIA Video Key

[简体中文](README.zh-CN.md)

A lightweight Android TV utility for remapping the dedicated Video key on compatible Sony BRAVIA remotes. It handles only the Video key.

## Installation and use

1. Download the APK from [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) and sideload it on your TV.
2. Open BRAVIA Video Key and enable its service in **Accessibility settings**.
3. Press the Video key to open Apple TV. The settings screen shows the saved mapping preference, accessibility service status, and whether the binding is available.
4. Choose **Change bound app** to browse installed apps. Use the remote's directional keys to move between tiles or pages, OK to bind, and Back to cancel.
5. Use **Restore Apple TV binding** to return to the default app. Pause mapping or disable the accessibility service to restore the original Video key behaviour.
6. The display language can follow the system or be set to English or Simplified Chinese.

The default binding is `com.apple.atve.androidtv.appletv/com.apple.atve.androidtv.appletv.MainActivity`. The picker includes both `LEANBACK_LAUNCHER` and `LAUNCHER` activities and prefers TV launchers when an app has both. The binding and mapping preference are saved locally and restored when Android reconnects the authorized accessibility service after reboot.

## Version 1.2

- Silver-grey glass-style TV dashboard, full-screen five-column app picker, dialogs and notifications.
- Separate saved mapping preference and effective status, including missing apps and accessibility authorization.
- Persistent display language selection.
- Video-key-only accessibility filtering.

## Implementation and privacy

- Java and native Android views, with directional remote navigation.
- `AccessibilityService.onKeyEvent()` matches Android KeyCode 203 and Linux ScanCode 595. Gamepad and joystick sources are excluded.
- Mapped presses consume both DOWN and UP, with repeat and rapid-press suppression and an 800 ms quiet interval before another launch.
- All preferences are stored locally. The app has no internet permission, advertising, telemetry, third-party runtime libraries or screen-content retrieval.
- Only accessibility authorization is required. Root, Shizuku and system key-layout modifications are unnecessary.

## Build from source

Use JDK 17 or later compatible with Gradle 8.13, Android SDK Platform 36 and Build Tools 36.1.0. Configure `ANDROID_HOME` and `JAVA_HOME` for your environment or use Android Studio. The project uses Android Gradle Plugin 8.13.2.

```sh
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat`. The app targets API 31 and supports API 26 and later.

The GitHub Release APK uses a dedicated release signing key. Upgrades require the same signing certificate. If a differently signed build is installed, uninstall it before installing the release APK and re-enable the accessibility service.

## License

[MIT](LICENSE)
