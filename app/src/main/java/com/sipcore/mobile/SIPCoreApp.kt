package com.sipcore.mobile

import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.media3.common.util.Log


private fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
@Composable
fun SIPCoreApp(
    state: SipUiState,
    messages: List<ChatMessage>,
    onLogin: (String, String, String) -> Unit,
    onCall: (String) -> Unit,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onHangup: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit,
    onBackToDialPad: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    conversations: List<ConversationUi>,
    selectedMessages: List<ChatMessage>,
    onOpenConversation: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    callLogs: List<CallLogUi>,
    onMute: (Boolean) -> Unit,
    onHold: (Boolean) -> Unit,
    onSpeaker: (Boolean) -> Unit,
    onNewMessage: () -> Unit,
    contacts: List<ContactUi>,
    phoneContacts: List<PhoneContactUi>,
    resolvedExtensions:
    Map<String, ResolveExtensionResponse> =
        emptyMap(),
    onOpenContacts: () -> Unit,
    onCallContact: (String) -> Unit,
    onMessageContact: (String) -> Unit,
    onAddConference: (String) -> Unit,
    onTyping: (String) -> Unit,
    onSendVoiceNote: (String, String) -> Unit,
    onSendAttachment: (String, String) -> Unit,
    mailMessages: List<MailMessageDto> = emptyList(),
    mailLoading: Boolean = false,
    mailError: String = "",
    onOpenEmail: () -> Unit = {},
    onRefreshEmail: () -> Unit = {},
    onConvertMailToTask: (MailMessageDto) -> Unit = {},
    onConnectEmailAccount: () -> Unit = {},
    onStartMailOAuth: (String) -> Unit = {},
    onConnectManualMail: (ConnectMailAccountRequest) -> Unit = {},
    onCreateContact: (String, String) -> Unit,
    onOpenHome: () -> Unit,
    onRemoveConferenceParticipant: (String) -> Unit,
    isCallActive: Boolean,
    onMinimizeActiveCall: () -> Unit,
    onRestoreActiveCall: () -> Unit,
    onReactToMessage: (String, String) -> Unit,
    onDeleteMessageRemote: (String) -> Unit,
    onClearHistory: () -> Unit,
    onChangePassword: (String, String, String) -> Unit,
    onSendDtmf: (String) -> Unit,
    onOpenWorkDesk: () -> Unit,
    onOpenWorkDeskTasks: () -> Unit,
    onOpenWorkDeskCreateTask: () -> Unit,
    onOpenWorkDeskApprovals: () -> Unit,
    onOpenWorkDeskTaskDetail: (String, String) -> Unit,
    workTasks: List<WorkTaskDto>,
    workDeskLoading: Boolean,
    workDeskError: String,
    onCreateWorkDeskTask: (
        title: String,
        description: String,
        priority: String,
        dueDate: String,
        requiresApproval: Boolean,
        assignedExtensions: List<String>,
        teamLeadExtension: String,
        watcherExtensions: List<String>,
        checklistItems: List<CreateWorkTaskChecklistItemRequest>
    ) -> Unit,
    onStartWorkDeskTask: (WorkTaskDto) -> Unit,
    onHoldWorkDeskTask: (WorkTaskDto) -> Unit,
    onCompleteWorkDeskTask: (WorkTaskDto) -> Unit,
    onApproveWorkDeskTask: (WorkTaskDto) -> Unit,
    onRejectWorkDeskTask: (WorkTaskDto) -> Unit,
    onSendWorkDeskComment: (WorkTaskDto, String) -> Unit,
    onUploadWorkDeskAttachment: (WorkTaskDto) -> Unit,
    selectedWorkTaskDetail: WorkTaskDetailResponse?,
    onLoadWorkDeskTaskDetail: (WorkTaskDto) -> Unit,
    workDeskDashboard: WorkDeskDashboardDto?,
    workTaskTemplates: List<WorkTaskTemplateDto>,
    workTaskCreators: List<WorkTaskCreatorDto>,
    onToggleWorkDeskChecklistItem: (
        WorkTaskDto,
        WorkTaskChecklistItemDto,
        Boolean
    ) -> Unit,
    onSendWorkDeskReply: (
        WorkTaskDto,
        WorkTaskCommentDto,
        String
    ) -> Unit,
    onOpenWorkDeskAttachment: (String) -> Unit,
    workDeskTaskDetailsById: Map<String, WorkTaskDetailResponse>,
    onDownloadTaskReport: (WorkTaskDto) -> Unit,
    isDownloadingTaskReport: Boolean = false,
    isLoggingIn: Boolean = false,
    selectedEditWorkTask: WorkTaskDto?,
    isEditingWorkTask: Boolean,
    editWorkTaskError: String,
    onEditWorkDeskTask: (WorkTaskDto) -> Unit,
    onUpdateWorkDeskTask: (
        task: WorkTaskDto,
        title: String,
        description: String,
        priority: String,
        dueDate: String?,
        requiresApproval: Boolean,
        assignedExtensions: List<String>,
        teamLeadExtension: String,
        watcherExtensions: List<String>,
        checklistItems: List<UpdateWorkTaskChecklistItemRequest>
    ) -> Unit,
    onRefreshWorkDeskTaskDetail: (WorkTaskDto) -> Unit,
    onOpenMailMessage: (MailMessageDto) -> Unit,
    onBackToEmail: () -> Unit,
    mailFolders: List<MailFolderDto> = emptyList(),
    selectedMailFolderId: Long? = null,
    onSelectMailFolder: (MailFolderDto) -> Unit = {},
    selectedMailMessage: MailMessageDetailDto?,
    activeMailAccount: MailAccountDto? = null,
    onComposeMail: () -> Unit,
    onReplyMail: (MailMessageDetailDto) -> Unit,
    onReplyAllMail: (MailMessageDetailDto) -> Unit,
    onForwardMail: (MailMessageDetailDto) -> Unit,
    emailComposeMode: String,
    emailComposeSource: MailMessageDetailDto?,
    onSendMail: (EmailComposeRequest) -> Unit,
    selectedEmailAttachments: List<EmailComposeAttachment>,
    onPickEmailAttachments: () -> Unit,
    onRemoveEmailAttachment: (EmailComposeAttachment) -> Unit,
    onOpenMailThread: (String) -> Unit,
    onSaveMailDraft: (EmailComposeRequest) -> Unit,
    selectedMailThreadId: String,
    mailThreadMessages: List<MailMessageDetailDto>,
    onDeleteMail: (MailMessageDetailDto) -> Unit,
    onMoveMail: (MailMessageDetailDto, MailFolderDto) -> Unit,
    onCopyMail: (MailMessageDetailDto, MailFolderDto) -> Unit,
    onOpenMailAttachment: (MailAttachmentDto) -> Unit,
    onToggleMailRead: (MailMessageDto) -> Unit,
    onDeleteMailFromInbox: (MailMessageDto) -> Unit,
    selectedMailAttachment: MailAttachmentDto?,
    attachmentDownloadProgress: Int,
    attachmentLocalUri: String?,
    attachmentPreviewError: String,
    onDownloadMailAttachment: (MailAttachmentDto) -> Unit,
    onOpenMailAttachmentWith: (MailAttachmentDto) -> Unit,
    onShareMailAttachment: (MailAttachmentDto) -> Unit,
    onAcceptCalendarInvite: (MailAttachmentDto) -> Unit,
    onTentativeCalendarInvite: (MailAttachmentDto) -> Unit,
    onDeclineCalendarInvite: (MailAttachmentDto) -> Unit,
    emailAiLoading: Boolean,
    emailAiSummary: String,
    emailAiActionItems: List<String>,
    emailAiSuggestedReply: String,
    emailAiMeetingDetected: Boolean,
    emailAiMeetingTitle: String,
    emailAiMeetingTime: String,
    onAnalyzeEmailThread: () -> Unit,
    onOpenMeetings: () -> Unit,
    meetings: List<SipCoreMeetingDto>,
    selectedMeeting: SipCoreMeetingDto?,
    meetingLiveMembers: List<MeetingLiveMemberDto>,
    meetingsLoading: Boolean,
    meetingLiveLoading: Boolean,
    meetingActionLoading: Boolean,
    meetingActiveAction: String?,
    meetingsError: String,

    onOpenMeetingCreate: () -> Unit,
    onBackToMeetingHome: () -> Unit,
    onRefreshMeetings: () -> Unit,

    onCreateMeeting: (
        title: String,
        description: String,
        participants: List<String>,
        isInstant: Boolean,
        isRecorded: Boolean
    ) -> Unit,

    onOpenMeeting: (SipCoreMeetingDto) -> Unit,
    onJoinMeeting: (SipCoreMeetingDto) -> Unit,
    onStartMeeting: () -> Unit,
    onEndMeeting: () -> Unit,
    onLockMeeting: () -> Unit,
    onUnlockMeeting: () -> Unit,
    onRefreshMeetingLive: () -> Unit,

    onMuteMeetingMember: (MeetingLiveMemberDto) -> Unit,
    onUnmuteMeetingMember: (MeetingLiveMemberDto) -> Unit,
    onKickMeetingMember: (MeetingLiveMemberDto) -> Unit,
    emailComposeInitialBody: String,
    pendingWorkDeskCreateDraft: WorkDeskCreateDraft?,
    onWorkDeskCreateDraftConsumed: () -> Unit,
    onCreateWorkDeskTaskFromAi: (
        summary: String,
        actionItems: List<String>
    ) -> Unit,
    onUseAiSuggestedReply: (
        MailMessageDetailDto,
        String
    ) -> Unit,
    conversationsLoading: Boolean,
    conversationsError: String,
    onRefreshConversations: () -> Unit,

    conversationInitialLoading: Boolean,
    conversationOlderLoading: Boolean,
    conversationHasMoreOlder: Boolean,
    conversationLoadError: String,

    chatSearchQuery: String,
    chatSearchLoading: Boolean,
    chatSearchResults: List<ChatMessageSearchResultDto>,
    chatSearchError: String,
    chatSearchHasMore: Boolean,

    onLoadOlderConversation: () -> Unit,
    onSearchChatMessages: (String) -> Unit,
    onLoadMoreChatSearchResults: () -> Unit,
    onOpenChatSearchResult: (ChatMessageSearchResultDto) -> Unit,
    pstnWallet: PstnWalletResponse?,
    pstnWalletLoading: Boolean,
    pstnWalletError: String,
    onRefreshPstnWallet: () -> Unit,
    pstnTopupLoading: Boolean = false,
    pstnTopupError: String = "",
    pstnPaymentAccount: OsoftPayVirtualAccountResponse? = null,
    onGeneratePstnTopup: (Double) -> Unit = {},
    onClearPstnPaymentAccount: () -> Unit = {},
) {
    if (state.currentScreen == Screen.Login) {

        LoginScreen(
            state = state,
            isLoggingIn = isLoggingIn,
            onLogin = onLogin
        )

    } else {

        SIPCoreDrawer(
            state = state,
            onOpenHome = onOpenHome,
            onOpenWorkDesk = onOpenWorkDesk,
            onOpenMeetings = onOpenMeetings,
            onOpenEmail = onOpenEmail,
            onOpenProfile = onOpenProfile,
            onOpenSettings = onOpenSettings,
            onLogout = onLogout
        ) { onOpenDrawer ->

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                when (state.currentScreen) {

                    Screen.Home ->
                        HomeScreen(
                            state = state,
                            onOpenDialer = onBackToDialPad,
                            onOpenContacts = onOpenContacts,
                            onOpenMessages = onOpenMessages,
                            onOpenHistory = onOpenHistory,
                            onOpenProfile = onOpenProfile,
                            onOpenSettings = {},
                            onLogout = onLogout,
                            onOpenWorkDesk = onOpenWorkDesk,
                            onOpenDrawer = onOpenDrawer
                        )

                    Screen.DialPad ->
                        DialPadScreen(
                            state = state,
                            onCall = onCall,
                            onOpenMessages = onOpenMessages,
                            onOpenHistory = onOpenHistory,
                            onOpenProfile = onOpenProfile,
                            onOpenContacts = onOpenContacts,
                            onLogout = onLogout,
                            onOpenDrawer = onOpenDrawer
                        )

                    Screen.Conversations -> {
                        ConversationsScreen(
                            conversations = conversations,
                            contacts = contacts,
                            resolvedExtensions =
                                resolvedExtensions,
                            isLoading = conversationsLoading,
                            errorMessage = conversationsError,
                            onOpenConversation = onOpenConversation,
                            onNewMessage = onNewMessage,
                            onRefresh = onRefreshConversations,
                            onBack = onBackToDialPad,
                            onOpenContacts = onOpenContacts,
                            onOpenHistory = onOpenHistory,
                            onOpenProfile = onOpenProfile,
                            onOpenDialer = onBackToDialPad,
                            onOpenDrawer = onOpenDrawer
                        )
                    }

                    Screen.CallHistory ->
                        CallHistoryScreen(
                            callLogs = callLogs,
                            contacts = contacts,
                            phoneContacts = phoneContacts,
                            resolvedExtensions =
                                resolvedExtensions,
                            onBack = onBackToDialPad,
                            onOpenDialer = onBackToDialPad,
                            onOpenContacts = onOpenContacts,
                            onOpenMessages = onOpenMessages,
                            onCall = onCall,
                            onOpenProfile = onOpenProfile,
                            onOpenDrawer = onOpenDrawer,
                            onClearHistory = onClearHistory,
                        )

                    Screen.Contacts ->
                        ContactsScreen(
                            contacts = contacts,
                            phoneContacts = phoneContacts,
                            onBack = onBackToDialPad,
                            onOpenMessages = onOpenMessages,
                            onOpenHistory = onOpenHistory,
                            onOpenProfile = onOpenProfile,
                            onCallContact = onCallContact,
                            onMessageContact = onMessageContact,
                            onCreateContact = onCreateContact,
                            onOpenDrawer = onOpenDrawer
                        )

                    Screen.IncomingCall ->
                        IncomingCallScreen(
                            state = state,
                            onAnswer = onAnswer,
                            onReject = onReject
                        )

                    Screen.ActiveCall ->
                        ActiveCallScreen(
                            state = state,
                            contacts = contacts,
                            phoneContacts = phoneContacts,
                            resolvedExtensions =
                                resolvedExtensions,
                            onHangup = onHangup,
                            onMute = onMute,
                            onHold = onHold,
                            onSpeaker = onSpeaker,
                            onAddConference = onAddConference,
                            onRemoveConferenceParticipant = onRemoveConferenceParticipant,
                            onSendDtmf = onSendDtmf,
                            onMinimize = onMinimizeActiveCall
                        )

                    Screen.Chat ->
                        ChatScreen(
                            state = state,
                            contacts = contacts,
                            resolvedExtensions =
                                resolvedExtensions,
                            messages = selectedMessages,
                            onSendMessage = onSendMessage,
                            onBack = {
                                AudioPlayerHelper.stop()
                                onOpenMessages()
                            },
                            onCall = {
                                if (state.selectedConversation.isNotBlank()) {
                                    onCall(state.selectedConversation)
                                }
                            },
                            onTyping = onTyping,
                            onSendVoiceNote = onSendVoiceNote,
                            onSendAttachment = onSendAttachment,
                            onReactToMessage = onReactToMessage,
                            onDeleteMessageRemote = onDeleteMessageRemote,
                            onLoadConversation = onOpenConversation,
                            onPlayVoiceNote = { url ->
                                AudioPlayerHelper.play(url)
                            },
                            onStopVoiceNote = {
                                AudioPlayerHelper.stop()
                            },
                            isInitialLoading =
                                conversationInitialLoading,
                            isLoadingOlder =
                                conversationOlderLoading,
                            hasMoreOlder =
                                conversationHasMoreOlder,
                            loadError =
                                conversationLoadError,
                            onLoadOlderMessages =
                                onLoadOlderConversation,
                            searchQuery =
                                chatSearchQuery,
                            searchLoading =
                                chatSearchLoading,
                            searchResults =
                                chatSearchResults,
                            searchError =
                                chatSearchError,
                            searchHasMore =
                                chatSearchHasMore,
                            onSearchQueryChange =
                                onSearchChatMessages,
                            onLoadMoreSearchResults =
                                onLoadMoreChatSearchResults,
                            onOpenSearchResult =
                                onOpenChatSearchResult
                        )

                    Screen.Email ->
                        EmailScreen(
                            state = state,
                            messages = mailMessages,
                            activeMailAccount = activeMailAccount,
                            loading = mailLoading,
                            errorMessage = mailError,
                            onBack = onOpenHome,
                            onOpenDrawer = onOpenDrawer,
                            onRefresh = onRefreshEmail,
                            onConvertToTask = onConvertMailToTask,
                            onConnectEmail = onConnectEmailAccount,
                            onStartOAuth = onStartMailOAuth,
                            onConnectManual = onConnectManualMail,
                            onOpenMessage = onOpenMailMessage,
                            folders = mailFolders,
                            selectedFolderId = selectedMailFolderId,
                            onSelectFolder = onSelectMailFolder,
                            onComposeMail = onComposeMail,
                            onToggleRead = onToggleMailRead,
                            onDeleteMail = onDeleteMailFromInbox,
                        )

                    Screen.EmailDetail -> {
                        val detailSenderContact =
                            selectedMailMessage?.fromEmail?.let { senderEmail ->
                                contacts.firstOrNull { contact ->
                                    contact.email?.equals(senderEmail, ignoreCase = true) == true
                                }
                            }

                        EmailDetailScreen(
                            mail = selectedMailMessage,
                            senderContact = detailSenderContact,
                            onBack = onBackToEmail,
                            onOpenDrawer = onOpenDrawer,

                            onReply = {
                                selectedMailMessage?.let(
                                    onReplyMail
                                )
                            },

                            onReplyAll = {
                                selectedMailMessage?.let(
                                    onReplyAllMail
                                )
                            },

                            onForward = {
                                selectedMailMessage?.let(
                                    onForwardMail
                                )
                            },

                            onOpenThread = { threadId ->
                                onOpenMailThread(threadId)
                            },

                            onOpenAttachment =
                                onOpenMailAttachment,

                            onCallSender = onCall,

                            onChatSender =
                                onOpenConversation,

                            onViewSenderProfile = {
                                // Later: open profile
                            },

                            onViewSenderCompany = {
                                // Later: open company
                            },

                            onAcceptCalendarInvite =
                                onAcceptCalendarInvite,

                            onTentativeCalendarInvite =
                                onTentativeCalendarInvite,

                            onDeclineCalendarInvite =
                                onDeclineCalendarInvite
                        )
                    }

                    Screen.EmailCompose -> {
                        EmailComposeScreen(
                            activeMailAccount = activeMailAccount,
                            mode = emailComposeMode,
                            sourceMail = emailComposeSource,
                            initialBody = emailComposeInitialBody,
                            onBack = onBackToEmail,
                            onSend = onSendMail,
                            sending = mailLoading,
                            sendError = mailError,

                            selectedAttachments = selectedEmailAttachments,

                            onPickAttachments = {
                                onPickEmailAttachments()
                            },

                            onRemoveAttachment = { attachment ->
                                onRemoveEmailAttachment(attachment)
                            },
                            onSaveDraft = onSaveMailDraft,
                            extensionNumber = state.extension
                        )
                    }

                    Screen.EmailThread -> {
                        key(selectedMailThreadId) {
                            EmailThreadScreen(
                                threadId = selectedMailThreadId,
                                messages = mailThreadMessages,
                                loading = mailLoading,
                                errorMessage = mailError,
                                onBack = onBackToEmail,
                                onOpenDrawer = onOpenDrawer,
                                onReply = onReplyMail,
                                onReplyAll = onReplyAllMail,
                                onForward = onForwardMail,
                                folders = mailFolders,
                                onDelete = onDeleteMail,
                                onMove = onMoveMail,
                                onCopy = onCopyMail,
                                onOpenAttachment =
                                    onOpenMailAttachment,
                                contacts = contacts,
                                onCallSender = onCall,
                                onChatSender =
                                    onOpenConversation,
                                emailAiLoading =
                                    emailAiLoading,
                                emailAiSummary =
                                    emailAiSummary,
                                emailAiActionItems =
                                    emailAiActionItems,
                                emailAiSuggestedReply =
                                    emailAiSuggestedReply,
                                emailAiMeetingDetected =
                                    emailAiMeetingDetected,
                                emailAiMeetingTitle =
                                    emailAiMeetingTitle,
                                emailAiMeetingTime =
                                    emailAiMeetingTime,
                                onAnalyzeEmailThread =
                                    onAnalyzeEmailThread,
                                onCreateWorkDeskTaskFromAi = {
                                        summary,
                                        actionItems ->

                                    onCreateWorkDeskTaskFromAi(
                                        summary,
                                        actionItems
                                    )
                                },
                                onUseAiSuggestedReply = {
                                        mail,
                                        suggestedReply ->

                                    onUseAiSuggestedReply(
                                        mail,
                                        suggestedReply
                                    )
                                }
                            )
                        }
                    }

                    Screen.EmailSearch -> Unit

                    Screen.EmailAttachmentPreview -> {
                        EmailAttachmentPreviewScreen(
                            attachment = selectedMailAttachment,
                            progress = attachmentDownloadProgress,
                            localUri = attachmentLocalUri,
                            errorMessage = attachmentPreviewError,
                            onBack = onBackToEmail,
                            onOpenDrawer = onOpenDrawer,
                            onDownload = onDownloadMailAttachment,
                            onOpenWith = onOpenMailAttachmentWith,
                            onShare = onShareMailAttachment
                        )
                    }

                    Screen.Profile ->
                        ProfileScreen(
                            state = state,
                            onBack = onBackToDialPad,
                            onLogout = onLogout,
                            onOpenDrawer = onOpenDrawer,
                            creators = workTaskCreators,
                        )

                    Screen.Settings -> {
                        SettingsScreen(
                            extension = state.extension,

                            outboundNumber = state.outboundNumber,

                            hasOutboundNumber =
                                state.outboundNumber.isNotBlank(),

                            pstnWallet =
                                pstnWallet,

                            pstnWalletLoading =
                                pstnWalletLoading,

                            pstnWalletError =
                                pstnWalletError,

                            onRefreshPstnWallet =
                                onRefreshPstnWallet,

                            pstnTopupLoading =
                                pstnTopupLoading,

                            pstnTopupError =
                                pstnTopupError,

                            pstnPaymentAccount =
                                pstnPaymentAccount,

                            onGeneratePstnTopup =
                                onGeneratePstnTopup,

                            onClearPstnPaymentAccount =
                                onClearPstnPaymentAccount,

                            onBack =
                                onBackToDialPad,

                            onChangePassword =
                                onChangePassword,

                            onOpenDrawer =
                                onOpenDrawer
                        )
                    }

                    Screen.WorkDesk,
                    Screen.WorkDeskTask,
                    Screen.WorkDeskCreateTask,
                    Screen.WorkDeskApprovals,
                    Screen.WorkDeskEditTask -> {

                        WorkDeskHomeView(
                            state = state,
                            tasks = workTasks,
                            loading = workDeskLoading,
                            errorMessage = workDeskError,
                            initialCreateDraft = pendingWorkDeskCreateDraft,
                            onCreateDraftConsumed = onWorkDeskCreateDraftConsumed,

                            onBack = {
                                onOpenHome()
                            },
                            onCreateTask = onCreateWorkDeskTask,
                            onStartTask = onStartWorkDeskTask,
                            onHoldTask = onHoldWorkDeskTask,
                            onCompleteTask = onCompleteWorkDeskTask,

                            onUploadAttachment = onUploadWorkDeskAttachment,

                            onSendComment = onSendWorkDeskComment,
                            contacts = contacts,
                            templates = workTaskTemplates,
                            creators = workTaskCreators,

                            onApproveTask = onApproveWorkDeskTask,
                            onRejectTask = onRejectWorkDeskTask,
                            dashboard = workDeskDashboard,

                            selectedTaskDetail = selectedWorkTaskDetail,
                            onLoadTaskDetail = onLoadWorkDeskTaskDetail,

                            onCallExtension = { extension ->
                                onCall(extension)
                            },

                            onMessageExtension = { extension ->
                                onOpenConversation(extension)
                            },
                            onToggleChecklistItem = onToggleWorkDeskChecklistItem,

                            onSendWorkDeskReply = onSendWorkDeskReply,
                            onOpenWorkDeskAttachment = onOpenWorkDeskAttachment,
                            taskDetailsById = workDeskTaskDetailsById,
                            onDownloadTaskReport = onDownloadTaskReport,
                            isDownloadingTaskReport = isDownloadingTaskReport,
                            selectedEditTask = selectedEditWorkTask,
                            isEditingTask = isEditingWorkTask,
                            editTaskError = editWorkTaskError,
                            onEditTask = onEditWorkDeskTask,
                            onUpdateTask = onUpdateWorkDeskTask,
                            onRefreshTaskDetail = onRefreshWorkDeskTaskDetail,
                        )
                    }

                    Screen.MeetingHome,
                    Screen.MeetingCreate,
                    Screen.MeetingDetail -> {
                        MeetingsPage(
                            companyId = state.companyId,
                            currentExtension = state.extension,
                            contacts = contacts,
                            onJoinMeeting = onJoinMeeting
                        )
                    }

                    Screen.Login -> Unit
                }

                if (
                    isCallActive &&
                    state.currentScreen != Screen.ActiveCall &&
                    state.currentScreen != Screen.IncomingCall &&
                    state.currentScreen != Screen.Login
                ) {
                    MinimizedActiveCallBar(
                        state = state,
                        onRestore = onRestoreActiveCall,
                        modifier =
                            Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimizedActiveCallBar(
    state: SipUiState,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName =
        state.activeNumber
            .substringBefore("(")
            .trim()
            .ifBlank { "Call in progress" }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable {
                    onRestore()
                },
        shape = RoundedCornerShape(20.dp),
        color = SIPCoreColors.DarkBlue,
        tonalElevation = 8.dp
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SIPCoreColors.Success.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = SIPCoreColors.Success,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = displayName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text =
                        "${state.status.ifBlank { "Connected" }} • " +
                                formatDuration(state.callDurationSeconds),
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Return",
                color = SIPCoreColors.Success,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            Spacer(Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Default.OpenInFull,
                contentDescription = "Return to active call",
                tint = SIPCoreColors.Success,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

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
    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    val scope = rememberCoroutineScope()

    fun closeThen(action: () -> Unit) {
        scope.launch {
            drawerState.close()
            action()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {

                Spacer(Modifier.height(28.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sipcore_logo),
                            contentDescription = "SIPCore Logo",
                            modifier = Modifier.size(54.dp)
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "SIPCore",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = SIPCoreColors.Background
                        )

                        Text(
                            text = "Business Softphone",
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF4F7FC)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Extension",
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        Text(
                            text = state.extension.ifBlank { "-" },
                            color = SIPCoreColors.DarkBlue,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.registered)
                                            SIPCoreColors.Success
                                        else
                                            SIPCoreColors.Danger
                                    )
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                text =
                                    if (state.registered)
                                        "Registered"
                                    else
                                        "Not Registered",
                                color =
                                    if (state.registered)
                                        SIPCoreColors.Success
                                    else
                                        SIPCoreColors.Danger,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (
                            state.status.isNotBlank() &&
                            state.status != "Registered" &&
                            state.status != "Not Registered"
                        ) {
                            Spacer(Modifier.height(6.dp))

                            Text(
                                text = state.status,
                                color = SIPCoreColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                NavigationDrawerItem(
                    label = { Text("Home") },
                    icon = { Icon(Icons.Default.Home, null) },
                    selected = state.currentScreen == Screen.Home,
                    onClick = {
                        closeThen {
                            onOpenHome()
                        }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("Email") },
                    icon = { Icon(Icons.Default.Email, null) },
                    selected = state.currentScreen == Screen.Email,
                    onClick = {
                        closeThen {
                            onOpenEmail()
                        }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("Meetings") },
                    icon = { Icon(Icons.Default.VideoCall, null) },
                    selected =
                        state.currentScreen == Screen.MeetingHome ||
                                state.currentScreen == Screen.MeetingCreate ||
                                state.currentScreen == Screen.MeetingDetail,
                    onClick = {
                        closeThen {
                            onOpenMeetings()
                        }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("WorkDesk") },
                    icon = { Icon(Icons.Default.Assignment, null) },
                    selected = state.currentScreen == Screen.WorkDesk || state.currentScreen == Screen.WorkDeskTask || state.currentScreen == Screen.WorkDeskCreateTask || state.currentScreen == Screen.WorkDeskApprovals || state.currentScreen == Screen.WorkDeskEditTask,
                    onClick = {
                        closeThen {
                            onOpenWorkDesk()
                        }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("Profile") },
                    icon = { Icon(Icons.Default.Person, null) },
                    selected = false,
                    onClick = {
                        closeThen {
                            onOpenProfile()
                        }
                    }
                )

                NavigationDrawerItem(
                    label = { Text("Settings") },
                    icon = { Icon(Icons.Default.Settings, null) },
                    selected = false,
                    onClick = {
                        closeThen {
                            onOpenSettings()
                        }
                    }
                )

                Spacer(Modifier.weight(1f))

                Divider()

                NavigationDrawerItem(
                    label = { Text("Logout") },
                    icon = { Icon(Icons.Default.Logout, null) },
                    selected = false,
                    onClick = {
                        closeThen {
                            onLogout()
                        }
                    }
                )

                Spacer(Modifier.height(18.dp))
            }
        }
    ) {
        content {
            scope.launch {
                drawerState.open()
            }
        }
    }
}

@Composable
fun LoginScreen(
    state: SipUiState,
    isLoggingIn: Boolean = false,
    onLogin: (String, String, String) -> Unit
) {
    val domain = "4.206.202.181:5083"

    var extension by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = SIPCoreColors.TextPrimary,
        unfocusedTextColor = SIPCoreColors.TextPrimary,
        focusedPlaceholderColor = SIPCoreColors.TextSecondary,
        unfocusedPlaceholderColor = SIPCoreColors.TextSecondary,
        focusedBorderColor = SIPCoreColors.Primary,
        unfocusedBorderColor = SIPCoreColors.Border,
        cursorColor = SIPCoreColors.Primary
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(SIPCoreColors.Primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.sipcore_logo),
                contentDescription = "SIPCore Logo",
                modifier = Modifier.size(82.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Enterprise Secure Communications",
            color = SIPCoreColors.TextSecondary,
            fontSize = 15.sp
        )

        Spacer(Modifier.height(38.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Sign in",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = SIPCoreColors.DarkBlue
                )

                Spacer(Modifier.height(20.dp))

                OutlinedTextField(
                    value = extension,
                    onValueChange = { extension = it },
                    label = { Text("Extension") },
                    placeholder = { Text("e.g. 1001") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = SIPCoreColors.Primary
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = SIPCoreColors.Primary
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    colors = fieldColors
                )

                Spacer(Modifier.height(26.dp))

                Button(
                    enabled = !isLoggingIn,
                    onClick = {
                        if (!isLoggingIn) {
                            onLogin(extension.trim(), password.trim(), domain)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary
                    )
                ) {
                    Text(
                        text = if (isLoggingIn) "Registering..." else "Login",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = state.status,
                    color = SIPCoreColors.TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.height(36.dp))

        Text(
            text = "Powered by Softworks LLC",
            color = SIPCoreColors.TextSecondary.copy(alpha = 0.9f),
            fontSize = 13.sp
        )
    }
}

@Composable
fun HomeScreen(
    state: SipUiState,
    onOpenDialer: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    onOpenWorkDesk: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        SIPCoreColors.Background,
                        Color(0xFFF4FDFF)
                    )
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SipCoreHeader(onOpenDrawer = onOpenDrawer)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 20.dp,
                bottom = 24.dp
            )
        ) {
            item {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sipcore_logo),
                        contentDescription = "SIPCore Logo",
                        modifier = Modifier.size(90.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "Enterprise Secure Communications",
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Secure calling, messaging and collaboration for modern enterprises.",
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(Modifier.height(24.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onOpenWorkDesk()
                        },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = SIPCoreColors.Primary
                    ),
                    elevation = CardDefaults.cardElevation(6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp)
                    ) {
                        Text(
                            text = "WorkDesk",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Tasks, approvals, checklists and team collaboration",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 14.sp
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Open Workspace →",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Version 1.0.0",
                            color = SIPCoreColors.Primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Spacer(Modifier.height(12.dp))

                        Divider()

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = SIPCoreColors.Primary,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                text = "https://sipcore.org",
                                color = SIPCoreColors.Primary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        SIPCoreBottomNav(
            selected = Screen.Home,
            onOpenDialer = onOpenDialer,
            onOpenContacts = onOpenContacts,
            onOpenMessages = onOpenMessages,
            onOpenHistory = onOpenHistory
        )
    }
}

@Composable
fun DialPadScreen(
    state: SipUiState,
    onCall: (String) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenContacts: () -> Unit,
    onLogout: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    var number by remember { mutableStateOf("") }
    var showVideoComingSoon by remember { mutableStateOf(false) }

    val keypad = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        SipCoreHeader(onOpenDrawer = onOpenDrawer)

        Spacer(Modifier.height(12.dp))

        Text(
            text = number,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            textAlign = TextAlign.Center,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = SIPCoreColors.Primary,
            maxLines = 1
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            keypad.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { digit ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .combinedClickable(
                                    onClick = {
                                        number += digit
                                    },
                                    onLongClick = {
                                        number += when (digit) {
                                            "0" -> "+"
                                            "*" -> ","
                                            "#" -> ";"
                                            else -> digit
                                        }
                                    }
                                )
                        ) {
                            Text(
                                text = digit,
                                fontSize = 29.sp,
                                fontWeight = FontWeight.Bold,
                                color = SIPCoreColors.TextPrimary
                            )

                            val letters = when (digit) {
                                "2" -> "ABC"
                                "3" -> "DEF"
                                "4" -> "GHI"
                                "5" -> "JKL"
                                "6" -> "MNO"
                                "7" -> "PQRS"
                                "8" -> "TUV"
                                "9" -> "WXYZ"
                                "0" -> "+"
                                "*" -> ","
                                "#" -> ";"
                                else -> ""
                            }

                            if (letters.isNotBlank()) {
                                Text(
                                    text = letters,
                                    fontSize = 11.sp,
                                    color = SIPCoreColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = {
                        showVideoComingSoon = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Video calling coming soon",
                        tint = SIPCoreColors.TextSecondary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "Soon",
                    fontSize = 10.sp,
                    color = SIPCoreColors.Primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(SIPCoreColors.Primary)
                    .clickable {
                        if (number.isNotBlank()) {
                            onCall(number)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = {
                    if (number.isNotBlank()) {
                        number = number.dropLast(1)
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Backspace,
                    contentDescription = null,
                    tint = SIPCoreColors.TextSecondary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        SIPCoreBottomNav(
            selected = Screen.DialPad,
            onOpenDialer = {},
            onOpenContacts = onOpenContacts,
            onOpenMessages = onOpenMessages,
            onOpenHistory = onOpenHistory
        )
    }

    if (showVideoComingSoon) {
        AlertDialog(
            onDismissRequest = {
                showVideoComingSoon = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            },
            title = {
                Text("Video Calling")
            },
            text = {
                Text(
                    text = "Video calling is currently under development and will be available in a future SIPCore release."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVideoComingSoon = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (selected)
                        SIPCoreColors.Primary
                    else
                        Color.Transparent
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint =
                    if (selected)
                        Color.White
                    else
                        SIPCoreColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight =
                if (selected)
                    FontWeight.Bold
                else
                    FontWeight.Medium,
            color =
                if (selected)
                    SIPCoreColors.Primary
                else
                    SIPCoreColors.TextSecondary
        )
    }
}

@Composable
fun SIPCoreBottomNav(
    selected: Screen,
    onOpenDialer: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Divider()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BottomNavItem(
            icon = Icons.Default.Dialpad,
            label = "Dialer",
            selected = selected == Screen.DialPad
        ) {
            onOpenDialer()
        }

        BottomNavItem(
            icon = Icons.Default.People,
            label = "Contacts",
            selected = selected == Screen.Contacts
        ) {
            onOpenContacts()
        }

        BottomNavItem(
            icon = Icons.Default.Chat,
            label = "Messages",
            selected = selected == Screen.Conversations || selected == Screen.Chat
        ) {
            onOpenMessages()
        }

        BottomNavItem(
            icon = Icons.Default.History,
            label = "History",
            selected = selected == Screen.CallHistory
        ) {
            onOpenHistory()
        }
    }
}

@Composable
fun IncomingCallScreen(
    state: SipUiState,
    onAnswer: () -> Unit,
    onReject: () -> Unit
) {
    val callerName =
        state.caller
            .substringBefore("(")
            .trim()
            .ifBlank {
                "Unknown Caller"
            }

    val callerExtension =
        state.caller
            .substringAfter("(")
            .substringBefore(")")
            .trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.DarkBlue)
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(70.dp))

        Text(
            text = "Incoming Call",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 22.sp
        )

        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.sipcore_logo),
                contentDescription = "SIPCore Logo",
                modifier = Modifier.size(92.dp)
            )
        }

        Spacer(Modifier.height(34.dp))

        Text(
            text = callerName,
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        if (callerExtension.isNotBlank()) {
            Spacer(Modifier.height(6.dp))

            Text(
                text = "($callerExtension)",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "SIPCore Audio Call",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 18.sp
        )

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(SIPCoreColors.Danger)
                        .clickable {
                            onReject()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CallEnd,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Decline",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(SIPCoreColors.Success)
                        .clickable {
                            onAnswer()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Answer",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(Modifier.height(60.dp))
    }
}

@Composable
fun ActiveCallScreen(
    state: SipUiState,
    contacts: List<ContactUi>,
    phoneContacts: List<PhoneContactUi>,
    resolvedExtensions:
    Map<String, ResolveExtensionResponse> =
        emptyMap(),
    onHangup: () -> Unit,
    onMute: (Boolean) -> Unit,
    onHold: (Boolean) -> Unit,
    onSpeaker: (Boolean) -> Unit,
    onSendDtmf: (String) -> Unit,
    onAddConference: (String) -> Unit,
    onRemoveConferenceParticipant: (String) -> Unit,
    onMinimize: () -> Unit
) {
    var muted by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    var showDialpad by remember { mutableStateOf(false) }
    var showContactPicker by remember { mutableStateOf(false) }
    var searchContact by remember { mutableStateOf("") }
    var participantsExpanded by remember { mutableStateOf(false) }

    val filteredContacts =
        remember(contacts, searchContact, state.conferenceParticipants) {
            contacts
                .filter { contact ->
                    contact.extension.contains(searchContact, ignoreCase = true) ||
                            contact.displayName.contains(searchContact, ignoreCase = true) ||
                            contact.companyName.contains(searchContact, ignoreCase = true)
                }
                .filterNot { contact ->
                    state.conferenceParticipants.any { participant ->
                        participant.contains(contact.extension, ignoreCase = true)
                    }
                }
        }

    val rawActiveExtension =
        PhonebookNameResolver.dialableNumber(state.activeNumber)

    val savedActiveContact =
        contacts.firstOrNull {
            it.extension.equals(
                rawActiveExtension,
                ignoreCase = true
            )
        }

    val resolvedActiveContact =
        resolvedExtensions[
            rawActiveExtension.lowercase()
        ]

    val phonebookActiveName =
        PhonebookNameResolver.findName(
            rawActiveExtension,
            phoneContacts
        )

    val activeName =
        savedActiveContact
            ?.displayName
            ?.trim()
            ?.ifBlank { null }
            ?: phonebookActiveName
            ?: resolvedActiveContact
                ?.name
                ?.trim()
                ?.ifBlank { null }
            ?: state.activeNumber
                .substringBefore("(")
                .trim()
                .ifBlank {
                    "Unknown Caller"
                }

    val activeExtension =
        rawActiveExtension

    val visibleParticipants =
        if (participantsExpanded) {
            state.conferenceParticipants
        } else {
            state.conferenceParticipants.take(4)
        }

    val hiddenParticipantCount =
        (state.conferenceParticipants.size - visibleParticipants.size)
            .coerceAtLeast(0)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(SIPCoreColors.DarkBlue)
                .statusBarsPadding()
                .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 10.dp,
                    bottom = 128.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ActiveCallTopBar(
                    status = state.status,
                    duration = formatDuration(state.callDurationSeconds),
                    onMinimize = onMinimize
                )
            }

            item {
                Spacer(Modifier.height(18.dp))

                Box(
                    modifier =
                        Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.sipcore_logo),
                        contentDescription = "SIPCore",
                        modifier = Modifier.size(58.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = activeName,
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                )

                if (activeExtension.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = "Ext. $activeExtension",
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = formatDuration(state.callDurationSeconds),
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (state.conferenceParticipants.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))

                    ConferenceParticipantSection(
                        participants = visibleParticipants,
                        totalCount = state.conferenceParticipants.size,
                        hiddenCount = hiddenParticipantCount,
                        expanded = participantsExpanded,
                        contacts = contacts,
                        onToggleExpanded = {
                            participantsExpanded = !participantsExpanded
                        },
                        onRemoveParticipant = onRemoveConferenceParticipant
                    )
                }
            }

            item {
                Spacer(Modifier.height(20.dp))

                ActiveCallControls(
                    muted = muted,
                    held = held,
                    speaker = speaker,
                    dialpadVisible = showDialpad,
                    onToggleMute = {
                        muted = !muted
                        onMute(muted)
                    },
                    onToggleSpeaker = {
                        speaker = !speaker
                        onSpeaker(speaker)
                    },
                    onToggleHold = {
                        held = !held
                        onHold(held)
                    },
                    onToggleDialpad = {
                        showDialpad = !showDialpad
                    }
                )
            }

            if (showDialpad) {
                item {
                    Spacer(Modifier.height(18.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors =
                            CardDefaults.cardColors(
                                containerColor = Color.White.copy(alpha = 0.08f)
                            )
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                        ) {
                            DtmfDialpad(
                                onDigitPressed = onSendDtmf
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        showContactPicker = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = SIPCoreColors.Primary
                        )
                ) {
                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = Color.White
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = "Add conference participant",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(SIPCoreColors.DarkBlue)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier =
                    Modifier
                        .size(72.dp)
                        .clickable {
                            onHangup()
                        },
                shape = CircleShape,
                color = SIPCoreColors.Danger
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.CallEnd,
                        contentDescription = "End call",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    }

    if (showContactPicker) {
        AlertDialog(
            onDismissRequest = {
                showContactPicker = false
                searchContact = ""
            },
            title = {
                Text("Add Conference Participant")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = searchContact,
                        onValueChange = {
                            searchContact = it
                        },
                        placeholder = {
                            Text("Search name, extension or company")
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (searchContact.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        searchContact = ""
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        textStyle =
                            TextStyle(
                                color = SIPCoreColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            ),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedTextColor = SIPCoreColors.TextPrimary,
                                unfocusedTextColor = SIPCoreColors.TextPrimary,
                                focusedPlaceholderColor = SIPCoreColors.TextSecondary,
                                unfocusedPlaceholderColor = SIPCoreColors.TextSecondary,
                                focusedBorderColor = SIPCoreColors.Primary,
                                unfocusedBorderColor = SIPCoreColors.Border,
                                cursorColor = SIPCoreColors.Primary
                            )
                    )

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp)
                    ) {
                        if (filteredContacts.isEmpty()) {
                            item {
                                Text(
                                    text = "No available contacts found.",
                                    color = SIPCoreColors.TextSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        items(
                            items = filteredContacts,
                            key = { contact ->
                                "${contact.companyName}_${contact.extension}"
                            }
                        ) { contact ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onAddConference(contact.extension)
                                            showContactPicker = false
                                            searchContact = ""
                                        }
                                        .padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ParticipantAvatar(
                                    name = contact.displayName.ifBlank {
                                        contact.extension
                                    },
                                    online = contact.isOnline,
                                    size = 44
                                )

                                Spacer(Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text =
                                            contact.displayName.ifBlank {
                                                contact.extension
                                            },
                                        fontWeight = FontWeight.Bold,
                                        color = SIPCoreColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text =
                                            buildString {
                                                append("Ext. ${contact.extension}")

                                                if (contact.companyName.isNotBlank()) {
                                                    append(" • ${contact.companyName}")
                                                }
                                            },
                                        color = SIPCoreColors.TextSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Add participant",
                                    tint = SIPCoreColors.Primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showContactPicker = false
                        searchContact = ""
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun ActiveCallTopBar(
    status: String,
    duration: String,
    onMinimize: () -> Unit
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = status.ifBlank { "Call in progress" },
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )

            Text(
                text = duration,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 12.sp
            )
        }

        TextButton(
            onClick = onMinimize
        ) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = "Minimize call",
                tint = Color.White
            )

            Spacer(Modifier.width(4.dp))

            Text(
                text = "Minimize",
                color = Color.White
            )
        }
    }
}

@Composable
private fun ActiveCallControls(
    muted: Boolean,
    held: Boolean,
    speaker: Boolean,
    dialpadVisible: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleDialpad: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                icon = Icons.Default.MicOff,
                label = if (muted) "Unmute" else "Mute",
                active = muted,
                onClick = onToggleMute
            )

            CallControlButton(
                icon = Icons.Default.VolumeUp,
                label = if (speaker) "Speaker Off" else "Speaker",
                active = speaker,
                onClick = onToggleSpeaker
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CallControlButton(
                icon = Icons.Default.Pause,
                label = if (held) "Resume" else "Hold",
                active = held,
                onClick = onToggleHold
            )

            CallControlButton(
                icon = Icons.Default.Dialpad,
                label = "Keypad",
                active = dialpadVisible,
                onClick = onToggleDialpad
            )
        }
    }
}

@Composable
private fun ConferenceParticipantSection(
    participants: List<String>,
    totalCount: Int,
    hiddenCount: Int,
    expanded: Boolean,
    contacts: List<ContactUi>,
    onToggleExpanded: () -> Unit,
    onRemoveParticipant: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.09f)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Conference",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "$totalCount participant${if (totalCount == 1) "" else "s"}",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.sp
                    )
                }

                if (totalCount > 4) {
                    TextButton(
                        onClick = onToggleExpanded
                    ) {
                        Text(
                            text =
                                if (expanded) {
                                    "Show less"
                                } else {
                                    "+$hiddenCount more"
                                },
                            color = Color.White
                        )

                        Icon(
                            imageVector =
                                if (expanded) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = 118.dp,
                            max =
                                if (expanded) {
                                    360.dp
                                } else {
                                    250.dp
                                }
                        ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = expanded
            ) {
                items(
                    items = participants,
                    key = { participant -> participant }
                ) { participant ->
                    ConferenceParticipantCard(
                        participant = participant,
                        contact =
                            contacts.firstOrNull { contact ->
                                participant.contains(
                                    contact.extension,
                                    ignoreCase = true
                                )
                            },
                        onRemove = {
                            onRemoveParticipant(participant)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConferenceParticipantCard(
    participant: String,
    contact: ContactUi?,
    onRemove: () -> Unit
) {
    val participantName =
        contact?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: participant.substringBefore("(").trim().ifBlank {
                participant
            }

    val participantExtension =
        contact?.extension
            ?.takeIf { it.isNotBlank() }
            ?: participant
                .substringAfter("(", "")
                .substringBefore(")", "")
                .trim()

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Box(
            modifier = Modifier.padding(10.dp)
        ) {
            IconButton(
                onClick = onRemove,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(30.dp)
            ) {
                Icon(
                    Icons.Default.CallEnd,
                    contentDescription = "Remove $participantName",
                    tint = SIPCoreColors.Danger,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ParticipantAvatar(
                    name = participantName,
                    online = true,
                    size = 44
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = participantName,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (participantExtension.isNotBlank()) {
                    Text(
                        text = "Ext. $participantExtension",
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "Connected",
                    color = SIPCoreColors.Success,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ParticipantAvatar(
    name: String,
    online: Boolean,
    size: Int
) {
    Box {
        Box(
            modifier =
                Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text =
                    name
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") {
                            it.take(1).uppercase()
                        }
                        .ifBlank { "?" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size / 3).sp
            )
        }

        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .size((size / 4).dp)
                    .clip(CircleShape)
                    .background(
                        if (online) {
                            SIPCoreColors.Success
                        } else {
                            Color.Gray
                        }
                    )
        )
    }
}


@Composable
fun DtmfDialpad(
    onDigitPressed: (String) -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { digit ->
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable {
                                onDigitPressed(digit)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digit,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(
                    if (active) SIPCoreColors.Primary
                    else Color.White.copy(alpha = 0.15f)
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp
        )
    }
}

@Composable
fun MessagesScreen(
    messages: List<ChatMessage>,
    onSendMessage: (String, String) -> Unit,
    onBack: () -> Unit
) {
    var to by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp)
    ) {
        Text("SIP MESSAGE", style = MaterialTheme.typography.headlineMedium)

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = to,
            onValueChange = { to = it },
            label = { Text("Extension") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Message") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (to.isNotBlank() && text.isNotBlank()) {
                        onSendMessage(to.trim(), text.trim())
                        text = ""
                    }
                }
            ) {
                Text("Send")
            }

            Button(onClick = onBack) {
                Text("Back")
            }
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            messages.reversed().forEach { msg ->
                Text(
                    text = if (msg.isMine)
                        "Me → ${msg.extension}: ${msg.body}"
                    else
                        "${msg.extension}: ${msg.body}",
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

fun buildHistorySubtitle(log: CallLogUi): String {

    val sdf = java.text.SimpleDateFormat(
        "dd MMM yyyy • hh:mm a",
        java.util.Locale.getDefault()
    )

    val time = sdf.format(java.util.Date(log.time))

    val duration =
        if (log.durationSeconds > 0)
            " • ${formatDuration(log.durationSeconds)}"
        else
            ""

    return "$time$duration"
}

@Composable
fun CallHistoryScreen(
    callLogs: List<CallLogUi>,
    contacts: List<ContactUi>,
    phoneContacts: List<PhoneContactUi>,
    resolvedExtensions:
    Map<String, ResolveExtensionResponse> =
        emptyMap(),
    onBack: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenContacts: () -> Unit,
    onCall: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDialer: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    fun callDisplayName(number: String): String {
        val cleanNumber = PhonebookNameResolver.dialableNumber(number)

        val contact = contacts.firstOrNull {
            it.extension.trim().equals(cleanNumber, ignoreCase = true)
        }

        if (
            contact != null &&
            contact.displayName.isNotBlank()
        ) {
            return PhonebookNameResolver.formatName(contact.displayName, cleanNumber)
        }

        val phonebookName = PhonebookNameResolver.findName(
            cleanNumber,
            phoneContacts
        )

        if (phonebookName != null) {
            return PhonebookNameResolver.formatName(phonebookName, cleanNumber)
        }

        val resolved =
            resolvedExtensions[
                cleanNumber.lowercase()
            ]

        return if (
            resolved != null &&
            resolved.exists &&
            resolved.name.isNotBlank()
        ) {
            "${resolved.name} ($cleanNumber)"
        } else {
            cleanNumber
        }
    }

    fun callExtension(number: String): String {
        return PhonebookNameResolver.dialableNumber(number)
    }

    fun normalizedCallTime(raw: Long): Long {
        if (raw <= 0L) return 0L

        return if (raw < 10_000_000_000L) {
            raw * 1000L
        } else {
            raw
        }
    }

    fun formatCallDate(time: Long): String {
        val safeTime = normalizedCallTime(time)

        if (safeTime <= 0L) {
            return "Unknown date"
        }

        val today = java.util.Calendar.getInstance()

        val callDate =
            java.util.Calendar.getInstance().apply {
                timeInMillis = safeTime
            }

        val yesterday =
            java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, -1)
            }

        return when {
            today.get(java.util.Calendar.YEAR) == callDate.get(java.util.Calendar.YEAR) &&
                    today.get(java.util.Calendar.DAY_OF_YEAR) == callDate.get(java.util.Calendar.DAY_OF_YEAR) ->
                "Today"

            yesterday.get(java.util.Calendar.YEAR) == callDate.get(java.util.Calendar.YEAR) &&
                    yesterday.get(java.util.Calendar.DAY_OF_YEAR) == callDate.get(java.util.Calendar.DAY_OF_YEAR) ->
                "Yesterday"

            else ->
                java.text.SimpleDateFormat(
                    "EEE, dd MMM yyyy",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(safeTime))
        }
    }

    val sortedLogs =
        callLogs
            .sortedByDescending {
                normalizedCallTime(it.time)
            }

    val groupedLogs =
        sortedLogs
            .groupBy {
                formatCallDate(it.time)
            }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        SipCoreHeader(onOpenDrawer = onOpenDrawer)

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Call History",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = SIPCoreColors.TextPrimary
                )

                Text(
                    text = "Recent inbound and outbound calls",
                    color = SIPCoreColors.TextSecondary
                )
            }

            if (callLogs.isNotEmpty()) {
                TextButton(
                    onClick = onClearHistory
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = SIPCoreColors.Danger
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = "Clear",
                        color = SIPCoreColors.Danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (callLogs.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(54.dp),
                                tint = SIPCoreColors.TextSecondary
                            )

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = "No call history yet",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = SIPCoreColors.TextPrimary
                            )

                            Text(
                                text = "Your completed and missed calls will appear here.",
                                color = SIPCoreColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            groupedLogs.forEach { (dateTitle, logsForDate) ->

                item(
                    key = "date-$dateTitle"
                ) {
                    Text(
                        text = dateTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SIPCoreColors.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp)
                    )
                }

                items(
                    items = logsForDate,
                    key = { log ->
                        "${log.number}-${log.time}-${log.isIncoming}-${log.isMissed}"
                    }
                ) { log ->

                    val displayName = callDisplayName(log.number)
                    val extension = callExtension(log.number)

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(3.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            log.isMissed -> Color(0xFFFFEBEE)
                                            log.isIncoming -> Color(0xFFE8F5E9)
                                            else -> Color(0xFFE3F2FD)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        log.isMissed -> Icons.Default.CallMissed
                                        log.isIncoming -> Icons.Default.CallReceived
                                        else -> Icons.Default.CallMade
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        log.isMissed -> SIPCoreColors.Danger
                                        log.isIncoming -> SIPCoreColors.Success
                                        else -> SIPCoreColors.Primary
                                    }
                                )
                            }

                            Spacer(Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    color = SIPCoreColors.TextPrimary,
                                    maxLines = 1
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = when {
                                        log.isMissed -> "Missed call"
                                        log.isIncoming -> "Incoming call"
                                        else -> "Outgoing call"
                                    },
                                    color = SIPCoreColors.TextSecondary
                                )

                                Spacer(Modifier.height(6.dp))

                                Text(
                                    text = buildHistorySubtitle(log),
                                    color = SIPCoreColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            IconButton(
                                onClick = {
                                    onCall(extension)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = null,
                                    tint = SIPCoreColors.Primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(80.dp))
            }
        }

        SIPCoreBottomNav(
            selected = Screen.CallHistory,
            onOpenDialer = onOpenDialer,
            onOpenContacts = onOpenContacts,
            onOpenMessages = onOpenMessages,
            onOpenHistory = {}
        )
    }
}


@Composable
fun SipCoreHeader(
    onOpenDrawer: () -> Unit = {}
) {
    val infinite = rememberInfiniteTransition(label = "menuHint")

    val arrowOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowOffset"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.sipcore_logo),
            contentDescription = "Open Menu",
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable { onOpenDrawer() }
        )

        Spacer(Modifier.width(10.dp))

//        Row(
//            modifier = Modifier
//                .offset(x = arrowOffset.dp)
//                .clickable { onOpenDrawer() },
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            Icon(
//                imageVector = Icons.Default.KeyboardArrowLeft,
//                contentDescription = null,
//                tint = SIPCoreColors.Primary,
//                modifier = Modifier.size(22.dp)
//            )
//
//            Text(
//                text = "Menu",
//                color = SIPCoreColors.Primary,
//                fontSize = 13.sp,
//                fontWeight = FontWeight.SemiBold
//            )
//        }
    }
}


@Composable
fun ConversationsScreen(
    conversations: List<ConversationUi>,
    contacts: List<ContactUi>,
    resolvedExtensions:
    Map<String, ResolveExtensionResponse> =
        emptyMap(),
    isLoading: Boolean = false,
    errorMessage: String = "",
    onOpenConversation: (String) -> Unit,
    onNewMessage: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    var search by remember {
        mutableStateOf("")
    }

    fun displayName(
        extension: String
    ): String {
        val contact =
            contacts.firstOrNull {
                it.extension.equals(
                    extension,
                    ignoreCase = true
                )
            }

        if (
            contact != null &&
            contact.displayName.isNotBlank()
        ) {
            return "${contact.displayName} ($extension)"
        }

        val resolved =
            resolvedExtensions[
                extension.trim().lowercase()
            ]

        return if (
            resolved != null &&
            resolved.exists &&
            resolved.name.isNotBlank()
        ) {
            "${resolved.name} ($extension)"
        } else {
            extension
        }
    }

    fun isAvailable(
        extension: String
    ): Boolean {
        val contact =
            contacts.firstOrNull {
                it.extension.equals(
                    extension,
                    ignoreCase = true
                )
            }

        if (contact != null) {
            return contact.isOnline
        }

        return resolvedExtensions[
            extension.trim().lowercase()
        ]?.isOnline == true
    }

    fun normalizedConversationTime(
        raw: Long
    ): Long {
        if (raw <= 0L) {
            return 0L
        }

        return if (raw < 10_000_000_000L) {
            raw * 1000L
        } else {
            raw
        }
    }

    fun formatConversationTime(
        raw: Long
    ): String {
        val normalized =
            normalizedConversationTime(raw)

        if (normalized <= 0L) {
            return ""
        }

        val messageDate =
            java.time.Instant
                .ofEpochMilli(normalized)
                .atZone(
                    java.time.ZoneId.systemDefault()
                )
                .toLocalDate()

        val today =
            java.time.LocalDate.now()

        val formatter =
            when {
                messageDate == today ->
                    java.time.format.DateTimeFormatter
                        .ofPattern("HH:mm")

                messageDate ==
                        today.minusDays(1) ->
                    null

                messageDate.year ==
                        today.year ->
                    java.time.format.DateTimeFormatter
                        .ofPattern("dd MMM")

                else ->
                    java.time.format.DateTimeFormatter
                        .ofPattern("dd MMM yyyy")
            }

        return when {
            messageDate ==
                    today.minusDays(1) ->
                "Yesterday"

            formatter != null ->
                java.time.Instant
                    .ofEpochMilli(normalized)
                    .atZone(
                        java.time.ZoneId.systemDefault()
                    )
                    .format(formatter)

            else -> ""
        }
    }

    val filtered =
        remember(
            conversations,
            contacts,
            search
        ) {
            conversations
                .filter { conversation ->
                    val name =
                        displayName(
                            conversation.extension
                        )

                    conversation.extension.contains(
                        search,
                        ignoreCase = true
                    ) ||
                            conversation.lastMessage.contains(
                                search,
                                ignoreCase = true
                            ) ||
                            name.contains(
                                search,
                                ignoreCase = true
                            )
                }
                .distinctBy {
                    it.extension.lowercase()
                }
                .sortedByDescending {
                    normalizedConversationTime(
                        it.lastMessageAt
                    )
                }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                SIPCoreColors.Background
            )
    ) {
        SipCoreHeader(
            onOpenDrawer = onOpenDrawer
        )

        Spacer(
            Modifier.height(18.dp)
        )

        OutlinedTextField(
            value = search,
            onValueChange = {
                search = it
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 20.dp
                ),
            placeholder = {
                Text(
                    "Search conversations..."
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    if (search.isNotBlank()) {
                        IconButton(
                            onClick = {
                                search = ""
                            }
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription =
                                    "Clear search"
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier =
                                    Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color =
                                    SIPCoreColors.Primary
                            )
                        } else {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription =
                                    "Refresh conversations",
                                tint =
                                    SIPCoreColors.Primary
                            )
                        }
                    }
                }
            },
            shape =
                RoundedCornerShape(18.dp),
            singleLine = true,
            textStyle = TextStyle(
                color =
                    SIPCoreColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight =
                    FontWeight.Medium
            ),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor =
                        SIPCoreColors.TextPrimary,
                    unfocusedTextColor =
                        SIPCoreColors.TextPrimary,
                    focusedPlaceholderColor =
                        SIPCoreColors.TextSecondary,
                    unfocusedPlaceholderColor =
                        SIPCoreColors.TextSecondary,
                    focusedBorderColor =
                        SIPCoreColors.Primary,
                    unfocusedBorderColor =
                        SIPCoreColors.Border,
                    cursorColor =
                        SIPCoreColors.Primary
                )
        )

        Spacer(
            Modifier.height(24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 20.dp
                ),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Column(
                modifier =
                    Modifier.weight(1f)
            ) {
                Text(
                    text = "Recent Chats",
                    fontSize = 30.sp,
                    fontWeight =
                        FontWeight.Bold,
                    color =
                        SIPCoreColors.TextPrimary
                )

                Text(
                    text =
                        "${conversations.size} conversation" +
                                if (conversations.size == 1) {
                                    ""
                                } else {
                                    "s"
                                },
                    fontSize = 13.sp,
                    color =
                        SIPCoreColors.TextSecondary
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier =
                        Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color =
                        SIPCoreColors.Primary
                )
            }
        }

        Spacer(
            Modifier.height(14.dp)
        )

        if (errorMessage.isNotBlank()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 20.dp
                    ),
                shape =
                    RoundedCornerShape(14.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            SIPCoreColors.Danger
                                .copy(alpha = 0.08f)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.Warning,
                        contentDescription = null,
                        tint =
                            SIPCoreColors.Danger
                    )

                    Spacer(
                        Modifier.width(8.dp)
                    )

                    Text(
                        text = errorMessage,
                        color =
                            SIPCoreColors.Danger,
                        fontSize = 13.sp,
                        modifier =
                            Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = onRefresh
                    ) {
                        Text("Retry")
                    }
                }
            }

            Spacer(
                Modifier.height(10.dp)
            )
        }

        Box(
            modifier =
                Modifier.weight(1f)
        ) {
            when {
                isLoading &&
                        conversations.isEmpty() -> {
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
                            CircularProgressIndicator(
                                color =
                                    SIPCoreColors.Primary
                            )

                            Spacer(
                                Modifier.height(12.dp)
                            )

                            Text(
                                text =
                                    "Loading all messages...",
                                color =
                                    SIPCoreColors.TextSecondary
                            )
                        }
                    }
                }

                filtered.isEmpty() -> {
                    Box(
                        modifier =
                            Modifier.fillMaxSize(),
                        contentAlignment =
                            Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                            modifier =
                                Modifier.padding(28.dp)
                        ) {
                            Icon(
                                imageVector =
                                    Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                tint =
                                    SIPCoreColors.Primary,
                                modifier =
                                    Modifier.size(48.dp)
                            )

                            Spacer(
                                Modifier.height(12.dp)
                            )

                            Text(
                                text =
                                    if (search.isBlank()) {
                                        "No conversations yet"
                                    } else {
                                        "No conversation found"
                                    },
                                color =
                                    SIPCoreColors.TextPrimary,
                                fontWeight =
                                    FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            Spacer(
                                Modifier.height(6.dp)
                            )

                            Text(
                                text =
                                    if (search.isBlank()) {
                                        "Tap compose to start a new conversation."
                                    } else {
                                        "Try another name, extension or message."
                                    },
                                color =
                                    SIPCoreColors.TextSecondary,
                                textAlign =
                                    TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier =
                            Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 100.dp
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(
                                12.dp
                            )
                    ) {
                        items(
                            items = filtered,
                            key = {
                                it.extension
                            }
                        ) { conversation ->
                            val available =
                                isAvailable(
                                    conversation.extension
                                )

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenConversation(
                                            conversation.extension
                                        )
                                    },
                                shape =
                                    RoundedCornerShape(
                                        20.dp
                                    ),
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            Color.White
                                    ),
                                elevation =
                                    CardDefaults.cardElevation(
                                        defaultElevation =
                                            3.dp
                                    )
                            ) {
                                Row(
                                    modifier =
                                        Modifier.padding(
                                            16.dp
                                        ),
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    Box {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(
                                                    CircleShape
                                                )
                                                .background(
                                                    Color(
                                                        0xFFDCEBFF
                                                    )
                                                ),
                                            contentAlignment =
                                                Alignment.Center
                                        ) {
                                            Text(
                                                text =
                                                    conversation
                                                        .extension
                                                        .takeLast(
                                                            2
                                                        )
                                                        .uppercase(),
                                                fontWeight =
                                                    FontWeight.Bold,
                                                fontSize = 20.sp,
                                                color =
                                                    SIPCoreColors.DarkBlue
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .align(
                                                    Alignment.BottomEnd
                                                )
                                                .size(14.dp)
                                                .clip(
                                                    CircleShape
                                                )
                                                .background(
                                                    if (available) {
                                                        SIPCoreColors.Success
                                                    } else {
                                                        Color.Gray
                                                    }
                                                )
                                        )
                                    }

                                    Spacer(
                                        Modifier.width(14.dp)
                                    )

                                    Column(
                                        modifier =
                                            Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text =
                                                    displayName(
                                                        conversation.extension
                                                    ),
                                                fontWeight =
                                                    FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color =
                                                    SIPCoreColors.TextPrimary,
                                                maxLines = 1,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                                modifier =
                                                    Modifier.weight(
                                                        1f
                                                    )
                                            )

                                            Text(
                                                text =
                                                    formatConversationTime(
                                                        conversation.lastMessageAt
                                                    ),
                                                color =
                                                    SIPCoreColors.TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }

                                        Spacer(
                                            Modifier.height(3.dp)
                                        )

                                        Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(
                                                        CircleShape
                                                    )
                                                    .background(
                                                        if (available) {
                                                            SIPCoreColors.Success
                                                        } else {
                                                            Color.Gray
                                                        }
                                                    )
                                            )

                                            Spacer(
                                                Modifier.width(5.dp)
                                            )

                                            Text(
                                                text =
                                                    if (available) {
                                                        "Available"
                                                    } else {
                                                        "Offline"
                                                    },
                                                color =
                                                    if (available) {
                                                        SIPCoreColors.Success
                                                    } else {
                                                        Color.Gray
                                                    },
                                                fontSize = 11.sp
                                            )
                                        }

                                        Spacer(
                                            Modifier.height(6.dp)
                                        )

                                        Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text =
                                                    conversation.lastMessage
                                                        .ifBlank {
                                                            "New message"
                                                        },
                                                color =
                                                    if (
                                                        conversation
                                                            .unreadCount >
                                                        0
                                                    ) {
                                                        SIPCoreColors.TextPrimary
                                                    } else {
                                                        SIPCoreColors.TextSecondary
                                                    },
                                                fontWeight =
                                                    if (
                                                        conversation
                                                            .unreadCount >
                                                        0
                                                    ) {
                                                        FontWeight.SemiBold
                                                    } else {
                                                        FontWeight.Normal
                                                    },
                                                maxLines = 1,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                                modifier =
                                                    Modifier.weight(
                                                        1f
                                                    )
                                            )

                                            if (
                                                conversation
                                                    .unreadCount >
                                                0
                                            ) {
                                                Spacer(
                                                    Modifier.width(
                                                        8.dp
                                                    )
                                                )

                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .defaultMinSize(
                                                                minWidth =
                                                                    28.dp,
                                                                minHeight =
                                                                    28.dp
                                                            )
                                                            .clip(
                                                                CircleShape
                                                            )
                                                            .background(
                                                                SIPCoreColors.Primary
                                                            )
                                                            .padding(
                                                                horizontal =
                                                                    8.dp,
                                                                vertical =
                                                                    4.dp
                                                            ),
                                                    contentAlignment =
                                                        Alignment.Center
                                                ) {
                                                    Text(
                                                        text =
                                                            if (
                                                                conversation
                                                                    .unreadCount >
                                                                99
                                                            ) {
                                                                "99+"
                                                            } else {
                                                                conversation
                                                                    .unreadCount
                                                                    .toString()
                                                            },
                                                        color =
                                                            Color.White,
                                                        fontSize =
                                                            11.sp,
                                                        fontWeight =
                                                            FontWeight.Bold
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
            }

            FloatingActionButton(
                onClick = onNewMessage,
                containerColor =
                    SIPCoreColors.Primary,
                contentColor =
                    Color.White,
                modifier = Modifier
                    .align(
                        Alignment.BottomEnd
                    )
                    .padding(
                        end = 28.dp,
                        bottom = 20.dp
                    )
            ) {
                Icon(
                    imageVector =
                        Icons.Default.Edit,
                    contentDescription =
                        "New message"
                )
            }
        }

        SIPCoreBottomNav(
            selected =
                Screen.Conversations,
            onOpenDialer =
                onOpenDialer,
            onOpenContacts =
                onOpenContacts,
            onOpenMessages = {},
            onOpenHistory =
                onOpenHistory
        )
    }

    /*
     * Conversations are cache-first. The Activity decides whether a
     * middleware refresh is actually stale enough to run.
     *
     * While this screen stays visible we simply ask for a refresh check
     * every 15 seconds. Leaving the screen cancels this coroutine.
     */
    LaunchedEffect(Unit) {
        while (true) {
            onRefresh()
            delay(15_000)
        }
    }
}


@Composable
private fun ChatLoadingSkeleton(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(16.dp),
        verticalArrangement =
            Arrangement.spacedBy(14.dp)
    ) {
        repeat(7) { index ->
            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                horizontalArrangement =
                    if (index % 2 == 0) {
                        Arrangement.Start
                    } else {
                        Arrangement.End
                    }
            ) {
                Box(
                    modifier = Modifier
                        .width(
                            if (index % 3 == 0) {
                                230.dp
                            } else {
                                170.dp
                            }
                        )
                        .height(
                            if (index % 3 == 0) {
                                62.dp
                            } else {
                                48.dp
                            }
                        )
                        .clip(
                            RoundedCornerShape(18.dp)
                        )
                        .background(
                            Color(0xFFE8EDF5)
                        )
                )
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ChatScreen(
    state: SipUiState,
    contacts: List<ContactUi>,
    resolvedExtensions:
    Map<String, ResolveExtensionResponse> =
        emptyMap(),
    messages: List<ChatMessage>,
    onSendMessage: (String, String) -> Unit,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onTyping: (String) -> Unit,
    onSendVoiceNote: (String, String) -> Unit,
    onSendAttachment: (String, String) -> Unit,
    onReactToMessage: (String, String) -> Unit,
    onDeleteMessageRemote: (String) -> Unit,
    onLoadConversation: (String) -> Unit,
    onPlayVoiceNote: (String) -> Unit,
    onStopVoiceNote: () -> Unit,
    isInitialLoading: Boolean = false,
    isLoadingOlder: Boolean = false,
    hasMoreOlder: Boolean = false,
    loadError: String = "",
    onLoadOlderMessages: () -> Unit = {},
    searchQuery: String = "",
    searchLoading: Boolean = false,
    searchResults: List<ChatMessageSearchResultDto> = emptyList(),
    searchError: String = "",
    searchHasMore: Boolean = false,
    onSearchQueryChange: (String) -> Unit = {},
    onLoadMoreSearchResults: () -> Unit = {},
    onOpenSearchResult: (ChatMessageSearchResultDto) -> Unit = {},
    playbackProgress: Float = 0f,
    voiceDurationText: String = "0:00"
) {
    var text by remember { mutableStateOf("") }
    var newRecipient by remember { mutableStateOf("") }
//    var text by remember(state.prefilledChatText) {
//        mutableStateOf(state.prefilledChatText)
//    }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var pendingVoicePath by remember { mutableStateOf("") }
    var showVoicePreview by remember { mutableStateOf(false) }

    //var localMessages by remember(messages) { mutableStateOf(messages) }
    var localMessages by remember {
        mutableStateOf<List<ChatMessage>>(emptyList())
    }

    /*
     * Prevents the same incoming message from producing repeated
     * read-receipt API calls during recomposition or message refresh.
     */
    val readReceiptInFlight = remember {
        mutableSetOf<String>()
    }

    val readReceiptCompleted = remember {
        mutableSetOf<String>()
    }

    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showMessageMenu by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var recipientFocused by remember { mutableStateOf(false) }
    var showVideoComingSoon by remember { mutableStateOf(false) }
    var showMessageSearch by remember { mutableStateOf(false) }

    val appContext = androidx.compose.ui.platform.LocalContext.current
    val recorder = remember { VoiceRecorder(appContext) }

    fun displayName(ext: String): String {
        val contact = contacts.firstOrNull { it.extension == ext }
        if (
            contact != null &&
            contact.displayName.isNotBlank()
        ) {
            return "${contact.displayName} ($ext)"
        }

        val resolved =
            resolvedExtensions[
                ext.trim().lowercase()
            ]

        return if (
            resolved != null &&
            resolved.exists &&
            resolved.name.isNotBlank()
        ) {
            "${resolved.name} ($ext)"
        } else {
            ext
        }
    }

    fun isAvailable(ext: String): Boolean {
        val contact =
            contacts.firstOrNull {
                it.extension.equals(
                    ext,
                    ignoreCase = true
                )
            }

        if (contact != null) {
            return contact.isOnline
        }

        return resolvedExtensions[
            ext.trim().lowercase()
        ]?.isOnline == true
    }

    fun isMediaMessage(body: String): Boolean {
        return body.startsWith("SIPCORE_MEDIA|")
    }

    fun mediaParts(body: String): List<String> {
        return body.split("|")
    }

    fun mediaType(body: String): String {
        return mediaParts(body).getOrNull(1) ?: "attachment"
    }

    fun mediaUrl(body: String): String {
        return mediaParts(body).getOrNull(2) ?: ""
    }

    fun mediaFileName(body: String): String {
        return mediaParts(body).getOrNull(3) ?: "Attachment"
    }

    fun isReplyMessage(body: String): Boolean {
        return body.startsWith("SIPCORE_REPLY|")
    }

    fun replyParts(body: String): List<String> {
        return body.split("|", limit = 4)
    }

    fun replyPreviewText(body: String): String {
        return replyParts(body).getOrNull(2) ?: ""
    }

    fun replyBody(body: String): String {
        return replyParts(body).getOrNull(3) ?: body
    }


    fun cleanFileName(name: String): String {
        val removedGuid = name.replace(
            Regex("^[a-fA-F0-9-]{20,}_?"),
            ""
        )

        return removedGuid
            .replace("upload_", "")
            .ifBlank { "Attachment" }
    }

    fun formatRecordingTime(seconds: Int): String {
        val min = seconds / 60
        val sec = seconds % 60
        return "%02d:%02d".format(min, sec)
    }

    fun normalizedMessageTime(raw: Long): Long {
        if (raw <= 0L) return 0L

        return if (raw < 10_000_000_000L) {
            raw * 1000L
        } else {
            raw
        }
    }

    fun formatMessageTime(time: Long): String {
        val safeTime = normalizedMessageTime(time)

        if (safeTime <= 0L) {
            return ""
        }

        return java.text.SimpleDateFormat(
            "HH:mm",
            java.util.Locale.getDefault()
        ).format(java.util.Date(safeTime))
    }

    fun formatMessageDate(time: Long): String {
        val safeTime = normalizedMessageTime(time)

        if (safeTime <= 0L) {
            return "Unknown date"
        }

        val today = java.util.Calendar.getInstance()

        val messageDate =
            java.util.Calendar.getInstance().apply {
                timeInMillis = safeTime
            }

        val yesterday =
            java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, -1)
            }

        return when {
            today.get(java.util.Calendar.YEAR) == messageDate.get(java.util.Calendar.YEAR) &&
                    today.get(java.util.Calendar.DAY_OF_YEAR) == messageDate.get(java.util.Calendar.DAY_OF_YEAR) ->
                "Today"

            yesterday.get(java.util.Calendar.YEAR) == messageDate.get(java.util.Calendar.YEAR) &&
                    yesterday.get(java.util.Calendar.DAY_OF_YEAR) == messageDate.get(java.util.Calendar.DAY_OF_YEAR) ->
                "Yesterday"

            else ->
                java.text.SimpleDateFormat(
                    "EEE, dd MMM yyyy",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(safeTime))
        }
    }

    fun isSameMessageDay(first: Long, second: Long): Boolean {
        val firstTime = normalizedMessageTime(first)
        val secondTime = normalizedMessageTime(second)

        if (firstTime <= 0L || secondTime <= 0L) {
            return false
        }

        val a =
            java.util.Calendar.getInstance().apply {
                timeInMillis = firstTime
            }

        val b =
            java.util.Calendar.getInstance().apply {
                timeInMillis = secondTime
            }

        return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
                a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
    }

    fun applyReaction(messageId: String, emoji: String) {
        localMessages = localMessages.map {
            if (it.id == messageId) it.copy(reaction = emoji) else it
        }
    }

    fun deleteLocalMessage(messageId: String) {
        localMessages = localMessages.map {
            if (it.id == messageId) it.copy(isDeleted = true) else it
        }
    }

    fun statusTicks(status: MessageStatus): String {
        return when (status) {
            MessageStatus.Sending -> "⏱"
            MessageStatus.Sent -> "✓"
            MessageStatus.Delivered -> "✓✓"
            MessageStatus.Read -> "✓✓"
            MessageStatus.Failed -> "!"
        }
    }

    fun isStableSipMessage(body: String): Boolean {
        return body.startsWith("SIPCORE_MSG|")
    }

    fun visibleBody(body: String): String {
        return if (isStableSipMessage(body)) {
            body.split("|", limit = 3).getOrNull(2) ?: body
        } else {
            body
        }
    }

    fun copyTextToClipboard(value: String) {
        val clipboard =
            appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText("SIPCore message", value)
        )

        Toast.makeText(appContext, "Copied", Toast.LENGTH_SHORT).show()
    }

    fun shareTextOut(value: String) {
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, value)
            }

        appContext.startActivity(
            Intent.createChooser(shareIntent, "Share message")
        )
    }

    fun openUrlSafely(url: String) {
        val finalUrl =
            if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "https://$url"
            }

        appContext.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
        )
    }

    fun messagePreview(msg: ChatMessage): String {
        if (msg.isDeleted) return "Deleted message"

        val body = visibleBody(msg.body)

        return when {
            isReplyMessage(body) -> replyBody(body).take(60)

            isMediaMessage(body) -> {
                val type = mediaType(body)
                if (type == "voice") "Voice note" else cleanFileName(mediaFileName(body))
            }

            isVoiceNote(body) -> "Voice note"
            isAttachment(body) -> "Attachment"
            else -> body.take(60)
        }
    }

    /*
     Use this for Copy and Share. messagePreview() is intentionally shortened
     for the reply banner, so it must not be used when the user requests the
     complete message.
     */
    fun fullMessageText(msg: ChatMessage): String {
        if (msg.isDeleted) return "This message was deleted"

        val body = visibleBody(msg.body)

        return when {
            isReplyMessage(body) ->
                replyBody(body)

            isMediaMessage(body) -> {
                val type = mediaType(body)
                val url = mediaUrl(body)
                val fileName = cleanFileName(mediaFileName(body))

                when (type.lowercase()) {
                    "voice" ->
                        if (url.isBlank()) "Voice note" else "Voice note\n$url"

                    else ->
                        buildString {
                            append(fileName)

                            if (url.isNotBlank()) {
                                append("\n")
                                append(url)
                            }
                        }
                }
            }

            isVoiceNote(body) ->
                voiceNotePath(body).ifBlank { "Voice note" }

            isAttachment(body) ->
                attachmentUri(body).ifBlank { "Attachment" }

            else ->
                body
        }
    }

    fun isProtocolMessage(body: String): Boolean {
        return body.startsWith("SIPCORE_DELIVERED|") ||
                body.startsWith("SIPCORE_READ|") ||
                body.startsWith("SIPCORE_DELETE|") ||
                body.startsWith("SIPCORE_REACTION|")
    }

    val extension = state.selectedConversation
    val activeExtension = extension.ifBlank { newRecipient.trim() }
    val activeAvailable =
        activeExtension.isNotBlank() && isAvailable(activeExtension)

    LaunchedEffect(messages, activeExtension) {
        localMessages =
            messages
                .filter {
                    it.extension == activeExtension
                }
                .sortedBy {
                    it.time
                }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0

            while (isRecording) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    val attachmentPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null && activeExtension.isNotBlank()) {
                onSendAttachment(activeExtension, uri.toString())
            }
        }

    val visibleMessages =
        localMessages
            .filter {
                it.extension == activeExtension
            }
            .filterNot {
                isProtocolMessage(it.body)
            }

    val incomingUnreadMessageIds =
        visibleMessages
            .asSequence()
            .filter { message ->
                !message.isMine &&
                        message.id.isNotBlank() &&
                        message.status != MessageStatus.Read &&
                        !message.isDeleted
            }
            .map { message ->
                message.id.trim()
            }
            .distinct()
            .sorted()
            .toList()

    /*
     * A conversation load already marks the initial remote page as read in
     * MainActivity. This effect additionally handles messages that arrive
     * while the ChatScreen is already open.
     *
     * The middleware endpoint is idempotent, but the local sets below still
     * prevent unnecessary duplicate requests caused by recomposition.
     */
    LaunchedEffect(
        activeExtension,
        state.extension,
        incomingUnreadMessageIds
    ) {
        val actorExtension =
            state.extension.trim()

        if (activeExtension.isBlank() ||
            actorExtension.isBlank() ||
            incomingUnreadMessageIds.isEmpty()
        ) {
            return@LaunchedEffect
        }

        incomingUnreadMessageIds.forEach { messageId ->
            if (messageId in readReceiptCompleted ||
                messageId in readReceiptInFlight
            ) {
                return@forEach
            }

            readReceiptInFlight.add(messageId)

            try {
                ApiClient.api.markMessageRead(
                    MessageStatusActionRequest(
                        messageId = messageId,
                        actorExtension = actorExtension
                    )
                )

                readReceiptCompleted.add(messageId)

                localMessages =
                    localMessages.map { message ->
                        if (message.id == messageId &&
                            !message.isMine
                        ) {
                            message.copy(
                                status = MessageStatus.Read
                            )
                        } else {
                            message
                        }
                    }

                Log.d(
                    "SIPCORE_READ_RECEIPT",
                    "Read receipt sent for messageId=$messageId"
                )
            } catch (exception: Exception) {
                /*
                 * Remove the message from the in-flight set so a later message
                 * refresh or recomposition can retry the failed receipt.
                 */
                Log.e(
                    "SIPCORE_READ_RECEIPT",
                    "Unable to send read receipt for messageId=$messageId",
                    exception
                )
            } finally {
                readReceiptInFlight.remove(messageId)
            }
        }
    }

    val listState = rememberLazyListState()

    var initialScrollCompleted by remember(
        activeExtension
    ) {
        mutableStateOf(false)
    }

    var previousOldestMessageId by remember(
        activeExtension
    ) {
        mutableStateOf<String?>(null)
    }

    var previousNewestMessageId by remember(
        activeExtension
    ) {
        mutableStateOf<String?>(null)
    }

    /*
     * Older-history paging must be triggered by the user's scroll position,
     * not by the loading flag changing back to false.
     *
     * Keeping isLoadingOlder OUT of the derived-state keys prevents this flow:
     *
     *   reach top -> load page -> loading=true -> loading=false
     *              -> automatically load another page -> repeat
     *
     * The next older page is requested only after the user scrolls away from
     * the threshold and returns to it.
     */
    val shouldLoadOlder by remember(
        listState,
        visibleMessages,
        hasMoreOlder,
        isInitialLoading
    ) {
        derivedStateOf {
            visibleMessages.isNotEmpty() &&
                    hasMoreOlder &&
                    !isInitialLoading &&
                    listState.firstVisibleItemIndex <= 2
        }
    }

    LaunchedEffect(
        shouldLoadOlder,
        activeExtension
    ) {
        if (
            shouldLoadOlder &&
            !isLoadingOlder
        ) {
            onLoadOlderMessages()
        }
    }

    LaunchedEffect(
        visibleMessages.firstOrNull()?.id,
        visibleMessages.lastOrNull()?.id,
        activeExtension
    ) {
        if (visibleMessages.isEmpty()) {
            initialScrollCompleted = false
            previousOldestMessageId = null
            previousNewestMessageId = null
            return@LaunchedEffect
        }

        val currentOldestId =
            visibleMessages.first().id

        val currentNewestId =
            visibleMessages.last().id

        if (!initialScrollCompleted) {
            listState.scrollToItem(
                visibleMessages.lastIndex
            )

            initialScrollCompleted = true
        } else {
            val oldOldestId =
                previousOldestMessageId

            val oldNewestId =
                previousNewestMessageId

            val olderMessagesWerePrepended =
                oldOldestId != null &&
                        currentOldestId != oldOldestId &&
                        currentNewestId == oldNewestId

            if (olderMessagesWerePrepended) {
                val anchorIndex =
                    visibleMessages.indexOfFirst {
                        it.id == oldOldestId
                    }

                if (anchorIndex >= 0) {
                    listState.scrollToItem(
                        anchorIndex
                    )
                }
            } else if (
                oldNewestId != null &&
                currentNewestId != oldNewestId
            ) {
                val lastVisible =
                    listState.layoutInfo
                        .visibleItemsInfo
                        .lastOrNull()
                        ?.index
                        ?: 0

                val userWasNearBottom =
                    lastVisible >=
                            visibleMessages.lastIndex - 3

                if (userWasNearBottom) {
                    listState.animateScrollToItem(
                        visibleMessages.lastIndex
                    )
                }
            }
        }

        previousOldestMessageId =
            currentOldestId

        previousNewestMessageId =
            currentNewestId
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, null)
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCEBFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeExtension.takeLast(2).ifBlank { "NM" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = SIPCoreColors.DarkBlue
                    )
                }

                if (activeExtension.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeAvailable)
                                    SIPCoreColors.Success
                                else
                                    Color.Gray
                            )
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (extension.isBlank()) {
                    Text(
                        text = "New Message",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = SIPCoreColors.TextPrimary
                    )

                    Spacer(Modifier.height(6.dp))

                    OutlinedTextField(
                        value = newRecipient,
                        onValueChange = {
                            newRecipient = it
                        },
                        placeholder = {
                            Text("Enter extension")
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    val wasFocused =
                                        recipientFocused

                                    recipientFocused =
                                        focusState.isFocused

                                    if (wasFocused && !focusState.isFocused) {
                                        val clean =
                                            newRecipient.trim()

                                        if (clean.isNotBlank()) {
                                            onLoadConversation(clean)
                                        }
                                    }
                                },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        textStyle = TextStyle(
                            color = SIPCoreColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SIPCoreColors.TextPrimary,
                            unfocusedTextColor = SIPCoreColors.TextPrimary,
                            focusedPlaceholderColor = SIPCoreColors.TextSecondary,
                            unfocusedPlaceholderColor = SIPCoreColors.TextSecondary,
                            focusedBorderColor = SIPCoreColors.Primary,
                            unfocusedBorderColor = SIPCoreColors.Border,
                            cursorColor = SIPCoreColors.Primary
                        )
                    )

                } else {
                    Text(
                        text = displayName(extension),
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = SIPCoreColors.TextPrimary,
                        maxLines = 1
                    )

                    val currentContact =
                        contacts.firstOrNull {
                            it.extension == activeExtension
                        }

                    val online =
                        currentContact?.isOnline == true

                    val statusText =
                        when {
                            currentContact == null ->
                                "Unknown"

                            !currentContact.status.equals(
                                "Active",
                                ignoreCase = true
                            ) ->
                                currentContact.status

                            online ->
                                "Online"

                            else ->
                                "Offline"
                        }

                    val statusColor =
                        when {
                            currentContact == null ->
                                Color.Gray

                            !currentContact.status.equals(
                                "Active",
                                ignoreCase = true
                            ) ->
                                Color.Red

                            online ->
                                SIPCoreColors.Success

                            else ->
                                Color.Gray
                        }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )

                        Spacer(Modifier.width(6.dp))

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 13.sp
                        )
                    }

                    if (state.typingExtension == extension) {
                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "typing...",
                            color = SIPCoreColors.Success,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    showMessageSearch =
                        !showMessageSearch

                    if (!showMessageSearch) {
                        onSearchQueryChange("")
                    }
                }
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription =
                        "Search messages",
                    tint =
                        SIPCoreColors.Primary
                )
            }

            IconButton(
                onClick = {
                    if (activeExtension.isNotBlank()) {
                        onCall()
                    }
                }
            ) {
                Icon(
                    Icons.Default.Call,
                    null,
                    tint = SIPCoreColors.Primary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = {
                        showVideoComingSoon = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Video calling coming soon",
                        tint = SIPCoreColors.Primary
                    )
                }

                Text(
                    text = "Soon",
                    fontSize = 10.sp,
                    color = SIPCoreColors.Primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showMessageSearch) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(
                        horizontal = 14.dp,
                        vertical = 8.dp
                    )
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange =
                        onSearchQueryChange,
                    modifier =
                        Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Search this conversation"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchLoading) {
                            CircularProgressIndicator(
                                modifier =
                                    Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else if (
                            searchQuery.isNotBlank()
                        ) {
                            IconButton(
                                onClick = {
                                    onSearchQueryChange("")
                                }
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription =
                                        "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color =
                            SIPCoreColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight =
                            FontWeight.Medium
                    ),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor =
                                SIPCoreColors.TextPrimary,
                            unfocusedTextColor =
                                SIPCoreColors.TextPrimary,
                            disabledTextColor =
                                SIPCoreColors.TextSecondary,
                            focusedContainerColor =
                                Color.White,
                            unfocusedContainerColor =
                                Color.White,
                            cursorColor =
                                SIPCoreColors.Primary,
                            focusedBorderColor =
                                SIPCoreColors.Primary,
                            unfocusedBorderColor =
                                SIPCoreColors.Border,
                            focusedPlaceholderColor =
                                SIPCoreColors.TextSecondary,
                            unfocusedPlaceholderColor =
                                SIPCoreColors.TextSecondary,
                            focusedLeadingIconColor =
                                SIPCoreColors.Primary,
                            unfocusedLeadingIconColor =
                                SIPCoreColors.TextSecondary,
                            focusedTrailingIconColor =
                                SIPCoreColors.TextSecondary,
                            unfocusedTrailingIconColor =
                                SIPCoreColors.TextSecondary
                        ),
                    shape =
                        RoundedCornerShape(16.dp)
                )

                if (searchError.isNotBlank()) {
                    Text(
                        text = searchError,
                        color =
                            SIPCoreColors.Danger,
                        fontSize = 12.sp,
                        modifier =
                            Modifier.padding(top = 6.dp)
                    )
                }

                if (
                    searchQuery.trim().length >= 2 &&
                    !searchLoading
                ) {
                    if (searchResults.isEmpty()) {
                        Text(
                            text =
                                "No matching messages found.",
                            color =
                                SIPCoreColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier =
                                Modifier.padding(
                                    vertical = 10.dp
                                )
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                items =
                                    searchResults,
                                key = {
                                    it.message.messageId
                                }
                            ) { result ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onOpenSearchResult(
                                                result
                                            )
                                        },
                                    shape =
                                        RoundedCornerShape(12.dp),
                                    color =
                                        Color(0xFFF5F8FC)
                                ) {
                                    Column(
                                        modifier =
                                            Modifier.padding(10.dp)
                                    ) {
                                        Text(
                                            text =
                                                result.message.body,
                                            maxLines = 2,
                                            overflow =
                                                TextOverflow.Ellipsis,
                                            color =
                                                SIPCoreColors.TextPrimary,
                                            fontSize = 13.sp
                                        )

                                        Text(
                                            text =
                                                formatMessageDate(
                                                    java.time.Instant
                                                        .parse(
                                                            result.message.sentAt
                                                        )
                                                        .toEpochMilli()
                                                ) +
                                                        " · " +
                                                        formatMessageTime(
                                                            java.time.Instant
                                                                .parse(
                                                                    result.message.sentAt
                                                                )
                                                                .toEpochMilli()
                                                        ),
                                            color =
                                                SIPCoreColors.TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }

                            if (searchHasMore) {
                                item(
                                    key =
                                        "load_more_search"
                                ) {
                                    TextButton(
                                        onClick =
                                            onLoadMoreSearchResults,
                                        modifier =
                                            Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Load more results"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (
            loadError.isNotBlank() &&
            visibleMessages.isNotEmpty()
        ) {
            Text(
                text = loadError,
                color = SIPCoreColors.Danger,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Color(0xFFFFF1F2)
                    )
                    .padding(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
            )
        }

        if (
            isInitialLoading &&
            visibleMessages.isEmpty()
        ) {
            ChatLoadingSkeleton(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                reverseLayout = false,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (
                    isLoadingOlder ||
                    hasMoreOlder
                ) {
                    item(
                        key =
                            "older_messages_loader"
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment =
                                Alignment.Center
                        ) {
                            if (isLoadingOlder) {
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier =
                                            Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color =
                                            SIPCoreColors.Primary
                                    )

                                    Spacer(
                                        Modifier.width(8.dp)
                                    )

                                    Text(
                                        text =
                                            "Loading older messages...",
                                        color =
                                            SIPCoreColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text(
                                    text =
                                        "Scroll up for older messages",
                                    color =
                                        SIPCoreColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = visibleMessages,
                    key = { _, msg ->
                        msg.id
                    }
                ) { index, msg ->

                    val previousMessage =
                        visibleMessages.getOrNull(index - 1)

                    val showDateHeader =
                        previousMessage == null ||
                                !isSameMessageDay(previousMessage.time, msg.time)

                    if (showDateHeader) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatMessageDate(msg.time),
                                fontSize = 12.sp,
                                color = SIPCoreColors.TextSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val isMine = msg.isMine
                    val displayBody = visibleBody(msg.body)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment =
                            if (isMine) Alignment.End else Alignment.Start
                    ) {
                        if (!isMine) {
                            Text(
                                text = displayName(
                                    msg.extension.ifBlank {
                                        activeExtension
                                    }
                                ),
                                fontSize = 12.sp,
                                color = SIPCoreColors.TextSecondary,
                                modifier = Modifier.padding(start = 4.dp),
                                maxLines = 1
                            )

                            Spacer(Modifier.height(4.dp))
                        }

                        Box(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        selectedMessage = msg
                                        showMessageMenu = true
                                    }
                                )
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = if (isMine) 20.dp else 6.dp,
                                        bottomEnd = if (isMine) 6.dp else 20.dp
                                    )
                                )
                                .background(
                                    if (isMine)
                                        SIPCoreColors.Primary
                                    else
                                        Color.White
                                )
                                .padding(14.dp)
                        ) {
                            if (msg.isDeleted) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint =
                                            if (isMine)
                                                Color.White.copy(alpha = 0.8f)
                                            else
                                                SIPCoreColors.TextSecondary
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        text = "This message was deleted",
                                        color =
                                            if (isMine)
                                                Color.White.copy(alpha = 0.8f)
                                            else
                                                SIPCoreColors.TextSecondary,
                                        fontSize = 15.sp,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                            } else {
                                Column {
                                    if (
                                        !msg.replyPreview.isNullOrBlank() ||
                                        isReplyMessage(msg.body)
                                    ) {
                                        val preview =
                                            msg.replyPreview ?: replyPreviewText(msg.body)

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isMine)
                                                        Color.White.copy(alpha = 0.16f)
                                                    else
                                                        Color(0xFFEFF4FB)
                                                )
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = preview,
                                                color =
                                                    if (isMine)
                                                        Color.White
                                                    else
                                                        SIPCoreColors.TextSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 2
                                            )
                                        }

                                        Spacer(Modifier.height(8.dp))
                                    }

                                    when {
                                        isMediaMessage(msg.body) -> {
                                            val type = mediaType(msg.body)
                                            val url = mediaUrl(msg.body)
                                            val fileName =
                                                cleanFileName(
                                                    mediaFileName(msg.body)
                                                )

                                            if (type == "voice") {
                                                var isPlaying by remember {
                                                    mutableStateOf(false)
                                                }

                                                Card(
                                                    shape = RoundedCornerShape(18.dp),
                                                    colors = CardDefaults.cardColors(
                                                        containerColor =
                                                            if (isMine)
                                                                SIPCoreColors.Primary
                                                            else
                                                                Color.White
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(
                                                                horizontal = 14.dp,
                                                                vertical = 12.dp
                                                            ),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        IconButton(
                                                            onClick = {
                                                                isPlaying = !isPlaying

                                                                if (isPlaying) {
                                                                    AudioPlayerHelper.play(url) {
                                                                        isPlaying = false
                                                                    }
                                                                } else {
                                                                    AudioPlayerHelper.stop()
                                                                }
                                                            }
                                                        ) {
                                                            Icon(
                                                                imageVector =
                                                                    if (isPlaying)
                                                                        Icons.Default.Pause
                                                                    else
                                                                        Icons.Default.PlayArrow,
                                                                contentDescription = null,
                                                                tint =
                                                                    if (isMine)
                                                                        Color.White
                                                                    else
                                                                        SIPCoreColors.Primary
                                                            )
                                                        }

                                                        Spacer(Modifier.width(10.dp))

                                                        Column(
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text(
                                                                text = "Voice note",
                                                                color =
                                                                    if (isMine)
                                                                        Color.White
                                                                    else
                                                                        SIPCoreColors.TextPrimary,
                                                                fontSize = 15.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )

                                                            Spacer(Modifier.height(8.dp))

                                                            if (isPlaying) {
                                                                LinearProgressIndicator(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(5.dp)
                                                                        .clip(RoundedCornerShape(50)),
                                                                    color =
                                                                        if (isMine)
                                                                            Color.White
                                                                        else
                                                                            SIPCoreColors.Primary,
                                                                    trackColor =
                                                                        if (isMine)
                                                                            Color.White.copy(alpha = 0.25f)
                                                                        else
                                                                            SIPCoreColors.Primary.copy(alpha = 0.15f)
                                                                )
                                                            } else {
                                                                LinearProgressIndicator(
                                                                    progress = { 0f },
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(5.dp)
                                                                        .clip(RoundedCornerShape(50)),
                                                                    color =
                                                                        if (isMine)
                                                                            Color.White
                                                                        else
                                                                            SIPCoreColors.Primary,
                                                                    trackColor =
                                                                        if (isMine)
                                                                            Color.White.copy(alpha = 0.25f)
                                                                        else
                                                                            SIPCoreColors.Primary.copy(alpha = 0.15f)
                                                                )
                                                            }

                                                            Spacer(Modifier.height(6.dp))

                                                            Text(
                                                                text = "Tap play to listen",
                                                                color =
                                                                    if (isMine)
                                                                        Color.White.copy(alpha = 0.75f)
                                                                    else
                                                                        SIPCoreColors.TextSecondary,
                                                                fontSize = 12.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            AttachmentHelper.open(
                                                                appContext,
                                                                url
                                                            )
                                                        },
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(
                                                                if (isMine)
                                                                    Color.White.copy(alpha = 0.16f)
                                                                else
                                                                    Color(0xFFE6F0FF)
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Default.AttachFile,
                                                            contentDescription = null,
                                                            tint =
                                                                if (isMine)
                                                                    Color.White
                                                                else
                                                                    SIPCoreColors.Primary
                                                        )
                                                    }

                                                    Spacer(Modifier.width(10.dp))

                                                    Column(
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            text = fileName,
                                                            color =
                                                                if (isMine)
                                                                    Color.White
                                                                else
                                                                    SIPCoreColors.TextPrimary,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2
                                                        )

                                                        Text(
                                                            text = "Tap to open",
                                                            color =
                                                                if (isMine)
                                                                    Color.White.copy(alpha = 0.75f)
                                                                else
                                                                    SIPCoreColors.TextSecondary,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        isVoiceNote(msg.body) -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        AudioPlayerHelper.play(
                                                            voiceNotePath(msg.body)
                                                        )
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint =
                                                            if (isMine)
                                                                Color.White
                                                            else
                                                                SIPCoreColors.Primary
                                                    )
                                                }

                                                Text(
                                                    text = "Voice note",
                                                    color =
                                                        if (isMine)
                                                            Color.White
                                                        else
                                                            SIPCoreColors.TextPrimary,
                                                    fontSize = 17.sp
                                                )
                                            }
                                        }

                                        isAttachment(msg.body) -> {
                                            val uri = attachmentUri(msg.body)

                                            Column(
                                                modifier = Modifier.clickable {
                                                    AttachmentHelper.open(
                                                        appContext,
                                                        uri
                                                    )
                                                }
                                            ) {
                                                if (isImageAttachment(msg.body)) {
                                                    AsyncImage(
                                                        model = uri,
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .widthIn(max = 260.dp)
                                                            .heightIn(max = 220.dp)
                                                            .clip(
                                                                RoundedCornerShape(14.dp)
                                                            ),
                                                        contentScale = ContentScale.Crop
                                                    )

                                                    Spacer(Modifier.height(8.dp))
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.AttachFile,
                                                        contentDescription = null,
                                                        tint =
                                                            if (isMine)
                                                                Color.White
                                                            else
                                                                SIPCoreColors.Primary
                                                    )

                                                    Spacer(Modifier.width(8.dp))

                                                    Text(
                                                        text =
                                                            if (isImageAttachment(msg.body))
                                                                "Open image"
                                                            else
                                                                "Open attachment",
                                                        color =
                                                            if (isMine)
                                                                Color.White
                                                            else
                                                                SIPCoreColors.TextPrimary,
                                                        fontSize = 17.sp
                                                    )
                                                }
                                            }
                                        }

                                        isReplyMessage(msg.body) -> {
                                            Text(
                                                text = replyBody(msg.body),
                                                color =
                                                    if (isMine)
                                                        Color.White
                                                    else
                                                        SIPCoreColors.TextPrimary,
                                                fontSize = 17.sp
                                            )
                                        }

                                        else -> {
                                            LinkifiedMessageText(
                                                text = displayBody,
                                                isMine = isMine,
                                                onOpenUrl = { openUrlSafely(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!msg.reaction.isNullOrBlank() && !msg.isDeleted) {
                            Text(
                                text = msg.reaction,
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 16.sp
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatMessageTime(msg.time),
                                fontSize = 11.sp,
                                color = SIPCoreColors.TextSecondary
                            )

                            if (msg.isMine) {
                                Spacer(Modifier.width(4.dp))

                                Text(
                                    text = statusTicks(msg.status),
                                    fontSize = 12.sp,
                                    color =
                                        if (msg.status == MessageStatus.Read)
                                            SIPCoreColors.Primary
                                        else
                                            SIPCoreColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

        }

        if (replyingTo != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(SIPCoreColors.Primary)
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Replying to",
                        color = SIPCoreColors.Primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    Text(
                        text = messagePreview(replyingTo!!),
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = {
                        replyingTo = null
                    }
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = null,
                        tint = SIPCoreColors.TextSecondary
                    )
                }
            }
        }

        if (isRecording) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFEBEE)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = null,
                            tint = SIPCoreColors.Danger
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = "Recording... ${formatRecordingTime(recordingSeconds)}",
                            color = SIPCoreColors.Danger,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = SIPCoreColors.Danger
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(
                onClick = {
                    if (activeExtension.isBlank()) {
                        return@IconButton
                    }

                    if (!isRecording) {
                        recorder.start()
                        recordingSeconds = 0
                        isRecording = true
                    } else {
                        val file = recorder.stop()
                        isRecording = false

                        if (file != null) {
                            pendingVoicePath = file.absolutePath
                            showVoicePreview = true
                        }
                    }
                }
            ) {
                Icon(
                    imageVector =
                        if (isRecording)
                            Icons.Default.Stop
                        else
                            Icons.Default.Mic,
                    contentDescription = null,
                    tint =
                        if (isRecording)
                            SIPCoreColors.Danger
                        else
                            SIPCoreColors.TextSecondary
                )
            }

            IconButton(
                onClick = {
                    if (activeExtension.isNotBlank()) {
                        attachmentPicker.launch("*/*")
                    }
                }
            ) {
                Icon(
                    Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = SIPCoreColors.TextSecondary
                )
            }

            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    onTyping(activeExtension)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp, max = 104.dp),
                placeholder = {
                    Text(
                        if (activeExtension.isBlank())
                            "Enter extension above first"
                        else
                            "Type a message..."
                    )
                },
                shape = RoundedCornerShape(28.dp),
                minLines = 1,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Default
                ),
                textStyle = TextStyle(
                    color = SIPCoreColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SIPCoreColors.TextPrimary,
                    unfocusedTextColor = SIPCoreColors.TextPrimary,
                    focusedPlaceholderColor = SIPCoreColors.TextSecondary,
                    unfocusedPlaceholderColor = SIPCoreColors.TextSecondary,
                    focusedBorderColor = SIPCoreColors.Primary,
                    unfocusedBorderColor = SIPCoreColors.Border,
                    cursorColor = SIPCoreColors.Primary
                )
            )

            Spacer(Modifier.width(10.dp))

            val canSend =
                text.isNotBlank() &&
                        activeExtension.isNotBlank()

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (canSend)
                            SIPCoreColors.Primary
                        else
                            SIPCoreColors.TextSecondary.copy(alpha = 0.55f)
                    )
                    .clickable(enabled = canSend) {
                        val clean = text.trim()

                        if (clean.isNotBlank() && activeExtension.isNotBlank()) {
                            val outgoing =
                                if (replyingTo != null) {
                                    "SIPCORE_REPLY|${replyingTo!!.id}|${messagePreview(replyingTo!!)}|$clean"
                                } else {
                                    clean
                                }

                            onSendMessage(activeExtension, outgoing)
                            text = ""
                            replyingTo = null
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Send,
                    null,
                    tint = Color.White
                )
            }
        }
    }

    if (showVoicePreview && pendingVoicePath.isNotBlank()) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text("Send voice note?")
            },
            text = {
                Column {
                    Text(
                        text = "Recording length: ${formatRecordingTime(recordingSeconds)}",
                        color = SIPCoreColors.TextSecondary
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            AudioPlayerHelper.play(pendingVoicePath)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Preview")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val path = pendingVoicePath

                        if (path.isNotBlank() && activeExtension.isNotBlank()) {
                            onSendVoiceNote(activeExtension, path)
                            pendingVoicePath = ""
                            recordingSeconds = 0
                            showVoicePreview = false
                        }
                    }
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingVoicePath = ""
                        recordingSeconds = 0
                        showVoicePreview = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMessageMenu && selectedMessage != null) {
        AlertDialog(
            onDismissRequest = {
                showMessageMenu = false
            },
            title = {
                Text("Message options")
            },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            replyingTo = selectedMessage
                            showMessageMenu = false
                        }
                    ) {
                        Icon(Icons.Default.Reply, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reply")
                    }

                    Row {
                        listOf("👍", "❤️", "😂", "🔥", "👏").forEach { emoji ->
                            Text(
                                text = emoji,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF0F3F8))
                                    .clickable {
                                        selectedMessage?.let {
                                            applyReaction(it.id, emoji)

                                            onReactToMessage(
                                                it.id,
                                                emoji
                                            )
                                        }

                                        showMessageMenu = false
                                    }
                                    .padding(10.dp),
                                fontSize = 22.sp
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            selectedMessage?.let {
                                copyTextToClipboard(fullMessageText(it))
                            }

                            showMessageMenu = false
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Copy")
                    }

                    TextButton(
                        onClick = {
                            selectedMessage?.let {
                                shareTextOut(fullMessageText(it))
                            }

                            showMessageMenu = false
                        }
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share outside SIPCore")
                    }

                    TextButton(
                        onClick = {
                            selectedMessage?.let {
                                deleteLocalMessage(it.id)
                            }

                            showMessageMenu = false
                        }
                    ) {
                        Icon(Icons.Default.Delete, null, tint = SIPCoreColors.Danger)
                        Spacer(Modifier.width(8.dp))
                        Text("Delete for me", color = SIPCoreColors.Danger)
                    }

                    if (selectedMessage?.isMine == true) {
                        TextButton(
                            onClick = {
                                selectedMessage?.let {
                                    deleteLocalMessage(it.id)

                                    onDeleteMessageRemote(it.id)
                                }

                                showMessageMenu = false
                            }
                        ) {
                            Icon(
                                Icons.Default.DeleteForever,
                                null,
                                tint = SIPCoreColors.Danger
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                "Delete for everyone",
                                color = SIPCoreColors.Danger
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        showMessageMenu = false
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showVideoComingSoon) {
        AlertDialog(
            onDismissRequest = {
                showVideoComingSoon = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            },
            title = {
                Text("Video Calling")
            },
            text = {
                Text(
                    text = "Video calling is currently under development and will be available in a future SIPCore release."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVideoComingSoon = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun LinkifiedMessageText(
    text: String,
    isMine: Boolean,
    onOpenUrl: (String) -> Unit
) {
    val urlRegex =
        Regex("""((https?://)?([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(/[^\s]*)?)""")

    val matches = urlRegex.findAll(text).toList()

    if (matches.isEmpty()) {
        Text(
            text = text,
            color = if (isMine) Color.White else SIPCoreColors.TextPrimary,
            fontSize = 17.sp
        )
        return
    }

    val annotatedText =
        buildAnnotatedString {
            var lastIndex = 0

            matches.forEach { match ->
                append(text.substring(lastIndex, match.range.first))

                val url = match.value

                pushStringAnnotation(
                    tag = "URL",
                    annotation = url
                )

                withStyle(
                    SpanStyle(
                        color = if (isMine) Color.White else SIPCoreColors.Primary,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(url)
                }

                pop()
                lastIndex = match.range.last + 1
            }

            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }

    ClickableText(
        text = annotatedText,
        style = TextStyle(
            color = if (isMine) Color.White else SIPCoreColors.TextPrimary,
            fontSize = 17.sp
        ),
        onClick = { offset ->
            annotatedText
                .getStringAnnotations("URL", offset, offset)
                .firstOrNull()
                ?.let {
                    onOpenUrl(it.item)
                }
        }
    )
}

@Composable
fun ProfileScreen(
    state: SipUiState,
    creators: List<WorkTaskCreatorDto>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOpenDrawer: () -> Unit = {}
)  {
    val extension =
        state.extension.ifBlank { "Not logged in" }

    val companyName =
        state.companyName.ifBlank { "No company assigned" }

    val displayName =
        state.displayName.ifBlank { "SIPCore User" }

    val creatorRecord =
        creators.firstOrNull {
            it.extensionNumber.trim()
                .equals(state.extension.trim(), ignoreCase = true)
        }

    val workDeskAccess =
        when {
            creatorRecord?.isActive == true &&
                    creatorRecord.canCreateTasks -> {
                "Creator"
            }

            state.companyId > 0 -> {
                "Self Task Only"
            }

            else -> {
                "No WorkDesk Access"
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
    ) {
        SipCoreHeader(onOpenDrawer = onOpenDrawer)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 22.dp, bottom = 30.dp)
        ) {
            Text(
                text = "Profile",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = SIPCoreColors.DarkBlue
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Manage your SIPCore identity and account information.",
                fontSize = 14.sp,
                color = SIPCoreColors.TextSecondary
            )

            Spacer(Modifier.height(22.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SIPCoreColors.Primary
                ),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = extension
                                .takeLast(2)
                                .ifBlank { "SC" },
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = displayName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "Extension $extension",
                        fontSize = 15.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Spacer(Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = companyName,
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = 7.dp
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Account Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SIPCoreColors.DarkBlue
                    )

                    Spacer(Modifier.height(14.dp))

                    ProfileInfoRow("Name", displayName)
                    ProfileInfoRow("Extension", extension)
                    ProfileInfoRow("Company", companyName)
                    ProfileInfoRow("Domain", "softworks-us.net")
                    ProfileInfoRow("Status", state.status.ifBlank { "Unknown" })
                    ProfileInfoRow("Product", "SIPCore Softphone")
                }
            }

            Spacer(Modifier.height(18.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Workspace",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SIPCoreColors.DarkBlue
                    )

                    Spacer(Modifier.height(14.dp))

                    ProfileInfoRow(
                        "WorkDesk Access",
                        workDeskAccess
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Back to Dialer",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = SIPCoreColors.Danger
                ),
                border = BorderStroke(
                    1.dp,
                    SIPCoreColors.Danger
                )
            ) {
                Text(
                    text = "Logout",
                    color = SIPCoreColors.Danger,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ProfileInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = SIPCoreColors.TextSecondary
        )

        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = SIPCoreColors.TextPrimary
        )
    }
}


@Composable
fun ContactsScreen(
    contacts: List<ContactUi>,
    phoneContacts: List<PhoneContactUi>,
    onBack: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenHistory: () -> Unit,
    onCallContact: (String) -> Unit,
    onMessageContact: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onCreateContact: (String, String) -> Unit,
    onOpenDrawer: () -> Unit = {}
) {
    var search by remember {
        mutableStateOf("")
    }

    var selectedTab by remember {
        mutableStateOf(ContactsTab.SIPCORE)
    }

    var showCreateContact by remember {
        mutableStateOf(false)
    }

    var newName by remember {
        mutableStateOf("")
    }

    var newExtension by remember {
        mutableStateOf("")
    }

    val cleanSearch =
        search.trim()

    // ---------------------------------------------------------
    // SIPCORE CONTACT FILTERING
    // ---------------------------------------------------------

    val filteredSipCoreContacts =
        remember(
            contacts,
            cleanSearch
        ) {
            contacts.filter { contact ->

                cleanSearch.isBlank() ||

                        contact.displayName.contains(
                            cleanSearch,
                            ignoreCase = true
                        ) ||

                        contact.extension.contains(
                            cleanSearch,
                            ignoreCase = true
                        ) ||

                        contact.companyName.contains(
                            cleanSearch,
                            ignoreCase = true
                        ) ||

                        contact.status.contains(
                            cleanSearch,
                            ignoreCase = true
                        )
            }
        }

    val myCompanyContacts =
        remember(
            filteredSipCoreContacts
        ) {
            filteredSipCoreContacts
                .filter { contact ->
                    !contact.isExternal
                }
                .sortedWith(
                    compareBy(
                        {
                            it.displayName
                                .lowercase()
                        },
                        {
                            it.extension
                                .lowercase()
                        }
                    )
                )
        }

    val externalContacts =
        remember(
            filteredSipCoreContacts
        ) {
            filteredSipCoreContacts
                .filter { contact ->
                    contact.isExternal
                }
                .groupBy { contact ->

                    contact.companyName
                        .trim()
                        .ifBlank {
                            "External Company"
                        }
                }
                .toSortedMap(
                    String.CASE_INSENSITIVE_ORDER
                )
        }

    // ---------------------------------------------------------
    // PHONEBOOK FILTERING
    // ---------------------------------------------------------

    val filteredPhoneContacts =
        remember(
            phoneContacts,
            cleanSearch
        ) {
            phoneContacts
                .filter { contact ->

                    cleanSearch.isBlank() ||

                            contact.displayName.contains(
                                cleanSearch,
                                ignoreCase = true
                            ) ||

                            contact.phoneNumber.contains(
                                cleanSearch,
                                ignoreCase = true
                            ) ||

                            contact.normalizedNumber.contains(
                                cleanSearch,
                                ignoreCase = true
                            )
                }
                .sortedWith(
                    compareBy(
                        {
                            it.displayName
                                .lowercase()
                        },
                        {
                            it.phoneNumber
                        }
                    )
                )
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    SIPCoreColors.Background
                )
    ) {

        // -----------------------------------------------------
        // HEADER
        // -----------------------------------------------------

        SipCoreHeader(
            onOpenDrawer =
                onOpenDrawer
        )

        Spacer(
            modifier =
                Modifier.height(18.dp)
        )

        // -----------------------------------------------------
        // PAGE TITLE
        // -----------------------------------------------------

        ContactsTitleSection(
            contactCount =
                if (
                    selectedTab ==
                    ContactsTab.SIPCORE
                ) {
                    contacts.size
                } else {
                    phoneContacts.size
                },

            onCreateContact = {

                // Creating contacts remains a SIPCore action.
                // Phonebook modifications are intentionally
                // not handled from this screen.
                selectedTab =
                    ContactsTab.SIPCORE

                newName = ""
                newExtension = ""
                showCreateContact = true
            }
        )

        Spacer(
            modifier =
                Modifier.height(16.dp)
        )

        // -----------------------------------------------------
        // CONTACT SOURCE SWITCHER
        // -----------------------------------------------------

        ContactsSourceSelector(
            selectedTab =
                selectedTab,

            sipCoreCount =
                contacts.size,

            phonebookCount =
                phoneContacts.size,

            onSelectSipCore = {
                selectedTab =
                    ContactsTab.SIPCORE

                search = ""
            },

            onSelectPhonebook = {
                selectedTab =
                    ContactsTab.PHONEBOOK

                search = ""
            }
        )

        Spacer(
            modifier =
                Modifier.height(16.dp)
        )

        // -----------------------------------------------------
        // SEARCH
        // -----------------------------------------------------

        ContactsSearchField(
            value =
                search,

            onValueChange = {
                search = it
            }
        )

        Spacer(
            modifier =
                Modifier.height(18.dp)
        )

        // -----------------------------------------------------
        // LIST
        // -----------------------------------------------------

        LazyColumn(
            modifier =
                Modifier.weight(1f),

            contentPadding =
                PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 20.dp
                ),

            verticalArrangement =
                Arrangement.spacedBy(
                    12.dp
                )
        ) {

            // =================================================
            // SIPCORE TAB
            // =================================================

            if (
                selectedTab ==
                ContactsTab.SIPCORE
            ) {

                if (
                    filteredSipCoreContacts
                        .isEmpty()
                ) {
                    item(
                        key =
                            "sipcore-empty"
                    ) {
                        EmptyContactsCard(
                            searchText =
                                cleanSearch
                        )
                    }
                }

                // ---------------------------------------------
                // MY COMPANY
                // ---------------------------------------------

                if (
                    myCompanyContacts
                        .isNotEmpty()
                ) {

                    item(
                        key =
                            "my-company-title"
                    ) {
                        ContactSectionTitle(
                            title =
                                "My Company",

                            contactCount =
                                myCompanyContacts.size,

                            isExternal =
                                false
                        )
                    }

                    items(
                        items =
                            myCompanyContacts,

                        key = { contact ->

                            buildString {
                                append(
                                    "internal-"
                                )

                                append(
                                    contact.companyId
                                )

                                append("-")

                                append(
                                    contact.extension
                                )
                            }
                        }
                    ) { contact ->

                        ContactCard(
                            contact =
                                contact,

                            onCallContact = {
                                    extension ->

                                if (
                                    contact.canCall &&
                                    extension.isNotBlank()
                                ) {
                                    onCallContact(
                                        extension.trim()
                                    )
                                }
                            },

                            onMessageContact = {
                                    extension ->

                                if (
                                    contact.canMessage &&
                                    extension.isNotBlank()
                                ) {
                                    onMessageContact(
                                        extension.trim()
                                    )
                                }
                            }
                        )
                    }
                }

                // ---------------------------------------------
                // FEDERATED / EXTERNAL COMPANIES
                // ---------------------------------------------

                externalContacts
                    .forEach {
                            (
                                companyName,
                                companyContacts
                            ) ->

                        item(
                            key =
                                "company-$companyName"
                        ) {
                            ContactSectionTitle(
                                title =
                                    companyName,

                                contactCount =
                                    companyContacts.size,

                                isExternal =
                                    true
                            )
                        }

                        items(
                            items =
                                companyContacts
                                    .sortedWith(
                                        compareBy(
                                            {
                                                it.displayName
                                                    .lowercase()
                                            },
                                            {
                                                it.extension
                                                    .lowercase()
                                            }
                                        )
                                    ),

                            key = { contact ->

                                buildString {
                                    append(
                                        "external-"
                                    )

                                    append(
                                        companyName
                                    )

                                    append("-")

                                    append(
                                        contact.companyId
                                    )

                                    append("-")

                                    append(
                                        contact.extension
                                    )
                                }
                            }
                        ) { contact ->

                            ContactCard(
                                contact =
                                    contact,

                                onCallContact = {
                                        extension ->

                                    if (
                                        contact.canCall &&
                                        extension.isNotBlank()
                                    ) {
                                        onCallContact(
                                            extension.trim()
                                        )
                                    }
                                },

                                onMessageContact = {
                                        extension ->

                                    if (
                                        contact.canMessage &&
                                        extension.isNotBlank()
                                    ) {
                                        onMessageContact(
                                            extension.trim()
                                        )
                                    }
                                }
                            )
                        }
                    }
            }

            // =================================================
            // PHONEBOOK TAB
            // =================================================

            if (
                selectedTab ==
                ContactsTab.PHONEBOOK
            ) {

                item(
                    key =
                        "phonebook-heading"
                ) {
                    PhonebookSectionHeader(
                        contactCount =
                            filteredPhoneContacts.size
                    )
                }

                if (
                    filteredPhoneContacts
                        .isEmpty()
                ) {

                    item(
                        key =
                            "phonebook-empty"
                    ) {
                        PhonebookEmptyCard(
                            searchText =
                                cleanSearch
                        )
                    }

                } else {

                    items(
                        items =
                            filteredPhoneContacts,

                        key = { contact ->

                            buildString {
                                append(
                                    "phone-"
                                )

                                append(
                                    contact.id
                                )

                                append("-")

                                append(
                                    contact.phoneNumber
                                )
                            }
                        }
                    ) { contact ->

                        PhoneContactCard(
                            contact =
                                contact,

                            onCall = {
                                    number ->

                                val callableNumber =
                                    normalizePhonebookNumber(
                                        number
                                    )

                                if (
                                    callableNumber
                                        .isNotBlank()
                                ) {
                                    onCallContact(
                                        callableNumber
                                    )
                                }
                            }
                        )
                    }
                }
            }

            item(
                key =
                    "contacts-bottom-space"
            ) {
                Spacer(
                    modifier =
                        Modifier.height(
                            70.dp
                        )
                )
            }
        }

        // -----------------------------------------------------
        // BOTTOM NAV
        // -----------------------------------------------------

        SIPCoreBottomNav(
            selected =
                Screen.Contacts,

            onOpenDialer =
                onBack,

            onOpenContacts = {},

            onOpenMessages =
                onOpenMessages,

            onOpenHistory =
                onOpenHistory
        )
    }

    // ---------------------------------------------------------
    // CREATE SIPCORE CONTACT
    // ---------------------------------------------------------

    if (
        showCreateContact
    ) {

        CreateContactDialog(
            name =
                newName,

            extension =
                newExtension,

            onNameChange = {
                newName = it
            },

            onExtensionChange = {
                newExtension = it
            },

            onConfirm = {

                val cleanName =
                    newName.trim()

                val cleanExtension =
                    newExtension.trim()

                if (
                    cleanName.isNotBlank() &&
                    cleanExtension.isNotBlank()
                ) {

                    onCreateContact(
                        cleanExtension,
                        cleanName
                    )

                    newName = ""
                    newExtension = ""

                    showCreateContact =
                        false
                }
            },

            onDismiss = {

                newName = ""
                newExtension = ""

                showCreateContact =
                    false
            }
        )
    }
}


// =============================================================
// CONTACT SOURCE
// =============================================================

private enum class ContactsTab {
    SIPCORE,
    PHONEBOOK
}


// =============================================================
// SOURCE SELECTOR
// =============================================================

@Composable
private fun ContactsSourceSelector(
    selectedTab: ContactsTab,
    sipCoreCount: Int,
    phonebookCount: Int,
    onSelectSipCore: () -> Unit,
    onSelectPhonebook: () -> Unit
) {

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 20.dp
                ),

        shape =
            RoundedCornerShape(
                20.dp
            ),

        colors =
            CardDefaults.cardColors(
                containerColor =
                    Color.White
            ),

        elevation =
            CardDefaults.cardElevation(
                defaultElevation =
                    2.dp
            )
    ) {

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(6.dp),

            horizontalArrangement =
                Arrangement.spacedBy(
                    6.dp
                )
        ) {

            ContactsSourceButton(
                title =
                    "SIPCore",

                subtitle =
                    "$sipCoreCount contacts",

                icon =
                    Icons.Default.Business,

                selected =
                    selectedTab ==
                            ContactsTab.SIPCORE,

                onClick =
                    onSelectSipCore,

                modifier =
                    Modifier.weight(1f)
            )

            ContactsSourceButton(
                title =
                    "Phonebook",

                subtitle =
                    "$phonebookCount contacts",

                icon =
                    Icons.Default.Contacts,

                selected =
                    selectedTab ==
                            ContactsTab.PHONEBOOK,

                onClick =
                    onSelectPhonebook,

                modifier =
                    Modifier.weight(1f)
            )
        }
    }
}


// =============================================================
// SOURCE BUTTON
// =============================================================

@Composable
private fun ContactsSourceButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    Surface(
        modifier =
            modifier
                .clip(
                    RoundedCornerShape(
                        16.dp
                    )
                )
                .clickable {
                    onClick()
                },

        shape =
            RoundedCornerShape(
                16.dp
            ),

        color =
            if (selected) {
                SIPCoreColors.Primary
            } else {
                Color.Transparent
            }
    ) {

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 12.dp
                    ),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Box(
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(
                            CircleShape
                        )
                        .background(
                            if (selected) {
                                Color.White
                                    .copy(
                                        alpha =
                                            0.16f
                                    )
                            } else {
                                SIPCoreColors.Primary
                                    .copy(
                                        alpha =
                                            0.10f
                                    )
                            }
                        ),

                contentAlignment =
                    Alignment.Center
            ) {

                Icon(
                    imageVector =
                        icon,

                    contentDescription =
                        null,

                    tint =
                        if (selected) {
                            Color.White
                        } else {
                            SIPCoreColors.Primary
                        },

                    modifier =
                        Modifier.size(
                            21.dp
                        )
                )
            }

            Spacer(
                modifier =
                    Modifier.width(
                        10.dp
                    )
            )

            Column(
                modifier =
                    Modifier.weight(1f)
            ) {

                Text(
                    text =
                        title,

                    color =
                        if (selected) {
                            Color.White
                        } else {
                            SIPCoreColors.TextPrimary
                        },

                    fontWeight =
                        FontWeight.Bold,

                    fontSize =
                        14.sp,

                    maxLines =
                        1
                )

                Spacer(
                    modifier =
                        Modifier.height(
                            2.dp
                        )
                )

                Text(
                    text =
                        subtitle,

                    color =
                        if (selected) {
                            Color.White
                                .copy(
                                    alpha =
                                        0.72f
                                )
                        } else {
                            SIPCoreColors.TextSecondary
                        },

                    fontSize =
                        11.sp,

                    maxLines =
                        1,

                    overflow =
                        TextOverflow.Ellipsis
                )
            }
        }
    }
}


// =============================================================
// PHONEBOOK SECTION HEADER
// =============================================================

@Composable
private fun PhonebookSectionHeader(
    contactCount: Int
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(
                18.dp
            ),

        colors =
            CardDefaults.cardColors(
                containerColor =
                    SIPCoreColors.Primary
                        .copy(
                            alpha =
                                0.07f
                        )
            )
    ) {

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 13.dp
                    ),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Box(
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(
                            CircleShape
                        )
                        .background(
                            SIPCoreColors.Primary
                                .copy(
                                    alpha =
                                        0.13f
                                )
                        ),

                contentAlignment =
                    Alignment.Center
            ) {

                Icon(
                    imageVector =
                        Icons.Default.ContactPhone,

                    contentDescription =
                        null,

                    tint =
                        SIPCoreColors.Primary,

                    modifier =
                        Modifier.size(
                            22.dp
                        )
                )
            }

            Spacer(
                modifier =
                    Modifier.width(
                        12.dp
                    )
            )

            Column(
                modifier =
                    Modifier.weight(1f)
            ) {

                Text(
                    text =
                        "Phone Contacts",

                    color =
                        SIPCoreColors.TextPrimary,

                    fontWeight =
                        FontWeight.Bold,

                    fontSize =
                        15.sp
                )

                Text(
                    text =
                        "$contactCount contact${if (contactCount == 1) "" else "s"} available",

                    color =
                        SIPCoreColors.TextSecondary,

                    fontSize =
                        12.sp
                )
            }
        }
    }
}


// =============================================================
// PHONE CONTACT CARD
// =============================================================

@Composable
fun PhoneContactCard(
    contact: PhoneContactUi,
    onCall: (String) -> Unit
) {

    val cleanName =
        contact.displayName
            .trim()
            .ifBlank {
                contact.phoneNumber
            }

    val callableNumber =
        contact.normalizedNumber
            .trim()
            .ifBlank {
                normalizePhonebookNumber(
                    contact.phoneNumber
                )
            }

    Card(
        modifier =
            Modifier
                .fillMaxWidth(),

        shape =
            RoundedCornerShape(
                20.dp
            ),

        colors =
            CardDefaults.cardColors(
                containerColor =
                    Color.White
            ),

        elevation =
            CardDefaults.cardElevation(
                defaultElevation =
                    2.dp
            )
    ) {

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 14.dp
                    ),

            verticalAlignment =
                Alignment.CenterVertically
        ) {

            // -------------------------------------------------
            // AVATAR
            // -------------------------------------------------

            Box(
                modifier =
                    Modifier
                        .size(50.dp)
                        .clip(
                            CircleShape
                        )
                        .background(
                            SIPCoreColors.Primary
                                .copy(
                                    alpha =
                                        0.11f
                                )
                        ),

                contentAlignment =
                    Alignment.Center
            ) {

                Text(
                    text =
                        phoneContactInitials(
                            cleanName
                        ),

                    color =
                        SIPCoreColors.Primary,

                    fontWeight =
                        FontWeight.Bold,

                    fontSize =
                        16.sp
                )
            }

            Spacer(
                modifier =
                    Modifier.width(
                        13.dp
                    )
            )

            // -------------------------------------------------
            // NAME + NUMBER
            // -------------------------------------------------

            Column(
                modifier =
                    Modifier.weight(
                        1f
                    )
            ) {

                Text(
                    text =
                        cleanName,

                    color =
                        SIPCoreColors.TextPrimary,

                    fontWeight =
                        FontWeight.Bold,

                    fontSize =
                        15.sp,

                    maxLines =
                        1,

                    overflow =
                        TextOverflow.Ellipsis
                )

                Spacer(
                    modifier =
                        Modifier.height(
                            4.dp
                        )
                )

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector =
                            Icons.Default.Phone,

                        contentDescription =
                            null,

                        tint =
                            SIPCoreColors.TextSecondary,

                        modifier =
                            Modifier.size(
                                14.dp
                            )
                    )

                    Spacer(
                        modifier =
                            Modifier.width(
                                5.dp
                            )
                    )

                    Text(
                        text =
                            contact.phoneNumber,

                        color =
                            SIPCoreColors.TextSecondary,

                        fontSize =
                            13.sp,

                        maxLines =
                            1,

                        overflow =
                            TextOverflow.Ellipsis
                    )
                }

                Spacer(
                    modifier =
                        Modifier.height(
                            3.dp
                        )
                )

                Text(
                    text =
                        "Call through SIPCore",

                    color =
                        SIPCoreColors.Primary,

                    fontSize =
                        11.sp,

                    fontWeight =
                        FontWeight.Medium
                )
            }

            Spacer(
                modifier =
                    Modifier.width(
                        8.dp
                    )
            )

            // -------------------------------------------------
            // CALL BUTTON
            // -------------------------------------------------

            Surface(
                modifier =
                    Modifier
                        .size(
                            46.dp
                        )
                        .clickable(
                            enabled =
                                callableNumber
                                    .isNotBlank()
                        ) {

                            if (
                                callableNumber
                                    .isNotBlank()
                            ) {
                                onCall(
                                    callableNumber
                                )
                            }
                        },

                shape =
                    CircleShape,

                color =
                    SIPCoreColors.Success
                        .copy(
                            alpha =
                                0.13f
                        )
            ) {

                Box(
                    contentAlignment =
                        Alignment.Center
                ) {

                    Icon(
                        imageVector =
                            Icons.Default.Call,

                        contentDescription =
                            "Call $cleanName",

                        tint =
                            SIPCoreColors.Success,

                        modifier =
                            Modifier.size(
                                22.dp
                            )
                    )
                }
            }
        }
    }
}


