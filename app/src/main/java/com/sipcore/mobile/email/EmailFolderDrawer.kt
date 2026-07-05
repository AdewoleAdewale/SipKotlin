package com.sipcore.mobile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmailFolderDrawer(
    folders: List<MailFolderDto>,
    selectedFolderId: Long?,
    onSelectFolder: (MailFolderDto) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxHeight().width(300.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Folders", color = SIPCoreColors.DarkBlue, fontWeight = FontWeight.Bold) }
        items(folders, key = { it.id }) { folder ->
            val selected = folder.id == selectedFolderId
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSelectFolder(folder) },
                color = if (selected) SIPCoreColors.Primary else Color.White,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(folder.name, modifier = Modifier.weight(1f), color = if (selected) Color.White else SIPCoreColors.DarkBlue, fontWeight = FontWeight.SemiBold)
                    if (folder.unreadCount > 0) Text("${folder.unreadCount}", color = if (selected) Color.White else SIPCoreColors.Primary)
                }
            }
        }
    }
}
