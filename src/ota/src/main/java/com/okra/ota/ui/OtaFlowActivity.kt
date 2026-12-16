package com.okra.ota.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.okra.ota.R
import com.okra.ota.ClientManager
import com.inuker.bluetooth.library.connect.response.BleConnectResponse
import com.inuker.bluetooth.library.model.BleGattProfile
import com.inuker.bluetooth.library.Constants

class OtaFlowActivity : AppCompatActivity() {

    private var mac: String? = null
    private var name: String? = null

    private lateinit var tvTitle: TextView
    private lateinit var tvStep1: TextView
    private lateinit var tvStep2: TextView
    private lateinit var btnStep1: Button
    private lateinit var btnStep2: Button
    private lateinit var tvGuide: TextView
    private lateinit var btnReconnect: Button
    private lateinit var cvReconnect: CardView

    private var step1Done = false
    private var step2Done = false
    private var needReconnect = false
    private var reconnecting = false
    private var retryLeft = 3

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val which = res.data?.getStringExtra("which")
            if (which == "AP_SENSOR") {
                step1Done = true
                updateStep1Status(true)
                needReconnect = res.data?.getBooleanExtra("need_reconnect", false) == true
                if (needReconnect) {
                    showReconnectGuide()
                    startAutoReconnect()
                } else {
                    enableStep2()
                }
            } else if (which == "RESOURCE") {
                step2Done = true
                updateStep2Status(true)
                if (step1Done && step2Done) {
                    showCompletionDialog()
                }
            }
        }
    }

    private val reconnectLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            mac = res.data?.getStringExtra("mac")
            name = res.data?.getStringExtra("name")
            tvTitle.text = "デバイス: ${name ?: "Unknown"}"
            hideReconnectGuide()
            enableStep2()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ota_flow)
        mac = intent.getStringExtra("mac")
        name = intent.getStringExtra("name")
        initViews()
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tvTitle)
        tvStep1 = findViewById(R.id.tvStep1)
        tvStep2 = findViewById(R.id.tvStep2)
        btnStep1 = findViewById(R.id.btnStep1)
        btnStep2 = findViewById(R.id.btnStep2)
        tvGuide = findViewById(R.id.tvGuide)
        btnReconnect = findViewById(R.id.btnReconnect)
        cvReconnect = findViewById(R.id.cvReconnect)

        if (name != null) {
            tvTitle.text = "デバイス: $name"
        }

        btnStep1.setOnClickListener {
            showStep1ConfirmDialog()
        }
        btnStep2.setOnClickListener {
            showStep2ConfirmDialog()
        }

        btnReconnect.setOnClickListener {
            val itn = Intent(this, ScanActivity::class.java)
            itn.putExtra("returnResult", true)
            reconnectLauncher.launch(itn)
        }
    }

    private fun showStep1ConfirmDialog() {
        AlertDialog.Builder(this)
            .setTitle("Step 1 開始")
            .setMessage("AP+Sensor ファームウェアのアップグレードを開始します\n\n重要なお知らせ：\n• アップグレード中はデバイスを接続したままにしてください\n• アプリを閉じないでください\n• デバイスのバッテリー残量を十分に確保してください（30%以上）\n• アップグレード完了後、デバイスは自動的に再起動します\n\n続行しますか？")
            .setPositiveButton("確定") { _, _ ->
                val itn = Intent(this, OtaUpgradeActivity::class.java)
                itn.putExtra("mac", mac)
                itn.putExtra("which", "AP_SENSOR")
                launcher.launch(itn)
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun showStep2ConfirmDialog() {
        AlertDialog.Builder(this)
            .setTitle("Step 2 開始")
            .setMessage("Resource リソースのアップグレードを開始します\n\n重要なお知らせ：\n• アップグレード中はデバイスを接続したままにしてください\n• アプリを閉じないでください\n• デバイスのバッテリー残量を十分に確保してください（30%以上）\n\n続行しますか？")
            .setPositiveButton("確定") { _, _ ->
                val itn = Intent(this, OtaUpgradeActivity::class.java)
                itn.putExtra("mac", mac)
                itn.putExtra("which", "RESOURCE")
                launcher.launch(itn)
            }
            .setNegativeButton("キャンセル", null)
            .show()
    }

    private fun updateStep1Status(completed: Boolean) {
        if (completed) {
            tvStep1.text = "✅ AP+Sensor ファームウェア アップグレード - 完了"
            tvStep1.setTextColor(Color.parseColor("#4CAF50"))
            btnStep1.isEnabled = false
            btnStep1.text = "完了"
            btnStep1.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#9E9E9E"))
        }
    }

    private fun updateStep2Status(completed: Boolean) {
        if (completed) {
            tvStep2.text = "✅ Resource リソース アップグレード - 完了"
            tvStep2.setTextColor(Color.parseColor("#4CAF50"))
            btnStep2.isEnabled = false
            btnStep2.text = "完了"
            btnStep2.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#9E9E9E"))
        }
    }

    private fun enableStep2() {
        tvStep2.text = "Resource リソース アップグレード"
        tvStep2.setTextColor(Color.parseColor("#212121"))
        btnStep2.isEnabled = true
        btnStep2.text = "Step 2 開始"
        btnStep2.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#2196F3"))
    }

    private fun showCompletionDialog() {
        AlertDialog.Builder(this)
            .setTitle("🎉 アップグレード完了！")
            .setMessage("おめでとうございます！すべてのアップグレード手順が完了しました。\n\nデバイスファームウェアが最新バージョンに正常にアップグレードされました。")
            .setPositiveButton("確定") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun showReconnectGuide() {
        cvReconnect.visibility = View.VISIBLE
        tvGuide.text = "⚠️ AP+Sensor アップグレード完了、デバイスが再起動しました\n\nデバイスの再起動が完了するまでお待ちください。完了後、下のボタンをクリックしてデバイスを再接続し、Step 2 アップグレードを続行してください。"
        btnStep2.isEnabled = false
        btnStep2.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#9E9E9E"))
    }

    private fun hideReconnectGuide() {
        cvReconnect.visibility = View.GONE
    }

    private fun startAutoReconnect() {
        if (reconnecting) return
        reconnecting = true
        retryLeft = 3
        attemptReconnect()
    }

    private fun attemptReconnect() {
        val targetMac = mac
        if (targetMac.isNullOrEmpty()) {
            tvGuide.text = "⚠️ デバイス情報が記録されていません\n\n下のボタンをクリックしてデバイスを手動で再接続してください。"
            reconnecting = false
            return
        }
        tvGuide.text = "🔄 デバイスの自動再接続中...\n\n残り再試行回数: $retryLeft\n\n自動再接続に失敗した場合は、下のボタンをクリックして手動で接続してください。"
        ClientManager.getClient().connect(targetMac, object : BleConnectResponse {
            override fun onResponse(code: Int, profile: BleGattProfile?) {
                if (code == Constants.REQUEST_SUCCESS) {
                    tvTitle.text = "デバイス: ${name ?: "Unknown"}"
                    tvGuide.text = "✅ デバイス接続成功！\n\nこれで Step 2 アップグレードを続行できます。"
                    reconnecting = false
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        hideReconnectGuide()
                        enableStep2()
                    }, 2000)
                } else {
                    retryLeft--
                    if (retryLeft > 0) {
                        tvGuide.postDelayed({ attemptReconnect() }, 3000)
                    } else {
                        tvGuide.text = "❌ 自動再接続に失敗しました\n\n下のボタンをクリックしてデバイスを手動で再接続し、Step 2 アップグレードを続行してください。"
                        reconnecting = false
                    }
                }
            }
        })
    }
}
