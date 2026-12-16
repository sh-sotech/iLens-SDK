package com.okra.lisbondemo.utils

/**
 * バイト配列に指定のサブ配列が含まれているかチェック
 * @param subArray 検索するサブ配列
 * @return 含まれている場合true
 */
fun ByteArray.contains(subArray: ByteArray): Boolean {
    if (subArray.isEmpty()) return false
    for (i in 0..size - subArray.size) {
        if (this.sliceArray(i until i + subArray.size).contentEquals(subArray)) {
            return true
        }
    }
    return false
}

/**
 * 符号付きバイトを符号なし整数に変換
 * @return 符号なし整数値
 */
fun Byte.convertSignedByteToUnsignedInt(): Int {
    return this.toInt() and 0xFF
}
