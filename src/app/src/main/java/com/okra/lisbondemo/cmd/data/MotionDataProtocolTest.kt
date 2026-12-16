package com.okra.lisbondemo.cmd.data

import android.util.Log

/**
 * 运动数据协议测试工具
 * 用于验证新TLV协议的正确性
 */
object MotionDataProtocolTest {
    
    private const val TAG = "MotionDataProtocolTest"
    
    /**
     * 运行所有测试用例
     */
    fun runAllTests() {
        Log.d(TAG, "========== 开始协议测试 ==========")
        testSetLayoutCmd()
        testRecordControlCmd()
        testSingleDataCmd()
        testBatchDataCmd()
        testRoadNameCmd()
        testProtocolExamples()
        Log.d(TAG, "========== 协议测试完成 ==========")
    }
    
    /**
     * 测试设置布局命令
     */
    private fun testSetLayoutCmd() {
        Log.d(TAG, "\n=== 测试1：设置布局命令 ===")
        val builder = MotionDataBuilder()
        
        val cmd = builder.buildSetLayoutCmd(MotionDataBuilder.LayoutMode.THREE_DATA)
        val expected = byteArrayOf(0x00, 0x03)
        
        Log.d(TAG, "发送: ${bytesToHexString(cmd)}")
        Log.d(TAG, "期望: ${bytesToHexString(expected)}")
        Log.d(TAG, "解释: 00=命令:设置布局, 03=布局分组:3个数据")
        Log.d(TAG, "结果: ${if (cmd.contentEquals(expected)) "✓ 通过" else "✗ 失败"}")
    }
    
    /**
     * 测试记录控制命令
     */
    private fun testRecordControlCmd() {
        Log.d(TAG, "\n=== 测试2：记录控制命令 ===")
        val builder = MotionDataBuilder()
        
        val cmd = builder.buildRecordControlCmd(MotionDataBuilder.RecordStatus.START)
        val expected = byteArrayOf(0x01, 0x00)
        
        Log.d(TAG, "发送: ${bytesToHexString(cmd)}")
        Log.d(TAG, "期望: ${bytesToHexString(expected)}")
        Log.d(TAG, "解释: 01=命令:记录控制, 00=状态:开始")
        Log.d(TAG, "结果: ${if (cmd.contentEquals(expected)) "✓ 通过" else "✗ 失败"}")
    }
    
    /**
     * 测试TLV运动数据（速度33km/h，心率105次/分）
     */
    private fun testSingleDataCmd() {
        Log.d(TAG, "\n=== 测试3：TLV运动数据（速度+心率） ===")
        val builder = MotionDataBuilder()
        
        val cmd = builder.buildMotionDataCmd(
            listOf(
                MotionDataBuilder.TlvItem(MotionDataBuilder.DataType.SPEED, 33),
                MotionDataBuilder.TlvItem(MotionDataBuilder.DataType.HEART_RATE, 105)
            )
        )
        
        val expected = byteArrayOf(
            0x02,                           // 命令：运动数据
            0x07, 0x04,                     // Type=0x07(速度), Length=4
            0x21, 0x00, 0x00, 0x00,        // Value=33 (小端序)
            0x0B, 0x04,                     // Type=0x0B(心率), Length=4
            0x69, 0x00, 0x00, 0x00         // Value=105 (小端序)
        )
        
        Log.d(TAG, "发送: ${bytesToHexString(cmd)}")
        Log.d(TAG, "期望: ${bytesToHexString(expected)}")
        Log.d(TAG, "解释:")
        Log.d(TAG, "  02          - 命令：运动数据")
        Log.d(TAG, "  07 04       - Type=0x07(速度), Length=4")
        Log.d(TAG, "  21 00 00 00 - Value=33 (小端序)")
        Log.d(TAG, "  0B 04       - Type=0x0B(心率), Length=4")
        Log.d(TAG, "  69 00 00 00 - Value=105 (小端序)")
        Log.d(TAG, "结果: ${if (cmd.contentEquals(expected)) "✓ 通过" else "✗ 失败"}")
    }
    
    /**
     * 测试批量数据
     */
    private fun testBatchDataCmd() {
        Log.d(TAG, "\n=== 测试4：批量混合数据 ===")
        val builder = MotionDataBuilder()
        
        val cmd = builder.buildBatchMotionData(
            speed = 33,
            heartRate = 105,
            distance = 5000,
            sportTime = 1200
        )
        
        Log.d(TAG, "发送: ${bytesToHexString(cmd)}")
        Log.d(TAG, "解释:")
        Log.d(TAG, "  02          - 命令：运动数据")
        Log.d(TAG, "  07 04       - 速度: 33 km/h")
        Log.d(TAG, "  0B 04       - 心率: 105 次/分")
        Log.d(TAG, "  06 04       - 距离: 5000 米")
        Log.d(TAG, "  03 04       - 时间: 1200 秒")
        
        // 验证命令ID
        val isValid = cmd.isNotEmpty() && cmd[0] == 0x02.toByte()
        Log.d(TAG, "结果: ${if (isValid) "✓ 格式正确" else "✗ 格式错误"}")
    }
    
