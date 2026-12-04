package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailFolderDrawer(
    folders: List<MailFolderDto>,
    selectedFolderId: Long?,
    onSelectFolder: (MailFolderDto) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .auroraFullCanvas()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            AuroraSectionHeader(
                title = "Mail Folders",
                subtitle = "${folders.size}",
                darkSurface = true,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        items(folders, key = { it.id }) { folder ->
            val selected = folder.id == selectedFolderId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) Brush.horizontalGradient(
                            listOf(AuroraColors.Cyan.copy(alpha = 0.24f), AuroraColors.Violet.copy(alpha = 0.20f))
                        ) else Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.05f))
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) AuroraColors.Cyan.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .auroraBounceClick { onSelectFolder(folder) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = if (selected) AuroraColors.Cyan else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = folder.name,
                    modifier = Modifier.weight(1f),
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.80f),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                )
                if (folder.unreadCount > 0) {
                    Text(
                        text = folder.unreadCount.toString(),
                        color = if (selected) Color.White else AuroraColors.Cyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) AuroraColors.Cyan.copy(alpha = 0.28f)
                                else AuroraColors.Cyan.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}