// =============================================================
// EMPTY PHONEBOOK
// =============================================================

@Composable
private fun PhonebookEmptyCard(
    searchText: String
) {

    Card(
        modifier =
            Modifier.fillMaxWidth(),

        shape =
            RoundedCornerShape(
                22.dp
            ),

        colors =
            CardDefaults.cardColors(
                containerColor =
                    Color.White
            )
    ) {

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        28.dp
                    ),

            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {

            Box(
                modifier =
                    Modifier
                        .size(
                            66.dp
                        )
                        .clip(
                            CircleShape
                        )
                        .background(
                            SIPCoreColors.Primary
                                .copy(
                                    alpha =
                                        0.08f
                                )
                        ),

                contentAlignment =
                    Alignment.Center
            ) {

                Icon(
                    imageVector =
                        Icons.Default.ContactPhone,

                    contentDescription =
                        null,

                    tint =
                        SIPCoreColors.Primary,

                    modifier =
                        Modifier.size(
                            32.dp
                        )
                )
            }

            Spacer(
                modifier =
                    Modifier.height(
                        14.dp
                    )
            )

            Text(
                text =
                    if (
                        searchText.isBlank()
                    ) {
                        "No phone contacts available"
                    } else {
                        "No phone contacts found"
                    },

                color =
                    SIPCoreColors.TextPrimary,

                fontWeight =
                    FontWeight.Bold,

                fontSize =
                    16.sp,

                textAlign =
                    TextAlign.Center
            )

            Spacer(
                modifier =
                    Modifier.height(
                        6.dp
                    )
            )

            Text(
                text =
                    if (
                        searchText.isBlank()
                    ) {
                        "Allow SIPCore to access your phone contacts to call saved mobile numbers."
                    } else {
                        "No phonebook contact matches \"$searchText\"."
                    },

                color =
                    SIPCoreColors.TextSecondary,

                fontSize =
                    13.sp,

                textAlign =
                    TextAlign.Center
            )
        }
    }
}


