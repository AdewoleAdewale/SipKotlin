package com.sipcore.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ConversationSummaryCard(
    messages: List<MailMessageDetailDto>
) {
    val participants =
        messages
            .map { it.fromEmail.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .size

    val messageCount = messages.size

    val attachmentCount =
        messages.sumOf { it.attachments.size }

    val latestReply =
        messages
            .maxByOrNull { it.receivedAtUtc ?: "" }
            ?.receivedAtUtc
            ?: "No date"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Conversation Summary",
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryChip(
                    label = "Participants",
                    value = participants.toString(),
                    icon = Icons.Default.Group,
                    modifier = Modifier.weight(1f)
                )

                SummaryChip(
                    label = "Messages",
                    value = messageCount.toString(),
                    icon = Icons.Default.Email,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryChip(
                    label = "Attachments",
                    value = attachmentCount.toString(),
                    icon = Icons.Default.AttachFile,
                    modifier = Modifier.weight(1f)
                )

                SummaryChip(
                    label = "Latest",
                    value = formatConversationDate(latestReply),
                    icon = Icons.Default.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                icon,
                contentDescription = null,
                tint = SIPCoreColors.Primary
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = value,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = label,
                color = SIPCoreColors.TextSecondary
            )
        }
    }
}

private fun formatConversationDate(value: String): String {
    if (value.isBlank() || value == "No date") return "No date"

    return value
        .replace("T", "\n")
        .take(16)
}