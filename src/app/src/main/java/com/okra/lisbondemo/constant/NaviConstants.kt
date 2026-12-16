package com.okra.lisbondemo.constant

/**
 * ナビゲーション定数オブジェクト
 * ナビゲーション機能で使用される各種コマンドタイプを定義
 */
object NaviConstants {

    const val TYPE_NAVI_START = 0x15.toByte()        // ナビゲーション開始コマンド
    const val TYPE_NAVI_END = 0x16.toByte()          // ナビゲーション終了コマンド
    const val TYPE_NAVI_MAP = 0x17.toByte()          // ナビゲーションマップコマンド
    const val TYPE_NAVI_OFF_ROUTE = 0x18.toByte()    // ルート逸脱コマンド
    const val TYPE_NAVI_CURRENT_ROAD = 0x19.toByte() // 現在道路情報コマンド

}