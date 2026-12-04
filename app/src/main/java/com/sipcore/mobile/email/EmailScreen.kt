package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailScreen(
    state: SipUiState,
    messages: List<MailMessageDto>,
    activeMailAccount: MailAccountDto?,
    loading: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    onConvertToTask: (MailMessageDto) -> Unit = {},
    onConnectEmail: () -> Unit = {},
    onStartOAuth: (String) -> Unit = {},
    onConnectManual: (ConnectMailAccountRequest) -> Unit = {},
    onOpenMessage: (MailMessageDto) -> Unit = {},
    folders: List<MailFolderDto> = emptyList(),
    selectedFolderId: Long? = null,
    onSelectFolder: (MailFolderDto) -> Unit = {},
    onComposeMail: () -> Unit = {},
    onToggleRead: (MailMessageDto) -> Unit = {},
    onDeleteMail: (MailMessageDto) -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AuroraEmailHeroHeader(
                title = "Emails",
                subtitle = activeMailAccount?.emailAddress ?: "No account connected",
                onBack = onBack,
                onOpenDrawer = onOpenDrawer
            )

            if (activeMailAccount == null) {
                EmailAccountSetupView(
                    state = state,
                    onClose = onBack,
                    onStartOAuth = onStartOAuth,
                    onConnectManual = onConnectManual
                )
            } else {
                if (folders.isNotEmpty()) {
                    EmailFolderTabs(
                        folders = folders,
                        selectedFolderId = selectedFolderId,
                        unreadCount = messages.count { !it.isRead },
                        onSelected = onSelectFolder
                    )
                }

                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AuroraColors.Cyan,
                        trackColor = AuroraColors.ElectricBlue.copy(alpha = 0.12f)
                    )
                }

                if (errorMessage.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F2))
                    ) {
                        Text(
                            text = errorMessage,
                            color = SIPCoreColors.Danger,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty() && !loading) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Text(
                                    text = "No messages found.",
                                    color = SIPCoreColors.TextSecondary,
                                    modifier = Modifier.padding(20.dp),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    items(messages, key = { it.id }) { message ->
                        EmailMessageCard(
                            mail = message,
                            onOpen = { onOpenMessage(message) },
                            onConvertToTask = { onConvertToTask(message) },
                            onToggleRead = { onToggleRead(message) },
                            onDelete = { onDeleteMail(message) }
                        )
                    }
                }
            }
        }

        if (activeMailAccount != null) {
            FloatingActionButton(
                onClick = onComposeMail,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp)
                    .shadow(12.dp, CircleShape, ambientColor = AuroraColors.Cyan, spotColor = AuroraColors.Violet),
                containerColor = AuroraColors.Cyan,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Compose Email",
                    tint = Color.White
                )
            }
        }
    }
}