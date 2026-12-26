# BRAVIA 视频键

[English](README.md)

适用于兼容 Sony BRAVIA 遥控器的轻量 Android TV 视频键重映射工具。应用仅负责视频键映射。

## 安装及使用

1. 从 [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) 下载 APK 并侧载到电视。
2. 打开「BRAVIA 视频键」，进入「无障碍设置」启用拦截服务。
3. 按下视频键默认打开 Apple TV。主界面显示已保存的映射设置、无障碍服务状态及绑定应用的可用状态。
4. 选择「更换绑定应用」，使用遥控器方向键移动焦点或翻页，按确认键绑定，按返回键取消。
5. 通过「恢复 Apple TV 默认绑定」恢复默认应用。暂停映射或关闭无障碍服务即可恢复原厂视频键行为。
6. 显示语言可选择跟随系统、English 或简体中文。

默认组件为 `com.apple.atve.androidtv.appletv/com.apple.atve.androidtv.appletv.MainActivity`。应用列表支持 `LEANBACK_LAUNCHER` 和 `LAUNCHER`，同一应用优先使用电视启动入口。绑定及映射设置保存在本地，重启后由已授权的无障碍服务自动恢复。

## 1.2 版本变更

- 银灰玻璃风格电视主界面、全屏五列应用选择器、弹窗与通知。
- 区分已保存的映射设置和实际生效状态，显示应用不可用及无障碍授权状态。
- 持久化显示语言设置。
- 无障碍服务仅过滤视频键。

## 实现与隐私

- 使用 Java 和原生 Android 控件，支持遥控器方向键导航。
- 无障碍服务通过 `AccessibilityService.onKeyEvent()` 匹配 KeyCode 203、ScanCode 595，排除游戏手柄和摇杆来源。
- 映射启用时消费 DOWN 和 UP，抑制长按与快速连按。再次启动应用前需至少 800 ms 安静间隔。
- 所有偏好设置存储在本地，无互联网权限、广告、遥测、第三方运行时依赖及屏幕内容读取能力。
- 仅需无障碍授权，无需 Root、Shizuku 或修改系统按键布局。

## 从源码构建

需要与 Gradle 8.13 兼容的 JDK 17 或更高版本、Android SDK Platform 36 及 Build Tools 36.1.0。设置环境中的 `ANDROID_HOME`、`JAVA_HOME`，或使用 Android Studio 配置 SDK。项目使用 Android Gradle Plugin 8.13.2。

```sh
./gradlew :app:assembleDebug
```

Windows 使用 `gradlew.bat`。项目 targetSdk 31，minSdk 26。

GitHub Release APK 使用独立的发布签名。覆盖升级需要相同的签名证书。如果已安装其他签名的版本，需要先卸载，再安装发布版并重新授权无障碍服务。

## 许可

[MIT](LICENSE)
