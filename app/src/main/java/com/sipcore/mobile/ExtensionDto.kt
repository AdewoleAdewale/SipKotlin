package com.sipcore.mobile

data class ExtensionDto(
    val id: Int = 0,
    val outboundNumber: String? = null,
    val number: String? = null,
    val userId: String? = null,
    val companyId: Int = 0,
    val companyName: String? = null,
    val sipUsername: String? = null,
    val createdAt: String? = null,

    val email: String? = null,
    val lastSeenUtc: String? = null,

    val extension: String,
    val name: String? = null,
    val isOnline: Boolean = false,
    val status: String? = null,

    val isExternal: Boolean = false,
    val canCall: Boolean = true,
    val canMessage: Boolean = true,
    val canViewPresence: Boolean = true,
    val canUseWorkDesk: Boolean = true
)