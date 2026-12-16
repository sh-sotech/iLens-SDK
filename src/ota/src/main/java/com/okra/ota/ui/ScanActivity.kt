package com.okra.ota.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleConnectResponse
import com.inuker.bluetooth.library.search.SearchRequest
import com.inuker.bluetooth.library.search.SearchResult
import com.inuker.bluetooth.library.search.response.SearchResponse
import com.inuker.bluetooth.library.model.BleGattProfile
import com.okra.ota.ClientManager
import com.okra.ota.R

class ScanActivity : AppCompatActivity() {

    private val REQUEST_PERMS = 100
    private lateinit var lvDevices: ListView
    private lateinit var tvCount: TextView
    private val devices = mutableListOf<SearchResult>()
    private lateinit var adapter: ArrayAdapter<String>
    private var selectedMac: String? = null
    private var selectedName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_scan)
        lvDevices = findViewById(R.id.lvDevices)
        tvCount = findViewById(R.id.tvCount)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_single_choice, mutableListOf())
        lvDevices.adapter = adapter
        lvDevices.choiceMode = ListView.CHOICE_MODE_SINGLE
        lvDevices.setOnItemClickListener { _, _, position, _ ->
            val item = devices[position]
            selectedMac = item.address
            selectedName = item.name
        }

        findViewById<View>(R.id.btnScan).setOnClickListener { checkPermsAndScan() }
        findViewById<View>(R.id.btnStop).setOnClickListener { stopScan() }
        findViewById<View>(R.id.btnConnect).setOnClickListener { connectAndGo() }
    }

    private fun checkPermsAndScan() {
        // 権限を確認
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) else arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val need = perms.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) {
            // 権限がない場合、権限をリクエスト
            ActivityCompat.requestPermissions(this, need.toTypedArray(), REQUEST_PERMS)
            return
        }
        
        // 権限がある場合、直接スキャンを開始
        startScan()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                // 権限が付与された後、直接スキャンを開始
                startScan()
            } else {
                Toast.makeText(this, "権限が拒否されました。スキャンを開始できません", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startScan() {
        devices.clear()
        adapter.clear()
        tvCount.text = "発見済み: 0 台"
        selectedMac = null
        selectedName = null
        val request = SearchRequest.Builder().searchBluetoothLeDevice(10000, 2).build()
        ClientManager.getClient().search(request, object : SearchResponse {
            override fun onSearchStarted() {
                Toast.makeText(this@ScanActivity, "スキャン開始", Toast.LENGTH_SHORT).show()
            }
            override fun onDeviceFounded(device: SearchResult) {
                val name = device.name ?: return
                if (name.contains("iLens", true) || name.contains("GUIDE", true)) {
                    // 重複を除去
                    if (devices.none { it.address == device.address }) {
                        devices.add(device)
                        adapter.add("${name}  (${device.address})  rssi=${device.rssi}")
                        tvCount.post { tvCount.text = "発見済み: ${devices.size} 台" }
                    }
                }
            }
            override fun onSearchStopped() {}
            override fun onSearchCanceled() {}
        })
    }

    private fun stopScan() {
        ClientManager.getClient().stopSearch()
    }

    private fun connectAndGo() {
        val mac = selectedMac
        if (mac.isNullOrEmpty()) {
            Toast.makeText(this, "リストからデバイスを選択してください", Toast.LENGTH_SHORT).show()
            return
        }
        val returnResult = intent?.getBooleanExtra("returnResult", false) == true
        ClientManager.getClient().connect(mac, object : BleConnectResponse {
            override fun onResponse(code: Int, profile: BleGattProfile?) {
                if (code == Constants.REQUEST_SUCCESS) {
                    if (returnResult) {
                        val data = Intent().apply {
                            putExtra("mac", mac)
                            putExtra("name", selectedName)
                        }
                        setResult(RESULT_OK, data)
                        finish()
                    } else {
                        val it = Intent(this@ScanActivity, OtaFlowActivity::class.java)
                        it.putExtra("mac", mac)
                        it.putExtra("name", selectedName)
                        startActivity(it)
                        finish()
                    }
                } else {
                    Toast.makeText(this@ScanActivity, "接続失敗: $code", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}
