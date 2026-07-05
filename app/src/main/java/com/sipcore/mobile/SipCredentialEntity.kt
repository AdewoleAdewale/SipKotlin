package com.sipcore.mobile

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sip_credentials")
data class SipCredentialEntity(
    @PrimaryKey val id: Int = 1,
    val extension: String,
    val password: String,
    val domain: String
)

@Entity(tableName = "contact_groups")
data class ContactGroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_contacts")
data class LocalContactEntity(
    @PrimaryKey
    val extension: String,
    val displayName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "contact_group_members",
    primaryKeys = ["groupId", "extension"]
)
data class ContactGroupMemberEntity(
    val groupId: Long,
    val extension: String
)