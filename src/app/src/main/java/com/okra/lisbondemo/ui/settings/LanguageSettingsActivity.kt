package com.okra.lisbondemo.ui.settings

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleNotifyResponse
import com.inuker.bluetooth.library.connect.response.BleUnnotifyResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityLanguageSettingsBinding
import com.okra.lisbondemo.ui.settings.adapter.LanguageAdapter
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import timber.log.Timber

/**
 * 言語設定Activity / Language Settings Activity
 * デバイスのシステム言語を照会・切替 / Query and switch device system language
 * 
 * プロトコル説明 / Protocol Description:
 * - サポート言語照会 / Query supported languages: 0x10 0x07 -> 応答 / Response [0x10, 0x07, count, len1, lang1, len2, lang2, ...]
 * - 現在言語照会 / Query current language: 0x10 0x09 -> 応答 / Response [0x10, 0x09, length, lang_code]
 * - 言語設定 / Set language: 0x20 0x08 [length] [lang_code] -> 応答 / Response [0x20, 0x08, result, length, lang_code]
 *   result: 0x00=成功 / Success 0x01=非対応 / Unsupported 0x02=設定失敗 / Set failed
 * - 設定成功後、デバイスは2秒後に自動的に再起動して新言語を適用 / After successful setup, device automatically restarts after 2 seconds to apply new language
 */
class LanguageSettingsActivity : AppCompatActivity() {

    private val mBinding by lazy { ActivityLanguageSettingsBinding.inflate(layoutInflater) }
    private val mMac = IlensUtils.getMac()
    private var currentLanguageCode: String? = null
    private val supportedLanguages = mutableListOf<LanguageInfo>()
    private val languageAdapter = LanguageAdapter { language ->
        // 言語アイテムクリック時に言語を切替 / Switch language when language item is clicked
        setLanguage(language.code)
    }

    companion object {
        // コマンド定義 / Command Definitions
        const val CMD_READ: Byte = 0x10               // 読取コマンド / Read command
        const val CMD_WRITE: Byte = 0x20              // 書込コマンド / Write command
        const val TYPE_SUPPORTED_LANGUAGES: Byte = 0x07  // サポート言語リスト照会 / Query supported language list
        const val TYPE_SET_LANGUAGE: Byte = 0x08      // 現在言語設定 / Set current language
        const val TYPE_CURRENT_LANGUAGE: Byte = 0x09  // 現在言語照会 / Query current language

        // 言語設定結果 / Language set result
        const val RESULT_SUCCESS: Byte = 0x00         // 成功 / Success
        const val RESULT_UNSUPPORTED: Byte = 0x01     // その言語非対応 / Language not supported
        const val RESULT_FAILED: Byte = 0x02          // 設定失敗 / Set failed
    }

    /**
     * 言語情報データクラス / Language information data class
     */
    data class LanguageInfo(
        val code: String,           // 言語コード / Language code（例: "en", "zh", "ja"）
        val displayName: String,    // 表示名 / Display name（例: "English", "中文", "日本語"）
        val nativeName: String,     // ネイティブ名 / Native name（例: "English", "中文", "日本語"）
        var isCurrent: Boolean = false  // 現在の言語かどうか / Whether it's the current language
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(mBinding.root)

        initViews()
        setupNotify()
    }

    private fun initViews() {
        mBinding.apply {
            // RecyclerViewを設定 / Setup RecyclerView
            rvLanguages.layoutManager = LinearLayoutManager(this@LanguageSettingsActivity)
            rvLanguages.adapter = languageAdapter

            // 更新ボタン / Refresh button
            btnRefresh.clickWithTrigger {
                querySupportedLanguages()
            }

            // 現在言語照会ボタン / Query current language button
            btnQueryCurrent.clickWithTrigger {
                queryCurrentLanguage()
            }
        }
    }

