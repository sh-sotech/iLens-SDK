package com.okra.lisbondemo.cmd.data;

public class RideData implements CmdData {
    int value;
    byte type;

    public RideData(int value, byte type) {
        this.value = value;
        this.type = type;
    }

    @Override
    public byte[] wrapCmdData() {
        byte[] byteArray = new byte[5];
        byteArray[0] = type;
        byteArray[1] = (byte) (value & 0xFF);
        byteArray[2] = (byte) ((value >> 8) & 0xFF);
        byteArray[3] = (byte) ((value >> 16) & 0xFF);
        byteArray[4] = (byte) ((value >> 24) & 0xFF);
        return byteArray;
    }
}
