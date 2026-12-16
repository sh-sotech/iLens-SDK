package com.okra.lisbondemo.ui.translation

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.TranslateBean
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityTranslationBinding
import com.okra.lisbondemo.service.CmdCharacteristicManager
import com.okra.lisbondemo.utils.IlensUtils
import timber.log.Timber

/**
 * 翻訳アクティビティ / Translation Activity
 * Ilensデバイスでの翻訳機能を提供 / Provides translation functionality for iLens device
 * 
 * 新プロトコル説明 / New Protocol Description:
 * 1. 翻訳セッション開始 / Start translation session: 0x20
 * 2. 1行表示設定 / Set single line display: 0x21
 * 3. 2行表示設定 / Set double line display: 0x22
 * 4. 翻訳セッション終了 / End translation session: 0x23
 * 5. 翻訳データ形式 / Translation data format: src_flag + dst_flag + end_flag + length(2) + text
 */
class TranslationActivity : AppCompatActivity(), CmdCharacteristicManager.CmdNotifyListener {

    // 翻訳元言語 / Source language
    private var fromLanguage = "cn"
    // 翻訳先言語 / Target language
    private var toLanguage = "en"
    // 翻訳セッション状態 / Translation session state
    private var isSessionActive = false
    // テストデータの現在のインデックス / Current index for test data
    private var currentTestIndex = 0

    // ViewBindingを使用してレイアウトにアクセス / Access layout using ViewBinding
    private val mBinding by lazy { ActivityTranslationBinding.inflate(layoutInflater) }
    // 接続デバイスのMACアドレス / Connected device MAC address
    private val mMac by lazy { IlensUtils.getMac() }
    
    companion object {
        // 制御コマンド / Control Commands
        const val CMD_START_SESSION: Byte = 0x20.toByte()    // 翻訳セッション開始 / Start translation session
        const val CMD_SINGLE_LINE: Byte = 0x21.toByte()      // 1行表示 / Single line display
        const val CMD_DOUBLE_LINE: Byte = 0x22.toByte()      // 2行表示 / Double line display
        const val CMD_END_SESSION: Byte = 0x23.toByte()      // 翻訳セッション終了 / End translation session
        
        // 言語フラグ / Language Flags
        const val LANG_CHINESE: Byte = 0x00                  // 中国語 / Chinese
        const val LANG_ENGLISH: Byte = 0x01                  // 英語 / English
        const val LANG_JAPANESE: Byte = 0x02                 // 日本語 / Japanese
        const val LANG_GERMAN: Byte = 0x03                   // ドイツ語 / German
        
        // 終了フラグ / End Flags
        const val FLAG_DYNAMIC: Byte = 0x00                  // 動的更新 / Dynamic update
        const val FLAG_END: Byte = 0x01                      // 文終了 / Sentence end
    }

