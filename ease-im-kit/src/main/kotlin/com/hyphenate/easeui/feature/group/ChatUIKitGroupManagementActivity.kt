package com.hyphenate.easeui.feature.group

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.hyphenate.easeui.R
import com.hyphenate.easeui.base.ChatUIKitBaseActivity
import com.hyphenate.easeui.common.ChatClient
import com.hyphenate.easeui.common.ChatGroup
import com.hyphenate.easeui.common.ChatLog
import com.hyphenate.easeui.common.dialog.CustomDialog
import com.hyphenate.easeui.common.enums.ChatUIKitGroupMemberType
import com.hyphenate.easeui.common.extensions.isAdmin
import com.hyphenate.easeui.common.extensions.isOwner
import com.hyphenate.easeui.common.extensions.toUser
import com.hyphenate.easeui.databinding.UikitActivityGroupManagementBinding
import com.hyphenate.easeui.feature.group.adapter.ChatUIKitGroupManagementAdapter
import com.hyphenate.easeui.feature.group.interfaces.IUIKitGroupResultView
import com.hyphenate.easeui.model.ChatUIKitProfile
import com.hyphenate.easeui.model.ChatUIKitUser
import com.hyphenate.easeui.viewmodel.group.ChatUIKitGroupViewModel
import com.hyphenate.easeui.viewmodel.group.IGroupRequest

/**
 * Group management screen, aligned with the iOS "群管理" page.
 * It shows the group owner and admins in two sections and lets the owner transfer
 * ownership, remove admins, or open the "add admin" picker.
 */