    /**
     * 通知購読を設定 / Setup notification subscription
     */
    private fun setupNotify() {
        updateUI("接続中...")

        ClientManager.getClient().notify(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            object : BleNotifyResponse {
                override fun onNotify(service: java.util.UUID?, character: java.util.UUID?, value: ByteArray?) {
                    value?.let { parseNotifyData(it) }
                }

                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        Timber.d("通用订阅设置成功")
                        runOnUiThread {
                            updateUI("连接成功")
                            mBinding.layoutLoading.visibility = View.GONE
                            mBinding.layoutContent.visibility = View.VISIBLE
                            // 延迟100ms确保订阅完全建立
                            mBinding.root.postDelayed({
                                querySupportedLanguages()
                            }, 100)
                        }
                    } else {
                        Timber.e("通用订阅设置失败: code=$code")
                        runOnUiThread {
                            updateUI("连接失败，请重试")
                        }
                    }
                }
            }
        )
    }

    /**
     * 查询支持的语言列表
     */
    private fun querySupportedLanguages() {
        // 发送查询命令: 0x10 0x07
        val cmdData = byteArrayOf(CMD_READ, TYPE_SUPPORTED_LANGUAGES)

        Timber.d("查询支持的语言列表，命令: ${cmdData.joinToString(" ") { "%02X".format(it) }}")

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            cmdData,
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        updateUI("正在查询支持的语言...")
                        Timber.d("查询语言列表命令发送成功")
                    } else {
                        updateUI("查询失败，请重试")
                        Timber.e("查询语言列表命令发送失败: code=$code")
                    }
                }
            }
        )
    }

    /**
     * 查询当前语言
     */
    private fun queryCurrentLanguage() {
        // 发送查询命令: 0x10 0x09
        val cmdData = byteArrayOf(CMD_READ, TYPE_CURRENT_LANGUAGE)

        Timber.d("查询当前语言，命令: ${cmdData.joinToString(" ") { "%02X".format(it) }}")

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            cmdData,
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        updateUI("正在查询当前语言...")
                        Timber.d("查询当前语言命令发送成功")
                    } else {
                        updateUI("查询失败，请重试")
                        Timber.e("查询当前语言命令发送失败: code=$code")
                    }
                }
            }
        )
    }

    /**
     * 设置语言
     */
    private fun setLanguage(languageCode: String) {
        // 发送设置命令: 0x20 0x08 [length] [lang_code]
        val langBytes = languageCode.toByteArray(Charsets.US_ASCII)
        val cmdData = ByteArray(3 + langBytes.size)
        cmdData[0] = CMD_WRITE  // 使用写入指令
        cmdData[1] = TYPE_SET_LANGUAGE
        cmdData[2] = langBytes.size.toByte()
        System.arraycopy(langBytes, 0, cmdData, 3, langBytes.size)

        Timber.d("设置语言为 $languageCode，命令: ${cmdData.joinToString(" ") { "%02X".format(it) }}")

        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            cmdData,
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == Constants.REQUEST_SUCCESS) {
                        val langName = getLanguageDisplayName(languageCode)
                        updateUI("正在设置语言为 $langName...")
                        Timber.d("设置语言命令发送成功")
                    } else {
                        updateUI("设置失败，请重试")
                        Timber.e("设置语言命令发送失败: code=$code")
                    }
                }
            }
        )
    }

    /**
     * 解析通知数据
     */
    private fun parseNotifyData(data: ByteArray) {
        if (data.isEmpty()) return

        Timber.d("收到通知数据: ${data.joinToString(" ") { "%02X".format(it) }}")

        when (data[0]) {
            CMD_READ -> {
                // 读取响应: 0x10
                when (data[1]) {
                    TYPE_SUPPORTED_LANGUAGES -> parseSupportedLanguages(data)
                    TYPE_CURRENT_LANGUAGE -> parseCurrentLanguage(data)
                }
            }
            CMD_WRITE -> {
                // 写入响应: 0x20
                when (data[1]) {
                    TYPE_SET_LANGUAGE -> parseSetLanguageResult(data)
                }
            }
        }
    }

    /**
     * 解析支持的语言列表
     * 格式: 0x10 0x07 [count] [len1] [lang1] [len2] [lang2] ...
     */
    private fun parseSupportedLanguages(data: ByteArray) {
        if (data.size < 3) {
            Timber.e("语言列表数据长度不足: ${data.size}")
            return
        }

        val count = data[2].toInt() and 0xFF
        Timber.d("支持的语言数量: $count")

        supportedLanguages.clear()
        var index = 3

        for (i in 0 until count) {
            if (index >= data.size) break

            val length = data[index].toInt() and 0xFF
            index++

            if (index + length > data.size) break

            val langCode = String(data, index, length, Charsets.US_ASCII)
            index += length

            val languageInfo = LanguageInfo(
                code = langCode,
                displayName = getLanguageDisplayName(langCode),
                nativeName = getLanguageNativeName(langCode),
                isCurrent = (langCode == currentLanguageCode)
            )
            supportedLanguages.add(languageInfo)

            Timber.d("支持的语言 #${i + 1}: $langCode (${languageInfo.displayName})")
        }

        runOnUiThread {
            languageAdapter.submitList(supportedLanguages.toList())
            updateUI("✅ 找到 ${supportedLanguages.size} 种支持的语言，正在查询当前语言...")
            
            // 查询完支持的语言后，自动查询当前语言
            mBinding.root.postDelayed({
                queryCurrentLanguage()
            }, 200)
        }
    }

    /**
     * 解析当前语言
     * 格式: 0x10 0x09 [length] [lang_code]
     */
    private fun parseCurrentLanguage(data: ByteArray) {
        if (data.size < 4) {
            Timber.e("当前语言数据长度不足: ${data.size}")
            return
        }

        val length = data[2].toInt() and 0xFF
        if (data.size < 3 + length) {
            Timber.e("数据长度不足: 期望${3 + length}, 实际${data.size}")
            return
        }

        val langCode = String(data, 3, length, Charsets.US_ASCII)
        currentLanguageCode = langCode

        val langName = getLanguageDisplayName(langCode)
        Timber.d("当前语言: $langCode ($langName)")

        runOnUiThread {
            // 更新列表中的当前语言标记
            supportedLanguages.forEach { it.isCurrent = (it.code == langCode) }
            languageAdapter.submitList(supportedLanguages.toList())
            
            mBinding.tvCurrentLanguage.text = "当前语言: $langName ($langCode)"
            
            // 根据是否有支持的语言列表显示不同的状态
            if (supportedLanguages.isNotEmpty()) {
                updateUI("✅ 查询完成！当前语言: $langName，支持 ${supportedLanguages.size} 种语言")
            } else {
                updateUI("✅ 当前系统语言: $langName")
            }
        }
    }

    /**
     * 解析设置语言结果
     * 格式: 0x20 0x08 [result] [length] [lang_code]
     */
    private fun parseSetLanguageResult(data: ByteArray) {
        if (data.size < 3) {
            Timber.e("设置语言结果数据长度不足: ${data.size}")
            return
        }

        val result = data[2]
        
        val message = when (result) {
            RESULT_SUCCESS -> {
                Timber.d("设置语言成功")
                "✅ 设置成功\n\n设备将在2秒后自动重启以应用新语言"
            }
            RESULT_UNSUPPORTED -> {
                Timber.e("不支持该语言")
                "❌ 不支持该语言"
            }
            RESULT_FAILED -> {
                Timber.e("设置语言失败")
                "❌ 设置失败，请重试"
            }
            else -> {
                Timber.e("未知结果: %02X".format(result))
                "❓ 未知结果: %02X".format(result)
            }
        }

        runOnUiThread {
            updateUI(message)
            
            // 如果设置成功，延迟5秒后重新查询（等待设备重启）
            if (result == RESULT_SUCCESS) {
                mBinding.root.postDelayed({
                    updateUI("设备已重启，正在重新查询...")
                    queryCurrentLanguage()
                }, 5000)
            }
        }
    }

    /**
     * 获取语言的显示名称
     */
    private fun getLanguageDisplayName(code: String): String {
        return when (code.lowercase()) {
            "zh" -> "中文"
            "en" -> "English"
            "ja" -> "日本語"
            "fr" -> "Français"
            "hi" -> "हिन्दी"
            "es" -> "Español"
            "de" -> "Deutsch"
            "ko" -> "한국어"
            "ar" -> "العربية"
            "ru" -> "Русский"
            else -> code.uppercase()
        }
    }

    /**
     * 获取语言的原生名称
     */
    private fun getLanguageNativeName(code: String): String {
        return when (code.lowercase()) {
            "zh" -> "中文"
            "en" -> "English"
            "ja" -> "日本語"
            "fr" -> "Français"
            "hi" -> "हिन्दी"
            "es" -> "Español"
            "de" -> "Deutsch"
            "ko" -> "한국어"
            "ar" -> "العربية"
            "ru" -> "Русский"
            else -> code.uppercase()
        }
    }

    /**
     * 更新UI显示
     */
    private fun updateUI(text: String) {
        runOnUiThread {
            mBinding.tvStatus.text = text
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // 取消通知订阅
        ClientManager.getClient().unnotify(
            mMac,
            GlobalConfig.ILENS_SETTINGS_SERVICE,
            GlobalConfig.ILENS_CMD_CHARACTERISTIC,
            object : BleUnnotifyResponse {
                override fun onResponse(code: Int) {
                    Timber.d("取消通用订阅: code=$code")
                }
            }
        )
    }
}
