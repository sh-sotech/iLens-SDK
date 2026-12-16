package com.okra.lisbondemo.utils

interface OnItemClickedListener<T> {
    fun onItemClicked(position: Int,data:T)
     fun onItemLongClicked(position: Int,data:T){}
}