    // テスト用翻訳ペアのマップ / Test translation pairs map by language pair
    private val testTranslatePairs = mapOf(
        // 中国語 → 英語
        "cn-en" to listOf(
            "你好" to "Hello",
            "早上好" to "Good morning",
            "谢谢" to "Thank you",
            "再见" to "Goodbye",
            "厕所在哪里？" to "Where is the restroom?",
            "这个多少钱？" to "How much is this?",
            "我迷路了" to "I'm lost",
            "请帮帮我" to "Please help me"
        ),
        // 中国語 → 日本語
        "cn-ja" to listOf(
            "你好" to "こんにちは",
            "早上好" to "おはようございます",
            "谢谢" to "ありがとう",
            "再见" to "さようなら",
            "厕所在哪里？" to "トイレはどこですか？",
            "这个多少钱？" to "これはいくらですか？",
            "我迷路了" to "道に迷いました",
            "请帮帮我" to "助けてください"
        ),
        // 英語 → 中国語
        "en-cn" to listOf(
            "Hello" to "你好",
            "Good morning" to "早上好",
            "Thank you" to "谢谢",
            "Goodbye" to "再见",
            "Where is the restroom?" to "厕所在哪里？",
            "How much is this?" to "这个多少钱？",
            "I'm lost" to "我迷路了",
            "Please help me" to "请帮帮我"
        ),
        // 英語 → 日本語
        "en-ja" to listOf(
            "Hello" to "こんにちは",
            "Good morning" to "おはようございます",
            "Thank you" to "ありがとう",
            "Goodbye" to "さようなら",
            "Where is the restroom?" to "トイレはどこですか？",
            "How much is this?" to "これはいくらですか？",
            "I'm lost" to "道に迷いました",
            "Please help me" to "助けてください"
        ),
        // 日本語 → 中国語
        "ja-cn" to listOf(
            "こんにちは" to "你好",
            "おはようございます" to "早上好",
            "ありがとう" to "谢谢",
            "さようなら" to "再见",
            "トイレはどこですか？" to "厕所在哪里？",
            "これはいくらですか？" to "这个多少钱？",
            "道に迷いました" to "我迷路了",
            "助けてください" to "请帮帮我"
        ),
        // 日本語 → 英語
        "ja-en" to listOf(
            "こんにちは" to "Hello",
            "おはようございます" to "Good morning",
            "ありがとう" to "Thank you",
            "さようなら" to "Goodbye",
            "トイレはどこですか？" to "Where is the restroom?",
            "これはいくらですか？" to "How much is this?",
            "道に迷いました" to "I'm lost",
            "助けてください" to "Please help me"
        ),
        // 中国語 → ドイツ語
        "cn-de" to listOf(
            "你好" to "Hallo",
            "早上好" to "Guten Morgen",
            "谢谢" to "Danke",
            "再见" to "Auf Wiedersehen",
            "厕所在哪里？" to "Wo ist die Toilette?",
            "这个多少钱？" to "Wie viel kostet das?",
            "我迷路了" to "Ich habe mich verirrt",
            "请帮帮我" to "Bitte helfen Sie mir"
        ),
        // 英語 → ドイツ語
        "en-de" to listOf(
            "Hello" to "Hallo",
            "Good morning" to "Guten Morgen",
            "Thank you" to "Danke",
            "Goodbye" to "Auf Wiedersehen",
            "Where is the restroom?" to "Wo ist die Toilette?",
            "How much is this?" to "Wie viel kostet das?",
            "I'm lost" to "Ich habe mich verirrt",
            "Please help me" to "Bitte helfen Sie mir"
        ),
        // 日本語 → ドイツ語
        "ja-de" to listOf(
            "こんにちは" to "Hallo",
            "おはようございます" to "Guten Morgen",
            "ありがとう" to "Danke",
            "さようなら" to "Auf Wiedersehen",
            "トイレはどこですか？" to "Wo ist die Toilette?",
            "これはいくらですか？" to "Wie viel kostet das?",
            "道に迷いました" to "Ich habe mich verirrt",
            "助けてください" to "Bitte helfen Sie mir"
        ),
        // ドイツ語 → 中国語
        "de-cn" to listOf(
            "Hallo" to "你好",
            "Guten Morgen" to "早上好",
            "Danke" to "谢谢",
            "Auf Wiedersehen" to "再见",
            "Wo ist die Toilette?" to "厕所在哪里？",
            "Wie viel kostet das?" to "这个多少钱？",
            "Ich habe mich verirrt" to "我迷路了",
            "Bitte helfen Sie mir" to "请帮帮我"
        ),
        // ドイツ語 → 英語
        "de-en" to listOf(
            "Hallo" to "Hello",
            "Guten Morgen" to "Good morning",
            "Danke" to "Thank you",
            "Auf Wiedersehen" to "Goodbye",
            "Wo ist die Toilette?" to "Where is the restroom?",
            "Wie viel kostet das?" to "How much is this?",
            "Ich habe mich verirrt" to "I'm lost",
            "Bitte helfen Sie mir" to "Please help me"
        ),
        // ドイツ語 → 日本語
        "de-ja" to listOf(
            "Hallo" to "こんにちは",
            "Guten Morgen" to "おはようございます",
            "Danke" to "ありがとう",
            "Auf Wiedersehen" to "さようなら",
            "Wo ist die Toilette?" to "トイレはどこですか？",
            "Wie viel kostet das?" to "これはいくらですか？",
            "Ich habe mich verirrt" to "道に迷いました",
            "Bitte helfen Sie mir" to "助けてください"
        )
    )

