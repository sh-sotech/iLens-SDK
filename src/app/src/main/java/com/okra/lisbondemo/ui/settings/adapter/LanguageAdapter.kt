package com.okra.lisbondemo.ui.settings.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.okra.lisbondemo.R
import com.okra.lisbondemo.databinding.ItemLanguageBinding
import com.okra.lisbondemo.ui.settings.LanguageSettingsActivity.LanguageInfo
import com.okra.lisbondemo.utils.clickWithTrigger

/**
 * 语言列表 Adapter
 */
class LanguageAdapter(
    private val onLanguageClick: (LanguageInfo) -> Unit
) : ListAdapter<LanguageInfo, LanguageAdapter.LanguageViewHolder>(LanguageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val binding = ItemLanguageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LanguageViewHolder(binding, onLanguageClick)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class LanguageViewHolder(
        private val binding: ItemLanguageBinding,
        private val onLanguageClick: (LanguageInfo) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(language: LanguageInfo) {
            binding.apply {
                tvLanguageCode.text = language.code.uppercase()
                tvLanguageName.text = "${language.displayName} (${language.nativeName})"
                
                // 显示当前语言标记
                tvCurrentMark.text = if (language.isCurrent) root.context.getString(R.string.lang_current_mark) else ""
                
                // 设置背景色
                root.setBackgroundColor(
                    if (language.isCurrent) {
                        0xFFE3F2FD.toInt()  // 浅蓝色背景
                    } else {
                        0xFFFFFFFF.toInt()  // 白色背景
                    }
                )
                
                // 点击事件
                root.clickWithTrigger {
                    onLanguageClick(language)
                }
            }
        }
    }

    class LanguageDiffCallback : DiffUtil.ItemCallback<LanguageInfo>() {
        override fun areItemsTheSame(oldItem: LanguageInfo, newItem: LanguageInfo): Boolean {
            return oldItem.code == newItem.code
        }

        override fun areContentsTheSame(oldItem: LanguageInfo, newItem: LanguageInfo): Boolean {
            return oldItem == newItem
        }
    }
}
