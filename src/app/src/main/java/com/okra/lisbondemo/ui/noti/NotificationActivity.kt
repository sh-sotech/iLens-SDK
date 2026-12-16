package com.okra.lisbondemo.ui.noti

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.MsgNotifyData
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityNotificationBinding
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import java.text.SimpleDateFormat
import java.util.Date

/**
 * 通知アクティビティ / Notification Activity
 * Ilensデバイスにメッセージ通知を送信する機能を提供 / Provides message notification sending functionality for iLens device
 */
class NotificationActivity : AppCompatActivity() {

    // ログタグ / Log tag
    private val TAG = NotificationActivity::class.java.simpleName

    // ViewBindingを使用してレイアウトにアクセス / Access layout using ViewBinding
    private val mBinding by lazy { ActivityNotificationBinding.inflate(layoutInflater) }
    // 接続デバイスのMACアドレス / Connected device MAC address
    private val mMac = IlensUtils.getMac()
    
    // 現在選択されている言語（デフォルトは日本語） / Currently selected language (default: Japanese)
    private var selectedLanguage = Language.JAPANESE
    // 現在選択されているメッセージ長さ（デフォルトは10文字） / Currently selected message length (default: 10 chars)
    private var selectedLength = MessageLength.LENGTH_10
    // 現在選択されているメッセージタイプ（デフォルトは微信） / Currently selected message type (default: WeChat)
    private var selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_WX
    // テキスト入力モード（デフォルトは预设） / Text input mode (default: preset)
    private var isCustomTextMode = false
    
    // 言語列挙 / Language enum
    enum class Language {
        JAPANESE,
        ENGLISH
    }
    
    // メッセージ長さ列挙 / Message length enum
    enum class MessageLength {
        LENGTH_10,
        LENGTH_20,
        LENGTH_30,
        LENGTH_40
    }
    
    // メッセージタイプとアプリ名のマッピング / Message type and app name mapping
    private val typeAppNameMap = mapOf(
        GlobalConfig.MSG_TYPE.MSG_TYPE_WX to "wx",
        GlobalConfig.MSG_TYPE.MSG_TYPE_QQ to "qq",
        GlobalConfig.MSG_TYPE.MSG_TYPE_SHORT_MSG to "sms",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_IN to "phone",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_ANSWER to "phone",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_HANG_UP to "phone"
    )
    
    // メッセージタイプと表示名のマッピング / Message type and display name mapping
    private val typeDisplayNameMap = mapOf(
        GlobalConfig.MSG_TYPE.MSG_TYPE_WX to "💬 微信 / WeChat",
        GlobalConfig.MSG_TYPE.MSG_TYPE_QQ to "💬 QQ",
        GlobalConfig.MSG_TYPE.MSG_TYPE_SHORT_MSG to "📱 短信 / SMS",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_IN to "📞 来电 / Call In",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_ANSWER to "✅ 接听 / Call Answer",
        GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_HANG_UP to "❌ 挂断 / Call Hang Up"
    )
    
    // 通知テキストデータクラス / Notification text data class
    data class NotificationText(
        val title: String,
        val content: String
    )
    
    // 日本語テキスト - 異なる長さ / Japanese texts - different lengths
    private val japaneseTexts = mapOf(
        MessageLength.LENGTH_10 to NotificationText(
            title = "新着メッセージ",  // 7文字 / 7 chars
            content = "メッセージが届きました。"  // 12文字 / 12 chars
        ),
        MessageLength.LENGTH_20 to NotificationText(
            title = "新しいメッセージがあります",  // 13文字 / 13 chars
            content = "あなたに新しいメッセージが届きました。確認してください。"  // 27文字 / 27 chars
        ),
        MessageLength.LENGTH_30 to NotificationText(
            title = "新しいメッセージの通知",  // 11文字 / 11 chars
            content = "あなたに新しいメッセージが届きました。内容を確認してください。返信をお待ちしています。"  // 40文字 / 40 chars
        ),
        MessageLength.LENGTH_40 to NotificationText(
            title = "重要なメッセージが届いています",  // 15文字 / 15 chars
            content = "あなた宛に新しいメッセージが届きました。内容を確認してください。重要な情報が含まれている可能性があります。早めのご返信をお待ちしております。"  // 60文字 / 60 chars
        )
    )
    
