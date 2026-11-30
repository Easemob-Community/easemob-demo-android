package com.hyphenate.easeui.feature.group.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hyphenate.easeui.R
import com.hyphenate.easeui.common.extensions.toProfile
import com.hyphenate.easeui.databinding.UikitLayoutGroupManagementEmptyBinding
import com.hyphenate.easeui.databinding.UikitLayoutGroupManagementHeaderBinding
import com.hyphenate.easeui.databinding.UikitLayoutGroupManagementItemBinding
import com.hyphenate.easeui.model.ChatUIKitProfile
import com.hyphenate.easeui.model.ChatUIKitUser

/**
 * Adapter for the group management screen.
 * In "manage admins" mode it renders the owner/admin sections with optional actions,
 * while in "add admin" mode it renders a plain member list.
 */
class ChatUIKitGroupManagementAdapter(
    private val groupId: String?,
    private val onMemberClick: (ChatUIKitUser, GroupManagementAction?) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    enum class GroupManagementAction { TRANSFER, REMOVE }

    sealed class Row {
        data class Header(val title: String) : Row()
        data class Empty(val text: String) : Row()
        data class Member(val user: ChatUIKitUser, val action: GroupManagementAction?) : Row()
    }

    private val items = mutableListOf<Row>()

    fun submit(list: List<Row>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is Row.Header -> TYPE_HEADER
        is Row.Empty -> TYPE_EMPTY
        is Row.Member -> TYPE_MEMBER
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderViewHolder(UikitLayoutGroupManagementHeaderBinding.inflate(inflater, parent, false))
            TYPE_EMPTY -> EmptyViewHolder(UikitLayoutGroupManagementEmptyBinding.inflate(inflater, parent, false))
            else -> MemberViewHolder(UikitLayoutGroupManagementItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = items[position]) {
            is Row.Header -> (holder as HeaderViewHolder).bind(row.title)
            is Row.Empty -> (holder as EmptyViewHolder).bind(row.text)
            is Row.Member -> (holder as MemberViewHolder).bind(row.user, row.action)
        }
    }

    override fun getItemCount(): Int = items.size

    inner class HeaderViewHolder(
        private val binding: UikitLayoutGroupManagementHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(title: String) {
            binding.tvHeader.text = title
        }
    }

    inner class EmptyViewHolder(
        private val binding: UikitLayoutGroupManagementEmptyBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(text: String) {
            binding.tvEmpty.text = text
        }
    }

    inner class MemberViewHolder(
        private val binding: UikitLayoutGroupManagementItemBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: ChatUIKitUser, action: GroupManagementAction?) {
            val profile = ChatUIKitProfile.getGroupMember(groupId, user.userId) ?: user.toProfile()
            binding.ivAvatar.setUserAvatarData(profile)
            binding.tvName.text = profile.getRemarkOrName()
            when (action) {
                GroupManagementAction.TRANSFER -> {
                    binding.ivAction.visibility = View.VISIBLE
                    binding.ivAction.setImageResource(R.drawable.uikit_group_management_icon_transfer)
                }
                GroupManagementAction.REMOVE -> {
                    binding.ivAction.visibility = View.VISIBLE
                    binding.ivAction.setImageResource(R.drawable.uikit_group_detail_icon_remove)
                }
                null -> binding.ivAction.visibility = View.GONE
            }
            binding.root.setOnClickListener { onMemberClick(user, action) }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_EMPTY = 1
        private const val TYPE_MEMBER = 2
    }
}
