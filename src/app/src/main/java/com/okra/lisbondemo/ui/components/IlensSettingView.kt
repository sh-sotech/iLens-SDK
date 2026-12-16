package com.okra.lisbondemo.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.SeekBar.OnSeekBarChangeListener
import android.widget.TextView
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleReadResponse
import com.okra.lisbondemo.R
import com.okra.lisbondemo.constant.AppConstant
import com.okra.lisbondemo.livedata.GlobalStatus
import com.okra.lisbondemo.livedata.IlensSettingHolder
import com.okra.lisbondemo.livedata.Status
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.SPUtils
import com.okra.lisbondemo.utils.ToastUtils
import com.okra.lisbondemo.utils.convertSignedByteToUnsignedInt
import com.okra.lisbondemo.utils.toGone
import com.okra.lisbondemo.utils.toVisible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Ilens設定ビュー
 * 明度とスリープ時間の調整機能を提供するカスタムビュー
 */
class IlensSettingView : LinearLayout {
    // コンテキスト
    private var context: Context? = null
    // スリープ時間表示テキスト
    private var tvOffTime: TextView? = null
    // スリープ時間説明テキスト
    private var tvOffTimeStr: TextView? = null
    // シークバー値表示テキスト
    private var tvSeekbarValue: TextView? = null
    // 明度調整シークバー
    private var skBrightness: SeekBar? = null
    // 明度コンテナレイアウト
    private var llLightContainer: LinearLayout? = null
    // スリープ時間レイアウト
    private var llPauseTime: LinearLayout? = null
    // スリープ時間矢印アイコン
    private var ivPauseTimeArrow: ImageView? = null
    // 手動設定フラグ
    var isHandSet: Boolean? = false

    constructor(context: Context?) : super(context) {
        this.context = context
    }

    constructor(context: Context?, attrs: AttributeSet?) : super(context, attrs) {
        this.context = context
        orientation = VERTICAL
        val v =
            LayoutInflater.from(context).inflate(R.layout.layout_ilens_settings, this, true)
        initView(v)
    }

    constructor(context: Context?, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context, attrs, defStyleAttr
    ) {
        this.context = context
    }

    constructor(
        context: Context?, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int
    ) : super(context, attrs, defStyleAttr, defStyleRes)

    // 最後の操作時間
    var lastTime = 0L

