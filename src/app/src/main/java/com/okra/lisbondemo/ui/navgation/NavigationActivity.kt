package com.okra.lisbondemo.ui.navgation

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.NaviNotifyData
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.constant.NaviConstants.TYPE_NAVI_END
import com.okra.lisbondemo.constant.NaviConstants.TYPE_NAVI_START
import com.okra.lisbondemo.databinding.ActivityNavigationBinding
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import java.util.Timer
import java.util.TimerTask
import java.util.UUID

/**
 * ナビゲーションアクティビティ
 * Ilensデバイスにナビゲーション情報を送信する機能を提供
 * Navigation Activity
 * Provides functionality to send navigation information to Ilens device
 * 导航活动
 * 提供向Ilens设备发送导航信息的功能
 */
class NavigationActivity : AppCompatActivity() {

    // ViewBindingを使用してレイアウトにアクセス
    // Access layout using ViewBinding
    // 使用ViewBinding访问布局
    private val mBinding by lazy {ActivityNavigationBinding.inflate(layoutInflater)}
    // 接続デバイスのMACアドレス
    // MAC address of connected device
    // 连接设备的MAC地址
    private val mMac by lazy { IlensUtils.getMac() }

    // ナビゲーション通知用タイマー
    // Timer for navigation notifications
    // 导航通知定时器
    private var timer: Timer? = null
    // サンプル道路名リスト
//    private val streets = listOf(
//        "渋谷通り", "青山通り", "表参道", "六本木通り", "新宿通り",
//        "銀座通り", "秋葉原通り", "池袋通り", "中野通り", "品川通り"
//    )
    // ナビゲーション方向指示のリスト
    // List of navigation direction indicators
    // 导航方向指示列表
    private val directions = listOf<Byte>( 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0a)
    // zh
//    private val streets = listOf(
//        "北京路", "南京路", "上海路", "深圳路", "人民路",
//        "世纪大道", "中央大街"
//    )
    // en
    private val streets = listOf(
        "Beijing Road", "Nanjing Road", "Shanghai Road", "Shenzhen Road", "Renmin Road",
        "Century Avenue", "Central Avenue"
    )
    /**
     * アクティビティ作成時の初期化処理
     * Initialization processing when activity is created
     * 活动创建时的初始化处理
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // エッジツーエッジ表示を有効化
        // Enable edge-to-edge display
        // 启用边到边显示
        enableEdgeToEdge()
        setContentView(mBinding.root)
        // ナビゲーション開始通知を送信
        // Send navigation start notification
        // 发送导航开始通知
        sendStart()
        // ビューの初期化
        // Initialize views
        // 初始化视图
        initViews()
    }

    /**
     * ビューの初期化とクリックリスナーの設定
     * Initialize views and set click listeners
     * 初始化视图并设置点击监听器
     */
    private fun initViews() {
        mBinding.apply {
            // ナビゲーション開始ボタン
            // Navigation start button
            // 导航开始按钮
            btnStart.clickWithTrigger {
                startRandomNaviNotify()
            }
            // ナビゲーション停止ボタン
            // Navigation stop button
            // 导航停止按钮
            btnStop.clickWithTrigger {
                stopNaviNotify()
            }
        }
    }

    /**
     * ナビゲーション開始通知を送信
     * Send navigation start notification
     * 发送导航开始通知
     */
    private fun sendStart() {
        naviNotify(
            getString(R.string.str_navi_start),
            getString(R.string.str_speed_0),
            getString(R.string.str_distance_0),
            getString(R.string.str_time_0), TYPE_NAVI_START
        )
    }

    /**
     * ランダムなナビゲーション通知を開始
     * Start random navigation notifications
     * 开始随机导航通知
     */
//    private fun startRandomNaviNotify() {
//        if (timer != null) return  // 重複起動を防止
//
//        timer = Timer()
//        timer?.schedule(object : TimerTask() {
//            override fun run() {
//                // ランダムな距離、道路名、方向を生成
//                val meters = (100..1000 step 100).toList().random()
//                val street = streets.random()
//                val content = "${meters}m後、${street}に入ります"
//
//                naviNotify(content, "${(30..60).random()}","${(1..10).random()}km","${(1..15).random()}分", directions.random())
//            }
//        }, 0, 5000) // 5秒間隔で実行
//    }
    private fun startRandomNaviNotify() {
        if (timer != null) return

        timer = Timer()
        timer?.schedule(object : TimerTask() {
            override fun run() {
                val meters = (100..1000 step 100).toList().random()
                val street = streets.random()
                val content = "${meters}m enter ${street}"

                naviNotify(content, "${(30..60).random()}","${(1..10).random()}km","${(1..15).random()}min", directions.random())
            }
        }, 0, 5000)
    }

    /**
     * ナビゲーション通知を停止
     * Stop navigation notifications
     * 停止导航通知
     */
    private fun stopNaviNotify() {
        timer?.purge()
        timer?.cancel()
        timer = null
    }

    /**
     * ナビゲーション通知をデバイスに送信
     * Send navigation notification to device
     * 发送导航通知到设备
     * @param content ナビゲーション内容
     * @param speed 現在速度
     * @param miles 距離
     * @param time 時間
     * @param direction 方向指示
     * @param content Navigation content / 导航内容
     * @param speed Current speed / 当前速度
     * @param miles Distance / 距离
     * @param time Time / 时间
     * @param direction Direction indicator / 方向指示
     */
    private fun naviNotify(
        content: String?,
        speed: String?,
        miles: String?,
        time: String?,
        direction: Byte
    ) {
        try {
            val naviNotifyData = NaviNotifyData(content, speed, miles, time, direction)
            write(
                naviNotifyData.wrapCmdData(),
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_NAVI_NOTIFY_CHARACTERISTIC
            ) { code ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Log.d("TAGPM", "navi notify success ")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * BLEデバイスにデータを書き込み
     * Write data to BLE device
     * 向BLE设备写入数据
     * @param data 送信データ
     * @param mac MACアドレス
     * @param service サービスUUID
     * @param character 特性UUID
     * @param mWriteRsp 書き込み応答コールバック
     * @param data Transmission data / 发送数据
     * @param mac MAC address / MAC地址
     * @param service Service UUID / 服务UUID
     * @param character Characteristic UUID / 特性UUID
     * @param mWriteRsp Write response callback / 写入响应回调
     */
    private fun write(
        data: ByteArray?,
        mac: String?,
        service: UUID?,
        character: UUID?,
        mWriteRsp: BleWriteResponse?
    ) {
        ClientManager.getClient().write(
            mMac, service, character,
            data, mWriteRsp
        )
    }

    /**
     * アクティビティ破棄時の処理
     * Processing when activity is destroyed
     * 活动销毁时的处理
     */
    override fun onDestroy() {
        super.onDestroy()
        stopNaviNotify()
        naviNotify(
            getString(R.string.str_navi_stop),
            getString(R.string.str_speed_0),
            getString(R.string.str_distance_0),
            getString(R.string.str_time_0), TYPE_NAVI_END
        )
    }
}