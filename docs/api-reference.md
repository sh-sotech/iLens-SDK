# API Reference / 接口参考

**Product / 产品** iLens

**Source of truth / 依据文档** the protocol editions re-typeset under `docs/`, the demo project in `src/`, and the prebuilt demo APK in `examples/` / 依据文档为 `docs/` 下重排的协议文档、`src/` 演示工程与 `examples/` 预构建演示 APK

> **CONFIDENTIAL / 保密**
>
> **EN** This document contains SOTECH's confidential information and is intended only for designated recipients or companies. Forwarding without SOTECH's consent is strictly prohibited.
>
> **中文** 本文档包含 SOTECH 的保密信息，仅供指定接收方或公司使用。未经 SOTECH 同意，严禁转发。

## Transport / 传输层

**EN** — The glasses speak Bluetooth Low Energy GATT. After connecting, request an MTU of 512; writes with response are used for every command. Multi-byte integers are little-endian unless stated otherwise.

**中文** — 眼镜使用低功耗蓝牙 GATT 通信。连接后请请求 MTU 512；所有指令均使用带响应的写入。除特别说明外，多字节整数均为小端序。

| Item / 项目 | Value / 值 |
|---|---|
| Physical layer / 物理层 | BLE GATT |
| Negotiated MTU / 协商 MTU | 512 |
| Write type / 写入类型 | Write with response / 带响应写入 |
| Byte order / 字节序 | Little-endian / 小端（除字符串外） |

## Services / 服务总览

| Service / 服务 | UUID | Purpose / 用途 |
|---|---|---|
| Device Information / 设备信息 | `0000180A-0000-1000-8000-00805F9B34FB` (`0x180A`) | serial number and revisions / 序列号与版本 |
| Device Configuration / 设备配置 | `58211C97-482A-2808-2D3E-228405F1E749` | name, battery, time, brightness, sleep, weather / 名称、电量、时间、亮度、休眠、天气 |
| Custom / 自定义 | `4b329cf2-3816-498c-8453-ee8798502a08` | notifications, navigation, motion data, file/audio/picture transfer, lyrics, AI chat, text display, translation / 通知、导航、运动数据、文件/音频/图片传输、歌词、AI 聊天、文字显示、翻译 |

## Device Information Service / 设备信息服务

**EN** — Read-only standard characteristics for identification and version checks.

**中文** — 只读标准特征，用于识别与版本核对。

| Characteristic / 特征 | UUID | Description / 说明 |
|---|---|---|
| Serial Number String / 序列号 | `0x2A25` | SN (READ) |
| Firmware Revision / 固件版本 | `0x2A26` | firmware software version (READ) |
| Hardware Revision / 硬件版本 | `0x2A27` | product hardware revision (READ) |
| Software Revision / 软件版本 | `0x2A28` | application software version (READ) |
| Manufacturer Name String / 制造商名称 | `0x2A29` | device manufacturer name (READ) |

## Device Configuration Service / 设备配置服务

| Characteristic / 特征 | UUID | Properties / 属性 | Data / 数据 |
|---|---|---|---|
| Device Name / 设备名称 | `43446626-85f8-432a-871e-ac8c0a57004c` | WRITE | UTF-8 name, recommended ≤ 20 characters |
| Battery Level / 眼镜电量 | `33BD4A32-F763-0391-2820-55610F999AEF` | READ | 0–100 |
| Box Battery Level / 充电盒电量 | `25275D09-7C76-B90E-431C-6719DEAD1046` | READ | 0–100 |
| Battery Level Status / 充电状态 | `B189323F-4BAB-D09C-4E24-DCC5FE65BEF1` | READ | 0 default, 1 charging |
| Current Time / 当前时间 | `54AC7F82-EB87-AA4E-0154-A71D80471E6E` | READ, WRITE | year(2) month(1) day(1) hour(1) minute(1) second(1) dayOfWeek(1) fraction256(1) reason(1) |
| Brightness / 亮度 | `462b6a99-3378-4364-9156-48aa972afd98` | READ, WRITE | 0–100, 4 octets little-endian |
| Sleep Timeout / 休眠时间 | `f1491672-dd25-4322-b3de-20747ae657c4` | READ, WRITE | seconds, 2 octets little-endian |
| Screen Off Time / 熄屏时间 | `09f8e7d6-c5b4-a392-8170-6f5e4d3c2ba1` | READ, WRITE | seconds, 2 octets little-endian; 0 = always-on, 65535 = touch wake, 1–65534 = auto cycle |
| Current Weather / 当前天气 | `c255aa9b-6470-4dd4-8ee8-df4152f0cb87` | WRITE | city, weather, report time, temperature, wind direction, wind power, humidity (UTF-8, NUL-terminated) |
| General Subscription / 通用订阅 | `c1329ce5-b463-31a5-8b78-bd220c1480cd` | WRITE, NOTIFY | page/action subscription and version reads / 页面与动作订阅、版本读取 |

