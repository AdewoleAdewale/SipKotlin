package com.sipcore.mobile

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import kotlinx.coroutines.delay

@Composable
fun LiveKitMeetingRoom(
    companyId: Int,
    participantCompanyId: Int,
    meeting: SipCoreMeetingDto,
    currentExtension: String,
    participantDisplayName: String,
    mediaAccess: MeetingMediaTokenResponse,
    onLeave: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current

    var micEnabled by remember { mutableStateOf(true) }
    var cameraEnabled by remember { mutableStateOf(false) }
    var speakerEnabled by remember { mutableStateOf(true) }
    var connectionStateLabel by remember { mutableStateOf("Connecting...") }
    var roomInstance by remember { mutableStateOf<Room?>(null) }
    var participants by remember { mutableStateOf<List<LiveKitParticipantUiModel>>(emptyList()) }

    val localName = mediaAccess.participantName.ifBlank {
        participantDisplayName.ifBlank { currentExtension }
    }
    val localIdentity = mediaAccess.participantIdentity.ifBlank { currentExtension }

    fun buildLocalParticipant(
        isMic: Boolean,
        isCam: Boolean
    ): LiveKitParticipantUiModel {
        return LiveKitParticipantUiModel(
            identity = localIdentity,
            name = localName,
            isLocal = true,
            isMuted = !isMic,
            isCameraEnabled = isCam,
            isSpeaking = false
        )
    }

    fun updateParticipantsFromRoom(room: Room?) {
        val list = mutableListOf<LiveKitParticipantUiModel>()
        if (room != null) {
            val local = room.localParticipant
            val localMuted = !local.isMicrophoneEnabled
            val localCam = local.isCameraEnabled

            list.add(
                LiveKitParticipantUiModel(
                    identity = local.identity?.value ?: localIdentity,
                    name = local.name ?: localName,
                    isLocal = true,
                    isMuted = localMuted,
                    isCameraEnabled = localCam,
                    isSpeaking = local.isSpeaking
                )
            )

            room.remoteParticipants.values.forEach { remote ->
                val rIdentity = remote.identity?.value ?: remote.sid.value
                val rName = remote.name.orEmpty().ifBlank { rIdentity }
                val isAi = rIdentity.contains("ai", ignoreCase = true) ||
                        rName.contains("ai", ignoreCase = true) ||
                        rName.contains("notetaker", ignoreCase = true)

                list.add(
                    LiveKitParticipantUiModel(
                        identity = rIdentity,
                        name = rName,
                        isLocal = false,
                        isMuted = !remote.isSpeaking,
                        isCameraEnabled = remote.videoTrackPublications.any { (pub, track) -> pub.subscribed || track != null },
                        isSpeaking = remote.isSpeaking,
                        isAiNotetaker = isAi
                    )
                )
            }
        } else {
            list.add(buildLocalParticipant(micEnabled, cameraEnabled))
        }

        participants = list
    }

    LaunchedEffect(mediaAccess.serverUrl, mediaAccess.token) {
        if (mediaAccess.serverUrl.isBlank() || mediaAccess.token.isBlank()) {
            onError("Invalid server URL or token for LiveKit meeting.")
            return@LaunchedEffect
        }

        try {
            connectionStateLabel = "Connecting..."
            val room = LiveKit.create(appContext = context)
            roomInstance = room

            room.connect(
                url = mediaAccess.serverUrl,
                token = mediaAccess.token
            )

            connectionStateLabel = "Connected"
            updateParticipantsFromRoom(room)
        } catch (e: Exception) {
            connectionStateLabel = "Connection error"
            updateParticipantsFromRoom(null)
            onError(e.message ?: "Failed to connect to LiveKit video room.")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                roomInstance?.disconnect()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(micEnabled, cameraEnabled, roomInstance) {
        val room = roomInstance ?: return@LaunchedEffect
        try {
            room.localParticipant.setMicrophoneEnabled(micEnabled)
        } catch (_: Exception) {}
        try {
            room.localParticipant.setCameraEnabled(cameraEnabled)
        } catch (_: Exception) {}
        updateParticipantsFromRoom(room)
    }

    LiveKitMeetingStage(
        meeting = meeting,
        participantDisplayName = participantDisplayName,
        connectionStateLabel = connectionStateLabel,
        participants = if (participants.isEmpty()) {
            listOf(buildLocalParticipant(micEnabled, cameraEnabled))
        } else {
            participants
        },
        micEnabled = micEnabled,
        cameraEnabled = cameraEnabled,
        speakerEnabled = speakerEnabled,
        onToggleMic = {
            micEnabled = !micEnabled
        },
        onToggleCamera = {
            cameraEnabled = !cameraEnabled
        },
        onSwitchCamera = {
            // Camera switch logic if available
        },
        onToggleSpeaker = {
            speakerEnabled = !speakerEnabled
        },
        onLeave = {
            try {
                roomInstance?.disconnect()
            } catch (_: Exception) {}
            onLeave()
        }
    )
}

data class LiveKitParticipantUiModel(
    val identity: String,
    val name: String,
    val isLocal: Boolean = false,
    val isMuted: Boolean = false,
    val isCameraEnabled: Boolean = false,
    val isSpeaking: Boolean = false,
    val isAiNotetaker: Boolean = false,
    val videoContent: (@Composable () -> Unit)? = null
)

@Composable
fun LiveKitMeetingStage(
    meeting: SipCoreMeetingDto,
    participantDisplayName: String,
    connectionStateLabel: String,
    participants: List<LiveKitParticipantUiModel>,
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    speakerEnabled: Boolean,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onLeave: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showParticipantsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val durationFormatted = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .auroraFullCanvas()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // ================= FLOATING TOP TELEMETRY BAR =================
            LiveKitTopBar(
                title = meeting.title.ifBlank { "SIPCore Meeting" },
                roomNumber = meeting.conferenceNumber,
                duration = durationFormatted,
                connectionLabel = connectionStateLabel,
                aiActive = meeting.enableAiNotetaker ||
                        meeting.aiNotetakerStatus.equals("Active", ignoreCase = true),
                participantCount = participants.size,
                onOpenParticipants = { showParticipantsSheet = true }
            )

            Spacer(Modifier.height(12.dp))

            // ================= PARTICIPANT VIDEO / AVATAR GRID =================
            if (participants.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .auroraGlass(RoundedCornerShape(28.dp), fillAlpha = 0.06f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(color = AuroraColors.Cyan, strokeWidth = 3.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Connecting ${participantDisplayName.ifBlank { "to room" }}...",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Securing encrypted LiveKit media stream",
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                val columns = when {
                    participants.size <= 1 -> 1
                    participants.size <= 4 -> 2
                    else -> 2
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 104.dp)
                ) {
                    items(
                        items = participants,
                        key = { it.identity }
                    ) { participant ->
                        LiveKitParticipantTile(
                            participant = participant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (participants.size == 1) 440.dp else 210.dp)
                        )
                    }
                }
            }
        }

        // ================= FLOATING MEDIA CONTROL DOCK =================
        LiveKitControlDock(
            micEnabled = micEnabled,
            cameraEnabled = cameraEnabled,
            speakerEnabled = speakerEnabled,
            participantCount = participants.size,
            onToggleMic = onToggleMic,
            onToggleCamera = onToggleCamera,
            onSwitchCamera = onSwitchCamera,
            onToggleSpeaker = onToggleSpeaker,
            onOpenParticipants = { showParticipantsSheet = true },
            onLeave = onLeave,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 14.dp)
        )
    }

    if (showParticipantsSheet) {
        AlertDialog(
            onDismissRequest = { showParticipantsSheet = false },
            containerColor = AuroraColors.Navy,
            shape = RoundedCornerShape(28.dp),
            title = {
                AuroraSectionHeader(
                    title = "In This Room",
                    subtitle = "${participants.size} connected",
                    darkSurface = true
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(participants, key = { it.identity }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .auroraGlass(RoundedCornerShape(16.dp), fillAlpha = 0.08f)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (p.isAiNotetaker) Brush.linearGradient(
                                            listOf(AuroraColors.Violet, AuroraColors.Cyan)
                                        ) else AuroraGradients.Brand
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (p.isAiNotetaker) Icons.Default.AutoAwesome else Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (p.isLocal) "${p.name} (You)" else p.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (p.isAiNotetaker) "SIPCore AI Notetaker" else p.identity,
                                    color = Color.White.copy(alpha = 0.58f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }

                            Icon(
                                imageVector = if (p.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (p.isMuted) AuroraColors.Rose else AuroraColors.Mint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showParticipantsSheet = false }) {
                    Text("Close", color = AuroraColors.Cyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun LiveKitTopBar(
    title: String,
    roomNumber: String,
    duration: String,
    connectionLabel: String,
    aiActive: Boolean,
    participantCount: Int,
    onOpenParticipants: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auroraGlass(RoundedCornerShape(22.dp), fillAlpha = 0.09f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuroraPulseDot(color = AuroraColors.Mint, size = 8)
        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (roomNumber.isNotBlank()) "Room $roomNumber • $duration" else duration,
                    color = AuroraColors.Cyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (connectionLabel.isNotBlank()) {
                    Text(
                        text = "• $connectionLabel",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        if (aiActive) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AuroraColors.Violet.copy(alpha = 0.24f))
                    .border(1.dp, AuroraColors.Violet.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, null, tint = AuroraColors.Cyan, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("AI", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
                .auroraBounceClick { onOpenParticipants() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.People, null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(participantCount.toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LiveKitParticipantTile(
    participant: LiveKitParticipantUiModel,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(24.dp)
    val borderBrush = if (participant.isSpeaking) {
        AuroraGradients.Brand
    } else {
        AuroraGradients.GlassBorder
    }

    val initials = remember(participant.name) {
        participant.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.take(1).uppercase() }.ifBlank { "SC" }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (participant.isSpeaking) 14.dp else 4.dp,
                shape = tileShape,
                ambientColor = if (participant.isSpeaking) AuroraColors.Cyan else Color.Black
            )
            .clip(tileShape)
            .background(AuroraColors.SurfaceDark)
            .border(
                width = if (participant.isSpeaking) 2.dp else 1.dp,
                brush = borderBrush,
                shape = tileShape
            )
    ) {
        if (participant.isCameraEnabled && participant.videoContent != null) {
            participant.videoContent.invoke()
        } else {
            // Ambient avatar stage when camera is off
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(AuroraColors.Navy, AuroraColors.Ink)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(
                                if (participant.isAiNotetaker) Brush.linearGradient(
                                    listOf(AuroraColors.Violet, AuroraColors.Cyan)
                                ) else AuroraGradients.Brand
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (participant.isAiNotetaker) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        } else {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    if (participant.isSpeaking) {
                        Spacer(Modifier.height(10.dp))
                        SpeakingWaveBars()
                    }
                }
            }
        }

        // Bottom frosted nameplate
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(AuroraColors.Ink.copy(alpha = 0.74f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (participant.isLocal) "${participant.name} (You)" else participant.name,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (participant.isMuted) AuroraColors.Rose.copy(alpha = 0.22f)
                        else AuroraColors.Mint.copy(alpha = 0.22f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (participant.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = null,
                    tint = if (participant.isMuted) AuroraColors.Rose else AuroraColors.Mint,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun SpeakingWaveBars() {
    val infinite = rememberInfiniteTransition(label = "wave")
    val bar1 by infinite.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 1f, targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.45f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(16.dp)
    ) {
        listOf(bar1, bar2, bar3, bar2).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16f * fraction).dp)
                    .clip(CircleShape)
                    .background(AuroraColors.Cyan)
            )
        }
    }
}

@Composable
private fun LiveKitControlDock(
    micEnabled: Boolean,
    cameraEnabled: Boolean,
    speakerEnabled: Boolean,
    participantCount: Int,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onOpenParticipants: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black)
            .clip(RoundedCornerShape(28.dp))
            .background(AuroraColors.Ink.copy(alpha = 0.90f))
            .border(1.dp, AuroraGradients.GlassBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockMediaButton(
            icon = if (micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
            label = if (micEnabled) "Mute" else "Unmute",
            active = micEnabled,
            alert = !micEnabled,
            onClick = onToggleMic
        )

        DockMediaButton(
            icon = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
            label = "Video",
            active = cameraEnabled,
            onClick = onToggleCamera
        )

        DockMediaButton(
            icon = Icons.Default.Cameraswitch,
            label = "Flip",
            active = false,
            enabled = cameraEnabled,
            onClick = onSwitchCamera
        )

        DockMediaButton(
            icon = if (speakerEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
            label = "Audio",
            active = speakerEnabled,
            onClick = onToggleSpeaker
        )

        // End Meeting Pill
        Box(
            modifier = Modifier
                .size(52.dp)
                .shadow(14.dp, CircleShape, ambientColor = AuroraColors.DangerBright)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFDC2626))))
                .auroraBounceClick { onLeave() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CallEnd, contentDescription = "Leave meeting", tint = Color.White, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun DockMediaButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    alert: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.auroraBounceClick(enabled = enabled, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    when {
                        alert -> AuroraColors.Rose.copy(alpha = 0.22f)
                        active -> AuroraColors.Cyan.copy(alpha = 0.22f)
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        alert -> AuroraColors.Rose.copy(alpha = 0.55f)
                        active -> AuroraColors.Cyan.copy(alpha = 0.55f)
                        else -> Color.White.copy(alpha = 0.12f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> Color.White.copy(alpha = 0.30f)
                    alert -> AuroraColors.Rose
                    active -> AuroraColors.Cyan
                    else -> Color.White
                },
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = if (enabled) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.32f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}