    /**
     * アクティビティ作成時の初期化処理 / Activity initialization on creation
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // エッジツーエッジ表示を有効化 / Enable edge-to-edge display
        enableEdgeToEdge()
        setContentView(mBinding.root)
        // MTU要求を送信
        requestMtu()
        // ビューの初期化
        initViews()
        // CmdCharacteristicManager にリスナー登録 & 購読確認
        CmdCharacteristicManager.addListener(this)
        CmdCharacteristicManager.ensureSubscribed()
    }
    
    /**
     * CmdCharacteristicManager.CmdNotifyListener 実装
     * ILENS_CMD_CHARACTERISTIC からの通知を受信
     */
    override fun onCmdNotify(data: ByteArray) {
        if (data.size < 3) return
        
        val type = data[0]
        val configType = data[1]
        
        // 翻訳表示設定取得応答 (0x10 0x03)
        if (type == 0x10.toByte() && configType == 0x03.toByte() && data.size >= 5) {
            val length = data[2]
            Timber.d("翻訳設定読取応答: data=${data.joinToString(" ") { "%02X".format(it) }}")
            Timber.d("  type=0x%02X, configType=0x%02X, length=%d".format(type, configType, length))
            
            if (length.toInt() == 2) {
                val displayMode = data[3]
                val langUi = data[4]
                
                Timber.d("  displayMode=0x%02X (%s), langUi=0x%02X (%s)".format(
                    displayMode, 
                    if (displayMode == 0x00.toByte()) "二言語" else "ターゲットのみ",
                    langUi,
                    if (langUi == 0x01.toByte()) "表示" else "非表示"
                ))
                
                runOnUiThread {
                    val isDoubleLine = displayMode == 0x00.toByte()
                    val showLangUi = langUi == 0x01.toByte()
                    
                    mBinding.sw.isChecked = isDoubleLine
                    
                    mBinding.tvStatus.text = getString(R.string.trans_status_get_success,
                        if (isDoubleLine) getString(R.string.trans_display_bilingual) else getString(R.string.trans_display_target_only),
                        if (showLangUi) getString(R.string.trans_lang_ui_show) else getString(R.string.trans_lang_ui_hide))
                    
                    Timber.d("設定取得成功: displayMode=0x%02X, langUi=0x%02X".format(displayMode, langUi))
                }
            }
        }
        
        // 翻訳表示設定保存応答 (0x20 0x03)
        if (type == 0x20.toByte() && configType == 0x03.toByte() && data.size >= 3) {
            val result = data[2]
            val success = result == 0x00.toByte()
            
            runOnUiThread {
                if (success) {
                    mBinding.tvStatus.text = getString(R.string.trans_status_save_success)
                    Timber.d("設定保存成功")
                } else {
                    mBinding.tvStatus.text = getString(R.string.trans_status_save_failed)
                    Timber.e("設定保存失敗: result=0x%02X".format(result))
                }
            }
        }
    }

    /**
     * ビューの初期化とイベントリスナーの設定 / Initialize views and set event listeners
     */
    private fun initViews() {
        mBinding.apply {
            // 翻訳先言語スピナーの初期設定 / Initial setup for target language spinner
            targetLanguageSpinner.selectedIndex = 1

            // 翻訳先言語選択リスナー / Target language selection listener
            targetLanguageSpinner.setOnItemSelectedListener { view, position, id, item ->
                Timber.d("targetLanguageSpinner onItemSelected: $position")
                val lang =
                    resources.getStringArray(R.array.languages_array)[position].split("-")[1].trim()
                toLanguage = lang
                // 言語変更時にインデックスをリセット / Reset index when language changes
                currentTestIndex = 0
            }

            // 翻訳元言語選択リスナー / Initial setup for source language spinner
            sourceLanguageSpinner.selectedIndex = 0
            sourceLanguageSpinner.setOnItemSelectedListener { view, position, id, item ->
                val array = resources.getStringArray(R.array.languages_array)
                Timber.d("sourceLanguageSpinner onItemSelected: $position")
                val lang = array[position].split("-")[1].trim()
                fromLanguage = lang
                // 言語変更時にインデックスをリセット / Reset index when language changes
                currentTestIndex = 0
            }
            
            // 表示設定スイッチのリスナー（保存ボタンで一括設定）/ Display settings switches (save via button)
            // 設定保存ボタン / Save config button
            btnSaveConfig.setOnClickListener {
                saveDisplayConfig()
            }
            
            // セッション開始ボタン / Session start button
            btnStartSession.setOnClickListener {
                startTranslationSession()
            }
            
            // セッション終了ボタン / Session end button
            btnEndSession.setOnClickListener {
                endTranslationSession()
            }
            
            // 翻訳送信ボタンのリスナー / Translation send button listener
            sendTranslateButton.setOnClickListener {
                if (!isSessionActive) {
                    Timber.w("翻訳セッション未開始、表示モード切替不可")
                    tvStatus.text = getString(R.string.trans_status_start_session)
                    return@setOnClickListener
                }
                
                // 現在の言語ペアに対応するテストデータを取得 / Get test data for current language pair
                val langPairKey = "$fromLanguage-$toLanguage"
                val pairsList = testTranslatePairs[langPairKey]
                
                if (pairsList != null && pairsList.isNotEmpty()) {
                    // 順番に送信、最後までいったら最初に戻る / Send in order, loop back to start
                    val (src, dst) = pairsList[currentTestIndex]
                    sendTransLate(src, dst)
                    
                    // 次のインデックスに進む（ループ） / Move to next index (loop)
                    currentTestIndex = (currentTestIndex + 1) % pairsList.size
                    
                    Timber.d("次のテストデータインデックス: $currentTestIndex / ${pairsList.size}")
                } else {
                    tvStatus.text = getString(R.string.trans_status_no_test_data, langPairKey)
                    Timber.w("言語ペア $langPairKey のテストデータが見つかりません")
                }
            }
            
            updateSessionUI()
        }
    }

