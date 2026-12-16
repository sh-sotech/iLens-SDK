package com.okra.lisbondemo.utils;


import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import com.okra.lisbondemo.utils.DialogUtils;


/**
 * 对话框
 */
public class DialogStyle extends AlertDialog {
    private Context context;
    private int height, width;
    private boolean cancelTouchout;
    private View view;

    private DialogStyle(Builder builder, int resStyle) {
        super(builder.context, resStyle);
        context = builder.context;
        height = builder.height;
        width = builder.width;
        builder.mDialog = this;
        cancelTouchout = builder.outCancel;
        view = builder.view;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(view);

        setCanceledOnTouchOutside(cancelTouchout);

        Window win = getWindow();
        WindowManager.LayoutParams lp = win.getAttributes();
        lp.gravity = Gravity.CENTER;
        lp.height = height;
        lp.width = width;
        win.setAttributes(lp);
    }

    public static final class Builder {

        private Context context;
        private Dialog mDialog;
        private int height = 700, width = 900;
        private boolean outCancel;
        private View view;
        private int resStyle = -1;


        public Builder(Context context) {

            this.context = context;
        }

        public Builder view(int resView) {
            view = LayoutInflater.from(context).inflate(resView, null);
            return this;
        }

        public Builder view(View resView) {
            view = resView;
            return this;
        }

        public Builder style(int resStyle) {
            this.resStyle = resStyle;
            return this;
        }

        public Builder outCancel(boolean val) {
            outCancel = val;
            return this;
        }

        public Builder addViewOnclick(int viewRes, String txt, DialogUtils.OnClickListener listener) {
            if (listener != null) {
                if (!txt.isEmpty())
                    ((TextView) view.findViewById(viewRes)).setText(txt);
                view.findViewById(viewRes).setOnClickListener(view -> {
                    if (listener != null) {
                        listener.onClick(mDialog, viewRes);
                    }
                });

            }
            return this;
        }

        public Builder setViewShow(int viewRes, int isVisible) {
            ((TextView) view.findViewById(viewRes)).setVisibility(isVisible);
            return this;
        }

        public Builder setText(int viewRes, String text) {
            if (!text.isEmpty() && view != null && view.findViewById(viewRes) instanceof TextView) {
                ((TextView) view.findViewById(viewRes)).setText(text);
            }

            return this;
        }

        public Builder setImg(int viewRes, int icon) {
            if (icon != 0 && view != null && view.findViewById(viewRes) instanceof TextView) {
                ((ImageView) view.findViewById(viewRes)).setImageDrawable(context.getResources().getDrawable(icon, null));
            }

            return this;
        }


        public DialogStyle build() {
            return new DialogStyle(this, com.okra.lisbondemo.R.style.CustomDialog);
        }
    }
}