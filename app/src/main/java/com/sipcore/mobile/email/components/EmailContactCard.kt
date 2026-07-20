package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Person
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

@Composable
fun EmailContactCard(
    contact: ContactUi?,
    fallbackEmail: String,
    onCall: (String) -> Unit,
    onChat: (String) -> Unit,
    onViewProfile: (ContactUi) -> Unit = {},
    onViewCompany: (Int) -> Unit = {}
) {
    if (contact == null) {
        ExternalEmailContactCard(
            email = fallbackEmail
        )
        return
    }

    val displayName =
        contact.displayName
            ?.ifBlank {
                contact.extension
            }
            ?: contact.extension

    val email =
        contact.email
            ?.ifBlank {
                fallbackEmail
            }
            ?: fallbackEmail

    val companyName =
        contact.companyName
            ?.ifBlank {
                "SIPCore Contact"
            }
            ?: "SIPCore Contact"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (contact.isOnline) {
                                Color(0xFF2E7D32)
                            } else {
                                Color(0xFFE9EEF8)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text =
                            displayName
                                .firstOrNull()
                                ?.uppercaseChar()
                                ?.toString()
                                ?: "U",
                        color =
                            if (contact.isOnline) {
                                Color.White
                            } else {
                                SIPCoreColors.DarkBlue
                            },
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(
                    modifier = Modifier.width(12.dp)
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = displayName,
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text =
                            email.ifBlank {
                                "No email address"
                            },
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text =
                            "$companyName • Ext ${contact.extension}",
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text =
                            if (contact.isOnline) {
                                "Online"
                            } else {
                                "Offline"
                            },
                        color =
                            if (contact.isOnline) {
                                Color(0xFF2E7D32)
                            } else {
                                SIPCoreColors.TextSecondary
                            },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmailContactActionChip(
                    text = "Call",
                    enabled = contact.canCall,
                    icon = Icons.Default.Call,
                    onClick = {
                        onCall(contact.extension)
                    },
                    modifier = Modifier.weight(1f)
                )

                EmailContactActionChip(
                    text = "Chat",
                    enabled = contact.canMessage,
                    icon = Icons.Default.Chat,
                    onClick = {
                        onChat(contact.extension)
                    },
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
                EmailContactActionChip(
                    text = "Profile",
                    enabled = true,
                    icon = Icons.Default.Person,
                    onClick = {
                        onViewProfile(contact)
                    },
                    modifier = Modifier.weight(1f)
                )

                EmailContactActionChip(
                    text = "Company",
                    enabled = contact.companyId > 0,
                    icon = Icons.Default.Business,
                    onClick = {
                        onViewCompany(contact.companyId)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExternalEmailContactCard(
    email: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE9EEF8)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = SIPCoreColors.DarkBlue
                )
            }

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "External Sender",
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text =
                        email.ifBlank {
                            "Unknown email"
                        },
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(
                    modifier = Modifier.height(3.dp)
                )

                Text(
                    text = "Not registered as a SIPCore contact",
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun EmailContactActionChip(
    text: String,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor =
                if (enabled) {
                    Color(0xFFF4F7FB)
                } else {
                    Color(0xFFE0E0E0)
                },
            labelColor = SIPCoreColors.DarkBlue,
            leadingIconContentColor = SIPCoreColors.DarkBlue,
            disabledContainerColor = Color(0xFFE0E0E0),
            disabledLabelColor = SIPCoreColors.TextSecondary,
            disabledLeadingIconContentColor =
                SIPCoreColors.TextSecondary
        )
    )
}