package com.okra.lisbondemo.ui.ota

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.okra.lisbondemo.R

import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.CountDownTimer
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.Settings
import android.util.Log
import android.view.View
import androidx.lifecycle.MutableLiveData
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS
import com.inuker.bluetooth.library.channel.CRC16
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.connect.response.BleNotifyResponse
import com.inuker.bluetooth.library.connect.response.BleUnnotifyResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.base.BaseActivity
import com.okra.lisbondemo.cmd.data.OTADCmdData
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityOkraOtaBinding
import com.okra.lisbondemo.utils.HexUtil
import com.okra.lisbondemo.utils.HexUtil.extractShortFromByteArray
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.ThreadUtils
import com.okra.lisbondemo.utils.ToastUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import com.okra.lisbontools.bean.OtaBean
import com.okra.lisbontools.bluetooth.ota.DelayHolder

import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.UUID

/**
 * OTAアップデートアクティビティ
 * Ilensデバイスのファームウェアアップデート機能を提供
 */
class OkraOtaActivity : BaseActivity() {

    // タイムアウト時間（20秒）
    private val TIMEOUT_DURATION = 20_000L

    // ViewBindingを使用してレイアウトにアクセス
    private val mBinding by lazy { ActivityOkraOtaBinding.inflate(layoutInflater) }
    // OTAステータス管理
    private val otaStatus = MutableLiveData(OTA_STATUS.DEFAULT)

    // OTAファイルパス
    private var otaPath: String? = null;
    // 総パケット数
    private var total = 0
    // 現在のインデックス
    private var index: Short = 0
    // 欠落インデックス
    private var missed_index: Short = -1
    // OTAコマンドデータ
    private var otaData: OTADCmdData? = null
    // ファイルオブジェクト
    lateinit var d: File
    // デバイスMACアドレス
    var mac = IlensUtils.getMac()
    // OTAビーンオブジェクト
    private var mOtaBean: OtaBean? = null
    // ダウンロード必要フラグ
    private var needDownload = true
    // OTAテストフラグ
    private var otaTest = true
    // 戻り可能フラグ
    private var canGoBack = true
    // バンドル開始フラグ
    private var bundleStart = false
    // ファイル入力ストリーム
    var fileInputStream: FileInputStream? = null
    // ハンドラー
    private var handler: Handler? = null
    // 最後の進行率
    private var lastPer = 0
    // ハンドラースレッド
    private var handlerThread: HandlerThread? = null
    // 遅延ホルダー
    private val delayHolder = DelayHolder()
    // MTU値
    private var mtu = 247
    // OTA情報送信メッセージ
    val MSG_SEND_OTA_INFO = 1

    /**
     * OTAステータス列挙型
     */
    enum class OTA_STATUS {
        DEFAULT,        // デフォルト
        CAN_UPDATE,     // アップデート可能
        DOWNLOAD_SUCCESS, // ダウンロード成功
        DOWNLOAD_FAILED,  // ダウンロード失敗
        OTA_SENDING,      // OTA送信中
        OTA_SEND_SUCCESS, // OTA送信成功
        OTA_FAILED        // OTA失敗
    }

    /**
     * ハンドラーコールバック
     */
    private val handlerCallback = Handler.Callback { msg ->
        when (msg.what) {
            MSG_SEND_OTA_INFO -> sendOTAInfo()
        }
        true
    }

    // タイムアウトハンドラー
    private var timeoutHandler: Handler? = null
    // タイムアウト処理ランナブル
    private val timeoutRunnable = Runnable {
        handleTimeout("OTA failed due to timeout!")
    }

    /**
     * カウントダウンタイマー（33秒）
     */
    val mCountDown = object : CountDownTimer(33000, 1000) {
        override fun onTick(millisUntilFinished: Long) {
            mBinding.tvOtaUpgradeStep.text =
                getString(R.string.ota_upgrade_complete_restart, millisUntilFinished / 1000)
        }

        override fun onFinish() {
            canGoBack = true
            bundleStart = false
            finish()
        }
    };

