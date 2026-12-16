package com.okra.lisbondemo.ui.components;

import android.content.Context;
import android.view.Gravity;

import com.okra.lisbondemo.R;

/**
 * ダイアログマネージャークラス
 * ダイアログの作成、表示、非表示を管理するシングルトンクラス
 */
public class DialogManager {
    // シングルトンインスタンス
    private static volatile DialogManager mInstance = null;

    /**
     * プライベートコンストラクタ
     */
    private DialogManager() {
    }

    /**
     * シングルトンインスタンスを取得
     * @return DialogManagerインスタンス
     */
    public static DialogManager getInstance() {
        if (mInstance == null) {
            synchronized (DialogManager.class) {
                if (mInstance == null) {
                    mInstance = new DialogManager();
                }
            }
        }
        return mInstance;
    }

    /**
     * ダイアログビューを初期化（中央表示）
     * @param context コンテキスト
     * @param layout レイアウトリソースID
     * @return 初期化されたDialogView
     */
    public DialogView initView(Context context, int layout) {
        return new DialogView(context, layout, R.style.dialogStyle, Gravity.CENTER);
    }

    /**
     * ダイアログビューを初期化（位置指定）
     * @param context コンテキスト
     * @param layout レイアウトリソースID
     * @param gravity 表示位置
     * @return 初期化されたDialogView
     */
    public DialogView initView(Context context, int layout, int gravity) {
        return new DialogView(context, layout, R.style.dialogStyle, gravity);
    }

    /**
     * ダイアログを表示
     * @param view 表示するDialogView
     */
    public void show(DialogView view) {
        if (view != null && !view.isShowing()) {
            view.show();
        }
    }

    /**
     * ダイアログを非表示
     * @param view 非表示にするDialogView
     */
    public void hide(DialogView view) {
        if (view != null && view.isShowing()) {
            view.dismiss();
        }
    }
}
