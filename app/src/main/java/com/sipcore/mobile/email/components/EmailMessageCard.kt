package com.sipcore.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class
)
@Composable
fun EmailMessageCard(
    mail: MailMessageDto,
    onOpen: () -> Unit,
    onConvertToTask: () -> Unit,
    onToggleRead: () -> Unit = {},
    onDelete: () -> Unit = {},
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onLongPress: () -> Unit = {}
) {
    val senderName =
        mail.fromName?.ifBlank {
            mail.fromEmail?.ifBlank { "Unknown sender" } ?: "Unknown sender"
        } ?: "Unknown sender"

    val receivedDate =
        mail.receivedAtUtc
            ?.ifBlank { mail.receivedAt ?: "" }
            ?.ifBlank { "No date" }
            ?: "No date"

    val subjectText =
        cleanMailText(mail.subject ?: "No subject")
            .ifBlank { "No subject" }

    val previewText =
        cleanMailText(
            mail.snippet
                ?.ifBlank { mail.bodyPreview ?: "" }
                ?.ifBlank { mail.bodyText ?: "" }
                ?: ""
        ).ifBlank {
            "No preview available"
        }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (selectionMode) return@rememberSwipeToDismissBoxState false

            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleRead()
                    false
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    false
                }

                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !selectionMode,
        enableDismissFromEndToStart = !selectionMode,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val isReadAction = direction == SwipeToDismissBoxValue.StartToEnd
            val isDeleteAction = direction == SwipeToDismissBoxValue.EndToStart

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        when {
                            selectionMode -> SIPCoreColors.Background
                            isReadAction -> Color(0xFFE8F5E9)
                            isDeleteAction -> Color(0xFFFFEBEE)
                            else -> SIPCoreColors.Background
                        }
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment =
                    if (isDeleteAction) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                if (!selectionMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector =
                                if (isDeleteAction)
                                    Icons.Default.Delete
                                else if (mail.isRead)
                                    Icons.Default.MarkEmailUnread
                                else
                                    Icons.Default.MarkEmailRead,
                            contentDescription = null,
                            tint =
                                if (isDeleteAction)
                                    SIPCoreColors.Danger
                                else
                                    Color(0xFF2E7D32)
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text =
                                if (isDeleteAction)
                                    "Delete"
                                else if (mail.isRead)
                                    "Mark unread"
                                else
                                    "Mark read",
                            color =
                                if (isDeleteAction)
                                    SIPCoreColors.Danger
                                else
                                    Color(0xFF2E7D32),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .combinedClickable(
                    onClick = onOpen,
                    onLongClick = onLongPress
                ),
            shape = RoundedCornerShape(18.dp),
            border =
                if (isSelected)
                    ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(SIPCoreColors.Primary)
                    )
                else
                    null,
            colors = CardDefaults.cardColors(
                containerColor =
                    if (isSelected)
                        Color(0xFFEAF1FF)
                    else
                        Color.White
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> SIPCoreColors.Primary
                                    mail.isRead -> Color(0xFFE9EEF8)
                                    else -> SIPCoreColors.Primary
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector =
                                if (isSelected)
                                    Icons.Default.CheckCircle
                                else
                                    Icons.Default.Email,
                            contentDescription = null,
                            tint =
                                if (isSelected || !mail.isRead)
                                    Color.White
                                else
                                    SIPCoreColors.DarkBlue
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = senderName,
                            color = SIPCoreColors.DarkBlue,
                            fontWeight =
                                if (mail.isRead && !isSelected)
                                    FontWeight.SemiBold
                                else
                                    FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = receivedDate,
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    if (mail.hasAttachments) {
                        Icon(
                            Icons.Default.AttachFile,
                            contentDescription = "Attachments",
                            tint = SIPCoreColors.TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = subjectText,
                    color = SIPCoreColors.DarkBlue,
                    fontWeight =
                        if (mail.isRead && !isSelected)
                            FontWeight.SemiBold
                        else
                            FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(6.dp))

                LinkifiedText(
                    text = previewText,
                    color = SIPCoreColors.TextSecondary,
                    maxLines = 3
                )

                Spacer(Modifier.height(12.dp))

                HorizontalDivider(color = SIPCoreColors.Border)

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text =
                            when {
                                isSelected -> "Selected"
                                mail.isRead -> "Read"
                                else -> "Unread • tap to open"
                            },
                        color =
                            when {
                                isSelected -> SIPCoreColors.Primary
                                mail.isRead -> SIPCoreColors.TextSecondary
                                else -> SIPCoreColors.Primary
                            },
                        fontSize = 12.sp,
                        fontWeight =
                            if (isSelected || !mail.isRead)
                                FontWeight.SemiBold
                            else
                                FontWeight.Normal
                    )

                    Button(
                        onClick = onConvertToTask,
                        enabled = !selectionMode,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SIPCoreColors.Primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(Modifier.width(6.dp))

                        Text("Convert")
                    }
                }
            }
        }
    }
}