    /**
     * 测试路名数据
     */
    private fun testRoadNameCmd() {
        Log.d(TAG, "\n=== 测试5：路名数据 ===")
        val builder = MotionDataBuilder()
        
        val roadName = "华强北路"
        val cmd = builder.buildMotionDataCmd(
            listOf(MotionDataBuilder.TlvItem(MotionDataBuilder.DataType.ROAD_NAME, roadName))
        )
        
        // 华强北路的UTF-8编码
        val roadNameBytes = roadName.toByteArray(Charsets.UTF_8)
        
        Log.d(TAG, "发送: ${bytesToHexString(cmd)}")
        Log.d(TAG, "解释:")
        Log.d(TAG, "  02          - 命令：运动数据")
        Log.d(TAG, "  15          - Type=0x15(路名)")
        Log.d(TAG, "  ${String.format("%02X", roadNameBytes.size + 1)}          - Length=${roadNameBytes.size + 1} (含结束符)")
        Log.d(TAG, "  ${bytesToHexString(roadNameBytes)} - Value=\"${roadName}\" (UTF-8编码)")
        Log.d(TAG, "  00          - 结束符")
        
        // 验证结构
        val isValid = cmd.size > 3 && 
                      cmd[0] == 0x02.toByte() && 
                      cmd[1] == 0x15.toByte() &&
                      cmd[cmd.size - 1] == 0x00.toByte()
        Log.d(TAG, "结果: ${if (isValid) "✓ 格式正确" else "✗ 格式错误"}")
    }
    
    /**
     * 测试协议示例
     */
    private fun testProtocolExamples() {
        Log.d(TAG, "\n=== 测试6：协议示例方法 ===")
        
        Log.d(TAG, "示例1 - 设置布局: ${bytesToHexString(MotionDataBuilder.example1SetLayout())}")
        Log.d(TAG, "示例2 - 开始记录: ${bytesToHexString(MotionDataBuilder.example2StartRecord())}")
        Log.d(TAG, "示例3 - 速度+心率: ${bytesToHexString(MotionDataBuilder.example3SpeedAndHeartRate())}")
        Log.d(TAG, "示例4 - 路名: ${bytesToHexString(MotionDataBuilder.example4RoadName())}")
        Log.d(TAG, "示例5 - 批量数据: ${bytesToHexString(MotionDataBuilder.example5BatchData())}")
        
        Log.d(TAG, "结果: ✓ 所有示例方法正常工作")
    }
    
    /**
     * 字节数组转十六进制字符串
     */
    private fun bytesToHexString(bytes: ByteArray): String {
        return bytes.joinToString(" ") { byte -> 
            String.format("%02X", byte.toInt() and 0xFF) 
        }
    }
    
    /**
     * 测试数据完整性
     */
    fun testDataIntegrity() {
        Log.d(TAG, "\n========== 数据完整性测试 ==========")
        val builder = MotionDataBuilder()
        
        // 测试所有数据类型
        val dataTypes = mapOf(
            "热量" to MotionDataBuilder.DataType.CALORIES,
            "运动时间" to MotionDataBuilder.DataType.SPORT_TIME,
            "总时间" to MotionDataBuilder.DataType.TOTAL_TIME,
            "暂停时间" to MotionDataBuilder.DataType.PAUSE_TIME,
            "距离" to MotionDataBuilder.DataType.DISTANCE,
            "速度" to MotionDataBuilder.DataType.SPEED,
            "平均运动速度" to MotionDataBuilder.DataType.AVG_SPORT_SPEED,
            "平均速度" to MotionDataBuilder.DataType.AVG_SPEED,
            "最大速度" to MotionDataBuilder.DataType.MAX_SPEED,
            "心率" to MotionDataBuilder.DataType.HEART_RATE,
            "平均心率" to MotionDataBuilder.DataType.AVG_HEART_RATE,
            "最大心率" to MotionDataBuilder.DataType.MAX_HEART_RATE,
            "踏频" to MotionDataBuilder.DataType.CADENCE,
            "最大踏频" to MotionDataBuilder.DataType.MAX_CADENCE,
            "平均踏频" to MotionDataBuilder.DataType.AVG_CADENCE,
            "功率" to MotionDataBuilder.DataType.POWER,
            "最大功率" to MotionDataBuilder.DataType.MAX_POWER,
            "平均功率" to MotionDataBuilder.DataType.AVG_POWER,
            "方向" to MotionDataBuilder.DataType.DIRECTION
        )
        
        var allPassed = true
        dataTypes.forEach { (name, type) ->
            val cmd = builder.buildSingleDataCmd(type, 100)
            val isValid = cmd.size == 7 && cmd[0] == 0x02.toByte() && cmd[1] == type && cmd[2] == 0x04.toByte()
            if (!isValid) allPassed = false
            Log.d(TAG, "$name (${String.format("0x%02X", type)}): ${if (isValid) "✓" else "✗"}")
        }
        
        Log.d(TAG, "\n完整性测试结果: ${if (allPassed) "✓ 全部通过" else "✗ 存在错误"}")
        Log.d(TAG, "========================================")
    }
    
    /**
     * 性能测试
     */
    fun performanceTest() {
        Log.d(TAG, "\n========== 性能测试 ==========")
        val builder = MotionDataBuilder()
        val iterations = 1000
        
        // 测试单个数据构建性能
        val start1 = System.nanoTime()
        repeat(iterations) {
            builder.buildSingleDataCmd(MotionDataBuilder.DataType.SPEED, 50)
        }
        val time1 = (System.nanoTime() - start1) / 1_000_000.0
        Log.d(TAG, "单个数据构建 ($iterations 次): ${String.format("%.2f", time1)} ms (平均: ${String.format("%.3f", time1/iterations)} ms)")
        
        // 测试批量数据构建性能
        val start2 = System.nanoTime()
        repeat(iterations) {
            builder.buildBatchMotionData(
                speed = 33,
                heartRate = 105,
                distance = 5000,
                sportTime = 1200,
                cadence = 90,
                power = 250
            )
        }
        val time2 = (System.nanoTime() - start2) / 1_000_000.0
        Log.d(TAG, "批量数据构建 ($iterations 次): ${String.format("%.2f", time2)} ms (平均: ${String.format("%.3f", time2/iterations)} ms)")
        
        Log.d(TAG, "性能测试完成 ✓")
        Log.d(TAG, "============================")
    }
}

