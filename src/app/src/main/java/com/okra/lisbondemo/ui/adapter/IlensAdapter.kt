package com.okra.lisbondemo.ui.adapter

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.okra.lisbondemo.bean.Ilens
import com.okra.lisbondemo.ui.components.IlensFragment

/**
 * Ilensアダプタークラス
 * ViewPager2でIlensフラグメントを管理するアダプター
 */
class IlensAdapter(fragmentActivity: FragmentActivity, ilensList: MutableList<Ilens>) :
    FragmentStateAdapter(fragmentActivity) {
    
    // Ilensデバイスのリスト
    private var ilensList: MutableList<Ilens> = ArrayList<Ilens>()

    /**
     * 初期化処理
     */
    init {
        this.ilensList = ilensList
    }

    /**
     * Ilensリストを設定
     * @param ilensList 新しいIlensリスト
     */
    fun setIlensList(ilensList: MutableList<Ilens>) {
        this.ilensList = ilensList
        notifyDataSetChanged()
    }

    /**
     * 指定位置のフラグメントを作成
     * @param position 位置
     * @return 作成されたIlensFragment
     */
    override fun createFragment(position: Int): Fragment {
        return IlensFragment(ilensList.get(position))
    }

    /**
     * アイテム数を取得
     * @return アイテム数
     */
    override fun getItemCount(): Int {
        return ilensList.size
    }
}