// =============================================================
// PHONE NUMBER NORMALIZATION
// =============================================================

private fun normalizePhonebookNumber(
    number: String
): String {

    val clean =
        number
            .trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
            .replace(".", "")

    if (
        clean.isBlank()
    ) {
        return ""
    }

    /*
     * Keep + for international numbers because your
     * FreeSWITCH outbound dialplan can normalize +234,
     * 234 and Nigerian 0-prefixed numbers.
     */
    return buildString {

        clean.forEachIndexed {
                index,
                character ->

            when {
                character.isDigit() -> {
                    append(
                        character
                    )
                }

                character == '+' &&
                        index == 0 -> {

                    append("+")
                }
            }
        }
    }
}


// =============================================================
// CONTACT INITIALS
// =============================================================

private fun phoneContactInitials(
    name: String
): String {

    val parts =
        name
            .trim()
            .split(
                Regex("\\s+")
            )
            .filter {
                it.isNotBlank()
            }

    if (
        parts.isEmpty()
    ) {
        return "?"
    }

    return when {

        parts.size >= 2 -> {

            buildString {
                append(
                    parts[0]
                        .first()
                        .uppercaseChar()
                )

                append(
                    parts[1]
                        .first()
                        .uppercaseChar()
                )
            }
        }

        else -> {

            parts[0]
                .take(2)
                .uppercase()
        }
    }
}


