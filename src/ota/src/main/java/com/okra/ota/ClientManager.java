package com.okra.ota;

import com.inuker.bluetooth.library.BluetoothClient;

public class ClientManager {
    private static BluetoothClient mClient;
    public static BluetoothClient getClient() {
        if (mClient == null) {
            synchronized (ClientManager.class) {
                if (mClient == null) {
                    mClient = new BluetoothClient(OtaApp.Companion.getINSTANCE());
                }
            }
        }
        return mClient;
    }
}
