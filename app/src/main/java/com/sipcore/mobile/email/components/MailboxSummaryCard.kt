package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
fun MailboxSummaryCard(
    connectedEmail: String,
    displayName: String,
    providerText: String,
    isConnected: Boolean,
    totalCount: Int,
    unreadCount: Int,
    onSwitch: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(SIPCoreColors.Primary), contentAlignment = Alignment.Center) {
                    Text(connectedEmail.firstOrNull()?.uppercaseChar()?.toString() ?: "M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mailbox", color = SIPCoreColors.DarkBlue, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    Text(connectedEmail, color = SIPCoreColors.Primary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(displayName, color = SIPCoreColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(onClick = onSwitch, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = SIPCoreColors.Danger, contentColor = Color.White)) {
                    Text("Switch")
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = SIPCoreColors.Border)
            Spacer(Modifier.height(12.dp))
            Text("$providerText • ${if (isConnected) "Connected" else "Not connected"}", color = if (isConnected) Color(0xFF2E7D32) else SIPCoreColors.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("$totalCount emails • $unreadCount unread", color = SIPCoreColors.TextSecondary, fontSize = 12.sp)
        }
    }
}
