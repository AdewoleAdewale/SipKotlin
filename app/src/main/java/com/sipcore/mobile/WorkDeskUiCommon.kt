package com.sipcore.mobile

import androidx.compose.ui.graphics.Color

data class WorkDeskChipStyle(
    val backgroundColor: Color,
    val textColor: Color
)

fun workDeskStatusStyle(status: String): WorkDeskChipStyle {
    return when (status.trim().lowercase()) {
        "pending" -> WorkDeskChipStyle(Color(0xFFFFF3E0), Color(0xFFE67700))
        "in progress" -> WorkDeskChipStyle(Color(0xFFEAF2FF), SIPCoreColors.Primary)
        "completed" -> WorkDeskChipStyle(Color(0xFFE8F5E9), Color(0xFF2E7D32))
        "overdue" -> WorkDeskChipStyle(Color(0xFFFFEBEE), Color(0xFFD32F2F))
        "pending approval",
        "pendingapproval" -> WorkDeskChipStyle(Color(0xFFF3E5F5), Color(0xFF7B1FA2))
        "on hold" -> WorkDeskChipStyle(Color(0xFFF0F4FA), SIPCoreColors.DarkBlue)
        else -> WorkDeskChipStyle(Color(0xFFEAF2FF), SIPCoreColors.Primary)
    }
}

fun workDeskPriorityStyle(priority: String): WorkDeskChipStyle {
    return when (priority.trim().lowercase()) {
        "low" -> WorkDeskChipStyle(Color(0xFFE8F8F0), Color(0xFF138A4B))
        "normal" -> WorkDeskChipStyle(Color(0xFFEAF2FF), SIPCoreColors.Primary)
        "high" -> WorkDeskChipStyle(Color(0xFFFFF3E0), Color(0xFFE67700))
        "critical",
        "urgent" -> WorkDeskChipStyle(Color(0xFFFFEAEA), Color(0xFFD32F2F))
        else -> WorkDeskChipStyle(Color(0xFFF0F4FA), SIPCoreColors.DarkBlue)
    }
}