    /**
     * ViewModelの監視設定
     */
    override fun observeViewModel() {
        otaStatus.observe(this) {
            when (it) {
                OTA_STATUS.DEFAULT -> {}
                OTA_STATUS.CAN_UPDATE -> {}
                OTA_STATUS.DOWNLOAD_SUCCESS -> {
                    runOnUiThread {
                        mBinding.clOtaUpgrade.visibility = View.VISIBLE
                        mBinding.llOtaProgres.visibility = View.GONE
                    }
                }

                OTA_STATUS.DOWNLOAD_FAILED -> {
                    runOnUiThread {
                        Log.d("TAG34", "DOWNLOAD_FAILED: ")
                        mBinding.btnOtaDown.text = getString(R.string.ota_download_failed_retry)
                        mBinding.btnOtaDown.setBackgroundResource(R.drawable.shape_blue_radius_33)
                        canGoBack = true
                    }
                }

                OTA_STATUS.OTA_SENDING -> {
                    runOnUiThread {
                        mBinding.tvOtaDownFinish.visibility = View.GONE
                        mBinding.clUpgradeState.visibility = View.VISIBLE
                        mBinding.tvOtaUpgradeStep.text = getString(R.string.ota_upgrade_transferring)
                        mBinding.btnOtaUpgrade.setBackgroundResource(0)
                        mBinding.ivComonSt.setBackgroundResource(R.mipmap.icon_commun)
                    }
                }

                OTA_STATUS.OTA_SEND_SUCCESS -> {
                    runOnUiThread {
                        Log.d("TAG34", "OTA_SUCCESS: ")
                        mBinding.btnOtaUpgrade.text = getString(R.string.ota_upgrade_complete_wait)
                        mCountDown.start()
                    }
                }

                OTA_STATUS.OTA_FAILED -> {
                    runOnUiThread {
                        Log.d("TAG34", "OTA_FAILED: ")
                        mCountDown.cancel()
                        mBinding.ivComonSt.setBackgroundResource(R.mipmap.icon_unline)
                        mBinding.btnOtaUpgrade.setBackgroundResource(R.drawable.shape_blue_radius_33)
                        mBinding.btnOtaUpgrade.text = getString(R.string.ota_upgrade_failed_retry)
                        ToastUtils.showToast(getString(R.string.ota_write_failed))
                        canGoBack = true
                        bundleStart = false
                    }
                }

                else -> {}
            }
        }
    }

    /**
     * バックボタン押下時の処理
     */
    override fun onBackPressed() {
        if (canGoBack) {
            super.onBackPressed()
        } else {
            ToastUtils.showToast(getString(R.string.ota_upgrading))
        }
    }

