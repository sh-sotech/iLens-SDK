package com.okra.lisbondemo.cmd.data;

import static com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian;

import com.okra.lisbondemo.cmd.data.CmdData;import com.okra.lisbondemo.utils.StringUtils;

import java.nio.ByteBuffer;

public class TranslateBean implements CmdData {

    private short length;
    private byte[] text;
    private byte isEnd;
    private byte src;
    private byte target;

    public TranslateBean(byte src,byte target,byte isEnd , String text) {
        this.src = src;
        this.target = target;
        this.isEnd = isEnd;
        this.text =  StringUtils.wrapString(StringUtils.getUtf8(text));
        this.length = (short) this.text.length;
    }


    @Override
    public byte[] wrapCmdData() {
        ByteBuffer byteBuffer = ByteBuffer.allocate(text.length+5);
        byteBuffer.put(src);
        byteBuffer.put(target);
        byteBuffer.put(isEnd);
        byteBuffer.put(shortToLittleEndian(length));
        byteBuffer.put(text);
        return byteBuffer.array();
    }
}
