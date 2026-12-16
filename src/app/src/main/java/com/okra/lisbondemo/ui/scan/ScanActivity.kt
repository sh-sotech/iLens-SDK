package com.okra.lisbondemo.ui.scan

import android.Manifest
import android.app.AlertDialog
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.OnLifecycleEvent
import com.hwangjr.rxbus.RxBus
import com.hwangjr.rxbus.annotation.Subscribe
import com.okra.lisbondemo.livedata.Status
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.listener.BluetoothStateListener
import com.inuker.bluetooth.library.search.SearchRequest
import com.inuker.bluetooth.library.search.SearchResult
import com.inuker.bluetooth.library.search.response.SearchResponse
import com.inuker.bluetooth.library.utils.BluetoothUtils
import com.okra.lisbondemo.BleConnectLogic
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.MainActivity
import com.okra.lisbondemo.R
import com.okra.lisbondemo.base.BaseActivity
import com.okra.lisbondemo.bean.Ilens
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.databinding.ActivityScanBinding
import com.okra.lisbondemo.event.ConnectEvent
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.service.ForegroundService
import com.okra.lisbondemo.ui.adapter.IlensAdapter
import com.okra.lisbondemo.utils.SPUtils
import com.okra.lisbondemo.utils.contains
import com.okra.lisbondemo.utils.toGone
import com.okra.lisbondemo.utils.toInVisible
import com.okra.lisbondemo.utils.toVisible
import timber.log.Timber

import java.util.*

/**
 * スキャンアクティビティ
 * Bluetoothデバイスのスキャン、接続機能を提供
 */
class ScanActivity : BaseActivity(), View.OnClickListener {

    // GPS開放要求コード
    private val REQUEST_CODE_OPEN_GPS = 1
    // 位置情報権限要求コード
    private val REQUEST_CODE_PERMISSION_LOCATION = 2

    // ViewBindingを使用してレイアウトにアクセス
    private val mBinding by lazy { ActivityScanBinding.inflate(layoutInflater) }
    // Ilensデバイスリストアダプター
    private var adapter: IlensAdapter? = null
    // Ilensデバイスリスト
    private val ilensList: ArrayList<Ilens> = ArrayList<Ilens>()
    // カウントダウン時間
    private var countTime = 20;
    // カウントダウンタイマー
    private var mCountDownTimer: Timer? = null
    // カウントダウンタスク
    private var mCountDownTask: TimerTask? = null
    // Bluetooth開閉状態
    private var openOrClosed: Boolean? = null
    // 接続例外カウントダウン
    private var mConnectExcCd: CountDownTimer? = null

