package com.okra.lisbondemo

import android.app.Activity
import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import timber.log.Timber

/**
 * アプリケーションクラス
 * アプリケーション全体のライフサイクルを管理し、ViewModelStoreを提供する
 */
class App() : Application(), ViewModelStoreOwner {
    // 現在のアクティビティを保持
    private var mCurActvitiy: Activity? = null
    // アプリケーション全体のViewModelStoreを保持
    private var mAppViewModelStore: ViewModelStore? = null

    /**
     * アプリケーション作成時の初期化処理
     */
    override fun onCreate() {
        super.onCreate()
        // ViewModelStoreを初期化
        mAppViewModelStore = ViewModelStore()
        // シングルトンインスタンスを設定
        INSTANCE = this
        // Timberログライブラリを初期化
        Timber.plant(Timber.DebugTree())
        // プリセット画像をassetsから内部ストレージにコピー（初回起動時のみ）
        // Copy preset images from assets to internal storage (first launch only)
        // 首次启动时将预设图片从assets复制到内部存储
        com.okra.lisbondemo.utils.PresetImageHelper.copyPresetImagesIfNeeded(this)
    }

    companion object {
        // アプリケーションのシングルトンインスタンス
        lateinit var INSTANCE: App
    }

    /**
     * 現在のアクティビティを設定
     * @param activity 設定するアクティビティ
     */
    fun setCurActivity(activity: Activity) {
        mCurActvitiy = activity
    }

    /**
     * ViewModelStoreを取得
     * @return アプリケーション全体のViewModelStore
     */
    override val viewModelStore: ViewModelStore
        get() = extracted()

    /**
     * ViewModelStoreを抽出して返す
     * @return ViewModelStoreインスタンス
     */
    private fun extracted(): ViewModelStore {
        return mAppViewModelStore!!
    }
}