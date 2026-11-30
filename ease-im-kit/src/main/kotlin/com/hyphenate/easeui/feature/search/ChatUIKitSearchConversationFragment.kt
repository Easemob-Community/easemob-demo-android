package com.hyphenate.easeui.feature.search

import android.os.Bundle
import android.text.TextUtils
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hyphenate.easeui.R
import com.hyphenate.easeui.feature.chat.activities.UIKitChatActivity
import com.hyphenate.easeui.base.ChatUIKitBaseRecyclerViewAdapter
import com.hyphenate.easeui.base.ChatUIKitBaseSearchFragment
import com.hyphenate.easeui.common.ChatMessage
import com.hyphenate.easeui.common.ChatMessageType
import com.hyphenate.easeui.common.ChatSearchScope
import com.hyphenate.easeui.common.ChatType
import com.hyphenate.easeui.feature.chat.activities.ChatUIKitMessageSearchResultActivity
import com.hyphenate.easeui.feature.chat.enums.ChatUIKitType
import com.hyphenate.easeui.feature.search.adapter.ChatUIKitSearchConversationAdapter
import com.hyphenate.easeui.feature.search.adapter.ChatUIKitSearchMessageAdapter
import com.hyphenate.easeui.feature.search.adapter.ChatUIKitSearchSectionHeaderAdapter
import com.hyphenate.easeui.feature.search.interfaces.IUIKitSearchResultView
import com.hyphenate.easeui.interfaces.OnItemClickListener
import com.hyphenate.easeui.model.ChatUIKitConversation
import com.hyphenate.easeui.model.getChatType
import com.hyphenate.easeui.viewmodel.search.ChatUIKitSearchViewModel
import com.hyphenate.easeui.viewmodel.search.IUIKitSearchRequest

class ChatUIKitSearchConversationFragment: ChatUIKitBaseSearchFragment<ChatUIKitConversation>(),
    IUIKitSearchResultView {
    private var query:String? = null
    private var searchViewModel: IUIKitSearchRequest? = null
    private val conversationHeaderAdapter = ChatUIKitSearchSectionHeaderAdapter()
    private val messageHeaderAdapter = ChatUIKitSearchSectionHeaderAdapter()
    private lateinit var messageAdapter: ChatUIKitSearchMessageAdapter

    override fun initViewModel() {
        super.initViewModel()
        searchViewModel = ViewModelProvider(context as AppCompatActivity)[ChatUIKitSearchViewModel::class.java]
        searchViewModel?.attachView(this)
    }

    override fun initView(savedInstanceState: Bundle?) {
        super.initView(savedInstanceState)
        binding?.etSearch?.hint = getString(R.string.uikit_search_conversation_hint)
        binding?.etSearch?.requestFocus()

        // Use a zero-height empty view so the conversation section never occupies
        // the full screen and squeezes the message section out, aligned with iOS.
        mListAdapter.setEmptyView(R.layout.uikit_layout_no_data_show_nothing)

        // Append the message section after the conversation list, aligned with iOS.
        messageAdapter = ChatUIKitSearchMessageAdapter()
        messageAdapter.setEmptyView(R.layout.uikit_layout_no_data_show_nothing)
        messageAdapter.hideEmptyView(true)
        messageAdapter.setOnItemClickListener(object : OnItemClickListener {
            override fun onItemClick(view: View?, position: Int) {
                messageAdapter.getItem(position)?.let { msg ->
                    msg.chatType?.let { type ->
                        val chatType = when (type) {
                            ChatType.Chat -> ChatUIKitType.SINGLE_CHAT
                            ChatType.GroupChat -> ChatUIKitType.GROUP_CHAT
                            ChatType.ChatRoom -> ChatUIKitType.CHATROOM
                        }
                        ChatUIKitMessageSearchResultActivity.actionStart(
                            mContext, msg.conversationId(), chatType, msg.msgId
                        )
                    }
                }
            }
        })
        concatAdapter.addAdapter(messageHeaderAdapter)
        concatAdapter.addAdapter(messageAdapter)
    }

    override fun addHeader(adapter: ConcatAdapter) {
        adapter.addAdapter(conversationHeaderAdapter)
    }

    override fun initRecyclerView(): RecyclerView? {
        return binding?.rvList
    }

    override fun initAdapter(): ChatUIKitBaseRecyclerViewAdapter<ChatUIKitConversation> {
        return ChatUIKitSearchConversationAdapter()
    }

    override fun searchText(query: String) {
        this.query = query
        if (mListAdapter is ChatUIKitSearchConversationAdapter){
            (mListAdapter as ChatUIKitSearchConversationAdapter).searchText(query)
        }
        messageAdapter.searchText(query)
        mListAdapter.clearData()
        messageAdapter.clearData()
        updateHeaders()

        if (!TextUtils.isEmpty(query)) {
            searchViewModel?.searchConversation(query)
            searchViewModel?.searchMessage(
                keywords = query,
                chatScope = ChatSearchScope.CONTENT
            )
        }
    }

    override fun refreshData() {
        if (!query.isNullOrEmpty()){
            query?.let {
                searchViewModel?.searchConversation(it)
                searchViewModel?.searchMessage(
                    keywords = it,
                    chatScope = ChatSearchScope.CONTENT
                )
            }
        }
    }

    override fun onTvRightClick(view: View) {
        mContext.finish()
    }

    override fun searchSuccess(result: Any) {
        finishRefresh()
    }

    override fun searchConversationSuccess(result: List<ChatUIKitConversation>, query: String) {
        finishRefresh()
        if (query != this.query) return
        mListAdapter.setData(result.toMutableList())
        updateHeaders()
        concatAdapter.notifyDataSetChanged()
    }

    override fun searchMessageSuccess(result: List<ChatMessage>, query: String) {
        finishRefresh()
        if (query != this.query) return
        messageAdapter.setData(
            result.filter { it.type == ChatMessageType.TXT }.toMutableList()
        )
        updateHeaders()
        concatAdapter.notifyDataSetChanged()
    }

    private fun updateHeaders() {
        val conversationsEmpty = mListAdapter.data.isNullOrEmpty()
        val messagesEmpty = messageAdapter.data.isNullOrEmpty()
        (mListAdapter as? ChatUIKitSearchConversationAdapter)
            ?.hideEmptyView(!(conversationsEmpty && messagesEmpty))
        conversationHeaderAdapter.setTitle(
            if (conversationsEmpty) null
            else getString(R.string.uikit_search_section_conversation)
        )
        messageHeaderAdapter.setTitle(
            if (messagesEmpty) null
            else getString(R.string.uikit_search_section_message)
        )
    }

    override fun onItemClick(view: View?, position: Int) {
        super.onItemClick(view, position)
        mListAdapter.getItem(position)?.let {
            UIKitChatActivity.actionStart(mContext,it.conversationId, it.getChatType())
        }
    }
}
