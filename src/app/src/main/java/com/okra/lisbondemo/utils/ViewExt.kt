package com.okra.lisbondemo.utils

import android.view.View
import com.okra.lisbondemo.R

/**
 * ビューを非表示にする拡張関数
 */
fun View.toGone(){
    post {
        this.visibility = View.GONE
    }
}

/**
 * ビューを表示する拡張関数
 */
fun View.toVisible(){
    post {
        this.visibility = View.VISIBLE
    }
}

/**
 * ビューを透明にする拡張関数
 */
fun View.toInVisible(){
    post {
        this.visibility = View.INVISIBLE
    }
}

/**
 * ビューに最後のトリガー時間プロパティを追加
 * 連続クリック操作を防ぐために使用
 */
private var <T : View>T.triggerLastTime: Long
    get() = if (getTag(R.id.triggerLastTimeKey) != null) getTag(R.id.triggerLastTimeKey) as Long else 0
    set(value) {
        setTag(R.id.triggerLastTimeKey, value)
    }

/**
 * ビューに遅延プロパティを追加
 * 連続クリック操作を防ぐために使用
 */
private var <T : View> T.triggerDelay: Long
    get() = if (getTag(R.id.triggerDelayKey) != null) getTag(R.id.triggerDelayKey) as Long else -1
    set(value) {
        setTag(R.id.triggerDelayKey, value)
    }

/**
 * 再クリック可能かどうかを判断（クリック制御）
 * @return クリック可能かどうか
 */
private fun <T : View> T.clickEnable(): Boolean {
    var clickable = false
    val currentClickTime = System.currentTimeMillis()
    if (currentClickTime - triggerLastTime >= triggerDelay) {
        clickable = true
    }
    triggerLastTime = currentClickTime
    return clickable
}

/**
 * 遅延フィルタリング付きクリックイベントのView拡張関数
 * @param delay 遅延時間、デフォルト500ミリ秒
 * @param block 実行する関数
 */
fun <T : View> T.clickWithTrigger(delay: Long = 500, block: (T) -> Unit) {
    triggerDelay = delay
    setOnClickListener {
        if (clickEnable()) {
            block(this)
        }
    }
}

/**
 * 遅延フィルタリング付きクリックイベントのView拡張関数（リスナー版）
 * @param listener クリックリスナー
 */
fun <T : View> T.clickWithTrigger(listener:View.OnClickListener) {
    triggerDelay = 500
    setOnClickListener {
        if (clickEnable()) {
            listener.onClick(this)
        }
    }
}

/**
 * 遅延フィルタリング付きクリックイベントのView拡張関数（デフォルト遅延）
 * @param block 実行する関数
 */
fun <T : View> T.clickWithTrigger( block: (T) -> Unit) {
    triggerDelay = 500
    setOnClickListener {
        if (clickEnable()) {
            block(this)
        }
    }
}