package com.okra.lisbondemo.cmd.data;


import com.okra.lisbondemo.utils.HexUtil;
import com.okra.lisbondemo.utils.MD5Utils;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import timber.log.Timber;

public class OTADCmdData implements CmdData {


    public int size;
    public String md5;


    public OTADCmdData(String filePath) {
        File file = new File(filePath);
        size = (int) file.length();
        md5 = MD5Utils.calculateMD5(file);
        Timber.d("OTADCmdData filePath:" + filePath + "  md5: $md5");
    }

    @Override
    public byte[] wrapCmdData() {
        ByteBuffer byteBuffer = ByteBuffer.allocate(37);
        byteBuffer.put((byte) 0x01);
        byteBuffer.put(HexUtil.intToLittleEndian(size));
        byteBuffer.put( ByteBuffer.wrap(md5.getBytes()).order(ByteOrder.LITTLE_ENDIAN).array());
        return byteBuffer.array();
    }
}
