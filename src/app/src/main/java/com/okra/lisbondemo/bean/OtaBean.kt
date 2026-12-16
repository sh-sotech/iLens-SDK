package com.okra.lisbontools.bean

import java.io.Serializable

data class OtaBean(
    val id: Int,
    var itemPath: String,
    val itemVersion: String,
    val fileTotalSize: String,
    val itemMD5Sign: String,
    val versionDescription: String,
    val itemCreatTime:String
) : Serializable

