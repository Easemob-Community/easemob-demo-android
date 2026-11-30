package com.hyphenate.easeui.feature.search.interfaces

import com.hyphenate.easeui.common.ChatMessage
import com.hyphenate.easeui.common.interfaces.IControlDataView
import com.hyphenate.easeui.model.ChatUIKitConversation

interface IUIKitSearchResultView: IControlDataView {
    fun searchSuccess(result: Any)
    fun searchConversationSuccess(result: List<ChatUIKitConversation>, query: String) {
        searchSuccess(result)
    }
    fun searchMessageSuccess(result: List<ChatMessage>, query: String) {
        searchSuccess(result)
    }
    fun searchBlockUserSuccess(result: Any){}
}