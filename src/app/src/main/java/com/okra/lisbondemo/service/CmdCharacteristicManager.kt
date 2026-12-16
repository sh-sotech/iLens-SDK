package com.okra.lisbondemo.service

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.lifecycle.LifecycleOwner
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleNotifyResponse
import com.inuker.bluetooth.library.connect.response.BleUnnotifyResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.utils.SPUtils
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/**
 * ILENS_CMD_CHARACTERISTIC 統合購読マネージャー
 * 
 * アプリ全体で一度だけ購読し、各Activityは必要時にリスナーを登録/解除する
 * 
 * 使用方法:
 * 1. MainActivity.onCreate() で observeAndSubscribe() を呼ぶ
 * 2. 各Activityで addListener() / removeListener() を使用
 * 
 * サポートするコマンド:
 * - 0x10: 読み取り応答
 * - 0x20: 書き込み応答
 * - 0x80: タッチイベント
 */
object CmdCharacteristicManager {
    
    private const val TAG = "CmdCharacteristicManager"
    
    // タッチイベントコマンド
    private const val CMD_TOUCH_EVENT: Byte = 0x80.toByte()
    
    // タッチイベント種類（プロトコル v0.0.8）
    private const val TOUCH_SINGLE_CLICK = 0x40
    private const val TOUCH_DOUBLE_CLICK = 0x41
    private const val TOUCH_SWIPE_FORWARD = 0x42
    private const val TOUCH_SWIPE_BACKWARD = 0x43
    private const val TOUCH_LONG_PRESS = 0x44
    
    // ページID定義 (文字列リソースIDを使用)
    private val pageNameResIds = mapOf(
        0x01 to R.string.touch_page_time,
        0x02 to R.string.touch_page_navigation,
        0x03 to R.string.touch_page_code_table,
        0x04 to R.string.touch_page_translation,
        0x05 to R.string.touch_page_lyrics,
        0x06 to R.string.touch_page_ai_chat,
        0x07 to R.string.touch_page_gif_text,
        0x08 to R.string.touch_page_ebike
    )
    
    // タッチ種類定義 (文字列リソースIDを使用)
    private val touchNameResIds = mapOf(
        TOUCH_SINGLE_CLICK to R.string.touch_single_click,
        TOUCH_DOUBLE_CLICK to R.string.touch_double_click,
        TOUCH_SWIPE_FORWARD to R.string.touch_swipe_forward,
        TOUCH_SWIPE_BACKWARD to R.string.touch_swipe_backward,
        TOUCH_LONG_PRESS to R.string.touch_long_press
    )
    
    private var isSubscribed = false
    private var applicationContext: Context? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    
    // デバウンス用（タッチイベント）
    private var lastTouchEventHash = 0
    private var lastTouchEventTime = 0L
    private const val TOUCH_DEBOUNCE_MS = 500L
    
    /**
     * 汎用Notifyリスナー
     * 各Activityはこのインターフェースを実装してデータを受信
     */
    interface CmdNotifyListener {
        /**
         * Notifyデータを受信
         * @param data 受信したバイト配列
         */
        fun onCmdNotify(data: ByteArray)
    }
    
    /**
     * タッチイベント専用リスナー
     */
    interface TouchEventListener {
        fun onTouchEvent(pageId: Int, touchEvent: Int, pageName: String, touchName: String)
    }
    
    // スレッドセーフなリスナーリスト
    private val cmdListeners = CopyOnWriteArrayList<CmdNotifyListener>()
    private val touchListeners = CopyOnWriteArrayList<TouchEventListener>()
    
    /**
     * 汎用リスナーを追加
     */
    fun addListener(listener: CmdNotifyListener) {
        if (!cmdListeners.contains(listener)) {
            cmdListeners.add(listener)
            Timber.d("$TAG: Added CmdNotifyListener, total=${cmdListeners.size}")
        }
    }
    
    /**
     * 汎用リスナーを削除
     */
    fun removeListener(listener: CmdNotifyListener) {
        cmdListeners.remove(listener)
        Timber.d("$TAG: Removed CmdNotifyListener, total=${cmdListeners.size}")
    }
    
    /**
     * タッチイベントリスナーを追加
     */
    fun addTouchListener(listener: TouchEventListener) {
        if (!touchListeners.contains(listener)) {
            touchListeners.add(listener)
            Timber.d("$TAG: Added TouchEventListener, total=${touchListeners.size}")
        }
    }
    
