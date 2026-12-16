package com.okra.lisbondemo.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.LifecycleOwner
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.Status
import timber.log.Timber

/**
 * 悬浮窗管理器
 * 管理悬浮窗的显示/隐藏
 */
object FloatingWindowManager {
    
    private var isFloatingWindowShowing = false
    
    /**
     * 检查是否有悬浮窗权限
     */
    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }
    
    /**
     * 请求悬浮窗权限
     */
    fun requestOverlayPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
    
    /**
     * 显示悬浮窗
     */
    fun showFloatingWindow(context: Context) {
        if (!canDrawOverlays(context)) {
            Timber.w("No overlay permission, cannot show floating window")
            return
        }
        
        if (isFloatingWindowShowing) {
            Timber.d("Floating window already showing")
            return
        }
        
        try {
            val intent = Intent(context, FloatingWindowService::class.java)
            context.startService(intent)
            isFloatingWindowShowing = true
            Timber.d("Floating window started")
        } catch (e: Exception) {
            Timber.e(e, "Failed to start floating window service")
        }
    }
    
    /**
     * 隐藏悬浮窗
     */
    fun hideFloatingWindow(context: Context) {
        if (!isFloatingWindowShowing) {
            return
        }
        
        try {
            val intent = Intent(context, FloatingWindowService::class.java)
            context.stopService(intent)
            isFloatingWindowShowing = false
            Timber.d("Floating window stopped")
        } catch (e: Exception) {
            Timber.e(e, "Failed to stop floating window service")
        }
    }
    
    /**
     * 根据蓝牙连接状态自动管理悬浮窗
     * 在Application或MainActivity中调用此方法来观察连接状态
     */
    fun observeConnectionStatus(context: Context, lifecycleOwner: LifecycleOwner) {
        GlobalStatus.bluetoothStatus.observe(lifecycleOwner) { status ->
            when (status) {
                Status.BLUETOOTH_CONNECT_RESULTED -> {
                    Timber.d("BLE connected, showing floating window")
                    showFloatingWindow(context)
                }
                Status.BLUETOOTH_CONNECT_FAILED,
                Status.BLUETOOTH_CONNECT_OUT -> {
                    Timber.d("BLE disconnected, hiding floating window")
                    hideFloatingWindow(context)
                }
                else -> { /* ignore */ }
            }
        }
    }
}
