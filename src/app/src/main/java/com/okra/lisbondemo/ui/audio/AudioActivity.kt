package com.okra.lisbondemo.ui.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.inuker.bluetooth.library.Constants.REQUEST_SUCCESS
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.connect.response.BleNotifyResponse
import com.inuker.bluetooth.library.connect.response.BleUnnotifyResponse
import com.okra.lisbondemo.App
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityAudioBinding
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.ThreadUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import com.theeasiestway.opus.Constants
import com.theeasiestway.opus.Opus
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * 音声アクティビティ - Bluetooth経由で音声データを受信し、再生する
 * Audio Activity - Receive audio data via Bluetooth and play it
 * 音频活动 - 通过蓝牙接收音频数据并播放
 */
class AudioActivity : AppCompatActivity(), BleNotifyResponse, BleUnnotifyResponse {

    private val mBidning by lazy { ActivityAudioBinding.inflate(layoutInflater) }

    // デバイスのMACアドレス
    // Device MAC address
    // 设备MAC地址
    private val mMac = IlensUtils.getMac()
    // 通知状態フラグ
    // Notification status flag
    // 通知状态标志
    private var notiOpen = false
    // Opusコーデック
    // Opus codec
    // Opus编解码器
    val opus = Opus()
    // PCMファイル
    val pcmFile = File(App.INSTANCE.filesDir, "OKRA/out.pcm")
    // Opusファイル
    val opusFile = File(App.INSTANCE.filesDir, "OKRA/out.opus")
    // サンプリングレート
    // Sampling rate
    // 采样率
    val sampleRate = 16000 // 采样率
    // チャンネル設定
    // Channel configuration
    // 声道配置
    val channelConfig = AudioFormat.CHANNEL_OUT_MONO // 单声道
    // オーディオフォーマット
    // Audio format
    // 音频格式
    val audioFormat = AudioFormat.ENCODING_PCM_16BIT // 16位 PCM
    // 最小バッファサイズ
    // Minimum buffer size
    // 最小缓冲区大小
    val minBufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat);
    // オーディオトラック
    // Audio track
    // 音频轨道
    val audioTrack = AudioTrack(
        AudioManager.STREAM_MUSIC,
        sampleRate,
        channelConfig,
        audioFormat,
        minBufferSize,
        AudioTrack.MODE_STREAM
    )
    // PCMファイル出力ストリーム
    // PCM file output stream
    // PCM文件输出流
    var fileOutputStream: FileOutputStream? = null
    // Opusファイル出力ストリーム
    // Opus file output stream
    // Opus文件输出流
    var opusFileOutputStream: FileOutputStream? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(mBidning.root)
        setupConfig()
        openNotify()
        initViews()
        ClientManager.getClient().requestMtu(mMac,512,object : BleMtuResponse{
            override fun onResponse(code: Int, data: Int?) {

            }

        })
    }

    /**
     * 設定の初期化
     * Initialize configuration
     * 初始化配置
     */
    private fun setupConfig() {
        opus.decoderInit(Constants.SampleRate._24000(), Constants.Channels.mono())
        pcmFile.parentFile?.mkdirs()
        if (pcmFile.exists()) {
            pcmFile.delete()
        }
        pcmFile.createNewFile()
        if (opusFile.exists()) {
            opusFile.delete()
        }
        opusFile.createNewFile()
    }

    /**
     * ビューの初期化
     * Initialize views
     * 初始化视图
     */
    private fun initViews() {
        mBidning.apply {
            // 録音開始ボタン
            // Record start button
            // 录音开始按钮
            btnRecord.clickWithTrigger {
                startRecord()
            }
            // 録音停止ボタン
            // Record stop button
            // 录音停止按钮
            btnStop.clickWithTrigger {
                stopRecord()
            }
            // 再生ボタン
            // Play button
            // 播放按钮
            btnPlay.clickWithTrigger {
                playPcm()
            }
        }
    }

    /**
     * PCMファイルの再生
     * Play PCM file
     * 播放PCM文件
     */
    private fun playPcm() {
        if (pcmFile.exists() && pcmFile.length() > 0) {
            val pcmData = pcmFile.readBytes(); // 获取 PCM 数据
            audioTrack.play()
            audioTrack.write(pcmData, 0, pcmData.size);
        } else {

        }
    }

    /**
     * 録音開始
     * Start recording
     * 开始录音
     */
    private fun startRecord() {
        writeAudioRecordStart()
        if (fileOutputStream != null) {
            fileOutputStream?.close()
            fileOutputStream = null
        }
        if (opusFileOutputStream != null) {
            opusFileOutputStream?.close()
            opusFileOutputStream = null
        }
        opusFileOutputStream = FileOutputStream(opusFile)
        fileOutputStream = FileOutputStream(pcmFile)
    }

    /**
     * 録音停止
     * Stop recording
     * 停止录音
     */
    private fun stopRecord() {
        writeAudioRecordStop()
        if (fileOutputStream != null) {
            fileOutputStream?.close()
            fileOutputStream = null
        }
        if (opusFileOutputStream != null) {
            opusFileOutputStream?.close()
            opusFileOutputStream = null
        }
    }


    /**
     * 音声データの書き込み
     * Write audio data
     * 写入音频数据
     */
    fun writeAudio(data: ByteArray) {

        ThreadUtils.getCachedPool().execute {
            opusFileOutputStream?.write(data)
            val result = opus.decode(data, Constants.FrameSize._960())
            fileOutputStream?.write(result)
        }
    }

    /**
     * チャットコマンドの書き込み
     * Write chat command
     * 写入聊天命令
     */
    fun writeChatCmd(cmd: Byte) {
        val data = byteArrayOf(cmd)
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_AUDIO_CHARACTERISTIC,
            data
        ) {
            Timber.d("writeChatCmd $cmd code $it")
        }
    }


    /**
     * 通知の開始
     * Start notification
     * 开始通知
     */
    fun openNotify() {
        ClientManager.getClient()
            .notify(mMac, GlobalConfig.ILENS_SERVICE, GlobalConfig.ILENS_AUDIO_CHARACTERISTIC, this)
    }

    /**
     * 通知の停止
     * Stop notification
     * 停止通知
     */
    fun closeNotify() {
        if (notiOpen) {
            ClientManager.getClient().unnotify(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_AUDIO_CHARACTERISTIC,
                this
            )
            notiOpen = false
        }

    }

    /**
     * 音声録音開始コマンド
     * Audio recording start command
     * 音频录音开始命令
     */
    fun writeAudioRecordStart() {
        writeChatCmd(0x01)
    }

    /**
     * 音声録音停止コマンド
     * Audio recording stop command
     * 音频录音停止命令
     */
    fun writeAudioRecordStop() {
        writeChatCmd(0x02)
    }


    override fun onDestroy() {
        super.onDestroy()
        closeNotify()
    }

    override fun onResponse(code: Int) {
        if (code == REQUEST_SUCCESS) {
            Log.d("TAG", "audio open notify success: ")
            notiOpen = true
        } else {
            notiOpen = false
        }
    }

    override fun onNotify(service: UUID?, character: UUID?, value: ByteArray?) {
        Log.d("TAG", "onNotify: ")
        value?.apply {
            writeAudio(this)
        }
    }

}