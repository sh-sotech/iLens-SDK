package com.okra.lisbondemo.cmd.data

import com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian
import com.okra.lisbondemo.utils.StringUtils
import java.nio.ByteBuffer


class AIMessageData(val type:Byte ,val message: String) : CmdData  {

    val data = StringUtils.wrapString(StringUtils.getUtf8(message))
    val dataLength = shortToLittleEndian(data.size.toShort())

    override fun wrapCmdData(): ByteArray {
        val byteBuffer = ByteBuffer.allocate(data.size+4)
        byteBuffer.put(0x33)
        byteBuffer.put(type)
        byteBuffer.put(dataLength)
        byteBuffer.put(data)
        return byteBuffer.array()
    }
}