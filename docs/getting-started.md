# Getting Started / 快速开始

**Product / 产品** iLens
**SDK version / SDK 版本** 0.1.0

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

## Prerequisites / 准备工作

**EN** — Before you start, prepare the following:

- the iLens glasses with their charging box, charged and powered on
- an Android phone or tablet running Android 8.0 (API 26) or newer with Bluetooth Low Energy
- JDK 11 and the Android SDK (compileSdk 35) to build the demo project
- the guides in `docs/` for reference

**中文** — 开始前请准备：

- 已充电并开机的 iLens 眼镜及充电盒
- 一台支持低功耗蓝牙、运行 Android 8.0（API 26）及以上系统的手机或平板
- 用于编译演示工程的 JDK 11 与 Android SDK（compileSdk 35）
- 供查阅的 `docs/` 指南

## Step 1 - Build the demo project / 第一步：编译演示工程

**EN** — The demo project in `src/` is a Gradle build with four modules: `app` (demo app with basic tests for every characteristic), `library` (BLE client library), `opus` (Opus audio codec), and `ota` (OTA client used by the demo's upgrade screen). Build it with the bundled wrapper:

**中文** — `src/` 中的演示工程是包含四个模块的 Gradle 工程：`app`（为每个特征值附带基础测试的演示应用）、`library`（BLE 客户端库）、`opus`（Opus 音频编解码）与 `ota`（演示升级界面使用的 OTA 客户端）。使用自带 Wrapper 编译：

```bash
cd src
./gradlew :app:assembleDebug
```

**EN** — The debug APK lands in `src/app/build/outputs/apk/debug/`; the same build is also delivered prebuilt as `examples/app-debug.apk`.

**中文** — 调试版 APK 输出到 `src/app/build/outputs/apk/debug/`；同一构建也以预构建形式随包提供，即 `examples/app-debug.apk`。

## Step 2 - Scan for the glasses / 第二步：搜索眼镜

**EN** — Install the demo APK, enable Bluetooth and start scanning. The glasses advertise with manufacturer specific data `iLens-sw` and a complete local name such as `iLens-5883`; filter on both to find them quickly. See `docs/hardware-integration.md` for the full advertising data layout.

**中文** — 安装演示 APK，开启蓝牙并开始扫描。眼镜广播中的厂商自定义数据为 `iLens-sw`，完整本地名称形如 `iLens-5883`；按这两项过滤可快速找到设备。完整的广播数据布局见 `docs/hardware-integration.md`。

## Step 3 - Connect / 第三步：连接

**EN** — Connect to the glasses over GATT; no pairing or bonding is required. After connecting, the demo requests an MTU of 512. Read the device information service (0x180A) to check the serial number, firmware revision, hardware revision and software revision.

**中文** — 通过 GATT 连接眼镜，无需配对或绑定。连接后演示应用请求 512 字节的 MTU。读取设备信息服务（0x180A）可核对序列号、固件版本、硬件版本与软件版本。

## Step 4 - Send the first command / 第四步：发送第一条指令

**EN** — Every feature is a write to one characteristic of the device configuration service (58211C97-482A-2808-2D3E-228405F1E749) or the custom service (4b329cf2-3816-498c-8453-ee8798502a08). The simplest first command is setting the brightness:

**中文** — 每个功能都是对设备配置服务（58211C97-482A-2808-2D3E-228405F1E749）或自定义服务（4b329cf2-3816-498c-8453-ee8798502a08）中某个特征值的写入。最简单的第一条指令是设置亮度：

```text
Write 462b6a99-3378-4364-9156-48aa972afd98 : 05 00 00 00   (brightness 5, little-endian, 4 octets)
```

**EN** — The glasses echo the change on screen; a successful write response (REQUEST_SUCCESS) confirms it.

**中文** — 写入成功（REQUEST_SUCCESS）后眼镜会在屏幕上显示对应变化。

## Troubleshooting / 常见问题

| Symptom / 现象 | EN | 中文 |
|---|---|---|
| Device not found / 找不到设备 | Verify Bluetooth is on, the glasses are powered on and in range; filter on `iLens-sw` | 确认蓝牙已开启、眼镜已开机且在范围内；按 `iLens-sw` 过滤 |
| Pairing rejected / 配对被拒 | The glasses do not require pairing; connect directly over GATT | 眼镜无需配对，直接通过 GATT 连接 |
| Write fails / 写入失败 | Check the negotiated MTU and retry; large payloads must fit MTU-3 | 检查协商后的 MTU 并重试；大载荷不得超过 MTU-3 |
| Battery reads 0 / 电量读数为 0 | Read the glasses battery characteristic after connecting | 连接后读取眼镜电量特征 |

## Next steps / 下一步

- `docs/hardware-integration.md` - discovery, connection and permissions / 发现、连接与权限
- `docs/api-reference.md` - services, characteristics and command formats / 服务、特征与指令格式
- `docs/firmware-update.md` - OTA transfer over BLE / BLE 上的 OTA 传输
- `examples/` - the demo APK with basic tests for every characteristic / 为每个特征值附带基础测试的演示 APK
- `README.md` - scope of use and how to reach SOTECH support / 使用范围与 SOTECH 技术支持联系方式
