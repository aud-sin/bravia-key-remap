# BRAVIA 视频键

[English](README.md)

适用于兼容 Sony BRAVIA 遥控器的轻量视频键重映射工具。支持 Android TV 8.0 及以上版本。

## 安装及使用

1. 从 [GitHub Releases](https://github.com/aud-sin/bravia-key-remap/releases/latest) 下载 APK 并安装到电视。
2. 打开「BRAVIA 视频键」，进入「无障碍设置」，启用「BRAVIA 视频键拦截服务」。
3. 默认绑定 Apple TV。映射生效时，按下视频键即可打开已安装的 Apple TV。
4. 选择「更换绑定应用」，可绑定其他已安装且可启动的应用。使用遥控器方向键选择应用，按确认键绑定，按返回键取消。
5. 通过「恢复 Apple TV 默认绑定」恢复默认应用。暂停映射或关闭无障碍服务即可恢复原厂视频键行为。
6. 显示语言可选择跟随系统、English 或简体中文。

绑定及映射设置保存在本地，无障碍服务保持启用时，重启后自动恢复。

## 1.1 版本变更

- 银灰玻璃风格电视主界面、全屏五列应用选择器、弹窗与通知。
- 显示映射是否实际生效，并提示无障碍服务未授权或应用不可用。
- 显示语言设置自动保存。
- 仅映射视频键。

## 隐私与功能说明

- 仅处理视频键，抑制长按或快速连按导致的重复启动。
- 所有设置保存在本地，无互联网权限、广告、遥测或屏幕内容读取能力。
- 仅需无障碍授权，无需 Root 或修改系统按键布局。

## 从源码构建

需要与 Gradle 8.13 兼容的 JDK 17 或更高版本、Android SDK Platform 36 及 Build Tools 36.1.0。设置环境中的 `ANDROID_HOME`、`JAVA_HOME`，或使用 Android Studio 配置 SDK。项目使用 Android Gradle Plugin 8.13.2。

```sh
./gradlew :app:assembleDebug
```

Windows 使用 `gradlew.bat`。项目 targetSdk 31，minSdk 26。

## 许可

[MIT](LICENSE)
