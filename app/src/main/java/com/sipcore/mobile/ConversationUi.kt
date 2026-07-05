package com.sipcore.mobile

data class ConversationUi(
    val extension: String,
    val lastMessage: String,
    val lastMessageAt: Long,
    val unreadCount: Int = 0,
    val isOnline: Boolean = false,
    val status: String = "Unknown",
    val companyId: Int = 0,
    val companyName: String = "",
    val isExternal: Boolean = false,
    val lastMessageTime: Long = 0L
)