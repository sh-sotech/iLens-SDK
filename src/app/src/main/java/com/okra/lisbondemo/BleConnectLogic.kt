package com.okra.lisbondemo

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.okra.lisbondemo.event.ConnectEvent
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.utils.ActivityUtils
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.SPUtils
import com.hwangjr.rxbus.RxBus
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.options.BleConnectOptions
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.ui.scan.ScanActivity
import com.okra.lisbondemo.utils.ThreadUtils
import com.okra.lisbondemo.utils.ToastUtils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Timer
import java.util.TimerTask

public class BleConnectLogic(val ct: Context) {
    private var timer: Timer? = null //タイマー
    private var task: TimerTask? = null
    private var isConnecting: Boolean? = false
    private var noTimer: Boolean? = false
    private val TAG = "tagpm"

    public fun startTime(noTimer: Boolean) {
        this.noTimer=noTimer
       Timber.d( "startTime: タイマー接続を開始するかどうか${!noTimer}")
        if (noTimer) {
           Timber.d( "startTime: タイマーがありません。。")
            stillConnect()
        }else{
            if (timer == null && task == null) {
                timer = Timer()
                task = object : TimerTask() {
                    override fun run() {
                        try {
                           Timber.d( "run: 接続タイマーを開始。。")
                            stillConnect()

                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                //1000ms毎に実行
                timer?.schedule(task, 0, 5000)
            } else {
               Timber.d( "startTime != null")
            }

        }
    }

    private fun stillConnect() {
       Timber.d( "stillConnect: isConnecting=$isConnecting")
        if (isConnecting == true) return
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        val mName = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_NAME, "")

        CoroutineScope(Dispatchers.IO).launch {
            if (
                Constants.STATUS_DEVICE_CONNECTED == ClientManager.getClient().getConnectStatus(mMac)
            ) {
               Timber.d( " 接続あり stopTime ")
                addListener(mMac)
                stopTime()
                return@launch
            }
            isConnecting = true
            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECTING)

            connectDevice(mMac, object : BleWriteResponse {


                override fun onResponse(code: Int) {
                    if (code == Constants.STATUS_DEVICE_CONNECTED) {
                        Timber.d( " Constants.CODE_CONNECT1111 stopTime ")
                        stopTime()
                        addListener(mMac)
                        RxBus.get().post(ConnectEvent(Constants.CODE_CONNECT, mName, mMac));

                    } else {

                        if (isScan()) {
                            //単発（検索）接続はアドレスを保存せず、再接続ロジックを防ぐ
                            SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
                            SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, "")
                        }else{
                            //非検索Bluetooth画面切断、アドレスをクリアせず、再接続ロジックを便利にする
                        }
                        IlensUtils.needStopByHand()

                    }
                }
            })
        }

    }


    /**
     * 是否搜索页面
     */
    fun isScan(): Boolean {
        val activity = ActivityUtils.getTopActivity()
        return null != activity && activity.javaClass.name == ScanActivity::class.java.name
    }



    private fun addListener(mMac: String) {
        //监听
        ClientManager.getClient().unregisterConnectStatusListener(mMac, bleConnectStatusListener)
        ClientManager.getClient().registerConnectStatusListener(mMac, bleConnectStatusListener);
    }

    //关闭
    public fun stopTime() {
        if (task != null) {
           Timber.d( "task: タイマーを停止。。$task")
            task!!.cancel()
            task = null
        }
        if (timer != null) {
           Timber.d( "timer: タイマーを停止。。$timer")
            timer!!.purge();
            timer!!.cancel()
            timer = null
        }
        val mac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        addListener(mac)

    }

    private var bleConnectStatusListener =
        object : com.inuker.bluetooth.library.connect.listener.BleConnectStatusListener() {
            override fun onConnectStatusChanged(mac: String?, status: Int) {
                val ilensMac =
                    SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
                if (status == Constants.STATUS_DISCONNECTED) {
                    Timber.d( "-----: STATUS_DISCONNECTED。。")
                    if (mac == ilensMac) {

                        if (isScan()) {
                           Timber.d( "BleConnectStatusListener ilens切断されました 検索画面接続失敗 再接続操作なし")
                            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)
                        }else{
                           Timber.d( "BleConnectStatusListener ilens切断されました ，再接続操作")
                            startTime(false)
                            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)
                        }

                    }
                } else if (status == Constants.STATUS_CONNECTED) {
                   Timber.d( "BleConnectStatusListener ilens接続されました: stopTime")
                    stopTime()
                    GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                }
            }
        }

    public fun connectDevice(mac: String, response: BleWriteResponse?) {
        if (mac.isEmpty()) return

       Timber.d( "BleConnectService connectDevice start: ")
        val options = BleConnectOptions.Builder()
            .setConnectTimeout(10000)
            .setServiceDiscoverTimeout(10000)
            .build()
        ClientManager.getClient().connect(mac, options) { code, profile ->
            isConnecting = false

            if (code == Constants.REQUEST_SUCCESS) {
               Timber.d( "Bluetooth connectDevice: success ")
                GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)

                stopTime()
                ThreadUtils.runOnUiThread {
                    ToastUtils.showToast(App.INSTANCE.getString(R.string.tip_connect_success))
                }

                ClientManager.getClient().requestMtu(mac,512,object : BleMtuResponse{
                    override fun onResponse(code: Int, data: Int?) {

                    }

                })

                response?.onResponse(Constants.STATUS_DEVICE_CONNECTED)

            } else {
                GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)
                Timber.d( "Bluetooth connectDevice: failed ")
                response?.onResponse(Constants.STATUS_DEVICE_DISCONNECTED)
            }
        }
    }








    companion object {
        @SuppressLint("StaticFieldLeak")
        private var instance: BleConnectLogic? = null
        fun getInstance(activity: Context): BleConnectLogic? {
            if (instance == null) {
                instance = BleConnectLogic(activity)
            }

            return instance
        }
    }

}