**EN** — The current-time reason byte marks why the time changed: 0x01 manual update, 0x02 external reference, 0x03 time zone change, 0x04 daylight saving change.

**中文** — 当前时间的原因字节标记时间变更原因：0x01 手动更新、0x02 外部参考、0x03 时区变更、0x04 夏令时变更。

## Custom Service - notifications / 自定义服务 - 消息通知

**EN** — Write a notification to the info-notification characteristic. The data area carries type, total length, type length, title length, time length, message length and the payload; app name, title and message are GBK strings NUL-terminated, and the time is the ASCII form `20210422T175301`.

**中文** — 向信息提示特征写入一条通知。数据区携带类型、总长度、类型长度、标题长度、时间长度、信息长度与数据；应用名、标题与信息为带 NUL 结束符的 GBK 字符串，时间为 ASCII 形式 `20210422T175301`。

| Type / 类型 | Meaning / 含义 |
|---|---|
| `0x02` | WeChat / 微信 |
| `0x03` | QQ |
| `0x04` | Incoming call / 来电 |
| `0x05` | SMS / 短信 |
| `0x06` | Test / 测试 |
| `0x07` | Voice parse result / 语音解析回写 |
| `0x08` | Call hang up / 电话挂断 |
| `0x09` | Call answer / 电话接听 |
| `0x34` | WhatsApp |
| `0x40 0x01` / `0x40 0x02` | iOS message alerts on / off / iOS 消息提醒开/关 |

Characteristic UUID: `0eb521eb-127d-4a9f-b4a2-37241250542d` (WRITE)

## Custom Service - navigation / 自定义服务 - 导航提示

**EN** — Write navigation lines to the navigation characteristic: data length, action, three line lengths and the payload. Lines are GBK strings NUL-terminated; the fourth line (remaining time) length is derived from the total minus the other three. The action byte selects the icon: 0x02–0x14 map to navigation icons, 0x15 navigation start, 0x16 navigation end, 0x17 navigation route, 0x18 off route, 0x19 current road.

**中文** — 向导航特征写入导航信息：数据长度、动作、三行长度与数据。各行为带 NUL 结束符的 GBK 字符串；第四行（剩余时间）长度由总长度减去其余三行得到。动作字节选择图标：0x02–0x14 对应导航图标，0x15 导航开始，0x16 导航结束，0x17 导航路书，0x18 偏离导航，0x19 当前道路。

Characteristic UUID: `0d240db6-0e0c-43fe-a250-8244b3989faa` (WRITE)

## Custom Service - motion data / 自定义服务 - 运动数据

**EN** — Motion data uses a TLV (Type-Length-Value) format on the motion-data characteristic. Send a layout command first, then record control, then batches of TLV items. UINT32 items carry a fixed length of 4; string items carry their UTF-8 length including the NUL terminator.

**中文** — 运动数据使用运动数据特征上的 TLV（Type-Length-Value）格式。先发布局指令，再发记录控制，最后批量发送 TLV 数据项。UINT32 数据项长度固定为 4；字符串数据项长度为包含 NUL 结束符的 UTF-8 长度。

Characteristic UUID: `c259c1bd-18d3-c348-b88d-5447aea1b615` (WRITE)

| Command / 指令 | Format / 格式 | Meaning / 说明 |
|---|---|---|
| Set layout / 设置布局 | `00 <mode>` | mode: 0x01 one data, 0x02 two rows, 0x03 three rows, 0x05 five data (classic code table) |
| Record control / 记录控制 | `01 <status>` | status: 0x00 start, 0x01 pause, 0x02 end |
| Motion data / 运动数据 | `02 <TLV>...` | one or more TLV items / 一个或多个 TLV 数据项 |

