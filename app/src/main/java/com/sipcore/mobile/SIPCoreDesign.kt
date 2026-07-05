package com.sipcore.mobile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object SIPCoreColors {
    val Primary = Color(0xFF0057B8)
    val DarkBlue = Color(0xFF002E6D)
    val Background = Color(0xFFF4FDFF)
    val Card = Color.White
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF6B7280)
    val Border = Color(0xFFD1D5DB)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFDC2626)
}

object SIPCoreDimens {
    val PagePadding = 20.dp
    val CardRadius = 18.dp
    val ButtonRadius = 16.dp
}

data class PriorityChipStyle(
    val backgroundColor: Color,
    val textColor: Color
)

fun priorityChipStyle(priority: String): PriorityChipStyle {
    return when (priority.trim().lowercase()) {
        "low" -> PriorityChipStyle(
            backgroundColor = Color(0xFFE8F8F0),
            textColor = Color(0xFF138A4B)
        )

        "normal" -> PriorityChipStyle(
            backgroundColor = Color(0xFFEAF2FF),
            textColor = SIPCoreColors.Primary
        )

        "high" -> PriorityChipStyle(
            backgroundColor = Color(0xFFFFF3E0),
            textColor = Color(0xFFE67700)
        )

        "critical",
        "urgent" -> PriorityChipStyle(
            backgroundColor = Color(0xFFFFEAEA),
            textColor = Color(0xFFD32F2F)
        )

        else -> PriorityChipStyle(
            backgroundColor = Color(0xFFF0F4FA),
            textColor = SIPCoreColors.DarkBlue
        )
    }
}
