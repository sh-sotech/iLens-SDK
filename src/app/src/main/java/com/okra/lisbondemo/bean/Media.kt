package com.okra.lisbondemo.bean

import android.graphics.Bitmap
import android.net.Uri
import android.os.Parcel
import android.os.Parcelable

public class Media : Parcelable {

    var url: String?
    var title: String?
    var size: Long = 0
    var uri_thumb: String? = null
    var duration: Int = 0
    var mType = "1" //1=图片，2=视频
    var videoType = "" //  视频类型
    var icon: Bitmap? = null //
    var uri: Uri? = null //


    constructor(url: String?, title: String?) {
        this.url = url
        this.title = title
    }



    constructor(
        mUrl: String?, mTitle: String?, size: Long, uri_thumb: String?, duration: Int, mType: String
    ) {
        this.url = mUrl
        this.title = mTitle
        this.size = size
        this.uri_thumb = uri_thumb
        this.duration = duration
        this.mType = mType
    }

    protected constructor(parcel: Parcel) {
        url = parcel.readString()
        title = parcel.readString()
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(parcel: Parcel, i: Int) {
        parcel.writeString(url)
        parcel.writeString(title)
    }

    companion object {


        @JvmField
        val CREATOR: Parcelable.Creator<Media?> = object : Parcelable.Creator<Media?> {
            override fun createFromParcel(`in`: Parcel): Media? {
                return Media(`in`)
            }

            override fun newArray(size: Int): Array<Media?> {
                return arrayOfNulls(size)
            }
        }
    }

}