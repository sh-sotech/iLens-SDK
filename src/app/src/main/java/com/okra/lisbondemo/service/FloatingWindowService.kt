package com.okra.lisbondemo.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.inuker.bluetooth.library.Constants
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.utils.SPUtils
import timber.log.Timber

/**
 * フローティングウィンドウサービス
 * デバイス接続状態と現在の実行機能を表示
 */
class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var params: WindowManager.LayoutParams
    
    private var isMenuExpanded = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    
    private val mMac: String by lazy { 
        SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "") 
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingView()
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun createFloatingView() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.layout_floating_window, null)
        
        // ウィンドウパラメータ設定
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 200
        }
        
        windowManager.addView(floatingView, params)
        
        val ivFloatingButton = floatingView.findViewById<ImageView>(R.id.ivFloatingButton)
        val menuContainer = floatingView.findViewById<LinearLayout>(R.id.menuContainer)
        val tvRunningState = floatingView.findViewById<TextView>(R.id.tvRunningState)
        val tvRefresh = floatingView.findViewById<TextView>(R.id.tvRefresh)
        
        // フローティングボタンタッチイベント
        ivFloatingButton.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(floatingView, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = Math.abs(event.rawX - initialTouchX) > 10 || 
                               Math.abs(event.rawY - initialTouchY) > 10
                    if (!moved) {
                        toggleMenu()
                    }
                    true
                }
                else -> false
            }
        }
        
        // 更新ボタンクリック
        tvRefresh.setOnClickListener {
            readDeviceRunningState(tvRunningState)
        }
        
        // メニュークリックで閉じる
        menuContainer.setOnClickListener {
            toggleMenu()
        }
    }
    
    private fun toggleMenu() {
        val ivFloatingButton = floatingView.findViewById<ImageView>(R.id.ivFloatingButton)
        val menuContainer = floatingView.findViewById<LinearLayout>(R.id.menuContainer)
        val tvRunningState = floatingView.findViewById<TextView>(R.id.tvRunningState)
        
        isMenuExpanded = !isMenuExpanded
        if (isMenuExpanded) {
            ivFloatingButton.visibility = View.GONE
            menuContainer.visibility = View.VISIBLE
            readDeviceRunningState(tvRunningState)
        } else {
            ivFloatingButton.visibility = View.VISIBLE
            menuContainer.visibility = View.GONE
        }
    }
    
    private fun readDeviceRunningState(tvRunningState: TextView) {
        if (mMac.isEmpty()) {
            tvRunningState.text = getString(R.string.device_state_disconnected)
            return
        }
        
        tvRunningState.text = getString(R.string.device_state_loading)
        
        ClientManager.getClient().read(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_RUNNING_FEATURE_CHARACTERISTIC
        ) { code, data ->
            if (code == Constants.REQUEST_SUCCESS && data != null && data.isNotEmpty()) {
                val state = data[0].toInt() and 0xFF
                val stateName = GlobalConfig.DEVICE_RUNNING_STATE.getName(state)
                tvRunningState.post {
                    tvRunningState.text = getString(R.string.device_state_current, stateName)
                }
                Timber.d("Device running state: $state ($stateName)")
            } else {
                tvRunningState.post {
                    tvRunningState.text = getString(R.string.device_state_load_failed)
                }
                Timber.e("Failed to read device running state: code=$code")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
    }

    companion object {
        const val ACTION_SHOW = "com.okra.lisbondemo.SHOW_FLOATING"
        const val ACTION_HIDE = "com.okra.lisbondemo.HIDE_FLOATING"
    }
}
