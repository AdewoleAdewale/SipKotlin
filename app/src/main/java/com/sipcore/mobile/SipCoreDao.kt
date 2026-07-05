package com.sipcore.mobile

import androidx.room.*

@Dao
interface SipCoreDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCredentials(credentials: SipCredentialEntity)

    @Query("SELECT * FROM sip_credentials WHERE id = 1 LIMIT 1")
    suspend fun getCredentials(): SipCredentialEntity?

    @Query("DELETE FROM sip_credentials")
    suspend fun clearCredentials()

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY sentAt ASC")
    suspend fun getMessages(conversationId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConversation(conversation: ConversationEntity)

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    suspend fun getConversations(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE extension = :extension LIMIT 1")
    suspend fun getConversationByExtension(extension: String): ConversationEntity?

    @Query("UPDATE conversations SET unreadCount = 0 WHERE extension = :extension")
    suspend fun markConversationRead(extension: String)

    @Insert
    suspend fun insertCallLog(log: CallLogEntity)

    @Query("SELECT * FROM call_logs ORDER BY time DESC")
    suspend fun getCallLogs(): List<CallLogEntity>

    @Insert
    suspend fun createGroup(group: ContactGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLocalContact(contact: LocalContactEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addContactToGroup(member: ContactGroupMemberEntity)

    @Query("DELETE FROM contact_group_members WHERE groupId = :groupId AND extension = :extension")
    suspend fun removeContactFromGroup(groupId: Long, extension: String)

    @Query("SELECT * FROM contact_groups ORDER BY name ASC")
    suspend fun getGroups(): List<ContactGroupEntity>

    @Query("SELECT * FROM local_contacts ORDER BY displayName ASC")
    suspend fun getLocalContacts(): List<LocalContactEntity>

    @Query("""
    SELECT c.* FROM local_contacts c
    INNER JOIN contact_group_members m ON c.extension = m.extension
    WHERE m.groupId = :groupId
    ORDER BY c.displayName ASC
""")
    suspend fun getContactsInGroup(groupId: Long): List<LocalContactEntity>

    @Query("UPDATE chat_messages SET isDeleted = 1 WHERE messageId = :messageId")
    suspend fun markMessageDeleted(messageId: String)

    @Query("UPDATE chat_messages SET reaction = :reaction WHERE messageId = :messageId")
    suspend fun updateMessageReaction(
        messageId: String,
        reaction: String?
    )


    @Query("UPDATE chat_messages SET status = :status WHERE messageId = :messageId")
    suspend fun updateMessageStatus(
        messageId: String,
        status: String
    )

    @Query("SELECT * FROM chat_messages WHERE messageId = :messageId LIMIT 1")
    suspend fun getMessageByMessageId(
        messageId: String
    ): ChatMessageEntity?

    @Query("""
    UPDATE chat_messages
    SET
        body = :body,
        status = :status,
        isDeleted = :isDeleted,
        reaction = :reaction,
        replyToId = :replyToId,
        replyPreview = :replyPreview
    WHERE messageId = :messageId
""")
    suspend fun updateMessageFromMiddleware(
        messageId: String,
        body: String,
        status: String,
        isDeleted: Boolean,
        reaction: String?,
        replyToId: String?,
        replyPreview: String?
    )

    @Query("DELETE FROM call_logs")
    suspend fun clearCallLogs()

    @Query("""
    SELECT * FROM chat_messages
    WHERE sender = :sender
    AND body = :body
    AND sentAt >= :afterTime
    LIMIT 1
""")
    suspend fun getRecentDuplicateMessage(
        sender: String,
        body: String,
        afterTime: Long
    ): ChatMessageEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(
        message: ChatMessageEntity
    )


}