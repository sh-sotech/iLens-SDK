package com.okra.lisbondemo.ui

import android.app.AlertDialog
import android.content.DialogInterface
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.SeekBar
import android.widget.SeekBar.OnSeekBarChangeListener
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.inuker.bluetooth.library.Constants
import com.okra.lisbondemo.BleManamger
import com.okra.lisbondemo.R
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.constant.GlobalConfig.TYPE_READ_CALLBACK
import com.okra.lisbondemo.databinding.ActivityIlensBinding
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.IlensSettingHolder.ilensBatteryData
import com.okra.lisbondemo.livedata.IlensSettingHolder.ilensBoxBatteryData
import com.okra.lisbondemo.livedata.IlensSettingHolder.ilensBrightData
import com.okra.lisbondemo.livedata.IlensSettingHolder.ilensNameData
import com.okra.lisbondemo.livedata.IlensSettingHolder.ilensOffTimeData
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.utils.DialogUtils
import com.okra.lisbondemo.utils.DialogUtils.showOffTimeDialog
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.SPUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import com.okra.lisbondemo.utils.convertSignedByteToUnsignedInt
import com.okra.lisbondemo.ClientManager
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.service.CmdCharacteristicManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Ilens 设备管理界面
 * 用于Ilens设备的连接、设置和状态监控
 */
class IlensActivity : AppCompatActivity(), CmdCharacteristicManager.CmdNotifyListener {

    // use ViewBinding layout
    private val  mBinding by lazy { ActivityIlensBinding.inflate(layoutInflater) }
    lateinit var bleManager: BleManamger
    public var isHandSet: Boolean? = false

