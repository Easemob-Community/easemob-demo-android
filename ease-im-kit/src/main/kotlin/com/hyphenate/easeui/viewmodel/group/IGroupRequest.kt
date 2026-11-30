package com.hyphenate.easeui.viewmodel.group

import com.hyphenate.easeui.common.ChatConversationType
import com.hyphenate.easeui.common.ChatGroupConfigs
import com.hyphenate.easeui.viewmodel.IAttachView

interface IGroupRequest : IAttachView {
    /**
     * load local group list
     */
    fun loadLocalJoinedGroupData()

    /**
     * Create Group
     * @param groupName
     * @param avatar
     * @param desc
     * @param members
     * @param reason
     * @param configs
     */
    fun createGroup(
        groupName:String,
        avatar:String,
        desc:String,
        members:MutableList<String>,
        reason:String,
        configs:ChatGroupConfigs,
    )

    /**
     * Get Group Details
     * @param groupId
     */
    fun fetchGroupDetails(groupId:String)

    /**
     * Get Group Member
     * @param groupId
     */
    fun fetchGroupMemberFromService(groupId:String)

    /**
     * Load local member
     * @param groupId
     */
    fun loadLocalMember(groupId:String)

    /**
     * Add group members
     * @param groupId
     * @param members
     */
    fun addGroupMember(
        groupId: String,
        members: MutableList<String>,
    )

    /**
     * Remove group members
     * @param groupId
     * @param members
     */
    fun removeGroupMember(
        groupId: String,
        members: MutableList<String>,
    )

    /**
     * Leave Group
     * @param groupId
     */
    fun leaveChatGroup(groupId:String)

    /**
     * Destroy Group
     * @param groupId
     */
    fun destroyChatGroup(groupId:String)

    /**
     * Change Group Name
     * @param groupId
     * @param newName
     */
    fun changeChatGroupName(
        groupId: String,
        newName: String,
    )

    /**
     * Change Group Description
     * @param groupId
     * @param description
     */
    fun changeChatGroupDescription(
        groupId: String,
        description: String,
    )

    /**
     * Change Group Owner
     * @param groupId
     * @param newOwner
     */
    fun changeChatGroupOwner(
        groupId: String,
        newOwner: String,
    )

    /**
     * Set or cancel group admin
     * @param groupId
     * @param memberId
     * @param isAdmin Whether to set the member as an admin.
     */
    fun setChatGroupAdmin(
        groupId: String,
        memberId: String,
        isAdmin: Boolean,
    )

    /**
     * Update group announcement
     * @param groupId
     * @param announcement
     */
    fun updateGroupAnnouncement(
        groupId: String,
        announcement: String,
    )

    /**
     * Fetch group announcement
     * @param groupId
     */
    fun fetchGroupAnnouncement(groupId: String)

    /**
     * Pin or unpin the group conversation.
     * @param conversationId The conversation id.
     * @param isPinned Whether to pin the conversation.
     */
    fun pinGroupConversation(conversationId: String, isPinned: Boolean)

    /**
     * Update whether group members are allowed to invite users to the group.
     * @param groupId The group id.
     * @param allowInvites Whether members are allowed to invite users.
     */
    fun updateGroupAllowInvites(groupId: String, allowInvites: Boolean)

    /**
     * Get Group member attributes
     * @param groupId
     * @param userList
     * @param keyList
     */
    fun fetchGroupMemberAllAttributes(
        groupId: String,
        userList: List<String>,
        keyList: List<String>,
    )

    /**
     * set Group member attributes
     * @param groupId
     * @param userId
     * @param attribute
     */
    fun setGroupMemberAttributes(
        groupId: String,
        userId: String,
        attribute:MutableMap<String,String>
    )

    /**
     * fetch Group member info
     * @param members
     */
    fun fetchMemberInfo(
        groupId: String?,
        members: List<String>?
    )

    /**
     * Clears all the messages of the specified conversation.
     * @param conversationId The conversation ID.
     */
    fun clearConversationMessage(conversationId: String?)

    /**
     * Set the DND of the conversation.
     */
    fun makeSilentModeForConversation(conversationId: String,conversationType:ChatConversationType)

    /**
     * Cancel conversation do not disturb
     */
    fun cancelSilentForConversation(conversationId: String,conversationType:ChatConversationType)

    /**
     *  Changes the name of the message thread.
     */
    fun updateChatThreadName(chatThreadId: String, chatThreadName: String){}
}