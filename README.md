# BRAVIA Video Key

[简体中文](README.zh-CN.md)

A lightweight utility for remapping the dedicated Video key on compatible Sony BRAVIA remotes. Requires Android TV 8.0 or later.

## Installation and use

1. Download the APK from [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) and install it on your TV.
2. Open BRAVIA Video Key, go to **Accessibility settings**, and enable **BRAVIA Video Key filter**.
3. The default binding is Apple TV. When mapping is active, the Video key opens Apple TV if it is installed.
4. Choose **Change bound app** to select another launchable app. Use the remote's directional keys to navigate, OK to confirm, and Back to cancel.
5. Use **Restore Apple TV binding** to return to the default app. Pause mapping or disable the accessibility service to restore the original Video key behaviour.
6. The display language can follow the system or be set to English or Simplified Chinese.

Your binding and mapping settings are saved locally and restored after reboot with the accessibility service enabled.

## Version 1.2

- Silver-grey glass-style TV dashboard, full-screen five-column app picker, dialogs and notifications.
- Displays the actual mapping status, including missing apps and accessibility authorization.
- Automatically saves the selected display language.
- Handles only the Video key.

## Privacy and operation

- Handles the Video key only and suppresses repeated launches from long or rapid presses.
- All settings are stored locally. No internet permission, advertising, telemetry or access to screen contents.
- Requires accessibility authorization. No root access or system key-layout modifications are needed.

## Build from source

Use JDK 17 or later compatible with Gradle 8.13, Android SDK Platform 36 and Build Tools 36.1.0. Configure `ANDROID_HOME` and `JAVA_HOME` for your environment or use Android Studio. The project uses Android Gradle Plugin 8.13.2.

```sh
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat`. The app targets API 31 and supports API 26 and later.

## License

[MIT](LICENSE)
