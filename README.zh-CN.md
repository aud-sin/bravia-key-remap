# BRAVIA 视频键

[English](README.md)

适用于兼容 Sony BRAVIA 遥控器的轻量 Android TV 视频键重映射工具。已在运行 Android 12 的 Sony BRAVIA 电视上进行实机测试。

## 安装及使用

1. 从 [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) 下载 APK 并侧载到电视。
2. 打开「BRAVIA 视频键」，进入「无障碍设置」启用拦截服务。若正在使用 Key Mapper 等按键过滤服务，请先关闭其无障碍服务，避免冲突。
3. 视频键默认打开 Apple TV。使用遥控器操作设置界面，可以更换绑定应用、暂停或启用映射、恢复 Apple TV 默认绑定。

1.1 增加与同签名 ATV Diagnostics 0.3.0 的联动。使用实体屏显键在 Apple TV 前台短按切换悬浮窗，进入 Apple TV 时提前启动隐藏采集。暂停映射后屏显键和视频键均恢复原厂行为。

默认组件为 `com.apple.atve.androidtv.appletv/com.apple.atve.androidtv.appletv.MainActivity`。应用列表支持 `LAUNCHER` 和 `LEANBACK_LAUNCHER`，同一应用优先使用电视启动入口。保存的绑定及映射状态会在重启后由已授权的无障碍服务自动恢复。

暂停映射或关闭无障碍服务即可恢复原厂按键行为。也可以通过 ADB 卸载应用：

```sh
adb uninstall local.bravia.keyremap
```

## 实现与隐私

- 使用 Java、原生 Android API 和系统控件，支持简体中文、英文及遥控器操作。
- 无障碍服务使用 `onKeyEvent()` 和 `FLAG_REQUEST_FILTER_KEY_EVENTS` 匹配 KeyCode 203、ScanCode 595，并排除 GAMEPAD 和 JOYSTICK 来源。
- 映射启用时消费 DOWN 和 UP，抑制长按与快速连按。按键释放后需安静间隔至少 800ms 才能再次启动应用。
- 屏显键使用目标电视实测的 KeyCode 165、ScanCode 358。通过窗口状态事件及 Activity 信息识别 Apple TV 前台，使用签名权限保护的显式 Service Intent 控制诊断悬浮窗。仅短按释放触发切换。
- 偏好设置存储在设备本地，无互联网权限、广告、遥测、第三方运行时依赖及屏幕内容读取能力。
- 仅需无障碍授权，无需 Root、Shizuku、修改系统应用或按键映射、持续 ADB 连接。

## 从源码构建

需要与 Gradle 8.13 兼容的 JDK 17 或更高版本、Android SDK Platform 36 及 Build Tools 36.1.0。设置环境中的 `ANDROID_HOME`、`JAVA_HOME`，或使用 Android Studio 配置 SDK。项目使用 Android Gradle Plugin 8.13.2。

```sh
./gradlew :app:assembleDebug :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Windows 使用 `gradlew.bat`。构建依赖已缓存时可以添加 `--offline`。项目 targetSdk 31，minSdk 26，适用于侧载安装。

GitHub Release APK 使用独立的发布签名。如果电视上已经安装过调试签名版本，需要先卸载，再安装发布版并重新授权无障碍服务。

R05 本地联动 APK 与 ATV Diagnostics 现有电视安装使用相同的调试签名，可覆盖升级。两个应用需使用相同签名才能授予联动所需的签名权限。

## 实机测试

在目标电视上使用实体遥控器完成了以下检查：

| 项目 | 结果 |
| --- | --- |
| 视频键启动 Apple TV | 通过 |
| 消除原厂快捷键弹窗 | 通过 |
| 方向键、确认、返回、主页、音量键 | 通过 |
| 更换目标应用并恢复默认 | 通过 |
| 应用列表支持两类启动入口 | 通过 |
| 暂停后恢复原厂行为 | 通过 |
| 长按及快速连按抑制 | 通过 |
| 重启且断开 ADB 后自动恢复映射 | 通过 |

实际 Android KeyEvent 报告的 ScanCode 为 595，source 为 `0x301`。尚未验证实物游戏手柄、更多电视型号及固件版本、电视英文界面。APK 包含简体中文和英文资源。

## 许可

[MIT](LICENSE)