    /**
     * アクティビティ作成時の初期化処理
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(mBinding.root)
        RxBus.get().register(this)

        // アプリのtargetSdkVersionを確認
        val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
        val targetSdkVersion = applicationInfo.targetSdkVersion
        Log.i("BLE_DEBUG", "現在のアプリtargetSdkVersion: $targetSdkVersion")

        if (!BluetoothUtils.isBluetoothEnabled()) {
            GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_NOT_AVAILABLE)
        }
        checkPermissions(true)

        val mMac = SPUtils.getInstance().getString(AppConstant.LAST_CONNECTED_DEVICE_MAC, "")
        ClientManager.getClient().disconnect(mMac)//手動で一度切断
        BleConnectLogic.getInstance(this)?.stopTime()
    }

    /**
     * ViewModelの監視設定
     */
    override fun observeViewModel() {
        // Bluetoothステータスの監視
        GlobalStatus.bluetoothStatus.observe(this) {
            mBinding.run {
                flSearch.content.isEnabled = true
                when (it) {
                    Status.BLUETOOTH_CONNECT_OUT -> {
                        // Bluetooth接続切断時の処理
                    }

                    Status.DEFAULT -> {
                        // デフォルト状態の処理
                        tvBleNotOpen.toGone()
                        flSearch.content.toVisible()
                        flSearch.ivBle.toVisible()
                        flSearch.ivBle.setImageDrawable(resources.getDrawable(R.drawable.search))
                        flSearch.tvBle.setText(R.string.str_search_device)
                        tvTips.setText(R.string.tip_ble_search)
                    }

                    Status.SEARCHING -> {
                        // 検索中の処理
                        tvBleNotOpen.toGone()
                        flSearch.ivBle.toGone()
                        lotttieView.toVisible()
                        lotttieView.playAnimation()
                        flSearch.tvBle.text =
                            String.format(resources.getString(R.string.tip_bluetooth_seconds, countTime))
                        tvTips.text =
                            String.format(resources.getString(R.string.tip_bluetooth_serching), 0)
                    }

                    Status.BLUETOOTH_NOT_AVAILABLE -> {
                        // Bluetooth利用不可時の処理
                        stopSearch()
                        cancelTimer()
                        handleBleNotOpen()
                    }

                    Status.SEARCH_FINISH -> {
                        // 検索完了時の処理
                        cancelTimer()
                        lotttieView.cancelAnimation()
                        lotttieView.toGone()
                        tvBleNotOpen.toGone()
                        tvTips.setText(R.string.tip_nomore_devices)
                        flSearch.ivBle.toVisible()
                        flSearch.ivBle.setImageDrawable(resources.getDrawable(R.drawable.scan_refresh))
                        flSearch.tvBle.setText(R.string.tip_research)
                        flSearch.content.isClickable = true
                        flSearch.content.isEnabled = true
                    }

                    Status.BLUETOOTH_CONNECTING -> {
                        // Bluetooth接続中の処理
                        stopSearch()
                        startConnectWithNoResException()
                    }

                    Status.BLUETOOTH_CONNECT_RESULTED -> {
                        // Bluetooth接続成功時の処理
                    }

                    Status.BLUETOOTH_CONNECT_FAILED -> {
                        // Bluetooth接続失敗時の処理
                        if (mConnectExcCd != null) {
                            mConnectExcCd!!.cancel()
                        }
                    }
                }
            }
        }
        
        // Bluetoothステートリスナーの登録
        ClientManager.getClient().registerBluetoothStateListener(object : BluetoothStateListener() {
            override fun onBluetoothStateChanged(openOrClosed: Boolean) {
                this@ScanActivity.openOrClosed = openOrClosed
                if (openOrClosed) {
                    GlobalStatus.bluetoothStatus.postValue(Status.DEFAULT)
                } else {
                    if (!BluetoothUtils.isBluetoothEnabled()) {
                        Log.i("TAGPM ", "onBluetoothStateChanged: BLUETOOTH_NOT_AVAILABLE")
                        GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_NOT_AVAILABLE)
                    }
                }
            }
        })
    }

    /**
     * 検索を停止
     */
    private fun stopSearch() {
        ClientManager.getClient().stopSearch()
    }

    /**
     * Bluetooth未開放時の処理
     */
    private fun ActivityScanBinding.handleBleNotOpen() {
        tvBleNotOpen.toVisible()
        flSearch.content.toInVisible()

        val builder = SpannableStringBuilder()
        val str = resources.getString(R.string.str_bluetooth_searching)
        builder.append(str)
        val start = str.indexOf('?') + 1
        val clickAble = object : ClickableSpan() {
            override fun onClick(widget: View) {
                try {
                    if (!BluetoothUtils.openBluetooth()) {
                        widget.context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    widget.context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                }
            }
        }
        builder.setSpan(clickAble, start, str.length , Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)

        //設定部分文字颜色
        val foregroundColorSpan = ForegroundColorSpan(Color.parseColor("#0000FF"))
        builder.setSpan(
            foregroundColorSpan,
            start,
            str.length ,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        tvTips.setMovementMethod(LinkMovementMethod.getInstance())
        tvTips.setText(builder)
    }
    private fun cancelTimer() {
        mCountDownTimer?.apply {
            purge()
            cancel()
            mCountDownTimer = null
            countTime = 20
        }
    }

    private fun startConnectWithNoResException() {
        if (mConnectExcCd != null) {
            mConnectExcCd!!.cancel()
        }
        mConnectExcCd = object : CountDownTimer(
            (21 * 1000).toLong(), 1000
        ) {
            override fun onTick(millisUntilFinished: Long) {

            }

            override fun onFinish() {
                //連不上也没有回调的异常情况下
                Timber.d( "onFinish: Bluetooth接続タイムアウト。。。。")
                GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)
            }
        }
        mConnectExcCd?.start()

    }

    override fun initViewBinding() {
        mBinding.run {
            flSearch.content.setOnClickListener(this@ScanActivity)
            adapter = IlensAdapter(
                this@ScanActivity,
                ilensList
            )
            vpMain.adapter = adapter
            vpMain.offscreenPageLimit = 5
//            vpMain.setPageTransformer(CardTransformer())
        }
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.fl_search -> {
                handleConnect()
            }
        }

    }

    private fun handleConnect() {
        mBinding.run {
            Log.d("TAG", "handleConnect: ${GlobalStatus.bluetoothStatus.value}")
            when (GlobalStatus.bluetoothStatus.value) {
                Status.DEFAULT -> {
                    Log.d("TAG", "handleConnect: DEFAULT")
                    checkPermissions(true)
                }

                Status.SEARCHING -> {

                }

                Status.BLUETOOTH_NOT_AVAILABLE -> {
                    stopSearch()
                    cancelTimer()
                }

                Status.SEARCH_FINISH -> {
                    Log.d("TAG", "handleConnect: SEARCH_FINISH")
                    checkPermissions(true)
                }

                else -> {
                    checkPermissions(true)
                }
            }
        }

    }

    private fun checkPermissions(startScan: Boolean) {
        // 使用现代方式获取BluetoothAdapter
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val bluetoothAdapter = bluetoothManager.adapter

        Log.i("BLE_DEBUG", "checkPermissions: bluetoothAdapter.isEnabled=${bluetoothAdapter.isEnabled}")
        if (!bluetoothAdapter.isEnabled || this@ScanActivity.openOrClosed == false) { //bluetoothAdapter.isEnabled 红米手机偶现蓝牙关闭 该值为false
            Toast.makeText(this, getString(R.string.tip_open_bluetooth), Toast.LENGTH_LONG).show()
            return
        }

        // 只保留蓝牙扫描相关的必要权限
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12及以上需要新的蓝牙权限
            Log.i("BLE_DEBUG", "需要Android 12の権限")
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            // Android 12以下只需要定位权限
            Log.i("BLE_DEBUG", "需要Android 12以下の権限")
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }

        val permissionDeniedList: MutableList<String> = ArrayList()
        for (permission in permissions) {
            val permissionCheck = ContextCompat.checkSelfPermission(this, permission)
            Log.i("BLE_DEBUG", "権限チェック: $permission - ${if (permissionCheck == PackageManager.PERMISSION_GRANTED) "既承認" else "未承認"}")
            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                onPermissionGranted(permission)
            } else {
                permissionDeniedList.add(permission)
            }
        }
        if (!permissionDeniedList.isEmpty()) {
            Log.i("BLE_DEBUG", "未承認権限リスト: ${permissionDeniedList.joinToString()}")
            val deniedPermissions = permissionDeniedList.toTypedArray()
            ActivityCompat.requestPermissions(
                this,
                deniedPermissions,
                REQUEST_CODE_PERMISSION_LOCATION
            )
        } else {
            if (startScan) {
                Log.i("BLE_DEBUG", "全権限既承認、スキャン開始")
                searchDevice()
                mBinding.flSearch.content.isClickable = false
                mBinding.flSearch.content.isEnabled = false
            }
        }
    }

    private fun onPermissionGranted(permission: String?) {
        when (permission) {
            Manifest.permission.ACCESS_FINE_LOCATION -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !checkGPSIsOpen()) {
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.str_tip))
                    .setMessage(getString(R.string.str_need_bluetooth_permission))
                    .setNegativeButton(
                        getString(R.string.str_cancel)
                    ) { dialog, which ->

                    }
                    .setPositiveButton(
                        getString(R.string.str_set_up)
                    ) { dialog, which ->
                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        startActivityForResult(intent, REQUEST_CODE_OPEN_GPS)
                    }
                    .setCancelable(false)
                    .show()
            } else {
//                try {
//                    App.INSTANCE.setUpLocation()
//                } catch (e: java.lang.Exception) {
//                    throw RuntimeException(e)
//                }
            }
        }
    }


    @Subscribe
    @OnLifecycleEvent(Lifecycle.Event.ON_RESUME)
    fun onConnectEvent(event: ConnectEvent) {
        if (event.code == Constants.CODE_CONNECT) {
            GlobalStatus.bluetoothStatus.value=Status.BLUETOOTH_CONNECT_RESULTED
            Timber.d( "onConnectEvent: 接続上新デバイス、再利用サービス追加断開監聽")
            startService(Intent(this, ForegroundService::class.java).putExtra("one",true));

            SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_MAC, event.mac)
//            SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, event.name)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } else {
//            ilensViewModel.ilensStatus.postValue(IlensStatus.CONNECT_FAILED)
            GlobalStatus.bluetoothStatus.value=Status.BLUETOOTH_CONNECT_FAILED
        }
    }

    private fun checkGPSIsOpen(): Boolean {
        val locationManager = this.getSystemService(LOCATION_SERVICE) as LocationManager
            ?: return false
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_OPEN_GPS) {
            if (checkGPSIsOpen()) {
                //dowork
            }
        }
    }

    private fun isAdded(ilens: Ilens): Boolean {
        for (ig in ilensList) {
            if (ig.mac.equals(ilens.mac)) {
                return true
            }
        }
        return false
    }

    override fun onDestroy() {
        cancelTimer()
        super.onDestroy()
        RxBus.get().unregister(this)

        if (mConnectExcCd != null) {
            mConnectExcCd!!.cancel()
        }
    }

    private fun searchDevice() {
        if (mCountDownTimer != null) {
            mCountDownTimer?.cancel()
            mCountDownTimer = null
        }
        mCountDownTimer = Timer()
        mCountDownTask = object : TimerTask() {
            override fun run() {
                mBinding.run {
                    if (countTime <= 0) {
                        cancelTimer()
                        return@run
                    }
                    countTime--
                    runOnUiThread {
                        flSearch.tvBle.text =
                            String.format(
                                resources.getString(R.string.tip_bluetooth_seconds),
                                countTime
                            )
                    }
                }
            }
        }
        mCountDownTimer?.schedule(mCountDownTask, 1000, 1000)
        ilensList.clear()
        adapter?.notifyDataSetChanged()

        Log.i("BLE_DEBUG", "準備開始Bluetoothスキャン")
        val request = SearchRequest.Builder()
            .searchBluetoothLeDevice(10000, 2).build()

        try {
            ClientManager.getClient().search(request, mSearchResponse)
            Log.i("BLE_DEBUG", "Bluetoothスキャン起動")
        } catch (e: Exception) {
            Log.e("BLE_DEBUG", "Bluetoothスキャン起動失敗", e)
        }
    }

    val mSearchResponse: SearchResponse = object : SearchResponse {
        override fun onSearchStarted() {
            Log.i("BLE_DEBUG", "onSearchStarted: スキャン開始")
            GlobalStatus.bluetoothStatus.postValue(Status.SEARCHING)
        }

        override fun onDeviceFounded(device: SearchResult) {
//            Log.i("BLE_DEBUG", "onDeviceFounded: ${device.name}, MAC: ${device.address}")
            val target = byteArrayOf( 0x69,
                0x4C,
                0x65,
                0x6E,
                0x73,
                0x2d,
                0x73)
            var target1  = byteArrayOf(0x47, 0x55, 0x49, 0x44, 0x45)
            if (device.name != null
                && (device.scanRecord.contains(target) || device.scanRecord.contains(target1))) {
                Log.i("BLE_DEBUG", "見つかったデバイス: ${device.name}")
                val ilens = Ilens(
                    device.name,
                    device.address,
                    device.rssi,
                    device.device
                )
                if (!isAdded(ilens)) {
                    ilensList.add(ilens)
                    adapter!!.setIlensList(ilensList)
                    mBinding.tvTips.post {
                        mBinding.tvTips.text = String.format(
                            resources.getString(R.string.tip_bluetooth_serching),
                            ilensList.size
                        )
                    }
                }
            }
        }

        override fun onSearchStopped() {
            Log.i("BLE_DEBUG", "onSearchStopped: スキャン停止")
            GlobalStatus.bluetoothStatus.postValue(Status.SEARCH_FINISH)
        }

        override fun onSearchCanceled() {
            Log.i("BLE_DEBUG", "onSearchCanceled: スキャンキャンセル")
            GlobalStatus.bluetoothStatus.postValue(Status.SEARCH_FINISH)
        }
    }
}