| Item ID / 数据项 | Meaning / 说明 | Unit / 单位 |
|---|---|---|
| `0x00` | UI sort order / UI 排序 | - |
| `0x01` | Record status / 记录状态 | 0 start, 1 pause, 2 end |
| `0x02` | Calories / 热量消耗 | kcal |
| `0x03` | Sport time / 运动时间 | s |
| `0x04` | Total time / 总时间 | s |
| `0x05` | Pause time / 暂停时间 | s |
| `0x06` | Distance / 运动距离 | m |
| `0x07` | Speed / 速度 | km/h |
| `0x08` | Average sport speed / 平均运动速度 | km/h |
| `0x09` | Average speed / 平均速度 | km/h |
| `0x0A` | Maximum speed / 最大速度 | km/h |
| `0x0B` | Heart rate / 实时心率 | bpm |
| `0x0C` | Average heart rate / 平均心率 | bpm |
| `0x0D` | Maximum heart rate / 最大心率 | bpm |
| `0x0E` | Cadence / 当前踏频 | rpm |
| `0x0F` | Maximum cadence / 最大踏频 | rpm |
| `0x10` | Average cadence / 平均踏频 | rpm |
| `0x11` | Power / 当前功率 | W |
| `0x12` | Maximum power / 最大功率 | W |
| `0x13` | Average power / 平均功率 | W |
| `0x14` | Direction / 当前方向 | 0–3 N/E/S/W, 4–7 NE/SE/SW/NW |
| `0x15` | Road name / 当前路名 | UTF-8, max 127 bytes |

**EN** — Example: speed 33 km/h and heart rate 105 bpm in one batch:

```text
02 07 04 21 00 00 00 0B 04 69 00 00 00
```

**中文** — 示例：一次批量发送速度 33 km/h 与心率 105 bpm：

```text
02 07 04 21 00 00 00 0B 04 69 00 00 00
```

## Custom Service - file transfer / 自定义服务 - 文件传输

**EN** — File transfer (OTA packages, pictures) uses the file-transfer characteristic with notify packets for file info and write packets for the payload. OTA file info notification carries id 0x01, size (4 bytes) and MD5 (32 chars). A data packet carries id 0x02, total count, current index (from 0), data length, payload and CRC16 over all preceding fields. Notifications report success (0x01), failure (0x02) or lost index (0x03, 2 bytes little-endian).

**中文** — 文件传输（OTA 包、图片）使用文件传输特征，通知包报告文件信息，写入包承载数据。OTA 文件信息通知携带 id 0x01、大小（4 字节）与 MD5（32 字符）。数据包携带 id 0x02、总包数、当前包序号（从 0 起）、数据长度、载荷与 CRC16（覆盖其前的全部字段）。通知上报成功（0x01）、失败（0x02）或丢包序号（0x03，2 字节小端）。

Characteristic UUID: `8562cfa2-ce05-f27b-b745-0395a22dd9a3` (NOTIFY, WRITE)

## Custom Service - audio transfer / 自定义服务 - 音频传输

**EN** — Audio transfer notifies the audio file info (id 0x11, size, MD5) and streams packets (id 0x12, total, index, data). Write commands 0x01 and 0x02 start and stop recording.

**中文** — 音频传输先通知音频文件信息（id 0x11，大小、MD5），再流式分包（id 0x12，总数、序号、数据）。写入指令 0x01 开始录音，0x02 结束录音。

Characteristic UUID: `14a45127-f4e6-4cc5-a429-ca2bf56def84` (NOTIFY, WRITE)

## Custom Service - lyrics / 自定义服务 - 歌词

**EN** — Write the song start (id 0x01: song name length, artist length, total seconds), the play end (id 0x02), and lyric lines (id 0x03: progress in seconds, three line lengths and the lyrics).

**中文** — 写入歌曲开始（id 0x01：歌名长度、歌手长度、总秒数）、播放结束（id 0x02）与歌词行（id 0x03：进度秒数、三行长度与歌词）。

Characteristic UUID: `44a6e10d-1b43-5eb2-bf9c-2577ba2c1a86` (WRITE)

## Custom Service - AI chat / 自定义服务 - AI 聊天

**EN** — Commands on the AI-chat characteristic: 0x31 opens a session, 0x32 closes it, 0x33 carries chat data (0x01 user input, 0x02 AI response, each a string length plus UTF-8 data), 0x34 reports a reply error, 0x35/0x36 start and stop recording, 0x37/0x38 mark speaking state, 0x39 stops AI output.

**中文** — AI 聊天特征上的指令：0x31 开启会话，0x32 关闭会话，0x33 携带聊天数据（0x01 用户输入、0x02 AI 回复，均为字符串长度加 UTF-8 数据），0x34 报告回复错误，0x35/0x36 开始/结束录音，0x37/0x38 标记说话状态，0x39 停止 AI 输出。

Characteristic UUID: `71C4264B-5FEF-9FE1-CF6A-19739BFD9828` (WRITE)

## Custom Service - text display / 自定义服务 - 文字显示

