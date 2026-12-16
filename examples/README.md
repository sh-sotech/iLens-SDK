# Examples / 示例

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。


**EN** — This SDK ships one demo project: the Android app that implements the iLens BLE protocol. It is delivered both as source (under `src/`, buildable with the bundled Gradle wrapper) and as a prebuilt debug APK (`app-debug.apk`) with basic tests for every characteristic.

**中文** — 本开发包附带一个演示工程：实现 iLens BLE 协议的 Android 应用。它既以源码形式交付（位于 `src/`，可用自带 Gradle Wrapper 编译），也以预构建的调试 APK（`app-debug.apk`）形式交付，为每个特征值附带基础测试功能。

## Project layout / 工程结构

| Path / 路径 | EN | 中文 |
|---|---|---|
| `src/app/` | Demo app: scan, connect, and a test screen per feature (notifications, navigation, motion data, lyrics, weather, AI chat, text display, translation, audio, pictures, upgrade) | 演示应用：扫描、连接，以及每个功能一个测试页（通知、导航、运动数据、歌词、天气、AI 聊天、文字显示、翻译、音频、图片、升级） |
| `src/library/` | BLE client library (GATT connect, read, write, notify, MTU) used by the app | 应用使用的 BLE 客户端库（GATT 连接、读取、写入、通知、MTU） |
| `src/opus/` | Opus audio codec module with prebuilt native libraries for arm64-v8a, armeabi-v7a, x86 and x86_64 | Opus 音频编解码模块，含 arm64-v8a、armeabi-v7a、x86 与 x86_64 预编译原生库 |
| `src/ota/` | OTA client module used by the demo's upgrade screen | 演示升级界面使用的 OTA 客户端模块 |
| `examples/app-debug.apk` | The prebuilt demo APK | 预构建的演示 APK |

## Build requirements / 编译要求

| Item / 项目 | Value / 值 |
|---|---|
| Host OS / 主机系统 | Windows, macOS or Linux / Windows、macOS 或 Linux |
| JDK / Java 开发包 | 11 |
| Android SDK / Android 开发包 | compileSdk 35, minSdk 26 (Android 8.0+) |
| Gradle / 构建工具 | 8.14 (bundled wrapper) / 8.14（自带 Wrapper） |

**EN** — Build with `cd src && ./gradlew :app:assembleDebug` (use `gradlew.bat` on Windows). The APK lands in `src/app/build/outputs/apk/debug/`.

**中文** — 使用 `cd src && ./gradlew :app:assembleDebug` 编译（Windows 下使用 `gradlew.bat`）。APK 输出到 `src/app/build/outputs/apk/debug/`。

## Running the demo / 运行演示

**EN** — Install the APK on an Android 8.0+ phone, enable Bluetooth, scan for the glasses (filter on `iLens-sw`), connect, and open the test screens. Each screen writes the characteristic documented in `docs/api-reference.md` and shows the write result.

**中文** — 在 Android 8.0+ 手机上安装 APK，开启蓝牙，搜索眼镜（按 `iLens-sw` 过滤），连接后打开各测试页。每个测试页写入 `docs/api-reference.md` 中文档化的特征并显示写入结果。

## Adding your own code / 扩展自己的代码

**EN** — Reuse the BLE client library in `src/library/` and the UUID constants in the demo app's `GlobalConfig`; keep the command formats from `docs/api-reference.md`. Reference the demo activities under `src/app/src/main/java/` for per-feature examples.

**中文** — 复用 `src/library/` 中的 BLE 客户端库与演示应用 `GlobalConfig` 中的 UUID 常量；指令格式以 `docs/api-reference.md` 为准。各功能的完整示例见 `src/app/src/main/java/` 下的演示 Activity。
