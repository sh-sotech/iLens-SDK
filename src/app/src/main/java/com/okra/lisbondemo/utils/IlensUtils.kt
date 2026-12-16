package com.okra.lisbondemo.utils

import android.content.Context
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleReadResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.inuker.bluetooth.library.utils.BluetoothUtils
import com.okra.lisbondemo.BleManamger
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.IlensSettingHolder
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.ui.IlensActivity
import com.okra.lisbondemo.ui.components.IlensSettingView
import timber.log.Timber
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.DecimalFormat

object IlensUtils {
    suspend fun toDisConnect() = LinkUtils.toDisConnect(
        SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
    )

    suspend fun toConnect(): Boolean {
        if (GlobalStatus.bluetoothStatus.value == Status.BLUETOOTH_CONNECTING) {
            return false
        }
        GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECTING)
        return LinkUtils.toConnected(
            SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        )
    }


    fun getBright(res: BleReadResponse) {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        ClientManager.getClient().read(mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,GlobalConfig.ILENS_BRIGHTNESS_CHARACTERISTIC,res)
    }

    fun getMac(): String {
        return SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
    }

    fun saveBrightToSp(bright: Int) {
        Timber.d( "saveBright: 設定開始")
        SPUtils.getInstance().put(AppConstant.BRIGHT_SET, bright)
    }

    fun needStopByHand() {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        val oldMac = SPUtils.getInstance().getString(AppConstant.OLD_CONNECTED_DEVICE_MAC)
        if (mMac.isNullOrEmpty() && oldMac.isNotEmpty()) {
            ClientManager.getClient().disconnect(oldMac)
        }

    }

    fun setBright(bright: Int) {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        val data  = byteArrayOf(bright.toByte(), 0x00, 0x00, 0x00)
        ClientManager.getClient().write(
             mMac, GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_BRIGHTNESS_CHARACTERISTIC,
            data,

            BleWriteResponse { code ->

                if (code == Constants.REQUEST_SUCCESS) {
                    IlensUtils.saveBrightToSp(bright)
                    Timber.d( "setBrightness onResponse: success$bright")
                } else {
                    Timber.d( "setBrightness onResponse: failed")
                }
            }
        )
    }

    fun setOffTime(bright: Int) {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        val bleManager = BleManamger(
            mMac,
        )
        bleManager.setOffTime(bright)
    }

    /**
     * 设置蓝牙名称
     */
    fun setName(name: String) {
        // 仅更新本地存储，不再写入设备
        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, name)
        IlensSettingHolder.ilensNameData.postValue(name)
    }


    public fun getOffShowTime(context: Context): String {
        val saveTime = SPUtils.getInstance().getInt(AppConstant.OFF_TIME_SET, 300)
        var strTime = saveTime.toString() + "s"
        if (saveTime == IlensSettingView.TIMES_ARRAY[3]) {//5分
            strTime = (300 / 60).toString() + context.getString(R.string.str_minutes)
        } else if (saveTime == IlensSettingView.TIMES_ARRAY[4]) {//永続
            strTime = context!!.getString(R.string.t_never)
        }
        return strTime
    }

    fun saveOffTime(time: Int) {
        SPUtils.getInstance().put(AppConstant.OFF_TIME_SET, time)
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        val bleManager = BleManamger(mMac)
        bleManager.setOffTime(time)
    }

    fun getOffTime(): Int {
        return SPUtils.getInstance().getInt(AppConstant.OFF_TIME_SET, 300)
    }

    fun getIlensName(activity: IlensActivity): String {
        return SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_NAME, "--")
    }

    fun isConnect(): Boolean {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)
        return BluetoothUtils.isDeviceConnected(mMac)
    }


    public fun formatStr(time: Long): String {
        if (time == 0L) return "00:00:00"
        val format: DecimalFormat = DecimalFormat("00")
        val hh: String = format.format(time / 3600)
        val mm: String = format.format(time % 3600 / 60)
        val ss: String = format.format(time % 60)
        return "$hh:$mm:$ss"
    }

    public fun formatHStr(time: Long): String {
        val format: DecimalFormat = DecimalFormat("0.00")
        val h: Double = (time.toDouble() / 3600.00)
        return format.format(h)
    }


    fun getDeviceByManufacture(bytes: ByteArray): Boolean {
        var manufacturerByte: ByteArray? = null
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (buffer.remaining() > 2) {
            var length = buffer.get().toInt() and 0xff
            if (length == 0) {
                return false
            }
            val type = buffer.get().toInt() and 0xff
            length--
            when (type) {
                0xff -> {
                    manufacturerByte = ByteArray(length)
                    buffer.get(manufacturerByte, 0, length)
                    val str = ConvertUtils.bytes2String(manufacturerByte, "utf-8")
                    return str.contains("OKRA")
                }
                else -> {
                    buffer.position(buffer.position() + length)
                }
            }
        }
        return false
    }
}