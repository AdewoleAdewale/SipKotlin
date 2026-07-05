package com.sipcore.mobile

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val extension: String,
    val lastMessage: String,
    val lastMessageAt: Long,
    val unreadCount: Int = 0
)