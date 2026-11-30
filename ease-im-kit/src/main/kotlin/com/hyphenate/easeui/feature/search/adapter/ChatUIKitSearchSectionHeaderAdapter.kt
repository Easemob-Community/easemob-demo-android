package com.hyphenate.easeui.feature.search.adapter

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.hyphenate.easeui.R
import com.hyphenate.easeui.base.ChatUIKitBaseRecyclerViewAdapter

/**
 * A simple section title used by the combined conversation/message search list,
 * aligned with iOS section headers such as "会话" and "消息".
 */
class ChatUIKitSearchSectionHeaderAdapter : ChatUIKitBaseRecyclerViewAdapter<String>() {

    init {
        hideEmptyView(true)
    }

    override fun getViewHolder(parent: ViewGroup, viewType: Int): ViewHolder<String> {
        return SectionHeaderViewHolder(createHeaderView(parent))
    }

    fun setTitle(title: String?) {
        setData(if (title.isNullOrEmpty()) mutableListOf() else mutableListOf(title))
    }

    private fun createHeaderView(parent: ViewGroup): TextView {
        val density = parent.context.resources.displayMetrics.density
        val horizontal = (16 * density).toInt()
        val vertical = (10 * density).toInt()
        return TextView(parent.context).apply {
            setPadding(horizontal, vertical, horizontal, vertical)
            gravity = Gravity.CENTER_VERTICAL
            textSize = 14f
            setTextColor(ContextCompat.getColor(parent.context, R.color.ease_color_text_secondary))
        }
    }

    inner class SectionHeaderViewHolder(itemView: View) : ViewHolder<String>(itemView = itemView) {
        override fun setData(item: String?, position: Int) {
            (itemView as? TextView)?.text = item
        }
    }
}
