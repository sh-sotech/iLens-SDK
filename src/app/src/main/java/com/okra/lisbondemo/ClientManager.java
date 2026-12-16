package com.okra.lisbondemo;

import com.inuker.bluetooth.library.BluetoothClient;

/**
 * Bluetoothクライアント管理クラス
 * シングルトンパターンでBluetoothClientインスタンスを管理
 * Created by dingjikerbo on 2016/8/27.
 */
public class ClientManager {

    // Bluetoothクライアントのシングルトンインスタンス
    private static BluetoothClient mClient;

    /**
     * Bluetoothクライアントインスタンスを取得
     * ダブルチェックロッキングパターンでスレッドセーフなシングルトンを実装
     * @return BluetoothClientインスタンス
     */
    public static BluetoothClient getClient() {
        if (mClient == null) {
            synchronized (ClientManager.class) {
                if (mClient == null) {
                    // アプリケーションコンテキストを使用してBluetoothClientを初期化
                    mClient = new BluetoothClient(App.INSTANCE);
                }
            }
        }
        return mClient;
    }
}
