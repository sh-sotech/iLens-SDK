package com.okra.lisbondemo.bean

data class SimpleDataItem(var name: String, var value: String) {
    constructor(name: String, value: String, type: Byte) : this(name, value) {
        this.type = type
    }

    var type: Byte? = null
    var x = 0
    var y = 0
    var viewWidth = 0
    var viewHeight = 0

    companion object {

        val STATUS_START = 0
        val STATUS_PAUSE = 1
        val STATUS_STOP = 2


        /*******************/
        val TYPE_STATUS: Byte = 0x01//status
        val TYPE_CADENCE: Byte = 0x0E//ケイデンス
        val TYPE_MAX_CADENCE: Byte = 0x0F

        val TYPE_POWER: Byte = 0x11//パワー
        val TYPE_MAX_POWER: Byte = 0x12

        val TYPE_HEART: Byte = 0x0B//心拍数
        val TYPE_MAX_HEART: Byte = 0x0D


        val TYPE_MAX_SPEED: Byte = 0x0A//速度
        val TYPE_SPEED: Byte = 0x07

        val TYPE_SPORT_DURATION: Byte = 0x03//運動時間
        val TYPE_DISTANCE: Byte = 0x06//距離


    }


}

