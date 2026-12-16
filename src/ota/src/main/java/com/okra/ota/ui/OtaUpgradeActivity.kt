package com.okra.ota.ui

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.channel.CRC16
import com.inuker.bluetooth.library.connect.response.*
import com.okra.ota.ClientManager
import com.okra.ota.OtaConfig
import com.okra.ota.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

class OtaUpgradeActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvBackHint: TextView
    private lateinit var tvWarningText: TextView
    private lateinit var ivStatusIcon: ImageView
    private lateinit var btnAction: Button
    private lateinit var progress: ProgressBar

    private var mac: String? = null
    private var which: String? = null // AP_SENSOR or RESOURCE

    private var mtu: Int = 247
    private var total: Int = 0
    private var index: Short = 0
    private var missedIndex: Short = -1
    private var sending = false

    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var waitingReboot = false
    private var countdownLeft = 30

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ota_upgrade)
        initViews()

        mac = intent.getStringExtra("mac")
        which = intent.getStringExtra("which")
        val upgradeType = if (which == "AP_SENSOR") "AP+Sensor" else "Resource"
        tvTitle.text = "$upgradeType アップグレード"
        
        // アップグレードタイプに応じてヒントを更新
        if (which == "AP_SENSOR") {
            tvWarningText.text = "• アップグレード中はデバイスを接続したままにしてください\n• アプリを閉じたりページを離れたりしないでください\n• デバイスのバッテリー残量を十分に確保してください（30%以上推奨）\n• アップグレード完了後、デバイスは自動的に再起動します\n• 再起動後、デバイスを再接続する必要があります"
        } else {
            tvWarningText.text = "• アップグレード中はデバイスを接続したままにしてください\n• アプリを閉じたりページを離れたりしないでください\n• デバイスのバッテリー残量を十分に確保してください（30%以上推奨）\n• アップグレード中にデバイスが再起動する場合があります"
        }

        btnAction.setOnClickListener {
            showConfirmDialog(upgradeType)
        }
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tvTitle)
        tvStatus = findViewById(R.id.tvStatus)
        tvProgress = findViewById(R.id.tvProgress)
        tvBackHint = findViewById(R.id.tvBackHint)
        tvWarningText = findViewById(R.id.tvWarningText)
        ivStatusIcon = findViewById(R.id.ivStatusIcon)
        btnAction = findViewById(R.id.btnAction)
        progress = findViewById(R.id.pb)
    }

    private fun showConfirmDialog(upgradeType: String) {
        AlertDialog.Builder(this)
            .setTitle("アップグレード確認")
            .setMessage("$upgradeType ファームウェアのアップグレードを開始します\n\nアップグレード中：\n• デバイスを接続したままにしてください\n• アプリを閉じないでください\n• デバイスのバッテリー残量を十分に確保してください\n\n続行しますか？")
            .setPositiveButton("確定") { _, _ ->
            btnAction.isEnabled = false
                btnAction.text = "アップグレード中..."
                updateStatus("アップグレードファイルを準備中...", Color.parseColor("#2196F3"), android.R.drawable.ic_dialog_info)
            startOta()
        }
            .setNegativeButton("キャンセル", null)
            .setCancelable(false)
            .show()
    }

    override fun onBackPressed() {
        if (sending) {
            // アップグレード中、戻ることを禁止
            Toast.makeText(this, "アップグレード中です。終了しないでください！", Toast.LENGTH_SHORT).show()
            tvBackHint.visibility = View.VISIBLE
            tvBackHint.text = "⚠️ アップグレード中です。ページを離れないでください！"
            return
        }
        if (waitingReboot) {
            // 強制ガイド：デバイス再起動待機中は戻ることを禁止
            Toast.makeText(this, "デバイス再起動中です。しばらくお待ちください ${countdownLeft} 秒", Toast.LENGTH_SHORT).show()
            tvBackHint.visibility = View.VISIBLE
            tvBackHint.text = "⚠️ デバイス再起動中です。終了しないでください！残り ${countdownLeft} 秒"
            return
        }
        super.onBackPressed()
    }

    private fun startOta() {
        val assetName = if (which == "AP_SENSOR") "ap_sensor.zip" else "resource.zip"
        updateStatus("アップグレードファイルを準備中...", Color.parseColor("#2196F3"), android.R.drawable.ic_dialog_info)
        val file = copyAssetToCache(assetName)
        if (file == null) {
            updateStatus("❌ アップグレードファイルのコピーに失敗しました。再試行してください", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
            btnAction.isEnabled = true
            btnAction.text = "再試行"
            return
        }
        updateStatus("デバイスに接続中...", Color.parseColor("#2196F3"), android.R.drawable.ic_dialog_info)
        requestMtuThenNotifyAndSend(file)
    }

    private fun requestMtuThenNotifyAndSend(file: File) {
        ClientManager.getClient().requestMtu(mac, 512, object: BleMtuResponse {
            override fun onResponse(code: Int, data: Int) {
                mtu = if (code == Constants.REQUEST_SUCCESS) data else 247
                openNotifyThenSend(file)
            }
        })
    }

    private fun openNotifyThenSend(file: File) {
        ClientManager.getClient().notify(mac, OtaConfig.ILENS_SERVICE, OtaConfig.ILENS_FILE_CHARACTERISTIC,
            object: BleNotifyResponse {
                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        updateStatus("接続成功、アップグレードデータの送信準備中...", Color.parseColor("#4CAF50"), android.R.drawable.ic_dialog_info)
                        initWorker()
                        sendOtaInfo(file)
                    } else {
                        updateStatus("❌ デバイス接続に失敗しました。エラーコード: $code", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
                        btnAction.isEnabled = true
                        btnAction.text = "再試行"
                    }
                }
                override fun onNotify(service: UUID?, character: UUID?, value: ByteArray?) {
                    value?.let { handleNotify(it) }
                }
            })
    }

    private fun initWorker() {
        handlerThread = HandlerThread("ota-worker").apply { start() }
        handler = Handler(handlerThread!!.looper)
    }

    private fun handleNotify(value: ByteArray) {
        when (value[0].toInt()) {
            1 -> { // success
                sending = false
                if (which == "AP_SENSOR") {
                    // 強制ガイド：このページ内でデバイス再起動を待機
                    runOnUiThread {
                        progress.progress = 100
                        tvProgress.text = "100%"
                        startRebootCountdown()
                    }
                } else {
                    runOnUiThread {
                        progress.progress = 100
                        tvProgress.text = "100%"
                        updateStatus("✅ アップグレード完了！", Color.parseColor("#4CAF50"), android.R.drawable.ic_dialog_info)
                        btnAction.text = "完了"
                        Handler(mainLooper).postDelayed({
                    intent.putExtra("which", which)
                    setResult(Activity.RESULT_OK, intent)
                    finish()
                        }, 1500)
                    }
                }
            }
            2 -> { // failed
                sending = false
                runOnUiThread {
                    updateStatus("❌ アップグレードに失敗しました。デバイス接続を確認して再試行してください", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
                    btnAction.isEnabled = true
                    btnAction.text = "再試行"
                }
            }
            3 -> { // missed
                if (value.size >= 3) {
                    missedIndex = extractShortLE(value, 1)
                    Log.d("OTA", "Missed index: $missedIndex")
                    runOnUiThread {
                        updateStatus("データパケットの欠落を検出しました。再送信中...", Color.parseColor("#FF9800"), android.R.drawable.ic_dialog_info)
                    }
                }
            }
        }
    }

    private fun sendOtaInfo(file: File) {
        index = 0
        total = (file.length() / (mtu - 12)).toInt()
        val info = buildInfoHeader(file)
        ClientManager.getClient().writeNoRsp(mac, OtaConfig.ILENS_SERVICE, OtaConfig.ILENS_FILE_CHARACTERISTIC,
            info, object: BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        runOnUiThread {
                            updateStatus("アップグレードデータの転送を開始...", Color.parseColor("#2196F3"), android.R.drawable.ic_dialog_info)
                        }
                        startSendBundles(file)
                    } else {
                        runOnUiThread {
                            updateStatus("❌ アップグレード情報の送信に失敗しました。エラーコード: $code", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
                        btnAction.isEnabled = true
                            btnAction.text = "再試行"
                        }
                    }
                }
            })
    }

    private fun startSendBundles(file: File) {
        sending = true
        handler?.post(object: Runnable {
            override fun run() {
                if (!sending) return
                try {
                    if (missedIndex != (-1).toShort()) {
                        index = missedIndex
                        missedIndex = -1
                    }
                    val ok = sendBundle(file, index)
                    if (!ok) {
                        sending = false
                        return
                    }
                    val per = (index.toFloat() * 100 / (total.coerceAtLeast(1))).toInt()
                    runOnUiThread {
                        progress.progress = per
                        tvProgress.text = "$per%"
                        tvStatus.text = "データ転送中... $per%"
                    }
                    index++
                    handler?.postDelayed(this, 50)
                } catch (e: Exception) {
                    sending = false
                    runOnUiThread {
                        updateStatus("❌ 送信エラー: ${e.message}", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
                        btnAction.isEnabled = true
                        btnAction.text = "再試行"
                    }
                }
            }
        })
    }

    private fun sendBundle(file: File, idx: Short): Boolean {
        val chunkSize = mtu - 12
        val fis = file.inputStream()
        return try {
            val skip = idx * chunkSize
            fis.skip(skip.toLong())
            val buf = ByteArray(chunkSize)
            val read = fis.read(buf)
            if (read <= 0) return false
            val body = ByteBuffer.allocate(read + 7).apply {
                put(0x02)
                put(shortLE(total.toShort()))
                put(shortLE(idx))
                put(shortLE(read.toShort()))
                put(buf, 0, read)
            }.array()
            val crc = CRC16.getShort(body)
            val packet = ByteBuffer.allocate(body.size + 2).apply {
                put(body)
                put(shortLE(crc))
            }.array()
            ClientManager.getClient().write(mac, OtaConfig.ILENS_SERVICE, OtaConfig.ILENS_FILE_CHARACTERISTIC,
                packet, object: BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code != Constants.REQUEST_SUCCESS) {
                            sending = false
                            runOnUiThread {
                                updateStatus("❌ データ書き込みに失敗しました。エラーコード: $code", Color.parseColor("#F44336"), android.R.drawable.ic_dialog_alert)
                                btnAction.isEnabled = true
                                btnAction.text = "再試行"
                            }
                        }
                    }
                })
            true
        } finally {
            try { fis.close() } catch (_: IOException) {}
        }
    }

    private fun copyAssetToCache(name: String): File? {
        return try {
            val outFile = File(cacheDir, name)
            assets.open(name).use { inp -> outFile.outputStream().use { copyStream(inp, it) } }
            outFile
        } catch (e: Exception) {
            null
        }
    }

    private fun copyStream(inp: InputStream, out: FileOutputStream) {
        val buf = ByteArray(8192)
        while (true) {
            val r = inp.read(buf)
            if (r <= 0) break
            out.write(buf, 0, r)
        }
        out.flush()
    }

    private fun buildInfoHeader(file: File): ByteArray {
        val size = file.length().toInt()
        val md5 = md5Hex(file)
        val md5Bytes = md5.toByteArray()
        val buf = ByteBuffer.allocate(1 + 4 + 32)
        buf.put(0x01)
        buf.put(intLE(size))
        // demoと一致させる：md5文字列のバイトを直接書き込む（長さは32である必要がある）
        if (md5Bytes.size >= 32) {
            buf.put(md5Bytes, 0, 32)
        } else {
            val padding = ByteArray(32)
            System.arraycopy(md5Bytes, 0, padding, 0, md5Bytes.size)
            buf.put(padding)
        }
        return buf.array()
    }

    private fun md5Hex(file: File): String {
        val md = java.security.MessageDigest.getInstance("MD5")
        file.inputStream().use { ins ->
            val buffer = ByteArray(8192)
            while (true) {
                val r = ins.read(buffer)
                if (r <= 0) break
                md.update(buffer, 0, r)
            }
        }
        val hex = md.digest().joinToString("") { String.format("%02x", it) }
        return hex
    }

    private fun intLE(v: Int) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()
    private fun shortLE(v: Short) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v).array()
    private fun extractShortLE(bytes: ByteArray, off: Int): Short {
        return ByteBuffer.wrap(bytes, off, 2).order(ByteOrder.LITTLE_ENDIAN).short
    }

    private fun startRebootCountdown() {
        waitingReboot = true
        countdownLeft = 30
        btnAction.isEnabled = false
        btnAction.text = "デバイス再起動を待機中..."
        tvBackHint.visibility = View.VISIBLE
        updateStatus("✅ アップグレード完了！デバイスが再起動します...", Color.parseColor("#4CAF50"), android.R.drawable.ic_dialog_info)
        
        val runnable = object : Runnable {
            override fun run() {
                if (!waitingReboot) return
                val statusText = if (countdownLeft > 0) {
                    "デバイス再起動中、接続を維持してください...\n残り時間: ${countdownLeft} 秒"
                } else {
                    "デバイス再起動完了"
                }
                tvStatus.text = statusText
                tvBackHint.text = "⚠️ デバイス再起動中です。ページを離れないでください！残り ${countdownLeft} 秒"
                countdownLeft--
                if (countdownLeft >= 0) {
                    tvStatus.postDelayed(this, 1000)
                } else {
                    waitingReboot = false
                    tvBackHint.visibility = View.GONE
                    updateStatus("✅ デバイス再起動完了！", Color.parseColor("#4CAF50"), android.R.drawable.ic_dialog_info)
                    Handler(mainLooper).postDelayed({
                    intent.putExtra("which", which)
                    intent.putExtra("need_reconnect", true)
                    setResult(Activity.RESULT_OK, intent)
                    finish()
                    }, 1000)
                }
            }
        }
        tvStatus.post(runnable)
    }

    private fun updateStatus(text: String, textColor: Int, iconRes: Int) {
        tvStatus.text = text
        tvStatus.setTextColor(textColor)
        ivStatusIcon.setImageResource(iconRes)
        ivStatusIcon.setColorFilter(textColor)
    }
}
