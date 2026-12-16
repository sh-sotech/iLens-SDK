package com.okra.lisbondemo.ui.adapter

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.okra.lisbondemo.bean.Media
import com.okra.lisbondemo.databinding.ItemListPicBinding
import com.okra.lisbondemo.utils.OnItemClickedListener


public class PicAdapter(val mContext: Context, var data: ArrayList<Media>, val type: Int) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object {
        public var PIC_SHORT = 1002
        public var PIC_LIST = 1004
    }

    private var onItemClickedListener: OnItemClickedListener<Media>? = null

    public fun setOnItemClickListener(onItemClickedListener: OnItemClickedListener<Media>) {
        this.onItemClickedListener = onItemClickedListener
    }

    override fun getItemViewType(position: Int): Int {
        return type
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {

        return  ItemListPicVH(
            ItemListPicBinding.inflate(
                LayoutInflater.from(mContext),
                parent,
                false
            )
        )

    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val data = data[position]
        val vh = holder as ItemListPicVH
        Glide.with(mContext).load(data.url).into(vh.viewBinding.img)
        vh.viewBinding.img.setOnClickListener{
            onItemClickedListener?.onItemClicked(position,data)
        }

    }


    override fun getItemCount(): Int {
        return data.size
    }



    class ItemListPicVH(val viewBinding: ItemListPicBinding) :
        RecyclerView.ViewHolder(viewBinding.root)
}