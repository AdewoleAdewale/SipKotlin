package com.sipcore.mobile

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.WindowManager
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import io.livekit.android.room.track.LocalVideoTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import livekit.org.webrtc.SurfaceViewRenderer
import io.livekit.android.room.track.screencapture.ScreenCaptureParams
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private data class MeetingVideoTile(
    val key: String,
    val participantName: String,
    val track: VideoTrack,
    val isLocal: Boolean,
    val isScreenShare: Boolean
)


private data class LiveKitParticipantUi(
    val identity: String,
    val displayName: String,
    val isLocal: Boolean,
    val isAiNotetaker: Boolean
)

/**
 * Native Android LiveKit meeting room.
 *
 * Voice, camera, remote video and screen-share media are carried by LiveKit.
 * The existing FusionPBX conference number can still be exposed separately
 * through the Meetings page as a voice-only fallback.
 */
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
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val cleanupScope = remember {
        CoroutineScope(
            SupervisorJob() + Dispatchers.IO
        )
    }
    val room = remember(context) { LiveKit.create(context.applicationContext) }
    val videoTiles = remember { mutableStateListOf<MeetingVideoTile>() }
    val roomParticipants = remember { mutableStateListOf<LiveKitParticipantUi>() }

    var connecting by remember { mutableStateOf(true) }
    var connected by remember { mutableStateOf(false) }
    var microphoneEnabled by remember { mutableStateOf(false) }
    var cameraEnabled by remember { mutableStateOf(false) }
    var screenShareEnabled by remember { mutableStateOf(false) }
    var microphoneBusy by remember { mutableStateOf(false) }
    var cameraBusy by remember { mutableStateOf(false) }
    var screenShareBusy by remember { mutableStateOf(false) }
    var cameraSwitchBusy by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Connecting to meeting media…") }
    var eventJob by remember { mutableStateOf<Job?>(null) }
    var monitorJob by remember { mutableStateOf<Job?>(null) }
    var joinedReported by remember { mutableStateOf(false) }
    var leftReported by remember { mutableStateOf(false) }

    var explicitLeaveRequested by remember {
        mutableStateOf(false)
    }

    var appInBackground by remember {
        mutableStateOf(false)
    }

    fun upsertTile(
        key: String,
        name: String,
        track: VideoTrack,
        isLocal: Boolean,
        isScreenShare: Boolean
    ) {
        val index = videoTiles.indexOfFirst { it.key == key }
        val tile = MeetingVideoTile(
            key = key,
            participantName = name.ifBlank { "Participant" },
            track = track,
            isLocal = isLocal,
            isScreenShare = isScreenShare
        )

        if (index >= 0) {
            videoTiles[index] = tile
        } else {
            videoTiles.add(tile)
        }
    }


    fun looksLikeAiNotetaker(
        identity: String,
        displayName: String
    ): Boolean {
        val combined =
            "$identity $displayName"
                .lowercase()

        return combined.contains("sipcore-meeting-notetaker") ||
                combined.contains("notetaker") ||
                combined.contains("note taker") ||
                combined.contains("sipcore ai")
    }

    fun upsertRoomParticipant(
        identity: String,
        displayName: String,
        isLocal: Boolean
    ) {
        val cleanIdentity =
            identity.trim().ifBlank {
                if (isLocal) {
                    mediaAccess.participantIdentity.ifBlank {
                        currentExtension.trim()
                    }
                } else {
                    displayName.trim()
                }
            }

        val cleanName =
            displayName.trim().ifBlank {
                if (isLocal) {
                    participantDisplayName.ifBlank {
                        currentExtension.trim()
                    }
                } else {
                    cleanIdentity
                }
            }

        val ui =
            LiveKitParticipantUi(
                identity = cleanIdentity,
                displayName = cleanName.ifBlank { "Participant" },
                isLocal = isLocal,
                isAiNotetaker =
                    looksLikeAiNotetaker(
                        cleanIdentity,
                        cleanName
                    )
            )

        val index =
            roomParticipants.indexOfFirst {
                it.identity.equals(
                    ui.identity,
                    ignoreCase = true
                )
            }

        if (index >= 0) {
            roomParticipants[index] = ui
        } else {
            roomParticipants.add(ui)
        }
    }

    fun removeRoomParticipant(
        identity: String
    ) {
        roomParticipants.removeAll {
            it.identity.equals(
                identity.trim(),
                ignoreCase = true
            )
        }
    }

    suspend fun reportPresence(joined: Boolean) {
        if (joined && joinedReported) return
        if (!joined && leftReported) return

        try {
            val request = MeetingParticipantPresenceRequest(
                participantCompanyId = participantCompanyId,
                extensionNumber = currentExtension.trim()
            )

            if (joined) {
                ApiClient.api.markMeetingParticipantJoined(
                    companyId = companyId,
                    meetingId = meeting.meetingId,
                    request = request
                )
            } else {
                ApiClient.api.markMeetingParticipantLeft(
                    companyId = companyId,
                    meetingId = meeting.meetingId,
                    request = request
                )
            }

            if (joined) {
                joinedReported = true
                leftReported = false
            } else {
                leftReported = true
            }
        } catch (_: Exception) {
            // Presence reporting must not prevent entering or leaving media.
        }
    }

    suspend fun leaveRoom(reportLeft: Boolean = true) {
        try {
            room.localParticipant.setScreenShareEnabled(false)
        } catch (_: Exception) {
        }

        try {
            room.localParticipant.setCameraEnabled(false)
        } catch (_: Exception) {
        }

        try {
            room.localParticipant.setMicrophoneEnabled(false)
        } catch (_: Exception) {
        }

        try {
            room.disconnect()
        } catch (_: Exception) {
        }

        if (reportLeft) {
            reportPresence(joined = false)
        }

        connected = false
        connecting = false
        videoTiles.clear()
        roomParticipants.clear()
    }


    /*
     * Keep the display awake only while this meeting screen is composed.
     * Android's normal timeout policy is restored automatically on leave.
     */
    DisposableEffect(activity) {
        activity?.window?.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        onDispose {
            activity?.window?.clearFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    DisposableEffect(
        lifecycleOwner,
        connected,
        screenShareEnabled
    ) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        appInBackground = false

                        if (connected) {
                            statusText =
                                if (screenShareEnabled) {
                                    "Your screen is being shared."
                                } else {
                                    "Connected to ${
                                        meeting.title.ifBlank {
                                            "SIPCore Meeting"
                                        }
                                    }"
                                }
                        }
                    }

                    Lifecycle.Event.ON_STOP -> {
                        appInBackground = true

                        if (connected && screenShareEnabled) {
                            statusText =
                                "Screen sharing continues in the background."
                        }
                    }

                    else -> Unit
                }
            }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val missing = grants.filterValues { !it }.keys
        if (missing.isNotEmpty()) {
            onError("Camera and microphone permissions are required for video meetings.")
        }
    }

    val screenCaptureLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode != Activity.RESULT_OK) {
                screenShareBusy = false
                return@rememberLauncherForActivityResult
            }

            val captureIntent = result.data

            if (captureIntent == null) {
                screenShareBusy = false
                onError("Screen capture permission data is missing.")
                return@rememberLauncherForActivityResult
            }

            scope.launch {
                try {
                    val ok =
                        room.localParticipant
                            .setScreenShareEnabled(
                                enabled = true,
                                screenCaptureParams =
                                    ScreenCaptureParams(
                                        mediaProjectionPermissionResultData =
                                            captureIntent
                                    )
                            )

                    screenShareEnabled = ok

                    statusText =
                        if (ok) {
                            "Your screen is being shared."
                        } else {
                            "Screen sharing could not be started."
                        }

                } catch (exception: Exception) {
                    onError(
                        exception.message
                            ?: "Screen sharing could not be started."
                    )
                } finally {
                    screenShareBusy = false
                }
            }
        }

    LaunchedEffect(Unit) {
        val missingPermissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        ).filter {
            ContextCompat.checkSelfPermission(context, it) !=
                    PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        }

        if (!mediaAccess.success ||
            mediaAccess.serverUrl.isBlank() ||
            mediaAccess.token.isBlank()
        ) {
            connecting = false
            onError(mediaAccess.message ?: "LiveKit meeting access is incomplete.")
            return@LaunchedEffect
        }

        eventJob = launch {
            room.events.collect { event ->
                when (event) {
                    is RoomEvent.ParticipantConnected -> {
                        upsertRoomParticipant(
                            identity =
                                event.participant.identity?.value.orEmpty(),
                            displayName =
                                event.participant.name
                                    ?.ifBlank {
                                        event.participant.identity
                                            ?.value.orEmpty()
                                    }
                                    ?: event.participant.identity
                                        ?.value.orEmpty(),
                            isLocal = false
                        )
                    }

                    is RoomEvent.ParticipantDisconnected -> {
                        removeRoomParticipant(
                            event.participant.identity?.value.orEmpty()
                        )

                        videoTiles.removeAll { tile ->
                            tile.key.contains(
                                "remote:${event.participant.identity?.value.orEmpty()}:"
                            )
                        }
                    }

                    is RoomEvent.TrackSubscribed -> {
                        val track = event.track
                        if (track is VideoTrack) {
                            val sourceName = event.publication.source.name
                            upsertTile(
                                key = "remote:${event.participant.identity?.value.orEmpty()}:$sourceName",
                                name = event.participant.name
                                    ?.ifBlank { event.participant.identity?.value.orEmpty() }
                                    ?: event.participant.identity?.value.orEmpty(),
                                track = track,
                                isLocal = false,
                                isScreenShare = sourceName.contains(
                                    "SCREEN",
                                    ignoreCase = true
                                )
                            )
                        }
                    }

                    is RoomEvent.TrackUnsubscribed -> {
                        val track = event.track
                        if (track is VideoTrack) {
                            videoTiles.removeAll { it.track === track }
                        }
                    }

                    is RoomEvent.Disconnected -> {
                        connected = false
                        connecting = false
                        statusText = "Disconnected from meeting media."
                    }

                    else -> Unit
                }
            }
        }

        try {
            room.connect(
                mediaAccess.serverUrl,
                mediaAccess.token
            )

            connected = true
            connecting = false
            statusText = "Connected to ${meeting.title.ifBlank { "SIPCore Meeting" }}"

            upsertRoomParticipant(
                identity =
                    mediaAccess.participantIdentity.ifBlank {
                        currentExtension.trim()
                    },
                displayName =
                    participantDisplayName.ifBlank {
                        mediaAccess.participantName.ifBlank {
                            currentExtension.trim()
                        }
                    },
                isLocal = true
            )

            room.remoteParticipants.values.forEach { participant ->
                upsertRoomParticipant(
                    identity =
                        participant.identity?.value.orEmpty(),
                    displayName =
                        participant.name
                            ?.ifBlank {
                                participant.identity?.value.orEmpty()
                            }
                            ?: participant.identity?.value.orEmpty(),
                    isLocal = false
                )
            }

            reportPresence(joined = true)

            monitorJob = launch {
                while (connected) {
                    delay(5_000)

                    try {
                        val meetingResponse = ApiClient.api.getMeeting(
                            companyId = companyId,
                            meetingId = meeting.meetingId,
                            extension = currentExtension.trim()
                        )

                        val currentStatus = meetingResponse.meeting?.status.orEmpty()
                        val terminal = currentStatus.equals("Ended", true) ||
                                currentStatus.equals("Cancelled", true) ||
                                currentStatus.equals("Expired", true)

                        val participantsResponse = ApiClient.api.getMeetingParticipants(
                            companyId = companyId,
                            meetingId = meeting.meetingId,
                            extension = currentExtension.trim()
                        )

                        val me = participantsResponse.participants.firstOrNull {
                            it.companyId == participantCompanyId &&
                                    it.extensionNumber.equals(
                                        currentExtension.trim(),
                                        ignoreCase = true
                                    )
                        }

                        if (terminal || me?.isKicked == true || me?.isInvited == false) {
                            statusText = when {
                                me?.isKicked == true -> "You were removed from the meeting."
                                terminal -> "The meeting has ended."
                                else -> "Your meeting invitation is no longer active."
                            }

                            leaveRoom(reportLeft = true)
                            onError(statusText)
                            onLeave()
                            break
                        }
                    } catch (_: Exception) {
                        // A temporary refresh failure must not disconnect active media.
                    }
                }
            }
        } catch (exception: Exception) {
            connecting = false
            connected = false
            onError(exception.message ?: "The LiveKit room could not be connected.")
        }
    }

    DisposableEffect(room) {
        onDispose {
            val shouldDisconnect =
                explicitLeaveRequested ||
                        activity?.isFinishing == true

            if (shouldDisconnect) {
                eventJob?.cancel()
                monitorJob?.cancel()

                cleanupScope.launch {
                    leaveRoom(reportLeft = true)
                }
            }
        }
    }

    BackHandler {
        if (!leaving) {
            explicitLeaveRequested = true
            leaving = true

            scope.launch {
                leaveRoom(reportLeft = true)
                onLeave()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF071426))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!leaving) {
                        explicitLeaveRequested = true
                        leaving = true

                        scope.launch {
                            leaveRoom(reportLeft = true)
                            onLeave()
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meeting.title.ifBlank { "SIPCore Meeting" },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = statusText,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            if (connecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            }
        }


        if (roomParticipants.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Participants",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = "${roomParticipants.size} connected",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(6.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    lazyRowItems(
                        items = roomParticipants,
                        key = { participant ->
                            participant.identity.ifBlank {
                                participant.displayName
                            }
                        }
                    ) { participant ->
                        LiveKitParticipantChip(
                            participant = participant
                        )
                    }
                }

                Spacer(Modifier.height(5.dp))
            }
        }

        if (videoTiles.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF10243D)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (connected) {
                            "Waiting for participant video"
                        } else {
                            "Connecting to video meeting"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = participantDisplayName.ifBlank { currentExtension },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            val regularVideoCount =
                videoTiles.count { !it.isScreenShare }

            val columnCount =
                when {
                    regularVideoCount <= 1 -> 1
                    regularVideoCount <= 4 -> 2
                    else -> 3
                }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = videoTiles,
                    key = { tile -> tile.key },
                    contentType = { tile ->
                        if (tile.isScreenShare) {
                            "screen"
                        } else {
                            "camera"
                        }
                    },
                    span = { tile ->
                        if (tile.isScreenShare) {
                            GridItemSpan(maxLineSpan)
                        } else {
                            GridItemSpan(1)
                        }
                    }
                ) { tile ->
                    LiveKitVideoTile(
                        room = room,
                        tile = tile,
                        compact = columnCount >= 3
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = 10.dp,
                    bottom = 10.dp
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF10243D)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MeetingMediaButton(
                    icon = if (microphoneEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                    label = if (microphoneEnabled) "Mute" else "Unmute",
                    active = microphoneEnabled,
                    enabled = connected && !microphoneBusy && !leaving
                ) {
                    scope.launch {
                        microphoneBusy = true

                        try {
                            val requestedEnabled = !microphoneEnabled

                            /*
                             * LiveKit returns whether the operation completed
                             * successfully. It does not represent the requested
                             * muted/unmuted UI state.
                             */
                            val operationSucceeded =
                                room.localParticipant
                                    .setMicrophoneEnabled(requestedEnabled)

                            if (operationSucceeded) {
                                microphoneEnabled = requestedEnabled
                                statusText =
                                    if (requestedEnabled) {
                                        "Microphone unmuted."
                                    } else {
                                        "Microphone muted."
                                    }
                            } else {
                                onError(
                                    if (requestedEnabled) {
                                        "Microphone could not be unmuted."
                                    } else {
                                        "Microphone could not be muted."
                                    }
                                )
                            }
                        } catch (exception: Exception) {
                            onError(
                                exception.message
                                    ?: "Microphone could not be changed."
                            )
                        } finally {
                            microphoneBusy = false
                        }
                    }
                }

                MeetingMediaButton(
                    icon = if (cameraEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    label = if (cameraEnabled) "Stop video" else "Start video",
                    active = cameraEnabled,
                    enabled = connected &&
                            mediaAccess.canPublish &&
                            !cameraBusy &&
                            !leaving
                ) {
                    scope.launch {
                        cameraBusy = true

                        try {
                            val requestedEnabled = !cameraEnabled
                            val changed = room.localParticipant
                                .setCameraEnabled(requestedEnabled)

                            cameraEnabled = changed && requestedEnabled

                            if (cameraEnabled) {
                                var localVideo: VideoTrack? = null
                                var attempts = 0

                                /*
                                 * Publishing the camera track is asynchronous.
                                 * Wait briefly for the publication instead of
                                 * immediately creating an empty/black renderer.
                                 */
                                while (
                                    localVideo == null &&
                                    attempts < 25 &&
                                    cameraEnabled
                                ) {
                                    localVideo =
                                        room.localParticipant
                                            .videoTrackPublications
                                            .mapNotNull { (_, publishedTrack) ->
                                                publishedTrack as? VideoTrack
                                            }
                                            .firstOrNull()

                                    if (localVideo == null) {
                                        delay(80)
                                    }

                                    attempts++
                                }

                                if (localVideo != null) {
                                    upsertTile(
                                        key = "local:camera",
                                        name = participantDisplayName.ifBlank { "You" },
                                        track = localVideo,
                                        isLocal = true,
                                        isScreenShare = false
                                    )
                                    statusText = "Camera started."
                                } else {
                                    cameraEnabled = false
                                    room.localParticipant.setCameraEnabled(false)
                                    videoTiles.removeAll { it.key == "local:camera" }
                                    onError("The camera opened but no video track became available.")
                                }
                            } else {
                                videoTiles.removeAll { it.key == "local:camera" }
                                statusText = "Camera stopped."
                            }
                        } catch (exception: Exception) {
                            cameraEnabled = false
                            videoTiles.removeAll { it.key == "local:camera" }
                            onError(exception.message ?: "Camera could not be changed.")
                        } finally {
                            cameraBusy = false
                        }
                    }
                }

                MeetingMediaButton(
                    icon = if (screenShareEnabled) {
                        Icons.Default.StopScreenShare
                    } else {
                        Icons.Default.PresentToAll
                    },
                    label = if (screenShareEnabled) "Stop share" else "Share",
                    active = screenShareEnabled,
                    enabled = connected &&
                            mediaAccess.canPublishScreenShare &&
                            !screenShareBusy &&
                            !leaving
                ) {
                    if (screenShareEnabled) {
                        scope.launch {
                            screenShareBusy = true
                            try {
                                room.localParticipant.setScreenShareEnabled(false)
                                screenShareEnabled = false
                                videoTiles.removeAll { it.key == "local:screen" }
                            } catch (exception: Exception) {
                                onError(exception.message ?: "Screen sharing could not be stopped.")
                            } finally {
                                screenShareBusy = false
                            }
                        }
                    } else {
                        screenShareBusy = true
                        val projectionManager = context.getSystemService(
                            Context.MEDIA_PROJECTION_SERVICE
                        ) as MediaProjectionManager
                        screenCaptureLauncher.launch(
                            projectionManager.createScreenCaptureIntent()
                        )
                    }
                }

                MeetingMediaButton(
                    icon = Icons.Default.Cameraswitch,
                    label = "Switch",
                    active = false,
                    enabled = connected && cameraEnabled && !cameraSwitchBusy && !leaving
                ) {
                    scope.launch {
                        cameraSwitchBusy = true
                        try {
                            val track = room.localParticipant.videoTrackPublications
                                .mapNotNull { (_, publishedTrack) ->
                                    publishedTrack as? LocalVideoTrack
                                }
                                .firstOrNull()

                            if (track == null) {
                                onError("The active camera track is not available yet.")
                            } else {
                                track.switchCamera()
                                statusText = "Camera switched."
                            }
                        } catch (exception: Exception) {
                            onError(exception.message ?: "Camera could not be switched.")
                        } finally {
                            cameraSwitchBusy = false
                        }
                    }
                }

                MeetingMediaButton(
                    icon = Icons.Default.CallEnd,
                    label = "Leave",
                    active = true,
                    enabled = !leaving,
                    destructive = true
                ) {
                    if (!leaving) {
                        explicitLeaveRequested = true
                        leaving = true

                        scope.launch {
                            leaveRoom(reportLeft = true)
                            onLeave()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveKitParticipantChip(
    participant: LiveKitParticipantUi
) {
    val background =
        if (participant.isAiNotetaker) {
            Color(0xFF7C3AED).copy(alpha = 0.24f)
        } else {
            Color.White.copy(alpha = 0.10f)
        }

    Card(
        shape = RoundedCornerShape(50),
        colors =
            CardDefaults.cardColors(
                containerColor = background
            )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector =
                    if (participant.isAiNotetaker) {
                        Icons.Default.SmartToy
                    } else {
                        Icons.Default.Person
                    },
                contentDescription = null,
                tint =
                    if (participant.isAiNotetaker) {
                        Color(0xFFD8B4FE)
                    } else {
                        Color.White.copy(alpha = 0.82f)
                    },
                modifier = Modifier.size(16.dp)
            )

            Spacer(Modifier.width(5.dp))

            Text(
                text = buildString {
                    append(
                        if (participant.isAiNotetaker) {
                            "SIPCore AI Notetaker"
                        } else {
                            participant.displayName
                        }
                    )

                    if (participant.isLocal) {
                        append(" (You)")
                    }
                },
                color = Color.White,
                fontSize = 11.sp,
                fontWeight =
                    if (participant.isAiNotetaker) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveKitVideoTile(
    room: Room,
    tile: MeetingVideoTile,
    compact: Boolean
) {
    val context = LocalContext.current

    /*
     * Keep one renderer for the lifetime of this tile.
     * Recreating SurfaceViewRenderer during recomposition can detach the
     * active track and leave a black SurfaceView.
     */
    val renderer = remember(tile.key) {
        SurfaceViewRenderer(context).also { createdRenderer ->
            room.initVideoRenderer(createdRenderer)
            createdRenderer.setEnableHardwareScaler(true)
            createdRenderer.setMirror(
                tile.isLocal && !tile.isScreenShare
            )
        }
    }

    DisposableEffect(tile.track, renderer) {
        tile.track.addRenderer(renderer)

        onDispose {
            try {
                tile.track.removeRenderer(renderer)
            } catch (_: Exception) {
            }

            try {
                renderer.release()
            } catch (_: Exception) {
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(
                when {
                    tile.isScreenShare -> 16f / 9f
                    compact -> 0.82f
                    else -> 4f / 3f
                }
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF10243D)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = {
                    renderer
                },
                update = { currentRenderer ->
                    currentRenderer.setMirror(
                        tile.isLocal && !tile.isScreenShare
                    )
                },
                modifier = Modifier.fillMaxSize()
            )

            Text(
                text = buildString {
                    append(tile.participantName)
                    if (tile.isLocal) append(" (You)")
                    if (tile.isScreenShare) append(" • Screen")
                },
                color = Color.White,
                fontSize = if (compact) 10.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun MeetingMediaButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(48.dp),
            contentPadding = PaddingValues(0.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = when {
                    destructive -> Color(0xFFDC2626)
                    active -> SIPCoreColors.Primary
                    else -> Color.White.copy(alpha = 0.14f)
                },
                contentColor = Color.White,
                disabledContainerColor = Color.White.copy(alpha = 0.06f),
                disabledContentColor = Color.White.copy(alpha = 0.35f)
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = if (enabled) 0.88f else 0.35f),
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}