class ChatUIKitGroupManagementActivity : ChatUIKitBaseActivity<UikitActivityGroupManagementBinding>(),
    IUIKitGroupResultView {

    private var groupId: String? = null
    private var mode: Int = MODE_MANAGE
    private var group: ChatGroup? = null
    private var groupViewModel: IGroupRequest? = null
    private lateinit var adapter: ChatUIKitGroupManagementAdapter

    private fun isOwner() = group?.isOwner() == true
    private fun canManageAdmins() = isOwner() && group?.isDisabled == false

    companion object {
        private const val TAG = "ChatUIKitGroupManagementActivity"
        private const val KEY_GROUP_ID = "groupId"
        private const val KEY_MODE = "mode"
        private const val MODE_MANAGE = 0
        private const val MODE_ADD_ADMIN = 1

        fun createIntent(context: Context, groupId: String): Intent {
            return Intent(context, ChatUIKitGroupManagementActivity::class.java)
                .putExtra(KEY_GROUP_ID, groupId)
                .putExtra(KEY_MODE, MODE_MANAGE)
        }

        fun createAddAdminIntent(context: Context, groupId: String): Intent {
            return Intent(context, ChatUIKitGroupManagementActivity::class.java)
                .putExtra(KEY_GROUP_ID, groupId)
                .putExtra(KEY_MODE, MODE_ADD_ADMIN)
        }
    }

    override fun getViewBinding(inflater: LayoutInflater): UikitActivityGroupManagementBinding {
        return UikitActivityGroupManagementBinding.inflate(inflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        groupId = intent.getStringExtra(KEY_GROUP_ID)
        mode = intent.getIntExtra(KEY_MODE, MODE_MANAGE)
        group = groupId?.let { ChatClient.getInstance().groupManager().getGroup(it) }

        initView()
        initViewModel()
        initListener()
        initData()
    }

    override fun onResume() {
        super.onResume()
        if (mode == MODE_MANAGE) {
            group = groupId?.let { ChatClient.getInstance().groupManager().getGroup(it) }
            groupId?.let { groupViewModel?.fetchGroupDetails(it) }
        }
    }

    private fun initView() {
        binding.titleBack.setOnClickListener { finish() }
        binding.tvTitle.text = getString(
            if (mode == MODE_MANAGE) R.string.uikit_group_detail_management_title
            else R.string.uikit_group_management_add_admin
        )
        adapter = ChatUIKitGroupManagementAdapter(groupId) { user, action ->
            when (mode) {
                MODE_ADD_ADMIN -> confirmAddAdmin(user)
                else -> action?.let { onMemberAction(user, it) }
            }
        }
        binding.rvManagement.layoutManager = LinearLayoutManager(this)
        binding.rvManagement.adapter = adapter
    }

    private fun initViewModel() {
        groupViewModel = ViewModelProvider(this)[ChatUIKitGroupViewModel::class.java]
        groupViewModel?.attachView(this)
    }

    private fun initListener() {
        binding.btnAddAdmin.setOnClickListener {
            groupId?.let { startActivity(createAddAdminIntent(this, it)) }
        }
    }

    private fun initData() {
        if (mode == MODE_MANAGE) {
            refreshManagementList()
            groupId?.let { groupViewModel?.fetchGroupDetails(it) }
        } else {
            groupId?.let { groupViewModel?.fetchGroupMemberFromService(it) }
        }
    }

    private fun refreshManagementList() {
        val rows = mutableListOf<ChatUIKitGroupManagementAdapter.Row>()
        val g = group ?: run {
            adapter.submit(emptyList())
            binding.btnAddAdmin.visibility = View.GONE
            return
        }
        val ownerId = g.owner
        val adminIds = g.adminList.orEmpty().filter { it.isNotEmpty() && it != ownerId }

        rows.add(ChatUIKitGroupManagementAdapter.Row.Header(getString(R.string.uikit_group_management_owner)))
        if (!ownerId.isNullOrEmpty()) {
            rows.add(
                ChatUIKitGroupManagementAdapter.Row.Member(
                    toUser(ownerId),
                    if (canManageAdmins()) ChatUIKitGroupManagementAdapter.GroupManagementAction.TRANSFER else null
                )
            )
        }
        rows.add(ChatUIKitGroupManagementAdapter.Row.Header(getString(R.string.uikit_group_management_admins)))
        if (adminIds.isEmpty()) {
            rows.add(ChatUIKitGroupManagementAdapter.Row.Empty(getString(R.string.uikit_group_management_no_admins)))
        } else {
            adminIds.forEach { id ->
                rows.add(
                    ChatUIKitGroupManagementAdapter.Row.Member(
                        toUser(id),
                        if (canManageAdmins()) ChatUIKitGroupManagementAdapter.GroupManagementAction.REMOVE else null
                    )
                )
            }
        }

        adapter.submit(rows)
        binding.btnAddAdmin.visibility = if (canManageAdmins()) View.VISIBLE else View.GONE
    }

    private fun toUser(userId: String): ChatUIKitUser {
        return ChatUIKitProfile.getGroupMember(groupId, userId)?.toUser() ?: ChatUIKitUser(userId)
    }

    private fun onMemberAction(user: ChatUIKitUser, action: ChatUIKitGroupManagementAdapter.GroupManagementAction) {
        when (action) {
            ChatUIKitGroupManagementAdapter.GroupManagementAction.TRANSFER -> {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupMembersListActivity.createIntent(
                            this,
                            it,
                            ChatUIKitGroupMemberType.GROUP_MEMBER_CHANGE_OWNER
                        )
                    )
                }
            }
            ChatUIKitGroupManagementAdapter.GroupManagementAction.REMOVE -> confirmRemoveAdmin(user)
        }
    }

    private fun displayName(user: ChatUIKitUser): String {
        return ChatUIKitProfile.getGroupMember(groupId, user.userId)?.getRemarkOrName()
            ?: user.getRemarkOrName()
            ?: user.userId
    }

    private fun confirmAddAdmin(user: ChatUIKitUser) {
        val dialog = CustomDialog(
            context = this,
            title = getString(R.string.uikit_group_set_admin_dialog, displayName(user)),
            isEditTextMode = false,
            onLeftButtonClickListener = {},
            onRightButtonClickListener = {
                groupId?.let { groupViewModel?.setChatGroupAdmin(it, user.userId, true) }
            }
        )
        dialog.show()
    }

    private fun confirmRemoveAdmin(user: ChatUIKitUser) {
        val dialog = CustomDialog(
            context = this,
            title = getString(R.string.uikit_group_remove_admin_dialog, displayName(user)),
            isEditTextMode = false,
            onLeftButtonClickListener = {},
            onRightButtonClickListener = {
                groupId?.let { groupViewModel?.setChatGroupAdmin(it, user.userId, false) }
            }
        )
        dialog.show()
    }

    override fun fetchGroupDetailSuccess(group: ChatGroup) {
        this.group = group
        refreshManagementList()
    }

    override fun fetchGroupDetailFail(code: Int, error: String) {
        ChatLog.e(TAG, "fetchGroupDetailFail $code $error")
    }

    override fun fetchGroupMemberSuccess(user: List<ChatUIKitUser>) {
        if (mode == MODE_ADD_ADMIN) {
            adapter.submit(user.map { ChatUIKitGroupManagementAdapter.Row.Member(it, null) })
        }
    }

    override fun fetchGroupMemberFail(code: Int, error: String) {
        ChatLog.e(TAG, "fetchGroupMemberFail $code $error")
    }

    override fun setChatGroupAdminSuccess(group: ChatGroup) {
        this.group = group
        if (mode == MODE_ADD_ADMIN) {
            finish()
        } else if (!group.isOwner() && !group.isAdmin()) {
            finish()
        } else {
            refreshManagementList()
        }
    }

    override fun setChatGroupAdminFail(code: Int, error: String) {
        ChatLog.e(TAG, "setChatGroupAdminFail $code $error")
    }
}
