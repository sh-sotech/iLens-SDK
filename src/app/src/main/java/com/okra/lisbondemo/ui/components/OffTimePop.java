package com.okra.lisbondemo.ui.components;


import static com.okra.lisbondemo.ui.components.IlensSettingView.TIMES_ARRAY;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;

import com.okra.lisbondemo.R;
import com.okra.lisbondemo.constant.AppConstant;
import com.okra.lisbondemo.utils.SPUtils;


public class OffTimePop extends PopupWindow {
    private OffTimeChangeListener listener;

    public OffTimePop(Context context) {
        super(context);
        init(context);
    }


    private void init(Context context) {
        View v = LayoutInflater.from(context).inflate(R.layout.layout_off_time, null);
        v.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        v.findViewById(R.id.tvTime1).setOnClickListener(view -> {
            onSet(TIMES_ARRAY[0]);
        });
        v.findViewById(R.id.tvTime2).setOnClickListener(view -> {
            onSet(TIMES_ARRAY[1]);
        });
        v.findViewById(R.id.tvTime3).setOnClickListener(view -> {
            onSet(TIMES_ARRAY[2]);
        });
        v.findViewById(R.id.tvTime4).setOnClickListener(view -> {
            onSet(TIMES_ARRAY[3]);
        });
        v.findViewById(R.id.tvTime5).setOnClickListener(view -> {
            onSet(TIMES_ARRAY[4]);
        });
        v.findViewById(R.id.llPop).setOnClickListener(view -> {
            dismiss();
        });
        setContentView(v);
        setOutsideTouchable(true);
        setBackgroundDrawable(null);
    }


    public void onSet(int time) {
        SPUtils.getInstance().put(AppConstant.OFF_TIME_SET, time);
        IlensSettingView.Companion.setDismiss("true");
        if (listener != null) {
            listener.onTimeChange(time);
        }
        destroy();


    }

    public void setOffTimeChangeListener(OffTimeChangeListener listener) {
        this.listener = listener;
    }

    public interface OffTimeChangeListener {
        void onTimeChange(int second);
    }

    public void destroy() {
        if (isShowing()) {
            dismiss();
        }
    }

}