@Composable
private fun ContactCard(
    contact: ContactUi,
    onCallContact: (String) -> Unit,
    onMessageContact: (String) -> Unit
) {
    val cleanDisplayName =
        contact.displayName
            .trim()
            .ifBlank {
                "Extension ${contact.extension}"
            }

    val cleanExtension =
        contact.extension
            .trim()
            .ifBlank {
                "Not available"
            }

    val cleanCompanyName =
        contact.companyName
            .trim()
            .ifBlank {
                if (contact.isExternal) {
                    "External Company"
                } else {
                    "My Company"
                }
            }

    /*
     * Use the same presence value used by ConversationsScreen.
     *
     * Do not infer presence from status values such as:
     * Registered, Active or Available.
     */
    val isOnline =
        contact.canViewPresence &&
                contact.isOnline

    val presenceStatus =
        when {
            !contact.canViewPresence ->
                "Presence hidden"

            isOnline ->
                "Online"

            else ->
                "Offline"
        }

    Card(
        modifier =
            Modifier.fillMaxWidth(),
        shape =
            RoundedCornerShape(22.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = Color.White
            ),
        elevation =
            CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                verticalAlignment =
                    Alignment.Top
            ) {
                ContactAvatar(
                    displayName =
                        cleanDisplayName,
                    isOnline =
                        isOnline
                )

                Spacer(
                    modifier =
                        Modifier.width(12.dp)
                )

                Column(
                    modifier =
                        Modifier.weight(1f),
                    verticalArrangement =
                        Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text =
                            cleanDisplayName,
                        color =
                            SIPCoreColors.TextPrimary,
                        fontSize =
                            17.sp,
                        fontWeight =
                            FontWeight.Bold,
                        maxLines =
                            2,
                        overflow =
                            TextOverflow.Ellipsis,
                        lineHeight =
                            21.sp
                    )

                    ContactInformationLine(
                        icon =
                            Icons.Default.Business,
                        text =
                            cleanCompanyName,
                        maxLines =
                            2
                    )

                    ContactInformationLine(
                        icon =
                            Icons.Default.Person,
                        text =
                            "Extension: $cleanExtension",
                        maxLines =
                            1
                    )
                }

                Spacer(
                    modifier =
                        Modifier.width(8.dp)
                )

                ContactStatusBadge(
                    status =
                        presenceStatus,
                    isOnline =
                        isOnline
                )
            }

            Spacer(
                modifier =
                    Modifier.height(14.dp)
            )

            HorizontalDivider(
                color =
                    SIPCoreColors.Border.copy(
                        alpha = 0.7f
                    )
            )

            Spacer(
                modifier =
                    Modifier.height(12.dp)
            )

            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onCallContact(
                            contact.extension
                        )
                    },
                    enabled =
                        contact.canCall,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(
                                min = 46.dp
                            ),
                    shape =
                        RoundedCornerShape(15.dp),
                    contentPadding =
                        PaddingValues(
                            horizontal = 10.dp,
                            vertical = 10.dp
                        ),
                    colors =
                        ButtonDefaults
                            .outlinedButtonColors(
                                contentColor =
                                    SIPCoreColors.Primary,
                                disabledContentColor =
                                    SIPCoreColors
                                        .TextSecondary
                                        .copy(
                                            alpha = 0.45f
                                        )
                            )
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.Phone,
                        contentDescription =
                            null,
                        modifier =
                            Modifier.size(18.dp)
                    )

                    Spacer(
                        modifier =
                            Modifier.width(7.dp)
                    )

                    Text(
                        text =
                            "Call",
                        fontWeight =
                            FontWeight.SemiBold,
                        maxLines =
                            1
                    )
                }

                Button(
                    onClick = {
                        onMessageContact(
                            contact.extension
                        )
                    },
                    enabled =
                        contact.canMessage,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(
                                min = 46.dp
                            ),
                    shape =
                        RoundedCornerShape(15.dp),
                    contentPadding =
                        PaddingValues(
                            horizontal = 10.dp,
                            vertical = 10.dp
                        ),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                SIPCoreColors.Primary,
                            contentColor =
                                Color.White,
                            disabledContainerColor =
                                SIPCoreColors.Border,
                            disabledContentColor =
                                SIPCoreColors.TextSecondary
                        )
                ) {
                    Icon(
                        imageVector =
                            Icons.Default.Chat,
                        contentDescription =
                            null,
                        modifier =
                            Modifier.size(18.dp)
                    )

                    Spacer(
                        modifier =
                            Modifier.width(7.dp)
                    )

                    Text(
                        text =
                            "Message",
                        fontWeight =
                            FontWeight.SemiBold,
                        maxLines =
                            1
                    )
                }
            }

            if (
                !contact.canCall ||
                !contact.canMessage
            ) {
                Spacer(
                    modifier =
                        Modifier.height(8.dp)
                )

                Text(
                    text =
                        contactPermissionText(
                            contact = contact
                        ),
                    color =
                        SIPCoreColors.TextSecondary,
                    fontSize =
                        11.sp,
                    lineHeight =
                        15.sp,
                    maxLines =
                        2,
                    overflow =
                        TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ContactAvatar(
    displayName: String,
    isOnline: Boolean
) {
    val initials =
        displayName
            .trim()
            .split(
                Regex("\\s+")
            )
            .filter {
                it.isNotBlank()
            }
            .take(2)
            .joinToString("") {
                it.take(1)
                    .uppercase()
            }
            .ifBlank {
                "?"
            }

    Box {
        Box(
            modifier =
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        SIPCoreColors.Primary.copy(
                            alpha = 0.12f
                        )
                    ),
            contentAlignment =
                Alignment.Center
        ) {
            Text(
                text =
                    initials,
                color =
                    SIPCoreColors.Primary,
                fontWeight =
                    FontWeight.Bold,
                fontSize =
                    17.sp
            )
        }

        Box(
            modifier =
                Modifier
                    .align(
                        Alignment.BottomEnd
                    )
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(2.dp)
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            if (isOnline) {
                                SIPCoreColors.Success
                            } else {
                                Color.Gray
                            }
                        )
            )
        }
    }
}