    /**
     * MTU（Maximum Transmission Unit）要求を送信 / Send MTU (Maximum Transmission Unit) request
     */
    private fun requestMtu() {
        ClientManager.getClient().requestMtu(mMac, 512, object : BleMtuResponse {
            override fun onResponse(code: Int, data: Int?) {
                Timber.d("requestMtu onResponse:$code ")
            }
        })
    }

    /**
     * 翻訳セッションを開始 / Start translation session
     */
    private fun startTranslationSession() {
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(CMD_START_SESSION),
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    Timber.d("翻訳セッション開始 onResponse: $code")
                    if (code == 0) {
                        isSessionActive = true
                        runOnUiThread {
                            mBinding.tvStatus.text = getString(R.string.trans_status_session_started)
                            updateSessionUI()
                        }
                    }
                }
            }
        )
    }
    
    /**
     * 翻訳セッションを終了 / End translation session
     */
    private fun endTranslationSession() {
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(CMD_END_SESSION),
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    Timber.d("翻訳セッション終了 onResponse: $code")
                    if (code == 0) {
                        isSessionActive = false
                        runOnUiThread {
                            mBinding.tvStatus.text = getString(R.string.trans_status_session_ended)
                            updateSessionUI()
                        }
                    }
                }
            }
        )
    }
    
    /**
     * セッション状態UIを更新 / Update session state UI
     */
    private fun updateSessionUI() {
        mBinding.apply {
            btnStartSession.isEnabled = !isSessionActive
            btnEndSession.isEnabled = isSessionActive
            sendTranslateButton.isEnabled = isSessionActive
            sw.isEnabled = true  // 常に有効（保存で設定）
            btnSaveConfig.isEnabled = true   // 常に有効
            
            if (!isSessionActive) {
                tvStatus.text = getString(R.string.trans_status_please_start)
            }
        }
    }
    
    /**
     * 翻訳データを送信 / Send translation data
     * @param src 翻訳元テキスト / Source text
     * @param dst 翻訳先テキスト / Translated text
     */
    private fun sendTransLate(src: String, dst: String) {
        // 選択された言語に応じてフラグを設定 / Set flags according to selected language
        val typeSrc = when (fromLanguage) {
            "cn" -> LANG_CHINESE
            "en" -> LANG_ENGLISH
            "ja" -> LANG_JAPANESE
            "de" -> LANG_GERMAN
            else -> LANG_CHINESE
        }
        val typeTarget = when (toLanguage) {
            "cn" -> LANG_CHINESE
            "en" -> LANG_ENGLISH
            "ja" -> LANG_JAPANESE
            "de" -> LANG_GERMAN
            else -> LANG_ENGLISH
        }
        
        // 文終了フラグを使用 / Use sentence end flag
        val endFlag = FLAG_END
        
        // 翻訳テキストを構築：常に原文と訳文を送信（表示モードはデバイス側設定で制御）
        // Build translation text: always send both src and dst (display mode is controlled by device settings)
        val translateText = "$src\n$dst"
        
        // デバッグログ
        Timber.d("翻訳送信: 表示モード設定=${if (mBinding.sw.isChecked) "二言語" else "ターゲットのみ"}")
        Timber.d("  原文: $src")
        Timber.d("  译文: $dst")
        Timber.d("  送信テキスト: $translateText")
        
        val cmdData = TranslateBean(typeSrc, typeTarget, endFlag, translateText).wrapCmdData()
        Timber.d("  送信データ: ${cmdData.joinToString(" ") { "%02X".format(it) }}")
        
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            cmdData,
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    Timber.d("翻訳データ送信 onResponse: $code")
                    if (code == 0) {
                        runOnUiThread {
                            mBinding.tvStatus.text = getString(R.string.trans_status_sent, src, dst)
                        }
                    }
                }
            }
        )
    }
    
    /**
     * 翻訳表示設定を保存 / Save translation display config
     * 注：Notifyは setupCmdNotify() で一度だけ設定済み
     */
    private fun saveDisplayConfig() {
        var cmd = CMD_SINGLE_LINE
        if (mBinding.sw.isChecked) {
            cmd = CMD_DOUBLE_LINE
        }
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_TRANS_CHARACTERISTIC,
            byteArrayOf(cmd),
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    if (code == 0) {
                        runOnUiThread {
                            mBinding.tvStatus.text = getString(R.string.trans_status_save_success)
                        }
                    } else {
                        runOnUiThread {
                            mBinding.tvStatus.text = getString(R.string.trans_status_save_failed_simple)
                        }
                    }
                }
            }
        )
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // リスナー解除
        CmdCharacteristicManager.removeListener(this)
        // 終了時に自動で翻訳セッションを終了 / Automatically end translation session on destroy
        if (isSessionActive) {
            endTranslationSession()
        }
    }
}