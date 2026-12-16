package com.okra.lisbondemo

import android.util.Log
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.connect.response.BleNotifyResponse
import com.inuker.bluetooth.library.connect.response.BleReadResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.cmd.data.MsgNotifyData
import com.okra.lisbondemo.cmd.data.WeatherCmdData
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.livedata.IlensSettingHolder
import com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.SPUtils
import com.okra.lisbondemo.utils.StringUtils
import timber.log.Timber
import java.nio.ByteBuffer
import java.util.Date

class BleManamger {

    private val TAG  = BleManamger::class.java.simpleName
    private var mMac: String

    fun requestMtu(mac: String?) {
        ClientManager.getClient().requestMtu(mac, 512, object : BleMtuResponse {
            override fun onResponse(code: Int, data: Int) {
            }
        })
    }


    constructor(
        mMac: String,
    ) {
        this.mMac = mMac
    }




    fun write(
        data: ByteArray?,
        service: java.util.UUID?,
        character: java.util.UUID?,
        mWriteRsp: BleWriteResponse?
    ) {
        ClientManager.getClient().write(
            mMac, service, character,
            data, mWriteRsp
        )
    }



    fun read(service: java.util.UUID?, character: java.util.UUID?, res: BleReadResponse?) {
        ClientManager.getClient().read(mMac, service, character, res)
    }


    private var canSendData = true

