package com.hyphenate.easeui.feature.group

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.hyphenate.easeui.ChatUIKitClient
import com.hyphenate.easeui.R
import com.hyphenate.easeui.feature.chat.activities.UIKitChatActivity
import com.hyphenate.easeui.base.ChatUIKitBaseActivity
import com.hyphenate.easeui.common.ChatClient
import com.hyphenate.easeui.common.ChatConversationType
import com.hyphenate.easeui.common.ChatGroup
import com.hyphenate.easeui.common.ChatLog
import com.hyphenate.easeui.common.ChatSilentModeResult
import com.hyphenate.easeui.common.ChatUIKitConstant
import com.hyphenate.easeui.common.enums.ChatUIKitGroupMemberType
import com.hyphenate.easeui.common.bus.ChatUIKitFlowBus
import com.hyphenate.easeui.common.dialog.CustomDialog
import com.hyphenate.easeui.common.extensions.isAdmin
import com.hyphenate.easeui.common.extensions.isOwner
import com.hyphenate.easeui.common.extensions.mainScope
import com.hyphenate.easeui.common.extensions.showToast
import com.hyphenate.easeui.common.extensions.toUser
import com.hyphenate.easeui.configs.ChatUIKitBottomMenuConfig
import com.hyphenate.easeui.configs.ChatUIKitDetailMenuConfig
import com.hyphenate.easeui.databinding.UikitLayoutGroupDetailsBinding
import com.hyphenate.easeui.common.dialog.SimpleListSheetDialog
import com.hyphenate.easeui.common.extensions.hasRoute
import com.hyphenate.easeui.feature.contact.ChatUIKitContactCheckActivity
import com.hyphenate.easeui.feature.group.adapter.ChatUIKitGroupDetailMemberAdapter
import com.hyphenate.easeui.feature.group.interfaces.IUIKitGroupResultView
import com.hyphenate.easeui.feature.chat.enums.ChatUIKitType
import com.hyphenate.easeui.feature.search.ChatUIKitSearchActivity
import com.hyphenate.easeui.feature.search.ChatUIKitSearchType
import com.hyphenate.easeui.interfaces.ChatUIKitGroupListener
import com.hyphenate.easeui.interfaces.OnMenuItemClickListener
import com.hyphenate.easeui.interfaces.SimpleListSheetItemClickListener
import com.hyphenate.easeui.model.ChatUIKitEvent
import com.hyphenate.easeui.model.ChatUIKitMenuItem
import com.hyphenate.easeui.model.ChatUIKitProfile
import com.hyphenate.easeui.model.ChatUIKitUser
import com.hyphenate.easeui.provider.getSyncProfile
import com.hyphenate.easeui.viewmodel.group.ChatUIKitGroupViewModel
import com.hyphenate.easeui.viewmodel.group.IGroupRequest
import com.hyphenate.easeui.widget.ChatUIKitSwitchItemView
import kotlinx.coroutines.launch

