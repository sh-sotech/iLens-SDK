package com.okra.lisbondemo.ui.fitness

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.okra.lisbondemo.BleManamger
import com.okra.lisbondemo.R
import com.okra.lisbondemo.cmd.data.MotionDataBuilder
import com.okra.lisbondemo.databinding.ActivityMotionDataBinding
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import timber.log.Timber
import java.util.Random

/**
 * 运动数据Activity（新TLV协议）
 * 演示如何使用新的TLV格式运动数据协议
 */
class MotionDataActivity : AppCompatActivity() {

    private val mBinding by lazy { ActivityMotionDataBinding.inflate(layoutInflater) }
    private var bleManager: BleManamger? = null
    private val mMac = IlensUtils.getMac()
    private val motionBuilder = MotionDataBuilder()
    
    // 运动数据状态
    private var isRecording = false
    private var isPaused = false
    private var currentLayout = MotionDataBuilder.LayoutMode.THREE_DATA
    
    // 模拟数据（用于自动更新模式）
    private var simulatedCalories = 0
    private var simulatedSportTime = 0
    private var simulatedTotalTime = 0
    private var simulatedPauseTime = 0
    private var simulatedDistance = 0
    private var simulatedSpeed = 0
    private var simulatedAvgSportSpeed = 0
    private var simulatedAvgSpeed = 0
    private var simulatedMaxSpeed = 0
    private var simulatedHeartRate = 0
    private var simulatedAvgHeartRate = 0
    private var simulatedMaxHeartRate = 0
    private var simulatedCadence = 0
    private var simulatedMaxCadence = 0
    private var simulatedAvgCadence = 0
    private var simulatedPower = 0
    private var simulatedMaxPower = 0
    private var simulatedAvgPower = 0
    private var simulatedDirection = 0
    
    private val random = Random()
    private val handler = Handler(Looper.getMainLooper())
    private var dataUpdateRunnable: Runnable? = null
    
    // 动态Spinner列表
    private val dataSpinners = mutableListOf<Spinner>()
    
    // 数据类型选项（只包含有对应图标的数据）
    private val dataTypeOptions = listOf(
        DataTypeOption("运动时间 (s)", MotionDataBuilder.DataType.SPORT_TIME),
        DataTypeOption("运动距离 (m)", MotionDataBuilder.DataType.DISTANCE),
        DataTypeOption("速度 (km/h)", MotionDataBuilder.DataType.SPEED),
        DataTypeOption("最大速度 (km/h)", MotionDataBuilder.DataType.MAX_SPEED),
        DataTypeOption("实时心率 (bpm)", MotionDataBuilder.DataType.HEART_RATE),
        DataTypeOption("最大心率 (bpm)", MotionDataBuilder.DataType.MAX_HEART_RATE),
        DataTypeOption("当前踏频 (rpm)", MotionDataBuilder.DataType.CADENCE),
        DataTypeOption("最大踏频 (rpm)", MotionDataBuilder.DataType.MAX_CADENCE),
        DataTypeOption("当前功率 (w)", MotionDataBuilder.DataType.POWER),
        DataTypeOption("最大功率 (w)", MotionDataBuilder.DataType.MAX_POWER)
    )
    
    // 数据类型选项数据类
    data class DataTypeOption(val name: String, val type: Byte)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(mBinding.root)
        
        bleManager = BleManamger(mMac)
        initViews()
        
