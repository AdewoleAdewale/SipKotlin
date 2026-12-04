package com.sipcore.mobile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SIPCoreDrawer(
    state: SipUiState,
    onOpenHome: () -> Unit,
    onOpenWorkDesk: () -> Unit,
    onOpenMeetings: () -> Unit,
    onOpenEmail: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    content: @Composable (onOpenDrawer: () -> Unit) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    fun closeThen(action: () -> Unit) {
        scope.launch {
            drawerState.close()
            action()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color(0xFF020617).copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(308.dp),
                drawerContainerColor = AuroraColors.Ink,
                drawerShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .auroraFullCanvas()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sipcore_logo),
                                contentDescription = "SIPCore Logo",
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "SIPCore",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Enterprise Softphone",
                                color = AuroraColors.Cyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Active Extension Identity Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .auroraGlass(RoundedCornerShape(22.dp), fillAlpha = 0.08f)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "ACTIVE EXTENSION",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = state.extension.ifBlank { "—" },
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        (if (state.registered) AuroraColors.Mint else AuroraColors.Rose)
                                            .copy(alpha = 0.16f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AuroraPulseDot(
                                    color = if (state.registered) AuroraColors.Mint else AuroraColors.Rose,
                                    size = 7
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (state.registered) "Online" else "Offline",
                                    color = if (state.registered) AuroraColors.Mint else AuroraColors.Rose,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (state.companyName.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Business,
                                    contentDescription = null,
                                    tint = AuroraColors.Cyan.copy(alpha = 0.80f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = state.companyName,
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    DrawerSectionLabel("WORKSPACE")
                    Spacer(Modifier.height(8.dp))

                    AuroraDrawerItem(
                        icon = Icons.Default.Home,
                        label = "Dashboard",
                        selected = state.currentScreen == Screen.Home,
                        onClick = { closeThen { onOpenHome() } }
                    )
                    AuroraDrawerItem(
                        icon = Icons.Default.Assignment,
                        label = "WorkDesk",
                        badgeText = "Tasks",
                        selected = state.currentScreen in listOf(
                            Screen.WorkDesk,
                            Screen.WorkDeskTask,
                            Screen.WorkDeskCreateTask,
                            Screen.WorkDeskApprovals,
                            Screen.WorkDeskEditTask
                        ),
                        onClick = { closeThen { onOpenWorkDesk() } }
                    )
                    AuroraDrawerItem(
                        icon = Icons.Default.VideoCall,
                        label = "Meetings",
                        selected = state.currentScreen in listOf(
                            Screen.MeetingHome,
                            Screen.MeetingCreate,
                            Screen.MeetingDetail
                        ),
                        onClick = { closeThen { onOpenMeetings() } }
                    )
                    AuroraDrawerItem(
                        icon = Icons.Default.Email,
                        label = "Email",
                        selected = state.currentScreen in listOf(
                            Screen.Email,
                            Screen.EmailDetail,
                            Screen.EmailCompose,
                            Screen.EmailThread
                        ),
                        onClick = { closeThen { onOpenEmail() } }
                    )

                    Spacer(Modifier.height(18.dp))

                    DrawerSectionLabel("ACCOUNT & SYSTEM")
                    Spacer(Modifier.height(8.dp))

                    AuroraDrawerItem(
                        icon = Icons.Default.Person,
                        label = "Profile & Identity",
                        selected = state.currentScreen == Screen.Profile,
                        onClick = { closeThen { onOpenProfile() } }
                    )
                    AuroraDrawerItem(
                        icon = Icons.Default.Settings,
                        label = "Settings & PSTN Wallet",
                        selected = state.currentScreen == Screen.Settings,
                        onClick = { closeThen { onOpenSettings() } }
                    )

                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(AuroraColors.Rose.copy(alpha = 0.14f))
                            .border(1.dp, AuroraColors.Rose.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                            .auroraBounceClick { closeThen { onLogout() } }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Sign out",
                            tint = AuroraColors.Rose,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Sign out of extension",
                            color = AuroraColors.Rose,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    ) {
        content { scope.launch { drawerState.open() } }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.45f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun AuroraDrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) Brush.horizontalGradient(
                    listOf(AuroraColors.Cyan.copy(alpha = 0.22f), AuroraColors.Violet.copy(alpha = 0.18f))
                ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) AuroraColors.Cyan.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .auroraBounceClick { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (selected) AuroraColors.Cyan.copy(alpha = 0.22f)
                    else Color.White.copy(alpha = 0.06f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) AuroraColors.Cyan else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = label,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.80f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )

        if (badgeText != null) {
            Text(
                text = badgeText,
                color = AuroraColors.Cyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AuroraColors.Cyan.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}