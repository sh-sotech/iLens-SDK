package com.okra.lisbondemo.livedata

import androidx.lifecycle.MutableLiveData

/**
 * Ilens設定データホルダー
 * Ilensデバイスの各種設定データをLiveDataで管理
 */
object IlensSettingHolder {

    // Ilens Brightness - old
    val iLensBrightness = MutableLiveData<Int>()
    // Ilens Brightness
    val ilensBrightData = MutableLiveData<Int>()
    // Ilens Off Time
    val ilensOffTimeData = MutableLiveData<String>()
    // Ilens Battery
    val ilensBatteryData = MutableLiveData<String>()
    // Ilens Name
    val ilensNameData = MutableLiveData<String>()
    // Ilens Box Battery
    val ilensBoxBatteryData = MutableLiveData<String>()
}