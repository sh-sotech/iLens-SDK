package com.okra.lisbondemo.utils;

import android.content.Context;
import android.widget.Toast;

import com.okra.lisbondemo.App;


/**
 * <pre>
 *     author: Blankj
 *     blog  : http://blankj.com
 *     time  : 2016/09/29
 *     desc  : utils about toast
 * </pre>
 */
public final class ToastUtils {
    private static Toast toast;

    public static void showToast(Context context, String message) {
        if (toast != null) {
            toast.cancel();
        }
        toast = Toast.makeText(context, message, Toast.LENGTH_SHORT);
        toast.show();
    }

    public static void showToast( CharSequence message) {
        if (toast != null) {
            toast.cancel();
        }
        toast = Toast.makeText(App.INSTANCE, message, Toast.LENGTH_SHORT);
        toast.show();
    }



    public static void showToast(Context context, String message, int duration) {
        if (toast != null) {
            toast.cancel(); // 取消当前Toast显示
        }
        toast = Toast.makeText(context, message,duration);
        toast.show();
    }





}