package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
    onManageAccount: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = AuroraColors.ElectricBlue.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(24.dp))
            .background(AuroraGradients.WorkDesk)
            .border(1.dp, AuroraGradients.GlassBorder, RoundedCornerShape(24.dp))
            .auroraBounceClick { onManageAccount() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .auroraGlass(RoundedCornerShape(15.dp), fillAlpha = 0.18f),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = connectedEmail,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AuroraGlassChip(text = providerText, accent = AuroraColors.Cyan)
                AuroraGlassChip(text = "$unreadCount unread / $totalCount", accent = AuroraColors.Mint)
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .auroraGlass(RoundedCornerShape(12.dp), fillAlpha = 0.16f),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = "Switch account", tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }
}