@Composable
private fun ContactStatusBadge(
    status: String,
    isOnline: Boolean
) {
    val statusColor =
        if (isOnline) {
            SIPCoreColors.Success
        } else {
            Color.Gray
        }

    val backgroundColor =
        if (isOnline) {
            SIPCoreColors.Success.copy(
                alpha = 0.12f
            )
        } else {
            Color.Gray.copy(
                alpha = 0.12f
            )
        }

    Surface(
        shape =
            RoundedCornerShape(50),
        color =
            backgroundColor
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = 9.dp,
                    vertical = 6.dp
                ),
            verticalAlignment =
                Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier =
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            statusColor
                        )
            )

            Text(
                text =
                    status,
                color =
                    statusColor,
                fontSize =
                    11.sp,
                fontWeight =
                    FontWeight.SemiBold,
                maxLines =
                    1
            )
        }
    }
}

@Composable
private fun ContactInformationLine(
    icon: ImageVector,
    text: String,
    maxLines: Int
) {
    Row(
        verticalAlignment =
            Alignment.Top
    ) {
        Icon(
            imageVector =
                icon,
            contentDescription =
                null,
            tint =
                SIPCoreColors.TextSecondary,
            modifier =
                Modifier
                    .padding(
                        top = 1.dp
                    )
                    .size(15.dp)
        )

        Spacer(
            modifier =
                Modifier.width(6.dp)
        )

        Text(
            text =
                text,
            color =
                SIPCoreColors.TextSecondary,
            fontSize =
                13.sp,
            lineHeight =
                17.sp,
            maxLines =
                maxLines,
            overflow =
                TextOverflow.Ellipsis
        )
    }
}

