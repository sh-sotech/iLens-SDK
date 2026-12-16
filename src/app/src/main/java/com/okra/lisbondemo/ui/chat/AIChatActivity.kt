package com.okra.lisbondemo.ui.chat

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityAichatBinding
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.cmd.data.AIMessageData
import com.okra.lisbondemo.utils.clickWithTrigger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * AI Chat
 * 提供与 iLens 设备的聊天功能。
 */
class AIChatActivity : AppCompatActivity() {
    private val mBinding by lazy { ActivityAichatBinding.inflate(layoutInflater) }
    private val mMac =  IlensUtils.getMac()

    // jp
    //private val question = "日本で一番高い山は何ですか？"
    //private val answser = "日本で一番高い山は富士山です。標高は3,776メートルで、静岡県と山梨県の県境に位置しています。美しい形で有名で、多くの観光客や登山者に人気があります。"
    // zh
    //private val question = "日本最高的山是哪座山？"
    //private val answser = "日本最高的山是富士山。海拔3,776米，位于静冈县和山梨县的交界处。它以其优美的造型而闻名，受到众多游客和登山爱好者的喜爱。"
    // en
    private val question = "What is the highest mountain in Japan?"
    private val answser = "The highest mountain in Japan is Mount Fuji. It stands at 3,776 meters above sea level and is located on the border of Shizuoka and Yamanashi prefectures. It is famous for its beautiful shape and is loved by many tourists and mountaineering enthusiasts."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 启用全面屏显示
        enableEdgeToEdge()
        setContentView(mBinding.root)
        // 开始聊天会话
        writeSessionStart()
        // 设置发送按钮的点击监听器
        mBinding.btnSend.clickWithTrigger {
            sendUserAndAi(question,answser)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        writeSessionStop()
    }

    /**
     * 按顺序发送用户消息和 AI 回复
     * @param userText 用户消息
     * @param aiText AI回答
     */
    fun sendUserAndAi(userText: String, aiText: String) {
        // 向用户发送消息
        writeUserInput(userText)

        // AI 响应将在 2 秒内发出。
        lifecycleScope.launch(Dispatchers.IO) {
            delay(2000)  // 2秒遅延
            writeAiInput(aiText)
        }
    }

    fun writeSessionStart() {
        val data = byteArrayOf(0x31)
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            data
        ) {
            Timber.d("writeSessionStart code $it")
        }
    }

    fun writeSessionStop() {
        val data = byteArrayOf(0x32)
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            data
        ) {
            Timber.d("writeSessionStop code $it")
        }
    }

    fun writeUserInput(text: String) {
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            AIMessageData(0x01, text).wrapCmdData()
        ) {
            Timber.d("writeUserInput code $it")
        }
    }

    fun writeAiInput(text: String) {
        for (data in text.chunked(160)) {
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
                AIMessageData(0x02, data).wrapCmdData()
            ) {
                Timber.d("writeUserInput code $it")
            }
        }
    }
}