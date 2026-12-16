package com.okra.lisbondemo.cmd.data


import com.okra.lisbondemo.ui.components.LrcEntry
import com.okra.lisbondemo.utils.HexUtil.shortToLittleEndian
import com.okra.lisbondemo.utils.StringUtils
import java.nio.ByteBuffer

class LyricData(val time:Short, val currentLrc: List<LrcEntry>):CmdData{

    private val line1 = StringUtils.wrapString(StringUtils.getUtf8(currentLrc[0].text?:""))
    private val line2 = StringUtils.wrapString(StringUtils.getUtf8(currentLrc[1].text?:""))
    private val line3 = StringUtils.wrapString(StringUtils.getUtf8(currentLrc[2].text?:""))
    private val length1 = line1.size.toByte()
    private val length2 = line2.size.toByte()
    private val length3 = line3.size.toByte()

    override fun wrapCmdData(): ByteArray {
        val buffer = ByteBuffer.allocate(length1 + length2+length3 +6)
        buffer.put(0x03)
        buffer.put(shortToLittleEndian(time))
        buffer.put(length1)
        buffer.put(length2)
        buffer.put(length3)
        buffer.put(line1)
        buffer.put(line2)
        buffer.put(line3)
        return buffer.array()
    }

}
