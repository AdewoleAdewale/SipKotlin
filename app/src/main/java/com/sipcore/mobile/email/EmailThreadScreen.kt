package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailThreadScreen(
    threadId: String,
    messages: List<MailMessageDetailDto>,
    loading: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onReply: (MailMessageDetailDto) -> Unit,
    onReplyAll: (MailMessageDetailDto) -> Unit,
    onForward: (MailMessageDetailDto) -> Unit,
    folders: List<MailFolderDto>,
    onDelete: (MailMessageDetailDto) -> Unit,
    onMove: (MailMessageDetailDto, MailFolderDto) -> Unit,
    onCopy: (MailMessageDetailDto, MailFolderDto) -> Unit,
    onOpenAttachment: (MailAttachmentDto) -> Unit,
    onAcceptCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onTentativeCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onDeclineCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onCallSender: (String) -> Unit = {},
    onChatSender: (String) -> Unit = {},
    onViewSenderCompany: (Int) -> Unit = {},
    contacts: List<ContactUi> = emptyList(),
    onViewSenderProfile: (ContactUi) -> Unit = {},
    emailAiLoading: Boolean = false,
    emailAiSummary: String = "",
    emailAiActionItems: List<String> = emptyList(),
    emailAiSuggestedReply: String = "",
    emailAiMeetingDetected: Boolean = false,
    emailAiMeetingTitle: String = "",
    emailAiMeetingTime: String = "",
    onAnalyzeEmailThread: () -> Unit = {},
    onCreateWorkDeskTaskFromAi: (String, List<String>) -> Unit = { _, _ -> },
    onUseAiSuggestedReply: (MailMessageDetailDto, String) -> Unit = { _, _ -> }
) {
    val latestMessageId =
        messages
            .maxByOrNull {
                it.receivedAtUtc ?: ""
            }
            ?.id

    val latestMail =
        messages.maxByOrNull {
            it.receivedAtUtc ?: ""
        }

    val conversationTitle =
        messages
            .firstOrNull()
            ?.subject
            ?.let {
                cleanMailText(it)
            }
            ?.ifBlank {
                "Email conversation"
            }
            ?: "Email conversation"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        EmailHeader(
            title = "Conversation",
            subtitle = conversationTitle,
            onBack = onBack,
            onOpenDrawer = onOpenDrawer,
            onRefresh = {},
            showRefresh = false
        )

        ThreadActionBar(
            enabled = messages.isNotEmpty(),
            onReply = {
                latestMail?.let(onReply)
            },
            onReplyAll = {
                latestMail?.let(onReplyAll)
            },
            onForward = {
                latestMail?.let(onForward)
            }
        )

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                modifier = Modifier.padding(16.dp),
                color = SIPCoreColors.Danger
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ConversationSummaryCard(
                    messages = messages
                )
            }

            item {
                EmailAiAssistantCard(
                    enabled = messages.isNotEmpty(),
                    loading = emailAiLoading,
                    summary = emailAiSummary,
                    actionItems = emailAiActionItems,
                    suggestedReply = emailAiSuggestedReply,
                    meetingDetected = emailAiMeetingDetected,
                    meetingTitle = emailAiMeetingTitle,
                    meetingTime = emailAiMeetingTime,
                    onSummarize = onAnalyzeEmailThread,
                    onExtractActionItems = onAnalyzeEmailThread,
                    onSuggestReply = onAnalyzeEmailThread,
                    onDetectMeeting = onAnalyzeEmailThread,
                    onCreateWorkDeskTask = { summary, actions ->
                        onCreateWorkDeskTaskFromAi(summary, actions)
                    },
                    onUseSuggestedReply = { reply ->
                        latestMail?.let { mail ->
                            onUseAiSuggestedReply(mail, reply)
                        }
                    }
                )
            }

            if (messages.isEmpty() && !loading) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Text(
                            text = "No messages in this conversation.",
                            modifier = Modifier.padding(18.dp),
                            color = SIPCoreColors.TextSecondary
                        )
                    }
                }
            } else {
                items(
                    items = messages,
                    key = { mail ->
                        mail.id
                    }
                ) { mail ->
                    ThreadMailCard(
                        mail = mail,
                        folders = folders,
                        initiallyExpanded =
                            mail.id == latestMessageId,
                        onReply = {
                            onReply(mail)
                        },
                        onReplyAll = {
                            onReplyAll(mail)
                        },
                        onForward = {
                            onForward(mail)
                        },
                        onDelete = {
                            onDelete(mail)
                        },
                        onMove = { folder ->
                            onMove(mail, folder)
                        },
                        onCopy = { folder ->
                            onCopy(mail, folder)
                        },
                        onOpenAttachment =
                            onOpenAttachment,
                        onAcceptCalendarInvite =
                            onAcceptCalendarInvite,
                        onTentativeCalendarInvite =
                            onTentativeCalendarInvite,
                        onDeclineCalendarInvite =
                            onDeclineCalendarInvite,
                        contacts = contacts,
                        onCallSender = onCallSender,
                        onChatSender = onChatSender,
                        onViewSenderProfile =
                            onViewSenderProfile,
                        onViewSenderCompany =
                            onViewSenderCompany
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreadMailCard(
    mail: MailMessageDetailDto,
    folders: List<MailFolderDto>,
    initiallyExpanded: Boolean,
    onReply: () -> Unit,
    onReplyAll: () -> Unit,
    onForward: () -> Unit,
    onDelete: () -> Unit,
    onMove: (MailFolderDto) -> Unit,
    onCopy: (MailFolderDto) -> Unit,
    onOpenAttachment: (MailAttachmentDto) -> Unit,
    onAcceptCalendarInvite: (MailAttachmentDto) -> Unit,
    onTentativeCalendarInvite: (MailAttachmentDto) -> Unit,
    onDeclineCalendarInvite: (MailAttachmentDto) -> Unit,
    onCallSender: (String) -> Unit,
    onChatSender: (String) -> Unit,
    onViewSenderCompany: (Int) -> Unit,
    contacts: List<ContactUi>,
    onViewSenderProfile: (ContactUi) -> Unit
) {
    var expanded by remember(mail.id) {
        mutableStateOf(initiallyExpanded)
    }

    var menuOpen by remember {
        mutableStateOf(false)
    }

    var moveDialog by remember {
        mutableStateOf(false)
    }

    var copyDialog by remember {
        mutableStateOf(false)
    }

    val senderName =
        mail.fromName.ifBlank {
            mail.fromEmail.ifBlank {
                "Unknown sender"
            }
        }

    val bodyText =
        cleanMailText(
            mail.bodyText.ifBlank {
                mail.bodyHtml
            }
        ).ifBlank {
            "No message body available."
        }

    val previewText =
        bodyText
            .lineSequence()
            .firstOrNull {
                it.isNotBlank()
            }
            ?.take(120)
            ?: "No preview available."

    val senderContact =
        contacts.firstOrNull { contact ->
            contact.email?.equals(
                mail.fromEmail,
                ignoreCase = true
            ) == true
        }

    val calendarInvites =
        mail.attachments.filter {
            it.isCalendarInvite()
        }

    val normalAttachments =
        mail.attachments.filterNot {
            it.isCalendarInvite()
        }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                    },
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = senderName,
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Text(
                        text = mail.fromEmail,
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text =
                            mail.receivedAtUtc
                                ?: "No date",
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 12.sp
                    )

                    if (!expanded) {
                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = previewText,
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = {
                        expanded = !expanded
                    }
                ) {
                    Icon(
                        imageVector =
                            if (expanded) {
                                Icons.Default.ExpandLess
                            } else {
                                Icons.Default.ExpandMore
                            },
                        contentDescription =
                            if (expanded) {
                                "Collapse"
                            } else {
                                "Expand"
                            },
                        tint = SIPCoreColors.DarkBlue
                    )
                }

                Box {
                    IconButton(
                        onClick = {
                            menuOpen = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More",
                            tint = SIPCoreColors.DarkBlue
                        )
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = {
                            menuOpen = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text("Reply")
                            },
                            onClick = {
                                menuOpen = false
                                onReply()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text("Reply All")
                            },
                            onClick = {
                                menuOpen = false
                                onReplyAll()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text("Forward")
                            },
                            onClick = {
                                menuOpen = false
                                onForward()
                            }
                        )

                        HorizontalDivider()

                        DropdownMenuItem(
                            text = {
                                Text("Move")
                            },
                            onClick = {
                                menuOpen = false
                                moveDialog = true
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text("Copy")
                            },
                            onClick = {
                                menuOpen = false
                                copyDialog = true
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Delete",
                                    color = SIPCoreColors.Danger
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            if (expanded) {
                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                EmailContactCard(
                    contact = senderContact,
                    fallbackEmail = mail.fromEmail,
                    onCall = onCallSender,
                    onChat = onChatSender,
                    onViewProfile = onViewSenderProfile,
                    onViewCompany = onViewSenderCompany
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                calendarInvites.forEach { invite ->
                    MeetingInvitationCard(
                        attachment = invite,
                        onAccept = onAcceptCalendarInvite,
                        onTentative = onTentativeCalendarInvite,
                        onDecline = onDeclineCalendarInvite,
                        onOpenAttachment = onOpenAttachment
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )
                }

                LinkifiedText(
                    text = bodyText,
                    color = SIPCoreColors.TextPrimary,
                    maxLines = Int.MAX_VALUE
                )

                if (normalAttachments.isNotEmpty()) {
                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    Text(
                        text =
                            "Attachments (${normalAttachments.size})",
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    normalAttachments.forEach { attachment ->
                        OutlinedButton(
                            onClick = {
                                onOpenAttachment(attachment)
                            },
                            modifier =
                                Modifier.fillMaxWidth(),
                            shape =
                                RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector =
                                    Icons.Default.AttachFile,
                                contentDescription = null
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(8.dp)
                            )

                            Text(
                                text =
                                    attachment.fileName.ifBlank {
                                        "Attachment"
                                    },
                                maxLines = 1,
                                overflow =
                                    TextOverflow.Ellipsis
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(6.dp)
                        )
                    }
                }
            }
        }
    }

    if (moveDialog) {
        MailFolderPickerDialog(
            title = "Move to folder",
            folders = folders,
            onDismiss = {
                moveDialog = false
            },
            onSelected = { folder ->
                moveDialog = false
                onMove(folder)
            }
        )
    }

    if (copyDialog) {
        MailFolderPickerDialog(
            title = "Copy to folder",
            folders = folders,
            onDismiss = {
                copyDialog = false
            },
            onSelected = { folder ->
                copyDialog = false
                onCopy(folder)
            }
        )
    }
}

@Composable
private fun MailFolderPickerDialog(
    title: String,
    folders: List<MailFolderDto>,
    onDismiss: () -> Unit,
    onSelected: (MailFolderDto) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                folders.forEach { folder ->
                    TextButton(
                        onClick = {
                            onSelected(folder)
                        },
                        modifier =
                            Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = folder.name,
                            color = SIPCoreColors.DarkBlue
                        )
                    }
                }

                if (folders.isEmpty()) {
                    Text(
                        text = "No folders available.",
                        color = SIPCoreColors.TextSecondary,
                        modifier = Modifier.padding(
                            vertical = 8.dp
                        )
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ThreadActionBar(
    enabled: Boolean,
    onReply: () -> Unit,
    onReplyAll: () -> Unit,
    onForward: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                top = 12.dp,
                end = 16.dp
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {
                ThreadActionButton(
                    text = "Reply",
                    enabled = enabled,
                    onClick = onReply,
                    modifier = Modifier.weight(1f)
                )

                ThreadActionButton(
                    text = "Reply All",
                    enabled = enabled,
                    onClick = onReplyAll,
                    modifier = Modifier.weight(1f)
                )
            }

            ThreadActionButton(
                text = "Forward",
                enabled = enabled,
                onClick = onForward,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ThreadActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = SIPCoreColors.DarkBlue,
            disabledContentColor =
                SIPCoreColors.TextSecondary,
            containerColor = Color.White
        ),
        border =
            ButtonDefaults.outlinedButtonBorder.copy(
                brush =
                    androidx.compose.ui.graphics.SolidColor(
                        SIPCoreColors.Border
                    )
            )
    ) {
        Text(
            text = text,
            color =
                if (enabled) {
                    SIPCoreColors.DarkBlue
                } else {
                    SIPCoreColors.TextSecondary
                },
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}