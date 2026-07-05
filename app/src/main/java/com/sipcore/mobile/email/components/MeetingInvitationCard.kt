package com.sipcore.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun MeetingInvitationCard(
    attachment: MailAttachmentDto,
    onAccept: (MailAttachmentDto) -> Unit,
    onTentative: (MailAttachmentDto) -> Unit,
    onDecline: (MailAttachmentDto) -> Unit,
    onOpenAttachment: (MailAttachmentDto) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row {
                Icon(
                    Icons.Default.Event,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Meeting Invitation",
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = attachment.fileName.ifBlank { "Calendar invite" },
                        color = SIPCoreColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAccept(attachment) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Accept")
                }

                OutlinedButton(
                    onClick = { onTentative(attachment) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tentative")
                }

                OutlinedButton(
                    onClick = { onDecline(attachment) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Decline")
                }
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = { onOpenAttachment(attachment) }) {
                Text("Open invite file")
            }
        }
    }
}