    /**
     * ビューの初期化処理
     * @param v インフレートされたビュー
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun initView(v: View) {
        // 初期選択状態の設定
        llLightContainer?.isSelected = true
        tvSeekbarValue?.isSelected = true
        tvOffTime?.isSelected = true

        // ビューの参照を取得
        tvOffTime = v.findViewById(R.id.tvPauseTime)
        tvOffTimeStr = v.findViewById(R.id.tvOffTimeStr)
        tvSeekbarValue = v.findViewById(R.id.tvSeekbarValue)
        skBrightness = v.findViewById(R.id.sk_brightness)
        llLightContainer = v.findViewById(R.id.llLightContainer)
        ivPauseTimeArrow = v.findViewById(R.id.ivPauseTimeArrow)
        
        // 明度調整シークバーのリスナー設定
        skBrightness?.setOnSeekBarChangeListener(object : OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, i: Int, b: Boolean) {
                // 進行状況変更時の処理（空実装）
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                // タッチ開始時に手動設定フラグを立てる
                isHandSet = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                Timber.d( "明度調整1=onStopTrackingTouch: ${seekBar.progress}")

                // 明度値の表示更新
                if (seekBar.progress != 1) tvSeekbarValue?.text = "${seekBar.progress * 10}%"
                else tvSeekbarValue?.text = "${seekBar.progress}%"
                
                if (isHandSet == true) {
                    // 手動設定の場合、デバイスに明度を送信
                    CoroutineScope(Dispatchers.IO).launch {
                        IlensUtils.setBright(seekBar.progress * 255 / 10)
                        delay(1000)
                        // 設定後に確認読み取り
                        IlensUtils.getBright(object : BleReadResponse {
                            override fun onResponse(code: Int, data: ByteArray?) {
                                if (code == Constants.REQUEST_SUCCESS) {
                                    data?.apply {
                                        if (data.size == 4) {
                                            val value = data[0].convertSignedByteToUnsignedInt()
                                            Timber.d( "getIlensInfo: 明度=$value")
                                            val localLight = seekBar.progress * 255 / 10
                                            if (localLight != value) {
                                                ToastUtils.showToast(context?.getString(R.string.setting_brightness_failed))
                                            }
                                            SPUtils.getInstance().put(AppConstant.BRIGHT_SET, value)
                                            IlensSettingHolder.ilensBrightData.postValue(value)
                                        }
                                    }
                                } else {
                                    Timber.d( "getIlensInfo: 明度失敗")
                                }
                            }
                        })
                    }
                }
                isHandSet = false
            }
        })
        
        // スリープ時間設定のクリックリスナー
        llPauseTime = v.findViewById(R.id.llPauseTime)
        llPauseTime?.setOnClickListener { view: View? ->
            llPauseTime?.isEnabled = false
            Log.i("TAG_BUg", "initView: llPauseTime click...")
            ivPauseTimeArrow?.setImageResource(R.mipmap.ic_up)
            
            // スリープ時間選択ポップアップを表示
            val popWindow = OffTimePop(context)
            popWindow.animationStyle = 0
            popWindow.setOnDismissListener {
                Log.i("TAG_BUg", "initView: llPauseTime setOnDismissListener...")
                llPauseTime?.isEnabled = true
                ivPauseTimeArrow?.setImageResource(R.mipmap.ic_down_available)
            }
            popWindow.setOffTimeChangeListener { second: Int ->
                val str = IlensUtils.getOffShowTime(context!!)
                if (context!!.getString(R.string.t_never).equals(str)) {
                    tvOffTimeStr?.text = context!!.getString(R.string.sleep_mode)
                } else {
                    tvOffTimeStr?.text = context!!.getString(R.string.sleep_after)
                }
                tvOffTime?.text = str
                SPUtils.getInstance().put(AppConstant.OFF_TIME_SET, second)
                GlobalStatus.bluetoothStatus.postValue(Status.BLUETOOTH_CONNECT_RESULTED)
                IlensUtils.saveOffTime(second)
            }
            Log.i("TAG_BUg", "initView: llPauseTime ${llPauseTime?.isEnabled}")
            popWindow.showAsDropDown(view, 0, -50)
        }
    }

    /**
     * ビューを有効化
     */
    fun enableShow() {
        llLightContainer?.isEnabled = true
        skBrightness?.isEnabled = true
        llPauseTime?.isClickable = true
    }

    /**
     * データの初期化
     */
    fun initData() {
        // 保存された明度値を取得してシークバーに設定
        val bright = SPUtils.getInstance().getInt(AppConstant.BRIGHT_SET)
        skBrightness!!.progress = Math.round(bright * (10.toDouble() / 255)).toInt()
        if (bright > 25) tvSeekbarValue?.text = "${Math.round(bright * 100.toDouble() / 255)}%"
        else tvSeekbarValue?.text = "1%"

        // スリープ時間の表示設定
        val time = IlensUtils.getOffShowTime(context!!)
        if (context!!.getString(R.string.t_never).equals(time)) {
            tvOffTimeStr?.text = context!!.getString(R.string.sleep_mode)
        } else {
            tvOffTimeStr?.text = context!!.getString(R.string.sleep_after)
        }
        Timber.d( ":スリープ時間取得 ")
        tvOffTime!!.text = time
    }

    /**
     * ビューを無効化
     */
    fun unEnableShow() {
        llLightContainer?.isEnabled = false
        skBrightness?.isEnabled = false
        llPauseTime?.isClickable = false
    }

    /**
     * ウィンドウフォーカス変更時の処理
     */
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) {
            initData()
        }
    }

    companion object {
        // スリープ時間の選択肢配列（秒）
        @JvmField
        val TIMES_ARRAY = intArrayOf(5, 10, 30, 300, UShort.MAX_VALUE.toInt())
        // ダイアログ表示状態
        var isDismiss: String? = ""
    }
}