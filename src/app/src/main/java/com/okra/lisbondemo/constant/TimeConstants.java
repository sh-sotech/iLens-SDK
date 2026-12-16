package com.okra.lisbondemo.constant;

import androidx.annotation.IntDef;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * 時間定数クラス
 * 時間単位の変換に使用される定数を定義
 */
public final class TimeConstants {

    public static final int MSEC = 1;        // ミリ秒単位
    public static final int SEC  = 1000;     // 秒単位（ミリ秒）
    public static final int MIN  = 60000;    // 分単位（ミリ秒）
    public static final int HOUR = 3600000;  // 時間単位（ミリ秒）
    public static final int DAY  = 86400000; // 日単位（ミリ秒）

    /**
     * 時間単位のアノテーション
     * 時間単位の型安全性を保証するために使用
     */
    @IntDef({MSEC, SEC, MIN, HOUR, DAY})
    @Retention(RetentionPolicy.SOURCE)
    public @interface Unit {
    }
}
