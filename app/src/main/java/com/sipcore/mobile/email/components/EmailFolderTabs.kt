package com.sipcore.mobile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmailFolderTabs(
    folders: List<MailFolderDto>,
    selectedFolderId: Long?,
    unreadCount: Int,
    onSelected: (MailFolderDto) -> Unit
) {
    val visibleFolders = if (folders.isNotEmpty()) folders else listOf(
        MailFolderDto(id = 0, name = "Inbox", unreadCount = unreadCount),
        MailFolderDto(id = -1, name = "Unread", unreadCount = unreadCount)
    )
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        visibleFolders.forEach { folder ->
            val selected = folder.id == selectedFolderId
            FilterChip(
                selected = selected,
                onClick = { onSelected(folder) },
                label = {
                    Text(
                        text = if (folder.unreadCount > 0) "${folder.name} (${folder.unreadCount})" else folder.name,
                        color = if (selected) Color.White else SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SIPCoreColors.Primary,
                    selectedLabelColor = Color.White,
                    containerColor = Color.White,
                    labelColor = SIPCoreColors.DarkBlue
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = SIPCoreColors.Border,
                    selectedBorderColor = SIPCoreColors.Primary
                )
            )
        }
    }
}
