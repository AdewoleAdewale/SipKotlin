package com.sipcore.mobile

data class GroupUi(
    val id: Long,
    val name: String,
    val memberCount: Int = 0
)

data class GroupMemberUi(
    val extension: String,
    val displayName: String
)