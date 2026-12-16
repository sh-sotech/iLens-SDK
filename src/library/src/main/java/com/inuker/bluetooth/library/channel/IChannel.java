package com.inuker.bluetooth.library.channel;

/**
 * Created by dingjikerbo on 17/4/19.
 */

public interface IChannel {

	/**
	 * 下位層データ書き込み
	 */
	void write(final byte[] bytes, ChannelCallback callback);

	/**
	 * 下位層データ読み取り通知
	 */
	void onRead(final byte[] bytes);

	/**
	 * 上位層データ受信通知
	 */
	void onRecv(byte[] bytes);

	/**
	 * 上位層データ送信
	 */
	void send(byte[] value, ChannelCallback callback);
}
