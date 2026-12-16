package com.okra.lisbondemo.constant

import java.util.UUID

/**
 * jp:
 * グローバル設定オブジェクト
 * アプリケーション全体で使用される定数とUUIDを定義
 * zh:
 * 全局配置对象
 * 定义应用程序中使用的常量和UUID
 * en:
 * Global Configuration Object
 * Defines constants and UUIDs used in the application
 */
object GlobalConfig {

    const val TYPE_CMD_TOUCH: Byte = 0x01  // タッチコマンドタイプ / 触摸命令类型

    const val TYPE_READ_CALLBACK: Byte = 0x10  // 読み取りコールバックタイプ / 读取回调类型

    // ページID定数 / 页面ID常量
    const val PAGE_ID_NAVI: Byte = 0x01        // ナビゲーションページID / 导航页面ID
    const val PAGE_ID_PERIPHERAL: Byte = 0x02  // ペリフェラルページID / 外设页面ID
    const val PAGE_ID_TARNS: Byte = 0x03       // 翻訳ページID / 翻译页面ID
    const val PAGE_ID_LYRICS: Byte = 0x04      // 歌詞ページID / 歌词页面ID
    const val PAGE_ID_AI: Byte = 0x05          // AIページID / AI页面ID

    // メインサービスUUID / 主服务UUID
    val ILENS_SERVICE: UUID? = UUID.fromString("4b329cf2-3816-498c-8453-ee8798502a08")

    // 設定関連のUUID / 设置相关的UUID
    val ILENS_SETTINGS_SERVICE: UUID = UUID.fromString("58211C97-482A-2808-2D3E-228405F1E749")
    val ILENS_BATTERY_LEVEL: UUID = UUID.fromString("33BD4A32-F763-0391-2820-55610F999AEF")  // バッテリーレベル / 电池电量
    val ILENS_BOX_BATTERY_LEVEL: UUID = UUID.fromString("25275D09-7C76-B90E-431C-6719DEAD1046")  // ボックスバッテリーレベル / 充电盒电池电量
    val ILENS_CMD_CHARACTERISTIC: UUID = UUID.fromString("c1329ce5-b463-31a5-8b78-bd220c1480cd")  // コマンド特性 / 命令特征
    val ILENS_RUNNING_FEATURE_CHARACTERISTIC: UUID = UUID.fromString("43446626-85f8-432a-871e-ac8c0a57004c")  // デバイス動作状態特性 (READ) -- 废弃
    val ILENS_DEVICE_NAME_CHARACTERISTIC: UUID = UUID.fromString("43446626-85f8-432a-871e-ac8c0a57004c")  // 设备名称特征 (READ/WRITE)
    
    /**
     * デバイス動作状態定義
     */
    object DEVICE_RUNNING_STATE {
        const val IDLE = 0x00           // アイドル状態 / 空闲状态
        const val NAVIGATION = 0x01     // ナビゲーション / 导航
        const val TRANSLATION = 0x02    // 翻訳 / 翻译
        const val AI_CHAT = 0x04        // AIチャット / AI聊天
        const val OTA = 0x05            // OTAアップデート / OTA更新
        const val CODE_TABLE = 0x06     // コードテーブル / 码表
        const val LYRICS = 0x09         // 歌詞 / 歌词
        
        fun getName(state: Int): String = when (state) {
            IDLE -> "空闲"
            NAVIGATION -> "导航"
            TRANSLATION -> "翻译"
            AI_CHAT -> "AI"
            OTA -> "OTA"
            CODE_TABLE -> "码表"
            LYRICS -> "歌词"
            else -> "未知"
        }
    }

    val ILENS_AUDIO_CHARACTERISTIC: UUID = UUID.fromString("14A45127-F4E6-4CC5-A429-CA2BF56DEF84") //录音传输特征 / 录音传输特征

    val ILENS_SETTINGS_TIME_CHARACTERISTIC: UUID = UUID.fromString("54AC7F82-EB87-AA4E-0154-A71D80471E6E")  // 時刻設定特性 // 时间设置特征
    val ILENS_BRIGHTNESS_CHARACTERISTIC: UUID = UUID.fromString("462b6a99-3378-4364-9156-48aa972afd98")  // 明度設定特性 / 透明度特征
    val ILENS_OFF_TIME_CHARACTERISTIC: UUID = UUID.fromString("f1491672-dd25-4322-b3de-20747ae657c4")  // スリープ時間設定特性

    val ILENS_WEATHER_CHARACTERISTIC: UUID = UUID.fromString("c255aa9b-6470-4dd4-8ee8-df4152f0cb87")  // 天気特性 / 天气特征
    val ILENS_FILE_CHARACTERISTIC: UUID? = UUID.fromString("8562cfa2-ce05-f27b-b745-0395a22dd9a3")  // ファイル特性 / 文件特征
    val ILENS_MSG_NOTIFY_CHARACTERISTIC: UUID = UUID.fromString("0eb521eb-127d-4a9f-b4a2-37241250542d")  // メッセージ通知特性 / 消息通知特征