    /**
     * ビューバインディングの初期化
     */
    override fun initViewBinding() {
        mBinding.apply {
            // OTAアップグレードボタンのクリックリスナー
            btnOtaUpgrade.clickWithTrigger {
                canGoBack = false
                if (!bundleStart)
                    ThreadUtils.getCachedPool().execute {
                        startOta()
                    }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(mBinding.root)
        d = File(Environment.getExternalStorageDirectory(), "OKRA")
        otaPath = d.absolutePath + "/" + "ota.zip"
        needDownload = false
        mBinding.clOtaUpgrade.visibility = View.VISIBLE

        if (File(otaPath).exists()) {
            mBinding.apply {
                llOtaProgres.visibility = View.GONE
                tvOtaDownFinish.text = getString(R.string.ota_file_found)
                val drawable=getDrawable(R.mipmap.icon_ota_down_finish)
                drawable?.setBounds(0, 0, 120, 120);
                tvOtaDownFinish.setCompoundDrawablesRelative(
                    null,
                    drawable,
                    null,
                    null
                )
                btnOtaUpgrade.isEnabled=true
                btnOtaUpgrade.setTextColor(Color.WHITE)
            }

        } else {
            mBinding.apply {
                tvOtaDownFinish.text = getString(R.string.ota_file_not_found)
                val drawable=getDrawable(R.mipmap.icon_unline)
                drawable?.setBounds(0, 0, 120, 120);
                tvOtaDownFinish.setCompoundDrawablesRelative(
                    null,
                    drawable ,
                    null,
                    null
                )
                btnOtaUpgrade.isEnabled=false
                btnOtaUpgrade.setTextColor(Color.GRAY)
            }


        }


        requestMtu(mac)

    }

    private fun requestMtu(mac: String?) {
        ClientManager.getClient().requestMtu(mac, 512, object : BleMtuResponse {
            override fun onResponse(code: Int, data: Int) {
                if (code == Constants.REQUEST_SUCCESS) {
                    mtu = data
                    Timber.d("request mtu success mtu: $data ")
                } else if (code == Constants.REQUEST_FAILED) {
                    Timber.d("request mtu failed mtu: $data")
                }
            }
        })
    }

    private fun openNotify() {
        Log.i("TAG34", "openNotify...: ")

        ClientManager.getClient().notify(mac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_FILE_CHARACTERISTIC,
            object : BleNotifyResponse {
                override fun onResponse(code: Int) {
                    if (code == REQUEST_SUCCESS) {
                        handler?.sendEmptyMessage(MSG_SEND_OTA_INFO)
                    } else {
                        handleFailure()
                    }
                }

                override fun onNotify(service: UUID?, character: UUID?, value: ByteArray?) {
                    value?.let { handleNotifyResponse(it) }
                }

            })

    }

    private fun handleNotifyResponse(value: ByteArray) {
        Timber.d("onNotify:${value.joinToString()} ")
        when (value[0].toByte()) {
            1.toByte() -> handleSuccess()
            2.toByte() -> handleFailure()
            3.toByte() -> handleMissedPacket(value)
        }
    }


    private fun handleMissedPacket(bytes: ByteArray) {
        delayHolder.setMiss()
        missed_index = extractShortFromByteArray(bytes, 1)
        //清空请求队列数据
        ClientManager.getClient().clearRequest(mac, 0)

        //防止收到miss notify的时候写包已结束，如果结束就再开启一次
        ThreadUtils.getCachedPool().execute { sendOTABundle() }
        Timber.d(
            "handleMissedPacket bytes size: ${bytes.size}  index :${
                extractShortFromByteArray(
                    bytes,
                    1
                )
            }"
        )
    }


    private fun handleFailure() {
        val stackTrace = Thread.currentThread().stackTrace
        for (element in stackTrace) {
            Log.d("StackTrace", element.toString())
        }
        otaStatus.postValue(OTA_STATUS.OTA_FAILED)
    }

    private fun handleSuccess() {
        releaseOta()
        bundleStart = true//不可点击
        otaStatus.postValue(OTA_STATUS.OTA_SEND_SUCCESS)
    }


    fun sendOtaBundle(packetIndex: Short, fileInputStream: FileInputStream) {
        try {
            val bytesToSkip = (packetIndex * (mtu - 12)).toLong()
            fileInputStream.channel.position(0)
            fileInputStream.skip(bytesToSkip)
            Timber.d("sendOtaBundle: bytesToSkip $bytesToSkip   packetIndex $packetIndex")
            val byteBuffer = ByteArray(mtu - 12)
            val bytesRead = fileInputStream.read(byteBuffer)
            if (bytesRead != -1 && bundleStart) {
                val dataBody = ByteBuffer.allocate(bytesRead + 7).apply {
                    put(0x02)
                    put(HexUtil.shortToLittleEndian(total.toShort()))
                    put(HexUtil.shortToLittleEndian(packetIndex.toShort()))
                    put(HexUtil.shortToLittleEndian(bytesRead.toShort()))
                    put(byteBuffer, 0, bytesRead)
                }
                val crc16 = CRC16.getShort(dataBody.array())
                val data = ByteBuffer.allocate(bytesRead + 9).apply {
                    put(dataBody.array())
                    put(HexUtil.shortToLittleEndian(crc16))
                }
                sendOtaData(data.array(), packetIndex)
            } else {
                bundleStart = false
                Timber.d("sendOtaBundle: end $bundleStart ")
            }
        } catch (e: IOException) {
            fileInputStream.close()
            handleFailure()
        }
    }

    private fun sendOtaData(data: ByteArray, packetIndex: Short) {


        ClientManager.getClient()
            .write(mac, GlobalConfig.ILENS_SERVICE, GlobalConfig.ILENS_FILE_CHARACTERISTIC, data,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code != REQUEST_SUCCESS) {
                            handleFailure()
                        } else {
                            resetTimeout()
                        }
                    }

                })
        val per = (packetIndex.toFloat() * 100 / total).toInt()

        if (per > lastPer) {
            runOnUiThread {
                mBinding.btnOtaUpgrade.text = getString(R.string.ota_upgrade_progress, per)
                mBinding.pbUpgradeProgress.progress = per
            }
            lastPer = per
        }

        Timber.d("sendOTABundle total $total index $packetIndex")
    }


    private fun resetTimeout() {
        timeoutHandler?.removeCallbacks(timeoutRunnable)
        timeoutHandler?.postDelayed(timeoutRunnable, TIMEOUT_DURATION)
    }

    private fun handleTimeout(message: String, e: IOException? = null) {
        releaseOta()
        handleFailure()
        e?.let { Timber.d(message, it) }
    }

    private fun releaseOta() {
        bundleStart = false
        lastPer = 0
        index = 0
        handler?.removeCallbacksAndMessages(null)
        timeoutHandler?.removeCallbacksAndMessages(null)
        handlerThread?.quitSafely()
        handler = null
        mOtaBean?.let { otaBean ->
            ClientManager.getClient().clearRequest(mac, 0)
            ClientManager.getClient()
                .unnotify(mac, GlobalConfig.ILENS_SERVICE, GlobalConfig.ILENS_FILE_CHARACTERISTIC,
                    object : BleUnnotifyResponse {
                        override fun onResponse(code: Int) {

                        }
                    })

        }
    }

    private fun isInitializationComplete(): Boolean {
        return mOtaBean?.let {
            otaPath?.isNotBlank()
        } ?: false
    }

    private fun initializeHandler() {
        handlerThread = HandlerThread("OtaHandlerThread").apply { start() }
        handler = Handler(handlerThread!!.looper, handlerCallback)
        timeoutHandler = Handler(handlerThread!!.looper)
    }


    private fun startOta() {
        Log.i("TAG34", "startOta: ")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R){
            if (!Environment.isExternalStorageManager()){
                val intent=Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)

            }

        }
        if (otaTest) {
            lastPer = 0
            initializeHandler()
            otaData = OTADCmdData(otaPath)
            Log.i("TAG34", "startOta:otaData=$otaData ")
            openNotify()
        }

    }

    private fun sendOTAInfo() {
        Log.i("TAG34", "sendOTAInfo:... ")
        delayHolder.reset()
        index = 0
        total = otaData!!.size / (mtu - 12)
        Log.i("TAG34", "sendOTAInfo1:... ")

        ClientManager.getClient().writeNoRsp(mac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_FILE_CHARACTERISTIC,
            otaData!!.wrapCmdData(),
            object : BleWriteResponse {
                override fun onResponse(resultCode: Int) {
                    if (resultCode == REQUEST_SUCCESS) {
                        ThreadUtils.getCachedPool().execute { sendOTABundle() }
                    } else {
                        Log.i("TAG34", "sendOTAInfo1 FAIL:... ")

                        handleFailure()
                    }
                }
            })

    }

    private fun sendOTABundle() {

        if (bundleStart) return
        Log.i("TAG34", "sendOTABundle:---- ")
        bundleStart = true
        otaStatus.postValue(OTA_STATUS.OTA_SENDING)

        try {
            fileInputStream = FileInputStream(otaPath)


            val runnable = object : Runnable {
                override fun run() {
                    try {
                        if (!bundleStart) {
                            handler?.removeCallbacksAndMessages(null)
                            fileInputStream!!.close()
                            Timber.d("bundle stoped")
                            return
                        }
                        if (missed_index != (-1).toShort()) {
                            Timber.d("handleMissedPacket set missed index")
                            index = missed_index
                            missed_index = -1
                        }

                        sendOtaBundle(index, fileInputStream!!)

                        index++
                        handler?.postDelayed(this, delayHolder.getDelay())
                    } catch (e: IOException) {
                        handleFailure()
                    }
                }
            }
            handler?.postDelayed(runnable, 50)
        } catch (e: IOException) {
            handleFailure()
        }
    }



    override fun onDestroy() {
        bundleStart = false
        ClientManager.getClient()
            .unnotify(mac, GlobalConfig.ILENS_SERVICE, GlobalConfig.ILENS_FILE_CHARACTERISTIC,
                object : BleUnnotifyResponse {
                    override fun onResponse(code: Int) {
                        Log.d("TAG34", "unnotify onResponse: $code")
                    }

                })
        super.onDestroy()
    }
}