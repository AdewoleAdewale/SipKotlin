package com.sipcore.mobile

data class CallLogUi(
    val number: String,
    val time: Long,
    val isIncoming: Boolean,
    val isMissed: Boolean,
    val durationSeconds: Int
)