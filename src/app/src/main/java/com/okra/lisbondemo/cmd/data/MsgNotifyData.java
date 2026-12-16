package com.okra.lisbondemo.cmd.data;

import static com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian;
import static com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian;

import com.okra.lisbondemo.utils.StringUtils;

import java.nio.ByteBuffer;

public class MsgNotifyData implements CmdData {

    private int    type;
    private int    length;
    private byte[] name;
    private byte   nameLength;
    private byte   titleLength;
    private int    contentLength;
    private int    timeLength;
    private String time;
    private byte[] title;

    private byte[] content;

    private boolean isMulti = false;


    public MsgNotifyData(int type, String name, String title, String content, String time) {
        if (content.length() > 128) {
            content = content.substring(0, 128) + "...";
        }
        if (title.length() > 30) {
            title = title.substring(0, 30) + "...";
        }
        this.type = type;
        this.title = wrapString(StringUtils.getUtf8(title));
        this.content = wrapString(StringUtils.getUtf8(content));
        this.name = wrapString(StringUtils.getUtf8(name));
        this.titleLength = (byte) this.title.length;
        this.contentLength = (int) this.content.length;
        this.nameLength = (byte) this.name.length;
        this.timeLength = wrapString(StringUtils.getUtf8(time)).length;
        this.length = (int) (nameLength + titleLength + contentLength + timeLength);

        this.time = time;
    }

    private byte[] wrapString(byte[] origin) {
        ByteBuffer byteBuffer = ByteBuffer.allocate(origin.length + 1);
        byteBuffer.put(origin);
        byteBuffer.put((byte) 0x00);
        return byteBuffer.array();
    }

    @Override
    public byte[] wrapCmdData() {
        ByteBuffer byteBuffer = ByteBuffer.allocate(length + 8);
        byteBuffer.put((byte) type);
        byteBuffer.put(shortToLittleEndian((short) length) );
        byteBuffer.put(nameLength);
        byteBuffer.put(titleLength);

        byteBuffer.put((byte) timeLength);
        byteBuffer.put(shortToLittleEndian((short) contentLength) );
        byteBuffer.put(name);
        byteBuffer.put(title);
        byteBuffer.put(wrapString(StringUtils.getUtf8(time)));
        byteBuffer.put(content);
        return byteBuffer.array();
    }

    public byte[][] wrapMultiData() {

        ByteBuffer byteBuffer = ByteBuffer.allocate(length);
        byte[] data = byteBuffer.put(name)
                .put(title)
                .put(wrapString(StringUtils.getUtf8(time)))
                .put(content).array();
        byte[][] temp = splitByteArray(data, 105);
        byte[][] cmd = new byte[temp.length][];
        for (int i = 0; i < temp.length; i++) {
            ByteBuffer buffer;
            if (i == 0) {
                buffer = ByteBuffer.allocate(temp[i].length + 10);
                buffer.put((byte) temp.length)
                        .put((byte)( data.length+6))
                        .put((byte) (i+1))
                        .put((byte) (temp[i].length+6))
                        .put((byte) data.length)
                        .put((byte) type)
                        .put(nameLength)
                        .put(titleLength)
                        .put((byte) timeLength)
                        .put((byte) contentLength)
                        .put(temp[i]);
                cmd[i] = buffer.array();

            } else {
                buffer = ByteBuffer.allocate(temp[i].length + 4);
                buffer.put((byte) temp.length)
                        .put((byte) ( data.length+6))
                        .put((byte) (i+1))
                        .put((byte) temp[i].length)
                        .put(temp[i]);
                cmd[i] = buffer.array();
            }
        }
        return cmd;
    }


    public static byte[][] splitByteArray(byte[] originalArray, int maxChunkSize) {
        int totalLength = originalArray.length;
        int chunkCount = (totalLength + maxChunkSize - 1) / maxChunkSize;

        byte[][] byteArrayArray = new byte[chunkCount][];

        for (int i = 0; i < chunkCount; i++) {
            int start = i * maxChunkSize;
            int end = Math.min(start + maxChunkSize, totalLength);
            int chunkLength = end - start;
            byteArrayArray[i] = new byte[chunkLength];
            System.arraycopy(originalArray, start, byteArrayArray[i], 0, chunkLength);
        }

        return byteArrayArray;
    }

    public boolean isMulti() {
        return isMulti;
    }

    public void setMulti(boolean multi) {
        isMulti = multi;
    }
}
