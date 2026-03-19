# Notification History App

一个原生 Android 通知历史应用。它使用 `NotificationListenerService` 监听系统通知，把标题、正文、来源应用、渠道 ID、出现时间和移除时间保存到本地 SQLite，方便事后检索。

## Features

- 记录通知来源应用、包名、标题、正文、渠道 ID
- 记录通知发出时间和从通知栏移除的时间
- 所有数据仅保存在本地 SQLite，不依赖网络服务
- 提供历史列表、手动刷新、清空记录和一键跳转授权页
- 针对日常使用做了轻量 UI，适合个人通知留档

## Tech Stack

- Kotlin
- Android ViewBinding
- `NotificationListenerService`
- SQLite via `SQLiteOpenHelper`
- Material 3

## Requirements

- Android 8.0+ (`minSdk 26`)
- Android SDK 34 以上
- JDK 17

## Project Structure

```text
app/src/main/java/com/kongkongyzt/notifyhistory/
├── MainActivity.kt
├── data/
│   ├── NotificationHistoryDatabaseHelper.kt
│   ├── NotificationHistoryRepository.kt
│   └── NotificationModels.kt
├── notifications/
│   └── NotificationCaptureService.kt
└── ui/
    └── NotificationHistoryAdapter.kt
```

## Build

```bash
./gradlew assembleDebug
```

如果本机没有预先配置环境变量，可参考：

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_SDK_ROOT=/path/to/android-sdk
./gradlew assembleDebug
```

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

安装后需要到系统设置中授予通知访问权限，App 才能开始记录通知历史。

## Privacy

- 本项目默认只在设备本地保存通知数据
- 当前代码不会把通知内容上传到远程服务器
- 清空历史只会删除本地数据库中的记录

## GitHub Actions Release

仓库内置了一个 GitHub Actions 工作流：

- 当你在 GitHub 上发布一个 Release 时，会自动构建 APK
- 构建出的 APK 会自动上传到该 Release，供直接下载
- 同一次构建也会把 APK 作为 workflow artifact 保留 14 天

默认行为：

- 如果没有配置签名 secrets，工作流会构建 `debug APK`
- 如果配置了签名 secrets，工作流会构建 `release APK`

可选的仓库 secrets：

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

`ANDROID_KEYSTORE_BASE64` 需要是 keystore 文件的 Base64 文本，例如：

```bash
base64 -i your-release-key.jks | pbcopy
```

## Notes

- 某些 Android ROM 会限制后台监听或安装流程，测试时可能需要手动确认授权
- 如果桌面图标没有立即刷新，通常是启动器缓存问题，稍后会自动更新