open class ChatUIKitGroupDetailActivity:ChatUIKitBaseActivity<UikitLayoutGroupDetailsBinding>(),
    ChatUIKitSwitchItemView.OnCheckedChangeListener, View.OnClickListener,
    IUIKitGroupResultView, OnMenuItemClickListener {
    private var group: ChatGroup? = null
    protected var groupId: String? = null
    private var dialog: SimpleListSheetDialog? = null
    private var groupViewModel: IGroupRequest? = null
    private var memberAvatarAdapter: ChatUIKitGroupDetailMemberAdapter? = null
    private var groupAnnouncement: String = ""
    private var groupNickname: String = ""
    private var memberList: MutableList<ChatUIKitUser> = mutableListOf()

    private fun isOwner() = group?.isOwner() == true
    private fun isAdmin() = group?.isAdmin() == true
    private fun isManager() = isOwner() || isAdmin()

    companion object {
        private const val TAG = "ChatUIKitGroupDetailActivity"
        private const val KEY_GROUP_INFO = "groupId"

        fun createIntent(
            context: Context,
            groupId: String
        ): Intent {
            val intent = Intent(context, ChatUIKitGroupDetailActivity::class.java)
            intent.putExtra(KEY_GROUP_INFO, groupId)
            ChatUIKitClient.getCustomActivityRoute()?.getActivityRoute(intent.clone() as Intent)?.let {
                if (it.hasRoute()) {
                    return it
                }
            }
            return intent
        }
    }

    private val groupChangeListener = object : ChatUIKitGroupListener() {

        override fun onGroupDestroyed(groupId: String?, groupName: String?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId ){
                finish()
            }
        }

        override fun onSpecificationChanged(group: ChatGroup?) {
            group?.let {
                if (groupId == it.groupId){
                    binding.itemGroupName.tvContent?.text = it.groupName
                }
            }
        }

        override fun onAnnouncementChanged(groupId: String?, announcement: String?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                groupAnnouncement = announcement ?: ""
                updateAnnouncementView()
            }
        }

        override fun onOwnerChanged(groupId: String?, newOwner: String?, oldOwner: String?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                mainScope().launch {
                    updatePermissionView()
                }
            }
        }

        override fun onAdminAdded(groupId: String?, administrator: String?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                mainScope().launch {
                    updatePermissionView()
                }
            }
        }

        override fun onAdminRemoved(groupId: String?, administrator: String?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                mainScope().launch {
                    updatePermissionView()
                }
            }
        }

        override fun onMembersJoined(groupId: String?, members: List<String>?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                mainScope().launch {
                    updateView()
                    loadMemberAvatars()
                }
            }
        }

        override fun onMembersExited(groupId: String?, members: List<String>?) {
            if (this@ChatUIKitGroupDetailActivity.groupId == groupId){
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                mainScope().launch {
                    updateView()
                    loadMemberAvatars()
                }
            }
        }

        override fun onUserRemoved(groupId: String?, groupName: String?) {
            super.onUserRemoved(groupId, groupName)
            if (groupId == this@ChatUIKitGroupDetailActivity.groupId){
                ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.LEAVE.name)
                    .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.LEAVE.name, ChatUIKitEvent.TYPE.GROUP, groupId))
                finish()
            }
        }

    }

    /**
     * The clipboard manager.
     */
    private val clipboard by lazy { getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }

    override fun getViewBinding(inflater: LayoutInflater): UikitLayoutGroupDetailsBinding{
        return UikitLayoutGroupDetailsBinding.inflate(inflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        groupId = intent.getStringExtra(KEY_GROUP_INFO)
        groupId?.let {
            group = ChatClient.getInstance().groupManager().getGroup(it)
        }

        initView()
        initListener()
        initData()
        initEvent()
    }

    override fun onResume() {
        super.onResume()
        fetchGroupNickname()
    }

    protected open fun initView(){
        binding.titleBar.setTitle(getString(R.string.uikit_group_detail_title))
        initMemberAvatarView()
        initSwitch()
        updateView()
    }

    private fun initMemberAvatarView(){
        memberAvatarAdapter = ChatUIKitGroupDetailMemberAdapter(groupId)
        memberAvatarAdapter?.setListener(object : ChatUIKitGroupDetailMemberAdapter.OnMemberActionListener {
            override fun onMemberClick(user: ChatUIKitUser) {
                startActivity(ChatUIKitContactCheckActivity.createIntent(this@ChatUIKitGroupDetailActivity,user))
            }

            override fun onAddMemberClick() {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupMembersListActivity.createIntent(
                            this@ChatUIKitGroupDetailActivity,
                            it, ChatUIKitGroupMemberType.GROUP_MEMBER_ADD)
                    )
                }
            }

            override fun onRemoveMemberClick() {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupMembersListActivity.createIntent(
                            this@ChatUIKitGroupDetailActivity,
                            it, ChatUIKitGroupMemberType.GROUP_MEMBER_REMOVE)
                    )
                }
            }
        })
        binding.rvMemberList.layoutManager = GridLayoutManager(this, 4)
        binding.rvMemberList.adapter = memberAvatarAdapter
    }

    private fun initSwitch(){
        val isSilent = groupId?.let(ChatUIKitClient::checkMutedConversationList) == true
        if (isSilent){
            binding.switchItemDisturb.setChecked(true)
        }else{
            binding.switchItemDisturb.setChecked(false)
        }
        binding.switchItemDisturb.setSwitchTarckDrawable(R.drawable.uikit_switch_track_selector)
        binding.switchItemDisturb.setSwitchThumbDrawable(R.drawable.uikit_switch_thumb_selector)

        val conversation = groupId?.let {
            ChatClient.getInstance().chatManager().getConversation(it, ChatConversationType.GroupChat)
        }
        binding.switchItemPin.setChecked(conversation?.isPinned == true)
        binding.switchItemPin.setSwitchTarckDrawable(R.drawable.uikit_switch_track_selector)
        binding.switchItemPin.setSwitchThumbDrawable(R.drawable.uikit_switch_thumb_selector)

        binding.switchItemAllowInvite.setSwitchTarckDrawable(R.drawable.uikit_switch_track_selector)
        binding.switchItemAllowInvite.setSwitchThumbDrawable(R.drawable.uikit_switch_thumb_selector)
    }

    open fun getDetailItem():MutableList<ChatUIKitMenuItem>?{
        return ChatUIKitDetailMenuConfig(this).getDefaultGroupDetailMenu()
    }

    protected open fun initListener(){
        ChatUIKitClient.addGroupChangeListener(groupChangeListener)
        binding.titleBar.setNavigationOnClickListener {
            mContext.onBackPressed()
        }
        binding.titleBar.setOnMenuItemClickListener { item->
            when(item.itemId){
                R.id.action_more -> {
                    showDialog()
                }
            }
            true
        }
        binding.tvViewAll.setOnClickListener(this)
        binding.searchBar.setOnClickListener(this)
        binding.switchItemDisturb.setOnCheckedChangeListener(this)
        binding.switchItemPin.setOnCheckedChangeListener(this)
        binding.itemClear.setOnClickListener(this)
        binding.itemGroupId.setOnClickListener(this)
        binding.itemGroupName.setOnClickListener(this)
        binding.itemGroupDescribe.setOnClickListener(this)
        binding.itemGroupNickname.setOnClickListener(this)
        binding.itemGroupManagement.setOnClickListener(this)
        binding.itemSearchHistory.setOnClickListener(this)
    }

    protected open fun initEvent() {
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.LEAVE.name).register(this) {
            if (it.isGroupChange && it.message == groupId && !mContext.isFinishing) {
                finish()
            }
        }
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.DESTROY.name).register(this) {
            if (it.isGroupChange && it.message == groupId && !mContext.isFinishing) {
                finish()
            }
        }
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE + ChatUIKitEvent.TYPE.GROUP).register(this) {
            if (it.isGroupChange && it.message == groupId) {
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
                if (it.event == ChatUIKitConstant.EVENT_UPDATE_GROUP_OWNER){
                    updatePermissionView()
                }else if (it.event == ChatUIKitConstant.EVENT_UPDATE_GROUP_ANNOUNCEMENT){
                    groupId?.let { gid -> groupViewModel?.fetchGroupAnnouncement(gid) }
                    updateView()
                }else{
                    updateView()
                }
            }
        }
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.REMOVE + ChatUIKitEvent.TYPE.GROUP + ChatUIKitEvent.TYPE.CONTACT).register(this) {
            if (it.isGroupChange && it.message == groupId) {
                group = ChatClient.getInstance().groupManager().getGroup(groupId)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ChatUIKitClient.removeGroupChangeListener(groupChangeListener)
    }

    protected open fun initData(){
        groupViewModel = ViewModelProvider(this)[ChatUIKitGroupViewModel::class.java]
        groupViewModel?.attachView(this)

        fetchGroupDetail()
        groupId?.let { groupViewModel?.fetchGroupAnnouncement(it) }
        loadMemberAvatars()
        fetchGroupNickname()
    }

    private fun loadMemberAvatars() {
        groupId?.let {
            groupViewModel?.fetchGroupMemberFromService(it)
        }
    }

    private fun fetchGroupDetail() {
        groupId?.let {
            groupViewModel?.fetchGroupDetails(it)
        }
    }

    private fun fetchGroupNickname() {
        groupId?.let {
            groupViewModel?.fetchGroupMemberAllAttributes(
                it,
                mutableListOf(ChatClient.getInstance().currentUser),
                mutableListOf(ChatUIKitConstant.GROUP_MEMBER_ATTRIBUTE_NICKNAME)
            )
        }
    }

    private fun updateView(){
        binding.itemGroupId.tvContent?.text = group?.groupId ?: groupId
        binding.itemGroupName.tvContent?.text = group?.groupName
        updateAnnouncementView()
        updatePermissionView()
    }

    private fun updateAnnouncementView() {
        binding.itemGroupDescribe.tvContent?.text = groupAnnouncement
    }

    /**
     * Update the views whose visibility depends on the current user's role:
     * 1. Member area: the add/remove buttons are only visible to the group owner/admins.
     * 2. Group management section: only visible to the group owner/admins.
     * 3. Allow members to invite others: only visible to the owner of a private group.
     */
    private fun updatePermissionView(){
        // Member area: add/remove actions.
        memberAvatarAdapter?.setActionsVisible(isManager(), isManager())

        // Group management entrance, only visible to the group owner/admins.
        binding.itemGroupManagement.visibility = if (isManager()) View.VISIBLE else View.GONE

        // Allow members to invite others, only visible to the owner of a private group.
        binding.switchItemAllowInvite.visibility =
            if (isOwner() && group?.isPublic == false && group?.isDisabled == false) {
                View.VISIBLE
            } else {
                View.GONE
            }
        // Refresh the switch without triggering the checked change listener.
        binding.switchItemAllowInvite.setOnCheckedChangeListener(null)
        binding.switchItemAllowInvite.setChecked(group?.isMemberAllowToInvite == true)
        binding.switchItemAllowInvite.setOnCheckedChangeListener(this)
    }

    override fun onCheckedChanged(buttonView: ChatUIKitSwitchItemView?, isChecked: Boolean) {
        when(buttonView?.id) {
            R.id.switch_item_disturb -> {
                groupId?.let {
                    if (isChecked){
                        groupViewModel?.makeSilentModeForConversation(it,ChatConversationType.GroupChat)
                    }else{
                        groupViewModel?.cancelSilentForConversation(it,ChatConversationType.GroupChat)
                    }
                }
            }
            R.id.switch_item_pin -> {
                groupId?.let {
                    groupViewModel?.pinGroupConversation(it, isChecked)
                }
            }
            R.id.switch_item_allow_invite -> {
                groupId?.let {
                    groupViewModel?.updateGroupAllowInvites(it, isChecked)
                }
            }
        }
    }

    override fun onClick(v: View?) {
        when(v?.id){
            R.id.item_clear -> {
                val dialog = CustomDialog(
                    context = this@ChatUIKitGroupDetailActivity,
                    title = resources.getString(R.string.uikit_dialog_clear),
                    isEditTextMode = false,
                    onLeftButtonClickListener = {

                    },
                    onRightButtonClickListener = {
                        groupViewModel?.clearConversationMessage(groupId)
                    }
                )
                dialog.show()
            }
            R.id.tv_view_all -> {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupMembersListActivity.createIntent(
                            context = this,
                            groupId = it,
                        )
                    )
                }
            }
            R.id.search_bar -> {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupMembersListActivity.createIntent(
                            context = this,
                            groupId = it,
                        )
                    )
                }
            }
            R.id.item_group_id -> {
                copyGroupId()
            }
            R.id.item_group_name -> {
                if (isOwner()){
                    groupId?.let {
                        startActivity(ChatUIKitGroupDetailEditActivity.createIntent(
                            this,it,EditType.ACTION_EDIT_GROUP_NAME)
                        )
                    }
                }else{
                    showToast(R.string.uikit_group_detail_owner_edit_only)
                }
            }
            R.id.item_group_describe -> {
                if (isManager()){
                    groupId?.let {
                        startActivity(ChatUIKitGroupDetailEditActivity.createIntent(
                            this,it,EditType.ACTION_EDIT_GROUP_ANNOUNCEMENT)
                        )
                    }
                }else{
                    showToast(R.string.uikit_group_detail_admin_edit_only)
                }
            }
            R.id.item_search_history -> {
                groupId?.let {
                    mContext.startActivity(ChatUIKitSearchActivity.createIntent(mContext, ChatUIKitSearchType.MESSAGE,it))
                }
            }
            R.id.item_group_nickname -> {
                groupId?.let {
                    startActivity(ChatUIKitGroupDetailEditActivity.createIntent(
                        this, it, EditType.ACTION_EDIT_GROUP_ATTRIBUTE, nickname = groupNickname)
                    )
                }
            }
            R.id.item_group_management -> {
                groupId?.let {
                    startActivity(
                        ChatUIKitGroupManagementActivity.createIntent(
                            this@ChatUIKitGroupDetailActivity,
                            it
                        )
                    )
                }
            }
            else -> {}
        }
    }

    open fun copyGroupId(){
        val id = group?.groupId ?: groupId
        if (!id.isNullOrEmpty()) {
            clipboard.setPrimaryClip(ClipData.newPlainText(null, id))
        }
    }

    open fun getBottomSheetMenu(): MutableList<ChatUIKitMenuItem>?{
        val mutableListOf = if (group?.isOwner() == true){
            ChatUIKitBottomMenuConfig(this).getDefaultGroupOwnerBottomSheetMenu()
        }else{
            ChatUIKitBottomMenuConfig(this).getDefaultGroupBottomSheetMenu()
        }
        return mutableListOf
    }

    private fun showDialog(){
        val context = this@ChatUIKitGroupDetailActivity
        dialog = SimpleListSheetDialog(
            context = context,
            itemList = getBottomSheetMenu(),
            itemListener = object : SimpleListSheetItemClickListener {
                override fun onItemClickListener(position: Int, menu: ChatUIKitMenuItem) {
                    simpleMenuItemClickListener(position, menu)
                    dialog?.dismiss()
                }
            })
        supportFragmentManager.let { dialog?.show(it,"group_more_dialog") }
    }

    open fun simpleMenuItemClickListener(position: Int,menu: ChatUIKitMenuItem){
        when(menu.menuId){
            R.id.bottom_sheet_item_change_owner -> {
                if (group?.isOwner() == true){
                    changeOwner()
                }
            }
            R.id.bottom_sheet_item_destroy_group -> {
                leaveOrDestroy()
            }
            R.id.bottom_sheet_item_leave_group -> {
                leaveOrDestroy()
            }
            else -> {}
        }
    }

    open fun changeOwner(){
        groupId?.let {
            startActivity(ChatUIKitGroupMembersListActivity.createIntent(
                this@ChatUIKitGroupDetailActivity,
                it, ChatUIKitGroupMemberType.GROUP_MEMBER_CHANGE_OWNER)
            )
        }
    }

    open fun leaveOrDestroy(){
        val dialogDelete = CustomDialog(
            context = this@ChatUIKitGroupDetailActivity,
            title = resources.getString(
                if (group?.isOwner() == true) R.string.uikit_group_detail_leave_dialog_destroy else
                    R.string.uikit_group_detail_leave_dialog
            ),
            subtitle = resources.getString(
                if (group?.isOwner() == true) R.string.uikit_group_detail_leave_dialog_owner_des
                else R.string.uikit_group_detail_leave_dialog_des),
            isEditTextMode = false,
            onLeftButtonClickListener = {
                dialog?.dismiss()
            },
            onRightButtonClickListener = {
                groupId?.let {
                    if (group?.isOwner() == true){
                        groupViewModel?.destroyChatGroup(it)
                    }else{
                        groupViewModel?.leaveChatGroup(it)
                    }
                }
                dialog?.dismiss()
            }
        )
        dialogDelete.show()
    }

    override fun fetchGroupDetailSuccess(group: ChatGroup) {
        this.group = group
        updateView()
        ChatUIKitFlowBus.withStick<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.UPDATE.name, ChatUIKitEvent.TYPE.GROUP, groupId))
    }

    override fun fetchGroupMemberSuccess(user: List<ChatUIKitUser>) {
        memberList = user.toMutableList()
        // The SDK member endpoint excludes the owner and administrators,
        // so prepend them to align with the iOS member preview.
        val merged = mutableListOf<ChatUIKitUser>()
        group?.let { g ->
            val managerIds = mutableListOf<String>()
            g.owner?.takeIf { it.isNotEmpty() }?.let { managerIds.add(it) }
            g.adminList?.forEach { admin ->
                if (admin.isNotEmpty() && !managerIds.contains(admin)) managerIds.add(admin)
            }
            managerIds.forEach { id ->
                if (memberList.none { it.userId == id }) {
                    val profile = groupId?.let { gid -> ChatUIKitProfile.getGroupMember(gid, id) }
                    merged.add(profile?.toUser() ?: ChatUIKitUser(id))
                }
            }
        }
        merged.addAll(memberList)
        memberAvatarAdapter?.updateData(merged.take(10), isManager(), isManager())
    }

    override fun fetchGroupAnnouncementSuccess(announcement: String) {
        groupAnnouncement = announcement
        updateAnnouncementView()
    }

    override fun getGroupMemberAllAttributesSuccess(
        userId: List<String>,
        attributes: MutableMap<String, MutableMap<String, String>>
    ) {
        val selfId = ChatClient.getInstance().currentUser
        groupNickname = attributes[selfId]?.get(ChatUIKitConstant.GROUP_MEMBER_ATTRIBUTE_NICKNAME) ?: ""
        binding.itemGroupNickname.tvContent?.text = groupNickname
    }

    override fun updateGroupAnnouncementSuccess() {
        groupId?.let { groupViewModel?.fetchGroupAnnouncement(it) }
        ChatUIKitFlowBus.withStick<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.UPDATE.name, ChatUIKitEvent.TYPE.GROUP, groupId))
    }

    override fun pinGroupConversationSuccess(isPinned: Boolean) {
        ChatUIKitFlowBus.withStick<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.UPDATE.name, ChatUIKitEvent.TYPE.CONVERSATION, groupId))
    }

    override fun updateGroupAllowInvitesSuccess(allowInvites: Boolean) {
        group = groupId?.let { ChatClient.getInstance().groupManager().getGroup(it) }
        updatePermissionView()
    }

    override fun updateGroupAllowInvitesFail(code: Int, error: String?) {
        ChatLog.e(TAG,"updateGroupAllowInvitesFail $code $error")
        updatePermissionView()
    }

    override fun setChatGroupAdminSuccess(group: ChatGroup) {
        this.group = group
        updateView()
    }

    override fun fetchGroupDetailFail(code: Int, error: String) {
        ChatLog.e(TAG,"fetchGroupDetailFail $code $error")
    }

    override fun leaveChatGroupSuccess() {
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.LEAVE.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.LEAVE.name, ChatUIKitEvent.TYPE.GROUP, groupId))
        finish()
    }

    override fun leaveChatGroupFail(code: Int, error: String) {
        ChatLog.e(TAG,"leaveChatGroupFail $code $error")
    }

    override fun destroyChatGroupSuccess() {
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.DESTROY.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.DESTROY.name, ChatUIKitEvent.TYPE.GROUP, groupId))
        finish()
    }

    override fun destroyChatGroupFail(code: Int, error: String) {
        ChatLog.e(TAG,"destroyChatGroupFail $code $error")
    }

    override fun clearConversationByGroupSuccess(conversationId: String?) {
        ChatUIKitFlowBus.with<ChatUIKitEvent>(ChatUIKitEvent.EVENT.REMOVE.name)
            .post(lifecycleScope, ChatUIKitEvent(ChatUIKitEvent.EVENT.REMOVE.name, ChatUIKitEvent.TYPE.CONVERSATION, conversationId))
    }

    override fun clearConversationByGroupFail(code: Int, error: String?) {
        ChatLog.e(TAG,"deleteConversationByGroupFail $code $error")
    }

    override fun makeSilentForGroupSuccess(silentResult: ChatSilentModeResult) {
        ChatUIKitFlowBus.withStick<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE.name)
            .post(mContext.mainScope()
                , ChatUIKitEvent(ChatUIKitEvent.EVENT.UPDATE.name
                    , ChatUIKitEvent.TYPE.SILENT, groupId))
    }

    override fun makeSilentForGroupFail(
        code: Int,
        error: String?
    ) {
        ChatLog.e(TAG,"makeSilentForGroupFail $code $error")
    }

    override fun cancelSilentForGroupSuccess() {
        ChatUIKitFlowBus.withStick<ChatUIKitEvent>(ChatUIKitEvent.EVENT.UPDATE.name)
            .post(mContext.mainScope()
                , ChatUIKitEvent(ChatUIKitEvent.EVENT.UPDATE.name
                    , ChatUIKitEvent.TYPE.CONVERSATION, groupId))
    }

    override fun cancelSilentForGroupFail(code: Int, error: String?) {
        ChatLog.e(TAG,"cancelSilentForGroupFail $code $error")
    }

    override fun onMenuItemClick(item: ChatUIKitMenuItem?, position: Int): Boolean {
        item?.let {menu->
            when(menu.menuId){
                R.id.extend_item_message -> {
                    groupId?.let {
                        UIKitChatActivity.actionStart(mContext, it, ChatUIKitType.GROUP_CHAT)
                    }
                }
                R.id.extend_item_search -> {
                    groupId?.let {
                        mContext.startActivity(ChatUIKitSearchActivity.createIntent(mContext, ChatUIKitSearchType.MESSAGE,it))
                    }
                }
                else -> {}
            }
            return true
        }
        return false
    }
}