    val ILENS_NAVI_NOTIFY_CHARACTERISTIC: UUID = UUID.fromString("0d240db6-0e0c-43fe-a250-8244b3989faa")  // ナビゲーション通知特性 / 导航通知特征
    val ILENS_RIDE_NOTIFY_CHARACTERISTIC: UUID = UUID.fromString("c259c1bd-18d3-c348-b88d-5447aea1b615")  // ライド通知特性 / 骑行通知特征
    val ILENS_TRANS_CHARACTERISTIC: UUID = UUID.fromString("71C4264B-5FEF-9FE1-CF6A-19739BFD9828")  // 翻訳特性 / 翻译特征
    val ILENS_LYRIC_CHARACTERISTIC: UUID = UUID.fromString("44a6e10d-1b43-5eb2-bf9c-2577ba2c1a86")  // 歌詞特性 / 歌词特征

    // ベースUUID文字列 / 基础UUID字符串
    const val BASE_UUID: String = "0000%s-0000-1000-8000-00805F9B34FB"

    /**
     * jp:
     * UUID定義クラス
     * 標準的なBluetoothサービスと特性のUUIDを管理
     * zh:
     * UUID定义类
     * 管理标准蓝牙服务和特征的UUID
     * en:
     * UUID Definition Class
     * Manages UUIDs for standard Bluetooth services and features
     */
    class UUIDS {
        /**
         * サービスUUID定義
         * 服务UUID定义
         * Service UUID Definition
         */
        object SERVICE_UUIDS {
            // バッテリーサービスUUID / 电池服务UUID
            val UUID_SERVICE_BATTERY: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "180F"))
            // デバイス情報サービスUUID / 设备信息服务UUID
            val UUID_SERVICE_DEVICEINFO: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "180A"))
            // 現在時刻サービスUUID / 当前时间服务UUID
            val UUID_SERVICE_CURRENT_TIME: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "1805"))
        }

        /**
         * jp:
         * 特性UUID定義
         * zh:
         * 特征 UUID 定义
         * en:
         * Feature UUID Definition
         */
        object CHARACTER_UUIDS {
            // バッテリーレベル特性UUID / 电池电量特征UUID
            val UUID_CHARATER_BATTERY_LEVEL: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A19"))
            // ハードウェアリビジョン特性UUID / 硬件版本特征UUID
            val UUID_CHARATER_HARDWARE_REVERSION: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A27"))
            // ファームウェアリビジョン特性UUID / 固件版本特征UUID
            val UUID_CHARATER_FIRMWARE_REVERSION: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A26"))
            // シリアル番号特性UUID / 序列号特征UUID
            val UUID_CHARACTER_SERIAL_NUMBER: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A25"))
            // ソフトウェアリビジョン特性UUID / 软件版本特征UUID
            val UUID_CHARATER_SOFTWARE_REVISION: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A28"))
            // 製造者名特性UUID / 制造商名称特征 UUID / Manufacturer name characteristic UUID
            val UUID_CHARATER_MANUFACTURER_NAME: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A29"))
            // 現在時刻特性UUID / 当前时间特征UUID
            val UUID_CHARATER_CURRENT_TIME: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A2B"))
        }

        /**
         * jp:
         * ペリフェラルUUID定義
         * フィットネス関連のサービスと特性
         * zh:
         * 外围设备 UUID 定义
         * 运动健康相关的特征值
         * en:
         * Foreign language configuration UUID
         * Movement health interaction special expedition
         */
        object PERIPHERAL_UUID {
            // ケイデンス特性UUID / 踏频特征UUID
            val UUID_CHARATER_CADENCE: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A5B"))
            // 心拍数特性UUID / 心率特征UUID
            val UUID_CHARACTER_HEART: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A37"))
            // 心拍数サービスUUID / 心率服务UUID
            val UUID_SERVICE_HEART_RATE: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "180D"))
            // スピード・ケイデンスサービスUUID / 速度/踏频服务UUID
            val UUID_SERVICE_SPEED_AND_CADENCE: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "1816"))
            // サイクリングパワーサービスUUID / 自行车功率服务UUID
            val UUID_SERVICE_CYCLING_POWER: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "1818"))
            // CSC測定特性UUID / CSC测量特征UUID
            val UUID_CHARACTER_CSC_MEASUREMENT: UUID =
                UUID.fromString(kotlin.String.format(GlobalConfig.BASE_UUID, "2A5B"))
        }
    }

    /**
     * jp:
     * メッセージタイプ定数
     * 各種通知メッセージのタイプを定義
     * zh:
     * 消息类型常量
     * 各种通知消息类型的定义
     * en:
     * Message type constants
     * Definitions of various notification message types
     */
    object MSG_TYPE {
        //微信:0x02 QQ:0x03 电话:0x04 短信:0x05 测试:0x06 语音解析回写x07
        //电话挂断 0x08 电话接听0x09 WhatsApp:0x34
        // -------------------------
        // WeChat通知 / 微信通知
        const val MSG_TYPE_WX = 0x02
        // QQ通知 / QQ通知
        const val MSG_TYPE_QQ = 0x03
        // 着信通知 / 来电通知
        const val MSG_TYPE_CALL_IN = 0x04
        // SMS通知 / 短信通知
        const val MSG_TYPE_SHORT_MSG = 0x05
        // 语音解析通知
        const val MSG_TYPE_AUDIO_ANALYZE = 0x07
        // 通話終了通知 / 挂断通知
        const val MSG_TYPE_CALL_HANG_UP = 0x08
        // 通話応答通知 / 接听通知
        const val MSG_TYPE_CALL_ANSWER = 0x09
    }
}

