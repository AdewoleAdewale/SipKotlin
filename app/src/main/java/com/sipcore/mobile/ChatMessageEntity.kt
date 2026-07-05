package com.sipcore.mobile

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "chat_messages",
    indices = [
        Index(
            value = ["messageId"],
            unique = true
        )
    ]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val conversationId: String,
    val sender: String,
    val body: String,
    val isMine: Boolean,
    val sentAt: Long = System.currentTimeMillis(),
    val status: String = "Sent",

    val messageId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false,
    val reaction: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null
)



