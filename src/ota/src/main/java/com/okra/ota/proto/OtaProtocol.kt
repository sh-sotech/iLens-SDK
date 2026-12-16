package com.okra.ota.proto

import java.io.File
import java.io.FileInputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

object OtaProtocol {
    fun buildInfoHeader(file: File): ByteArray {
        val size = file.length().toInt()
        val md5 = md5OfFile(file)
        val buf = ByteBuffer.allocate(1 + 4 + 32)
        buf.put(0x01)
        buf.put(intToLE(size))
        buf.put(md5.toByteArray())
        return buf.array()
    }

    private fun intToLE(v: Int): ByteArray {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()
    }

    fun md5OfFile(file: File): String {
        val md = MessageDigest.getInstance("MD5")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = fis.read(buffer)
                if (read <= 0) break
                md.update(buffer, 0, read)
            }
        }
        val digest = md.digest()
        val bi = BigInteger(1, digest)
        return String.format("%032x", bi)
    }
}