    // 英語テキスト - 異なる長さ / English texts - different lengths
    private val englishTexts = mapOf(
        MessageLength.LENGTH_10 to NotificationText(
            title = "New Message",  // ~10 chars
            content = "You got a message."  // ~18 chars
        ),
        MessageLength.LENGTH_20 to NotificationText(
            title = "You have a new message",  // ~22 chars
            content = "You have received a new message. Please check it."  // ~50 chars
        ),
        MessageLength.LENGTH_30 to NotificationText(
            title = "New message notification",  // ~24 chars
            content = "You have received a new message. Please check the content and reply when possible."  // ~85 chars
        ),
        MessageLength.LENGTH_40 to NotificationText(
            title = "Important message received",  // ~26 chars
            content = "A new message has been sent to you. Please check the content as soon as possible. This may contain important information. We look forward to your reply."  // ~160 chars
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

        // プレビューを初期化（デフォルトは日本語、10文字） / Initialize preview (default: Japanese, 10 chars)
        updatePreview()
        
        // メッセージタイプ選択リスナー / Message type selection listener
        mBinding.radioGroupType.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                mBinding.radioTypeWX.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_WX
                    Log.d(TAG, "微信タイプを選択 / Selected WeChat type")
                }
                mBinding.radioTypeQQ.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_QQ
                    Log.d(TAG, "QQタイプを選択 / Selected QQ type")
                }
                mBinding.radioTypeSMS.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_SHORT_MSG
                    Log.d(TAG, "SMSタイプを選択 / Selected SMS type")
                }
                mBinding.radioTypeCallIn.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_IN
                    Log.d(TAG, "来电タイプを選択 / Selected Call In type")
                }
                mBinding.radioTypeCallAnswer.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_ANSWER
                    Log.d(TAG, "接听タイプを選択 / Selected Call Answer type")
                }
                mBinding.radioTypeCallHangUp.id -> {
                    selectedType = GlobalConfig.MSG_TYPE.MSG_TYPE_CALL_HANG_UP
                    Log.d(TAG, "挂断タイプを選択 / Selected Call Hang Up type")
                }

            }
            updatePreview()
        }
        
        // テキスト入力モード選択リスナー / Text input mode selection listener
        mBinding.radioGroupTextMode.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                mBinding.radioPresetText.id -> {
                    isCustomTextMode = false
                    mBinding.layoutCustomText.visibility = View.GONE
                    Log.d(TAG, "预设テキストモードを選択 / Selected preset text mode")
                }
                mBinding.radioCustomText.id -> {
                    isCustomTextMode = true
                    mBinding.layoutCustomText.visibility = View.VISIBLE
                    Log.d(TAG, "カスタムテキストモードを選択 / Selected custom text mode")
                }
            }
            updatePreview()
        }
        
        // カスタムテキスト入力リスナー / Custom text input listener
        mBinding.etCustomTitle.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isCustomTextMode) {
                    updatePreview()
                }
            }
        })
        
        mBinding.etCustomContent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isCustomTextMode) {
                    updatePreview()
                }
            }
        })
        
        // 言語選択リスナー / Language selection listener
        mBinding.radioGroupLanguage.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                mBinding.radioJapanese.id -> {
                    selectedLanguage = Language.JAPANESE
                    Log.d(TAG, "日本語通知を選択 / Selected Japanese notification")
                }
                mBinding.radioEnglish.id -> {
                    selectedLanguage = Language.ENGLISH
                    Log.d(TAG, "英語通知を選択 / Selected English notification")
                }
            }
            updatePreview()
        }
        
        // メッセージ長さ選択リスナー / Message length selection listener
        mBinding.radioGroupLength.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                mBinding.radioLength10.id -> {
                    selectedLength = MessageLength.LENGTH_10
                    Log.d(TAG, "10文字メッセージを選択 / Selected 10 char message")
                }
                mBinding.radioLength20.id -> {
                    selectedLength = MessageLength.LENGTH_20
                    Log.d(TAG, "20文字メッセージを選択 / Selected 20 char message")
                }
                mBinding.radioLength30.id -> {
                    selectedLength = MessageLength.LENGTH_30
                    Log.d(TAG, "30文字メッセージを選択 / Selected 30 char message")
                }
                mBinding.radioLength40.id -> {
                    selectedLength = MessageLength.LENGTH_40
                    Log.d(TAG, "40文字メッセージを選択 / Selected 40 char message")
                }
            }
            updatePreview()
        }

        // 送信ボタンのクリックリスナー設定 / Send button click listener setup
        mBinding.btnSend.clickWithTrigger {
            val date = Date()
            val dateFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss")
            val time = dateFormat.format(date)
            
            // テキストを取得 / Get text
            val notificationText = if (isCustomTextMode) {
                // カスタムテキストモード / Custom text mode
                val customTitle = mBinding.etCustomTitle.text.toString().trim()
                val customContent = mBinding.etCustomContent.text.toString().trim()
                
                if (customTitle.isEmpty() || customContent.isEmpty()) {
                    Toast.makeText(
                        this,
                        getString(R.string.noti_enter_title_content),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@clickWithTrigger
                }
                
                NotificationText(customTitle, customContent)
            } else {
                // 预设テキストモード / Preset text mode
                getCurrentNotificationText()
            }
            
            // アプリ名を取得 / Get app name
            val appName = typeAppNameMap[selectedType] ?: "unknown"
            
            sendMsgNotify(
                selectedType,
                appName,
                notificationText.title,
                notificationText.content,
                time
            )
            
            val typeName = typeDisplayNameMap[selectedType] ?: "Unknown"
            val modeDesc = if (isCustomTextMode) "カスタムテキスト" else {
                val lengthDesc = when (selectedLength) {
                    MessageLength.LENGTH_10 -> "10文字"
                    MessageLength.LENGTH_20 -> "20文字"
                    MessageLength.LENGTH_30 -> "30文字"
                    MessageLength.LENGTH_40 -> "40文字"
                }
                "${if (selectedLanguage == Language.JAPANESE) "日本語" else "英語"} (長さ: $lengthDesc)"
            }
            Log.d(TAG, "通知を送信: タイプ=$typeName, モード=$modeDesc / Sending notification: type=$typeName, mode=$modeDesc")
        }
    }
    
    /**
     * 現在選択されている言語と長さの通知テキストを取得 / Get notification text for current selected language and length
     */
    private fun getCurrentNotificationText(): NotificationText {
        val texts = when (selectedLanguage) {
            Language.JAPANESE -> japaneseTexts
            Language.ENGLISH -> englishTexts
        }
        return texts[selectedLength] ?: texts[MessageLength.LENGTH_10]!!
    }
    
    /**
     * プレビュー内容を更新 / Update preview content
     */
    private fun updatePreview() {
        val notificationText = if (isCustomTextMode) {
            // カスタムテキストモード / Custom text mode
            val customTitle = mBinding.etCustomTitle.text.toString().trim()
            val customContent = mBinding.etCustomContent.text.toString().trim()
            NotificationText(
                if (customTitle.isEmpty()) getString(R.string.noti_enter_title_hint) else customTitle,
                if (customContent.isEmpty()) getString(R.string.noti_enter_content_hint) else customContent
            )
        } else {
            // 预设テキストモード / Preset text mode
            getCurrentNotificationText()
        }
        
        // タイプ表示名を更新 / Update type display name
        val typeDisplayName = typeDisplayNameMap[selectedType] ?: "📱 Unknown"
        mBinding.tvPreviewApp.text = typeDisplayName
        
        // プレビューテキストを更新 / Update preview text
        mBinding.tvPreviewTitle.text = notificationText.title
        mBinding.tvPreviewContent.text = notificationText.content
    }

    /**
     * メッセージ通知を送信 / Send message notification
     * @param type メッセージタイプ / Message type
     * @param name アプリ名 / App name
     * @param title 通知タイトル / Notification title
     * @param content 通知内容 / Notification content
     * @param time 送信時刻 / Send time
     */
    private fun sendMsgNotify(type :Int,name:String ,title:String,content:String,time:String){
        try {
            val data = MsgNotifyData(type, name, title, content, time)
            val cmd: ByteArray = data.wrapCmdData()
            Log.d(TAG, "msgNotify onResponse: $mMac")

            ClientManager.getClient().write(
                mMac, GlobalConfig.ILENS_SERVICE, GlobalConfig.ILENS_MSG_NOTIFY_CHARACTERISTIC, cmd,
                BleWriteResponse { code ->
                    if (code == Constants.REQUEST_SUCCESS) {
                        Log.d(TAG, "msgNotify onResponse: success $content")
                    } else {
                        Log.d(TAG, "msgNotify onResponse: failed$content")
                    }
                })
        } catch (e: Exception) {
            Log.i(TAG, "msgNotify:" + e.message)
            e.printStackTrace()
        }
    }

}

