package com.okra.lisbondemo.cmd.data;

import static com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian;

import com.okra.lisbondemo.utils.StringUtils;

import java.nio.ByteBuffer;

public class TextDisplayData implements CmdData {
    private byte type;
    private byte cmd;
    private byte end_flag;
    private short length;
    private byte[] text;

    public TextDisplayData(String text, byte type, byte cmd, byte end_flag) {
        this.type = type;
        this.cmd = cmd;
        this.end_flag = end_flag;
        this.text =  StringUtils.wrapString(StringUtils.getUtf8(text));
        this.length = (short) this.text.length;
    }

    @Override
    public byte[] wrapCmdData() {
        ByteBuffer byteBuffer = ByteBuffer.allocate(text.length + 5);
        byteBuffer.put(type);
        byteBuffer.put(cmd);
        byteBuffer.put(end_flag);
        byteBuffer.put(shortToLittleEndian(length));
        byteBuffer.put(text);
        return byteBuffer.array();
    }
}
