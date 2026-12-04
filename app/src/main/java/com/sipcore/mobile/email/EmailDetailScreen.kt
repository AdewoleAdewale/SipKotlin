package com.sipcore.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Forward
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
        EmailDetailEmptyView(
            onBack = onBack,
            onOpenDrawer = onOpenDrawer
        )

        return
    }

    val senderName =
        mail.fromName
            .trim()
            .ifBlank {
                mail.fromEmail
                    .trim()
                    .ifBlank {
                        "Unknown sender"
                    }
            }

    val senderEmail =
        mail.fromEmail.trim()

    val subjectText =
        cleanMailText(
            mail.subject
        ).ifBlank {
            "No subject"
        }

    val receivedDate =
        mail.receivedAtUtc
            ?.trim()
            ?.ifBlank {
                "No date"
            }
            ?: "No date"

    val bodyText =
        cleanMailText(
            mail.bodyText.ifBlank {
                mail.bodyHtml
            }
        ).ifBlank {
            "No message body available."
        }

    val calendarInvites =
        mail.attachments.filter { attachment ->
            attachment.isCalendarInvite()
        }

    val normalAttachments =
        mail.attachments.filterNot { attachment ->
            attachment.isCalendarInvite()
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                SIPCoreColors.Background
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AuroraEmailHeroHeader(
            title = "Email Detail",
            subtitle = senderName,
            onBack = onBack,
            onOpenDrawer = onOpenDrawer
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 140.dp
            ),
            verticalArrangement =
                Arrangement.spacedBy(14.dp)
        ) {
            item {
                EmailContactCard(
                    contact = senderContact,
                    fallbackEmail = senderEmail,
                    onCall = onCallSender,
                    onChat = onChatSender,
                    onViewProfile =
                        onViewSenderProfile,
                    onViewCompany =
                        onViewSenderCompany
                )
            }

            calendarInvites.forEach { invite ->
                item(
                    key = "calendar_invite_${invite.id}"
                ) {
                    MeetingInvitationCard(
                        attachment = invite,
                        onAccept =
                            onAcceptCalendarInvite,
                        onTentative =
                            onTentativeCalendarInvite,
                        onDecline =
                            onDeclineCalendarInvite,
                        onOpenAttachment =
                            onOpenAttachment
                    )
                }
            }

            item {
                EmailMessageDetailCard(
                    mail = mail,
                    senderName = senderName,
                    senderEmail = senderEmail,
                    subjectText = subjectText,
                    receivedDate = receivedDate,
                    bodyText = bodyText,
                    normalAttachments =
                        normalAttachments,
                    onOpenThread =
                        onOpenThread,
                    onOpenAttachment =
                        onOpenAttachment
                )
            }

            item {
                EmailDetailActionBar(
                    onReply = onReply,
                    onReplyAll = onReplyAll,
                    onForward = onForward
                )
            }
        }
    }
}

@Composable
private fun EmailMessageDetailCard(
    mail: MailMessageDetailDto,
    senderName: String,
    senderEmail: String,
    subjectText: String,
    receivedDate: String,
    bodyText: String,
    normalAttachments: List<MailAttachmentDto>,
    onOpenThread: (String) -> Unit,
    onOpenAttachment: (MailAttachmentDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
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

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Text(
                text = "From: $senderName",
                color = SIPCoreColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )

            if (senderEmail.isNotBlank()) {
                Text(
                    text = senderEmail,
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            Text(
                text = receivedDate,
                color = SIPCoreColors.TextSecondary,
                fontSize = 12.sp
            )

            if (mail.providerThreadId.isNotBlank()) {
                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                AssistChip(
                    onClick = {
                        onOpenThread(
                            mail.providerThreadId
                        )
                    },
                    label = {
                        Text(
                            text = "View Conversation"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector =
                                Icons.Default.Forum,
                            contentDescription = null,
                            tint =
                                SIPCoreColors.Primary
                        )
                    },
                    colors =
                        AssistChipDefaults
                            .assistChipColors(
                                containerColor =
                                    Color(0xFFF4F7FB),
                                labelColor =
                                    SIPCoreColors.DarkBlue,
                                leadingIconContentColor =
                                    SIPCoreColors.Primary
                            )
                )
            }

            Spacer(
                modifier = Modifier.height(18.dp)
            )

            HorizontalDivider(
                color = SIPCoreColors.Border
            )

            Spacer(
                modifier = Modifier.height(18.dp)
            )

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
                            onOpenAttachment(
                                attachment
                            )
                        },
                        modifier =
                            Modifier.fillMaxWidth(),
                        shape =
                            RoundedCornerShape(14.dp),
                        colors =
                            ButtonDefaults
                                .outlinedButtonColors(
                                    contentColor =
                                        SIPCoreColors.DarkBlue,
                                    containerColor =
                                        Color.White
                                )
                    ) {
                        Icon(
                            imageVector =
                                Icons.Default.AttachFile,
                            contentDescription = null
                        )

                        Spacer(
                            modifier = Modifier.width(8.dp)
                        )

                        Text(
                            text =
                                attachment.fileName
                                    .ifBlank {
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

@Composable
private fun EmailDetailActionBar(
    onReply: () -> Unit,
    onReplyAll: () -> Unit,
    onForward: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReply,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.2.dp, Color(0xFFD0DDF0)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AuroraColors.Navy)
                ) {
                    Text("Reply", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onReplyAll,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.2.dp, Color(0xFFD0DDF0)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AuroraColors.Navy)
                ) {
                    Text("Reply All", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            AuroraGradientButton(
                text = "Forward Message",
                icon = Icons.Default.Forward,
                onClick = onForward,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                cornerRadius = 15.dp
            )
        }
    }
}
@Composable
private fun EmailDetailEmptyView(
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                SIPCoreColors.Background
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AuroraEmailHeroHeader(
            title = "Email Detail",
            subtitle = "Message unavailable",
            onBack = onBack,
            onOpenDrawer = onOpenDrawer
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment =
                androidx.compose.ui.Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Text(
                    text =
                        "The selected email could not be loaded.",
                    modifier = Modifier.padding(20.dp),
                    color =
                        SIPCoreColors.TextSecondary
                )
            }
        }
    }
}