    var DEBUG_TAG = "iLensDemo"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(mBinding.root)
        bleManager = BleManamger(SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC))
        CmdCharacteristicManager.addListener(this)
        CmdCharacteristicManager.ensureSubscribed()
        initViews()
    }

    /**
     * The beginning of the incident
     */
    private fun initViews() {
        mBinding.apply {
            llLightContainer.isEnabled = false
            llOffTime.isEnabled = false
            statusLayout.tvhostStatus.text = getString(R.string.str_device_unconnected)
            statusLayout.tvIlensBattery.text = "--"
            statusLayout.tvIlensPboxBattery.text = "--"
            skBrightness.isEnabled = false

            skBrightness.setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
                override fun onProgressChanged(p0: SeekBar?, p1: Int, p2: Boolean) {
                    // nothing to do
                }

                override fun onStartTrackingTouch(p0: SeekBar?) {
                    isHandSet = true
                }

                override fun onStopTrackingTouch(p0: SeekBar?) {
                    ilensBrightData.value = p0?.progress!!  * 10
                    mBinding.tvSeekbarValue.text = "${p0.progress * 10}%"

                    if (isHandSet == true) {
                        bleManager.setBrightness(p0.progress * 10)
                    }
                    isHandSet = false
                }
            })

            llOffTime.clickWithTrigger {
                this@IlensActivity.showOffTimeDialog(object : DialogUtils.OnBrightClickListener {
                    override fun onClick(var1: DialogInterface?, var2: Int, str: String) {
                        ilensOffTimeData.value =
                            IlensUtils.getOffShowTime(this@IlensActivity)
                        tvOffTime.text = str
                        var1?.dismiss()
                    }
                })
            }

            readBluetoothName()
            llBluetoothName.clickWithTrigger {
                showBluetoothNameDialog()
            }
        }
        GlobalStatus.bluetoothStatus.observe(this) {
            Timber.d("bluetoothStatus: $it")
            if (it == Status.BLUETOOTH_CONNECT_RESULTED) {
                Timber.d( "bluetoothStatus:stop timer...")
                readMsg()
                mBinding.apply {
                    llLightContainer.isEnabled = true
                    llOffTime.isEnabled = true
                    statusLayout.tvhostStatus.text = getString(R.string.str_device_connected)
                    skBrightness.isEnabled = true
                }
            } else {
                if (Status.BLUETOOTH_CONNECT_OUT == it) {
                    Log.i("TAGPM1", "mainactivity out: ")
                }

                ilensBatteryData.value = "--"
                ilensBoxBatteryData.value = "--"


            }
        }

        ilensBatteryData.observe(this) {
            mBinding.statusLayout.tvIlensBattery.text = "$it"
            var progress = 0f
            if (it.contains("%")) {
                progress = it.replace("%", "").toFloat()
            }

            if (progress != mBinding.statusLayout.cpbIlens.progress)
                mBinding.statusLayout.cpbIlens.setProgress(progress)
        }

        ilensBoxBatteryData.observe(this) {
            mBinding.statusLayout.tvIlensPboxBattery.text = "$it"
            var progress = 0f
            if (it.contains("%")) {
                progress = it.replace("%", "").toFloat()
            }

            if (progress != mBinding.statusLayout.cpbIlensPbox.progress)
                mBinding.statusLayout.cpbIlensPbox.setProgress(progress)
        }

        ilensBrightData.observe(this) {
            Timber.d( "$DEBUG_TAG setBrightness: 明度設定$it")
            mBinding.skBrightness.post {
                mBinding.skBrightness.progress = it/10
            }
            mBinding.tvSeekbarValue.text = "${it}%"
        }

        ilensOffTimeData.observe(this) {
            mBinding.tvOffTime.text = it
        }

        ilensNameData.observe(this) {
            mBinding.statusLayout.tvhost.text = it
        }
    }

    /**
     * read devices information
     */
    fun readMsg() {
        lifecycleScope.launch(Dispatchers.IO) {
            // HARDWARE_REVERSION
            bleManager.read(
                GlobalConfig.UUIDS.SERVICE_UUIDS.UUID_SERVICE_DEVICEINFO,
                GlobalConfig.UUIDS.CHARACTER_UUIDS.UUID_CHARATER_HARDWARE_REVERSION
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Log.i(
                        "TAGPM", String.format("hardware version：%s", String(data))
                    )
                    SPUtils.getInstance().put(AppConstant.HARD_VERSION, String(data))
                } else {
                    Timber.d( "$DEBUG_TAG read hardware version: error $code")
                }
            }
            
            // SOFTWARE_REVISION
            bleManager.read(
                GlobalConfig.UUIDS.SERVICE_UUIDS.UUID_SERVICE_DEVICEINFO,
                GlobalConfig.UUIDS.CHARACTER_UUIDS.UUID_CHARATER_SOFTWARE_REVISION
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    val softVersion = String(data).trim('\u0000')
                    Log.i(
                        "TAGPM", String.format("software version：%s", softVersion)
                    )
                    SPUtils.getInstance().put(AppConstant.SOFT_VERSION, softVersion)
                    runOnUiThread {
                        mBinding.tvSoftwareVersion.text = softVersion
                    }
                } else {
                    Timber.d( "$DEBUG_TAG ソフトウェア: error $code")
                    runOnUiThread {
                        mBinding.tvSoftwareVersion.text = "--"
                    }
                }
            }
            
            // FIRMWARE_REVERSION
            bleManager.read(
                GlobalConfig.UUIDS.SERVICE_UUIDS.UUID_SERVICE_DEVICEINFO,
                GlobalConfig.UUIDS.CHARACTER_UUIDS.UUID_CHARATER_FIRMWARE_REVERSION
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Log.i(
                        "TAGPM", String.format("FIRMWARE_REVERSION：%s", String(data))
                    )
                    SPUtils.getInstance().put(AppConstant.FIRM_VERSION, String(data).trim('\u0000'))
                } else {
                    Timber.d( "$DEBUG_TAG read: error $code")
                }
            }
            
            // SERIAL_NUMBER
            bleManager.read(
                GlobalConfig.UUIDS.SERVICE_UUIDS.UUID_SERVICE_DEVICEINFO,
                GlobalConfig.UUIDS.CHARACTER_UUIDS.UUID_CHARACTER_SERIAL_NUMBER
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Timber.d( "$DEBUG_TAG" + String.format("SN：%s", String(data)))
                    SPUtils.getInstance().put(AppConstant.SERIAL_NUMBER, String(data))
                } else {
                    Timber.d( "$DEBUG_TAG SN: error $code")
                }
            }
            
            // BATTERY
            bleManager.read(
                GlobalConfig.ILENS_SETTINGS_SERVICE,
                GlobalConfig.ILENS_BATTERY_LEVEL
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Timber.d( "$DEBUG_TAG read battery: " + data[0] + "%")
                    ilensBatteryData.postValue("${data[0].toInt()}%")
                } else {
                    Timber.d( "$DEBUG_TAG read battery: error $code")
                    ilensBatteryData.postValue("--")
                }
            }

            // BOX_BATTERY
            bleManager.read(
                GlobalConfig.ILENS_SETTINGS_SERVICE,
                GlobalConfig.ILENS_BOX_BATTERY_LEVEL
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Timber.d( "$DEBUG_TAG box battery: " + data[0] + "%")
                    ilensBoxBatteryData.postValue("${data[0].toInt()}%")
                } else {
                    Timber.d( "$DEBUG_TAG read box battery: error $code")
                    ilensBoxBatteryData.postValue("--")
                }
            }

            // BRIGHTNESS
            bleManager.read(
                GlobalConfig.ILENS_SETTINGS_SERVICE, GlobalConfig.ILENS_BRIGHTNESS_CHARACTERISTIC
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    Timber.d( "$DEBUG_TAG read brightness: success.")
                    data?.apply {
                        if (data.size == 4) {
                            val value = data[0].convertSignedByteToUnsignedInt()
                            IlensUtils.saveBrightToSp(value)
                            ilensBrightData.postValue(value)
                        }
                    }
                } else {
                    Timber.d( "$DEBUG_TAG read brightness: failed.")
                }
            }
            
            // OFF_TIME
            bleManager.read(
                GlobalConfig.ILENS_SETTINGS_SERVICE, GlobalConfig.ILENS_OFF_TIME_CHARACTERISTIC
            ) { code, data ->
                if (code == Constants.REQUEST_SUCCESS) {
                    data?.apply {
                        if (data.size == 2) {
                            val offValue =
                                (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
                            SPUtils.getInstance().put(AppConstant.OFF_TIME_SET, offValue)
                            //Timber.d( "readMsgスリープ: $offValue")
                            Timber.d( "$DEBUG_TAG read sleep time: $offValue")
                            ilensOffTimeData.postValue(IlensUtils.getOffShowTime(this@IlensActivity))
                        }
                    }
                } else {
                    Timber.d( "$DEBUG_TAG read sleep time: failed.")
                }
            }

            // send cmd（read callback）
            bleManager.write(
                byteArrayOf(TYPE_READ_CALLBACK,0x01), GlobalConfig.ILENS_SETTINGS_SERVICE,GlobalConfig.ILENS_CMD_CHARACTERISTIC
            ) { code -> Timber.d("$DEBUG_TAG write cmd code :$code") }
            
            // query Resource Version
            queryResourceVersion()
        }
    }
    
    /**
     * CmdCharacteristicManager.CmdNotifyListener
     */
    override fun onCmdNotify(data: ByteArray) {
        Timber.d("IlensActivity notify: ${data.joinToString(" ") { "%02X".format(it) }}")
        if (data.size >= 3 && data[0] == TYPE_READ_CALLBACK && data[1] == 0x01.toByte()) {
            val length = data[2].toInt() and 0xFF
            if (data.size >= 3 + length && length > 0) {
                val resourceVersion = String(data, 3, length).trim('\u0000')
                Timber.d("Resource version: $resourceVersion")
                runOnUiThread {
                    mBinding.tvResourceVersion.text = resourceVersion
                }
            }
        }
    }

    /**
     * query Resource Version
     * Write [0x10, 0x01] -> Notify [0x10, 0x01, length, version_data]
     */
    private fun queryResourceVersion() {
        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC)

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            byteArrayOf(TYPE_READ_CALLBACK, 0x01),
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    Timber.d("Resource version query sent, code: $code")
                    if (code != 0) {
                        runOnUiThread {
                            mBinding.tvResourceVersion.text = "--"
                        }
                    }
                }
            }
        )
    }

    private fun readBluetoothName() {
        Log.i("TAGPM", " ==========> readBluetoothName")
        val name = IlensUtils.getIlensName(this@IlensActivity)
        Timber.d("$DEBUG_TAG Read Bluetooth name: $name")
        runOnUiThread {
            mBinding.tvBluetoothName.text = name.ifEmpty { "Not Set" }
        }
    }

    private fun showBluetoothNameDialog() {
        val currentName = mBinding.tvBluetoothName.text.toString()
        val editText = android.widget.EditText(this).apply {
            hint = "Please enter a Bluetooth name (maximum 20 characters)."
            if (currentName != "Click Settings" && currentName != "Not Set") {
                setText(currentName)
            }
            filters = arrayOf(android.text.InputFilter.LengthFilter(50))
            setSingleLine()
        }

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Setting Bluetooth name")
            .setView(editText)
            .setPositiveButton("OK") { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) {
                    setBluetoothName(newName)
                } else {
                    com.okra.lisbondemo.utils.ToastUtils.showToast("Name Cannot Be Empty")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.BLACK)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.BLACK)
    }

    private fun setBluetoothName(name: String) {
        val data = name.toByteArray(Charsets.UTF_8)
        bleManager.write(
            data,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_DEVICE_NAME_CHARACTERISTIC
        ) { code ->
            runOnUiThread {
                if (code == Constants.REQUEST_SUCCESS) {
                    Timber.d("$DEBUG_TAG Bluetooth name set successfully: $name")
                    mBinding.tvBluetoothName.text = name
                    com.okra.lisbondemo.utils.ToastUtils.showToast("successfully")
                    IlensUtils.setName(name)
                } else {
                    Timber.e("$DEBUG_TAG Failed to set Bluetooth name: code=$code")
                    com.okra.lisbondemo.utils.ToastUtils.showToast("Failed")
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        CmdCharacteristicManager.removeListener(this)
    }
}