        // 初始化默认布局
        createDataSpinners(5)
    }

    private fun initViews() {
        mBinding.apply {
            // 发送布局设置
            btnSendLayout.clickWithTrigger {
                sendLayout()
            }

            // 发送选中的组合数据
            btnSendSelectedData.clickWithTrigger {
                //sendSelectedData()
                sendSelectedDataSingle()
            }

            // 记录控制按钮
            btnStartRecord.clickWithTrigger {
                startRecord()
            }
            
            btnPauseRecord.clickWithTrigger {
                pauseRecord()
            }
            
            btnStopRecord.clickWithTrigger {
                stopRecord()
            }

            // 自动更新开关
            switchAutoUpdate.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    startAutoUpdate()
                } else {
                    stopAutoUpdate()
                }
            }
        }
    }

    /**
     * 开始记录
     */
    private fun startRecord() {
        //val cmd = motionBuilder.buildRecordControlCmd(MotionDataBuilder.RecordStatus.START)
        //bleManager?.sendMotionData(cmd)
        isRecording = true
        isPaused = false
        updateUI("记录开始")
        Timber.d("记录开始")
    }

    /**
     * 暂停记录
     */
    private fun pauseRecord() {
        //val cmd = motionBuilder.buildRecordControlCmd(MotionDataBuilder.RecordStatus.PAUSE)
        //bleManager?.sendMotionData(cmd)
        isPaused = true
        updateUI("记录暂停")
        Timber.d("记录暂停")
    }

    /**
     * 停止记录
     */
    private fun stopRecord() {
        //val cmd = motionBuilder.buildRecordControlCmd(MotionDataBuilder.RecordStatus.END)
        //bleManager?.sendMotionData(cmd)
        isRecording = false
        isPaused = false
        stopAutoUpdate()
        mBinding.switchAutoUpdate.isChecked = false
        updateUI("记录结束")
        Timber.d("记录结束")
    }

    /**
     * 设置布局
     */
    private fun sendLayout() {
        if (dataSpinners.isEmpty()) {
            updateUI("请先设置布局模式")
            mBinding.switchAutoUpdate.isChecked = false
            return
        }
        // 构建并发送布局命令
        val layoutCmd = buildLayoutCmdFromSpinners()
        bleManager?.sendMotionData(layoutCmd)
    }

    /**
     * 构建布局命令（根据选中的数据类型）
     * 格式：00 + type1 + type2 + type3...
     */
    private fun buildLayoutCmdFromSpinners(): ByteArray {
        if (dataSpinners.isEmpty()) {
            return byteArrayOf(0x00)
        }

        // 计算总长度：1字节命令ID + N个数据类型
        val totalLength = 1 + dataSpinners.size
        val buffer = ByteArray(totalLength)

        // 第一个字节：命令ID (SET_LAYOUT = 0x00)
        buffer[0] = MotionDataBuilder.CommandId.SET_LAYOUT

        // 后续字节：依次填入选中的数据类型
        dataSpinners.forEachIndexed { index, spinner ->
            val position = spinner.selectedItemPosition
            val dataType = dataTypeOptions[position]
            buffer[index + 1] = dataType.type
        }

        // 打印日志用于调试
        val hex = buffer.joinToString(" ") { "%02X".format(it) }
        Timber.d("[iLensDemo] 构建布局命令: $hex")

        return buffer
    }

    /**
     * 开始自动更新数据（根据选中的Spinner发送组合数据）
     */
    private fun startAutoUpdate() {
        stopAutoUpdate() // 先停止之前的
        
        if (dataSpinners.isEmpty()) {
            updateUI("请先设置布局模式")
            mBinding.switchAutoUpdate.isChecked = false
            return
        }
        
        // 初始化模拟数据
        simulatedCalories = random.nextInt(200) + 100
        simulatedSportTime = random.nextInt(1800) + 300
        simulatedTotalTime = simulatedSportTime + random.nextInt(300)
        simulatedPauseTime = random.nextInt(100)
        simulatedDistance = random.nextInt(5000) + 1000
        simulatedSpeed = random.nextInt(20) + 20
        simulatedAvgSportSpeed = simulatedSpeed - random.nextInt(5)
        simulatedAvgSpeed = simulatedSpeed - random.nextInt(8)
        simulatedMaxSpeed = simulatedSpeed + random.nextInt(20)
        simulatedHeartRate = random.nextInt(40) + 80
        simulatedAvgHeartRate = simulatedHeartRate - random.nextInt(10)
        simulatedMaxHeartRate = simulatedHeartRate + random.nextInt(30)
        simulatedCadence = random.nextInt(40) + 60
        simulatedMaxCadence = simulatedCadence + random.nextInt(40)
        simulatedAvgCadence = simulatedCadence - random.nextInt(15)
        simulatedPower = random.nextInt(150) + 150
        simulatedMaxPower = simulatedPower + random.nextInt(150)
        simulatedAvgPower = simulatedPower - random.nextInt(50)
        simulatedDirection = random.nextInt(8)
        
        dataUpdateRunnable = object : Runnable {
            override fun run() {
                if (isRecording && !isPaused) {
                    // 模拟数据变化（每500ms更新一次）
                    simulatedCalories += random.nextInt(3) // 热量持续增加
                    simulatedSportTime += 1 // 运动时间+1秒
                    simulatedTotalTime += 1 // 总时间+1秒
                    simulatedSpeed = (simulatedSpeed + random.nextInt(5) - 2).coerceIn(10, 60)
                    simulatedAvgSportSpeed = (simulatedAvgSportSpeed + random.nextInt(3) - 1).coerceIn(15, 55)
                    simulatedAvgSpeed = (simulatedAvgSpeed + random.nextInt(3) - 1).coerceIn(15, 50)
                    simulatedMaxSpeed = maxOf(simulatedMaxSpeed, simulatedSpeed)
                    simulatedDistance += simulatedSpeed * 1000 / 3600 // 每秒增加的距离
                    simulatedHeartRate = (simulatedHeartRate + random.nextInt(3) - 1).coerceIn(60, 180)
                    simulatedAvgHeartRate = (simulatedAvgHeartRate + random.nextInt(2) - 1).coerceIn(80, 140)
                    simulatedMaxHeartRate = maxOf(simulatedMaxHeartRate, simulatedHeartRate)
                    simulatedCadence = (simulatedCadence + random.nextInt(4) - 2).coerceIn(40, 150)
                    simulatedAvgCadence = (simulatedAvgCadence + random.nextInt(2) - 1).coerceIn(60, 120)
                    simulatedMaxCadence = maxOf(simulatedMaxCadence, simulatedCadence)
                    simulatedPower = (simulatedPower + random.nextInt(20) - 10).coerceIn(100, 500)
                    simulatedAvgPower = (simulatedAvgPower + random.nextInt(5) - 2).coerceIn(150, 350)
                    simulatedMaxPower = maxOf(simulatedMaxPower, simulatedPower)
                    simulatedDirection = (simulatedDirection + random.nextInt(3) - 1).coerceIn(0, 7)
                    
                    // 根据选中的Spinner构建组合数据
                    val tlvItems = mutableListOf<MotionDataBuilder.TlvItem>()
                    val dataList = mutableListOf<String>()
                    
                    /*dataSpinners.forEach { spinner ->
                        val position = spinner.selectedItemPosition
                        val dataType = dataTypeOptions[position]
                        
                        // 根据类型获取对应的模拟值
                        val value = when (dataType.type) {
                            MotionDataBuilder.DataType.CALORIES -> simulatedCalories
                            MotionDataBuilder.DataType.SPORT_TIME -> simulatedSportTime
                            MotionDataBuilder.DataType.DISTANCE -> simulatedDistance
                            MotionDataBuilder.DataType.SPEED -> simulatedSpeed
                            MotionDataBuilder.DataType.AVG_SPEED -> simulatedAvgSpeed
                            MotionDataBuilder.DataType.MAX_SPEED -> simulatedMaxSpeed
                            MotionDataBuilder.DataType.HEART_RATE -> simulatedHeartRate
                            MotionDataBuilder.DataType.MAX_HEART_RATE -> simulatedMaxHeartRate
                            MotionDataBuilder.DataType.CADENCE -> simulatedCadence
                            MotionDataBuilder.DataType.MAX_CADENCE -> simulatedMaxCadence
                            MotionDataBuilder.DataType.POWER -> simulatedPower
                            MotionDataBuilder.DataType.MAX_POWER -> simulatedMaxPower
                            else -> 0
                        }
                        
                        tlvItems.add(MotionDataBuilder.TlvItem(dataType.type, value))
                        dataList.add("${dataType.name.split(" ")[0]}: $value")
                    }*/

                    // 随机选择一个 Spinner
                    val spinner = dataSpinners.random()
                    // 获取当前选中的 position
                    val position = spinner.selectedItemPosition
                    // 获取对应数据类型
                    val dataType = dataTypeOptions[position]
                    // 根据类型获取对应的模拟值
                    val value = when (dataType.type) {
                        MotionDataBuilder.DataType.CALORIES -> simulatedCalories
                        MotionDataBuilder.DataType.SPORT_TIME -> simulatedSportTime
                        MotionDataBuilder.DataType.DISTANCE -> simulatedDistance
                        MotionDataBuilder.DataType.SPEED -> simulatedSpeed
                        MotionDataBuilder.DataType.AVG_SPEED -> simulatedAvgSpeed
                        MotionDataBuilder.DataType.MAX_SPEED -> simulatedMaxSpeed
                        MotionDataBuilder.DataType.HEART_RATE -> simulatedHeartRate
                        MotionDataBuilder.DataType.MAX_HEART_RATE -> simulatedMaxHeartRate
                        MotionDataBuilder.DataType.CADENCE -> simulatedCadence
                        MotionDataBuilder.DataType.MAX_CADENCE -> simulatedMaxCadence
                        MotionDataBuilder.DataType.POWER -> simulatedPower
                        MotionDataBuilder.DataType.MAX_POWER -> simulatedMaxPower
                        else -> 0
                    }
                    // 只添加一个 TLV
                    tlvItems.add(MotionDataBuilder.TlvItem(dataType.type, value))
                    
                    // 发送组合数据
                    val cmd = motionBuilder.buildMotionSingleDataCmd(tlvItems)
                    bleManager?.sendMotionData(cmd)
                    
                    updateUI("自动更新中...\n" + dataList.joinToString(" | "))
                }
                
                // 每500ms更新一次
                handler.postDelayed(this, 500)
            }
        }
        
        handler.post(dataUpdateRunnable!!)
        updateUI("自动更新已启动")
        Timber.d("自动更新已启动")
    }

    /**
     * 停止自动更新
     */
    private fun stopAutoUpdate() {
        dataUpdateRunnable?.let {
            handler.removeCallbacks(it)
            dataUpdateRunnable = null
        }
    }

    /**
     * 创建动态Spinner
     */
    private fun createDataSpinners(count: Int) {
        // 清空之前的Spinner
        mBinding.layoutSpinnerContainer.removeAllViews()
        dataSpinners.clear()
        
        if (count <= 0) {
            return
        }
        
        // 创建指定数量的Spinner
        for (i in 0 until count) {
            // 创建标签
            val label = TextView(this).apply {
                text = "数据口 ${i + 1}："
                textSize = 14f
                setTextColor(resources.getColor(android.R.color.black, null))
                setPadding(0, dpToPx(8), 0, dpToPx(4))
            }
            
            // 创建Spinner
            val spinner = Spinner(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dpToPx(12)
                }
                setPadding(dpToPx(8), dpToPx(8), dpToPx(8), dpToPx(8))
                setBackgroundResource(android.R.drawable.spinner_background)
            }
            
            // 设置Spinner的适配器
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                dataTypeOptions.map { it.name }
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = adapter
            
            // 设置默认选择项（避免重复）
            if (i < dataTypeOptions.size) {
                spinner.setSelection(i)
            }
            
            // 添加到容器和列表
            mBinding.layoutSpinnerContainer.addView(label)
            mBinding.layoutSpinnerContainer.addView(spinner)
            dataSpinners.add(spinner)
        }
        Timber.d("创建了 $count 个数据选择Spinner")
    }
    
    /**
     * 发送选中的数据（组合发送）
     */
    private fun sendSelectedData() {
        if (dataSpinners.isEmpty()) {
            updateUI("请先设置布局模式")
            return
        }
        
        val tlvItems = mutableListOf<MotionDataBuilder.TlvItem>()
        val dataList = mutableListOf<String>()
        
        dataSpinners.forEachIndexed { index, spinner ->
            val position = spinner.selectedItemPosition
            val dataType = dataTypeOptions[position]
            
            // 根据数据类型生成随机值
            val value = when (dataType.type) {
                MotionDataBuilder.DataType.CALORIES -> random.nextInt(500) + 100 // 100-600 kcal
                MotionDataBuilder.DataType.SPORT_TIME -> random.nextInt(3600) + 300 // 300-3900 s
                MotionDataBuilder.DataType.DISTANCE -> random.nextInt(10000) + 1000 // 1000-11000 m
                MotionDataBuilder.DataType.SPEED -> random.nextInt(50) + 10 // 10-60 km/h
                MotionDataBuilder.DataType.AVG_SPEED -> random.nextInt(35) + 15 // 15-50 km/h
                MotionDataBuilder.DataType.MAX_SPEED -> random.nextInt(30) + 50 // 50-80 km/h
                MotionDataBuilder.DataType.HEART_RATE -> random.nextInt(80) + 60 // 60-140 bpm
                MotionDataBuilder.DataType.MAX_HEART_RATE -> random.nextInt(40) + 140 // 140-180 bpm
                MotionDataBuilder.DataType.CADENCE -> random.nextInt(100) + 40 // 40-140 rpm
                MotionDataBuilder.DataType.MAX_CADENCE -> random.nextInt(50) + 130 // 130-180 rpm
                MotionDataBuilder.DataType.POWER -> random.nextInt(300) + 100 // 100-400 w
                MotionDataBuilder.DataType.MAX_POWER -> random.nextInt(200) + 400 // 400-600 w
                else -> 0
            }
            
            // 添加到TLV列表
            tlvItems.add(MotionDataBuilder.TlvItem(dataType.type, value))
            dataList.add("${dataType.name}: $value")
        }
        
        // 一次性发送组合数据
        val cmd = motionBuilder.buildMotionSingleDataCmd(tlvItems)
        bleManager?.sendMotionData(cmd)
        
        val info = "发送组合数据:\n" + dataList.joinToString("\n")
        updateUI(info)
        Timber.d("发送组合数据: $info, TLV数量=${tlvItems.size}")
    }

    private fun sendSelectedDataSingle() {

        if (dataSpinners.isEmpty()) {
            updateUI("请先设置布局模式")
            return
        }

        val tlvItems = mutableListOf<MotionDataBuilder.TlvItem>()

        // 随机选择一个 Spinner
        val spinner = dataSpinners.random()

        // 获取当前选中的 position
        val position = spinner.selectedItemPosition

        // 获取对应数据类型
        val dataType = dataTypeOptions[position]

        // 根据数据类型生成随机值
        val value = when (dataType.type) {

            MotionDataBuilder.DataType.CALORIES ->
                random.nextInt(500) + 100

            MotionDataBuilder.DataType.SPORT_TIME ->
                random.nextInt(3600) + 300

            MotionDataBuilder.DataType.DISTANCE ->
                random.nextInt(10000) + 1000

            MotionDataBuilder.DataType.SPEED ->
                random.nextInt(50) + 10

            MotionDataBuilder.DataType.AVG_SPEED ->
                random.nextInt(35) + 15

            MotionDataBuilder.DataType.MAX_SPEED ->
                random.nextInt(30) + 50

            MotionDataBuilder.DataType.HEART_RATE ->
                random.nextInt(80) + 60

            MotionDataBuilder.DataType.MAX_HEART_RATE ->
                random.nextInt(40) + 140

            MotionDataBuilder.DataType.CADENCE ->
                random.nextInt(100) + 40

            MotionDataBuilder.DataType.MAX_CADENCE ->
                random.nextInt(50) + 130

            MotionDataBuilder.DataType.POWER ->
                random.nextInt(300) + 100

            MotionDataBuilder.DataType.MAX_POWER ->
                random.nextInt(200) + 400

            else -> 0
        }

        // 只添加一个 TLV
        tlvItems.add(
            MotionDataBuilder.TlvItem(
                dataType.type,
                value
            )
        )

        // 构建 cmd
        val cmd = motionBuilder.buildMotionSingleDataCmd(tlvItems)

        // 发送
        bleManager?.sendMotionData(cmd)

        // UI
        val info = "随机发送数据:\n${dataType.name}: $value"

        updateUI(info)

        Timber.d(
            "随机发送数据: ${dataType.name}: $value"
        )
    }
    
    /**
     * dp转px
     */
    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
    
    /**
     * 更新UI显示
     */
    private fun updateUI(text: String) {
        mBinding.tvStatus.text = text
    }

    override fun onDestroy() {
        stopAutoUpdate()
        if (isRecording) {
            stopRecord()
        }
        super.onDestroy()
    }
}

