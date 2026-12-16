package com.okra.lisbondemo.cmd.data

import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 运动数据构建器（TLV格式）
 * 根据 Lens BLE Protocol 4.3 运动数据新协议实现
 */
class MotionDataBuilder {

    /**
     * 命令ID定义
     */
    object CommandId {
        const val SET_LAYOUT: Byte = 0x00          // 设置数据排版
        const val RECORD_CONTROL: Byte = 0x01      // 记录控制
        const val MOTION_DATA: Byte = 0x02         // 运动数据（TLV格式）
    }

    /**
     * 布局模式定义
     */
    object LayoutMode {
        const val ONE_DATA: Byte = 0x01           // 1个数据
        const val TWO_DATA: Byte = 0x02           // 2个数据
        const val THREE_DATA: Byte = 0x03         // 3个数据
        const val FIVE_DATA: Byte = 0x05          // 5个数据（经典码表布局）
    }

    /**
     * 记录状态定义
     */
    object RecordStatus {
        const val START: Byte = 0x00              // 记录开始
        const val PAUSE: Byte = 0x01              // 记录暂停
        const val END: Byte = 0x02                // 记录结束
    }

    /**
     * TLV数据类型定义
     */
    object DataType {
        const val CALORIES: Byte = 0x02           // 热量消耗（kcal）
        const val SPORT_TIME: Byte = 0x03         // 运动时间（秒）
        const val TOTAL_TIME: Byte = 0x04         // 总时间（秒）
        const val PAUSE_TIME: Byte = 0x05         // 暂停时间（秒）
        const val DISTANCE: Byte = 0x06           // 运动距离（米）
        const val SPEED: Byte = 0x07              // 速度（km/h）
        const val AVG_SPORT_SPEED: Byte = 0x08    // 平均运动速度（km/h）
        const val AVG_SPEED: Byte = 0x09          // 平均速度（km/h）
        const val MAX_SPEED: Byte = 0x0A          // 最大速度（km/h）
        const val HEART_RATE: Byte = 0x0B         // 实时心率（次/分）
        const val AVG_HEART_RATE: Byte = 0x0C     // 平均心率（次/分）
        const val MAX_HEART_RATE: Byte = 0x0D     // 最大心率（次/分）
        const val CADENCE: Byte = 0x0E            // 当前踏频（次/分）
        const val MAX_CADENCE: Byte = 0x0F        // 最大踏频（次/分）
        const val AVG_CADENCE: Byte = 0x10        // 平均踏频（次/分）
        const val POWER: Byte = 0x11              // 当前功率（watts）
        const val MAX_POWER: Byte = 0x12          // 最大功率（watts）
        const val AVG_POWER: Byte = 0x13          // 平均功率（watts）
        const val DIRECTION: Byte = 0x14          // 当前方向（0-7）
        const val ROAD_NAME: Byte = 0x15          // 当前路名（UTF-8字符串）
    }

    /**
     * 方向定义
     */
    object Direction {
        const val EAST: Int = 0           // 东
        const val SOUTH: Int = 1          // 南
        const val WEST: Int = 2           // 西
        const val NORTH: Int = 3          // 北
        const val NORTH_EAST: Int = 4     // 东北
        const val SOUTH_EAST: Int = 5     // 东南
        const val SOUTH_WEST: Int = 6     // 西南
        const val NORTH_WEST: Int = 7     // 西北
    }

    /**
     * 创建设置布局命令
     * @param groups 布局分组（1/2/3/5）
     * @return 命令字节数组
     */
    fun buildSetLayoutCmd(groups: Byte): ByteArray {
        return byteArrayOf(CommandId.SET_LAYOUT, groups)
    }

    /**
     * 创建记录控制命令
     * @param status 记录状态（开始/暂停/结束）
     * @return 命令字节数组
     */
    fun buildRecordControlCmd(status: Byte): ByteArray {
        return byteArrayOf(CommandId.RECORD_CONTROL, status)
    }

    /**
     * TLV数据项
     */
    data class TlvItem(
        val type: Byte,
        val value: Any  // 可以是Int或String
    )

    /**
     * 创建运动数据命令（TLV格式）
     * @param items TLV数据项列表
     * @return 命令字节数组
     */
    fun buildMotionDataCmd(items: List<TlvItem>): ByteArray {
        // 计算总长度
        var totalLength = 1 // 命令ID

        for (item in items) {
            totalLength += 2 // Type + Length
            when (item.value) {
                is Int -> totalLength += 4 // UINT32 固定4字节
                is String -> {
                    val strBytes = item.value.toByteArray(Charsets.UTF_8)
                    totalLength += strBytes.size + 1 // UTF-8字符串 + 结束符0
                }
            }
        }

        // 构建数据包
        val buffer = ByteBuffer.allocate(totalLength).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            put(CommandId.MOTION_DATA)

            // 添加每个TLV项
            for (item in items) {
                put(item.type) // Type

                when (item.value) {
                    is Int -> {
                        put(4.toByte()) // Length = 4
                        putInt(item.value) // Value (小端序)
                    }
                    is String -> {
                        val strBytes = item.value.toByteArray(Charsets.UTF_8)
                        put((strBytes.size + 1).toByte()) // Length (包含结束符)
                        put(strBytes) // Value
                        put(0.toByte()) // 结束符0
                    }
                }
            }
        }

