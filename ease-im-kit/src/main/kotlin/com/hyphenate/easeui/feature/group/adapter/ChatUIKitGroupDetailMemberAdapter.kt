package com.hyphenate.easeui.feature.group.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import com.hyphenate.easeui.R
import com.hyphenate.easeui.base.ChatUIKitBaseRecyclerViewAdapter
import com.hyphenate.easeui.common.extensions.toProfile
import com.hyphenate.easeui.databinding.UikitLayoutGroupDetailMemberItemBinding
import com.hyphenate.easeui.model.ChatUIKitProfile
import com.hyphenate.easeui.model.ChatUIKitUser

/**
 * The member avatar adapter of the group detail page.
 * It shows the member avatars and, for group owners/admins, the add/remove action items.
 */
class ChatUIKitGroupDetailMemberAdapter(
    private val groupId: String?
): ChatUIKitBaseRecyclerViewAdapter<ChatUIKitUser>() {

    private var showAddAction = false
    private var showRemoveAction = false
    private var listener: OnMemberActionListener? = null

    companion object {
        private const val VIEW_TYPE_MEMBER = 0
        private const val VIEW_TYPE_ADD = 1
        private const val VIEW_TYPE_REMOVE = 2
    }

    interface OnMemberActionListener {
        fun onMemberClick(user: ChatUIKitUser)
        fun onAddMemberClick()
        fun onRemoveMemberClick()
    }

    fun setListener(listener: OnMemberActionListener) {
        this.listener = listener
    }

    /**
     * Update the members and the visibility of add/remove actions.
     */
    fun updateData(members: List<ChatUIKitUser>, showAdd: Boolean, showRemove: Boolean) {
        showAddAction = showAdd
        showRemoveAction = showRemove
        setData(members.toMutableList())
    }

    fun setActionsVisible(showAdd: Boolean, showRemove: Boolean) {
        showAddAction = showAdd
        showRemoveAction = showRemove
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int {
        var count = mData?.size ?: 0
        if (showAddAction) count++
        if (showRemoveAction) count++
        return count
    }

    override fun getItemViewType(position: Int): Int {
        return getItemNotEmptyViewType(position)
    }

    override fun getItemNotEmptyViewType(position: Int): Int {
        if (position < mData?.size ?: 0) {
            return VIEW_TYPE_MEMBER
        }
        val actionIndex = position - (mData?.size ?: 0)
        return if (actionIndex == 0 && showAddAction) {
            VIEW_TYPE_ADD
        } else {
            VIEW_TYPE_REMOVE
        }
    }

    override fun getViewHolder(parent: ViewGroup, viewType: Int): ViewHolder<ChatUIKitUser> {
        return MemberItemViewHolder(
            UikitLayoutGroupDetailMemberItemBinding.inflate(LayoutInflater.from(parent.context))
        )
    }

    override fun onBindViewHolder(holder: ViewHolder<ChatUIKitUser>, position: Int) {
        if (holder is MemberItemViewHolder) {
            val viewType = getItemViewType(position)
            holder.bind(getItem(position), viewType)
            holder.itemView.setOnClickListener {
                when (viewType) {
                    VIEW_TYPE_ADD -> listener?.onAddMemberClick()
                    VIEW_TYPE_REMOVE -> listener?.onRemoveMemberClick()
                    else -> getItem(position)?.let { user -> listener?.onMemberClick(user) }
                }
            }
        }
    }

    inner class MemberItemViewHolder(
        private val mViewBinding: UikitLayoutGroupDetailMemberItemBinding
    ) : ViewHolder<ChatUIKitUser>(binding = mViewBinding) {

        override fun initView(viewBinding: ViewBinding?) {
            super.initView(viewBinding)
        }

        override fun setData(item: ChatUIKitUser?, position: Int) {
            // The binding is handled in bind() instead.
        }

        fun bind(item: ChatUIKitUser?, viewType: Int) {
            mViewBinding.let {
                when (viewType) {
                    VIEW_TYPE_ADD -> {
                        it.ivAvatar.visibility = View.GONE
                        it.tvName.visibility = View.GONE
                        it.ivAction.visibility = View.VISIBLE
                        it.ivAction.setImageResource(R.drawable.uikit_group_detail_icon_add)
                        it.tvActionName.visibility = View.GONE
                    }
                    VIEW_TYPE_REMOVE -> {
                        it.ivAvatar.visibility = View.GONE
                        it.tvName.visibility = View.GONE
                        it.ivAction.visibility = View.VISIBLE
                        it.ivAction.setImageResource(R.drawable.uikit_group_detail_icon_remove)
                        it.tvActionName.visibility = View.GONE
                    }
                    else -> {
                        it.ivAvatar.visibility = View.VISIBLE
                        it.tvName.visibility = View.VISIBLE
                        it.ivAction.visibility = View.GONE
                        it.tvActionName.visibility = View.GONE
                        item?.let { user ->
                            it.ivAvatar.setUserAvatarData(user.toProfile())
                            it.tvName.text = user.nickname ?: user.userId
                            groupId?.let { id ->
                                ChatUIKitProfile.getGroupMember(id, user.userId)?.let { profile ->
                                    it.ivAvatar.setUserAvatarData(profile)
                                    it.tvName.text = profile.getRemarkOrName()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
