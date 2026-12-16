package com.hyphenate.chatdemo.ui.contact

import androidx.lifecycle.ViewModelProvider
import com.hyphenate.chatdemo.R
import com.hyphenate.chatdemo.common.LocalNotifyHelper
import com.hyphenate.chatdemo.viewmodel.ChatContactViewModel
import com.hyphenate.easeui.common.ChatError
import com.hyphenate.easeui.common.ChatMessage
import com.hyphenate.easeui.common.extensions.showToast
import com.hyphenate.easeui.feature.invitation.ChatUIKitNewRequestsActivity

class ChatNewRequestActivity : ChatUIKitNewRequestsActivity(){

    private val chatContactViewModel by lazy { ViewModelProvider(this)[ChatContactViewModel::class.java] }
    override fun initView() {
        super.initView()
        setContactViewModel(chatContactViewModel)
    }

    override fun addContactFail(code: Int, error: String) {
        val message = when (code) {
            ChatError.USER_NOT_FOUND -> getString(R.string.demo_add_contact_not_exist)
            ChatError.USER_ALREADY_EXIST -> getString(R.string.demo_add_contact_already_exist)
            404 -> getString(R.string.demo_add_contact_not_exist)
            else -> error
        }
        if (message.isNotEmpty()) {
            mContext.showToast(message)
        }
    }
    override fun agreeInviteSuccess(userId: String, msg: ChatMessage) {
        LocalNotifyHelper.saveContactAddedGreetMessage(userId)
        super.agreeInviteSuccess(userId, msg)
    }

}