package com.okra.lisbondemo.service;


import android.app.Activity;
import android.app.Notification;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import com.hwangjr.rxbus.RxBus;
import com.okra.lisbondemo.BleConnectLogic;
import com.okra.lisbondemo.ui.scan.ScanActivity;
import com.okra.lisbondemo.utils.ActivityUtils;
import com.okra.lisbondemo.utils.NotiUtils;

import timber.log.Timber;

public class ForegroundService extends Service {

    private static final String TAG = "tagpm";


    public ForegroundService() {
    }



    private void toggleNotificationListenerService() {
        PackageManager pm = getPackageManager();
        pm.setComponentEnabledSetting(new ComponentName(this, ForegroundService.class),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(new ComponentName(this, ForegroundService.class),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
    }


    @Override
    public void onCreate() {
        super.onCreate();
        Timber.e("onCreate");
        RxBus.get().register(this);
        NotiUtils notificationUtils = new NotiUtils(this);
        if (Build.VERSION.SDK_INT >= 26) {
            Notification notification = notificationUtils.getChannelNotification
                    ("Elf Glance", "venice p running").build();
            notification.flags = Notification.FLAG_NO_CLEAR;
            startForeground(1, notification);
        } else {
            Notification notification = notificationUtils.getNotification_25("Elf Glance", "venice p running").build();
            notification.flags = Notification.FLAG_NO_CLEAR;
            startForeground(1, notification);
        }
        registerBro(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Timber.e("onStartCommand");
        if (intent != null) {
            Boolean connectType = intent.getBooleanExtra("one", false);
            Timber.d( "MyNotificationListenerService onStartCommand :" + connectType);
            BleConnectLogic.Companion.getInstance(this).startTime(connectType);
        }
        toggleNotificationListenerService();


        return START_STICKY;
    }




    @Override
    public void onDestroy() {
        super.onDestroy();
        Timber.e("onDestroy");
        RxBus.get().unregister(this);
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public class MyBinder extends Binder {
        public ForegroundService getService() {
            return ForegroundService.this;
        }
    }

    public void registerBro(Context ct) {
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        ct.registerReceiver(receiver, filter);
    }


    private BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {

            switch (intent.getAction()) {
                case BluetoothAdapter.ACTION_STATE_CHANGED:
                    int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
                    if (BluetoothAdapter.STATE_ON == state) {
                       Timber.d( "onReceive: Bluetoothが有効になりました。。");
                    }
                    if (BluetoothAdapter.STATE_OFF == state) {
                       Timber.d( "onReceive: Bluetoothが無効になりました。。。");
                        Activity activity = ActivityUtils.getTopActivity();
                        if (null != activity && activity.getClass().getName().equals(ScanActivity.class.getName())) {
                           Timber.d( "onReceive: Bluetoothが無効になりました。。。startTime true");
                            BleConnectLogic.Companion.getInstance(context).startTime(true);
                        } else {
                           Timber.d( "onReceive: Bluetoothが無効になりました。。。startTime false");
                            BleConnectLogic.Companion.getInstance(context).startTime(false);
                        }

                    }
                    break;
            }
        }

    };
}