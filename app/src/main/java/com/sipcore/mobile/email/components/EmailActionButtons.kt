package com.sipcore.mobile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.ReplyAll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmailActionBar(
    onReply: () -> Unit,
    onReplyAll: () -> Unit,
    onForward: () -> Unit,
    onConvertToTask: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactEmailActionButton("Reply", Icons.Default.Reply, onReply)
            CompactEmailActionButton("Reply all", Icons.Default.ReplyAll, onReplyAll)
            CompactEmailActionButton("Forward", Icons.Default.Forward, onForward)
            CompactEmailActionButton("Task", Icons.Default.Assignment, onConvertToTask, primary = true)
        }
    }
}

@Composable
fun CompactEmailActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    primary: Boolean = false
) {
    AssistChip(
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (primary) Color.White else SIPCoreColors.DarkBlue) },
        label = { Text(text, color = if (primary) Color.White else SIPCoreColors.DarkBlue, fontWeight = FontWeight.SemiBold) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (primary) SIPCoreColors.Primary else Color(0xFFF4F7FB),
            labelColor = if (primary) Color.White else SIPCoreColors.DarkBlue,
            leadingIconContentColor = if (primary) Color.White else SIPCoreColors.DarkBlue
        ),
        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = if (primary) SIPCoreColors.Primary else SIPCoreColors.Border)
    )
}
