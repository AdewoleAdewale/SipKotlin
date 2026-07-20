package com.sipcore.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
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
    meetingDetected: Boolean = false,
    meetingTitle: String = "",
    meetingTime: String = "",
    onSummarize: () -> Unit,
    onExtractActionItems: () -> Unit,
    onSuggestReply: () -> Unit,
    onDetectMeeting: () -> Unit,
    onCreateWorkDeskTask: (
        summary: String,
        actionItems: List<String>
    ) -> Unit,
    onUseSuggestedReply: (String) -> Unit
) {
    val cleanSummary = summary.trim()

    val cleanActionItems =
        actionItems
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    val cleanSuggestedReply =
        suggestedReply.trim()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )

                Spacer(
                    modifier = Modifier.width(8.dp)
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {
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

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            if (loading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiActionChip(
                    text = "Summary",
                    icon = Icons.Default.Summarize,
                    enabled = enabled && !loading,
                    onClick = onSummarize,
                    modifier = Modifier.weight(1f)
                )

                AiActionChip(
                    text = "Actions",
                    icon = Icons.Default.Assignment,
                    enabled = enabled && !loading,
                    onClick = onExtractActionItems,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiActionChip(
                    text = "Reply",
                    icon = Icons.Default.Email,
                    enabled = enabled && !loading,
                    onClick = onSuggestReply,
                    modifier = Modifier.weight(1f)
                )

                AiActionChip(
                    text = "Meeting",
                    icon = Icons.Default.Event,
                    enabled = enabled && !loading,
                    onClick = onDetectMeeting,
                    modifier = Modifier.weight(1f)
                )
            }

            if (cleanSummary.isNotBlank()) {
                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                AiResultSection(
                    title = "Summary",
                    body = cleanSummary
                )
            }

            if (cleanActionItems.isNotEmpty()) {
                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                Text(
                    text = "Action Items",
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold
                )

                Spacer(
                    modifier = Modifier.height(6.dp)
                )

                cleanActionItems.forEachIndexed { index, item ->
                    Text(
                        text = "${index + 1}. $item",
                        color = SIPCoreColors.TextPrimary
                    )

                    if (index < cleanActionItems.lastIndex) {
                        Spacer(
                            modifier = Modifier.height(5.dp)
                        )
                    }
                }

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                Button(
                    onClick = {
                        onCreateWorkDeskTask(
                            cleanSummary,
                            cleanActionItems
                        )
                    },
                    enabled =
                        enabled &&
                                !loading &&
                                cleanActionItems.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text = "Create WorkDesk Task",
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "The action items will open as editable checklist items before the task is created.",
                    modifier = Modifier.padding(top = 6.dp),
                    color = SIPCoreColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (cleanSuggestedReply.isNotBlank()) {
                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                AiResultSection(
                    title = "Suggested Reply",
                    body = cleanSuggestedReply
                )

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                Button(
                    onClick = {
                        onUseSuggestedReply(
                            cleanSuggestedReply
                        )
                    },
                    enabled =
                        enabled &&
                                !loading &&
                                cleanSuggestedReply.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text = "Use Suggested Reply",
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "The reply will open in the compose page so it can be reviewed and edited before sending.",
                    modifier = Modifier.padding(top = 6.dp),
                    color = SIPCoreColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (meetingDetected) {
                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF4F7FB)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = SIPCoreColors.Primary
                            )

                            Spacer(
                                modifier = Modifier.width(8.dp)
                            )

                            Text(
                                text = "Meeting Detected",
                                color = SIPCoreColors.DarkBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text =
                                meetingTitle
                                    .trim()
                                    .ifBlank {
                                        "Untitled meeting"
                                    },
                            color = SIPCoreColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (meetingTime.isNotBlank()) {
                            Spacer(
                                modifier = Modifier.height(6.dp)
                            )

                            Row {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = SIPCoreColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )

                                Spacer(
                                    modifier = Modifier.width(6.dp)
                                )

                                Text(
                                    text = meetingTime.trim(),
                                    color = SIPCoreColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AssistChip(
        enabled = enabled,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = {
            Icon(
                imageVector = icon,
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
            disabledLeadingIconContentColor =
                SIPCoreColors.TextSecondary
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
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF4F7FB)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = title,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                modifier = Modifier.height(6.dp)
            )

            Text(
                text = body,
                color = SIPCoreColors.TextPrimary
            )
        }
    }
}
