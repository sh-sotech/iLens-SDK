# iLens SDK / iLens 开发包

**Supplier / 供应商** SOTECH
**Product / 产品** iLens
**Version / 版本** 0.1.0
**Updated / 更新时间** 2026-12-16

> **CONFIDENTIAL / 保密**
>
> **EN** This package and its documentation contain SOTECH's confidential information. It is provided to the named customer solely for developing software that works with the iLens module. Copying, forwarding, publishing or reverse-engineering it outside that purpose requires SOTECH's written consent.
>
> **中文** 本开发包及其文档包含 SOTECH 的保密信息，仅向指定客户用于开发与 iLens 模块配套的软硬件。超出该用途的复制、转发、公开或反向工程，须事先取得 SOTECH 书面同意。

## Overview / 概述

**EN** — Integration SDK for the iLens smart glasses. It contains the BLE (Bluetooth Low Energy) protocol reference, the Android demo project that implements it, and a demo APK with basic tests for every characteristic. Use it to build companion apps that push message notifications, navigation prompts, riding/motion data, lyrics, weather, translations, AI chat and text display to the glasses over GATT.

**中文** — 面向 iLens 智能眼镜的集成开发包。包含 BLE（低功耗蓝牙）协议参考、实现该协议的 Android 演示工程，以及为每个特征值都附带基础测试功能的演示 APK。可用它开发配套 App，通过 GATT 向眼镜推送消息通知、导航提示、运动数据、歌词、天气、翻译、AI 聊天与文字显示等内容。

## Materials guide / 资料指引

**EN** — Where to find each part of the SDK:

**中文** — SDK 各组成部分的存放位置：

| Material / 资料 | Location / 位置 | Notes / 说明 |
|---|---|---|
| Android SDK and integration docs / Android SDK 与集成文档 | [`docs/getting-started.md`](docs/getting-started.md), [`docs/hardware-integration.md`](docs/hardware-integration.md), [`docs/api-reference.md`](docs/api-reference.md), [`docs/faq.md`](docs/faq.md) | build steps, discovery, connection, permissions and the full command reference / 编译步骤、发现、连接、权限与完整指令参考 |
| iOS SDK / iOS SDK | not included in this package / 本包不含 iOS SDK | the protocol is platform independent; an iOS sample is not delivered yet, contact SOTECH support / 协议与平台无关，iOS 示例尚未交付，请联系 SOTECH 技术支持 |
| BLE communication protocol specification / 蓝牙 BLE 通信协议规范 | [`docs/api-reference.md`](docs/api-reference.md) | services, characteristics, command formats and transaction examples / 服务、特征、指令格式与交互示例 |
| Sample Android app and source code / 示例 Android 应用及源码 | [`src/`](src/) (buildable project) and [`examples/app-debug.apk`](examples/app-debug.apk) (prebuilt) | modules: app, library, opus, ota / 模块：app、library、opus、ota |
| Firmware update documentation / 固件更新文档 | [`docs/firmware-update.md`](docs/firmware-update.md) | OTA transfer over BLE, resource package before firmware package / BLE 上的 OTA 传输，先资源包后固件包 |

**EN** — The delivered source archive was unpacked and its contents are delivered as the buildable Gradle project under `src/`; the archive file itself is not shipped.

**中文** — 交付的源码压缩包已解包，其内容以 `src/` 下可构建的 Gradle 工程形式交付；压缩包文件本身不随包交付。

## Contents / 目录

| Path / 路径 | EN | 中文 |
|---|---|---|
| `docs/` | Integration guides and the re-typeset protocol editions | 集成指南与重排后的协议文档 |
| `src/` | Android demo project (Gradle; modules: app, library, opus, ota) | Android 演示工程（Gradle；模块：app、library、opus、ota） |
| `libs/` | Prebuilt native libraries from the project (Opus codec) | 工程自带预编译原生库（Opus 编解码） |
| `examples/` | The demo APK built from `src/app` | 由 `src/app` 构建的演示 APK |

## Quick start / 快速开始

1. **EN** Read `docs/getting-started.md`. **中文** 阅读 `docs/getting-started.md`。
2. **EN** Build the demo project from `src/` with the bundled Gradle wrapper (JDK 11, Android SDK platform 35). **中文** 使用自带 Gradle Wrapper 编译 `src/` 演示工程（JDK 11，Android SDK platform 35）。
3. **EN** Install the demo APK (`examples/app-debug.apk`) on an Android 8.0+ phone, enable Bluetooth and scan for the glasses. **中文** 在 Android 8.0+ 手机上安装演示 APK（`examples/app-debug.apk`），开启蓝牙并搜索眼镜。
4. **EN** Connect over GATT and run the basic tests for each characteristic. **中文** 通过 GATT 连接，并运行各特征值的基础测试。
5. **EN** Send your first command following `docs/api-reference.md`. **中文** 按 `docs/api-reference.md` 发送第一条指令。

## Support / 支持

**EN** — Integration questions: Shanghai Sotech Technology Co., Ltd., Service@sotech-vision.com, www.sotech-vision.com.

**中文** — 集成问题请联系 Shanghai Sotech Technology Co., Ltd.：Service@sotech-vision.com，网站 www.sotech-vision.com。

## Use of this package / 使用范围

**EN** — SOTECH grants the receiving customer the right to use this package to develop, test and ship software that operates the iLens module. Nothing in this package transfers any other right: the material stays confidential, it may not be redistributed, and it may not be used to document or reproduce the module itself.

**中文** — SOTECH 授予接收客户使用本开发包开发、测试并发布与 iLens 模块配套软件的权利；除此之外不授予任何其他权利：资料保持保密，不得再分发，也不得用于复制或反向描述模块本身。

## Repository policies / 仓库政策

- **Contributing / 贡献**: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- **Security reporting / 安全报告**: [`SECURITY.md`](SECURITY.md)
- **Community conduct / 社区行为**: [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md)

**EN** — No open-source license is granted by this repository. Unless a separate written agreement is provided, access to the repository does not authorize copying, redistribution or commercial reuse.

**中文** — 本仓库不授予任何开源许可证。除另有书面协议外，访问本仓库不代表授予复制、再分发或商业使用权限。