        val hex = buffer.array().joinToString(" ") { "%02X".format(it) }
        Log.d("iLensDemo", "buildMotionDataCmd: buffer=$hex")
        return buffer.array()
    }

    /**
     * 创建运动数据命令（TLV格式）
     * @param items TLV数据项列表
     * @return 命令字节数组
     */
    fun buildMotionSingleDataCmd(items: List<TlvItem>): ByteArray {
        // 计算总长度
        var totalLength = 1 // 命令ID
        for (item in items) {
            //totalLength += 1 // ← 修复：加上 item.type 的 1 字节
            when (item.value) {
                is Int -> totalLength += 4
                is String -> {
                    val strBytes = item.value.toByteArray(Charsets.UTF_8)
                    totalLength += strBytes.size + 1
                }
            }
        }
        Log.d("iLensDemo", "buildMotionSingleDataCmd: totalLength=$totalLength")

        val buffer = ByteBuffer.allocate(totalLength).apply {
            order(ByteOrder.LITTLE_ENDIAN)
            for (item in items) {
                put(item.type)
                when (item.value) {
                    is Int -> putInt(item.value)
                    is String -> {
                        val strBytes = item.value.toByteArray(Charsets.UTF_8)
                        put(strBytes)
                        put(0.toByte())
                    }
                }
            }
        }

        val hex = buffer.array().joinToString(" ") { "%02X".format(it) }
        Log.d("iLensDemo", "buildMotionSingleDataCmd: buffer=$hex")
        return buffer.array()
    }

    /**
     * 创建单个UINT32数据的快捷方法
     */
    fun buildSingleDataCmd(type: Byte, value: Int): ByteArray {
        return buildMotionDataCmd(listOf(TlvItem(type, value)))
    }

    /**
     * 创建批量运动数据命令（示例：速度+心率+距离+时间）
     */
    fun buildBatchMotionData(
        speed: Int? = null,
        heartRate: Int? = null,
        distance: Int? = null,
        sportTime: Int? = null,
        cadence: Int? = null,
        power: Int? = null,
        roadName: String? = null
    ): ByteArray {
        val items = mutableListOf<TlvItem>()

        speed?.let { items.add(TlvItem(DataType.SPEED, it)) }
        heartRate?.let { items.add(TlvItem(DataType.HEART_RATE, it)) }
        distance?.let { items.add(TlvItem(DataType.DISTANCE, it)) }
        sportTime?.let { items.add(TlvItem(DataType.SPORT_TIME, it)) }
        cadence?.let { items.add(TlvItem(DataType.CADENCE, it)) }
        power?.let { items.add(TlvItem(DataType.POWER, it)) }
        roadName?.let { 
            if (it.isNotEmpty()) {
                items.add(TlvItem(DataType.ROAD_NAME, it))
            }
        }

        return buildMotionDataCmd(items)
    }

    companion object {
        /**
         * 协议示例方法 - 用于测试和演示
         */

        /**
         * 示例1: 设置布局（3个数据）
         */
        fun example1SetLayout(): ByteArray {
            return MotionDataBuilder().buildSetLayoutCmd(LayoutMode.THREE_DATA)
        }

        /**
         * 示例2: 开始记录
         */
        fun example2StartRecord(): ByteArray {
            return MotionDataBuilder().buildRecordControlCmd(RecordStatus.START)
        }

        /**
         * 示例3: 发送TLV运动数据（速度33km/h，心率105次/分）
         */
        fun example3SpeedAndHeartRate(): ByteArray {
            val builder = MotionDataBuilder()
            return builder.buildMotionDataCmd(
                listOf(
                    TlvItem(DataType.SPEED, 33),
                    TlvItem(DataType.HEART_RATE, 105)
                )
            )
        }

        /**
         * 示例4: 发送路名数据
         */
        fun example4RoadName(): ByteArray {
            val builder = MotionDataBuilder()
            return builder.buildMotionDataCmd(
                listOf(
                    TlvItem(DataType.ROAD_NAME, "华强北路")
                )
            )
        }

        /**
         * 示例5: 批量发送混合数据
         */
        fun example5BatchData(): ByteArray {
            val builder = MotionDataBuilder()
            return builder.buildBatchMotionData(
                speed = 33,
                heartRate = 105,
                distance = 5000,
                sportTime = 1200
            )
        }
    }
}

