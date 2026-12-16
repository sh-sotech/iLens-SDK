package com.okra.lisbondemo.ui.lyrics

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.connect.response.BleWriteResponse
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.LyricData
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityLyricsBinding
import com.okra.lisbondemo.ui.components.LrcEntry
import com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.StringUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import java.nio.ByteBuffer

/**
 * 歌詞テストアクティビティ / Lyrics Test Activity
 * Ilensデバイスに歌詞を送信する機能を提供 / Provides lyrics sending functionality for iLens device
 */
class LyricsActivity : AppCompatActivity() {

    // ログタグ / Log tag
    private val TAG = LyricsActivity::class.java.simpleName

    // ViewBindingを使用してレイアウトにアクセス / Access layout using ViewBinding
    private val mBinding by lazy { ActivityLyricsBinding.inflate(layoutInflater) }
    // 接続デバイスのMACアドレス / Connected device MAC address
    private val mMac = IlensUtils.getMac()
    
    // 歌詞テスト用データ / Lyrics test data
    private val lyricsList = mutableListOf<LrcEntry>()
    private var currentLyricIndex = 0
    
    // 自動送信用タイマー / Auto send timer
    private val handler = Handler(Looper.getMainLooper())
    private var autoSendRunnable: Runnable? = null
    private var isAutoSending = false

    /**
     * アクティビティ作成時の初期化処理 / Activity initialization on creation
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // エッジツーエッジ表示を有効化 / Enable edge-to-edge display
        enableEdgeToEdge()
        setContentView(mBinding.root)

        initViews()
    }
    
    /**
     * ビューを初期化 / Initialize views
     */
    private fun initViews() {
        // 再生開始ボタン / Start playback button
        mBinding.btnStartPlayback.clickWithTrigger {
            sendPlaybackStart()
        }
        
        // 再生終了ボタン / End playback button
        mBinding.btnEndPlayback.clickWithTrigger {
            sendPlaybackEnd()
        }
        
        // 歌詞読み込みボタン / Load lyrics button
        mBinding.btnLoadLyrics.clickWithTrigger {
            loadTestLyrics()
        }
        
        // 手動送信ボタン / Manual send button (custom data)
        mBinding.btnSendManual.clickWithTrigger {
            sendManualLyric()
        }
        
        // 自動送信開始/停止ボタン / Auto send start/stop button
        mBinding.btnAutoSend.clickWithTrigger {
            if (isAutoSending) {
                stopAutoSend()
            } else {
                startAutoSend()
            }
        }
        
        // テキスト色設定の初期化 / Initialize text color setting
        initTextColorSetting()
    }
    
