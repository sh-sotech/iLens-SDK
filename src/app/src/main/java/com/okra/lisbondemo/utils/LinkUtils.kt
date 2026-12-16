package com.okra.lisbondemo.utils

import android.util.Log
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.Status
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.options.BleConnectOptions
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.utils.BluetoothUtils
import timber.log.Timber
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

object LinkUtils {
    public suspend fun connectDevice(mac: String, name: String, type: String): Boolean {
        val options =
            BleConnectOptions.Builder().setConnectTimeout(10000).setServiceDiscoverTimeout(10000)
                .build()

        return suspendCoroutine {
            if (!BluetoothUtils.isBluetoothEnabled()) {
                Log.i("TAGPM_connect", "Bluetoothが有効ではありません")
                it.resume(false)
            }

            Log.i(
                "TAGPM_connect", "connectDevice: start  type=$type........${mac} state=${
                    BluetoothUtils.isDeviceConnected(mac)
                }"
            )
            ClientManager.getClient().disconnect(mac)
            ClientManager.getClient().connect(mac, options) { code, profile ->
                if (code == Constants.REQUEST_SUCCESS) {
                    GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                    it.resume(true)
                } else {
                    it.resume(false)
                }
            }
        }

    }




    suspend fun toConnected(mMac: String): Boolean {
        return suspendCoroutine {
            if (mMac.isNotEmpty()) {
                if (BluetoothUtils.isDeviceConnected(mMac)) {
                    GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                    Timber.d( "Connected: still connected")
                    it.resume(true)
                } else {
                    val options =
                        BleConnectOptions.Builder().setConnectTimeout(10000)
                            .setServiceDiscoverTimeout(10000)
                            .build()
                    ClientManager.getClient().disconnect(mMac)
                    ClientManager.getClient().connect(mMac, options) { code, profile ->
                        if (code == Constants.REQUEST_SUCCESS) {
                            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                            Timber.d( "Connected:  connected ok")
                            ClientManager.getClient().requestMtu(mMac,512, object : BleMtuResponse {
                                override fun onResponse(code: Int, data: Int?) {

                                }

                            })
                            it.resume(true)
                        } else {
                            Timber.d( "Connected:  connected fail")
                            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)

                            it.resume(false)
                        }
                    }

                }
            } else {
                Timber.d( "Connected: no device connected")
                GlobalStatus.bluetoothStatus.postValue(Status.DEFAULT)

                it.resume(false)
            }
        }
    }

    suspend fun toDisConnect(mMac: String): Boolean {
        Timber.d( "toDisConnect: start to disconnect")
        return suspendCoroutine {
            if (mMac.isNotEmpty()) {

                SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
                SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, "")

                if (BluetoothUtils.isDeviceConnected(mMac)) {
                    try {
                        ClientManager.getClient().disconnect(mMac)
                        val state = BluetoothUtils.isDeviceConnected(mMac)
//                        if (state) {
                        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
                        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, "")
//                        }

                        Timber.d( "toDisConnect: $state")
                        it.resume(true)
                    } catch (e: Exception) {
                        Timber.d( "toDisConnect: ${e.message}")
                        e.printStackTrace()
                        it.resume(false)

                    }
                } else {
                    it.resume(true)

                }

            }else
                it.resume(true)
        }
    }
}