package com.okra.lisbondemo.ui.chat

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.TextDisplayData
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityTextDisplayBinding
import com.okra.lisbondemo.utils.IlensUtils
import timber.log.Timber

class TextDisplayActivity : AppCompatActivity() {
    private val mBinding by lazy { ActivityTextDisplayBinding.inflate(layoutInflater) }

    private val mMac by lazy { IlensUtils.getMac() }

    companion object {
        const val TEXT_CMD_TYPE_START: Byte      = 0xA0.toByte()   // 切换到该页面
        const val TEXT_CMD_TYPE_FONT_SIZE: Byte  = 0xA1.toByte()   // 字体大小
        const val TEXT_CMD_TYPE_TEXT_ALIGN: Byte = 0xA2.toByte()   // 边对齐
        const val TEXT_CMD_TYPE_CONTENT: Byte    = 0xA3.toByte()   // 字符串显示
        const val TEXT_CMD_TYPE_EXIT: Byte      = 0xAF.toByte()   // 退出该页面

        const val TEXT_CONTENT_CMD_APPEND: Byte       = 0x01.toByte()   // 追加内容
        const val TEXT_CONTENT_CMD_CLEAR: Byte        = 0x02.toByte()   // 清除所有追加内容
        const val TEXT_CONTENT_CMD_DELETE_LAST: Byte  = 0x03.toByte()   // 删除上一条追加内容

        const val TEXT_CONTENT_CMD_FLAG_DYNAMIC: Byte  = 0x00.toByte()   // 更新同一句字符串
        const val TEXT_CONTENT_CMD_FLAG_END: Byte      = 0x01.toByte()       // 追加新字符串
    }

    // 随机追加字符串的测试数据
    private val testStrings = listOf(
        "上海浦东新区环桥路999号10楼",
        "310105201507071234",
        "Hello, World!",
        "你好，世界！",
        "今天天气不错。",
        "苹果不好吃。",
        "北京烤鸭我很喜欢，我很想再来一只。",
        "iLens Display Test",
        "今天是礼拜天，天气不错。",
        "玫瑰花很香。",
        "叮叮当。叮叮当。铃儿响叮当。"
    )
    private var currentTestIndex = 0

    // 当前选中的字体大小（十六进制）
    private var selectedFontSizeHex: Byte = 0x18  // 默认24 -> 0x18

    // 对齐方式映射
    private val alignMap = mapOf(
        0 to 0x01.toByte(),  // 左对齐
        1 to 0x02.toByte(),  // 居中对齐
        2 to 0x03.toByte()   // 右对齐
    )
    // 当前选中的对齐方式
    private var selectedAlignByte: Byte = 0x01  // 默认左对齐

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(mBinding.root)
        initViews()

        // 进入测试项，切换到“字符串显示”页
        /*ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_START)
        ) { code ->
            Timber.d("切换到“字符串显示”页 onResponse: $code")
            if (code == 0) {
                //
            }
        }*/
    }

    override fun onDestroy() {
        super.onDestroy()
        exitTextDisplay()
    }

    private fun initViews() {
        val fontSizeArray = resources
            .getStringArray(R.array.font_size_select_array)
            .map { it.toInt() }
            .toIntArray()

        mBinding.apply {
            // 字体大小选择
            fontSizeSelect.setOnItemSelectedListener { _, position, _, _ ->
                val size = fontSizeArray[position]
                selectedFontSizeHex = size.toByte()
                Timber.d("字体大小选择: %d -> 0x%02X", size, selectedFontSizeHex)
            }

            // 对齐方式选择
            textAlignSelect.setOnItemSelectedListener { _, position, _, _ ->
                selectedAlignByte = alignMap[position] ?: 0x01
                Timber.d("对齐方式选择: position=%d -> 0x%02X", position, selectedAlignByte)
            }

            // 随机追加字符串
            btnAdd.setOnClickListener {
                val text = testStrings[currentTestIndex]
                currentTestIndex = (currentTestIndex + 1) % testStrings.size
                textDisplaySendTv.text = text
                addString(text)
            }

            // 清除所有字符
            btnClear.setOnClickListener {
                clearAllStrings()
            }

            // 删除上一条字符
            btnClean.setOnClickListener {
                deleteLastString()
            }

            // 设置字体大小
            btnFontSize.setOnClickListener {
                setFontSize(selectedFontSizeHex)
            }

            // 设置边对齐
            btnTextAlign.setOnClickListener {
                setTextAlign(selectedAlignByte)
            }
        }
    }

    /**
     * 随机追加字符串
     */
    private fun addString(text: String) {
        Timber.d("addString: %s", text)
        // TODO: 实现发送逻辑

        val cmdData = TextDisplayData(text, TEXT_CMD_TYPE_CONTENT,TEXT_CONTENT_CMD_APPEND, TEXT_CONTENT_CMD_FLAG_END).wrapCmdData()
        Timber.d("[lisbonDemo-debug] 随机追加字符串: ${cmdData.joinToString(" ") { "%02X".format(it) }}")

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            cmdData
        ) { code ->
            Timber.d("随机追加字符串 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }

    /**
     * 清除所有字符
     */
    private fun clearAllStrings() {
        Timber.d("clearAllStrings")
        // TODO: 实现清除逻辑

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_CONTENT, TEXT_CONTENT_CMD_CLEAR)
        ) { code ->
            Timber.d("清除所有字符 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }

    /**
     * 删除上一条字符
     */
    private fun deleteLastString() {
        Timber.d("deleteLastString")
        // TODO: 实现删除逻辑

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_CONTENT, TEXT_CONTENT_CMD_DELETE_LAST)
        ) { code ->
            Timber.d("删除上一条字符 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }

    /**
     * 退出“文字显示”界面
     */
    private fun exitTextDisplay() {
        Timber.d("exitTextDisplay")

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_EXIT)
        ) { code ->
            Timber.d("退出文字显示界面 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }

    /**
     * 设置字体大小
     * @param fontSizeHex 字体大小的十六进制值
     */
    private fun setFontSize(fontSizeHex: Byte) {
        Timber.d("setFontSize: 0x%02X", fontSizeHex)
        // TODO: 实现设置字体大小逻辑

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_FONT_SIZE, fontSizeHex)
        ) { code ->
            Timber.d("设置字体大小 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }

    /**
     * 设置边对齐
     * @param alignByte 对齐方式: 0x01=左对齐, 0x02=居中对齐, 0x03=右对齐
     */
    private fun setTextAlign(alignByte: Byte) {
        Timber.d("setTextAlign: 0x%02X", alignByte)
        // TODO: 实现设置对齐逻辑

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(TEXT_CMD_TYPE_TEXT_ALIGN, alignByte)
        ) { code ->
            Timber.d("设置边对齐 onResponse: $code")
            if (code == 0) {
                //
            }
        }
    }
}