**EN** — Text display switches the glasses to a text page: 0xA0 starts (saving the current page), 0xA1 sets the font size (24/30/36/42/48/56 as hex), 0xA2 sets alignment (0x01 left, 0x02 center, 0x03 right), 0xA3 carries text data (0x01 appends with an end flag, 0x02 clears all, 0x03 clears the previous sentence), and 0xAF ends and returns to the saved page. The end flag marks 0x00 as continuing the same sentence and 0x01 as the sentence complete.

**中文** — 文字显示将眼镜切换到文字页：0xA0 开始（保存当前页面），0xA1 设置字号（24/30/36/42/48/56，十六进制），0xA2 设置对齐（0x01 左对齐、0x02 居中、0x03 右对齐），0xA3 携带文本数据（0x01 追加并带结束标志、0x02 清除全部、0x03 清除上一句），0xAF 结束并返回保存的页面。结束标志 0x00 表示同一句继续中，0x01 表示断句完成。

Characteristic UUID: `71C4264B-5FEF-9FE1-CF6A-19739BFD9828` (WRITE)

## Custom Service - translation / 自定义服务 - 翻译

**EN** — Translation opens a session on the same characteristic: 0x20 starts (saving the current page), 0x21 selects single-line mode, 0x22 double-line mode, 0x23 ends and returns. Translation data carries source language, target language, end flag, length (little-endian) and UTF-8 text; language flags are 0x00 Chinese and 0x01 English.

**中文** — 翻译在同一特征上开启会话：0x20 开始（保存当前页面），0x21 单行模式，0x22 双行模式，0x23 结束返回。翻译数据携带源语言、目标语言、结束标志、长度（小端）与 UTF-8 文本；语言标志 0x00 为中文，0x01 为英文。

Characteristic UUID: `71C4264B-5FEF-9FE1-CF6A-19739BFD9828` (WRITE)

## General subscription / 通用订阅

**EN** — Write 0x10 with data 0x01 to read the resource-package version and language; notifications answer with type, length and value (0x01 version, 0x02 language, 0x03 target-language-only mode, 0x04 classic Bluetooth address). Subscriptions report page and action events: pages 0x01 navigation, 0x02 code table, 0x03 translation, 0x04 lyrics, 0x05 AI chat; actions 0x01 click, 0x04 long press, 0x05 swipe left, 0x06 swipe right.

**中文** — 写入 0x10 携带数据 0x01 可读取资源包版本与语言；通知以类型、长度与数值应答（0x01 版本、0x02 语言、0x03 仅显示目标语言、0x04 传统蓝牙地址）。订阅上报页面与动作事件：页面 0x01 导航、0x02 码表、0x03 翻译、0x04 歌词、0x05 AI 聊天；动作 0x01 单击、0x04 长按、0x05 前滑、0x06 后滑。

Characteristic UUID: `c1329ce5-b463-31a5-8b78-bd220c1480cd` (WRITE, NOTIFY)

## Complete transaction example / 完整交互示例

**EN** — Set the brightness to 80, then push a WeChat notification:

**中文** — 设置亮度为 80，然后推送一条微信通知：

```text
# Set brightness 80 (little-endian, 4 octets)
Write 462b6a99-3378-4364-9156-48aa972afd98 : 50 00 00 00
# Response: REQUEST_SUCCESS

# Push a WeChat notification (GBK, NUL-terminated)
Write 0eb521eb-127d-4a9f-b4a2-37241250542d : 02 <len> <tlen> <tlen2> <tlen3> <msglen> <name> <title> <time> <message>
# Response: REQUEST_SUCCESS
```

## Timing / 时序

| Parameter / 参数 | Value / 值 | Notes / 说明 |
|---|---|---|
| Command timeout / 指令超时 | per write response / 以写入响应为准 | retries advised on failure / 失败建议重试 |
| Inter-frame gap / 帧间隔 | none required / 无需间隔 | flow control via write responses / 以写入响应流控 |
| Motion data rate / 运动数据频率 | 100–500 ms recommended / 建议 100–500 ms | higher rates affect BLE performance / 过高影响蓝牙性能 |

## Compatibility / 兼容性

| Protocol revision / 协议版本 | Notes / 说明 |
|---|---|
| v1.0.11 (this edition) | full feature set above / 上述全部功能 |
| v1.0.10 motion data | TLV motion data, backward compatible with the legacy fixed-format interface / TLV 运动数据，与旧固定格式接口向后兼容 |

> **EN** — Protocol revisions are documented in the re-typeset editions under `docs/`. Report any behaviour that differs from this reference to SOTECH support.
>
> **中文** — 协议各版本变更记录见 `docs/` 下重排后的协议文档。若实际行为与本参考不符，请联系 SOTECH 技术支持。
