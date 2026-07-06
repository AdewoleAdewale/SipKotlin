package com.sipcore.mobile

data class SipUiState(
    val registered: Boolean = false,
    val status: String = "Not registered",
    val currentScreen: Screen = Screen.Login,
    val extension: String = "",
    val domain: String = "",

    val companyId: Int = 0,
    val selectedTaskId: String = "",
    val selectedTaskTitle: String = "",

    val caller: String = "",
    val activeNumber: String = "",
    val selectedConversation: String = "",
    val callDurationSeconds: Int = 0,
    val typingExtension: String = "",
    val conferenceParticipants: List<String> = emptyList(),
    val outboundNumber: String = "",
    val hasOutboundNumber: Boolean = false,
    val voicemailEnabled: Boolean = false,
    val callRecordingEnabled: Boolean = false,
    val isPremiumUser: Boolean = false,
    val settingsStatus: String = "",
    val isChatLoading: Boolean = false,
    val companyName: String = "",
    val displayName: String = "",
    val isWorkDeskCreator: Boolean = false,
    val prefilledChatText: String = "",
    val selectedMeetingId: String = "",
    val selectedMeetingTitle: String = "",
    val selectedMeetingConferenceNumber: String = ""
)

enum class Screen {
    Login,
    Home,
    DialPad,
    ActiveCall,
    IncomingCall,
    Conversations,
    Chat,
    CallHistory,
    Contacts,
    Profile,
    Groups,
    GroupDetails,
    GroupChat,
    Settings,
    Email,

    WorkDesk,
    WorkDeskTask,
    WorkDeskCreateTask,
    WorkDeskApprovals,

    WorkDeskEditTask,

    EmailDetail,

    EmailCompose,

    EmailThread,
    EmailSearch,
    EmailAttachmentPreview,

    MeetingHome,
    MeetingCreate,
    MeetingDetail

}