package com.sipcore.mobile

import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val extension: String,
    val body: String,
    val isMine: Boolean,
    val time: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.Sent,

    val isDeleted: Boolean = false,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val reaction: String? = null
)

enum class MessageStatus {
    Sending,
    Sent,
    Delivered,
    Read,
    Failed
}