    /**
     * テキスト色設定UIを初期化 / Initialize text color setting UI
     * 新プロトコル: 4つの色を一括設定 / New protocol: batch set 4 colors
     */
    private fun initTextColorSetting() {
        // 色1（曲名）のプレビュー更新 / Color 1 (song title) preview update
        val color1Watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateColorPreview(1)
            }
        }
        mBinding.etColor1R.addTextChangedListener(color1Watcher)
        mBinding.etColor1G.addTextChangedListener(color1Watcher)
        mBinding.etColor1B.addTextChangedListener(color1Watcher)
        
        // 色2（前行歌詞）のプレビュー更新 / Color 2 (previous lyric) preview update
        val color2Watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateColorPreview(2)
            }
        }
        mBinding.etColor2R.addTextChangedListener(color2Watcher)
        mBinding.etColor2G.addTextChangedListener(color2Watcher)
        mBinding.etColor2B.addTextChangedListener(color2Watcher)
        
        // 色3（現在歌詞）のプレビュー更新 / Color 3 (current lyric) preview update
        val color3Watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateColorPreview(3)
            }
        }
        mBinding.etColor3R.addTextChangedListener(color3Watcher)
        mBinding.etColor3G.addTextChangedListener(color3Watcher)
        mBinding.etColor3B.addTextChangedListener(color3Watcher)
        
        // 色4（次行歌詞）のプレビュー更新 / Color 4 (next lyric) preview update
        val color4Watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateColorPreview(4)
            }
        }
        mBinding.etColor4R.addTextChangedListener(color4Watcher)
        mBinding.etColor4G.addTextChangedListener(color4Watcher)
        mBinding.etColor4B.addTextChangedListener(color4Watcher)
        
        // 全色一括設定ボタン / Set all colors button
        mBinding.btnSetAllColors.clickWithTrigger {
            sendAllTextColors()
        }
        
        // 色プレビュークリックで取色器を開く / Click color preview to open color picker
        mBinding.viewColor1Preview.setOnClickListener {
            val currentColor = getColorFromInputs(1)
            showColorPickerDialog(currentColor) { color ->
                setColorToInputs(1, color)
            }
        }
        mBinding.viewColor2Preview.setOnClickListener {
            val currentColor = getColorFromInputs(2)
            showColorPickerDialog(currentColor) { color ->
                setColorToInputs(2, color)
            }
        }
        mBinding.viewColor3Preview.setOnClickListener {
            val currentColor = getColorFromInputs(3)
            showColorPickerDialog(currentColor) { color ->
                setColorToInputs(3, color)
            }
        }
        mBinding.viewColor4Preview.setOnClickListener {
            val currentColor = getColorFromInputs(4)
            showColorPickerDialog(currentColor) { color ->
                setColorToInputs(4, color)
            }
        }
        
        // 初期プレビュー / Initial preview
        updateColorPreview(1)
        updateColorPreview(2)
        updateColorPreview(3)
        updateColorPreview(4)
    }
    
    /**
     * 入力欄から色を取得 / Get color from input fields
     */
    private fun getColorFromInputs(colorIndex: Int): Int {
        return when (colorIndex) {
            1 -> {
                val r = mBinding.etColor1R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val g = mBinding.etColor1G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val b = mBinding.etColor1B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                Color.rgb(r, g, b)
            }
            2 -> {
                val r = mBinding.etColor2R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val g = mBinding.etColor2G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val b = mBinding.etColor2B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                Color.rgb(r, g, b)
            }
            3 -> {
                val r = mBinding.etColor3R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val g = mBinding.etColor3G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val b = mBinding.etColor3B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                Color.rgb(r, g, b)
            }
            4 -> {
                val r = mBinding.etColor4R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val g = mBinding.etColor4G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val b = mBinding.etColor4B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                Color.rgb(r, g, b)
            }
            else -> Color.WHITE
        }
    }
    
    /**
     * 色を入力欄に設定 / Set color to input fields
     */
    private fun setColorToInputs(colorIndex: Int, color: Int) {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        when (colorIndex) {
            1 -> {
                mBinding.etColor1R.setText(r.toString())
                mBinding.etColor1G.setText(g.toString())
                mBinding.etColor1B.setText(b.toString())
            }
            2 -> {
                mBinding.etColor2R.setText(r.toString())
                mBinding.etColor2G.setText(g.toString())
                mBinding.etColor2B.setText(b.toString())
            }
            3 -> {
                mBinding.etColor3R.setText(r.toString())
                mBinding.etColor3G.setText(g.toString())
                mBinding.etColor3B.setText(b.toString())
            }
            4 -> {
                mBinding.etColor4R.setText(r.toString())
                mBinding.etColor4G.setText(g.toString())
                mBinding.etColor4B.setText(b.toString())
            }
        }
    }
    
    /**
     * 取色器ダイアログを表示 / Show color picker dialog
     */
    private fun showColorPickerDialog(currentColor: Int, onColorSelected: (Int) -> Unit) {
        var selectedColor = currentColor
        
        val dialogView = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 24, 32, 16)
            
            // HSV色相条 (彩虹渐变)
            val hueBarHeight = 60
            val hueBar = android.view.View(context).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, hueBarHeight)
                val hueColors = intArrayOf(
                    Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
                )
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, hueColors
                )
            }
            addView(hueBar)
            
            // 饱和度-亮度面板
            val satValPanelHeight = 300
            val satValPanel = android.view.View(context).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, satValPanelHeight).apply {
                    topMargin = 16
                }
            }
            addView(satValPanel)
            
            // 选中颜色预览
            val previewHeight = 80
            val colorPreview = android.view.View(context).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, previewHeight).apply {
                    topMargin = 16
                }
                setBackgroundColor(selectedColor)
            }
            addView(colorPreview)
            
            // RGB显示
            val rgbText = android.widget.TextView(context).apply {
                setTextColor(Color.BLACK)
                textSize = 12f
                setPadding(0, 8, 0, 0)
                text = "RGB: ${Color.red(selectedColor)}, ${Color.green(selectedColor)}, ${Color.blue(selectedColor)}"
            }
            addView(rgbText)
            
            // 当前HSV值
            val hsv = floatArrayOf(0f, 1f, 1f)
            Color.colorToHSV(currentColor, hsv)
            
            // 更新饱和度-亮度面板背景
            fun updateSatValPanel(hue: Float) {
                val baseColor = Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
                val satValDrawable = android.graphics.drawable.LayerDrawable(arrayOf(
                    android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.WHITE, baseColor)
                    ),
                    android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(Color.TRANSPARENT, Color.BLACK)
                    )
                ))
                satValPanel.background = satValDrawable
            }
            updateSatValPanel(hsv[0])
            
            // 色相条点击
            hueBar.setOnTouchListener { v, event ->
                if (event.action == android.view.MotionEvent.ACTION_DOWN || 
                    event.action == android.view.MotionEvent.ACTION_MOVE) {
                    val x = event.x.coerceIn(0f, v.width.toFloat())
                    hsv[0] = (x / v.width) * 360f
                    updateSatValPanel(hsv[0])
                    selectedColor = Color.HSVToColor(hsv)
                    colorPreview.setBackgroundColor(selectedColor)
                    rgbText.text = "RGB: ${Color.red(selectedColor)}, ${Color.green(selectedColor)}, ${Color.blue(selectedColor)}"
                }
                true
            }
            
            // 饱和度-亮度面板点击
            satValPanel.setOnTouchListener { v, event ->
                if (event.action == android.view.MotionEvent.ACTION_DOWN || 
                    event.action == android.view.MotionEvent.ACTION_MOVE) {
                    val x = event.x.coerceIn(0f, v.width.toFloat())
                    val y = event.y.coerceIn(0f, v.height.toFloat())
                    hsv[1] = x / v.width  // 饱和度
                    hsv[2] = 1f - (y / v.height)  // 亮度
                    selectedColor = Color.HSVToColor(hsv)
                    colorPreview.setBackgroundColor(selectedColor)
                    rgbText.text = "RGB: ${Color.red(selectedColor)}, ${Color.green(selectedColor)}, ${Color.blue(selectedColor)}"
                }
                true
            }
            
            tag = { selectedColor }
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this, com.okra.lisbondemo.R.style.AppAlertDialogTheme)
            .setTitle("Select a color")
            .setView(dialogView)
            .setPositiveButton("OK") { _, _ ->
                @Suppress("UNCHECKED_CAST")
                val getColor = dialogView.tag as () -> Int
                onColorSelected(getColor())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /**
     * 色プレビューを更新 / Update color preview
     */
    private fun updateColorPreview(colorIndex: Int) {
        when (colorIndex) {
            1 -> {
                val r = mBinding.etColor1R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val g = mBinding.etColor1G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val b = mBinding.etColor1B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                mBinding.viewColor1Preview.setBackgroundColor(Color.rgb(r, g, b))
            }
            2 -> {
                val r = mBinding.etColor2R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val g = mBinding.etColor2G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val b = mBinding.etColor2B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                mBinding.viewColor2Preview.setBackgroundColor(Color.rgb(r, g, b))
            }
            3 -> {
                val r = mBinding.etColor3R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val g = mBinding.etColor3G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                val b = mBinding.etColor3B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
                mBinding.viewColor3Preview.setBackgroundColor(Color.rgb(r, g, b))
            }
            4 -> {
                val r = mBinding.etColor4R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val g = mBinding.etColor4G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                val b = mBinding.etColor4B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
                mBinding.viewColor4Preview.setBackgroundColor(Color.rgb(r, g, b))
            }
        }
    }
    
    /**
     * 全テキスト色を一括設定 / Set all text colors at once
     * フォーマット / Format: 0x04 | R1 G1 B1 | R2 G2 B2 | R3 G3 B3 | R4 G4 B4 (13 bytes total)
     * 順序: 曲名, 前行歌詞, 現在歌詞, 次行歌詞
     */
    private fun sendAllTextColors() {
        // 色1: 曲名 / Color 1: Song title
        val r1 = mBinding.etColor1R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        val g1 = mBinding.etColor1G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        val b1 = mBinding.etColor1B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        
        // 色2: 前行歌詞 / Color 2: Previous lyric
        val r2 = mBinding.etColor2R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        val g2 = mBinding.etColor2G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        val b2 = mBinding.etColor2B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        
        // 色3: 現在歌詞 / Color 3: Current lyric
        val r3 = mBinding.etColor3R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        val g3 = mBinding.etColor3G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        val b3 = mBinding.etColor3B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
        
        // 色4: 次行歌詞 / Color 4: Next lyric
        val r4 = mBinding.etColor4R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        val g4 = mBinding.etColor4G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        val b4 = mBinding.etColor4B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
        
        val cmd = byteArrayOf(
            0x04,
            r1.toByte(), g1.toByte(), b1.toByte(),  // 曲名
            r2.toByte(), g2.toByte(), b2.toByte(),  // 前行歌詞
            r3.toByte(), g3.toByte(), b3.toByte(),  // 現在歌詞
            r4.toByte(), g4.toByte(), b4.toByte()   // 次行歌詞
        )
        
        Log.d(TAG, "Set all text colors at once: cmd=${cmd.joinToString(" ") { "%02X".format(it) }}")
        
        ClientManager.getClient().write(
            mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_LYRIC_CHARACTERISTIC,
            cmd,
            object : BleWriteResponse {
                override fun onResponse(code: Int) {
                    runOnUiThread {
                        if (code == Constants.REQUEST_SUCCESS) {
                            Toast.makeText(this@LyricsActivity, getString(R.string.toast_color_set_success), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@LyricsActivity, getString(R.string.toast_color_set_failed), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }
    
    /**
     * テスト用歌詞を読み込む / Load test lyrics
     */
    private fun loadTestLyrics() {
//        val lyricsText = listOf(
//            "澄んだ瞳が 呼び醒ます",
//            "忘れかけてた 正義感 正義感",
//            "酸いも甘いも しゃぶり尽くす",
//            "今日のテーマは 勧善懲悪さ",
//            "僕らは 桃源郷エイリアン",
//            "この星に降り立った",
//            "心に宿る 正義の光",
//            "闇を照らす 希望の星",
//            "今この瞬間 全てが変わる",
//            "新しい世界が 目の前に広がる",
//            "信じる力が 導いてくれる",
//            "未来への道を 切り開いていく",
//            "桃源郷エイリアン",
//            "どこまでも どこまでも",
//            "限りない可能性を",
//            "この手で掴むんだ"
//        )

        val lyricsText = listOf(
            "Dashing through the snow",
            "In a one-horse open sleigh",
            "O'er the fields we go",
            "Laughing all the way",
            "Bells on bobtail ring",
            "Making spirits bright",
            "What fun it is to ride and sing",
            "A sleighing song tonight",
            "Jingle bells, jingle bells",
            "Jingle all the way",
            "Oh what fun it is to ride",
            "In a one-horse open sleigh",
            "Jingle bells, jingle bells",
            "Jingle all the way",
            "Oh what fun it is to ride",
            "In a one-horse open sleigh"
        )

//        val lyricsText = listOf(
//            "雪花随风飘",
//            "花鹿在奔跑",
//            "圣诞老公公",
//            "驾着美丽雪橇",
//            "经过了原野",
//            "渡过了小桥",
//            "跟着和平欢喜歌声翩然地来到",
//            "叮叮当",
//            "叮叮当",
//            "铃声多响亮",
//            "你看他呀不避风霜",
//            "面容多么慈祥",
//            "叮叮当",
//            "叮叮当",
//            "铃声多响亮",
//            "他给我们带来幸福",
//            "大家喜洋洋"
//        )
        
        lyricsList.clear()
        lyricsText.forEachIndexed { index, text ->
            // 各歌詞行に時間を設定（5秒間隔） / Set time for each lyric line (5 second intervals)
            lyricsList.add(LrcEntry((index * 5 * 1000).toLong(), text))
        }
        
        currentLyricIndex = 0
        mBinding.etLyricTime.setText("0")
        updateLyricPreview()
        
        Toast.makeText(
            this,
            getString(R.string.toast_lyrics_loaded, lyricsList.size),
            Toast.LENGTH_SHORT
        ).show()
        
        Log.d(TAG, "loaded the test lyrics.: ${lyricsList.size}行")
    }
    
    /**
     * 歌詞プレビューを更新 / Update lyric preview
     */
    private fun updateLyricPreview() {
        if (lyricsList.isEmpty()) {
            mBinding.tvLyricPreview.text = getString(R.string.lyrics_preview_load_hint)
            return
        }
        
        if (currentLyricIndex >= lyricsList.size) {
            mBinding.tvLyricPreview.text = getString(R.string.lyrics_preview_all_sent)
            return
        }
        
        // 現在の行と前後の行を表示 / Show current line and adjacent lines
        val preview = StringBuilder()
        val start = maxOf(0, currentLyricIndex - 1)
        val end = minOf(lyricsList.size - 1, currentLyricIndex + 1)
        
        for (i in start..end) {
            val marker = if (i == currentLyricIndex) "▶ " else "  "
            preview.append("$marker${lyricsList[i].text}\n")
        }
        
        mBinding.tvLyricPreview.text = preview.toString().trim()
    }
    
    /**
     * 手動送信（カスタムデータ）/ Manual send (custom data)
     * ユーザーが入力した3行の歌詞を送信 / Send 3 lines of lyrics entered by user
     */
    private fun sendManualLyric() {
        val timeText = mBinding.etManualTime.text.toString().trim()
        if (timeText.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.toast_enter_time),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        val time = try {
            timeText.toInt().toShort()
        } catch (e: NumberFormatException) {
            Toast.makeText(
                this,
                getString(R.string.toast_invalid_time),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        // カスタム歌詞を取得 / Get custom lyrics
        val line1 = mBinding.etManualLine1.text.toString().trim()
        val line2 = mBinding.etManualLine2.text.toString().trim()
        val line3 = mBinding.etManualLine3.text.toString().trim()
        
        // 3行のLrcEntryを作成 / Create 3-line LrcEntry
        val lyricLines = listOf(
            LrcEntry(0, line1),
            LrcEntry(0, line2),
            LrcEntry(0, line3)
        )
        
        sendLyricData(time, lyricLines)
    }
    
    /**
     * 歌詞データを送信 / Send lyric data
     */
    private fun sendLyricData(time: Short, lyrics: List<LrcEntry>) {
        try {
            val lyricData = LyricData(time, lyrics)
            val cmd = lyricData.wrapCmdData()
            
            Log.d(TAG, "Send lyric data: time=$time, lines=${lyrics.size}, cmd=${cmd.joinToString(" ") { "%02X".format(it) }}")
            
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_LYRIC_CHARACTERISTIC,
                cmd,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == Constants.REQUEST_SUCCESS) {
                            val lyricText = lyrics.joinToString(" / ") { it.text ?: "" }
                            Log.d(TAG, "Send lyric success: $lyricText")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_lyrics_sent),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Log.e(TAG, "Send lyric failed: code=$code")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_lyrics_send_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Lyrics send error: ${e.message}")
            e.printStackTrace()
            Toast.makeText(
                this,
                getString(R.string.toast_error, e.message),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    /**
     * 曲再生開始通知を送信 / Send playback start notification
     * フォーマット / Format: 0x01 | 曲名長(1) | 歌手長(1) | 曲総時間(2) | 曲名 | 歌手名 | [色情報(12)]
     * 色情報: R1 G1 B1 R2 G2 B2 R3 G3 B3 R4 G4 B4 (曲名, 前行歌詞, 現在歌詞, 次行歌詞)
     */
    private fun sendPlaybackStart() {
        val songName = mBinding.etSongName.text.toString().trim()
        val artistName = mBinding.etArtistName.text.toString().trim()
        val totalDurationText = mBinding.etTotalDuration.text.toString().trim()
        
        if (songName.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.toast_enter_song_name),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        if (artistName.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.toast_enter_artist),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        val totalDuration = try {
            totalDurationText.toInt().toShort()
        } catch (e: NumberFormatException) {
            Toast.makeText(
                this,
                getString(R.string.toast_invalid_duration),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        try {
            // UTF-8エンコード / UTF-8 encode
            val songNameBytes = StringUtils.getUtf8(songName)
            val artistNameBytes = StringUtils.getUtf8(artistName)
            
            // 色情報を取得 / Get color info (12 bytes total)
            val r1 = mBinding.etColor1R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val g1 = mBinding.etColor1G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val b1 = mBinding.etColor1B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val r2 = mBinding.etColor2R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            val g2 = mBinding.etColor2G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            val b2 = mBinding.etColor2B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            val r3 = mBinding.etColor3R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val g3 = mBinding.etColor3G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val b3 = mBinding.etColor3B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 255
            val r4 = mBinding.etColor4R.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            val g4 = mBinding.etColor4G.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            val b4 = mBinding.etColor4B.text.toString().toIntOrNull()?.coerceIn(0, 255) ?: 128
            
            // データを構築（色情報付き）/ Build data with color info
            // 0x01 | songNameLen(1) | artistNameLen(1) | totalDuration(2) | songName | artistName | colors(12)
            val buffer = ByteBuffer.allocate(1 + 1 + 1 + 2 + songNameBytes.size + artistNameBytes.size + 12)
            buffer.put(0x01)  // ID
            buffer.put(songNameBytes.size.toByte())  // 曲名長
            buffer.put(artistNameBytes.size.toByte())  // 歌手名長
            buffer.put(shortToLittleEndian(totalDuration))  // 曲総時間（リトルエンディアン）
            buffer.put(songNameBytes)  // 曲名
            buffer.put(artistNameBytes)  // 歌手名
            // 色情報 (12 bytes): 曲名, 前行歌詞, 現在歌詞, 次行歌詞
            buffer.put(r1.toByte())
            buffer.put(g1.toByte())
            buffer.put(b1.toByte())
            buffer.put(r2.toByte())
            buffer.put(g2.toByte())
            buffer.put(b2.toByte())
            buffer.put(r3.toByte())
            buffer.put(g3.toByte())
            buffer.put(b3.toByte())
            buffer.put(r4.toByte())
            buffer.put(g4.toByte())
            buffer.put(b4.toByte())
            
            val cmd = buffer.array()
            
            Log.d(TAG, "Send playback start notification (colored):: songName=$songName, artistName=$artistName, totalDuration=${totalDuration}秒")
            Log.d(TAG, "colored: songName RGB($r1,$g1,$b1), pre-line RGB($r2,$g2,$b2), cur-line RGB($r3,$g3,$b3), next-line RGB($r4,$g4,$b4)")
            Log.d(TAG, "cmd=${cmd.joinToString(" ") { "%02X".format(it) }}")
            
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_LYRIC_CHARACTERISTIC,
                cmd,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "Send playback start notification: success")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_playback_start_sent),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Log.e(TAG, "Send playback start notification: failed, code=$code")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_playback_start_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Send playback start notification error: ${e.message}")
            e.printStackTrace()
            Toast.makeText(
                this,
                getString(R.string.toast_error, e.message),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    /**
     * 再生終了通知を送信 / Send playback end notification
     * フォーマット / Format: 0x02
     */
    private fun sendPlaybackEnd() {
        try {
            val cmd = byteArrayOf(0x02)
            
            Log.d(TAG, "Send playback end notification: cmd=${cmd.joinToString(" ") { "%02X".format(it) }}")
            
            ClientManager.getClient().write(
                mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_LYRIC_CHARACTERISTIC,
                cmd,
                object : BleWriteResponse {
                    override fun onResponse(code: Int) {
                        if (code == Constants.REQUEST_SUCCESS) {
                            Log.d(TAG, "Send playback end notification: success")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_playback_end_sent),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            Log.e(TAG, "Send playback end notification: failed, code=$code")
                            runOnUiThread {
                                Toast.makeText(
                                    this@LyricsActivity,
                                    getString(R.string.toast_playback_end_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Send playback end notification error: ${e.message}")
            e.printStackTrace()
            Toast.makeText(
                this,
                getString(R.string.toast_error, e.message),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    /**
     * 自動送信を開始 / Start auto send
     */
    private fun startAutoSend() {
        if (lyricsList.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.toast_load_lyrics_first),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        if (currentLyricIndex >= lyricsList.size) {
            Toast.makeText(
                this,
                getString(R.string.toast_all_lyrics_sent),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        val intervalText = mBinding.etAutoSendInterval.text.toString().trim()
        if (intervalText.isEmpty()) {
            Toast.makeText(
                this,
                getString(R.string.toast_enter_interval),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        val interval = try {
            intervalText.toLong()
        } catch (e: NumberFormatException) {
            Toast.makeText(
                this,
                getString(R.string.toast_invalid_interval),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        if (interval <= 0) {
            Toast.makeText(
                this,
                getString(R.string.toast_interval_min),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        isAutoSending = true
        mBinding.btnAutoSend.text = getString(R.string.btn_auto_send_stop)
        mBinding.btnLoadLyrics.isEnabled = false
        mBinding.etAutoSendInterval.isEnabled = false
        mBinding.etLyricTime.isEnabled = false
        
        Log.d(TAG, "Start auto send: interval=${interval}s")
        
        // 最初の行をすぐに送信 / Send first line immediately
        sendNextLyricAuto()
        
        // 定期的に送信 / Send periodically
        autoSendRunnable = object : Runnable {
            override fun run() {
                if (isAutoSending && currentLyricIndex < lyricsList.size) {
                    sendNextLyricAuto()
                    handler.postDelayed(this, interval * 1000)
                } else {
                    stopAutoSend()
                }
            }
        }
        handler.postDelayed(autoSendRunnable!!, interval * 1000)
        
        Toast.makeText(
            this,
            getString(R.string.toast_auto_send_started),
            Toast.LENGTH_SHORT
        ).show()
    }
    
    /**
     * 自動送信を停止 / Stop auto send
     */
    private fun stopAutoSend() {
        isAutoSending = false
        autoSendRunnable?.let { handler.removeCallbacks(it) }
        autoSendRunnable = null
        
        mBinding.btnAutoSend.text = getString(R.string.btn_auto_send_start)
        mBinding.btnLoadLyrics.isEnabled = true
        mBinding.etAutoSendInterval.isEnabled = true
        mBinding.etLyricTime.isEnabled = true
        
        Log.d(TAG, "Stop auto send")
        
        Toast.makeText(
            this,
            getString(R.string.toast_auto_send_stopped),
            Toast.LENGTH_SHORT
        ).show()
    }
    
    /**
     * 自動送信用の次の行を送信 / Send next line for auto send
     */
    private fun sendNextLyricAuto() {
        if (currentLyricIndex >= lyricsList.size) {
            stopAutoSend()
            return
        }
        
        val timeText = mBinding.etLyricTime.text.toString().trim()
        val time = try {
            if (timeText.isEmpty()) 0 else timeText.toInt().toShort()
        } catch (e: NumberFormatException) {
            0
        }
        
        // 3行の滑动窗口を取得 / Get 3-line sliding window: [index, index+1, index+2]
        val lyricLines = mutableListOf<LrcEntry>()
        
        // 第1行 (line 1)
        lyricLines.add(lyricsList[currentLyricIndex])
        
        // 第2行 (line 2)
        if (currentLyricIndex + 1 < lyricsList.size) {
            lyricLines.add(lyricsList[currentLyricIndex + 1])
        } else {
            lyricLines.add(LrcEntry(0, ""))
        }
        
        // 第3行 (line 3)
        if (currentLyricIndex + 2 < lyricsList.size) {
            lyricLines.add(lyricsList[currentLyricIndex + 2])
        } else {
            lyricLines.add(LrcEntry(0, ""))
        }
        
        // 歌詞を送信 / Send lyrics
        sendLyricData(time, lyricLines)
        
        // インデックスを進める / Advance index
        currentLyricIndex++
        
        // 時間を自動更新（5秒間隔） / Auto update time (5 second intervals)
        val nextTime = (currentLyricIndex * 5).toString()
        mBinding.etLyricTime.setText(nextTime)
        
        // プレビューを更新 / Update preview
        updateLyricPreview()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // 自動送信を停止 / Stop auto send
        stopAutoSend()
    }
}

