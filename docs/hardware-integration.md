# Hardware Integration / 硬件集成

**Product / 产品** iLens

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

## How the glasses are reached / 与眼镜的连接方式

**EN** — The iLens glasses are a Bluetooth Low Energy peripheral. There is no wired interface to the host: all integration happens over GATT. The glasses do not require pairing or bonding; connect directly after scanning.

**中文** — iLens 眼镜是低功耗蓝牙从设备。与主机的连接没有有线接口，集成全部通过 GATT 完成。眼镜无需配对或绑定，扫描后直接连接即可。

## Discovery / 设备发现

**EN** — The glasses advertise a fixed layout. An example advertising data block from the protocol document:

**中文** — 眼镜按固定布局广播。协议文档中的广播数据示例：

```text
02 01 02 02 0A 00 09 FF 69 4C 65 6E 73 2D 73 77 0B 09 69 4C 65 6E 73 2D 35 38 38 33
```

| Field / 字段 | Bytes / 字节 | Meaning / 说明 |
|---|---|---|
| Flags / 标志位 | `02 01 02` | General discoverable, BR/EDR not supported |
| Tx Power / 发射功率 | `02 0A 00` | 0 dBm |
| Manufacturer Specific Data / 厂商自定义数据 | `69 4C 65 6E 73 2D 73 77` = `iLens-sw` | scan filter keyword / 扫描过滤关键字 |
| Complete Local Name / 完整本地名称 | `69 4C 65 6E 73 2D 35 38 38 33` = `iLens-5883` | device name / 设备名称 |

**EN** — Filter scans on the manufacturer data `iLens-sw`; the name suffix identifies the glasses model in use. The scan response carries the device name from the device property.

**中文** — 按厂商自定义数据 `iLens-sw` 过滤扫描；名称后缀标识当前使用的眼镜型号。扫描响应中携带来自设备属性的设备名称。

## Permissions / 权限

**EN** — The demo app requests the permissions below; request the same set in your own app.

**中文** — 演示应用请求以下权限；自研应用请请求同一组权限。

| Android version / 系统版本 | Permissions / 权限 |
|---|---|
| Android 12+ (API 31+) | `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` |
| Android 11 and below / Android 11 及以下 | `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION` |

## Power / 供电与电量

**EN** — The glasses are charged inside the charging box. Battery state is exposed as readable characteristics of the device configuration service: glasses battery (0–100), box battery (0–100), and charging status (0 default, 1 charging). See `docs/api-reference.md` for the UUIDs.

**中文** — 眼镜在充电盒中充电。电量状态以设备配置服务的可读特征暴露：眼镜电量（0–100）、充电盒电量（0–100）与充电状态（0 默认，1 充电中）。UUID 见 `docs/api-reference.md`。

## Display and screen control / 显示与屏幕控制

**EN** — The glasses show a small display. Brightness (0–100) and the sleep timeout (seconds) are writable characteristics; the screen-off time characteristic selects the screen mode: 0 keeps the screen always on, 65535 allows touch wake-up after the sleep timeout, and 1–65534 cycles the screen on and off automatically. The screen-on time defaults to 5 seconds.

**中文** — 眼镜带有一块小型显示屏。亮度（0–100）与休眠时间（秒）为可写特征；熄屏时间特征用于选择屏幕模式：0 表示常亮，65535 表示休眠超时后允许触摸唤醒，1–65534 表示屏幕按周期自动亮灭。亮屏时间默认为 5 秒。

## Design checklist / 集成检查清单

- [ ] EN: Scan filter uses the manufacturer data `iLens-sw` / 中文: 扫描过滤使用厂商自定义数据 `iLens-sw`
- [ ] EN: GATT connect without pairing / 中文: 不经配对直接 GATT 连接
- [ ] EN: MTU 512 requested after connect / 中文: 连接后请求 MTU 512
- [ ] EN: Android 12+ runtime permissions requested / 中文: 已请求 Android 12+ 运行时权限
- [ ] EN: Large payloads split to fit MTU-3 / 中文: 大载荷已按 MTU-3 拆分
