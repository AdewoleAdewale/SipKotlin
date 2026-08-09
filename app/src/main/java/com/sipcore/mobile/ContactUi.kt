package com.sipcore.mobile

data class ContactUi(
    val extension: String,
    val displayName: String,
    val isOnline: Boolean = false,
    val status: String = "Unknown",
    val companyId: Int = 0,
    val companyName: String = "",
    val isExternal: Boolean = false,
    val canCall: Boolean = true,
    val canMessage: Boolean = true,
    val canViewPresence: Boolean = true,
    val canUseWorkDesk: Boolean = true,
    val email: String? = null,
    val lastSeenUtc: String? = null,
)

data class PhoneContactUi(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val normalizedNumber: String = ""
)