    /**
     * タッチイベントリスナーを削除
     */
    fun removeTouchListener(listener: TouchEventListener) {
        touchListeners.remove(listener)
        Timber.d("$TAG: Removed TouchEventListener, total=${touchListeners.size}")
    }
    
    /**
     * 接続状態を監視し、接続時に自動購読
     * MainActivity.onCreate() で呼び出す
     */
    fun observeAndSubscribe(context: Context, lifecycleOwner: LifecycleOwner) {
        applicationContext = context.applicationContext
        Timber.i("$TAG: ===== observeAndSubscribe called =====")
        Timber.i("$TAG: State: isSubscribed=$isSubscribed, isSubscribing=$isSubscribing")
        
        // 既に接続済みの場合は即座に購読
        val currentStatus = GlobalStatus.bluetoothStatus.value
        Timber.i("$TAG: Current bluetooth status: $currentStatus")
        if (currentStatus == Status.BLUETOOTH_CONNECT_RESULTED) {
            Timber.i("$TAG: Already connected, will subscribe immediately")
            subscribeWithRetry("observeAndSubscribe-immediate")
        } else {
            Timber.i("$TAG: Not connected yet, will wait for connection")
        }
        
        GlobalStatus.bluetoothStatus.observe(lifecycleOwner) { status ->
            Timber.i("$TAG: ===== Bluetooth status changed: $status =====")
            Timber.i("$TAG: State: isSubscribed=$isSubscribed, isSubscribing=$isSubscribing")
            when (status) {
                Status.BLUETOOTH_CONNECT_RESULTED -> {
                    Timber.i("$TAG: BLE connected, forcing re-subscribe (old subscription invalid)")
                    // 重要：连接成功时强制重新订阅，因为断开后旧订阅已失效
                    isSubscribed = false
                    isSubscribing = false
                    subscribeWithRetry("observe-connect")
                }
                Status.BLUETOOTH_CONNECT_FAILED,
                Status.BLUETOOTH_CONNECT_OUT -> {
                    Timber.i("$TAG: BLE disconnected, resetting state")
                    isSubscribed = false
                    isSubscribing = false
                }
                else -> { 
                    Timber.d("$TAG: Ignored status: $status")
                }
            }
        }
    }
    
    // 購読中フラグ
    private var isSubscribing = false
    private var retryCount = 0
    private const val MAX_RETRY = 3
    private const val RETRY_DELAY_MS = 1000L
    
    /**
     * 購読を確実に行う（Activityから呼び出し可能）
     * 既に購読済みなら何もしない、未購読なら購読を試みる
     */
    fun ensureSubscribed() {
        Timber.i("$TAG: ===== ensureSubscribed called =====")
        Timber.i("$TAG: State: isSubscribed=$isSubscribed, isSubscribing=$isSubscribing")
        
        if (isSubscribed) {
            Timber.i("$TAG: Already subscribed, skip")
            return
        }
        if (isSubscribing) {
            Timber.i("$TAG: Subscription in progress, skip")
            return
        }
        Timber.i("$TAG: Starting subscription from ensureSubscribed")
        subscribeWithRetry("ensureSubscribed")
    }
    
    /**
     * リトライ付き購読
     */
    private fun subscribeWithRetry(caller: String) {
        Timber.i("$TAG: ===== subscribeWithRetry called by: $caller =====")
        Timber.i("$TAG: State: isSubscribed=$isSubscribed, isSubscribing=$isSubscribing, retryCount=$retryCount")
        
        if (isSubscribed) {
            Timber.i("$TAG: Already subscribed, skipping")
            return
        }
        if (isSubscribing) {
            Timber.i("$TAG: Already subscribing, skipping")
            return
        }
        
        retryCount = 0
        doSubscribe()
    }
    