private fun contactPermissionText(
    contact: ContactUi
): String {
    return when {
        !contact.canCall &&
                !contact.canMessage ->
            "Calling and messaging are not enabled for this contact."

        !contact.canCall ->
            "Calling is not enabled for this contact."

        !contact.canMessage ->
            "Messaging is not enabled for this contact."

        else ->
            ""
    }
}


@Composable
private fun ContactsTitleSection(
    contactCount: Int,
    onCreateContact: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement =
            Arrangement.SpaceBetween,
        verticalAlignment =
            Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Contacts",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color =
                    SIPCoreColors.TextPrimary,
                maxLines = 1,
                overflow =
                    TextOverflow.Ellipsis
            )

            Spacer(
                modifier = Modifier.height(3.dp)
            )

            Text(
                text =
                    "$contactCount internal and related company contacts",
                color =
                    SIPCoreColors.TextSecondary,
                fontSize = 14.sp,
                maxLines = 2,
                overflow =
                    TextOverflow.Ellipsis
            )
        }

        Spacer(
            modifier = Modifier.width(14.dp)
        )

        FloatingActionButton(
            onClick = onCreateContact,
            containerColor =
                SIPCoreColors.Primary,
            modifier = Modifier.size(54.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector =
                    Icons.Default.PersonAdd,
                contentDescription =
                    "Create contact",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun ContactsSearchField(
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        placeholder = {
            Text(
                text =
                    "Search contacts, extensions or companies...",
                maxLines = 1,
                overflow =
                    TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector =
                    Icons.Default.Search,
                contentDescription = null
            )
        },
        shape = RoundedCornerShape(18.dp),
        singleLine = true,
        textStyle = TextStyle(
            color =
                SIPCoreColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        ),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor =
                    SIPCoreColors.TextPrimary,
                unfocusedTextColor =
                    SIPCoreColors.TextPrimary,
                focusedPlaceholderColor =
                    SIPCoreColors.TextSecondary,
                unfocusedPlaceholderColor =
                    SIPCoreColors.TextSecondary,
                focusedBorderColor =
                    SIPCoreColors.Primary,
                unfocusedBorderColor =
                    SIPCoreColors.Border,
                cursorColor =
                    SIPCoreColors.Primary,
                focusedLeadingIconColor =
                    SIPCoreColors.Primary,
                unfocusedLeadingIconColor =
                    SIPCoreColors.TextSecondary
            )
    )
}

