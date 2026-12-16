package com.okra.lisbontools.bluetooth.ota

import java.util.concurrent.atomic.AtomicBoolean

/**
 * 遅延ホルダークラス
 * OTA通信時の遅延制御を管理
 */
class DelayHolder {

    // 現在の遅延時間
    private var delay = 20L
    // ミス回数カウンター
    private var missCount = 0
    // ミスモードフラグ
    private val isMissMode = AtomicBoolean(false)

    /**
     * 定数定義
     */
    private companion object {
        const val INITIAL_DELAY = 20L      // 初期遅延時間
        const val MAX_DELAY = 50L          // 最大遅延時間
        const val DELAY_INCREMENT = 10L    // 遅延増分
        const val MAX_MISS_COUNT = 30      // 最大ミス回数
    }

    /**
     * ミス発生時の処理
     * 遅延時間を増加させる
     */
    fun setMiss() {
        isMissMode.set(true)
        missCount = 0
        delay = (delay + DELAY_INCREMENT).coerceAtMost(MAX_DELAY)
    }

    /**
     * 状態をリセット
     * 初期状態に戻す
     */
    fun reset() {
        missCount = 0
        isMissMode.set(false)
        delay = INITIAL_DELAY
    }

    /**
     * 現在の遅延時間を取得
     * @return 遅延時間（ミリ秒）
     */
    fun getDelay(): Long {
        if (isMissMode.get()) {
            missCount++
            if (missCount > MAX_MISS_COUNT) {
                reset()
            }
        }
        return delay
    }
}