    /**
     * 購読実行（内部使用）
     */
    private fun doSubscribe() {
        val mac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        Timber.i("$TAG: ===== doSubscribe called =====")
        Timber.i("$TAG: MAC=$mac, attempt=${retryCount + 1}/$MAX_RETRY")
        
        if (mac.isEmpty()) {
            Timber.e("$TAG: ❌ No device MAC available!")
            isSubscribing = false
            return
        }
        
        isSubscribing = true
        Timber.i("$TAG: 📡 Calling ClientManager.notify() for $mac")
        Timber.i("$TAG: Service: ${GlobalConfig.ILENS_SETTINGS_SERVICE}")
        Timber.i("$TAG: Characteristic: ${GlobalConfig.ILENS_CMD_CHARACTERISTIC}")
        
        ClientManager.getClient().notify(
            mac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            object : BleNotifyResponse {
                override fun onResponse(code: Int) {
                    Timber.i("$TAG: ===== onResponse received =====")
                    Timber.i("$TAG: code=$code (SUCCESS=0), isSubscribing=$isSubscribing")
                    
                    isSubscribing = false
                    if (code == Constants.REQUEST_SUCCESS) {
                        isSubscribed = true
                        retryCount = 0
                        Timber.i("$TAG: ✅ Subscription successful! isSubscribed=$isSubscribed")
                    } else {
                        Timber.e("$TAG: ❌ Subscription failed, code: $code")
                        // リトライ
                        if (retryCount < MAX_RETRY - 1) {
                            retryCount++
                            Timber.i("$TAG: Will retry in ${RETRY_DELAY_MS}ms... (attempt ${retryCount + 1}/$MAX_RETRY)")
                            mainHandler.postDelayed({ doSubscribe() }, RETRY_DELAY_MS)
                        } else {
                            Timber.e("$TAG: ❌ Max retry reached, subscription permanently failed")
                        }
                    }
                }

                override fun onNotify(service: UUID?, character: UUID?, value: ByteArray?) {
                    value?.let { data ->
                        Timber.d("$TAG: Notify received: ${data.joinToString(" ") { "%02X".format(it) }}")
                        dispatchNotify(data)
                    }
                }
            }
        )
    }
    
    /**
     * 購読解除（内部使用）
     */
    private fun unsubscribe() {
        if (!isSubscribed) {
            return
        }
        
        val mac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        if (mac.isEmpty()) {
            isSubscribed = false
            return
        }
        
        ClientManager.getClient().unnotify(
            mac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            object : BleUnnotifyResponse {
                override fun onResponse(code: Int) {
                    isSubscribed = false
                    Timber.d("$TAG: Unsubscribed, code: $code")
                }
            }
        )
    }
    
    /**
     * Notifyデータを全リスナーに配信
     */
    private fun dispatchNotify(data: ByteArray) {
        // 汎用リスナーに配信
        mainHandler.post {
            cmdListeners.forEach { listener ->
                try {
                    listener.onCmdNotify(data)
                } catch (e: Exception) {
                    Timber.e(e, "$TAG: Error in CmdNotifyListener")
                }
            }
        }
        
        // タッチイベント処理
        if (data.size >= 3 && data[0] == CMD_TOUCH_EVENT) {
            handleTouchEvent(data)
        }
    }
    
    /**
     * タッチイベントを処理
     */
    private fun handleTouchEvent(data: ByteArray) {
        val pageId = data[1].toInt() and 0xFF
        val touchEvent = data[2].toInt() and 0xFF
        
        // デバウンス
        val eventHash = (pageId shl 8) or touchEvent
        val currentTime = System.currentTimeMillis()
        if (eventHash == lastTouchEventHash && (currentTime - lastTouchEventTime) < TOUCH_DEBOUNCE_MS) {
            Timber.d("$TAG: Duplicate touch event ignored")
            return
        }
        lastTouchEventHash = eventHash
        lastTouchEventTime = currentTime
        
        val pageName = getPageName(pageId)
        val touchName = getTouchName(touchEvent)
        
        Timber.i("$TAG: Touch event: $pageName - $touchName")
        
        // Toastで表示
        applicationContext?.let { context ->
            mainHandler.post {
                Toast.makeText(context, "📱 $pageName: $touchName", Toast.LENGTH_SHORT).show()
            }
        }
        
        // タッチリスナーに通知
        mainHandler.post {
            touchListeners.forEach { listener ->
                try {
                    listener.onTouchEvent(pageId, touchEvent, pageName, touchName)
                } catch (e: Exception) {
                    Timber.e(e, "$TAG: Error in TouchEventListener")
                }
            }
        }
    }
    
    /**
     * 購読状態を取得
     */
    fun isSubscribed(): Boolean = isSubscribed
    
    /**
     * ページ名を取得
     */
    fun getPageName(pageId: Int): String {
        val ctx = applicationContext ?: return "Unknown"
        val resId = pageNameResIds[pageId]
        return if (resId != null) {
            ctx.getString(resId)
        } else {
            ctx.getString(R.string.touch_page_unknown, pageId)
        }
    }
    
    /**
     * タッチ名を取得
     */
    fun getTouchName(touchEvent: Int): String {
        val ctx = applicationContext ?: return "Unknown"
        val resId = touchNameResIds[touchEvent]
        return if (resId != null) {
            ctx.getString(resId)
        } else {
            ctx.getString(R.string.touch_unknown)
        }
    }
}
