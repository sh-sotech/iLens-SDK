package com.okra.lisbondemo.livedata

import androidx.lifecycle.MutableLiveData

/**
 * グローバルステータス管理オブジェクト
 * アプリケーション全体のBluetoothステータスを管理
 */
object GlobalStatus {
    // Bluetoothステータスを監視するLiveData
    val bluetoothStatus  = MutableLiveData<Status>(Status.DEFAULT)
}

/**
 * ステータス列挙型
 * Bluetoothの各種状態を定義
 */
enum class Status{
    DEFAULT,                      // デフォルト状態
    SEARCHING,                    // 検索中
    SEARCH_FINISH,                // 検索完了
    BLUETOOTH_NOT_AVAILABLE,      // Bluetooth利用不可
    BLUETOOTH_CONNECT_OUT,        // Bluetooth接続切断
    BLUETOOTH_CONNECTING,         // Bluetooth接続中
    BLUETOOTH_CONNECT_RESULTED,   // Bluetooth接続成功
    BLUETOOTH_CONNECT_FAILED      // Bluetooth接続失敗
}