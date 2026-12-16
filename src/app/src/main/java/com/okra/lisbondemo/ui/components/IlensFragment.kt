package com.okra.lisbondemo.ui.components


import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.MutableLiveData
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.base.BaseFragment
import com.okra.lisbondemo.bean.Ilens
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.databinding.LayoutIlensCardBinding
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.service.ForegroundService
import com.okra.lisbondemo.utils.SPUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import com.okra.lisbondemo.utils.toGone
import com.okra.lisbondemo.utils.toVisible
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.listener.BleConnectStatusListener


class IlensFragment(private var ilens: Ilens) : BaseFragment(), View.OnClickListener {
    private var isConnected = false
    val bluetoothILensStatus = MutableLiveData<Status>(Status.DEFAULT)

    private val mBinding by lazy { LayoutIlensCardBinding.inflate(layoutInflater) }
//    private val ilensViewModel by lazy { getFragmentScopeViewModel(IlensViewModel::class.java) }


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding.root.overScrollMode = View.OVER_SCROLL_NEVER
        return mBinding.root
    }

    override fun observeViewModel() {

        bluetoothILensStatus.observe(this) {
            ilens.status = it!!
            judgeStatus(it)
        }
    }

    private fun judgeStatus(it: Status) {
        Log.d("TAG", "judgeStatus:$it")
        mBinding.run {
            tvStatus.toGone()
            when (it) {
                Status.DEFAULT -> {
                    btnConnect.toVisible()
                    btnConnect.setText(R.string.str_connect)
                }

                Status.BLUETOOTH_CONNECTING -> {
                    btnConnect.toGone()
                    tvStatus.toVisible()
                    tvStatus.setText(R.string.str_connecting)
                }

                Status.BLUETOOTH_CONNECT_FAILED -> {
                    btnConnect.toVisible()
                    btnConnect.setText(R.string.str_connected_failed)
                }

                Status.BLUETOOTH_CONNECT_RESULTED -> {
                    btnConnect.toGone()
                    tvStatus.toVisible()
                    tvStatus.setText(R.string.str_connected)

                }

                Status.BLUETOOTH_CONNECT_OUT -> {
                    btnConnect.toVisible()
                    btnConnect.setText(R.string.str_connect)
                }

                else -> {}
            }
        }
    }

    override fun initViewBinding() {
        Log.d("TAG", "initViewBinding:${ilens.mac}")
        mBinding.run {
            tvStatus.toGone()
            btnConnect.toVisible()
            tvName.text = ilens.name
            tvMacAddress.text = ilens.mac
            btnConnect.clickWithTrigger(this@IlensFragment)
            var resId = R.mipmap.rssi_1
            val rssi = ilens.rssi
            resId = if (rssi <= 0 && rssi > -90) {
                R.mipmap.rssi_3
            } else if (rssi < -90 && rssi > -113) {
                R.mipmap.rssi_2
            } else {
                R.mipmap.rssi_1
            }
            ivRssi.setImageResource(resId)
            bluetoothILensStatus.postValue(ilens.status)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

    }

    private fun connectDevice() {
        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_MAC, ilens.mac)
        SPUtils.getInstance().put(AppConstant.LAST_CONNECTED_DEVICE_NAME, ilens.name)
        bluetoothILensStatus.postValue(Status.BLUETOOTH_CONNECTING)
        GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECTING)
        requireActivity().startService(
            Intent(
                requireActivity(),
                ForegroundService::class.java
            ).putExtra("one", true)
        )
    }

    private fun disConnect() {
        ClientManager.getClient().disconnect(ilens.mac)
    }

    private val mConnectStatusListener: BleConnectStatusListener =
        object : BleConnectStatusListener() {
            override fun onConnectStatusChanged(mac: String, status: Int) {

                if (ilens.mac != mac) {
                    return
                }

                if (status == Constants.STATUS_DISCONNECTED) {
                    bluetoothILensStatus.postValue(Status.BLUETOOTH_CONNECT_FAILED)

                } else if (status == Constants.STATUS_CONNECTED) {
                    bluetoothILensStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                }
                isConnected = status == Constants.STATUS_CONNECTED

            }
        }


    override fun onResume() {
        super.onResume()
        ClientManager.getClient().registerConnectStatusListener(ilens.mac, mConnectStatusListener)

    }

    override fun onDestroy() {
        super.onDestroy()
        ClientManager.getClient().unregisterConnectStatusListener(ilens.mac, mConnectStatusListener)
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.btn_connect ->
                if (!isConnected) {
                    connectDevice()
                }
        }
    }
}