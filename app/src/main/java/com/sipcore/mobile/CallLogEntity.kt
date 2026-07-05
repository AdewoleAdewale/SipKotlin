package com.sipcore.mobile

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val time: Long = System.currentTimeMillis(),
    val isIncoming: Boolean,
    val isMissed: Boolean,
    val durationSeconds: Int = 0
)