@Composable
private fun ContactSectionTitle(
    title: String,
    contactCount: Int,
    isExternal: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = 10.dp,
                bottom = 2.dp
            ),
        verticalAlignment =
            Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color =
                if (isExternal) {
                    Color(0xFFEFF4FF)
                } else {
                    Color(0xFFE8F7EF)
                }
        ) {
            Icon(
                imageVector =
                    if (isExternal) {
                        Icons.Default.Apartment
                    } else {
                        Icons.Default.Business
                    },
                contentDescription = null,
                tint =
                    if (isExternal) {
                        SIPCoreColors.Primary
                    } else {
                        Color(0xFF168653)
                    },
                modifier = Modifier
                    .padding(9.dp)
                    .size(18.dp)
            )
        }

        Spacer(
            modifier = Modifier.width(10.dp)
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color =
                    SIPCoreColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow =
                    TextOverflow.Ellipsis
            )

            Text(
                text =
                    if (isExternal) {
                        "Related company"
                    } else {
                        "Internal directory"
                    },
                color =
                    SIPCoreColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(
            modifier = Modifier.width(8.dp)
        )

        Surface(
            shape = RoundedCornerShape(50),
            color =
                SIPCoreColors.Primary.copy(
                    alpha = 0.10f
                )
        ) {
            Text(
                text = contactCount.toString(),
                color =
                    SIPCoreColors.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    horizontal = 10.dp,
                    vertical = 6.dp
                )
            )
        }
    }
}



@Composable
private fun EmptyContactsCard(
    searchText: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector =
                    Icons.Default.Search,
                contentDescription = null,
                tint =
                    SIPCoreColors.TextSecondary,
                modifier = Modifier.size(38.dp)
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Text(
                text = "No contacts found",
                color =
                    SIPCoreColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                modifier = Modifier.height(5.dp)
            )

            Text(
                text =
                    if (searchText.isBlank()) {
                        "No contacts are available in your company directory."
                    } else {
                        "No contact matches “$searchText”."
                    },
                color =
                    SIPCoreColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun CreateContactDialog(
    name: String,
    extension: String,
    onNameChange: (String) -> Unit,
    onExtensionChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val canSave =
        name.trim().isNotBlank() &&
                extension.trim().isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text(
                text = "Create Contact",
                color =
                    SIPCoreColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = {
                        Text("Name")
                    },
                    placeholder = {
                        Text("e.g. John Doe")
                    },
                    singleLine = true,
                    modifier =
                        Modifier.fillMaxWidth(),
                    shape =
                        RoundedCornerShape(16.dp),
                    textStyle = TextStyle(
                        color =
                            SIPCoreColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight =
                            FontWeight.Medium
                    ),
                    colors =
                        OutlinedTextFieldDefaults
                            .colors(
                                focusedTextColor =
                                    SIPCoreColors.TextPrimary,
                                unfocusedTextColor =
                                    SIPCoreColors.TextPrimary,
                                focusedBorderColor =
                                    SIPCoreColors.Primary,
                                unfocusedBorderColor =
                                    SIPCoreColors.Border,
                                cursorColor =
                                    SIPCoreColors.Primary
                            )
                )

                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )

                OutlinedTextField(
                    value = extension,
                    onValueChange =
                        onExtensionChange,
                    label = {
                        Text("Extension")
                    },
                    placeholder = {
                        Text("e.g. 1001")
                    },
                    singleLine = true,
                    modifier =
                        Modifier.fillMaxWidth(),
                    shape =
                        RoundedCornerShape(16.dp),
                    textStyle = TextStyle(
                        color =
                            SIPCoreColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight =
                            FontWeight.Medium
                    ),
                    colors =
                        OutlinedTextFieldDefaults
                            .colors(
                                focusedTextColor =
                                    SIPCoreColors.TextPrimary,
                                unfocusedTextColor =
                                    SIPCoreColors.TextPrimary,
                                focusedBorderColor =
                                    SIPCoreColors.Primary,
                                unfocusedBorderColor =
                                    SIPCoreColors.Border,
                                cursorColor =
                                    SIPCoreColors.Primary
                            )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canSave,
                shape =
                    RoundedCornerShape(14.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor =
                            SIPCoreColors.Primary,
                        contentColor =
                            Color.White
                    )
            ) {
                Text(
                    text = "Save",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Cancel",
                    color =
                        SIPCoreColors.TextSecondary
                )
            }
        }
    )
}

private fun contactInitials(
    displayName: String
): String {
    val words =
        displayName
            .trim()
            .split(
                Regex("\\s+")
            )
            .filter {
                it.isNotBlank()
            }

    return when {
        words.isEmpty() -> "?"
        words.size == 1 ->
            words.first()
                .take(2)
                .uppercase()

        else ->
            "${words.first().first()}${words.last().first()}"
                .uppercase()
    }
}

