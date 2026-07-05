package com.sipcore.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmailAiAssistantCard(
    enabled: Boolean,
    loading: Boolean,
    summary: String,
    actionItems: List<String>,
    suggestedReply: String,
    onSummarize: () -> Unit,
    onExtractActionItems: () -> Unit,
    onSuggestReply: () -> Unit,
    onDetectMeeting: () -> Unit,
    onCreateTasksFromActions: (List<String>) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SIPCore AI Assistant",
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Summarize, extract actions, draft replies and detect meetings.",
                        color = SIPCoreColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiActionChip(
                    text = "Summary",
                    icon = Icons.Default.Summarize,
                    enabled = enabled && !loading,
                    onClick = onSummarize
                )

                AiActionChip(
                    text = "Actions",
                    icon = Icons.Default.Assignment,
                    enabled = enabled && !loading,
                    onClick = onExtractActionItems
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiActionChip(
                    text = "Reply",
                    icon = Icons.Default.Email,
                    enabled = enabled && !loading,
                    onClick = onSuggestReply
                )

                AiActionChip(
                    text = "Meeting",
                    icon = Icons.Default.Event,
                    enabled = enabled && !loading,
                    onClick = onDetectMeeting
                )
            }

            if (summary.isNotBlank()) {
                Spacer(Modifier.height(14.dp))

                AiResultSection(
                    title = "Summary",
                    body = summary
                )
            }

            if (actionItems.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Action Items",
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                actionItems.forEachIndexed { index, item ->
                    Text(
                        text = "${index + 1}. $item",
                        color = SIPCoreColors.TextPrimary
                    )
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { onCreateTasksFromActions(actionItems) },
                    enabled = enabled && !loading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create WorkDesk Tasks")
                }
            }

            if (suggestedReply.isNotBlank()) {
                Spacer(Modifier.height(14.dp))

                AiResultSection(
                    title = "Suggested Reply",
                    body = suggestedReply
                )
            }
        }
    }
}

@Composable
private fun AiActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    AssistChip(
        enabled = enabled,
        onClick = onClick,
        leadingIcon = {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        label = {
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = Color(0xFFF4F7FB),
            labelColor = SIPCoreColors.DarkBlue,
            leadingIconContentColor = SIPCoreColors.DarkBlue,
            disabledContainerColor = Color(0xFFE0E0E0),
            disabledLabelColor = SIPCoreColors.TextSecondary,
            disabledLeadingIconContentColor = SIPCoreColors.TextSecondary
        )
    )
}

@Composable
private fun AiResultSection(
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = body,
                color = SIPCoreColors.TextPrimary
            )
        }
    }
}