package com.okra.lisbondemo.utils

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.okra.lisbondemo.R
import com.okra.lisbondemo.ui.components.DialogManager

/**
 * ダイアログユーティリティオブジェクト
 * 各種ダイアログの表示と管理を行う
 */
object DialogUtils {

    // Bluetoothダイアログインスタンス
    var dialog: DialogStyle? = null

    /**
     * Bluetooth認証ダイアログを閉じる
     */
    fun Context.closeBluetoothAuthorize() {
        if (dialog != null && dialog!!.isShowing) {
            dialog?.dismiss()
        }
    }

    /**
     * 確認ダイアログを表示
     * @param content ダイアログの内容
     * @param cancel キャンセルボタンのテキスト
     * @param ok OKボタンのテキスト
     * @param listener クリックリスナー
     * @return 作成されたダイアログ
     */
    public fun Context.conformDialog(
        content: String,
        cancel: String,
        ok: String,
        listener: OnClickListener
    ): Dialog {
        val dialog = DialogStyle.Builder(this).view(R.layout.dialog_show)
            .setText(R.id.tvContent, content)
            .addViewOnclick(R.id.tvCancel, cancel, listener)
            .addViewOnclick(R.id.tvConfirm, ok, listener)
            .build()
        dialog.show()
        return dialog
    }

    /**
     * シンプルダイアログを表示
     * @param content ダイアログの内容
     * @param ok OKボタンのテキスト
     * @param listener クリックリスナー
     * @return 作成されたダイアログ
     */
    public fun Context.SimpleDialog(
        content: String,
        ok: String,
        listener: OnClickListener
    ): Dialog {
        val dialog = DialogStyle.Builder(this).view(R.layout.dialog_show)
            .setText(R.id.tvContent, content)
            .addViewOnclick(R.id.tvConfirm, ok, listener)
            .setViewShow(R.id.tvCancel,View.GONE)
            .build()
        dialog.show()
        return dialog
    }

    /**
     * スリープ時間設定ダイアログを表示
     * @param onBrightClickListener 明度クリックリスナー
     */
    public fun Context.showOffTimeDialog(onBrightClickListener: OnBrightClickListener) {
        val dialog = DialogManager.getInstance()
            .initView(this, R.layout.dialog_pause_time, Gravity.BOTTOM)
        
        // 現在のスリープ時間を取得して対応するボタンを選択状態にする
        val time = IlensUtils.getOffTime()
        when (time) {
            5 -> {
                dialog?.findViewById<ImageView>(R.id.tv5s)?.isPressed = true
            }
            10 -> {
                dialog?.findViewById<ImageView>(R.id.tv10s)?.isPressed = true
            }
            30 -> {
                dialog?.findViewById<ImageView>(R.id.tv30s)?.isPressed = true
            }
            300 -> {
                dialog?.findViewById<ImageView>(R.id.tv5m)?.isPressed = true
            }
            UShort.MAX_VALUE.toInt() -> {
                dialog?.findViewById<ImageView>(R.id.tvNever)?.isPressed = true
            }
        }

        // 5秒ボタンのクリックリスナー
        dialog?.findViewById<LinearLayout>(R.id.llTime5s)?.clickWithTrigger {
            if (onBrightClickListener != null) {
                IlensUtils.saveOffTime(5)
                onBrightClickListener.onClick(dialog, R.id.llTime5s, getString(R.string.t_5s))
            }
        }

        // 10秒ボタンのクリックリスナー
        dialog?.findViewById<LinearLayout>(R.id.llTime10s)?.clickWithTrigger {
            if (onBrightClickListener != null) {
                IlensUtils.saveOffTime(10)
                onBrightClickListener.onClick(dialog, R.id.llTime10s, getString(R.string.t_10s))
            }
        }

        // 30秒ボタンのクリックリスナー
        dialog?.findViewById<LinearLayout>(R.id.llTime30s)?.clickWithTrigger {
            if (onBrightClickListener != null) {
                IlensUtils.saveOffTime(30)
                onBrightClickListener.onClick(dialog, R.id.llTime30s, getString(R.string.t_30s))
            }
        }

        // 5分ボタンのクリックリスナー
        dialog?.findViewById<LinearLayout>(R.id.llTime5m)?.clickWithTrigger {
            if (onBrightClickListener != null) {
                IlensUtils.saveOffTime(300)
                onBrightClickListener.onClick(dialog, R.id.llTime5m, getString(R.string.t_5m))
            }
        }

        // 永続ボタンのクリックリスナー
        dialog?.findViewById<LinearLayout>(R.id.llTimeNever)?.clickWithTrigger {
            if (onBrightClickListener != null) {
                IlensUtils.saveOffTime(UShort.MAX_VALUE.toInt())
                onBrightClickListener.onClick(dialog, R.id.llTimeNever, getString(R.string.t_never))
            }
        }

        // キャンセルボタンのクリックリスナー
        dialog?.findViewById<TextView>(R.id.tvCancel)?.clickWithTrigger {
            DialogManager.getInstance().hide(dialog)
        }
        dialog?.show()
    }

    /**
     * クリックリスナーインターフェース
     */
    interface OnClickListener {
        fun onClick(var1: DialogInterface?, var2: Int)
    }

    /**
     * 明度クリックリスナーインターフェース
     */
    interface OnBrightClickListener {
        fun onClick(var1: DialogInterface?, var2: Int, str: String)
    }
}