@Composable
fun SettingsScreen(
    extension: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onChangePassword: (
        String,
        String,
        String
    ) -> Unit,

    outboundNumber: String = "",
    hasOutboundNumber: Boolean = false,

    pstnWallet: PstnWalletResponse? = null,
    pstnWalletLoading: Boolean = false,
    pstnWalletError: String = "",

    onRefreshPstnWallet: () -> Unit = {},

    pstnTopupLoading: Boolean = false,
    pstnTopupError: String = "",
    pstnPaymentAccount: OsoftPayVirtualAccountResponse? = null,

    onGeneratePstnTopup: (Double) -> Unit = {},
    onClearPstnPaymentAccount: () -> Unit = {}
) {
    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var currentPassword by remember {
        mutableStateOf("")
    }

    var newPassword by remember {
        mutableStateOf("")
    }

    var confirmPassword by remember {
        mutableStateOf("")
    }

    var showTopupDialog by remember {
        mutableStateOf(false)
    }

    var topupAmount by remember {
        mutableStateOf("")
    }

    val clipboardManager =
        LocalClipboardManager.current

    val tabs =
        listOf(
            "Password",
            "PSTN"
        )

    val wallet =
        pstnWallet?.wallet

    val did =
        pstnWallet?.did

    val effectivePstnNumber =
        did
            ?.number
            ?.trim()
            ?.takeIf {
                it.isNotBlank()
            }
            ?: outboundNumber
                .trim()

    val pstnEnabled =
        effectivePstnNumber
            .isNotBlank() ||
                hasOutboundNumber

    val fieldColors =
        OutlinedTextFieldDefaults.colors(
            focusedTextColor =
                SIPCoreColors.TextPrimary,

            unfocusedTextColor =
                SIPCoreColors.TextPrimary,

            focusedLabelColor =
                SIPCoreColors.TextPrimary,

            unfocusedLabelColor =
                SIPCoreColors.TextPrimary,

            focusedPlaceholderColor =
                SIPCoreColors.TextSecondary,

            unfocusedPlaceholderColor =
                SIPCoreColors.TextSecondary,

            focusedBorderColor =
                SIPCoreColors.Primary,

            unfocusedBorderColor =
                SIPCoreColors.Border,

            cursorColor =
                SIPCoreColors.Primary
        )

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    SIPCoreColors.Background
                )
    ) {

        SipCoreHeader(
            onOpenDrawer =
                onOpenDrawer
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal =
                            20.dp
                    )
        ) {

            Spacer(
                modifier =
                    Modifier.height(
                        16.dp
                    )
            )

            Text(
                text =
                    "Settings",

                fontSize =
                    28.sp,

                fontWeight =
                    FontWeight.Bold,

                color =
                    SIPCoreColors.TextPrimary
            )

            Spacer(
                modifier =
                    Modifier.height(
                        6.dp
                    )
            )

            Text(
                text =
                    "Extension: $extension",

                color =
                    SIPCoreColors.TextSecondary,

                fontSize =
                    14.sp
            )

            Spacer(
                modifier =
                    Modifier.height(
                        12.dp
                    )
            )
        }

        TabRow(
            selectedTabIndex =
                selectedTab,

            containerColor =
                Color.White,

            contentColor =
                SIPCoreColors.Primary
        ) {

            tabs.forEachIndexed {
                    index,
                    title ->

                Tab(
                    selected =
                        selectedTab ==
                                index,

                    onClick = {

                        selectedTab =
                            index

                        if (
                            index == 1
                        ) {
                            onRefreshPstnWallet()
                        }
                    },

                    text = {

                        Text(
                            text =
                                title,

                            fontSize =
                                13.sp,

                            fontWeight =
                                FontWeight.SemiBold
                        )
                    }
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(
                        rememberScrollState()
                    )
                    .navigationBarsPadding()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 20.dp,
                        bottom = 32.dp
                    )
        ) {

            when (
                selectedTab
            ) {

                // =================================================
                // PASSWORD TAB
                // =================================================

                0 -> {

                    Text(
                        text =
                            "Change Password",

                        fontSize =
                            22.sp,

                        fontWeight =
                            FontWeight.Bold,

                        color =
                            SIPCoreColors.TextPrimary
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                8.dp
                            )
                    )

                    Text(
                        text =
                            "Update the password used to secure your SIPCore extension.",

                        color =
                            SIPCoreColors.TextSecondary,

                        fontSize =
                            14.sp
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                20.dp
                            )
                    )

                    OutlinedTextField(
                        value =
                            currentPassword,

                        onValueChange = {
                            currentPassword =
                                it
                        },

                        label = {
                            Text(
                                "Current Password"
                            )
                        },

                        placeholder = {
                            Text(
                                "Enter current password"
                            )
                        },

                        modifier =
                            Modifier
                                .fillMaxWidth(),

                        singleLine =
                            true,

                        visualTransformation =
                            PasswordVisualTransformation(),

                        colors =
                            fieldColors,

                        shape =
                            RoundedCornerShape(
                                16.dp
                            )
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                14.dp
                            )
                    )

                    OutlinedTextField(
                        value =
                            newPassword,

                        onValueChange = {
                            newPassword =
                                it
                        },

                        label = {
                            Text(
                                "New Password"
                            )
                        },

                        placeholder = {
                            Text(
                                "Enter new password"
                            )
                        },

                        modifier =
                            Modifier
                                .fillMaxWidth(),

                        singleLine =
                            true,

                        visualTransformation =
                            PasswordVisualTransformation(),

                        colors =
                            fieldColors,

                        shape =
                            RoundedCornerShape(
                                16.dp
                            )
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                14.dp
                            )
                    )

                    OutlinedTextField(
                        value =
                            confirmPassword,

                        onValueChange = {
                            confirmPassword =
                                it
                        },

                        label = {
                            Text(
                                "Confirm Password"
                            )
                        },

                        placeholder = {
                            Text(
                                "Confirm new password"
                            )
                        },

                        modifier =
                            Modifier
                                .fillMaxWidth(),

                        singleLine =
                            true,

                        visualTransformation =
                            PasswordVisualTransformation(),

                        colors =
                            fieldColors,

                        shape =
                            RoundedCornerShape(
                                16.dp
                            )
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                24.dp
                            )
                    )

                    Button(
                        onClick = {

                            onChangePassword(
                                currentPassword,
                                newPassword,
                                confirmPassword
                            )
                        },

                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(
                                    52.dp
                                ),

                        shape =
                            RoundedCornerShape(
                                16.dp
                            ),

                        colors =
                            ButtonDefaults
                                .buttonColors(
                                    containerColor =
                                        SIPCoreColors.Primary,

                                    contentColor =
                                        Color.White
                                )
                    ) {

                        Text(
                            text =
                                "Change Password",

                            fontWeight =
                                FontWeight.SemiBold
                        )
                    }
                }

                // =================================================
                // PSTN TAB
                // =================================================

                1 -> {

                    Text(
                        text =
                            "PSTN Calling",

                        fontSize =
                            22.sp,

                        fontWeight =
                            FontWeight.Bold,

                        color =
                            SIPCoreColors.TextPrimary
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                8.dp
                            )
                    )

                    Text(
                        text =
                            if (
                                pstnEnabled
                            ) {
                                "View your PSTN number, wallet balance, call rates and estimated available minutes."
                            } else {
                                "No PSTN number is currently assigned to this extension."
                            },

                        color =
                            SIPCoreColors.TextSecondary,

                        fontSize =
                            14.sp
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                20.dp
                            )
                    )

                    // =============================================
                    // LOADING
                    // =============================================

                    if (
                        pstnWalletLoading
                    ) {

                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            shape =
                                RoundedCornerShape(
                                    20.dp
                                ),

                            colors =
                                CardDefaults
                                    .cardColors(
                                        containerColor =
                                            Color.White
                                    )
                        ) {

                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            20.dp
                                        ),

                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                CircularProgressIndicator(
                                    modifier =
                                        Modifier
                                            .size(
                                                24.dp
                                            ),

                                    strokeWidth =
                                        2.dp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.width(
                                            12.dp
                                        )
                                )

                                Text(
                                    text =
                                        "Loading PSTN details...",

                                    color =
                                        SIPCoreColors.TextSecondary
                                )
                            }
                        }

                    } else if (
                        pstnWalletError
                            .isNotBlank()
                    ) {

                        // =========================================
                        // ERROR
                        // =========================================

                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            shape =
                                RoundedCornerShape(
                                    20.dp
                                ),

                            colors =
                                CardDefaults
                                    .cardColors(
                                        containerColor =
                                            Color.White
                                    )
                        ) {

                            Column(
                                modifier =
                                    Modifier.padding(
                                        20.dp
                                    )
                            ) {

                                Box(
                                    modifier =
                                        Modifier
                                            .size(
                                                46.dp
                                            )
                                            .clip(
                                                CircleShape
                                            )
                                            .background(
                                                SIPCoreColors.Danger
                                                    .copy(
                                                        alpha =
                                                            0.10f
                                                    )
                                            ),

                                    contentAlignment =
                                        Alignment.Center
                                ) {

                                    Icon(
                                        imageVector =
                                            Icons.Default.ErrorOutline,

                                        contentDescription =
                                            null,

                                        tint =
                                            SIPCoreColors.Danger
                                    )
                                }

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            12.dp
                                        )
                                )

                                Text(
                                    text =
                                        "Unable to load PSTN details",

                                    color =
                                        SIPCoreColors.TextPrimary,

                                    fontWeight =
                                        FontWeight.Bold,

                                    fontSize =
                                        16.sp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            5.dp
                                        )
                                )

                                Text(
                                    text =
                                        pstnWalletError,

                                    color =
                                        SIPCoreColors.TextSecondary,

                                    fontSize =
                                        13.sp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            14.dp
                                        )
                                )

                                OutlinedButton(
                                    onClick =
                                        onRefreshPstnWallet,

                                    modifier =
                                        Modifier
                                            .fillMaxWidth(),

                                    shape =
                                        RoundedCornerShape(
                                            14.dp
                                        )
                                ) {

                                    Icon(
                                        imageVector =
                                            Icons.Default.Refresh,

                                        contentDescription =
                                            null
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.width(
                                                6.dp
                                            )
                                    )

                                    Text(
                                        text =
                                            "Try Again"
                                    )
                                }
                            }
                        }

                    } else if (
                        !pstnEnabled &&
                        wallet == null &&
                        did == null
                    ) {

                        // =========================================
                        // NO PSTN
                        // =========================================

                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            shape =
                                RoundedCornerShape(
                                    22.dp
                                ),

                            colors =
                                CardDefaults
                                    .cardColors(
                                        containerColor =
                                            Color.White
                                    )
                        ) {

                            Column(
                                modifier =
                                    Modifier.padding(
                                        20.dp
                                    )
                            ) {

                                Box(
                                    modifier =
                                        Modifier
                                            .size(
                                                50.dp
                                            )
                                            .clip(
                                                CircleShape
                                            )
                                            .background(
                                                SIPCoreColors.Primary
                                                    .copy(
                                                        alpha =
                                                            0.10f
                                                    )
                                            ),

                                    contentAlignment =
                                        Alignment.Center
                                ) {

                                    Icon(
                                        imageVector =
                                            Icons.Default.PhoneDisabled,

                                        contentDescription =
                                            null,

                                        tint =
                                            SIPCoreColors.Primary
                                    )
                                }

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            14.dp
                                        )
                                )

                                Text(
                                    text =
                                        "PSTN not enabled",

                                    fontWeight =
                                        FontWeight.Bold,

                                    fontSize =
                                        17.sp,

                                    color =
                                        SIPCoreColors.TextPrimary
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            6.dp
                                        )
                                )

                                Text(
                                    text =
                                        "Contact your SIPCore administrator to assign a PSTN number to this extension.",

                                    color =
                                        SIPCoreColors.TextSecondary,

                                    fontSize =
                                        13.sp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            14.dp
                                        )
                                )

                                OutlinedButton(
                                    onClick =
                                        onRefreshPstnWallet,

                                    modifier =
                                        Modifier
                                            .fillMaxWidth(),

                                    shape =
                                        RoundedCornerShape(
                                            14.dp
                                        )
                                ) {

                                    Icon(
                                        imageVector =
                                            Icons.Default.Refresh,

                                        contentDescription =
                                            null
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.width(
                                                6.dp
                                            )
                                    )

                                    Text(
                                        text =
                                            "Check Again"
                                    )
                                }
                            }
                        }

                    } else {

                        // =========================================
                        // ASSIGNED PSTN NUMBER
                        // =========================================

                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            shape =
                                RoundedCornerShape(
                                    22.dp
                                ),

                            colors =
                                CardDefaults
                                    .cardColors(
                                        containerColor =
                                            Color.White
                                    ),

                            elevation =
                                CardDefaults
                                    .cardElevation(
                                        defaultElevation =
                                            2.dp
                                    )
                        ) {

                            Column(
                                modifier =
                                    Modifier.padding(
                                        20.dp
                                    )
                            ) {

                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically
                                ) {

                                    Box(
                                        modifier =
                                            Modifier
                                                .size(
                                                    10.dp
                                                )
                                                .clip(
                                                    CircleShape
                                                )
                                                .background(
                                                    if (
                                                        wallet?.isActive ==
                                                        false
                                                    ) {
                                                        SIPCoreColors.Danger
                                                    } else {
                                                        Color(
                                                            0xFF22C55E
                                                        )
                                                    }
                                                )
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.width(
                                                8.dp
                                            )
                                    )

                                    Text(
                                        text =
                                            if (
                                                wallet?.isActive ==
                                                false
                                            ) {
                                                "Inactive"
                                            } else {
                                                "Active"
                                            },

                                        color =
                                            if (
                                                wallet?.isActive ==
                                                false
                                            ) {
                                                SIPCoreColors.Danger
                                            } else {
                                                Color(
                                                    0xFF22C55E
                                                )
                                            },

                                        fontWeight =
                                            FontWeight.Bold,

                                        fontSize =
                                            14.sp
                                    )
                                }

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            16.dp
                                        )
                                )

                                Text(
                                    text =
                                        "Assigned PSTN Number",

                                    color =
                                        SIPCoreColors.TextSecondary,

                                    fontSize =
                                        12.sp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            4.dp
                                        )
                                )

                                Text(
                                    text =
                                        effectivePstnNumber
                                            .ifBlank {
                                                "Not available"
                                            },

                                    color =
                                        SIPCoreColors.TextPrimary,

                                    fontWeight =
                                        FontWeight.Bold,

                                    fontSize =
                                        25.sp
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            8.dp
                                        )
                                )

                                Text(
                                    text =
                                        "This number is used for SIPCore PSTN calling.",

                                    color =
                                        SIPCoreColors.TextSecondary,

                                    fontSize =
                                        13.sp
                                )
                            }
                        }

                        Spacer(
                            modifier =
                                Modifier.height(
                                    14.dp
                                )
                        )

                        // =========================================
                        // WALLET BALANCE
                        // =========================================

                        if (
                            wallet != null
                        ) {

                            Card(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(),

                                shape =
                                    RoundedCornerShape(
                                        22.dp
                                    ),

                                colors =
                                    CardDefaults
                                        .cardColors(
                                            containerColor =
                                                SIPCoreColors.Primary
                                        ),

                                elevation =
                                    CardDefaults
                                        .cardElevation(
                                            defaultElevation =
                                                3.dp
                                        )
                            ) {

                                Column(
                                    modifier =
                                        Modifier.padding(
                                            20.dp
                                        )
                                ) {

                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth(),

                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {

                                        Column(
                                            modifier =
                                                Modifier.weight(
                                                    1f
                                                )
                                        ) {

                                            Text(
                                                text =
                                                    "Available Balance",

                                                color =
                                                    Color.White
                                                        .copy(
                                                            alpha =
                                                                0.76f
                                                        ),

                                                fontSize =
                                                    13.sp
                                            )

                                            Spacer(
                                                modifier =
                                                    Modifier.height(
                                                        4.dp
                                                    )
                                            )

                                            Text(
                                                text =
                                                    "₦${formatPstnAmount(wallet.availableBalance)}",

                                                color =
                                                    Color.White,

                                                fontWeight =
                                                    FontWeight.Bold,

                                                fontSize =
                                                    30.sp
                                            )
                                        }

                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(
                                                        48.dp
                                                    )
                                                    .clip(
                                                        CircleShape
                                                    )
                                                    .background(
                                                        Color.White
                                                            .copy(
                                                                alpha =
                                                                    0.13f
                                                            )
                                                    ),

                                            contentAlignment =
                                                Alignment.Center
                                        ) {

                                            Icon(
                                                imageVector =
                                                    Icons.Default.AccountBalanceWallet,

                                                contentDescription =
                                                    null,

                                                tint =
                                                    Color.White,

                                                modifier =
                                                    Modifier.size(
                                                        24.dp
                                                    )
                                            )
                                        }
                                    }

                                    Spacer(
                                        modifier =
                                            Modifier.height(
                                                18.dp
                                            )
                                    )

                                    Divider(
                                        color =
                                            Color.White
                                                .copy(
                                                    alpha =
                                                        0.16f
                                                )
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.height(
                                                14.dp
                                            )
                                    )

                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth(),

                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {

                                        Column(
                                            modifier =
                                                Modifier.weight(
                                                    1f
                                                )
                                        ) {

                                            Text(
                                                text =
                                                    "Wallet Balance",

                                                color =
                                                    Color.White
                                                        .copy(
                                                            alpha =
                                                                0.68f
                                                        ),

                                                fontSize =
                                                    11.sp
                                            )

                                            Spacer(
                                                modifier =
                                                    Modifier.height(
                                                        3.dp
                                                    )
                                            )

                                            Text(
                                                text =
                                                    "₦${formatPstnAmount(wallet.balance)}",

                                                color =
                                                    Color.White,

                                                fontWeight =
                                                    FontWeight.SemiBold,

                                                fontSize =
                                                    16.sp
                                            )
                                        }

                                        Column(
                                            horizontalAlignment =
                                                Alignment.End
                                        ) {

                                            Text(
                                                text =
                                                    "Currency",

                                                color =
                                                    Color.White
                                                        .copy(
                                                            alpha =
                                                                0.68f
                                                        ),

                                                fontSize =
                                                    11.sp
                                            )

                                            Spacer(
                                                modifier =
                                                    Modifier.height(
                                                        3.dp
                                                    )
                                            )

                                            Text(
                                                text =
                                                    wallet.currency
                                                        .ifBlank {
                                                            "NGN"
                                                        },

                                                color =
                                                    Color.White,

                                                fontWeight =
                                                    FontWeight.SemiBold,

                                                fontSize =
                                                    16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(
                            modifier =
                                Modifier.height(
                                    14.dp
                                )
                        )

                        // =========================================
                        // TOP UP WALLET
                        // =========================================

                        if (
                            wallet != null &&
                            pstnEnabled
                        ) {

                            Button(
                                onClick = {
                                    topupAmount = ""
                                    showTopupDialog = true
                                },

                                enabled =
                                    wallet.isActive &&
                                            !pstnTopupLoading,

                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(
                                            52.dp
                                        ),

                                shape =
                                    RoundedCornerShape(
                                        16.dp
                                    ),

                                colors =
                                    ButtonDefaults
                                        .buttonColors(
                                            containerColor =
                                                SIPCoreColors.Primary,

                                            contentColor =
                                                Color.White
                                        )
                            ) {

                                if (
                                    pstnTopupLoading
                                ) {

                                    CircularProgressIndicator(
                                        modifier =
                                            Modifier.size(
                                                20.dp
                                            ),

                                        strokeWidth =
                                            2.dp,

                                        color =
                                            Color.White
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.width(
                                                8.dp
                                            )
                                    )

                                    Text(
                                        text =
                                            "Generating Account...",
                                        fontWeight =
                                            FontWeight.SemiBold
                                    )

                                } else {

                                    Icon(
                                        imageVector =
                                            Icons.Default.AccountBalanceWallet,

                                        contentDescription =
                                            null
                                    )

                                    Spacer(
                                        modifier =
                                            Modifier.width(
                                                8.dp
                                            )
                                    )

                                    Text(
                                        text =
                                            "Top Up Wallet",

                                        fontWeight =
                                            FontWeight.SemiBold
                                    )
                                }
                            }

                            if (
                                pstnTopupError
                                    .isNotBlank()
                            ) {

                                Spacer(
                                    modifier =
                                        Modifier.height(
                                            8.dp
                                        )
                                )

                                Text(
                                    text =
                                        pstnTopupError,

                                    color =
                                        SIPCoreColors.Danger,

                                    fontSize =
                                        12.sp
                                )
                            }

                            Spacer(
                                modifier =
                                    Modifier.height(
                                        14.dp
                                    )
                            )
                        }

                        // =========================================
                        // CALL CAPACITY
                        // =========================================

                        Text(
                            text =
                                "Estimated Calling Capacity",

                            color =
                                SIPCoreColors.TextPrimary,

                            fontWeight =
                                FontWeight.Bold,

                            fontSize =
                                16.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    10.dp
                                )
                        )

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            horizontalArrangement =
                                Arrangement.spacedBy(
                                    12.dp
                                )
                        ) {

                            PstnMinutesCard(
                                modifier =
                                    Modifier.weight(
                                        1f
                                    ),

                                title =
                                    "Outbound",

                                minutes =
                                    pstnWallet
                                        ?.estimatedOutboundMinutes
                                        ?: 0.0,

                                rate =
                                    did
                                        ?.outboundRatePerMinute
                                        ?: 0.0,

                                enabled =
                                    did
                                        ?.allowOutbound
                                        ?: false,

                                icon =
                                    Icons.Default.CallMade
                            )

                            PstnMinutesCard(
                                modifier =
                                    Modifier.weight(
                                        1f
                                    ),

                                title =
                                    "Inbound",

                                minutes =
                                    pstnWallet
                                        ?.estimatedInboundMinutes
                                        ?: 0.0,

                                rate =
                                    did
                                        ?.inboundRatePerMinute
                                        ?: 0.0,

                                enabled =
                                    did
                                        ?.allowInbound
                                        ?: false,

                                icon =
                                    Icons.Default.CallReceived
                            )
                        }

                        Spacer(
                            modifier =
                                Modifier.height(
                                    12.dp
                                )
                        )

                        Text(
                            text =
                                "Estimated minutes use the same available wallet balance. They are alternative estimates, not combined allowances.",

                            color =
                                SIPCoreColors.TextSecondary,

                            fontSize =
                                12.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    16.dp
                                )
                        )

                        // =========================================
                        // REFRESH
                        // =========================================

                        Button(
                            onClick =
                                onRefreshPstnWallet,

                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(
                                        50.dp
                                    ),

                            shape =
                                RoundedCornerShape(
                                    16.dp
                                ),

                            colors =
                                ButtonDefaults
                                    .buttonColors(
                                        containerColor =
                                            SIPCoreColors.Primary,

                                        contentColor =
                                            Color.White
                                    )
                        ) {

                            Icon(
                                imageVector =
                                    Icons.Default.Refresh,

                                contentDescription =
                                    null
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(
                                        7.dp
                                    )
                            )

                            Text(
                                text =
                                    "Refresh PSTN Details",

                                fontWeight =
                                    FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    // =============================================================
    // TOP-UP AMOUNT DIALOG
    // =============================================================

    if (
        showTopupDialog
    ) {

        AlertDialog(
            onDismissRequest = {
                if (
                    !pstnTopupLoading
                ) {
                    showTopupDialog = false
                }
            },

            title = {
                Text(
                    text =
                        "Top Up PSTN Wallet",

                    fontWeight =
                        FontWeight.Bold
                )
            },

            text = {

                Column {

                    Text(
                        text =
                            "Enter the amount you want to add to your PSTN wallet.",

                        color =
                            SIPCoreColors.TextSecondary,

                        fontSize =
                            13.sp
                    )

                    Spacer(
                        modifier =
                            Modifier.height(
                                16.dp
                            )
                    )

                    OutlinedTextField(
                        value =
                            topupAmount,

                        onValueChange = {
                                value ->

                            val filtered =
                                value.filter {
                                        character ->

                                    character.isDigit() ||
                                            character == '.'
                                }

                            if (
                                filtered.count {
                                    it == '.'
                                } <= 1
                            ) {
                                topupAmount =
                                    filtered
                            }
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        label = {
                            Text(
                                text =
                                    "Amount"
                            )
                        },

                        prefix = {
                            Text(
                                text =
                                    "₦"
                            )
                        },

                        singleLine =
                            true,

                        keyboardOptions =
                            KeyboardOptions(
                                keyboardType =
                                    KeyboardType.Decimal
                            ),

                        shape =
                            RoundedCornerShape(
                                14.dp
                            )
                    )

                    if (
                        pstnTopupError
                            .isNotBlank()
                    ) {

                        Spacer(
                            modifier =
                                Modifier.height(
                                    10.dp
                                )
                        )

                        Text(
                            text =
                                pstnTopupError,

                            color =
                                SIPCoreColors.Danger,

                            fontSize =
                                12.sp
                        )
                    }
                }
            },

            confirmButton = {

                val amount =
                    topupAmount
                        .toDoubleOrNull()
                        ?: 0.0

                Button(
                    onClick = {

                        if (
                            amount > 0.0
                        ) {
                            onGeneratePstnTopup(
                                amount
                            )
                        }
                    },

                    enabled =
                        !pstnTopupLoading &&
                                amount > 0.0
                ) {

                    if (
                        pstnTopupLoading
                    ) {

                        CircularProgressIndicator(
                            modifier =
                                Modifier.size(
                                    18.dp
                                ),

                            strokeWidth =
                                2.dp,

                            color =
                                Color.White
                        )

                        Spacer(
                            modifier =
                                Modifier.width(
                                    7.dp
                                )
                        )
                    }

                    Text(
                        text =
                            if (
                                pstnTopupLoading
                            ) {
                                "Generating..."
                            } else {
                                "Generate Account"
                            }
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showTopupDialog = false
                    },

                    enabled =
                        !pstnTopupLoading
                ) {

                    Text(
                        text =
                            "Cancel"
                    )
                }
            }
        )
    }

    // =============================================================
    // PAYMENT ACCOUNT DIALOG
    // =============================================================

    pstnPaymentAccount
        ?.takeIf {
                payment ->

            payment.isSuccessful &&
                    payment.accountNumber
                        .isNotBlank()
        }
        ?.let {
                payment ->

            LaunchedEffect(
                payment.paymentReference,
                payment.accountNumber
            ) {
                showTopupDialog = false
            }

            AlertDialog(
                onDismissRequest = {
                    onClearPstnPaymentAccount()
                },

                title = {

                    Text(
                        text =
                            "Payment Account",

                        fontWeight =
                            FontWeight.Bold
                    )
                },

                text = {

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                    ) {

                        Text(
                            text =
                                "Transfer the exact amount below. Your PSTN wallet will update automatically after payment confirmation.",

                            color =
                                SIPCoreColors.TextSecondary,

                            fontSize =
                                13.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    18.dp
                                )
                        )

                        Text(
                            text =
                                "Amount",

                            color =
                                SIPCoreColors.TextSecondary,

                            fontSize =
                                12.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    3.dp
                                )
                        )

                        Text(
                            text =
                                "₦${formatPstnAmount(payment.amount)}",

                            color =
                                SIPCoreColors.TextPrimary,

                            fontWeight =
                                FontWeight.Bold,

                            fontSize =
                                26.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    16.dp
                                )
                        )

                        PaymentDetailRow(
                            label =
                                "Bank",

                            value =
                                payment.bankName
                                    .ifBlank {
                                        "Not available"
                                    }
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    12.dp
                                )
                        )

                        PaymentDetailRow(
                            label =
                                "Account Name",

                            value =
                                payment.accountName
                                    .ifBlank {
                                        "Not available"
                                    }
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    12.dp
                                )
                        )

                        Text(
                            text =
                                "Account Number",

                            color =
                                SIPCoreColors.TextSecondary,

                            fontSize =
                                12.sp
                        )

                        Spacer(
                            modifier =
                                Modifier.height(
                                    4.dp
                                )
                        )

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth(),

                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Text(
                                text =
                                    payment.accountNumber,

                                modifier =
                                    Modifier.weight(
                                        1f
                                    ),

                                color =
                                    SIPCoreColors.TextPrimary,

                                fontWeight =
                                    FontWeight.Bold,

                                fontSize =
                                    22.sp
                            )

                            IconButton(
                                onClick = {

                                    clipboardManager
                                        .setText(
                                            AnnotatedString(
                                                payment.accountNumber
                                            )
                                        )
                                }
                            ) {

                                Icon(
                                    imageVector =
                                        Icons.Default.ContentCopy,

                                    contentDescription =
                                        "Copy account number",

                                    tint =
                                        SIPCoreColors.Primary
                                )
                            }
                        }

                        if (
                            payment.paymentReference
                                .isNotBlank()
                        ) {

                            Spacer(
                                modifier =
                                    Modifier.height(
                                        12.dp
                                    )
                            )

                            PaymentDetailRow(
                                label =
                                    "Payment Reference",

                                value =
                                    payment.paymentReference
                            )
                        }

                        if (
                            payment.expiry
                                .isNotBlank()
                        ) {

                            Spacer(
                                modifier =
                                    Modifier.height(
                                        12.dp
                                    )
                            )

                            PaymentDetailRow(
                                label =
                                    "Expires",

                                value =
                                    payment.expiry
                            )
                        }

                        Spacer(
                            modifier =
                                Modifier.height(
                                    16.dp
                                )
                        )

                        Text(
                            text =
                                "After making the transfer, use Refresh PSTN Details to see the updated wallet balance once payment has been confirmed.",

                            color =
                                SIPCoreColors.TextSecondary,

                            fontSize =
                                12.sp
                        )
                    }
                },

                confirmButton = {

                    Button(
                        onClick = {

                            onClearPstnPaymentAccount()

                            onRefreshPstnWallet()
                        }
                    ) {

                        Icon(
                            imageVector =
                                Icons.Default.Refresh,

                            contentDescription =
                                null
                        )

                        Spacer(
                            modifier =
                                Modifier.width(
                                    7.dp
                                )
                        )

                        Text(
                            text =
                                "Refresh Wallet"
                        )
                    }
                },

                dismissButton = {

                    TextButton(
                        onClick = {
                            onClearPstnPaymentAccount()
                        }
                    ) {

                        Text(
                            text =
                                "Close"
                        )
                    }
                }
            )
        }
}


// =============================================================
// PSTN MINUTES CARD
// =============================================================

@Composable
private fun PstnMinutesCard(
    modifier: Modifier = Modifier,
    title: String,
    minutes: Double,
    rate: Double,
    enabled: Boolean,
    icon: ImageVector
) {

    Card(
        modifier =
            modifier,

        shape =
            RoundedCornerShape(
                20.dp
            ),

        colors =
            CardDefaults
                .cardColors(
                    containerColor =
                        Color.White
                ),

        elevation =
            CardDefaults
                .cardElevation(
                    defaultElevation =
                        2.dp
                )
    ) {

        Column(
            modifier =
                Modifier.padding(
                    16.dp
                )
        ) {

            Box(
                modifier =
                    Modifier
                        .size(
                            42.dp
                        )
                        .clip(
                            CircleShape
                        )
                        .background(
                            if (
                                enabled
                            ) {
                                SIPCoreColors.Primary
                                    .copy(
                                        alpha =
                                            0.10f
                                    )
                            } else {
                                SIPCoreColors.TextSecondary
                                    .copy(
                                        alpha =
                                            0.08f
                                    )
                            }
                        ),

                contentAlignment =
                    Alignment.Center
            ) {

                Icon(
                    imageVector =
                        icon,

                    contentDescription =
                        null,

                    tint =
                        if (
                            enabled
                        ) {
                            SIPCoreColors.Primary
                        } else {
                            SIPCoreColors.TextSecondary
                        },

                    modifier =
                        Modifier.size(
                            21.dp
                        )
                )
            }

            Spacer(
                modifier =
                    Modifier.height(
                        11.dp
                    )
            )

            Text(
                text =
                    title,

                color =
                    SIPCoreColors.TextSecondary,

                fontSize =
                    12.sp
            )

            Spacer(
                modifier =
                    Modifier.height(
                        3.dp
                    )
            )

            Text(
                text =
                    if (
                        enabled
                    ) {
                        "${minutes.toInt()} min"
                    } else {
                        "Disabled"
                    },

                color =
                    SIPCoreColors.TextPrimary,

                fontWeight =
                    FontWeight.Bold,

                fontSize =
                    22.sp
            )

            if (
                enabled &&
                rate > 0.0
            ) {

                Spacer(
                    modifier =
                        Modifier.height(
                            4.dp
                        )
                )

                Text(
                    text =
                        "₦${formatPstnAmount(rate)}/min",

                    color =
                        SIPCoreColors.TextSecondary,

                    fontSize =
                        11.sp
                )
            }
        }
    }
}


// =============================================================
// PAYMENT DETAIL ROW
// =============================================================

@Composable
private fun PaymentDetailRow(
    label: String,
    value: String
) {

    Column(
        modifier =
            Modifier.fillMaxWidth()
    ) {

        Text(
            text =
                label,

            color =
                SIPCoreColors.TextSecondary,

            fontSize =
                12.sp
        )

        Spacer(
            modifier =
                Modifier.height(
                    3.dp
                )
        )

        Text(
            text =
                value,

            color =
                SIPCoreColors.TextPrimary,

            fontWeight =
                FontWeight.SemiBold,

            fontSize =
                15.sp
        )
    }
}


// =============================================================
// PSTN AMOUNT FORMATTER
// =============================================================

private fun formatPstnAmount(
    amount: Double
): String {

    return java.text.NumberFormat
        .getNumberInstance(
            java.util.Locale(
                "en",
                "NG"
            )
        )
        .apply {

            minimumFractionDigits =
                2

            maximumFractionDigits =
                2
        }
        .format(
            amount
        )
}






fun formatChatTime(timestamp: Long): String {
    return try {
        val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        sdf.format(java.util.Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}
private fun isVoiceNote(body: String): Boolean {
    return body.startsWith("[Voice note]")
}
private fun voiceNotePath(body: String): String {
    return body.removePrefix("[Voice note]").trim()
}
private fun isAttachment(body: String): Boolean {
    return body.startsWith("[Attachment]")
}
private fun attachmentUri(body: String): String {
    return body.removePrefix("[Attachment]").trim()
}
private fun isImageAttachment(body: String): Boolean {
    val uri = attachmentUri(body).lowercase()

    return uri.endsWith(".jpg") ||
            uri.endsWith(".jpeg") ||
            uri.endsWith(".png") ||
            uri.endsWith(".webp") ||
            uri.contains("image")
}
