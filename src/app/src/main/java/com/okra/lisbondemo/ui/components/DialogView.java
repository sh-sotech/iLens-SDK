package com.okra.lisbondemo.ui.components;

import android.app.Dialog;
import android.content.Context;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
public class DialogView extends Dialog {
    public DialogView(@NonNull Context context) {
        super(context);
    }

    public DialogView(@NonNull Context context, int themeResId) {
        super(context, themeResId);
    }

    protected DialogView(@NonNull Context context, boolean cancelable, @Nullable OnCancelListener cancelListener) {
        super(context, cancelable, cancelListener);
    }

    protected DialogView(@NonNull Context context, int layout, int themeResId, int gravity) {
        super(context, themeResId);
        setContentView(layout);
        Window mWindow = getWindow();
        WindowManager.LayoutParams params = mWindow.getAttributes();
        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.WRAP_CONTENT;
        params.gravity = gravity;
        mWindow.setAttributes(params);
    }
}
