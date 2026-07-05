package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailDetailScreen(
    mail: MailMessageDetailDto?,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onConvertToTask: () -> Unit,
    onReply: () -> Unit = {},
    onReplyAll: () -> Unit = {},
    onForward: () -> Unit = {},
    onOpenThread: (String) -> Unit = {},
    onOpenAttachment: (MailAttachmentDto) -> Unit = {},
    onAcceptCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onTentativeCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onDeclineCalendarInvite: (MailAttachmentDto) -> Unit = {},
    onCallSender: (String) -> Unit = {},
    onChatSender: (String) -> Unit = {},
    onViewSenderCompany: (Int) -> Unit = {},
    senderContact: ContactUi? = null,
    onViewSenderProfile: (ContactUi) -> Unit = {}
) {
    if (mail == null) {
        onBack()
        return
    }

    val senderName =
        mail.fromName.ifBlank {
            mail.fromEmail.ifBlank { "Unknown sender" }
        }

    val subjectText =
        cleanMailText(mail.subject).ifBlank { "No subject" }

    val receivedDate =
        mail.receivedAtUtc?.ifBlank { "No date" } ?: "No date"

    val bodyText =
        cleanMailText(
            mail.bodyText.ifBlank { mail.bodyHtml }
        ).ifBlank {
            "No message body available."
        }

    val calendarInvites = mail.attachments.filter { it.isCalendarInvite() }
    val normalAttachments = mail.attachments.filterNot { it.isCalendarInvite() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        EmailHeader(
            title = "Email Detail",
            subtitle = senderName,
            onBack = onBack,
            onOpenDrawer = onOpenDrawer,
            onRefresh = {},
            showRefresh = false
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EmailContactCard(
                    contact = senderContact,
                    fallbackEmail = mail.fromEmail,
                    onCall = onCallSender,
                    onChat = onChatSender,
                    onCreateTask = onConvertToTask,
                    onViewProfile = onViewSenderProfile,
                    onViewCompany = onViewSenderCompany
                )
            }

            calendarInvites.forEach { invite ->
                item {
                    MeetingInvitationCard(
                        attachment = invite,
                        onAccept = onAcceptCalendarInvite,
                        onTentative = onTentativeCalendarInvite,
                        onDecline = onDeclineCalendarInvite,
                        onOpenAttachment = onOpenAttachment
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = subjectText,
                            color = SIPCoreColors.DarkBlue,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "From: $senderName",
                            color = SIPCoreColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )

                        Text(
                            text = mail.fromEmail,
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = receivedDate,
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        if (mail.providerThreadId.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))

                            AssistChip(
                                onClick = { onOpenThread(mail.providerThreadId) },
                                label = { Text("View Conversation") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Forum,
                                        contentDescription = null,
                                        tint = SIPCoreColors.Primary
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFFF4F7FB)
                                )
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        HorizontalDivider(color = SIPCoreColors.Border)

                        Spacer(Modifier.height(18.dp))

                        LinkifiedText(
                            text = bodyText,
                            color = SIPCoreColors.TextPrimary,
                            maxLines = Int.MAX_VALUE
                        )

                        if (normalAttachments.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "Attachments (${normalAttachments.size})",
                                color = SIPCoreColors.DarkBlue,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(Modifier.height(8.dp))

                            normalAttachments.forEach { attachment ->
                                OutlinedButton(
                                    onClick = { onOpenAttachment(attachment) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AttachFile,
                                        contentDescription = null
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        text = attachment.fileName.ifBlank { "Attachment" },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            item {
                EmailActionBar(
                    onReply = onReply,
                    onReplyAll = onReplyAll,
                    onForward = onForward,
                    onConvertToTask = onConvertToTask
                )
            }
        }
    }
}