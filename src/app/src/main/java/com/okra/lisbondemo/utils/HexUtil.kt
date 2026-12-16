package com.okra.lisbondemo.utils

import com.inuker.bluetooth.library.utils.BluetoothLog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.LinkedList
import java.util.Queue

/**
 * 16進数ユーティリティオブジェクト
 * バイト配列と数値の変換、エンディアン変換などを提供
 */
object HexUtil {
    /**
     * 整数をバイト配列に変換（ビッグエンディアン）
     * @param n 変換する整数
     * @return バイト配列
     */
    @JvmStatic
    fun getBytes(n: Int): ByteArray {
        val b = ByteArray(4)
        b[3] = (n and 0xff).toByte()
        b[2] = (n shr 8 and 0xff).toByte()
        b[1] = (n shr 16 and 0xff).toByte()
        b[0] = (n shr 24 and 0xff).toByte()
        return b
    }

    /**
     * 整数をバイト配列に変換（エンディアン指定可能）
     * @param n 変換する整数
     * @param asc true=ビッグエンディアン、false=リトルエンディアン
     * @return バイト配列
     */
    @JvmStatic
    fun getBytes(n: Int, asc: Boolean): ByteArray {
        var s = n
        val buf = ByteArray(4)
        if (asc) {
            // ビッグエンディアン（高位バイトが先頭）
            for (i in buf.indices.reversed()) {
                buf[i] = (s and 0xFF).toByte()
                s = s shr 8
            }
        } else {
            // リトルエンディアン（低位バイトが先頭）
            for (i in buf.indices) {
                buf[i] = (s and 0xFF).toByte()
                s = s shr 8
            }
        }
        return buf
    }

    /**
     * ショート値をバイト配列に変換（2バイト）
     * @param s 変換するショート値
     * @param asc true=ビッグエンディアン、false=リトルエンディアン
     * @return バイト配列
     */
    @JvmStatic
    fun getBytes(s: Short, asc: Boolean): ByteArray {
        var s = s
        val buf = ByteArray(2)
        if (asc) for (i in buf.indices.reversed()) {
            buf[i] = (s.toInt() and 0x00ff).toByte()
            s = (s.toInt() shr 8).toShort()
        } else for (i in buf.indices) {
            buf[i] = (s.toInt() and 0x00ff).toByte()
            s = (s.toInt() shr 8).toShort()
        }
        return buf
    }

    /**
     * バイト配列をショート値に変換
     * @param buf バイト配列
     * @param asc エンディアン指定
     * @return ショート値
     */
    @JvmStatic
    fun getShort(buf: ByteArray?, asc: Boolean): Short {
        requireNotNull(buf) { "byte array is null!" }
        require(buf.size <= 2) { "byte array size > 2 !" }
        var r: Short = 0
        if (asc) for (i in buf.indices.reversed()) {
            r = (r.toInt() shl 8).toShort()
            r = (r.toInt() or (buf[i].toInt() and 0x00ff)).toShort()
        } else for (i in buf.indices) {
            r = (r.toInt() shl 8).toShort()
            r = (r.toInt() or (buf[i].toInt() and 0x00ff)).toShort()
        }
        return r
    }

    /**
     * バイト配列をショート値に変換（ビッグエンディアン）
     * @param b バイト配列
     * @return ショート値
     */
    @JvmStatic
    fun byte2short(b: ByteArray): Short {
        var l: Short = 0
        for (i in 0..1) {
            l = (l.toInt() shl 8).toShort() // 左シフト演算
            l = (l.toInt() or (b[i].toInt() and 0xff)).toShort() // OR演算
        }
        return l
    }

    /**
     * バイト配列を指定サイズに分割
     * @param data 分割するデータ
     * @param count 分割サイズ
     * @return 分割されたバイト配列のキュー
     */
    @JvmStatic
    fun splitByte(data: ByteArray, count: Int): Queue<ByteArray> {
        if (count > 20) {
            BluetoothLog.w("注意: 分割サイズが20を超えています！MTUが23以上であることを確認してください！")
        }
        val byteQueue: Queue<ByteArray> = LinkedList()
        val pkgCount: Int
        pkgCount = if (data.size % count == 0) {
            data.size / count
        } else {
            Math.round((data.size / count + 1).toFloat())
        }
        if (pkgCount > 0) {
            for (i in 0 until pkgCount) {
                var dataPkg: ByteArray
                var j: Int
                if (pkgCount == 1 || i == pkgCount - 1) {
                    j = if (data.size % count == 0) count else data.size % count
                    System.arraycopy(data, i * count, ByteArray(j).also { dataPkg = it }, 0, j)
                } else {
                    System.arraycopy(
                        data,
                        i * count,
                        ByteArray(count).also { dataPkg = it },
                        0,
                        count
                    )
                }
                byteQueue.offer(dataPkg)
            }
        }
        return byteQueue
    }

    /**
     * ショート値をリトルエンディアンバイト配列に変換
     * @param value ショート値
     * @return リトルエンディアンバイト配列
     */
    @JvmStatic
    fun shortToLittleEndian(value: Short): ByteArray {
        val result = ByteArray(2)
        result[0] = (value.toInt() and 0xFF).toByte() // 最下位バイト
        result[1] = (value.toInt() shr 8 and 0xFF).toByte() // 次下位バイト
        return result
    }

    /**
     * 整数をリトルエンディアンバイト配列に変換
     * @param value 整数値
     * @return リトルエンディアンバイト配列
     */
    @JvmStatic
    fun intToLittleEndian(value: Int): ByteArray {
        val result = ByteArray(4)
        result[0] = (value and 0xFF).toByte() // 最下位バイト
        result[1] = (value shr 8 and 0xFF).toByte() // 次下位バイト
        result[2] = (value shr 16 and 0xFF).toByte() // 次上位バイト
        result[3] = (value shr 24 and 0xFF).toByte() // 最上位バイト
        return result
    }

    /**
     * ビッグエンディアンをリトルエンディアンに変換
     * @param bigEndianBytes ビッグエンディアンバイト配列
     * @return リトルエンディアンバイト配列
     */
    fun toLittleEndian(bigEndianBytes: ByteArray): ByteArray {
        val length = bigEndianBytes.size
        val littleEndianBytes = ByteArray(length)
        for (i in 0 until length) {
            littleEndianBytes[i] = bigEndianBytes[length - i - 1]
        }
        return littleEndianBytes
    }

    /**
     * バイト配列から指定位置のショート値を抽出
     * @param byteArray バイト配列
     * @param startIndex 開始インデックス
     * @return ショート値
     */
    fun extractShortFromByteArray(byteArray: ByteArray, startIndex: Int): Short {
        val buffer = ByteBuffer.wrap(byteArray, startIndex, 2)
        buffer.order(ByteOrder.LITTLE_ENDIAN) // リトルエンディアンに設定
        return buffer.short
    }
}