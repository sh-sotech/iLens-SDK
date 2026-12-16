# FAQ / 常见问题

**Product / 产品** iLens

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

## Can I use this SDK with a different host platform? / 能否用于其他主机平台？

**EN** — Yes. The protocol layer is platform independent: only the demo app and its BLE client library are Android specific. Port the transport to iOS or another stack and keep the GATT services, characteristics and command formats from `docs/api-reference.md`.

**中文** — 可以。协议层与平台无关：仅演示应用与其中的 BLE 客户端库为 Android 专用。将传输层移植到 iOS 或其他协议栈即可，GATT 服务、特征与指令格式以 `docs/api-reference.md` 为准保持不变。

## What is the authority for a value in this package? / 本包中的数值依据是什么？

**EN** — The protocol editions re-typeset under `docs/`, the demo project in `src/`, and the headers and code in the demo APK. If a value here conflicts with the edition in `docs/`, report it to SOTECH support instead of choosing by guess.

**中文** — 以 `docs/` 下重排的协议文档、`src/` 演示工程与演示 APK 中的代码为准。若两处数值不一致，请联系 SOTECH 技术支持，不要自行取舍。

## Can I share this package? / 本开发包能否对外分享？

**EN** — No. It is issued to the named customer for developing software that works with the iLens module; the terms are in `README.md`. Route every request, including a colleague outside the project, through SOTECH support.

**中文** — 不可以。本包仅供指定客户开发与 iLens 模组配套的软件，条款见 `README.md`。任何转交需求（包括项目外的同事）请先联系 SOTECH 技术支持。

## The glasses are not found by the scan / 搜索不到眼镜

**EN** — Confirm Bluetooth is on, the glasses are powered on and near the phone, and filter on the manufacturer data `iLens-sw`. The glasses are connectable without pairing; a scan that only shows the name may miss devices that do not advertise the complete local name.

**中文** — 确认蓝牙已开启、眼镜已开机且靠近手机，并按厂商自定义数据 `iLens-sw` 过滤。眼镜无需配对即可连接；只按名称过滤可能漏掉未广播完整本地名称的设备。

## Motion data does not show on the glasses / 运动数据在眼镜上不显示

**EN** — Send the layout command before the record start, then batches of TLV items on the motion-data characteristic. Keep the update rate between 100 and 500 ms, split large batches to fit the negotiated MTU, and send only the items that changed.

**中文** — 记录开始前先发布局指令，再向运动数据特征批量发送 TLV 数据项。更新频率保持在 100–500 ms 之间，大批量按协商 MTU 拆分，并且只发送发生变化的数据项。

## Do notifications show garbled text? / 通知文字显示乱码

**EN** — The notification, navigation and lyrics payloads are GBK strings NUL-terminated; encode your strings as GBK before writing, and keep the length fields in sync with the payload.

**中文** — 通知、导航与歌词的载荷为带 NUL 结束符的 GBK 字符串；写入前请将字符串编码为 GBK，并保持长度字段与载荷一致。

## How do I upgrade the glasses firmware? / 如何升级眼镜固件？

**EN** — Firmware and resource packages are transferred over the file-transfer characteristic (id 0x01 info, id 0x02 packets with CRC16, notify 0x01 success / 0x02 failure / 0x03 lost index); the full flow is documented in `docs/firmware-update.md`. The demo app in `examples/` contains an upgrade screen that performs the transfer; resource packages are applied before firmware packages. The dedicated upgrade tool and current package versions are not part of this package - contact SOTECH support for them.

**中文** — 固件与资源包通过文件传输特征传输（id 0x01 信息、id 0x02 分包并带 CRC16，通知 0x01 成功 / 0x02 失败 / 0x03 丢包序号）；完整流程见 `docs/firmware-update.md`。`examples/` 中的演示应用包含执行传输的升级界面；应先升级资源包再升级固件包。专用升级工具与当前升级包版本不在本包范围内，请联系 SOTECH 技术支持获取。

## Can I record and play audio? / 可以录音并播放吗？

**EN** — Yes. The audio-transfer characteristic streams Opus-encoded audio: notify the file info (id 0x11), stream packets (id 0x12), and use write commands 0x01/0x02 to start and stop recording. The Opus codec libraries are prebuilt in `libs/`.

**中文** — 可以。音频传输特征流式传输 Opus 编码的音频：先通知文件信息（id 0x11），再流式分包（id 0x12），并用写入指令 0x01/0x02 开始与结束录音。Opus 编解码库已预编译并放在 `libs/`。
