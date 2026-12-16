package com.okra.lisbondemo.constant;

import androidx.annotation.IntDef;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * メモリ定数クラス
 * メモリサイズの変換に使用される定数を定義
 */
public final class MemoryConstants {

    public static final int BYTE = 1;          // バイト単位
    public static final int KB   = 1024;       // キロバイト単位
    public static final int MB   = 1048576;    // メガバイト単位
    public static final int GB   = 1073741824; // ギガバイト単位

    /**
     * メモリ単位のアノテーション
     * メモリ単位の型安全性を保証するために使用
     */
    @IntDef({BYTE, KB, MB, GB})
    @Retention(RetentionPolicy.SOURCE)
    public @interface Unit {
    }
}