    /**
     * 明度設定を保存する
     * 輝度設定を保存
     */
    fun setBrightness(brightness: Int) {
        Timber.d( "saveBright: 設定開始$brightness")

        if (canSendData) {
            canSendData = false
            val data = byteArrayOf(0x00, 0x00, 0x00, 0x00)
            data[0] = brightness.toByte()
            write(
                data, GlobalConfig.ILENS_SETTINGS_SERVICE,
                GlobalConfig.ILENS_BRIGHTNESS_CHARACTERISTIC, object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        canSendData = true
                        if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                            IlensUtils.saveBrightToSp(brightness)
                            Log.d(TAG, "setBrightness onResponse: success$brightness")
                        } else {
                            Log.d(TAG, "setBrightness onResponse: failed")
                        }
                    }
                })
        }
    }

    fun setOffTime(time: Int) {
        Log.i("TAG34", "saveBright: 設定開始$time")

        if (canSendData) {
            canSendData = false
            val data: ByteArray = shortToLittleEndian(time.toShort())

            write(
                data, GlobalConfig.ILENS_SETTINGS_SERVICE,
                GlobalConfig.ILENS_OFF_TIME_CHARACTERISTIC, object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        canSendData = true
                        if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "setOffTime onResponse: success$time")
                        } else {
                            Log.d(TAG, "setOffTime onResponse: failed")
                        }
                    }
                })
        }
    }



    fun msgNotify(type: Int, title: String?, content: String, name: String?, time: String?) {
        mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        try {
            val data: MsgNotifyData = MsgNotifyData(type, name, title, content, time)

            val cmd: ByteArray = data.wrapCmdData()
            Log.d(TAG, "msgNotify メッセージ送信：type=$type")

            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_MSG_NOTIFY_CHARACTERISTIC,
                cmd,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "msgNotify onResponse: success $content")
                        } else {
                            Log.d(TAG, "msgNotify onResponse: failed$content")
                        }
                    }
                })
        } catch (e: java.lang.Exception) {
            Log.i(TAG, "msgNotify:" + e.message)
            e.printStackTrace()
        }
    }

    fun msgNotify(
        type: Int,
        title: String?,
        content: String?,
        name: String?,
        time: String?,
        bleWriteResponse: BleWriteResponse?
    ) {
        Log.d(TAG, "msgNotify メッセージ送信：type=$type")
        mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        try {
            val data: MsgNotifyData = MsgNotifyData(type, name, title, content, time)

            val cmd: ByteArray = data.wrapCmdData()

            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_MSG_NOTIFY_CHARACTERISTIC,
                cmd,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (bleWriteResponse != null) {
                            bleWriteResponse.onResponse(code)
                        }
                    }
                })
        } catch (e: java.lang.Exception) {
            Log.i(TAG, "msgNotify:" + e.message)
            e.printStackTrace()
        }
    }

    fun rideNotify(cmd: ByteArray?) {
        try {
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_RIDE_NOTIFY_CHARACTERISTIC, cmd, object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "rideNotify onResponse: success")
                        } else {
                            Log.d(TAG, "rideNotify onResponse: failed$code")
                        }
                    }
                })
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 发送运动数据（新TLV协议）
     * @param cmd 运动数据命令（使用MotionDataBuilder构建）
     * @param callback 可选的回调
     */
    fun sendMotionData(cmd: ByteArray?, callback: BleWriteResponse? = null) {
        try {
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_RIDE_NOTIFY_CHARACTERISTIC, 
                cmd, 
                callback ?: object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "sendMotionData onResponse: success")
                        } else {
                            Log.d(TAG, "sendMotionData onResponse: failed code=$code")
                        }
                    }
                })
        } catch (e: Exception) {
            Log.e(TAG, "sendMotionData exception: ${e.message}")
            e.printStackTrace()
        }
    }

    fun writeTime() {
        val calendar = java.util.Calendar.getInstance()
        val year = calendar[java.util.Calendar.YEAR]
        val month = calendar[java.util.Calendar.MONTH] + 1
        val day = calendar[java.util.Calendar.DAY_OF_MONTH]
        val hour = calendar[java.util.Calendar.HOUR_OF_DAY]
        val minutes = calendar[java.util.Calendar.MINUTE]
        val second = calendar[java.util.Calendar.SECOND]
        val dayOfWeek = calendar[java.util.Calendar.DAY_OF_WEEK] - 1
        val byteBuffer = java.nio.ByteBuffer.allocate(10)

        byteBuffer.put(com.okra.lisbondemo.utils.HexUtil.getBytes(year.toShort(), false))
        byteBuffer.put(month.toByte())
        byteBuffer.put(day.toByte())
        byteBuffer.put(hour.toByte())
        byteBuffer.put(minutes.toByte())
        byteBuffer.put(second.toByte())
        byteBuffer.put(dayOfWeek.toByte())
        byteBuffer.put((calendar[java.util.Calendar.MILLISECOND] * 256 / 1000).toByte())
        byteBuffer.put(1.toByte())
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_SETTINGS_TIME_CHARACTERISTIC,
            byteBuffer.array(), object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                        Log.d(TAG, "set  time request ok : ")
                    } else {
                        Log.d(TAG, "set  time request fail : ")
                    }
                }
            })
    }


    fun setWeather() {
        val city: String = "東京"
        val weather: String = "晴れ"
        val reportTime: String = Date().toGMTString()
        val temperature: String = "27du"
        val windDirection: String = "南東の風"
        val windPower: String = "14"
        val humidity: String = "80%"
        if (android.text.TextUtils.isEmpty(city) || android.text.TextUtils.isEmpty(weather) || android.text.TextUtils.isEmpty(
                reportTime
            ) || android.text.TextUtils.isEmpty(temperature) || android.text.TextUtils.isEmpty(
                windDirection
            )
        ) {
            Log.d(TAG, "setWeather weather is empty retuan")
            return
        }
        Log.d(
            TAG,
            String.format(
                "$mMac setWeather: city:%s weather:%s reportTime:%s temperature:%s windDirection:%s humidity:%s",
                city,
                weather,
                reportTime,
                temperature,
                windDirection,
                windPower,
                humidity
            )
        )
        val data: WeatherCmdData = WeatherCmdData(
            city,
            weather,
            reportTime,
            temperature,
            windDirection,
            windPower,
            humidity
        )

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_WEATHER_CHARACTERISTIC,
            data.wrapCmdData(), object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS) {
                        Log.d(TAG, "set  weather request ok : ")
                    } else {
                        Log.d(TAG, "set  weather request fail : ")
                    }
                }
            })
    }


    /**
     * 设置蓝牙名称 - 已废弃
     * 注意：该特征已更改为设备运行状态读取 (ILENS_RUNNING_FEATURE_CHARACTERISTIC)
     * 设置蓝牙名称功能已不再支持
     */
    @Deprecated("特征UUID已更改为运行状态读取")
    fun setBleName(name: String?) {
        Log.w(TAG, "setBleName: 此功能已废弃，特征UUID已更改为运行状态读取")
        // 仅更新本地存储，不再写入设备
        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, name)
        IlensSettingHolder.ilensNameData.postValue(name)
    }

    fun setPage(page: Byte) {
        val buffer = ByteBuffer.allocate(1)
        buffer.put(page)
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            buffer.array()
        ) { code ->
            if (code == Constants.REQUEST_SUCCESS) {
                Log.i(TAG, "onResponse: setPage ok")
            } else {
                Log.i(TAG, "onResponse: setPage fail")
            }
        }
    }


}
