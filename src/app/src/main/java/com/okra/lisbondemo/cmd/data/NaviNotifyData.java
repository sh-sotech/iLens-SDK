package com.okra.lisbondemo.cmd.data;

import com.okra.lisbondemo.utils.StringUtils;

import java.nio.ByteBuffer;

public class NaviNotifyData implements CmdData {

    byte[] content;
    byte[] speed;
    byte[] miles;
    byte[] r_time;
    byte length;
    byte direction;
    byte lengthRow1;
    byte lengthRow2;
    byte lengthRow3;
    byte lengthRow4;

    public NaviNotifyData(String content, String speed, String miles, String time, byte direction) {

        this.content = StringUtils.wrapString(StringUtils.getUtf8(content));
        this.speed = StringUtils.wrapString(StringUtils.getUtf8(speed));
        this.miles = StringUtils.wrapString(StringUtils.getUtf8(miles));
        this.r_time = StringUtils.wrapString(StringUtils.getUtf8(time));
        this.direction = direction;
        //第一行提示内容F
        this.lengthRow1 = (byte)this.content.length;
        //第二行当前时速
        this.lengthRow2 = (byte) this.speed.length;
        //第三行剩余里程
        this.lengthRow3 = (byte) this.miles.length;
        //第四行剩余时间
        this.lengthRow4 = (byte) this.r_time.length;
        this.length = (byte) (lengthRow1 + lengthRow2 + lengthRow3 + lengthRow4);


    }



    @Override
    public byte[] wrapCmdData() {
        ByteBuffer byteBuffer = ByteBuffer.allocate(length+5);
        byteBuffer.put(length);
        byteBuffer.put(direction);
        byte lr1 =  lengthRow1;
        byteBuffer.put(lr1);
        byte lr2 =  lengthRow2;
        byteBuffer.put(lr2);
        byte lr3 =  lengthRow3;
        byteBuffer.put(lr3);
        byteBuffer.put(content);
        byteBuffer.put(speed);
        byteBuffer.put(miles);
        byteBuffer.put(r_time);
        return byteBuffer.array();
    }
}
