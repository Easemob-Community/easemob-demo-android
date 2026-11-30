package com.hyphenate.chatdemo.ui.group

import com.hyphenate.chatdemo.common.extensions.internal.parse
import com.hyphenate.easeui.ChatUIKitClient
import com.hyphenate.easeui.common.ChatGroup
import com.hyphenate.easeui.feature.group.ChatUIKitGroupDetailActivity

class ChatGroupDetailActivity :ChatUIKitGroupDetailActivity(){

    override fun fetchGroupDetailSuccess(group: ChatGroup) {
        ChatUIKitClient.updateGroupInfo(listOf(group.parse()))
        super.fetchGroupDetailSuccess(group)
    }
}
