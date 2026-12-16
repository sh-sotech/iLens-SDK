package com.inuker.bluetooth.library.channel;

/**
 * Created by dingjikerbo on 17/4/14.
 */

public enum ChannelState {

	IDLE,

	/**
	 * 準備完了
	 */
	READY,

	/**
	 * フレームack送信待ち
	 */
	WAIT_START_ACK,

	/**
	 * データフレーム送信中
	 */
	WRITING,

	/**
	 * パケットロス同期段階
	 */
	SYNC,

	/**
	 * 同期
	 */
	SYNC_ACK,

	/**
	 * 同期段階でACKを送信、相手側の返信パケット待ち
	 */
	SYNC_WAIT_PACKET,

	/**
	 * 受信側
	 */
	READING,
}
