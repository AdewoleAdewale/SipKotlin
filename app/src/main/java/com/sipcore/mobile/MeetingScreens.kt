package com.sipcore.mobile

import android.util.Log
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalContext

private enum class MeetingsScreen {
    Home,
    Create,
    Detail,
    Media
}

private enum class MeetingCategory(
    val title: String,
    val subtitle: String
) {
    Live(
        title = "Live Meetings",
        subtitle = "Meetings currently in progress"
    ),

    Locked(
        title = "Locked Meetings",
        subtitle = "Meetings that are currently closed"
    ),

    Scheduled(
        title = "Scheduled Meetings",
        subtitle = "Meetings waiting to be started"
    ),

    Ended(
        title = "Ended Meetings",
        subtitle = "Completed meetings"
    ),

    Other(
        title = "Other Meetings",
        subtitle = "Expired, cancelled or uncategorized meetings"
    )
}

/**
 * Complete SIPCore meetings module.
 *
 * This composable:
 *
 * - Loads meetings from the API.
 * - Creates meetings.
 * - Opens meeting details.
 * - Starts and ends meetings.
 * - Locks and unlocks meetings.
 * - Loads live members.
 * - Mutes, unmutes and removes members.
 * - Groups meetings into collapsible categories.
 */
@Composable
fun MeetingsPage(
    companyId: Int,
    currentExtension: String,
    contacts: List<ContactUi>,
    onJoinMeeting: (meeting: SipCoreMeetingDto) -> Unit
) {
    val api = ApiClient.api
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember {
        mutableStateOf(MeetingsScreen.Home)
    }

    var meetings by remember {
        mutableStateOf<List<SipCoreMeetingDto>>(emptyList())
    }

    var selectedMeeting by remember {
        mutableStateOf<SipCoreMeetingDto?>(null)
    }

    var selectedMeetingId by remember {
        mutableStateOf("")
    }

    var selectedConferenceNumber by remember {
        mutableStateOf("")
    }

    var liveMembers by remember {
        mutableStateOf<List<MeetingLiveMemberDto>>(emptyList())
    }

    var isLoadingMeetings by remember {
        mutableStateOf(false)
    }

    var isLoadingMeeting by remember {
        mutableStateOf(false)
    }

    var isLoadingLiveMembers by remember {
        mutableStateOf(false)
    }

    var isCreatingMeeting by remember {
        mutableStateOf(false)
    }

    var activeAction by remember {
        mutableStateOf<String?>(null)
    }

    var mediaMeeting by remember {
        mutableStateOf<SipCoreMeetingDto?>(null)
    }

    var mediaAccess by remember {
        mutableStateOf<MeetingMediaTokenResponse?>(null)
    }

    var isJoiningVideo by remember {
        mutableStateOf(false)
    }

    suspend fun showMessage(message: String) {
        snackbarHostState.showSnackbar(message)
    }

    fun loadMeetings() {
        if (companyId <= 0 || currentExtension.isBlank()) {
            return
        }

        scope.launch {
            isLoadingMeetings = true

            try {
                val response = api.getMeetings(
                    companyId = companyId,
                    extension = currentExtension.trim()
                )

                Log.d(
                    "SIPCORE_MEETING_ID",
                    "List response success=${response.success}, " +
                            "count=${response.meetings.size}, " +
                            "message=${response.message.orEmpty()}"
                )

                response.meetings.forEachIndexed { index, item ->
                    Log.d(
                        "SIPCORE_MEETING_ID",
                        "Meeting[$index] " +
                                "id='${item.meetingId}', " +
                                "title='${item.title}', " +
                                "conference='${item.conferenceNumber}', " +
                                "companyId=${item.companyId}, " +
                                "status='${item.status}'"
                    )
                }

                if (response.success) {
                    meetings = response.meetings
                } else {
                    showMessage(
                        response.message ?: "Could not load meetings."
                    )
                }
            } catch (exception: Exception) {
                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Could not load meetings."
                    )
                )
            } finally {
                isLoadingMeetings = false
            }
        }
    }

    fun loadMeeting(
        meetingId: String,
        conferenceNumber: String = ""
    ) {
        if (meetingId.isBlank()) {
            return
        }

        scope.launch {
            isLoadingMeeting = true

            try {
                val response = api.getMeeting(
                    companyId = companyId,
                    meetingId = meetingId.trim(),
                    extension = currentExtension.trim()
                )

                Log.d(
                    "SIPCORE_MEETING_ID",
                    "Single response success=${response.success}, " +
                            "requestedId='$meetingId', " +
                            "returnedId='${response.meeting?.meetingId.orEmpty()}', " +
                            "title='${response.meeting?.title.orEmpty()}', " +
                            "conference='${response.meeting?.conferenceNumber.orEmpty()}'"
                )

                if (response.success && response.meeting != null) {
                    val returnedMeeting =
                        response.meeting.copy(
                            joinUrl =
                                response.meeting.joinUrl.ifBlank {
                                    response.joinUrl
                                }
                        )
                    val resolvedId =
                        returnedMeeting.meetingId
                            .trim()
                            .ifBlank {
                                meetingId.trim()
                            }

                    selectedMeeting =
                        if (returnedMeeting.meetingId.isBlank() &&
                            resolvedId.isNotBlank()
                        ) {
                            returnedMeeting.copy(
                                meetingId = resolvedId
                            )
                        } else {
                            returnedMeeting
                        }

                    selectedMeetingId = resolvedId
                    selectedConferenceNumber =
                        returnedMeeting.conferenceNumber
                            .ifBlank {
                                conferenceNumber
                            }

                    currentScreen = MeetingsScreen.Detail
                } else {
                    showMessage(
                        response.message ?: "Could not load meeting."
                    )
                }
            } catch (exception: Exception) {
                selectedMeetingId = meetingId
                selectedConferenceNumber = conferenceNumber

                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Could not load meeting."
                    )
                )
            } finally {
                isLoadingMeeting = false
            }
        }
    }

    fun refreshSelectedMeeting() {
        if (selectedMeetingId.isBlank()) {
            return
        }

        loadMeeting(
            meetingId = selectedMeetingId,
            conferenceNumber = selectedConferenceNumber
        )
    }

    fun loadLiveMembers() {
        if (selectedMeetingId.isBlank()) {
            return
        }

        scope.launch {
            isLoadingLiveMembers = true

            try {
                val response = api.getLiveMeetingMembers(
                    companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                    meetingId = selectedMeetingId,
                    extension = currentExtension.trim()
                )

                if (response.success) {
                    liveMembers = response.liveMembers
                } else {
                    showMessage("Could not load live members.")
                }
            } catch (exception: Exception) {
                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Could not load live members."
                    )
                )
            } finally {
                isLoadingLiveMembers = false
            }
        }
    }

    fun performMeetingAction(
        actionName: String,
        action: suspend () -> MeetingControlResponse
    ) {
        if (activeAction != null) {
            return
        }

        scope.launch {
            activeAction = actionName

            try {
                val response = action()

                if (response.success && response.meeting != null) {
                    val returnedMeeting = response.meeting
                    val resolvedId =
                        returnedMeeting.meetingId
                            .trim()
                            .ifBlank {
                                selectedMeetingId.trim()
                            }

                    val normalizedMeeting =
                        if (returnedMeeting.meetingId.isBlank() &&
                            resolvedId.isNotBlank()
                        ) {
                            returnedMeeting.copy(
                                meetingId = resolvedId
                            )
                        } else {
                            returnedMeeting
                        }

                    selectedMeeting = normalizedMeeting
                    selectedMeetingId = resolvedId
                    selectedConferenceNumber =
                        normalizedMeeting.conferenceNumber

                    meetings = meetings.map { existing ->
                        if (existing.meetingId == resolvedId) {
                            normalizedMeeting
                        } else {
                            existing
                        }
                    }

                    showMessage(
                        when (actionName) {
                            "start" -> "Meeting started."
                            "end" -> "Meeting ended."
                            "lock" -> "Meeting locked."
                            "unlock" -> "Meeting unlocked."
                            else -> "Meeting updated."
                        }
                    )

                    loadMeetings()

                    if (actionName == "start" ||
                        actionName == "unlock"
                    ) {
                        loadLiveMembers()
                    }

                    if (actionName == "end") {
                        liveMembers = emptyList()
                    }
                } else {
                    showMessage(
                        response.message
                            ?: "Meeting action was not completed."
                    )
                }
            } catch (exception: Exception) {
                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Meeting action failed."
                    )
                )
            } finally {
                activeAction = null
            }
        }
    }

    fun performMemberAction(
        actionName: String,
        member: MeetingLiveMemberDto,
        action: suspend () -> SimpleSuccessResponse
    ) {
        if (activeAction != null) {
            return
        }

        scope.launch {
            activeAction =
                "${actionName}_${member.memberId}"

            try {
                val response = action()

                if (response.success) {
                    showMessage(
                        when (actionName) {
                            "mute" ->
                                "${member.displayName.ifBlank {
                                    member.extensionNumber
                                }} muted."

                            "unmute" ->
                                "${member.displayName.ifBlank {
                                    member.extensionNumber
                                }} unmuted."

                            "kick" ->
                                "${member.displayName.ifBlank {
                                    member.extensionNumber
                                }} removed."

                            else ->
                                "Participant updated."
                        }
                    )

                    loadLiveMembers()
                } else {
                    showMessage(
                        response.message
                            ?: "Participant action failed."
                    )
                }
            } catch (exception: Exception) {
                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Participant action failed."
                    )
                )
            } finally {
                activeAction = null
            }
        }
    }

    fun joinVideoMeeting(meeting: SipCoreMeetingDto) {
        if (isJoiningVideo || meeting.meetingId.isBlank()) {
            return
        }

        if (!meeting.status.equals("Live", ignoreCase = true)) {
            scope.launch { showMessage("Start the meeting before joining video.") }
            return
        }

        if (meeting.isLocked &&
            !meeting.createdByExtension
                .trim()
                .substringBefore("@")
                .equals(
                    currentExtension.trim().substringBefore("@"),
                    ignoreCase = true
                )
        ) {
            scope.launch { showMessage("This meeting is locked.") }
            return
        }

        scope.launch {
            isJoiningVideo = true

            try {
                val ownerCompanyId =
                    meeting.companyId.takeIf { it > 0 } ?: companyId

                val response = api.getMeetingMediaToken(
                    companyId = ownerCompanyId,
                    meetingId = meeting.meetingId,
                    request = MeetingMediaTokenRequest(
                        actorExtension = currentExtension.trim()
                    )
                )

                if (!response.success ||
                    response.serverUrl.isBlank() ||
                    response.token.isBlank()
                ) {
                    showMessage(
                        response.message ?:
                        "LiveKit meeting access could not be created."
                    )
                    return@launch
                }

                mediaMeeting = meeting
                mediaAccess = response
                currentScreen = MeetingsScreen.Media
            } catch (exception: Exception) {
                showMessage(
                    exception.toMeetingErrorMessage(
                        fallback = "Could not join the video meeting."
                    )
                )
            } finally {
                isJoiningVideo = false
            }
        }
    }

    LaunchedEffect(
        companyId,
        currentExtension
    ) {
        if (companyId > 0 &&
            currentExtension.isNotBlank()
        ) {
            loadMeetings()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        when (currentScreen) {
            MeetingsScreen.Home -> {
                MeetingHomeView(
                    meetings = meetings,
                    isLoading = isLoadingMeetings,
                    onCreateMeeting = {
                        currentScreen = MeetingsScreen.Create
                    },
                    onOpenMeeting = { meeting ->
                        selectedMeeting = meeting
                        selectedMeetingId = meeting.meetingId
                        selectedConferenceNumber =
                            meeting.conferenceNumber

                        currentScreen = MeetingsScreen.Detail

                        loadMeeting(
                            meetingId = meeting.meetingId,
                            conferenceNumber =
                                meeting.conferenceNumber
                        )
                    },
                    onJoinMeeting = onJoinMeeting,
                    onRefresh = {
                        loadMeetings()
                    }
                )
            }

            MeetingsScreen.Create -> {
                MeetingCreateView(
                    contacts = contacts,
                    currentExtension = currentExtension,
                    isCreating = isCreatingMeeting,
                    onBack = {
                        currentScreen = MeetingsScreen.Home
                    },
                    onCreate = {
                            title,
                            description,
                            participants,
                            externalParticipants,
                            isInstant,
                            isRecorded,
                            allowGuestJoin,
                            requireGuestApproval,
                            enableAiNotetaker ->

                        if (isCreatingMeeting) {
                            return@MeetingCreateView
                        }

                        scope.launch {
                            isCreatingMeeting = true

                            try {
                                val response = api.createMeeting(
                                    companyId = companyId,
                                    request = CreateMeetingRequest(
                                        title = title,
                                        description = description,
                                        createdByExtension =
                                            currentExtension.trim(),
                                        participantExtensions =
                                            participants,
                                        externalParticipants =
                                            externalParticipants,
                                        isInstant = isInstant,
                                        isRecorded = isRecorded,
                                        allowGuestJoin =
                                            allowGuestJoin,
                                        requireGuestApproval =
                                            requireGuestApproval,
                                        enableAiNotetaker =
                                            enableAiNotetaker
                                    )
                                )

                                if (response.success) {
                                    selectedMeetingId =
                                        response.meetingId

                                    selectedConferenceNumber =
                                        response.conferenceNumber

                                    showMessage(
                                        response.message
                                            ?: "Meeting created."
                                    )

                                    loadMeetings()

                                    loadMeeting(
                                        meetingId =
                                            response.meetingId,
                                        conferenceNumber =
                                            response.conferenceNumber
                                    )
                                } else {
                                    showMessage(
                                        response.message
                                            ?: "Could not create meeting."
                                    )
                                }
                            } catch (exception: Exception) {
                                showMessage(
                                    exception.toMeetingErrorMessage(
                                        fallback =
                                            "Could not create meeting."
                                    )
                                )
                            } finally {
                                isCreatingMeeting = false
                            }
                        }
                    }
                )
            }

            MeetingsScreen.Detail -> {
                MeetingDetailView(
                    meeting = selectedMeeting,
                    meetingId = selectedMeetingId,
                    conferenceNumber =
                        selectedConferenceNumber,
                    currentExtension =
                        currentExtension,
                    isLoadingMeeting =
                        isLoadingMeeting,
                    isLoadingLiveMembers =
                        isLoadingLiveMembers,
                    activeAction =
                        activeAction,
                    liveMembers =
                        liveMembers,
                    onBack = {
                        currentScreen = MeetingsScreen.Home
                        liveMembers = emptyList()
                        loadMeetings()
                    },
                    onJoinVoice = onJoinMeeting,
                    onJoinVideo = {
                        selectedMeeting?.let(::joinVideoMeeting)
                    },
                    isJoiningVideo = isJoiningVideo,
                    onStart = {
                        performMeetingAction(
                            actionName = "start"
                        ) {
                            api.startMeeting(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingActionRequest(
                                        actorExtension =
                                            currentExtension.trim()
                                    )
                            )
                        }
                    },
                    onEnd = {
                        performMeetingAction(
                            actionName = "end"
                        ) {
                            api.endMeeting(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingActionRequest(
                                        actorExtension =
                                            currentExtension.trim()
                                    )
                            )
                        }
                    },
                    onLock = {
                        performMeetingAction(
                            actionName = "lock"
                        ) {
                            api.lockMeeting(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingActionRequest(
                                        actorExtension =
                                            currentExtension.trim()
                                    )
                            )
                        }
                    },
                    onUnlock = {
                        performMeetingAction(
                            actionName = "unlock"
                        ) {
                            api.unlockMeeting(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingActionRequest(
                                        actorExtension =
                                            currentExtension.trim()
                                    )
                            )
                        }
                    },
                    onRefreshMeeting = {
                        refreshSelectedMeeting()
                    },
                    onRefreshLive = {
                        loadLiveMembers()
                    },
                    onMuteMember = { member ->
                        performMemberAction(
                            actionName = "mute",
                            member = member
                        ) {
                            api.muteMeetingMember(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingMemberActionRequest(
                                        actorExtension =
                                            currentExtension.trim(),
                                        memberId =
                                            member.memberId
                                    )
                            )
                        }
                    },
                    onUnmuteMember = { member ->
                        performMemberAction(
                            actionName = "unmute",
                            member = member
                        ) {
                            api.unmuteMeetingMember(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingMemberActionRequest(
                                        actorExtension =
                                            currentExtension.trim(),
                                        memberId =
                                            member.memberId
                                    )
                            )
                        }
                    },
                    onKickMember = { member ->
                        performMemberAction(
                            actionName = "kick",
                            member = member
                        ) {
                            api.kickMeetingMember(
                                companyId = selectedMeeting?.companyId?.takeIf { it > 0 } ?: companyId,
                                meetingId =
                                    selectedMeetingId,
                                request =
                                    MeetingMemberActionRequest(
                                        actorExtension =
                                            currentExtension.trim(),
                                        memberId =
                                            member.memberId
                                    )
                            )
                        }
                    }
                )
            }

            MeetingsScreen.Media -> {
                val activeMeeting = mediaMeeting
                val activeAccess = mediaAccess

                if (activeMeeting != null && activeAccess != null) {
                    LiveKitMeetingRoom(
                        companyId = activeMeeting.companyId
                            .takeIf { it > 0 } ?: companyId,
                        participantCompanyId = companyId,
                        meeting = activeMeeting,
                        currentExtension = currentExtension,
                        participantDisplayName =
                            activeAccess.participantName.ifBlank {
                                contacts.firstOrNull {
                                    it.extension.equals(
                                        currentExtension,
                                        ignoreCase = true
                                    )
                                }?.displayName.orEmpty()
                            },
                        mediaAccess = activeAccess,
                        onLeave = {
                            mediaAccess = null
                            mediaMeeting = null
                            currentScreen = MeetingsScreen.Detail
                            refreshSelectedMeeting()
                            loadLiveMembers()
                        },
                        onError = { message ->
                            scope.launch { showMessage(message) }
                        }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        currentScreen = MeetingsScreen.Detail
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }
}

@Composable
fun MeetingHomeView(
    meetings: List<SipCoreMeetingDto>,
    isLoading: Boolean,
    onCreateMeeting: () -> Unit,
    onOpenMeeting: (SipCoreMeetingDto) -> Unit,
    onJoinMeeting: (SipCoreMeetingDto) -> Unit,
    onRefresh: () -> Unit
) {
    var searchText by remember {
        mutableStateOf("")
    }

    val expandedCategories = remember {
        mutableStateMapOf(
            MeetingCategory.Live to true,
            MeetingCategory.Locked to true,
            MeetingCategory.Scheduled to true,
            MeetingCategory.Ended to false,
            MeetingCategory.Other to false
        )
    }

    val filteredMeetings =
        remember(
            meetings,
            searchText
        ) {
            val query =
                searchText
                    .trim()
                    .lowercase(Locale.getDefault())

            if (query.isBlank()) {
                meetings
            } else {
                meetings.filter { meeting ->
                    meeting.title
                        .lowercase(Locale.getDefault())
                        .contains(query) ||
                            meeting.conferenceNumber
                                .lowercase(Locale.getDefault())
                                .contains(query) ||
                            meeting.status
                                .lowercase(Locale.getDefault())
                                .contains(query) ||
                            meeting.createdByExtension
                                .lowercase(Locale.getDefault())
                                .contains(query) ||
                            meeting.companyName
                                .lowercase(Locale.getDefault())
                                .contains(query) ||
                            meeting.meetingId
                                .lowercase(Locale.getDefault())
                                .contains(query)
                }
            }
        }

    val categorizedMeetings =
        remember(filteredMeetings) {
            MeetingCategory.entries.associateWith { category ->
                filteredMeetings
                    .filter { meeting ->
                        meeting.category() == category
                    }
                    .sortedWith(
                        compareByDescending<SipCoreMeetingDto> {
                            it.createdAt
                        }.thenBy {
                            it.title
                        }
                    )
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))

        Text(
            text = "SIPCore Meetings",
            color = SIPCoreColors.DarkBlue,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text =
                "Secure voice meetings powered by your SIPCore phone system.",
            color = SIPCoreColors.TextSecondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(18.dp))

        Row(
            horizontalArrangement =
                Arrangement.spacedBy(7.dp)
        ) {
            Button(
                onClick = onCreateMeeting,
                colors = ButtonDefaults.buttonColors(
                    containerColor =
                        SIPCoreColors.Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector =
                        Icons.Default.VideoCall,
                    contentDescription = null
                )

                Spacer(Modifier.width(6.dp))

                Text("New Meeting")
            }

            OutlinedButton(
                onClick = onRefresh,
                enabled = !isLoading,
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor =
                            SIPCoreColors.Primary
                    ),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = SIPCoreColors.Primary
                    )
                } else {
                    Icon(
                        imageVector =
                            Icons.Default.Refresh,
                        contentDescription = null
                    )
                }

                Spacer(Modifier.width(6.dp))

                Text(
                    if (isLoading) {
                        "Loading"
                    } else {
                        "Refresh"
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        MeetingSearchField(
            value = searchText,
            onValueChange = {
                searchText = it
            },
            placeholder = "Search meetings"
        )

        Spacer(Modifier.height(14.dp))

        when {
            isLoading && meetings.isEmpty() -> {
                MeetingLoadingCard()
            }

            meetings.isEmpty() -> {
                EmptyMeetingCard(
                    title = "No meetings yet",
                    body =
                        "Create a meeting and invite your team."
                )
            }

            filteredMeetings.isEmpty() -> {
                EmptyMeetingCard(
                    title = "No meeting found",
                    body =
                        "Try another search keyword."
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp),
                    contentPadding =
                        PaddingValues(bottom = 24.dp)
                ) {
                    MeetingCategory.entries.forEach { category ->
                        val categoryMeetings =
                            categorizedMeetings[category]
                                .orEmpty()

                        if (categoryMeetings.isNotEmpty()) {
                            item(
                                key = "category_${category.name}"
                            ) {
                                MeetingCategoryHeader(
                                    category = category,
                                    count =
                                        categoryMeetings.size,
                                    expanded =
                                        expandedCategories[
                                            category
                                        ] ?: true,
                                    onToggle = {
                                        expandedCategories[
                                            category
                                        ] =
                                            !(expandedCategories[
                                                category
                                            ] ?: true)
                                    }
                                )
                            }

                            if (expandedCategories[category] == true) {
                                items(
                                    items = categoryMeetings,
                                    key = { item ->
                                        buildString {
                                            append(category.name)
                                            append("_")
                                            append(
                                                item.meetingId.ifBlank {
                                                    "${item.companyId}_${item.conferenceNumber}_${item.createdAt}"
                                                }
                                            )
                                        }
                                    }
                                ) { meeting ->
                                    MeetingCard(
                                        meeting = meeting,
                                        onOpenMeeting =
                                            onOpenMeeting,
                                        onJoinMeeting =
                                            onJoinMeeting
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeetingCategoryHeader(
    category: MeetingCategory,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                category.containerColor()
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 14.dp,
                    vertical = 12.dp
                ),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        category.contentColor()
                            .copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector =
                        when (category) {
                            MeetingCategory.Live ->
                                Icons.Default.VideoCall

                            MeetingCategory.Locked ->
                                Icons.Default.Lock

                            MeetingCategory.Scheduled ->
                                Icons.Default.PlayArrow

                            MeetingCategory.Ended ->
                                Icons.Default.Stop

                            MeetingCategory.Other ->
                                Icons.Default.Cancel
                        },
                    contentDescription = null,
                    tint = category.contentColor()
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = category.title,
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text =
                        "${category.subtitle} • $count",
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Icon(
                imageVector =
                    if (expanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                contentDescription =
                    if (expanded) {
                        "Collapse"
                    } else {
                        "Expand"
                    },
                tint = category.contentColor()
            )
        }
    }
}

@Composable
private fun MeetingCard(
    meeting: SipCoreMeetingDto,
    onOpenMeeting: (SipCoreMeetingDto) -> Unit,
    onJoinMeeting: (SipCoreMeetingDto) -> Unit
) {
    val isEnded =
        meeting.isTerminalStatus()

    val canJoin =
        meeting.status.equals(
            "Live",
            ignoreCase = true
        ) &&
                !meeting.isLocked &&
                !isEnded &&
                meeting.conferenceNumber.isNotBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onOpenMeeting(meeting)
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            SIPCoreColors.Primary
                                .copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.VideoCall,
                        contentDescription = null,
                        tint = SIPCoreColors.Primary
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text =
                            meeting.title.ifBlank {
                                "SIPCore Meeting"
                            },
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Text(
                        text =
                            "Conference ${meeting.conferenceNumber}",
                        color =
                            SIPCoreColors.TextSecondary,
                        fontSize = 13.sp
                    )

                    Text(
                        text =
                            if (meeting.meetingId.isBlank()) {
                                "Meeting ID unavailable"
                            } else {
                                "Meeting ID: ${meeting.meetingId}"
                            },
                        color =
                            if (meeting.meetingId.isBlank()) {
                                SIPCoreColors.Danger
                            } else {
                                SIPCoreColors.TextSecondary
                            },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )

                    if (meeting.createdByExtension.isNotBlank()) {
                        Text(
                            text =
                                "Host ${meeting.createdByExtension}",
                            color =
                                SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    if (meeting.companyName.isNotBlank()) {
                        Text(
                            text = meeting.companyName,
                            color =
                                SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    MeetingStatusBadge(
                        status = meeting.status
                    )

                    if (meeting.isLocked &&
                        !isEnded
                    ) {
                        Spacer(Modifier.height(6.dp))

                        MeetingLockBadge()
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onOpenMeeting(meeting)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            contentColor =
                                SIPCoreColors.Primary
                        )
                ) {
                    Text("View Details")
                }

                Button(
                    onClick = {
                        onJoinMeeting(meeting)
                    },
                    enabled = canJoin,
                    modifier = Modifier.weight(1f),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                SIPCoreColors.Primary,
                            contentColor =
                                Color.White,
                            disabledContainerColor =
                                SIPCoreColors.TextSecondary
                                    .copy(alpha = 0.2f),
                            disabledContentColor =
                                SIPCoreColors.TextSecondary
                        ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector =
                            if (meeting.isLocked) {
                                Icons.Default.Lock
                            } else {
                                Icons.Default.Call
                            },
                        contentDescription = null
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        when {
                            isEnded -> "Ended"
                            meeting.isLocked -> "Locked"
                            !meeting.status.equals(
                                "Live",
                                ignoreCase = true
                            ) -> "Not Started"

                            else -> "Join"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MeetingCreateView(
    contacts: List<ContactUi>,
    currentExtension: String,
    isCreating: Boolean,
    onBack: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        participants: List<String>,
        externalParticipants: List<MeetingExternalParticipantRequest>,
        isInstant: Boolean,
        isRecorded: Boolean,
        allowGuestJoin: Boolean,
        requireGuestApproval: Boolean,
        enableAiNotetaker: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isInstant by remember { mutableStateOf(true) }
    var isRecorded by remember { mutableStateOf(false) }

    var allowGuestJoin by remember { mutableStateOf(true) }
    var requireGuestApproval by remember { mutableStateOf(false) }
    var enableAiNotetaker by remember { mutableStateOf(false) }

    var selectedParticipants by remember {
        mutableStateOf(setOf<String>())
    }

    var participantSearch by remember { mutableStateOf("") }

    var externalName by remember { mutableStateOf("") }
    var externalEmail by remember { mutableStateOf("") }

    var externalParticipants by remember {
        mutableStateOf<List<MeetingExternalParticipantRequest>>(emptyList())
    }

    var externalValidation by remember { mutableStateOf("") }

    val filteredContacts =
        remember(
            contacts,
            participantSearch,
            currentExtension
        ) {
            val query =
                participantSearch
                    .trim()
                    .lowercase(Locale.getDefault())

            contacts
                .filter {
                    !it.extension.equals(
                        currentExtension,
                        ignoreCase = true
                    )
                }
                .filter { contact ->
                    query.isBlank() ||
                            contact.displayName
                                .lowercase(Locale.getDefault())
                                .contains(query) ||
                            contact.extension
                                .lowercase(Locale.getDefault())
                                .contains(query)
                }
        }

    fun addExternalParticipant() {
        val cleanName = externalName.trim()
        val cleanEmail = externalEmail.trim()

        when {
            cleanName.isBlank() -> {
                externalValidation =
                    "Enter the participant's name."
            }

            cleanEmail.isBlank() ||
                    !android.util.Patterns.EMAIL_ADDRESS
                        .matcher(cleanEmail)
                        .matches() -> {
                externalValidation =
                    "Enter a valid email address."
            }

            externalParticipants.any {
                it.email.equals(
                    cleanEmail,
                    ignoreCase = true
                )
            } -> {
                externalValidation =
                    "This email has already been added."
            }

            else -> {
                externalParticipants =
                    externalParticipants +
                            MeetingExternalParticipantRequest(
                                name = cleanName,
                                email =
                                    cleanEmail.lowercase(
                                        Locale.getDefault()
                                    )
                            )

                externalName = ""
                externalEmail = ""
                externalValidation = ""

                /*
                 * External email participants use the public meeting
                 * link, so guest access must remain enabled.
                 */
                allowGuestJoin = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = 10.dp
            )
    ) {
        Row(
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                enabled = !isCreating
            ) {
                Icon(
                    imageVector =
                        Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = SIPCoreColors.DarkBlue
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Create Meeting",
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text =
                        "Create a secure SIPCore meeting and optional public invite.",
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement =
                Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = 18.dp
            )
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                    },
                    label = {
                        Text("Meeting title")
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    enabled = !isCreating,
                    singleLine = true,
                    colors = sipCoreTextFieldColors(),
                    shape =
                        RoundedCornerShape(14.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                    },
                    label = {
                        Text("Description")
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    enabled = !isCreating,
                    minLines = 2,
                    colors = sipCoreTextFieldColors(),
                    shape =
                        RoundedCornerShape(14.dp)
                )
            }

            item {
                MeetingOptionRow(
                    checked = isInstant,
                    title = "Start immediately",
                    subtitle =
                        "Create the meeting as live and unlock it.",
                    enabled = !isCreating,
                    onCheckedChange = {
                        isInstant = it
                    }
                )
            }

            item {
                MeetingOptionRow(
                    checked = isRecorded,
                    title = "Record meeting",
                    subtitle =
                        "Enable recording for the conference.",
                    enabled = !isCreating,
                    onCheckedChange = {
                        isRecorded = it
                    }
                )
            }

            item {
                MeetingOptionRow(
                    checked = enableAiNotetaker,
                    title = "SIPCore AI Notetaker",
                    subtitle =
                        "AI joins the LiveKit room when the meeting is live and prepares meeting notes.",
                    enabled = !isCreating,
                    onCheckedChange = {
                        enableAiNotetaker = it
                    }
                )
            }

            item {
                MeetingOptionRow(
                    checked = allowGuestJoin,
                    title = "Public meeting link",
                    subtitle =
                        if (externalParticipants.isEmpty()) {
                            "Allow invited guests to join from meet.sipcore.org."
                        } else {
                            "Required because external email participants have been added."
                        },
                    /*
                     * Keep this control visible and interactive even after
                     * external participants are added. The middleware requires
                     * guest access for external participants, so attempts to
                     * turn it off are ignored while external guests exist.
                     */
                    enabled = !isCreating,
                    onCheckedChange = { requestedEnabled ->
                        if (
                            externalParticipants.isNotEmpty() &&
                            !requestedEnabled
                        ) {
                            allowGuestJoin = true
                        } else {
                            allowGuestJoin = requestedEnabled

                            if (!requestedEnabled) {
                                requireGuestApproval = false
                            }
                        }
                    }
                )
            }

            item {
                MeetingOptionRow(
                    checked = requireGuestApproval,
                    title = "Require guest approval",
                    subtitle =
                        "Keep public guests in the approval flow before room access.",
                    enabled =
                        !isCreating &&
                                allowGuestJoin,
                    onCheckedChange = {
                        requireGuestApproval = it
                    }
                )
            }

            /*
             * External participants come first.
             */
            item {
                Spacer(
                    Modifier.height(6.dp)
                )

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint =
                            SIPCoreColors.Primary,
                        modifier =
                            Modifier.size(20.dp)
                    )

                    Spacer(
                        Modifier.width(7.dp)
                    )

                    Column(
                        modifier =
                            Modifier.weight(1f)
                    ) {
                        Text(
                            text =
                                "External participants",
                            color =
                                SIPCoreColors.DarkBlue,
                            fontWeight =
                                FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            text =
                                "Optional. Name and email are used for meeting invitations and reminders.",
                            color =
                                SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Card(
                    modifier =
                        Modifier.fillMaxWidth(),
                    shape =
                        RoundedCornerShape(16.dp),
                    colors =
                        CardDefaults.cardColors(
                            containerColor =
                                Color.White
                        )
                ) {
                    Column(
                        modifier =
                            Modifier.padding(12.dp)
                    ) {
                        OutlinedTextField(
                            value = externalName,
                            onValueChange = {
                                externalName = it
                                externalValidation = ""
                            },
                            label = {
                                Text("Full name")
                            },
                            enabled = !isCreating,
                            modifier =
                                Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors =
                                sipCoreTextFieldColors(),
                            shape =
                                RoundedCornerShape(13.dp)
                        )

                        Spacer(
                            Modifier.height(8.dp)
                        )

                        OutlinedTextField(
                            value = externalEmail,
                            onValueChange = {
                                externalEmail = it
                                externalValidation = ""
                            },
                            label = {
                                Text("Email address")
                            },
                            enabled = !isCreating,
                            modifier =
                                Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors =
                                sipCoreTextFieldColors(),
                            shape =
                                RoundedCornerShape(13.dp)
                        )

                        if (
                            externalValidation
                                .isNotBlank()
                        ) {
                            Spacer(
                                Modifier.height(6.dp)
                            )

                            Text(
                                text =
                                    externalValidation,
                                color =
                                    SIPCoreColors.Danger,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(
                            Modifier.height(10.dp)
                        )

                        Button(
                            onClick =
                                ::addExternalParticipant,
                            enabled = !isCreating,
                            modifier =
                                Modifier.fillMaxWidth(),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor =
                                        SIPCoreColors.Primary,
                                    contentColor =
                                        Color.White,
                                    disabledContainerColor =
                                        SIPCoreColors.Primary
                                            .copy(alpha = 0.30f),
                                    disabledContentColor =
                                        Color.White
                                            .copy(alpha = 0.80f)
                                ),
                            shape =
                                RoundedCornerShape(13.dp)
                        ) {
                            Icon(
                                imageVector =
                                    Icons.Default.PersonAdd,
                                contentDescription = null,
                                tint = Color.White
                            )

                            Spacer(
                                Modifier.width(6.dp)
                            )

                            Text(
                                text =
                                    "Add email participant",
                                color = Color.White,
                                fontWeight =
                                    FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            items(
                items = externalParticipants,
                key = {
                    "external-${
                        it.email.lowercase(
                            Locale.getDefault()
                        )
                    }"
                }
            ) { external ->
                Card(
                    modifier =
                        Modifier.fillMaxWidth(),
                    shape =
                        RoundedCornerShape(14.dp),
                    colors =
                        CardDefaults.cardColors(
                            containerColor =
                                SIPCoreColors.Primary
                                    .copy(alpha = 0.06f)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(11.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Column(
                            modifier =
                                Modifier.weight(1f)
                        ) {
                            Text(
                                text = external.name,
                                color =
                                    SIPCoreColors.DarkBlue,
                                fontWeight =
                                    FontWeight.SemiBold
                            )

                            Text(
                                text = external.email,
                                color =
                                    SIPCoreColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                externalParticipants =
                                    externalParticipants
                                        .filterNot {
                                            it.email.equals(
                                                external.email,
                                                ignoreCase = true
                                            )
                                        }
                            },
                            enabled = !isCreating
                        ) {
                            Icon(
                                imageVector =
                                    Icons.Default.Close,
                                contentDescription =
                                    "Remove email participant",
                                tint =
                                    SIPCoreColors.Danger
                            )
                        }
                    }
                }
            }

            /*
             * SIPCore participants now come after external participants.
             */
            item {
                Spacer(
                    Modifier.height(8.dp)
                )

                Text(
                    text =
                        "SIPCore participants",
                    color =
                        SIPCoreColors.DarkBlue,
                    fontWeight =
                        FontWeight.Bold,
                    fontSize = 16.sp
                )

                Text(
                    text =
                        "${selectedParticipants.size} selected",
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(
                    Modifier.height(8.dp)
                )

                MeetingSearchField(
                    value = participantSearch,
                    onValueChange = {
                        participantSearch = it
                    },
                    placeholder =
                        "Search name or extension",
                    enabled = !isCreating
                )
            }

            if (filteredContacts.isEmpty()) {
                item {
                    EmptyMeetingCard(
                        title =
                            "No participants found",
                        body =
                            "Try another name or extension."
                    )
                }
            } else {
                items(
                    items = filteredContacts,
                    key = {
                        "sip-${it.extension}"
                    }
                ) { contact ->
                    val selected =
                        selectedParticipants
                            .contains(
                                contact.extension
                            )

                    Card(
                        modifier =
                            Modifier.fillMaxWidth(),
                        shape =
                            RoundedCornerShape(16.dp),
                        colors =
                            CardDefaults.cardColors(
                                containerColor =
                                    Color.White
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    enabled =
                                        !isCreating
                                ) {
                                    selectedParticipants =
                                        if (selected) {
                                            selectedParticipants -
                                                    contact.extension
                                        } else {
                                            selectedParticipants +
                                                    contact.extension
                                        }
                                }
                                .padding(12.dp),
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Column(
                                modifier =
                                    Modifier.weight(1f)
                            ) {
                                Text(
                                    text =
                                        contact.displayName
                                            .ifBlank {
                                                contact.extension
                                            },
                                    color =
                                        SIPCoreColors.DarkBlue,
                                    fontWeight =
                                        FontWeight.Medium
                                )

                                Text(
                                    text =
                                        contact.extension,
                                    color =
                                        SIPCoreColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            Checkbox(
                                checked = selected,
                                enabled = !isCreating,
                                onCheckedChange = {
                                    selectedParticipants =
                                        if (selected) {
                                            selectedParticipants -
                                                    contact.extension
                                        } else {
                                            selectedParticipants +
                                                    contact.extension
                                        }
                                },
                                colors =
                                    CheckboxDefaults.colors(
                                        checkedColor =
                                            SIPCoreColors.Primary,
                                        uncheckedColor =
                                            SIPCoreColors.TextSecondary
                                    )
                            )
                        }
                    }
                }
            }
        }

        /*
         * Bottom action buttons are outside the LazyColumn and therefore
         * always visible. Explicit content/border colors avoid theme-related
         * invisible labels.
         */
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    top = 8.dp,
                    bottom = 8.dp
                ),
            horizontalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                enabled = !isCreating,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor =
                            SIPCoreColors.Primary,
                        disabledContentColor =
                            SIPCoreColors.TextSecondary
                    ),
                border =
                    androidx.compose.foundation.BorderStroke(
                        width = 1.5.dp,
                        color =
                            if (isCreating) {
                                SIPCoreColors.TextSecondary
                                    .copy(alpha = 0.35f)
                            } else {
                                SIPCoreColors.Primary
                            }
                    ),
                shape =
                    RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Cancel",
                    color =
                        if (isCreating) {
                            SIPCoreColors.TextSecondary
                        } else {
                            SIPCoreColors.Primary
                        },
                    fontWeight =
                        FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    if (
                        externalName.isNotBlank() ||
                        externalEmail.isNotBlank()
                    ) {
                        externalValidation =
                            "Tap 'Add email participant' before creating the meeting."
                    } else {
                        onCreate(
                            title.ifBlank {
                                "SIPCore Meeting"
                            },
                            description,
                            selectedParticipants
                                .toList(),
                            externalParticipants,
                            isInstant,
                            isRecorded,
                            allowGuestJoin,
                            requireGuestApproval,
                            enableAiNotetaker
                        )
                    }
                },
                enabled = !isCreating,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor =
                            SIPCoreColors.Primary,
                        contentColor =
                            Color.White,
                        disabledContainerColor =
                            SIPCoreColors.Primary
                                .copy(alpha = 0.35f),
                        disabledContentColor =
                            Color.White
                                .copy(alpha = 0.75f)
                    ),
                shape =
                    RoundedCornerShape(16.dp)
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier =
                            Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text(
                        text = "Creating",
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "Create",
                        color = Color.White,
                        fontWeight =
                            FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun MeetingDetailView(
    meeting: SipCoreMeetingDto?,
    meetingId: String,
    conferenceNumber: String,
    currentExtension: String,
    isLoadingMeeting: Boolean,
    isLoadingLiveMembers: Boolean,
    activeAction: String?,
    liveMembers: List<MeetingLiveMemberDto>,
    onBack: () -> Unit,
    onJoinVoice: (SipCoreMeetingDto) -> Unit,
    onJoinVideo: () -> Unit,
    isJoiningVideo: Boolean,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onRefreshMeeting: () -> Unit,
    onRefreshLive: () -> Unit,
    onMuteMember: (MeetingLiveMemberDto) -> Unit,
    onUnmuteMember: (MeetingLiveMemberDto) -> Unit,
    onKickMember: (MeetingLiveMemberDto) -> Unit
) {
    val title =
        meeting?.title
            ?.ifBlank {
                "SIPCore Meeting"
            }
            ?: "SIPCore Meeting"

    val effectiveMeetingId =
        listOf(
            meeting?.meetingId.orEmpty(),
            meetingId
        )
            .map { value ->
                value.trim()
            }
            .firstOrNull { value ->
                value.isNotBlank()
            }
            .orEmpty()

    val number =
        meeting?.conferenceNumber
            ?.ifBlank {
                conferenceNumber
            }
            ?: conferenceNumber

    val status =
        meeting?.status
            ?.ifBlank {
                "Scheduled"
            }
            ?: "Scheduled"

    val isHost =
        meeting?.createdByExtension
            ?.trim()
            ?.substringBefore("@")
            ?.equals(
                currentExtension
                    .trim()
                    .substringBefore("@"),
                ignoreCase = true
            ) == true

    val isLive =
        status.equals(
            "Live",
            ignoreCase = true
        )

    val isEnded =
        meeting?.isTerminalStatus() == true

    val isLocked =
        meeting?.isLocked == true

    val canJoin =
        number.isNotBlank() &&
                isLive &&
                !isLocked &&
                !isEnded

    val actionRunning =
        activeAction != null

    LaunchedEffect(
        effectiveMeetingId,
        status
    ) {
        if (effectiveMeetingId.isNotBlank() &&
            isLive
        ) {
            onRefreshLive()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = 4.dp
            )
    ) {
        Row(
            modifier = Modifier.heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack
            ) {
                Icon(
                    imageVector =
                        Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = SIPCoreColors.DarkBlue
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Text(
                    text =
                        if (effectiveMeetingId.isBlank()) {
                            "Meeting ID unavailable"
                        } else {
                            "Meeting ID: $effectiveMeetingId"
                        },
                    color =
                        if (effectiveMeetingId.isBlank()) {
                            SIPCoreColors.Danger
                        } else {
                            SIPCoreColors.TextSecondary
                        },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2
                )
            }

            IconButton(
                onClick = onRefreshMeeting,
                enabled =
                    !isLoadingMeeting &&
                            !actionRunning
            ) {
                if (isLoadingMeeting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = SIPCoreColors.Primary
                    )
                } else {
                    Icon(
                        imageVector =
                            Icons.Default.Refresh,
                        contentDescription =
                            "Refresh meeting",
                        tint = SIPCoreColors.Primary
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 11.dp
                )
            ) {
                Text(
                    text = "Conference Number",
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )

                Text(
                    text = number.ifBlank {
                        "-"
                    },
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    MeetingStatusBadge(
                        status = status
                    )

                    if (isLocked && !isEnded) {
                        MeetingLockBadge()
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text =
                        "PIN: " +
                                (meeting?.participantPin
                                    ?.ifBlank { "-" }
                                    ?: "-"),
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )

                if (meeting?.createdByExtension
                        ?.isNotBlank() == true
                ) {
                    Spacer(Modifier.height(4.dp))

                    Text(
                        text =
                            "Host: ${meeting.createdByExtension}",
                        color =
                            SIPCoreColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }


                val publicJoinUrl =
                    meeting?.publicJoinUrl().orEmpty()

                if (publicJoinUrl.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    PublicMeetingLinkCard(
                        joinUrl = publicJoinUrl
                    )
                }

                if (meeting?.enableAiNotetaker == true ||
                    meeting?.aiNotetakerStatus?.isNotBlank() == true ||
                    meeting?.hasAiReport == true
                ) {
                    meeting?.let { currentMeeting ->
                        Spacer(Modifier.height(10.dp))
                        MeetingAiStatusCard(
                            meeting = currentMeeting
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onJoinVideo,
                enabled = canJoin && !isJoiningVideo,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White,
                    disabledContainerColor =
                        SIPCoreColors.TextSecondary.copy(alpha = 0.2f),
                    disabledContentColor = SIPCoreColors.TextSecondary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isJoiningVideo) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.VideoCall,
                        contentDescription = null
                    )
                }

                Spacer(Modifier.width(7.dp))
                Text(
                    when {
                        isEnded -> "Ended"
                        isLocked -> "Locked"
                        !isLive -> "Not Started"
                        else -> "Join Video"
                    }
                )
            }

            OutlinedButton(
                onClick = { meeting?.let(onJoinVoice) },
                enabled = canJoin,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = SIPCoreColors.Primary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null
                )
                Spacer(Modifier.width(7.dp))
                Text("Voice Only")
            }
        }

        if (isHost && !isEnded) {
            Spacer(Modifier.height(7.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 9.dp
                    )
                ) {
                    Text(
                        text = "Host Controls",
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Text(
                        text = "Start, end, lock or unlock.",
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(7.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStart,
                            enabled = !isLive && !actionRunning,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF16A34A).copy(alpha = 0.30f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (activeAction == "start") {
                                SmallActionProgress()
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                            }

                            Spacer(Modifier.width(7.dp))
                            Text("Start", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onEnd,
                            enabled = isLive && !actionRunning,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFDC2626).copy(alpha = 0.30f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (activeAction == "end") {
                                SmallActionProgress()
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = null
                                )
                            }

                            Spacer(Modifier.width(7.dp))
                            Text("End", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onLock,
                            enabled = !isLocked && isLive && !actionRunning,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF59E0B),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFF59E0B).copy(alpha = 0.30f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (activeAction == "lock") {
                                SmallActionProgress()
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null
                                )
                            }

                            Spacer(Modifier.width(7.dp))
                            Text("Lock", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onUnlock,
                            enabled = isLocked && !actionRunning,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF2563EB).copy(alpha = 0.30f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (activeAction == "unlock") {
                                SmallActionProgress()
                            } else {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null
                                )
                            }

                            Spacer(Modifier.width(7.dp))
                            Text("Unlock", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (!isHost && !isEnded) {
            Spacer(Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SIPCoreColors.Primary.copy(alpha = 0.08f)
                )
            ) {
                Text(
                    text = "Only the meeting host can start, end, lock or unlock this meeting.",
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(Modifier.height(7.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = 6.dp
                    )
            ) {
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Live Members",
                            color =
                                SIPCoreColors.DarkBlue,
                            fontWeight =
                                FontWeight.Bold
                        )

                        Text(
                            text =
                                "${liveMembers.size} connected",
                            color =
                                SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    TextButton(
                        onClick = onRefreshLive,
                        enabled =
                            !isLoadingLiveMembers &&
                                    effectiveMeetingId.isNotBlank()
                    ) {
                        if (isLoadingLiveMembers) {
                            CircularProgressIndicator(
                                modifier =
                                    Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color =
                                    SIPCoreColors.Primary
                            )
                        } else {
                            Icon(
                                imageVector =
                                    Icons.Default.Refresh,
                                contentDescription = null
                            )
                        }

                        Spacer(Modifier.width(4.dp))

                        Text("Refresh")
                    }
                }

                Spacer(Modifier.height(5.dp))

                when {
                    isLoadingLiveMembers &&
                            liveMembers.isEmpty() -> {
                        Box(
                            modifier =
                                Modifier.fillMaxSize(),
                            contentAlignment =
                                Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color =
                                    SIPCoreColors.Primary
                            )
                        }
                    }

                    liveMembers.isEmpty() -> {
                        Box(
                            modifier =
                                Modifier.fillMaxSize(),
                            contentAlignment =
                                Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector =
                                        Icons.Default.Person,
                                    contentDescription =
                                        null,
                                    tint =
                                        SIPCoreColors.TextSecondary,
                                    modifier =
                                        Modifier.size(34.dp)
                                )

                                Spacer(
                                    Modifier.height(8.dp)
                                )

                                Text(
                                    text =
                                        "No live members",
                                    color =
                                        SIPCoreColors.DarkBlue,
                                    fontWeight =
                                        FontWeight.Medium
                                )

                                Text(
                                    text =
                                        if (isLive) {
                                            "Members will appear after joining."
                                        } else {
                                            "Start the meeting to accept members."
                                        },
                                    color =
                                        SIPCoreColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement =
                                Arrangement.spacedBy(6.dp),
                            contentPadding =
                                PaddingValues(
                                    bottom = 8.dp
                                )
                        ) {
                            items(
                                items = liveMembers,
                                key = {
                                    if (it.memberId.isNotBlank()) {
                                        it.memberId
                                    } else {
                                        "${it.companyId}_${it.extensionNumber}"
                                    }
                                }
                            ) { member ->
                                LiveMeetingMemberCard(
                                    member = member,
                                    canControl =
                                        isHost &&
                                                isLive &&
                                                !isEnded,
                                    actionInProgress =
                                        activeAction,
                                    onMute = {
                                        onMuteMember(member)
                                    },
                                    onUnmute = {
                                        onUnmuteMember(member)
                                    },
                                    onKick = {
                                        onKickMember(member)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(4.dp)
        )
    }
}

@Composable
private fun LiveMeetingMemberCard(
    member: MeetingLiveMemberDto,
    canControl: Boolean,
    actionInProgress: String?,
    onMute: () -> Unit,
    onUnmute: () -> Unit,
    onKick: () -> Unit
) {
    val isHost =
        member.role.equals(
            "Host",
            ignoreCase = true
        )

    val memberName =
        member.displayName
            .trim()
            .ifBlank {
                member.extensionNumber
                    .trim()
                    .ifBlank {
                        "Conference Member"
                    }
            }

    val muteActionKey =
        "mute_${member.memberId}"

    val unmuteActionKey =
        "unmute_${member.memberId}"

    val kickActionKey =
        "kick_${member.memberId}"

    val currentMuteActionKey =
        if (member.isMuted) {
            unmuteActionKey
        } else {
            muteActionKey
        }

    val muteButtonText =
        if (member.isMuted) {
            "Unmute"
        } else {
            "Mute"
        }

    val muteButtonIcon =
        if (member.isMuted) {
            Icons.Default.Mic
        } else {
            Icons.Default.MicOff
        }

    val muteButtonColor =
        if (member.isMuted) {
            SIPCoreColors.Success
        } else {
            SIPCoreColors.Primary
        }

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(16.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    SIPCoreColors.Background
                        .copy(alpha = 0.55f)
            )
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 10.dp
                    )
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (member.isMuted) {
                                    SIPCoreColors.Danger
                                        .copy(alpha = 0.12f)
                                } else {
                                    SIPCoreColors.Success
                                        .copy(alpha = 0.12f)
                                }
                            ),
                    contentAlignment =
                        Alignment.Center
                ) {
                    Icon(
                        imageVector =
                            if (member.isMuted) {
                                Icons.Default.MicOff
                            } else {
                                Icons.Default.Mic
                            },
                        contentDescription =
                            if (member.isMuted) {
                                "Muted"
                            } else {
                                "Live"
                            },
                        tint =
                            if (member.isMuted) {
                                SIPCoreColors.Danger
                            } else {
                                SIPCoreColors.Success
                            },
                        modifier =
                            Modifier.size(21.dp)
                    )
                }

                Spacer(
                    modifier =
                        Modifier.width(10.dp)
                )

                Column(
                    modifier =
                        Modifier.weight(1f)
                ) {
                    Text(
                        text =
                            memberName,
                        color =
                            SIPCoreColors.DarkBlue,
                        fontWeight =
                            FontWeight.Bold,
                        fontSize =
                            14.sp,
                        maxLines =
                            1
                    )

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        if (
                            member.extensionNumber
                                .isNotBlank()
                        ) {
                            Text(
                                text =
                                    "Ext. ${member.extensionNumber}",
                                color =
                                    SIPCoreColors.TextSecondary,
                                fontSize =
                                    12.sp,
                                maxLines =
                                    1
                            )
                        }

                        if (member.role.isNotBlank()) {
                            Text(
                                text =
                                    member.role,
                                color =
                                    if (isHost) {
                                        SIPCoreColors.Primary
                                    } else {
                                        SIPCoreColors.TextSecondary
                                    },
                                fontSize =
                                    12.sp,
                                fontWeight =
                                    if (isHost) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                maxLines =
                                    1
                            )
                        }
                    }
                }

                Spacer(
                    modifier =
                        Modifier.width(8.dp)
                )

                Text(
                    text =
                        if (member.isMuted) {
                            "Muted"
                        } else {
                            "Live"
                        },
                    color =
                        if (member.isMuted) {
                            SIPCoreColors.Danger
                        } else {
                            SIPCoreColors.Success
                        },
                    fontSize =
                        11.sp,
                    fontWeight =
                        FontWeight.Bold
                )
            }

            if (canControl && !isHost) {
                Spacer(
                    modifier =
                        Modifier.height(10.dp)
                )

                HorizontalDivider(
                    color =
                        SIPCoreColors.TextSecondary
                            .copy(alpha = 0.14f)
                )

                Spacer(
                    modifier =
                        Modifier.height(8.dp)
                )

                Row(
                    modifier =
                        Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (member.isMuted) {
                                onUnmute()
                            } else {
                                onMute()
                            }
                        },
                        enabled =
                            actionInProgress == null,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(
                                    min = 44.dp
                                ),
                        shape =
                            RoundedCornerShape(13.dp),
                        colors =
                            ButtonDefaults
                                .outlinedButtonColors(
                                    contentColor =
                                        muteButtonColor,
                                    disabledContentColor =
                                        SIPCoreColors
                                            .TextSecondary
                                            .copy(alpha = 0.45f)
                                ),
                        contentPadding =
                            PaddingValues(
                                horizontal = 10.dp,
                                vertical = 8.dp
                            )
                    ) {
                        if (
                            actionInProgress ==
                            currentMuteActionKey
                        ) {
                            SmallActionProgress(
                                color =
                                    muteButtonColor
                            )
                        } else {
                            Icon(
                                imageVector =
                                    muteButtonIcon,
                                contentDescription =
                                    muteButtonText,
                                tint =
                                    muteButtonColor,
                                modifier =
                                    Modifier.size(18.dp)
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(6.dp)
                            )

                            Text(
                                text =
                                    muteButtonText,
                                color =
                                    muteButtonColor,
                                fontSize =
                                    13.sp,
                                fontWeight =
                                    FontWeight.SemiBold,
                                maxLines =
                                    1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick =
                            onKick,
                        enabled =
                            actionInProgress == null,
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(
                                    min = 44.dp
                                ),
                        shape =
                            RoundedCornerShape(13.dp),
                        colors =
                            ButtonDefaults
                                .outlinedButtonColors(
                                    contentColor =
                                        SIPCoreColors.Danger,
                                    disabledContentColor =
                                        SIPCoreColors
                                            .TextSecondary
                                            .copy(alpha = 0.45f)
                                ),
                        contentPadding =
                            PaddingValues(
                                horizontal = 10.dp,
                                vertical = 8.dp
                            )
                    ) {
                        if (
                            actionInProgress ==
                            kickActionKey
                        ) {
                            SmallActionProgress(
                                color =
                                    SIPCoreColors.Danger
                            )
                        } else {
                            Icon(
                                imageVector =
                                    Icons.Default.PersonRemove,
                                contentDescription =
                                    "Remove participant",
                                tint =
                                    SIPCoreColors.Danger,
                                modifier =
                                    Modifier.size(18.dp)
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(6.dp)
                            )

                            Text(
                                text =
                                    "Remove",
                                color =
                                    SIPCoreColors.Danger,
                                fontSize =
                                    13.sp,
                                fontWeight =
                                    FontWeight.SemiBold,
                                maxLines =
                                    1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicMeetingLinkCard(
    joinUrl: String
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    SIPCoreColors.Primary.copy(alpha = 0.06f)
            )
    ) {
        Column(
            modifier = Modifier.padding(11.dp)
        ) {
            Text(
                text = "Public meeting link",
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = joinUrl,
                color = SIPCoreColors.Primary,
                fontSize = 12.sp,
                maxLines = 2
            )

            Spacer(Modifier.height(7.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        val clipboard =
                            context.getSystemService(
                                Context.CLIPBOARD_SERVICE
                            ) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                "SIPCore meeting link",
                                joinUrl
                            )
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }

                TextButton(
                    onClick = {
                        val share =
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    joinUrl
                                )
                            }

                        context.startActivity(
                            Intent.createChooser(
                                share,
                                "Share SIPCore meeting"
                            )
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }

                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(joinUrl)
                            )
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Open")
                }
            }
        }
    }
}

@Composable
private fun MeetingAiStatusCard(
    meeting: SipCoreMeetingDto
) {
    val cleanStatus =
        meeting.aiNotetakerStatus
            .trim()
            .ifBlank {
                if (meeting.enableAiNotetaker) {
                    "Pending"
                } else {
                    "Disabled"
                }
            }

    val detail =
        when {
            meeting.hasAiReport ->
                "AI meeting report is ready."

            cleanStatus.equals("Active", ignoreCase = true) ->
                "SIPCore AI is in the meeting and taking notes."

            cleanStatus.equals("Pending", ignoreCase = true) ->
                "SIPCore AI will join when the meeting is live."

            cleanStatus.equals("Completed", ignoreCase = true) ->
                "AI note-taking has completed."

            cleanStatus.equals("Failed", ignoreCase = true) ->
                "The AI notetaker could not complete this meeting."

            else ->
                "AI notetaker status: $cleanStatus"
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    Color(0xFF7C3AED).copy(alpha = 0.08f)
            )
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFF7C3AED),
                modifier = Modifier.size(22.dp)
            )

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    text = "SIPCore AI Notetaker • $cleanStatus",
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Text(
                    text = detail,
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

private fun SipCoreMeetingDto.publicJoinUrl(): String {
    val direct = joinUrl.trim()
    if (direct.isNotBlank()) {
        return direct
    }

    val code = publicMeetingCode.trim()
    return if (code.isBlank()) {
        ""
    } else {
        "https://meet.sipcore.org/${Uri.encode(code)}"
    }
}

@Composable
private fun MeetingSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        placeholder = {
            Text(
                text = placeholder,
                color =
                    SIPCoreColors.TextSecondary
            )
        },
        leadingIcon = {
            Icon(
                imageVector =
                    Icons.Default.Search,
                contentDescription = null,
                tint =
                    SIPCoreColors.TextSecondary
            )
        },
        trailingIcon = {
            if (value.isNotBlank()) {
                IconButton(
                    onClick = {
                        onValueChange("")
                    }
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.Close,
                        contentDescription =
                            "Clear search",
                        tint =
                            SIPCoreColors.TextSecondary
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = sipCoreTextFieldColors(),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun MeetingOptionRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                enabled = enabled,
                onCheckedChange =
                    onCheckedChange,
                colors =
                    CheckboxDefaults.colors(
                        checkedColor =
                            SIPCoreColors.Primary,
                        uncheckedColor =
                            SIPCoreColors.TextSecondary
                    )
            )

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    text = title,
                    color = SIPCoreColors.DarkBlue,
                    fontWeight =
                        FontWeight.Medium
                )

                Text(
                    text = subtitle,
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
}

@Composable
private fun EmptyMeetingCard(
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector =
                    Icons.Default.VideoCall,
                contentDescription = null,
                tint = SIPCoreColors.Primary,
                modifier = Modifier.size(34.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = title,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = body,
                color =
                    SIPCoreColors.TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun MeetingLoadingCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = SIPCoreColors.Primary
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Loading meetings...",
                color =
                    SIPCoreColors.TextSecondary
            )
        }
    }
}

@Composable
private fun MeetingStatusBadge(
    status: String
) {
    val cleanStatus =
        status.ifBlank {
            "Scheduled"
        }

    val backgroundColor =
        when (
            cleanStatus.lowercase(
                LocalLocale.current.platformLocale
            )
        ) {
            "live" ->
                SIPCoreColors.Success
                    .copy(alpha = 0.14f)

            "ended",
            "expired",
            "cancelled" ->
                SIPCoreColors.Danger
                    .copy(alpha = 0.12f)

            "provisioning" ->
                SIPCoreColors.TextSecondary
                    .copy(alpha = 0.12f)

            else ->
                SIPCoreColors.Primary
                    .copy(alpha = 0.12f)
        }

    val contentColor =
        when (
            cleanStatus.lowercase(
                LocalLocale.current.platformLocale
            )
        ) {
            "live" ->
                SIPCoreColors.Success

            "ended",
            "expired",
            "cancelled" ->
                SIPCoreColors.Danger

            "provisioning" ->
                SIPCoreColors.TextSecondary

            else ->
                SIPCoreColors.Primary
        }

    Text(
        text = cleanStatus,
        color = contentColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(
                horizontal = 10.dp,
                vertical = 5.dp
            )
    )
}

@Composable
private fun MeetingLockBadge() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                SIPCoreColors.Primary
                    .copy(alpha = 0.1f)
            )
            .padding(
                horizontal = 8.dp,
                vertical = 4.dp
            ),
        verticalAlignment =
            Alignment.CenterVertically
    ) {
        Icon(
            imageVector =
                Icons.Default.Lock,
            contentDescription = null,
            tint = SIPCoreColors.Primary,
            modifier = Modifier.size(13.dp)
        )

        Spacer(Modifier.width(4.dp))

        Text(
            text = "Locked",
            color = SIPCoreColors.Primary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmallActionProgress(
    color: Color = Color.White
) {
    CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = color
    )
}

private fun SipCoreMeetingDto.category():
        MeetingCategory {

    val cleanStatus =
        status.trim()
            .lowercase(Locale.getDefault())

    return when {
        cleanStatus in setOf(
            "ended",
            "completed"
        ) -> MeetingCategory.Ended

        cleanStatus in setOf(
            "expired",
            "cancelled",
            "failed",
            "provisioningfailed"
        ) -> MeetingCategory.Other

        cleanStatus == "live" &&
                !isLocked -> MeetingCategory.Live

        isLocked -> MeetingCategory.Locked

        cleanStatus in setOf(
            "scheduled",
            "pending",
            "created",
            "provisioning"
        ) -> MeetingCategory.Scheduled

        else -> MeetingCategory.Other
    }
}

private fun SipCoreMeetingDto.isTerminalStatus():
        Boolean {

    return status.equals(
        "Ended",
        ignoreCase = true
    ) ||
            status.equals(
                "Expired",
                ignoreCase = true
            ) ||
            status.equals(
                "Cancelled",
                ignoreCase = true
            ) ||
            status.equals(
                "Completed",
                ignoreCase = true
            )
}

@Composable
private fun MeetingCategory.containerColor():
        Color {

    return when (this) {
        MeetingCategory.Live ->
            SIPCoreColors.Success
                .copy(alpha = 0.08f)

        MeetingCategory.Locked ->
            SIPCoreColors.Primary
                .copy(alpha = 0.08f)

        MeetingCategory.Scheduled ->
            SIPCoreColors.Primary
                .copy(alpha = 0.06f)

        MeetingCategory.Ended ->
            SIPCoreColors.Danger
                .copy(alpha = 0.06f)

        MeetingCategory.Other ->
            SIPCoreColors.TextSecondary
                .copy(alpha = 0.06f)
    }
}

@Composable
private fun MeetingCategory.contentColor():
        Color {

    return when (this) {
        MeetingCategory.Live ->
            SIPCoreColors.Success

        MeetingCategory.Locked ->
            SIPCoreColors.Primary

        MeetingCategory.Scheduled ->
            SIPCoreColors.Primary

        MeetingCategory.Ended ->
            SIPCoreColors.Danger

        MeetingCategory.Other ->
            SIPCoreColors.TextSecondary
    }
}

private fun Exception.toMeetingErrorMessage(
    fallback: String
): String {
    return when (this) {
        is HttpException -> {
            val errorBody =
                runCatching {
                    response()
                        ?.errorBody()
                        ?.string()
                }.getOrNull()

            when {
                !errorBody.isNullOrBlank() ->
                    errorBody

                message().isNotBlank() ->
                    message()

                else ->
                    fallback
            }
        }

        else ->
            message
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: fallback
    }
}

@Composable
private fun sipCoreTextFieldColors():
        TextFieldColors {

    return OutlinedTextFieldDefaults.colors(
        focusedTextColor =
            SIPCoreColors.DarkBlue,
        unfocusedTextColor =
            SIPCoreColors.DarkBlue,
        focusedLabelColor =
            SIPCoreColors.Primary,
        unfocusedLabelColor =
            SIPCoreColors.TextSecondary,
        focusedBorderColor =
            SIPCoreColors.Primary,
        unfocusedBorderColor =
            SIPCoreColors.TextSecondary
                .copy(alpha = 0.4f),
        cursorColor =
            SIPCoreColors.Primary,
        focusedContainerColor =
            Color.White,
        unfocusedContainerColor =
            Color.White
    )
}
