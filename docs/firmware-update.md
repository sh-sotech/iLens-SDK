# Firmware Update / 固件更新

**Product / 产品** iLens

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

## How the glasses are updated / 眼镜的升级方式

**EN** — Firmware and resource packages are transferred to the glasses over BLE, on the file-transfer characteristic of the custom service. The flow is: notify the file info, stream the package in numbered packets with CRC16, then act on the device's notifications. Resource packages are applied before firmware packages.

**中文** — 固件与资源包通过 BLE 传输，走自定义服务的文件传输特征。流程为：先通知文件信息，再按带序号的分包流式传输（附 CRC16），最后根据设备通知执行后续动作。资源包应在固件包之前应用。

## Transfer protocol / 传输协议

Characteristic UUID: `8562cfa2-ce05-f27b-b745-0395a22dd9a3` (NOTIFY, WRITE)

| Packet / 包 | Direction / 方向 | Format / 格式 | Meaning / 说明 |
|---|---|---|---|
| File info / 文件信息 | device NOTIFY | `0x01` size(4) md5(32) | package size in bytes and its MD5 / 升级包字节数与 MD5 |
| Data packet / 数据包 | host WRITE | `0x02` total(2) index(2) data length(2) data(n) crc16(2) | total packet count, current index from 0, payload, CRC16 over all preceding fields / 总包数、当前序号（从 0 起）、载荷、CRC16（覆盖其前全部字段） |
| Result / 结果 | device NOTIFY | `0x01` success, `0x02` failure, `0x03` lost index(2, little-endian) | upgrade outcome or the lost packet index / 升级结果或丢包序号 |

**EN** — Split the package so every packet fits the negotiated MTU minus 3 bytes. On a lost-index notification, retransmit that index before continuing.

**中文** — 每个分包不得超过协商 MTU 减 3 字节。收到丢包通知后，先补传该序号再继续。

## Package order / 升级顺序

**EN** — Apply the resource package first, then the firmware package. Verify the MD5 from the file-info notification against the package before starting.

**中文** — 先升级资源包，再升级固件包。开始传输前，请核对文件信息通知中的 MD5 与升级包一致。

## Scope of this package / 本包的覆盖范围

**EN** — This package documents the BLE transfer protocol and ships the demo app with an upgrade screen that performs the transfer. The dedicated upgrade tool, the current firmware and resource packages, and their version numbers are not part of this package; contact SOTECH support to obtain them.

**中文** — 本包说明 BLE 传输协议，并附带带升级界面、可执行传输的演示应用。专用升级工具、当前固件与资源包及其版本号不在本包范围内；请向 SOTECH 技术支持索取。
