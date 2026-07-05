package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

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
    onConvertToTask: (MailMessageDto) -> Unit,
    onConnectEmail: () -> Unit,
    onOpenMessage: (MailMessageDto) -> Unit,
    onStartOAuth: (String) -> Unit = {},
    onConnectManual: (ConnectMailAccountRequest) -> Unit = {},
    folders: List<MailFolderDto>,
    selectedFolderId: Long?,
    onSelectFolder: (MailFolderDto) -> Unit,
    onComposeMail: () -> Unit = {},
    onToggleRead: (MailMessageDto) -> Unit = {},
    onDeleteMail: (MailMessageDto) -> Unit = {},
    onDeleteSelectedMail: (List<MailMessageDto>) -> Unit = {},
    onMarkSelectedRead: (List<MailMessageDto>) -> Unit = {},
    onConvertSelectedToTask: (List<MailMessageDto>) -> Unit = {}
) {
    var showSetup by remember { mutableStateOf(false) }
    var selectedMailIds by remember { mutableStateOf(setOf<Long>()) }

    val selectionMode = selectedMailIds.isNotEmpty()
    val selectedMails = messages.filter { selectedMailIds.contains(it.id) }

    val connectedEmail =
        activeMailAccount?.emailAddress?.ifBlank { "No mailbox connected" }
            ?: "No mailbox connected"

    val displayName =
        activeMailAccount?.displayName?.ifBlank { "Mailbox" } ?: "Mailbox"

    val providerText =
        when (activeMailAccount?.provider?.toString()) {
            "1", "Microsoft365" -> "Microsoft 365"
            "2", "GoogleWorkspace" -> "Google Workspace"
            "3", "Exchange" -> "Exchange"
            "4", "ImapSmtp", "IMAP", "IMAP/SMTP" -> "IMAP/SMTP"
            else -> "Email"
        }

    val isConnected = activeMailAccount != null && connectedEmail != "No mailbox connected"
    val unreadCount = messages.count { !it.isRead }
    val totalCount = messages.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        EmailHeader(
            title = if (selectionMode) "${selectedMailIds.size} selected" else if (showSetup) "Connect Email" else "Email",
            subtitle = if (selectionMode) "Batch actions" else if (showSetup) "Microsoft 365, Google Workspace, Exchange, IMAP or SMTP" else connectedEmail,
            onBack = {
                if (selectionMode) selectedMailIds = emptySet()
                else if (showSetup) showSetup = false
                else onBack()
            },
            onOpenDrawer = {
                if (!selectionMode) onOpenDrawer()
            },
            onRefresh = onRefresh,
            showRefresh = !showSetup && !selectionMode,
            extraContent = {
                if (selectionMode) {
                    EmailSelectionToolbar(
                        selectedCount = selectedMailIds.size,
                        onClear = { selectedMailIds = emptySet() },
                        onDelete = {
                            onDeleteSelectedMail(selectedMails)
                            selectedMailIds = emptySet()
                        },
                        onMarkRead = {
                            onMarkSelectedRead(selectedMails)
                            selectedMailIds = emptySet()
                        },
                        onConvertToTask = {
                            onConvertSelectedToTask(selectedMails)
                            selectedMailIds = emptySet()
                        }
                    )
                }
            }
        )

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (errorMessage.isNotBlank()) {
            ErrorCard(errorMessage)
        }

        when {
            showSetup -> {
                EmailAccountSetupView(
                    state = state,
                    onClose = { showSetup = false },
                    onStartOAuth = onStartOAuth,
                    onConnectManual = onConnectManual
                )
            }

            !isConnected && !loading -> {
                EmptyEmailState {
                    onConnectEmail()
                    showSetup = true
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 140.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MailboxSummaryCard(
                            connectedEmail = connectedEmail,
                            displayName = displayName,
                            providerText = providerText,
                            isConnected = isConnected,
                            totalCount = totalCount,
                            unreadCount = unreadCount
                        ) {
                            if (!selectionMode) showSetup = true
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onComposeMail,
                                enabled = !selectionMode,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SIPCoreColors.Primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Compose")
                            }
                        }
                    }

                    item {
                        EmailFolderTabs(
                            folders = folders,
                            selectedFolderId = selectedFolderId,
                            unreadCount = unreadCount,
                            onSelected = onSelectFolder
                        )
                    }

                    when {
                        loading && messages.isEmpty() -> item { LoadingMailCard() }

                        messages.isEmpty() -> item { EmptyFolderCard() }

                        else -> {
                            items(
                                items = messages,
                                key = { it.id }
                            ) { mail ->
                                val isSelected = selectedMailIds.contains(mail.id)

                                EmailMessageCard(
                                    mail = mail,
                                    isSelected = isSelected,
                                    selectionMode = selectionMode,
                                    onOpen = {
                                        if (selectionMode) {
                                            selectedMailIds =
                                                if (isSelected) selectedMailIds - mail.id
                                                else selectedMailIds + mail.id
                                        } else {
                                            onOpenMessage(mail)
                                        }
                                    },
                                    onLongPress = {
                                        selectedMailIds =
                                            if (isSelected) selectedMailIds - mail.id
                                            else selectedMailIds + mail.id
                                    },
                                    onConvertToTask = { onConvertToTask(mail) },
                                    onToggleRead = { onToggleRead(mail) },
                                    onDelete = { onDeleteMail(mail) }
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
private fun EmailSelectionToolbar(
    selectedCount: Int,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onMarkRead: () -> Unit,
    onConvertToTask: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF12345C)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = onClear,
                leadingIcon = {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                },
                label = {
                    Text("$selectedCount selected", color = Color.White)
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = SIPCoreColors.DarkBlue
                )
            )

            AssistChip(
                onClick = onMarkRead,
                leadingIcon = {
                    Icon(Icons.Default.MarkEmailRead, contentDescription = null)
                },
                label = { Text("Read") }
            )

            AssistChip(
                onClick = onConvertToTask,
                leadingIcon = {
                    Icon(Icons.Default.Assignment, contentDescription = null)
                },
                label = { Text("Task") }
            )

            AssistChip(
                onClick = onDelete,
                leadingIcon = {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = SIPCoreColors.Danger)
                },
                label = {
                    Text("Delete", color = SIPCoreColors.Danger)
                }
            )
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2F2)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(14.dp),
            color = SIPCoreColors.Danger
        )
    }
}

@Composable
private fun LoadingMailCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Loading mailbox...",
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EmptyFolderCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text(
            text = "No emails in this folder.",
            modifier = Modifier.padding(18.dp),
            color = SIPCoreColors.TextSecondary
        )
    }
}