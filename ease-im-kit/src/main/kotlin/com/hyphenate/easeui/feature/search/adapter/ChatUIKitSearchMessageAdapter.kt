package com.hyphenate.easeui.feature.search.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import coil.load
import com.hyphenate.easeui.R
import com.hyphenate.easeui.base.ChatUIKitBaseRecyclerViewAdapter
import com.hyphenate.easeui.common.ChatMessage
import com.hyphenate.easeui.common.ChatMessageType
import com.hyphenate.easeui.common.ChatType
import com.hyphenate.easeui.common.extensions.getEmojiText
import com.hyphenate.easeui.common.extensions.getMessageDigest
import com.hyphenate.easeui.common.extensions.getTextHeight
import com.hyphenate.easeui.common.extensions.highlightTargetText
import com.hyphenate.easeui.common.extensions.resolveConversationDisplayInfo
import com.hyphenate.easeui.databinding.UikitLayoutGroupSelectContactBinding
import com.hyphenate.easeui.feature.chat.enums.ChatUIKitType

class ChatUIKitSearchMessageAdapter: ChatUIKitBaseRecyclerViewAdapter<ChatMessage>() {
    private var query : String = ""

    override fun getViewHolder(parent: ViewGroup, viewType: Int): ViewHolder<ChatMessage> =
        ChatUIKitSearchMessageViewHolder(
            UikitLayoutGroupSelectContactBinding.inflate(
            LayoutInflater.from(parent.context),
            parent, false
        )
    )

    fun searchText(query: String){
        this.query = query
    }

    inner class ChatUIKitSearchMessageViewHolder(private val binding: UikitLayoutGroupSelectContactBinding)
        : ViewHolder<ChatMessage>(binding = binding) {
        override fun setData(item: ChatMessage?, position: Int) {
            item?.run {
                with(binding) {
                    cbSelect.visibility = View.GONE
                    tvSubtitle.visibility = View.VISIBLE
                    tvSubtitle.text = ""

                    tvSubtitle.text = item.getMessageDigest(itemView.context)
                        .getEmojiText(itemView.context, tvSubtitle.getTextHeight())

                    // Show the conversation info (group name for group chat, peer name
                    // for single chat) instead of the sender info.
                    val chatType = when (item.chatType) {
                        ChatType.GroupChat -> ChatUIKitType.GROUP_CHAT
                        ChatType.ChatRoom -> ChatUIKitType.CHATROOM
                        else -> ChatUIKitType.SINGLE_CHAT
                    }
                    val displayInfo = resolveConversationDisplayInfo(item.conversationId(), chatType)
                    val placeholderRes = when (chatType) {
                        ChatUIKitType.GROUP_CHAT -> R.drawable.uikit_default_group_avatar
                        ChatUIKitType.CHATROOM -> R.drawable.ease_default_chatroom_avatar
                        else -> R.drawable.uikit_default_avatar
                    }
                    emPresence.setUserAvatarData(avatar = placeholderRes, nickname = null)
                    tvName.text = displayInfo.name
                    if (displayInfo.avatar.isNullOrEmpty().not()) {
                        emPresence.getUserAvatar().load(displayInfo.avatar) {
                            placeholder(placeholderRes)
                            error(placeholderRes)
                        }
                    }

                    if (item.type == ChatMessageType.TXT) {
                        tvSubtitle.text = tvSubtitle.text.toString().trim()
                            .highlightTargetText(query, ContextCompat.getColor(binding.root.context, R.color.ease_color_primary))
                    }
                }
            }
        }

    }
}