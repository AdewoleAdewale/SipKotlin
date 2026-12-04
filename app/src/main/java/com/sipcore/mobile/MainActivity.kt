package com.sipcore.mobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.google.firebase.messaging.FirebaseMessaging
import com.sipcore.mobile.ui.theme.SIPCoreTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.util.UUID
import retrofit2.http.Query
import java.time.Instant
import kotlin.math.abs
import androidx.activity.result.contract.ActivityResultContracts
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import android.net.Uri
import okhttp3.MultipartBody
import android.content.ContentValues
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import android.util.Log
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class MainActivity : ComponentActivity(), SipEvents {

    private lateinit var sipManager: SipCoreManager
    private lateinit var dao: SipCoreDao
    private var isLoggingIn by mutableStateOf(false)
    private var uiState by mutableStateOf(SipUiState())
    private var messages by mutableStateOf<List<ChatMessage>>(emptyList())
    private var conversations by mutableStateOf<List<ConversationUi>>(emptyList())
    private var selectedMessages by mutableStateOf<List<ChatMessage>>(emptyList())
    private var conversationInitialLoading by mutableStateOf(false)
    private var conversationOlderLoading by mutableStateOf(false)
    private var conversationHasMoreOlder by mutableStateOf(false)
    private var conversationOldestSentAtUtc by mutableStateOf<String?>(null)
    private var conversationOldestMessageId by mutableStateOf("")
    private var conversationLoadError by mutableStateOf("")

    /*
     * True after at least one older page has been loaded for the currently
     * selected chat. While true, background refreshes must MERGE into the
     * visible history instead of replacing it with a recent Room/API window.
     */
    private var conversationHistoryExpanded by mutableStateOf(false)

    private var chatSearchQuery by mutableStateOf("")
    private var chatSearchLoading by mutableStateOf(false)
    private var chatSearchResults by mutableStateOf<List<ChatMessageSearchResultDto>>(emptyList())
    private var chatSearchError by mutableStateOf("")
    private var chatSearchHasMore by mutableStateOf(false)
    private var chatSearchNextSentAtUtc by mutableStateOf<String?>(null)
    private var chatSearchNextMessageId by mutableStateOf("")
    private var chatSearchJob: Job? = null
    private var callLogs by mutableStateOf<List<CallLogUi>>(emptyList())
    private var contacts by mutableStateOf<List<ContactUi>>(emptyList())
    private var phoneContacts by
    mutableStateOf<List<PhoneContactUi>>(
        emptyList()
    )
    private var resolvedExtensions by
    mutableStateOf<Map<String, ResolveExtensionResponse>>(emptyMap())

    private val resolvingExtensions =
        mutableSetOf<String>()
    private var selectedWorkTaskDetail by mutableStateOf<WorkTaskDetailResponse?>(null)
    private var workTasks by mutableStateOf<List<WorkTaskDto>>(emptyList())
    private var mailAccounts by mutableStateOf<List<MailAccountDto>>(emptyList())
    private var selectedMailAttachment by mutableStateOf<MailAttachmentDto?>(null)
    private var attachmentDownloadProgress by mutableStateOf(0)
    private var attachmentLocalUri by mutableStateOf<String?>(null)
    private var attachmentPreviewError by mutableStateOf("")
    private var emailComposeMode by mutableStateOf("new")
    private var emailComposeSource by mutableStateOf<MailMessageDetailDto?>(null)
    private var emailComposeInitialBody by mutableStateOf("")
    private var workDeskTaskDetailsById by
    mutableStateOf<Map<String, WorkTaskDetailResponse>>(emptyMap())
    private var workDeskLoading by mutableStateOf(false)
    private var activeMailAccount by mutableStateOf<MailAccountDto?>(null)
    private var workDeskError by mutableStateOf("")
    private var selectedMailMessage by mutableStateOf<MailMessageDetailDto?>(null)
    private var pendingWorkDeskAttachmentTask by mutableStateOf<WorkTaskDto?>(null)

    private var selectedEditWorkTask by mutableStateOf<WorkTaskDto?>(null)
    private var isEditingWorkTask by mutableStateOf(false)
    private var editWorkTaskError by mutableStateOf("")

    private var pendingWorkDeskCreateDraft by mutableStateOf<WorkDeskCreateDraft?>(
        null
    )
    private var callStartedAt = 0L
    private var callConnectedAt = 0L
    private var currentCallNumber = ""
    private var currentCallIncoming = false

    private var activeMeetingId: String = ""

    private var activeMeetingOwnerCompanyId: Int = 0

    private var activeMeetingParticipantCompanyId: Int = 0

    private var activeMeetingConferenceNumber: String = ""

    private var activeMeetingExtension: String = ""

    private var meetingJoinedReported: Boolean = false

    private var meetingLeftReported: Boolean = false

    private var screenBeforeActiveCall by mutableStateOf(Screen.Home)
    private var isCallMinimized by mutableStateOf(false)

    private var callTimerJob: Job? = null
    private var callDurationSeconds = 0
    private var emailAiLoading by mutableStateOf(false)
    private var emailAiSummary by mutableStateOf("")
    private var emailAiActionItems by mutableStateOf<List<String>>(emptyList())
    private var emailAiSuggestedReply by mutableStateOf("")
    private var emailAiMeetingDetected by mutableStateOf(false)
    private var emailAiMeetingTitle by mutableStateOf("")
    private var emailAiMeetingTime by mutableStateOf("")
    private var mailFolders by mutableStateOf<List<MailFolderDto>>(emptyList())
    private var selectedMailFolderId by mutableStateOf<Long?>(null)

    private var groups by mutableStateOf<List<GroupUi>>(emptyList())

    private var meetings by
    mutableStateOf<List<SipCoreMeetingDto>>(emptyList())

    private var selectedMeeting by
    mutableStateOf<SipCoreMeetingDto?>(null)

    private var meetingLiveMembers by
    mutableStateOf<List<MeetingLiveMemberDto>>(emptyList())

    private var meetingsLoading by
    mutableStateOf(false)

    private var meetingLiveLoading by
    mutableStateOf(false)

    private var meetingActionLoading by
    mutableStateOf(false)

    private var meetingActiveAction by
    mutableStateOf<String?>(null)

    private var meetingsError by
    mutableStateOf("")

    private var mailMessages by mutableStateOf<List<MailMessageDto>>(emptyList())
    private var mailLoading by mutableStateOf(false)
    private var mailError by mutableStateOf("")

    private var conversationsLoading by
    mutableStateOf(false)

    private var conversationsError by
    mutableStateOf("")

    private var pstnWallet by
    mutableStateOf<PstnWalletResponse?>(null)

    private var pstnWalletLoading by
    mutableStateOf(false)

    private var pstnWalletError by
    mutableStateOf("")

    private var pstnTopupLoading by
    mutableStateOf(false)

    private var pstnTopupError by
    mutableStateOf("")

    private var pstnPaymentAccount by
    mutableStateOf<OsoftPayVirtualAccountResponse?>(null)

    private var selectedGroupMembers by mutableStateOf<List<GroupMemberUi>>(emptyList())
    private var selectedMailThreadId by mutableStateOf("")
    private var mailThreadMessages by mutableStateOf<List<MailMessageDetailDto>>(emptyList())
    private var selectedGroupId by mutableStateOf<Long?>(null)
    private var pendingWorkDeskTaskId by mutableStateOf("")
    private var pendingWorkDeskCompanyId by mutableStateOf("")
    private var selectedGroupName by mutableStateOf("")
    private val conferenceMembers = mutableStateListOf<String>()
    private var workTaskTemplates by
    mutableStateOf<List<WorkTaskTemplateDto>>(emptyList())

    private var autoRegistrationStarted = false
    private var pendingLoginPassword: String? = null
    private var pendingLoginExtension: String? = null

    private fun formatLoginErrorMessage(reason: String?): String {
        val clean = reason?.trim().orEmpty()
        if (clean.isBlank()) {
            return "Incorrect username or password. Please try again."
        }
        val lower = clean.lowercase()
        if (
            lower.contains("401") ||
            lower.contains("403") ||
            lower.contains("forbidden") ||
            lower.contains("unauthorized") ||
            lower.contains("authentication") ||
            lower.contains("credential") ||
            lower.contains("password") ||
            lower.contains("reject")
        ) {
            return "Incorrect username or password. Please try again."
        }
        return clean
    }

    var isDownloadingTaskReport by mutableStateOf(false)

    private var workTaskCreators by
    mutableStateOf<List<WorkTaskCreatorDto>>(emptyList())
    private val workDeskAttachmentPicker =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            val task = pendingWorkDeskAttachmentTask

            if (uri == null || task == null) {
                pendingWorkDeskAttachmentTask = null
                return@registerForActivityResult
            }

            uploadWorkDeskAttachment(
                task = task,
                uriString = uri.toString()
            )

            pendingWorkDeskAttachmentTask = null
        }

    private var workDeskDashboard by
    mutableStateOf<WorkDeskDashboardDto?>(null)

    private var presenceJob: Job? = null

    private var presenceHeartbeatJob: Job? = null

    private var chatRefreshJob: Job? = null

    /*
     * Conversation list freshness.
     *
     * Room remains the immediate source shown by the UI. Middleware is only
     * queried when this cache is stale or a caller explicitly forces it.
     */
    private var conversationsLastRemoteSyncAt = 0L
    private val conversationsStaleAfterMs = 15_000L

    private val chatUpdatedAction =
        "com.sipcore.mobile.CHAT_UPDATED"

    /*
     * FCM runs in a service process component and writes the newest chat rows
     * to Room. This receiver bridges that write into the live Compose state so
     * an already-open ChatScreen does not wait for the fallback poll.
     */
    private val chatUpdateReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?
            ) {
                if (intent?.action != chatUpdatedAction) {
                    return
                }

                val otherExtension =
                    normalizeChatExtension(
                        intent.getStringExtra("extension")
                            .orEmpty()
                    )

                if (otherExtension.isBlank()) {
                    return
                }

                lifecycleScope.launch {
                    safeRunSuspend("push chat ui refresh") {
                        /*
                         * Refresh only local state here. The Firebase service
                         * has already synchronized this conversation from the
                         * middleware before broadcasting this event.
                         */
                        loadConversationsFromDatabase()

                        if (
                            uiState.currentScreen == Screen.Chat &&
                            uiState.selectedConversation.equals(
                                otherExtension,
                                ignoreCase = true
                            )
                        ) {
                            reloadSelectedConversationFromDb(
                                otherExtension
                            )

                            markVisibleIncomingMessagesRead(
                                otherExtension
                            )
                        }
                    }
                }
            }
        }

    private fun convertMailThreadToTask(threadMessages: List<MailMessageDetailDto>) {
        if (threadMessages.isEmpty()) {
            uiState = uiState.copy(status = "No conversation messages to convert.")
            return
        }

        val latest =
            threadMessages.maxByOrNull { it.receivedAtUtc ?: "" }
                ?: threadMessages.last()

        val title =
            latest.subject.ifBlank { "Email Conversation" }

        val description =
            buildString {
                appendLine("Converted from email conversation")
                appendLine()
                appendLine("Subject: ${latest.subject}")
                appendLine("Thread ID: ${latest.providerThreadId}")
                appendLine()
                appendLine("Conversation:")
                appendLine("----------------------------------------")

                threadMessages.forEach { mail ->
                    appendLine("From: ${mail.fromName.ifBlank { mail.fromEmail }} <${mail.fromEmail}>")
                    appendLine("Date: ${mail.receivedAtUtc ?: "No date"}")
                    appendLine("Subject: ${mail.subject}")
                    appendLine()
                    appendLine(
                        cleanMailText(
                            mail.bodyText.ifBlank { mail.bodyHtml }
                        ).ifBlank { "No message body available." }
                    )
                    appendLine()
                    appendLine("----------------------------------------")
                }
            }

        createWorkDeskTask(
            title = title,
            description = description,
            priority = "Normal",
            dueDate = "",
            requiresApproval = false,
            assignedExtensions = listOf(uiState.extension),
            teamLeadExtension = uiState.extension,
            watcherExtensions = emptyList(),
            checklistItems = emptyList()
        )

        uiState = uiState.copy(
            currentScreen = Screen.WorkDeskTask,
            status = "Conversation converted to WorkDesk task"
        )
    }

    private fun loadPhoneContacts() {

        val permission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            )

        if (
            permission !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(
                "PHONE_CONTACTS",
                "READ_CONTACTS permission is not granted"
            )

            phoneContacts =
                emptyList()

            return
        }

        lifecycleScope.launch {

            try {

                Log.d(
                    "PHONE_CONTACTS",
                    "Starting phone contact load..."
                )

                val loadedContacts =
                    mutableListOf<PhoneContactUi>()

                val projection =
                    arrayOf(
                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            ._ID,

                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .CONTACT_ID,

                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .DISPLAY_NAME,

                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .NUMBER,

                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .NORMALIZED_NUMBER
                    )

                val cursor =
                    contentResolver.query(
                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .CONTENT_URI,

                        projection,

                        null,
                        null,

                        ContactsContract
                            .CommonDataKinds
                            .Phone
                            .DISPLAY_NAME +
                                " COLLATE NOCASE ASC"
                    )

                if (cursor == null) {

                    Log.e(
                        "PHONE_CONTACTS",
                        "Contacts query returned null cursor"
                    )

                    phoneContacts =
                        emptyList()

                    return@launch
                }

                cursor.use {

                    Log.d(
                        "PHONE_CONTACTS",
                        "Raw cursor count=${it.count}"
                    )

                    val rowIdIndex =
                        it.getColumnIndex(
                            ContactsContract
                                .CommonDataKinds
                                .Phone
                                ._ID
                        )

                    val contactIdIndex =
                        it.getColumnIndex(
                            ContactsContract
                                .CommonDataKinds
                                .Phone
                                .CONTACT_ID
                        )

                    val nameIndex =
                        it.getColumnIndex(
                            ContactsContract
                                .CommonDataKinds
                                .Phone
                                .DISPLAY_NAME
                        )

                    val numberIndex =
                        it.getColumnIndex(
                            ContactsContract
                                .CommonDataKinds
                                .Phone
                                .NUMBER
                        )

                    val normalizedIndex =
                        it.getColumnIndex(
                            ContactsContract
                                .CommonDataKinds
                                .Phone
                                .NORMALIZED_NUMBER
                        )

                    while (
                        it.moveToNext()
                    ) {

                        val rowId =
                            if (rowIdIndex >= 0) {
                                it.getString(
                                    rowIdIndex
                                ).orEmpty()
                            } else {
                                ""
                            }

                        val contactId =
                            if (contactIdIndex >= 0) {
                                it.getString(
                                    contactIdIndex
                                ).orEmpty()
                            } else {
                                ""
                            }

                        val displayName =
                            if (nameIndex >= 0) {
                                it.getString(
                                    nameIndex
                                ).orEmpty()
                            } else {
                                ""
                            }

                        val phoneNumber =
                            if (numberIndex >= 0) {
                                it.getString(
                                    numberIndex
                                ).orEmpty()
                            } else {
                                ""
                            }

                        val normalizedNumber =
                            if (
                                normalizedIndex >= 0
                            ) {
                                it.getString(
                                    normalizedIndex
                                ).orEmpty()
                            } else {
                                ""
                            }

                        if (
                            phoneNumber.isBlank()
                        ) {
                            continue
                        }

                        loadedContacts.add(
                            PhoneContactUi(
                                id =
                                    rowId.ifBlank {
                                        contactId
                                    },

                                displayName =
                                    displayName
                                        .trim()
                                        .ifBlank {
                                            phoneNumber
                                        },

                                phoneNumber =
                                    phoneNumber
                                        .trim(),

                                normalizedNumber =
                                    normalizedNumber
                                        .trim()
                            )
                        )
                    }
                }

                phoneContacts =
                    loadedContacts
                        .distinctBy { contact ->

                            normalizeDevicePhoneNumber(
                                contact.normalizedNumber
                                    .ifBlank {
                                        contact.phoneNumber
                                    }
                            )
                        }
                        .sortedBy { contact ->
                            contact.displayName
                                .lowercase()
                        }

                // Refresh the visible caller after an asynchronous phonebook
                // load, without changing the number used by the SIP session.
                if (currentCallNumber.isNotBlank() &&
                    uiState.currentScreen in listOf(
                        Screen.IncomingCall,
                        Screen.ActiveCall
                    )
                ) {
                    val label = getDisplayNameForExtension(currentCallNumber)
                    uiState = uiState.copy(
                        activeNumber = label,
                        caller = if (currentCallIncoming) label else uiState.caller
                    )
                    SipCoreHolder.activeNumber = label
                }

                Log.i(
                    "PHONE_CONTACTS",
                    "Phone contacts loaded=${phoneContacts.size}"
                )

            } catch (
                exception: Exception
            ) {

                Log.e(
                    "PHONE_CONTACTS",
                    "Failed to read phone contacts",
                    exception
                )

                phoneContacts =
                    emptyList()
            }
        }
    }

    private fun normalizeDevicePhoneNumber(
        number: String
    ): String {

        return number
            .trim()
            .filter { character ->
                character.isDigit() ||
                        character == '+'
            }
    }

    private fun loadPstnWallet() {

        if (pstnWalletLoading) {
            return
        }

        val companyId =
            uiState.companyId

        val extension =
            uiState.extension.trim()

        val outboundNumber =
            uiState.outboundNumber.trim()

        if (
            companyId <= 0 ||
            extension.isBlank() ||
            outboundNumber.isBlank()
        ) {
            pstnWallet = null
            pstnWalletLoading = false
            pstnWalletError = ""
            return
        }

        lifecycleScope.launch {

            pstnWalletLoading = true
            pstnWalletError = ""

            try {

                Log.d(
                    "PSTN_WALLET",
                    "Loading wallet companyId=$companyId extension=$extension"
                )

                val result =
                    ApiClient.api.getPstnWallet(
                        companyId = companyId,
                        extension = extension
                    )

                if (!result.success) {
                    throw IllegalStateException(
                        "Unable to load PSTN wallet."
                    )
                }

                pstnWallet =
                    result

                Log.d(
                    "PSTN_WALLET",
                    """
                PSTN WALLET LOADED
                balance=${result.wallet?.balance}
                available=${result.wallet?.availableBalance}
                outboundRate=${result.did?.outboundRatePerMinute}
                inboundRate=${result.did?.inboundRatePerMinute}
                outboundMinutes=${result.estimatedOutboundMinutes}
                inboundMinutes=${result.estimatedInboundMinutes}
                """.trimIndent()
                )

            } catch (exception: Exception) {

                Log.e(
                    "PSTN_WALLET",
                    "Failed to load PSTN wallet",
                    exception
                )

                pstnWallet =
                    null

                pstnWalletError =
                    exception.message
                        ?: "Unable to load PSTN wallet."

            } finally {

                pstnWalletLoading =
                    false
            }
        }
    }

    private fun generatePstnTopupAccount(
        amount: Double
    ) {

        if (pstnTopupLoading) {
            return
        }

        val companyId =
            uiState.companyId

        val extension =
            uiState.extension
                .trim()

        val companyName =
            uiState.companyName
                .trim()

        val didNumber =
            pstnWallet
                ?.did
                ?.number
                ?.trim()
                .orEmpty()

        if (companyId <= 0) {

            pstnTopupError =
                "Company information is missing."

            return
        }

        if (extension.isBlank()) {

            pstnTopupError =
                "Extension is missing."

            return
        }

        if (didNumber.isBlank()) {

            pstnTopupError =
                "No PSTN number is assigned to this extension."

            return
        }

        if (amount <= 0.0) {

            pstnTopupError =
                "Enter a valid top-up amount."

            return
        }

        if (companyName.isBlank()) {

            pstnTopupError =
                "Company name is missing."

            return
        }

        lifecycleScope.launch {

            pstnTopupLoading =
                true

            pstnTopupError =
                ""

            pstnPaymentAccount =
                null

            try {

                Log.d(
                    "PSTN_TOPUP",
                    """
                ========================================
                GENERATING PSTN PAYMENT ACCOUNT
                companyId=$companyId
                companyName=$companyName
                extension=$extension
                didNumber=$didNumber
                amount=$amount
                ========================================
                """.trimIndent()
                )

                val request =
                    OsoftPayPstnTopupRequest(
                        purpose =
                            "PstnWalletTopUp",

                        companyId =
                            companyId,

                        /*
                         * These can remain null if your mobile
                         * session currently does not expose them.
                         *
                         * The gateway/middleware already maps
                         * payment using company + extension.
                         */
                        userId =
                            null,

                        planId =
                            null,

                        extensionId =
                            null,

                        extension =
                            extension,

                        didNumber =
                            didNumber,

                        amount =
                            amount,

                        companyName =
                            companyName,

                        /*
                         * See note below regarding email.
                         */
                        companyEmail =
                            getPstnPaymentEmail(),

                        callbackUrl =
                            ""
                    )

                Log.d(
                    "PSTN_TOPUP",
                    """
                PAYMENT REQUEST
                purpose=${request.purpose}
                companyId=${request.companyId}
                extension=${request.extension}
                didNumber=${request.didNumber}
                amount=${request.amount}
                companyName=${request.companyName}
                companyEmail=${request.companyEmail}
                """.trimIndent()
                )

                val result =
                    OsoftPayApiClient
                        .api
                        .createVirtualAccount(
                            request
                        )

                Log.d(
                    "PSTN_TOPUP",
                    """
                PAYMENT RESPONSE
                success=${result.success}
                status=${result.status}
                message=${result.message}
                bankName=${result.bankName}
                accountNumber=${result.accountNumber}
                accountName=${result.accountName}
                amount=${result.amount}
                paymentReference=${result.paymentReference}
                expiry=${result.expiry}
                """.trimIndent()
                )

                val succeeded =
                    result.success ||
                            result.status.equals(
                                "00",
                                ignoreCase = true
                            )

                if (!succeeded) {

                    throw IllegalStateException(
                        result.message
                            .ifBlank {
                                "Unable to generate payment account."
                            }
                    )
                }

                if (
                    result.accountNumber
                        .isBlank()
                ) {

                    throw IllegalStateException(
                        "The payment gateway did not return an account number."
                    )
                }

                pstnPaymentAccount =
                    result

                pstnTopupError =
                    ""

            } catch (
                exception: Exception
            ) {

                Log.e(
                    "PSTN_TOPUP",
                    "Failed to generate PSTN payment account",
                    exception
                )

                pstnPaymentAccount =
                    null

                pstnTopupError =
                    exception.message
                        ?: "Unable to generate payment account."

            } finally {

                pstnTopupLoading =
                    false
            }
        }
    }

    private fun getPstnPaymentEmail(): String {

        /*
         * Replace this when the logged-in session exposes
         * the company/admin email directly.
         *
         * OSOFTPAY requires CompanyEmail.
         */
        return "admin@sipcore.org"
    }

    private fun openSettings() {

        pstnWalletError = ""

        uiState =
            uiState.copy(
                currentScreen =
                    Screen.Settings
            )

        if (
            uiState.outboundNumber
                .isNotBlank()
        ) {
            loadPstnWallet()
        }
    }

    private val contactsPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts
                .RequestPermission()
        ) { granted ->

            Log.d(
                "PHONE_CONTACTS",
                "READ_CONTACTS result=$granted"
            )

            if (granted) {

                loadPhoneContacts()

            } else {

                phoneContacts =
                    emptyList()

                uiState =
                    uiState.copy(
                        status =
                            "Contacts permission was not granted."
                    )
            }
        }

    private fun openPhoneContacts() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) ==
            PackageManager.PERMISSION_GRANTED
        ) {

            loadPhoneContacts()

        } else {

            contactsPermissionLauncher.launch(
                Manifest.permission.READ_CONTACTS
            )
        }
    }

    private fun openMailMessage(
        mail: MailMessageDto
    ) {
        clearEmailAiResults()

        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("open mail") {
                val extension =
                    uiState.extension.trim()

                ApiClient.api.markMailRead(
                    messageId = mail.id,
                    extension = extension,
                    isRead = true
                )

                mailMessages =
                    mailMessages.map { existingMail ->
                        if (existingMail.id == mail.id) {
                            existingMail.copy(
                                isRead = true
                            )
                        } else {
                            existingMail
                        }
                    }

                val threadId =
                    mail.providerThreadId.trim()

                if (threadId.isNotBlank()) {
                    selectedMailThreadId =
                        threadId

                    mailThreadMessages =
                        ApiClient.api.getMailThread(
                            threadId = threadId,
                            extension = extension
                        )

                    selectedMailMessage =
                        mailThreadMessages
                            .firstOrNull {
                                it.id == mail.id
                            }
                            ?: mailThreadMessages
                                .firstOrNull()

                    uiState =
                        uiState.copy(
                            currentScreen =
                                Screen.EmailThread,
                            status =
                                "Conversation opened"
                        )
                } else {
                    selectedMailThreadId = ""
                    mailThreadMessages = emptyList()

                    val detail =
                        ApiClient.api.getMailMessage(
                            messageId = mail.id,
                            extension = extension
                        )

                    selectedMailMessage =
                        detail

                    uiState =
                        uiState.copy(
                            currentScreen =
                                Screen.EmailDetail,
                            status =
                                "Email opened"
                        )
                }
            }

            mailLoading = false
        }
    }

    private fun clearEmailAiResults() {
        emailAiLoading = false
        emailAiSummary = ""
        emailAiActionItems = emptyList()
        emailAiSuggestedReply = ""
        emailAiMeetingDetected = false
        emailAiMeetingTitle = ""
        emailAiMeetingTime = ""
    }

    private fun openMailThread(
        threadId: String
    ) {
        val cleanThreadId =
            threadId.trim()

        if (cleanThreadId.isBlank()) {
            mailError =
                "Conversation ID is missing."

            return
        }

        clearEmailAiResults()

        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend(
                "open mail thread"
            ) {
                val extension =
                    uiState.extension.trim()

                selectedMailThreadId =
                    cleanThreadId

                mailThreadMessages =
                    ApiClient.api.getMailThread(
                        threadId = cleanThreadId,
                        extension = extension
                    )

                selectedMailMessage =
                    mailThreadMessages
                        .maxByOrNull {
                            it.receivedAtUtc ?: ""
                        }
                        ?: mailThreadMessages
                            .firstOrNull()

                uiState =
                    uiState.copy(
                        currentScreen =
                            Screen.EmailThread,
                        status =
                            "Conversation opened"
                    )
            }

            mailLoading = false
        }
    }

    private fun downloadMailAttachment(attachment: MailAttachmentDto) {
        lifecycleScope.launch {
            attachmentDownloadProgress = 10
            attachmentPreviewError = ""

            safeRunSuspend("download mail attachment") {
                val response = ApiClient.api.downloadMailAttachment(
                    attachmentId = attachment.id,
                    extension = uiState.extension.trim()
                )

                if (!response.isSuccessful) {
                    throw Exception("Unable to download attachment.")
                }

                val body = response.body()
                    ?: throw Exception("Attachment file is empty.")

                attachmentDownloadProgress = 45

                val fileName = attachment.fileName.ifBlank {
                    "mail_attachment_${attachment.id}"
                }

                val file = File(cacheDir, fileName)
                file.writeBytes(body.bytes())

                val uri = FileProvider.getUriForFile(
                    this@MainActivity,
                    "${packageName}.fileprovider",
                    file
                )

                attachmentLocalUri = uri.toString()
                attachmentDownloadProgress = 100

                uiState = uiState.copy(status = "Attachment downloaded.")
            }
        }
    }

    private fun createWorkDeskTaskDraftFromAi(
        summary: String,
        actionItems: List<String>
    ) {
        val cleanActions =
            actionItems
                .map {
                    it.trim()
                }
                .filter {
                    it.isNotBlank()
                }
                .distinct()

        if (cleanActions.isEmpty()) {
            uiState = uiState.copy(
                status = "No AI action items are available."
            )

            return
        }

        val latestMail =
            mailThreadMessages.maxByOrNull {
                it.receivedAtUtc ?: ""
            }

        val threadSubject =
            latestMail
                ?.subject
                ?.let {
                    cleanMailText(it)
                }
                ?.ifBlank {
                    "Email Action Items"
                }
                ?: "Email Action Items"

        val taskDescription =
            buildString {
                if (summary.isNotBlank()) {
                    appendLine(summary.trim())
                    appendLine()
                }

                appendLine(
                    "Prepared from an email conversation using SIPCore AI."
                )

                if (selectedMailThreadId.isNotBlank()) {
                    appendLine(
                        "Email thread: $selectedMailThreadId"
                    )
                }
            }.trim()

        val checklistItems =
            cleanActions.mapIndexed { index, action ->
                val parts =
                    action.split(
                        ":",
                        " - ",
                        " — ",
                        limit = 2
                    )

                val checklistTitle =
                    parts
                        .firstOrNull()
                        ?.trim()
                        ?.take(150)
                        ?.ifBlank {
                            "Action ${index + 1}"
                        }
                        ?: "Action ${index + 1}"

                val checklistDescription =
                    if (parts.size > 1) {
                        parts[1]
                            .trim()
                            .ifBlank {
                                action
                            }
                    } else {
                        action
                    }

                CreateWorkTaskChecklistItemRequest(
                    title = checklistTitle,
                    description =
                        checklistDescription
                            .trim()
                            .ifBlank { null }
                )
            }

        pendingWorkDeskCreateDraft =
            WorkDeskCreateDraft(
                title = threadSubject,
                description = taskDescription,
                priority = "Normal",
                checklistItems = checklistItems
            )

        uiState = uiState.copy(
            currentScreen =
                Screen.WorkDeskCreateTask,
            status =
                "Review the generated WorkDesk task before creating it."
        )
    }

    private fun openAiSuggestedReply(
        original: MailMessageDetailDto,
        suggestedReply: String
    ) {
        val cleanReply = suggestedReply.trim()

        if (cleanReply.isBlank()) {
            uiState = uiState.copy(
                status = "No suggested reply is available."
            )
            return
        }

        mailError = ""
        emailComposeMode = "reply"
        emailComposeSource = original
        emailComposeInitialBody = cleanReply
        selectedEmailAttachments = emptyList()

        uiState = uiState.copy(
            currentScreen = Screen.EmailCompose,
            status = "AI suggested reply added. Review before sending."
        )
    }

    private fun openMailAttachmentWith(attachment: MailAttachmentDto) {
        val uriString = attachmentLocalUri

        if (uriString.isNullOrBlank()) {
            downloadMailAttachment(attachment)
            uiState = uiState.copy(status = "Download first, then tap Open with again.")
            return
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                uriString.toUri(),
                attachment.contentType.ifBlank { "*/*" }
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(intent, "Open attachment with"))
    }

    private fun shareMailAttachment(attachment: MailAttachmentDto) {
        val uriString = attachmentLocalUri

        if (uriString.isNullOrBlank()) {
            downloadMailAttachment(attachment)
            uiState = uiState.copy(status = "Download first, then tap Share again.")
            return
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = attachment.contentType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uriString.toUri())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(intent, "Share attachment"))
    }

    private fun startPresenceHeartbeat() {

        presenceHeartbeatJob?.cancel()

        presenceHeartbeatJob =
            lifecycleScope.launch {

                while (uiState.registered) {

                    try {

                        ApiClient.api.updatePresence(
                            PresenceRequest(
                                extension = uiState.extension
                            )
                        )

                        println("PRESENCE SUCCESS")

                    } catch (ex: Exception) {

                        println("PRESENCE FAILED")
                        println("TYPE = ${ex::class.java.name}")
                        println("MESSAGE = ${ex.message}")
                        println("CAUSE = ${ex.cause}")

                        ex.printStackTrace()
                    }

                    delay(30000)
                }
            }
    }

    private fun analyzeEmailThreadWithAi() {
        lifecycleScope.launch {
            emailAiLoading = true
            mailError = ""

            safeRunSuspend("analyze email thread") {
                val request = EmailAiAnalyzeRequest(
                    threadId = selectedMailThreadId,
                    messages = mailThreadMessages.map { mail ->
                        EmailAiMessageDto(
                            from = mail.fromName.ifBlank { mail.fromEmail },
                            email = mail.fromEmail,
                            subject = mail.subject,
                            date = mail.receivedAtUtc ?: "",
                            body = cleanMailText(mail.bodyText.ifBlank { mail.bodyHtml })
                        )
                    }
                )

                val result = ApiClient.api.analyzeEmailThread(request)

                emailAiSummary = result.summary
                emailAiActionItems = result.actionItems
                emailAiSuggestedReply = result.suggestedReply
                emailAiMeetingDetected = result.meetingDetected
                emailAiMeetingTitle = result.meetingTitle
                emailAiMeetingTime = result.meetingTime

                uiState = uiState.copy(status = "AI analysis complete")
            }

            emailAiLoading = false
        }
    }

    private fun createWorkDeskTasksFromAiActions(
        actionItems: List<String>
    ) {
        createWorkDeskTaskDraftFromAi(
            summary = emailAiSummary,
            actionItems = actionItems
        )
    }

    private fun updateWorkDeskTask(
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
    ) {
        Log.d("WORKDESK_UPDATE", "========================================")
        Log.d("WORKDESK_UPDATE", "updateWorkDeskTask ENTERED")
        Log.d("WORKDESK_UPDATE", "Task ID: ${task.taskId}")
        Log.d("WORKDESK_UPDATE", "Task company ID: ${task.companyId}")
        Log.d("WORKDESK_UPDATE", "Current company ID: ${uiState.companyId}")
        Log.d("WORKDESK_UPDATE", "Actor extension: ${uiState.extension}")

        lifecycleScope.launch {

            isEditingWorkTask = true
            editWorkTaskError = ""

            try {
                val actorExtension =
                    uiState.extension.trim()

                val effectiveCompanyId =
                    if (task.companyId > 0) {
                        task.companyId
                    } else {
                        uiState.companyId
                    }

                val cleanAssignees =
                    assignedExtensions
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinctBy { it.lowercase() }

                val cleanTeamLead =
                    teamLeadExtension
                        .trim()
                        .ifBlank {
                            cleanAssignees.firstOrNull().orEmpty()
                        }

                val cleanWatchers =
                    watcherExtensions
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .filterNot { watcher ->
                            cleanAssignees.any { assignee ->
                                assignee.equals(
                                    watcher,
                                    ignoreCase = true
                                )
                            }
                        }
                        .distinctBy { it.lowercase() }

                val cleanChecklistItems =
                    checklistItems.mapIndexedNotNull { index, item ->

                        val cleanTitle =
                            item.title.trim()

                        if (cleanTitle.isBlank()) {
                            null
                        } else {
                            UpdateWorkTaskChecklistItemRequest(
                                checklistItemId =
                                    item.checklistItemId
                                        ?.trim()
                                        ?.ifBlank { null },

                                title = cleanTitle,

                                description =
                                    item.description
                                        ?.trim()
                                        ?.ifBlank { null },

                                sortOrder =
                                    if (item.sortOrder > 0) {
                                        item.sortOrder
                                    } else {
                                        index + 1
                                    }
                            )
                        }
                    }

                if (actorExtension.isBlank()) {
                    throw IllegalStateException(
                        "Actor extension is missing."
                    )
                }

                if (effectiveCompanyId <= 0) {
                    throw IllegalStateException(
                        "Company ID is invalid."
                    )
                }

                if (task.taskId.isBlank()) {
                    throw IllegalStateException(
                        "Task ID is missing."
                    )
                }

                if (title.trim().isBlank()) {
                    throw IllegalStateException(
                        "Task title is required."
                    )
                }

                if (cleanAssignees.isEmpty()) {
                    throw IllegalStateException(
                        "At least one assignee is required."
                    )
                }

                if (cleanTeamLead.isBlank()) {
                    throw IllegalStateException(
                        "Team lead is required."
                    )
                }

                val request =
                    UpdateWorkTaskRequest(
                        actorExtension = actorExtension,
                        title = title.trim(),
                        description =
                            description.trim()
                                .ifBlank { "" },
                        priority =
                            priority.trim()
                                .ifBlank { "Normal" },
                        dueDate =
                            dueDate
                                ?.trim()
                                ?.ifBlank { null },
                        requiresApproval = requiresApproval,
                        assignedExtensions = cleanAssignees,
                        teamLeadExtension = cleanTeamLead,
                        watcherExtensions = cleanWatchers,
                        checklistItems = cleanChecklistItems
                    )

                Log.d(
                    "WORKDESK_UPDATE",
                    """
                REQUEST READY
                companyId=$effectiveCompanyId
                taskId=${task.taskId}
                actorExtension=${request.actorExtension}
                title=${request.title}
                description=${request.description}
                priority=${request.priority}
                dueDate=${request.dueDate}
                requiresApproval=${request.requiresApproval}
                assignedExtensions=${request.assignedExtensions}
                teamLeadExtension=${request.teamLeadExtension}
                watcherExtensions=${request.watcherExtensions}
                checklistItems=${request.checklistItems}
                """.trimIndent()
                )

                Log.d(
                    "WORKDESK_UPDATE",
                    "Calling Retrofit updateWorkTask..."
                )

                val response =
                    ApiClient.api.updateWorkTask(
                        companyId = effectiveCompanyId,
                        taskId = task.taskId.trim(),
                        request = request
                    )

                Log.d(
                    "WORKDESK_UPDATE",
                    "Retrofit call returned"
                )

                val errorBody =
                    response.errorBody()
                        ?.string()
                        .orEmpty()

                Log.d(
                    "WORKDESK_UPDATE",
                    "HTTP code: ${response.code()}"
                )

                Log.d(
                    "WORKDESK_UPDATE",
                    "HTTP successful: ${response.isSuccessful}"
                )

                Log.d(
                    "WORKDESK_UPDATE",
                    "Response body: ${response.body()}"
                )

                Log.d(
                    "WORKDESK_UPDATE",
                    "Error body: $errorBody"
                )

                if (!response.isSuccessful) {
                    throw IllegalStateException(
                        errorBody.ifBlank {
                            "Update failed with HTTP ${response.code()}."
                        }
                    )
                }

                val result =
                    response.body()
                        ?: throw IllegalStateException(
                            "The server returned an empty response."
                        )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message
                            ?: "The server rejected the task update."
                    )
                }

                Log.d(
                    "WORKDESK_UPDATE",
                    "TASK UPDATE SUCCESSFUL: ${result.message}"
                )

                selectedEditWorkTask = null

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState =
                    uiState.copy(
                        status =
                            result.message
                                ?: "Task updated successfully"
                    )

            } catch (exception: Exception) {

                Log.e(
                    "WORKDESK_UPDATE",
                    "TASK UPDATE FAILED",
                    exception
                )

                Log.e(
                    "WORKDESK_UPDATE",
                    "Error type: ${exception::class.java.name}"
                )

                Log.e(
                    "WORKDESK_UPDATE",
                    "Error message: ${exception.message}"
                )

                editWorkTaskError =
                    exception.message
                        ?: "Failed to update task."

                uiState =
                    uiState.copy(
                        status = editWorkTaskError
                    )

            } finally {

                isEditingWorkTask = false

                Log.d(
                    "WORKDESK_UPDATE",
                    "Update operation finished; isEditingWorkTask=false"
                )
            }
        }
    }

    private fun openWorkDeskTaskFromNotification(
        taskId: String,
        notificationCompanyId: String
    ) {
        val cleanTaskId = taskId.trim()

        if (cleanTaskId.isBlank()) return

        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                val effectiveCompanyId =
                    if (uiState.companyId > 0) {
                        uiState.companyId
                    } else {
                        notificationCompanyId.toIntOrNull() ?: 0
                    }

                if (effectiveCompanyId <= 0) {
                    uiState = uiState.copy(
                        status = "Opening WorkDesk task after login..."
                    )
                    return@launch
                }

                val detail =
                    ApiClient.api.getWorkTask(
                        companyId = effectiveCompanyId,
                        taskId = cleanTaskId,
                        extension = uiState.extension
                    )

                selectedWorkTaskDetail = detail

                workTasks =
                    (
                            workTasks.filterNot {
                                it.taskId == detail.task.taskId
                            } + detail.task
                            )
                        .distinctBy { it.taskId }

                workDeskTaskDetailsById =
                    workDeskTaskDetailsById +
                            (detail.task.taskId to detail)

                loadWorkDeskDashboard()
                loadWorkDeskCreateMeta()

                uiState = uiState.copy(
                    selectedTaskId = detail.task.taskId,
                    selectedTaskTitle = detail.task.title,
                    currentScreen = Screen.WorkDeskTask,
                    status = "Opened WorkDesk task"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Unable to open WorkDesk task"

                uiState = uiState.copy(
                    currentScreen = Screen.WorkDesk,
                    status = "Unable to open WorkDesk task"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }

    fun startWorkDeskAssigneeMeeting(
        task: WorkTaskDto,
        assignees: List<WorkTaskAssigneeDto>,
        isRecorded: Boolean = false,
        allowGuestJoin: Boolean = true,
        requireGuestApproval: Boolean = false,
        enableAiNotetaker: Boolean = false,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        if (meetingActionLoading) {
            onComplete?.invoke(
                false,
                "Another meeting action is already in progress."
            )
            return
        }

        val actorExtension =
            uiState.extension
                .trim()
                .substringBefore("@")

        /*
         * A federated WorkDesk task can belong to another company.
         *
         * The generated meeting must always be owned by the logged-in
         * meeting creator's company.
         */
        val meetingCompanyId =
            uiState.companyId

        val participantExtensions =
            assignees
                .map {
                    it.extensionNumber
                        .trim()
                        .substringBefore("@")
                }
                .filter {
                    it.isNotBlank()
                }
                .filterNot {
                    it.equals(
                        actorExtension,
                        ignoreCase = true
                    )
                }
                .distinctBy {
                    it.lowercase()
                }

        val cleanTaskTitle =
            task.title
                .trim()
                .ifBlank {
                    "WorkDesk Task"
                }

        Log.d(
            "WORKDESK_TEAM_CALL",
            """
            ========================================
            STARTING WORKDESK ASSIGNEE MEETING
            taskId=${task.taskId}
            taskCompanyId=${task.companyId}
            hostCompanyId=$meetingCompanyId
            actorExtension=$actorExtension
            participants=$participantExtensions
            isRecorded=$isRecorded
            allowGuestJoin=$allowGuestJoin
            requireGuestApproval=$requireGuestApproval
            enableAiNotetaker=$enableAiNotetaker
            ========================================
            """.trimIndent()
        )

        if (meetingCompanyId <= 0) {
            val message =
                "Your company ID is missing. Reload your account and try again."

            meetingsError =
                message

            uiState =
                uiState.copy(
                    status = message
                )

            Log.e(
                "WORKDESK_TEAM_CALL",
                message
            )

            onComplete?.invoke(
                false,
                message
            )

            return
        }

        if (actorExtension.isBlank()) {
            val message =
                "Your extension is missing."

            meetingsError =
                message

            uiState =
                uiState.copy(
                    status = message
                )

            Log.e(
                "WORKDESK_TEAM_CALL",
                message
            )

            onComplete?.invoke(
                false,
                message
            )

            return
        }

        if (participantExtensions.isEmpty()) {
            val message =
                "There are no other assignees available for this meeting."

            meetingsError =
                message

            uiState =
                uiState.copy(
                    status = message
                )

            Log.e(
                "WORKDESK_TEAM_CALL",
                message
            )

            onComplete?.invoke(
                false,
                message
            )

            return
        }

        lifecycleScope.launch {
            meetingActionLoading =
                true

            meetingActiveAction =
                "workdesk_assignee_meeting"

            meetingsError =
                ""

            try {
                val request =
                    CreateMeetingRequest(
                        title =
                            "Task Meeting: $cleanTaskTitle",

                        description =
                            buildString {
                                appendLine(
                                    "Instant meeting for WorkDesk task."
                                )

                                if (task.taskId.isNotBlank()) {
                                    appendLine(
                                        "Task ID: ${task.taskId}"
                                    )
                                }

                                /*
                                 * Keep the originating task company for
                                 * reference, but do not use it as the meeting
                                 * owner.
                                 */
                                if (task.companyId > 0) {
                                    appendLine(
                                        "Task company ID: ${task.companyId}"
                                    )
                                }
                            }.trim(),

                        createdByExtension =
                            actorExtension,

                        participantExtensions =
                            participantExtensions,

                        /*
                         * WorkDesk assignees are SIPCore extension
                         * participants, therefore no external participant
                         * entries are required here.
                         *
                         * Middleware resolves registered participant email
                         * addresses from their extensions for meeting email
                         * notifications.
                         */
                        externalParticipants =
                            emptyList(),

                        /*
                         * Call Assignees always creates an immediate meeting.
                         */
                        isInstant =
                            true,

                        isRecorded =
                            isRecorded,

                        /*
                         * Public link support now follows the same meeting
                         * creation contract as the Meetings page.
                         */
                        allowGuestJoin =
                            allowGuestJoin,

                        /*
                         * Guest approval only makes sense when public guest
                         * access is enabled.
                         */
                        requireGuestApproval =
                            allowGuestJoin &&
                                    requireGuestApproval,

                        /*
                         * Enables the SIPCore AI meeting notetaker when the
                         * creator selected it in the WorkDesk confirmation
                         * dialog.
                         */
                        enableAiNotetaker =
                            enableAiNotetaker
                    )

                Log.d(
                    "WORKDESK_TEAM_CALL",
                    """
                    CREATE REQUEST
                    endpointCompanyId=$meetingCompanyId
                    createdByExtension=${request.createdByExtension}
                    participants=${request.participantExtensions}
                    externalParticipants=${request.externalParticipants}
                    title=${request.title}
                    isInstant=${request.isInstant}
                    isRecorded=${request.isRecorded}
                    allowGuestJoin=${request.allowGuestJoin}
                    requireGuestApproval=${request.requireGuestApproval}
                    enableAiNotetaker=${request.enableAiNotetaker}
                    """.trimIndent()
                )

                val result =
                    ApiClient.api.createMeeting(
                        companyId =
                            meetingCompanyId,

                        request =
                            request
                    )

                Log.d(
                    "WORKDESK_TEAM_CALL",
                    """
                    CREATE RESPONSE
                    success=${result.success}
                    meetingId=${result.meetingId}
                    conferenceNumber=${result.conferenceNumber}
                    publicMeetingCode=${result.publicMeetingCode}
                    joinUrl=${result.joinUrl}
                    allowGuestJoin=${result.allowGuestJoin}
                    requireGuestApproval=${result.requireGuestApproval}
                    enableAiNotetaker=${result.enableAiNotetaker}
                    aiNotetakerStatus=${result.aiNotetakerStatus}
                    hasAiReport=${result.hasAiReport}
                    message=${result.message}
                    """.trimIndent()
                )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message
                            ?: "The assignee meeting could not be created."
                    )
                }

                if (result.meetingId.isBlank()) {
                    throw IllegalStateException(
                        "The meeting was created without a meeting ID."
                    )
                }

                selectedMeeting =
                    null

                meetingLiveMembers =
                    emptyList()

                uiState =
                    uiState.copy(
                        selectedMeetingId =
                            result.meetingId,

                        selectedMeetingTitle =
                            result.title.ifBlank {
                                "Task Meeting: $cleanTaskTitle"
                            },

                        selectedMeetingConferenceNumber =
                            result.conferenceNumber,

                        currentScreen =
                            Screen.MeetingDetail,

                        status =
                            result.message
                                ?: "Assignee meeting created"
                    )

                /*
                 * Reload the authoritative meeting after creation.
                 *
                 * This ensures Meeting Detail receives:
                 * - PublicMeetingCode
                 * - JoinUrl
                 * - AllowGuestJoin
                 * - RequireGuestApproval
                 * - EnableAiNotetaker
                 * - AiNotetakerStatus
                 * - HasAiReport
                 */
                loadSelectedMeeting(
                    meetingId =
                        result.meetingId,

                    fallbackCompanyId =
                        meetingCompanyId
                )

                loadMeetings()

                onComplete?.invoke(
                    true,
                    result.message
                        ?: "Assignee meeting created."
                )

            } catch (
                httpException: retrofit2.HttpException
            ) {
                val errorBody =
                    try {
                        httpException
                            .response()
                            ?.errorBody()
                            ?.string()
                            .orEmpty()
                    } catch (_: Exception) {
                        ""
                    }

                val message =
                    errorBody.ifBlank {
                        "Unable to create the assignee meeting. HTTP ${httpException.code()}."
                    }

                Log.e(
                    "WORKDESK_TEAM_CALL",
                    "HTTP ERROR BODY: $errorBody"
                )

                Log.e(
                    "WORKDESK_TEAM_CALL",
                    "Unable to create task meeting",
                    httpException
                )

                meetingsError =
                    message

                uiState =
                    uiState.copy(
                        status = message
                    )

                onComplete?.invoke(
                    false,
                    message
                )

            } catch (
                exception: Exception
            ) {
                val message =
                    exception.message
                        ?: "Unable to create the assignee meeting."

                Log.e(
                    "WORKDESK_TEAM_CALL",
                    "Unable to create task meeting",
                    exception
                )

                meetingsError =
                    message

                uiState =
                    uiState.copy(
                        status = message
                    )

                onComplete?.invoke(
                    false,
                    message
                )

            } finally {
                meetingActionLoading =
                    false

                meetingActiveAction =
                    null
            }
        }
    }

    fun sendWorkDeskAssigneeBroadcast(
        task: WorkTaskDto,
        assignees: List<WorkTaskAssigneeDto>,
        message: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        val sender =
            uiState.extension.trim()

        val cleanMessage =
            message.trim()

        val recipients =
            assignees
                .map { it.extensionNumber.trim() }
                .filter { it.isNotBlank() }
                .filterNot {
                    it.equals(
                        sender,
                        ignoreCase = true
                    )
                }
                .distinctBy { it.lowercase() }

        if (sender.isBlank()) {
            onComplete(
                false,
                "Your extension is missing."
            )
            return
        }

        if (cleanMessage.isBlank()) {
            onComplete(
                false,
                "Enter a broadcast message."
            )
            return
        }

        if (recipients.isEmpty()) {
            onComplete(
                false,
                "There are no other assignees to message."
            )
            return
        }

        lifecycleScope.launch {
            val fullMessage =
                buildString {
                    append("[WorkDesk: ")
                    append(
                        task.title
                            .trim()
                            .ifBlank {
                                "Task"
                            }
                    )
                    appendLine("]")
                    append(cleanMessage)
                }

            var sentCount = 0
            val failedRecipients =
                mutableListOf<String>()

            Log.d(
                "WORKDESK_BROADCAST",
                "Sending task ${task.taskId} broadcast from $sender to $recipients"
            )

            recipients.forEach { recipient ->
                val messageId =
                    UUID.randomUUID().toString()

                val now =
                    System.currentTimeMillis()

                try {
                    dao.insertMessage(
                        ChatMessageEntity(
                            messageId = messageId,
                            conversationId = recipient,
                            sender = sender,
                            body = fullMessage,
                            isMine = true,
                            sentAt = now,
                            status =
                                MessageStatus.Sending.name,
                            isDeleted = false,
                            reaction = null,
                            replyToId = null,
                            replyPreview = null
                        )
                    )

                    dao.saveConversation(
                        ConversationEntity(
                            extension = recipient,
                            lastMessage = fullMessage,
                            lastMessageAt = now,
                            unreadCount = 0
                        )
                    )

                    ApiClient.api.saveChatMessage(
                        SaveChatMessageRequest(
                            messageId = messageId,
                            conversationId =
                                getConversationId(
                                    sender,
                                    recipient
                                ),
                            senderExtension = sender,
                            receiverExtension = recipient,
                            body = fullMessage,
                            status =
                                MessageStatus.Sent.name,
                            isDeleted = false,
                            reaction = null,
                            replyToId = null,
                            replyPreview = null
                        )
                    )

                    dao.updateMessageStatus(
                        messageId,
                        MessageStatus.Sent.name
                    )

                    sentCount += 1

                    Log.d(
                        "WORKDESK_BROADCAST",
                        "Broadcast sent to $recipient as $messageId"
                    )

                } catch (exception: Exception) {
                    failedRecipients.add(recipient)

                    dao.updateMessageStatus(
                        messageId,
                        MessageStatus.Failed.name
                    )

                    Log.e(
                        "WORKDESK_BROADCAST",
                        "Broadcast failed for $recipient",
                        exception
                    )
                }
            }

            loadConversations()

            val success =
                failedRecipients.isEmpty()

            val resultMessage =
                when {
                    success ->
                        "Broadcast sent to $sentCount assignee${if (sentCount == 1) "" else "s"}."

                    sentCount > 0 ->
                        "Broadcast sent to $sentCount assignee${if (sentCount == 1) "" else "s"}; failed for ${failedRecipients.joinToString()}."

                    else ->
                        "Broadcast failed for all assignees."
                }

            uiState =
                uiState.copy(
                    status = resultMessage
                )

            onComplete(
                success || sentCount > 0,
                resultMessage
            )
        }
    }

    private fun loadMeetings() {
        val companyId = uiState.companyId
        val actorExtension = uiState.extension.trim()

        if (companyId <= 0 || actorExtension.isBlank()) {
            meetings = emptyList()
            meetingsError =
                "Company ID or extension is missing."

            return
        }

        lifecycleScope.launch {
            meetingsLoading = true
            meetingsError = ""

            try {
                val result =
                    ApiClient.api.getMeetings(
                        companyId = companyId,
                        extension = actorExtension
                    )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message
                            ?: "The server could not load meetings."
                    )
                }

                meetings =
                    result.meetings
                        .distinctBy {
                            it.meetingId
                        }

                /*
                 * Keep the selected meeting synchronized with the
                 * latest list response.
                 */
                val selectedId =
                    uiState.selectedMeetingId.trim()

                if (selectedId.isNotBlank()) {
                    meetings
                        .firstOrNull {
                            it.meetingId == selectedId
                        }
                        ?.let {
                            selectedMeeting = it
                        }
                }
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Failed to load meetings",
                    exception
                )

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Failed to load meetings."
                    )
            } finally {
                meetingsLoading = false
            }
        }
    }

    private fun createMeeting(
        title: String,
        description: String,
        participants: List<String>,
        isInstant: Boolean,
        isRecorded: Boolean
    ) {
        if (meetingActionLoading) {
            return
        }

        val companyId =
            uiState.companyId

        val actorExtension =
            uiState.extension.trim()

        val cleanTitle =
            title.trim()
                .ifBlank {
                    "SIPCore Meeting"
                }

        val cleanParticipants =
            participants
                .map {
                    it.trim()
                }
                .filter {
                    it.isNotBlank()
                }
                .filterNot {
                    it.equals(
                        actorExtension,
                        ignoreCase = true
                    )
                }
                .distinctBy {
                    it.lowercase()
                }

        if (companyId <= 0) {
            meetingsError =
                "Company ID is missing."

            return
        }

        if (actorExtension.isBlank()) {
            meetingsError =
                "Your extension is missing."

            return
        }

        lifecycleScope.launch {
            meetingActionLoading = true
            meetingActiveAction = "create"
            meetingsError = ""

            try {
                val result =
                    ApiClient.api.createMeeting(
                        companyId = companyId,
                        request =
                            CreateMeetingRequest(
                                title = cleanTitle,
                                description =
                                    description.trim(),
                                createdByExtension =
                                    actorExtension,
                                participantExtensions =
                                    cleanParticipants,
                                isInstant = isInstant,
                                isRecorded = isRecorded
                            )
                    )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message
                            ?: "The meeting could not be created."
                    )
                }

                uiState =
                    uiState.copy(
                        selectedMeetingId =
                            result.meetingId,
                        selectedMeetingTitle =
                            result.title,
                        selectedMeetingConferenceNumber =
                            result.conferenceNumber,
                        currentScreen =
                            Screen.MeetingDetail,
                        status =
                            result.message
                                ?: "Meeting created"
                    )

                meetingLiveMembers =
                    emptyList()

                /*
                 * Load the full meeting because CreateMeetingResponse
                 * is not the complete SipCoreMeetingDto.
                 */
                loadSelectedMeeting(
                    meetingId =
                        result.meetingId,
                    fallbackCompanyId =
                        companyId
                )

                loadMeetings()
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Failed to create meeting",
                    exception
                )

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Failed to create meeting."
                    )
            } finally {
                meetingActionLoading = false
                meetingActiveAction = null
            }
        }
    }

    private fun openMeeting(
        meeting: SipCoreMeetingDto
    ) {
        selectedMeeting = meeting
        meetingLiveMembers = emptyList()
        meetingsError = ""

        uiState =
            uiState.copy(
                selectedMeetingId =
                    meeting.meetingId,
                selectedMeetingTitle =
                    meeting.title,
                selectedMeetingConferenceNumber =
                    meeting.conferenceNumber,
                currentScreen =
                    Screen.MeetingDetail,
                status =
                    "Meeting opened"
            )

        /*
         * Reload the meeting to obtain its latest status,
         * lock state and other server-side updates.
         */
        loadSelectedMeeting(
            meetingId =
                meeting.meetingId,
            fallbackCompanyId =
                meeting.companyId
        )
    }

    private fun loadSelectedMeeting(
        meetingId: String = uiState.selectedMeetingId,
        fallbackCompanyId: Int? = null
    ) {
        val cleanMeetingId =
            meetingId.trim()

        val actorExtension =
            uiState.extension.trim()

        val meetingCompanyId =
            selectedMeeting
                ?.takeIf {
                    it.meetingId == cleanMeetingId
                }
                ?.companyId
                ?: meetings
                    .firstOrNull {
                        it.meetingId == cleanMeetingId
                    }
                    ?.companyId
                ?: fallbackCompanyId
                ?: uiState.companyId

        if (cleanMeetingId.isBlank()) {
            meetingsError =
                "Meeting ID is missing."

            return
        }

        if (actorExtension.isBlank()) {
            meetingsError =
                "Your extension is missing."

            return
        }

        if (meetingCompanyId <= 0) {
            meetingsError =
                "Meeting company ID is missing."

            return
        }

        lifecycleScope.launch {
            meetingsLoading = true
            meetingsError = ""

            try {
                val result =
                    ApiClient.api.getMeeting(
                        companyId =
                            meetingCompanyId,
                        meetingId =
                            cleanMeetingId,
                        extension =
                            actorExtension
                    )

                if (!result.success ||
                    result.meeting == null
                ) {
                    throw IllegalStateException(
                        result.message
                            ?: "Unable to load the meeting."
                    )
                }

                val loadedMeeting =
                    result.meeting

                selectedMeeting =
                    loadedMeeting

                uiState =
                    uiState.copy(
                        selectedMeetingId =
                            loadedMeeting.meetingId,
                        selectedMeetingTitle =
                            loadedMeeting.title,
                        selectedMeetingConferenceNumber =
                            loadedMeeting.conferenceNumber
                    )

                updateMeetingInList(
                    loadedMeeting
                )

                if (loadedMeeting.status.equals(
                        "Live",
                        ignoreCase = true
                    )
                ) {
                    refreshMeetingLive()
                } else {
                    meetingLiveMembers =
                        emptyList()
                }
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Failed to load selected meeting",
                    exception
                )

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Unable to load meeting."
                    )
            } finally {
                meetingsLoading = false
            }
        }
    }

    private fun joinMeeting(
        meeting: SipCoreMeetingDto
    ) {
        val number =
            meeting.conferenceNumber.trim()

        val currentExtension =
            uiState.extension.trim()

        val participantCompanyId =
            uiState.companyId

        selectedMeeting = meeting

        Log.d(
            "SIPCORE_MEETING_VOICE",
            """
            Voice-only join requested
            meetingId=${meeting.meetingId}
            companyId=${meeting.companyId}
            conferenceNumber=$number
            extension=$currentExtension
            status=${meeting.status}
            locked=${meeting.isLocked}
            registered=${uiState.registered}
            """.trimIndent()
        )

        if (!uiState.registered) {
            uiState = uiState.copy(
                status =
                    "Your SIP extension is not registered. Reconnect before joining."
            )
            return
        }

        if (number.isBlank()) {
            uiState = uiState.copy(
                status = "Conference number is empty."
            )
            return
        }

        if (meeting.meetingId.isBlank()) {
            uiState = uiState.copy(
                status = "Meeting ID is missing."
            )
            return
        }

        if (currentExtension.isBlank()) {
            uiState = uiState.copy(
                status = "Your extension is missing."
            )
            return
        }

        if (participantCompanyId <= 0) {
            uiState = uiState.copy(
                status = "Your company ID is missing."
            )
            return
        }

        if (meeting.companyId <= 0) {
            uiState = uiState.copy(
                status = "Meeting company ID is missing."
            )
            return
        }

        if (meeting.isLocked) {
            uiState = uiState.copy(
                status = "This meeting is locked."
            )
            return
        }

        if (!meeting.status.equals("Live", ignoreCase = true)) {
            uiState = uiState.copy(
                status =
                    if (meeting.status.equals("Ended", ignoreCase = true)) {
                        "This meeting has ended."
                    } else {
                        "This meeting has not started."
                    }
            )
            return
        }

        activeMeetingId =
            meeting.meetingId.trim()

        activeMeetingOwnerCompanyId =
            meeting.companyId

        activeMeetingParticipantCompanyId =
            participantCompanyId

        activeMeetingConferenceNumber =
            number

        activeMeetingExtension =
            currentExtension

        meetingJoinedReported = false
        meetingLeftReported = false
        meetingsError = ""

        Log.d(
            "SIPCORE_MEETING_ATTENDANCE",
            """
            Starting meeting call
            meetingId=$activeMeetingId
            ownerCompanyId=$activeMeetingOwnerCompanyId
            participantCompanyId=$activeMeetingParticipantCompanyId
            extension=$activeMeetingExtension
            conference=$activeMeetingConferenceNumber
            """.trimIndent()
        )

        rememberScreenBeforeCall()
        isCallMinimized = false
        currentCallNumber = number
        callStartedAt = System.currentTimeMillis()

        try {
            Log.d(
                "SIPCORE_MEETING_VOICE",
                "Calling SIP conference $number"
            )

            sipManager.makeCall(number)

            uiState = uiState.copy(
                activeNumber = number,
                caller = "",
                currentScreen = Screen.ActiveCall,
                status = "Joining meeting $number"
            )
        } catch (exception: Exception) {
            Log.e(
                "SIPCORE_MEETING_VOICE",
                "Unable to call conference $number",
                exception
            )

            clearActiveMeetingAttendanceTracking()

            uiState = uiState.copy(
                status =
                    exception.message
                        ?: "Unable to join the voice conference."
            )
        }
    }

    private fun isTrackedMeetingCall(): Boolean {

        val meetingId =
            activeMeetingId.trim()

        val meetingNumber =
            normalizeMeetingCallNumber(
                activeMeetingConferenceNumber
            )

        if (meetingId.isBlank() ||
            meetingNumber.isBlank()
        ) {
            return false
        }

        val activeNumber =
            normalizeMeetingCallNumber(
                uiState.activeNumber
                    .ifBlank {
                        currentCallNumber
                    }
                    .ifBlank {
                        uiState.caller
                    }
            )

        return activeNumber == meetingNumber
    }

    private fun normalizeMeetingCallNumber(
        value: String
    ): String {
        val clean =
            value
                .trim()
                .removePrefix("sip:")
                .substringBefore("@")
                .substringBefore(";")
                .trim()

        return clean
    }

    private fun reportMeetingJoinedIfNeeded() {

        if (!isTrackedMeetingCall()) {
            Log.d(
                "SIPCORE_MEETING_ATTENDANCE",
                "Connected call is not the tracked meeting call."
            )

            return
        }

        if (meetingJoinedReported) {
            return
        }

        val meetingId =
            activeMeetingId.trim()

        val ownerCompanyId =
            activeMeetingOwnerCompanyId

        val participantCompanyId =
            activeMeetingParticipantCompanyId

        val extension =
            activeMeetingExtension.trim()

        if (meetingId.isBlank() ||
            ownerCompanyId <= 0 ||
            participantCompanyId <= 0 ||
            extension.isBlank()
        ) {
            Log.e(
                "SIPCORE_MEETING_ATTENDANCE",
                """
            Cannot report joined:
            meetingId=$meetingId
            ownerCompanyId=$ownerCompanyId
            participantCompanyId=$participantCompanyId
            extension=$extension
            """.trimIndent()
            )

            return
        }

        /*
         * Prevent Connected and CONFIRMED from sending
         * duplicate joined requests.
         */
        meetingJoinedReported =
            true

        meetingLeftReported =
            false

        Log.d(
            "SIPCORE_MEETING_ATTENDANCE",
            "Reporting joined for meeting $meetingId"
        )

        lifecycleScope.launch {
            try {
                val result =
                    ApiClient.api
                        .markMeetingParticipantJoined(
                            companyId =
                                ownerCompanyId,

                            meetingId =
                                meetingId,

                            request =
                                MeetingParticipantPresenceRequest(
                                    participantCompanyId =
                                        participantCompanyId,

                                    extensionNumber =
                                        extension
                                )
                        )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message.ifBlank {
                            "The server could not record meeting attendance."
                        }
                    )
                }

                Log.d(
                    "SIPCORE_MEETING_ATTENDANCE",
                    "Joined recorded: ${result.joinedAt}"
                )

                meetingsError =
                    ""

                uiState =
                    uiState.copy(
                        status =
                            "Connected"
                    )

                /*
                 * Existing endpoint:
                 * GET /meetings/{meetingId}/live
                 */
                refreshMeetingLive()

            } catch (exception: Exception) {
                meetingJoinedReported =
                    false

                Log.e(
                    "SIPCORE_MEETING_ATTENDANCE",
                    "Failed to record JoinedAt",
                    exception
                )

                meetingsError =
                    "Conference connected, but JoinedAt could not be recorded: " +
                            (
                                    exception.message
                                        ?: "Unknown error"
                                    )
            }
        }
    }

    private fun reportMeetingLeftIfNeeded() {

        val meetingId =
            activeMeetingId.trim()

        /*
         * A normal non-meeting call has no tracked meeting ID.
         */
        if (meetingId.isBlank()) {
            return
        }

        /*
         * Do not send LeftAt when the meeting call never
         * reached Connected/CONFIRMED.
         */
        if (!meetingJoinedReported) {
            Log.d(
                "SIPCORE_MEETING_ATTENDANCE",
                "Meeting call ended before joining was recorded."
            )

            clearActiveMeetingAttendanceTracking()
            return
        }

        if (meetingLeftReported) {
            return
        }

        val ownerCompanyId =
            activeMeetingOwnerCompanyId

        val participantCompanyId =
            activeMeetingParticipantCompanyId

        val extension =
            activeMeetingExtension.trim()

        if (ownerCompanyId <= 0 ||
            participantCompanyId <= 0 ||
            extension.isBlank()
        ) {
            Log.e(
                "SIPCORE_MEETING_ATTENDANCE",
                "Cannot report LeftAt because meeting tracking is incomplete."
            )

            return
        }

        meetingLeftReported =
            true

        Log.d(
            "SIPCORE_MEETING_ATTENDANCE",
            "Reporting left for meeting $meetingId"
        )

        lifecycleScope.launch {
            try {
                val result =
                    ApiClient.api
                        .markMeetingParticipantLeft(
                            companyId =
                                ownerCompanyId,

                            meetingId =
                                meetingId,

                            request =
                                MeetingParticipantPresenceRequest(
                                    participantCompanyId =
                                        participantCompanyId,

                                    extensionNumber =
                                        extension
                                )
                        )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message.ifBlank {
                            "The server could not record the meeting exit."
                        }
                    )
                }

                Log.d(
                    "SIPCORE_MEETING_ATTENDANCE",
                    "Left recorded: ${result.leftAt}"
                )

                /*
                 * Refresh before clearing the tracked identity.
                 */
                refreshMeetingLiveFor(
                    ownerCompanyId =
                        ownerCompanyId,

                    meetingId =
                        meetingId,

                    extension =
                        extension
                )

                clearActiveMeetingAttendanceTracking()

            } catch (exception: Exception) {
                meetingLeftReported =
                    false

                Log.e(
                    "SIPCORE_MEETING_ATTENDANCE",
                    "Failed to record LeftAt",
                    exception
                )

                meetingsError =
                    "The call ended, but LeftAt could not be recorded: " +
                            (
                                    exception.message
                                        ?: "Unknown error"
                                    )
            }
        }
    }

    private fun refreshMeetingLiveFor(
        ownerCompanyId: Int,
        meetingId: String,
        extension: String
    ) {
        if (ownerCompanyId <= 0 ||
            meetingId.isBlank() ||
            extension.isBlank()
        ) {
            return
        }

        lifecycleScope.launch {
            try {
                val result =
                    ApiClient.api
                        .getLiveMeetingMembers(
                            companyId =
                                ownerCompanyId,

                            meetingId =
                                meetingId,

                            extension =
                                extension
                        )

                if (result.success) {
                    meetingLiveMembers =
                        result.liveMembers
                            .filter {
                                it.isLive &&
                                        !it.isKicked
                            }
                            .distinctBy {
                                if (it.memberId.isNotBlank()) {
                                    "member:${it.memberId}"
                                } else {
                                    "participant:" +
                                            "${it.companyId}:" +
                                            it.extensionNumber
                                                .lowercase()
                                }
                            }
                }

            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETING_ATTENDANCE",
                    "Failed to refresh live members after attendance update.",
                    exception
                )
            }
        }
    }



    private fun clearActiveMeetingAttendanceTracking() {

        Log.d(
            "SIPCORE_MEETING_ATTENDANCE",
            "Clearing meeting attendance tracking."
        )

        activeMeetingId =
            ""

        activeMeetingOwnerCompanyId =
            0

        activeMeetingParticipantCompanyId =
            0

        activeMeetingConferenceNumber =
            ""

        activeMeetingExtension =
            ""

        meetingJoinedReported =
            false

        meetingLeftReported =
            false
    }

    private fun refreshMeetingLive() {
        if (meetingLiveLoading) {
            return
        }

        val meetingId =
            uiState.selectedMeetingId.trim()

        val actorExtension =
            uiState.extension.trim()

        val meetingCompanyId =
            getSelectedMeetingCompanyId()

        if (meetingId.isBlank()) {
            meetingsError =
                "Meeting ID is missing."

            return
        }

        if (actorExtension.isBlank()) {
            meetingsError =
                "Your extension is missing."

            return
        }

        if (meetingCompanyId <= 0) {
            meetingsError =
                "Meeting company ID is missing."

            return
        }

        lifecycleScope.launch {
            meetingLiveLoading = true
            meetingsError = ""

            try {
                val result =
                    ApiClient.api.getLiveMeetingMembers(
                        companyId =
                            meetingCompanyId,
                        meetingId =
                            meetingId,
                        extension =
                            actorExtension
                    )

                if (!result.success) {
                    throw IllegalStateException(
                        "Unable to load live members."
                    )
                }

                meetingLiveMembers =
                    result.liveMembers
                        .filter {
                            it.isLive &&
                                    !it.isKicked
                        }
                        .distinctBy {
                            when {
                                it.memberId.isNotBlank() ->
                                    "member:${it.memberId}"

                                else ->
                                    "participant:" +
                                            "${it.companyId}:" +
                                            it.extensionNumber
                                                .lowercase()
                            }
                        }
                        .sortedWith(
                            compareByDescending<MeetingLiveMemberDto> {
                                it.role.equals(
                                    "Host",
                                    ignoreCase = true
                                )
                            }.thenBy {
                                it.displayName
                                    .ifBlank {
                                        it.extensionNumber
                                    }
                            }
                        )
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Failed to load live members",
                    exception
                )

                meetingLiveMembers =
                    emptyList()

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Unable to load live members."
                    )
            } finally {
                meetingLiveLoading = false
            }
        }
    }

    private fun startMeeting() {
        performMeetingControl(
            actionName = "start"
        ) { companyId, meetingId, actorExtension ->

            ApiClient.api.startMeeting(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingActionRequest(
                        actorExtension =
                            actorExtension
                    )
            )
        }
    }

    private fun endMeeting() {
        performMeetingControl(
            actionName = "end"
        ) { companyId, meetingId, actorExtension ->

            ApiClient.api.endMeeting(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingActionRequest(
                        actorExtension =
                            actorExtension
                    )
            )
        }
    }

    private fun lockMeeting() {
        performMeetingControl(
            actionName = "lock"
        ) { companyId, meetingId, actorExtension ->

            ApiClient.api.lockMeeting(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingActionRequest(
                        actorExtension =
                            actorExtension
                    )
            )
        }
    }

    private fun unlockMeeting() {
        performMeetingControl(
            actionName = "unlock"
        ) { companyId, meetingId, actorExtension ->

            ApiClient.api.unlockMeeting(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingActionRequest(
                        actorExtension =
                            actorExtension
                    )
            )
        }
    }

    private fun performMeetingControl(
        actionName: String,
        apiAction:
        suspend (
            companyId: Int,
            meetingId: String,
            actorExtension: String
        ) -> MeetingControlResponse
    ) {
        if (meetingActionLoading) {
            return
        }

        val meetingId =
            uiState.selectedMeetingId.trim()

        val actorExtension =
            uiState.extension.trim()

        val meetingCompanyId =
            getSelectedMeetingCompanyId()

        if (meetingId.isBlank()) {
            meetingsError =
                "Meeting ID is missing."

            return
        }

        if (actorExtension.isBlank()) {
            meetingsError =
                "Your extension is missing."

            return
        }

        if (meetingCompanyId <= 0) {
            meetingsError =
                "Meeting company ID is missing."

            return
        }

        lifecycleScope.launch {
            meetingActionLoading = true
            meetingActiveAction = actionName
            meetingsError = ""

            try {
                val result =
                    apiAction(
                        meetingCompanyId,
                        meetingId,
                        actorExtension
                    )

                if (!result.success ||
                    result.meeting == null
                ) {
                    throw IllegalStateException(
                        result.message
                            ?: "Meeting action failed."
                    )
                }

                val updatedMeeting =
                    result.meeting

                selectedMeeting =
                    updatedMeeting

                uiState =
                    uiState.copy(
                        selectedMeetingId =
                            updatedMeeting.meetingId,
                        selectedMeetingTitle =
                            updatedMeeting.title,
                        selectedMeetingConferenceNumber =
                            updatedMeeting.conferenceNumber,
                        status =
                            when (actionName) {
                                "start" ->
                                    "Meeting started"

                                "end" ->
                                    "Meeting ended"

                                "lock" ->
                                    "Meeting locked"

                                "unlock" ->
                                    "Meeting unlocked"

                                else ->
                                    "Meeting updated"
                            }
                    )

                updateMeetingInList(
                    updatedMeeting
                )

                when (actionName) {
                    "start",
                    "unlock" -> {
                        refreshMeetingLive()
                    }

                    "end" -> {
                        meetingLiveMembers =
                            emptyList()
                    }

                    "lock" -> {
                        /*
                         * Existing connected members may remain, so
                         * retain and refresh the live-member list.
                         */
                        refreshMeetingLive()
                    }
                }

                loadMeetings()
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Meeting action $actionName failed",
                    exception
                )

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Meeting action failed."
                    )
            } finally {
                meetingActionLoading = false
                meetingActiveAction = null
            }
        }
    }

    private fun muteMeetingMember(
        member: MeetingLiveMemberDto
    ) {
        performMeetingMemberAction(
            actionName = "mute",
            member = member
        ) { companyId, meetingId, actorExtension, memberId ->

            ApiClient.api.muteMeetingMember(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingMemberActionRequest(
                        actorExtension =
                            actorExtension,
                        memberId =
                            memberId
                    )
            )
        }
    }

    private fun unmuteMeetingMember(
        member: MeetingLiveMemberDto
    ) {
        performMeetingMemberAction(
            actionName = "unmute",
            member = member
        ) { companyId, meetingId, actorExtension, memberId ->

            ApiClient.api.unmuteMeetingMember(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingMemberActionRequest(
                        actorExtension =
                            actorExtension,
                        memberId =
                            memberId
                    )
            )
        }
    }

    private fun kickMeetingMember(
        member: MeetingLiveMemberDto
    ) {
        performMeetingMemberAction(
            actionName = "kick",
            member = member
        ) { companyId, meetingId, actorExtension, memberId ->

            ApiClient.api.kickMeetingMember(
                companyId = companyId,
                meetingId = meetingId,
                request =
                    MeetingMemberActionRequest(
                        actorExtension =
                            actorExtension,
                        memberId =
                            memberId
                    )
            )
        }
    }

    private fun performMeetingMemberAction(
        actionName: String,
        member: MeetingLiveMemberDto,
        apiAction:
        suspend (
            companyId: Int,
            meetingId: String,
            actorExtension: String,
            memberId: String
        ) -> SimpleSuccessResponse
    ) {
        if (meetingActionLoading) {
            return
        }

        val meetingId =
            uiState.selectedMeetingId.trim()

        val actorExtension =
            uiState.extension.trim()

        val meetingCompanyId =
            getSelectedMeetingCompanyId()

        val memberId =
            member.memberId.trim()

        if (meetingId.isBlank()) {
            meetingsError =
                "Meeting ID is missing."

            return
        }

        if (actorExtension.isBlank()) {
            meetingsError =
                "Your extension is missing."

            return
        }

        if (meetingCompanyId <= 0) {
            meetingsError =
                "Meeting company ID is missing."

            return
        }

        if (memberId.isBlank()) {
            meetingsError =
                "The conference member ID is missing."

            return
        }

        lifecycleScope.launch {
            meetingActionLoading = true

            meetingActiveAction =
                "${actionName}_${memberId}"

            meetingsError = ""

            try {
                val result =
                    apiAction(
                        meetingCompanyId,
                        meetingId,
                        actorExtension,
                        memberId
                    )

                if (!result.success) {
                    throw IllegalStateException(
                        result.message
                            ?: "Participant action failed."
                    )
                }

                uiState =
                    uiState.copy(
                        status =
                            when (actionName) {
                                "mute" ->
                                    "Participant muted"

                                "unmute" ->
                                    "Participant unmuted"

                                "kick" ->
                                    "Participant removed"

                                else ->
                                    "Participant updated"
                            }
                    )

                /*
                 * Optimistic local update. The API refresh below
                 * remains the source of truth.
                 */
                meetingLiveMembers =
                    when (actionName) {
                        "mute" ->
                            meetingLiveMembers.map {
                                if (it.memberId ==
                                    memberId
                                ) {
                                    it.copy(
                                        isMuted = true
                                    )
                                } else {
                                    it
                                }
                            }

                        "unmute" ->
                            meetingLiveMembers.map {
                                if (it.memberId ==
                                    memberId
                                ) {
                                    it.copy(
                                        isMuted = false
                                    )
                                } else {
                                    it
                                }
                            }

                        "kick" ->
                            meetingLiveMembers.filterNot {
                                it.memberId ==
                                        memberId
                            }

                        else ->
                            meetingLiveMembers
                    }

                refreshMeetingLive()
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_MEETINGS",
                    "Participant action $actionName failed",
                    exception
                )

                meetingsError =
                    meetingErrorMessage(
                        exception,
                        "Participant action failed."
                    )
            } finally {
                meetingActionLoading = false
                meetingActiveAction = null
            }
        }
    }

    private fun getSelectedMeetingCompanyId():
            Int {

        val selectedId =
            uiState.selectedMeetingId.trim()

        return selectedMeeting
            ?.takeIf {
                it.meetingId == selectedId
            }
            ?.companyId
            ?: meetings
                .firstOrNull {
                    it.meetingId == selectedId
                }
                ?.companyId
            ?: uiState.companyId
    }

    private fun updateMeetingInList(
        updatedMeeting: SipCoreMeetingDto
    ) {
        val existingIndex =
            meetings.indexOfFirst {
                it.meetingId ==
                        updatedMeeting.meetingId
            }

        meetings =
            if (existingIndex >= 0) {
                meetings.toMutableList()
                    .apply {
                        this[existingIndex] =
                            updatedMeeting
                    }
            } else {
                listOf(updatedMeeting) +
                        meetings
            }
    }

    private fun meetingErrorMessage(
        exception: Exception,
        fallback: String
    ): String {
        val message =
            exception.message
                ?.trim()
                .orEmpty()

        return message.ifBlank {
            fallback
        }
    }

    private fun stopPresenceHeartbeat() {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
    }

    private fun openWorkDeskAttachmentPicker(task: WorkTaskDto) {
        pendingWorkDeskAttachmentTask = task
        workDeskAttachmentPicker.launch("*/*")
    }

    private fun loadWorkDeskCreateMeta() {
        lifecycleScope.launch {
            try {
                workTaskTemplates =
                    ApiClient.api.getWorkTaskTemplates(
                        companyId = uiState.companyId
                    )

                workTaskCreators =
                    ApiClient.api.getWorkTaskCreators(
                        companyId = uiState.companyId
                    )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workTaskTemplates = emptyList()
                workTaskCreators = emptyList()

                uiState = uiState.copy(
                    status = "Failed to load WorkDesk create options"
                )
            }
        }
    }

    private fun uploadWorkDeskAttachment(
        task: WorkTaskDto,
        uriString: String
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                val uri = Uri.parse(uriString)

                val inputStream =
                    contentResolver.openInputStream(uri)
                        ?: throw Exception("Unable to open selected file")

                val bytes =
                    inputStream.use {
                        it.readBytes()
                    }

                val mimeType =
                    contentResolver.getType(uri)
                        ?: "application/octet-stream"

                val fileName =
                    getFileNameFromUri(uri)
                        .ifBlank {
                            "workdesk_attachment_${System.currentTimeMillis()}"
                        }

                val requestBody =
                    bytes.toRequestBody(
                        mimeType.toMediaTypeOrNull()
                    )

                val filePart =
                    MultipartBody.Part.createFormData(
                        name = "file",
                        filename = fileName,
                        body = requestBody
                    )

                val uploadedBy =
                    uiState.extension.toRequestBody(
                        "text/plain".toMediaTypeOrNull()
                    )

                ApiClient.api.uploadWorkTaskAttachment(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    file = filePart,
                    uploadedByExtension = uploadedBy
                )

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState = uiState.copy(
                    status = "Attachment uploaded"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Attachment upload failed"

                uiState = uiState.copy(
                    status = "Attachment upload failed"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun getFileNameFromUri(uri: Uri): String {
        return try {
            var result = ""

            val cursor =
                contentResolver.query(
                    uri,
                    null,
                    null,
                    null,
                    null
                )

            cursor?.use {
                val nameIndex =
                    it.getColumnIndex(
                        android.provider.OpenableColumns.DISPLAY_NAME
                    )

                if (it.moveToFirst() && nameIndex >= 0) {
                    result = it.getString(nameIndex) ?: ""
                }
            }

            result
        } catch (_: Exception) {
            ""
        }
    }

    private fun loadWorkDeskTaskDetail(task: WorkTaskDto) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                selectedWorkTaskDetail =
                    ApiClient.api.getWorkTask(
                        companyId = uiState.companyId,
                        taskId = task.taskId,
                        extension = uiState.extension
                    )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to load task detail"

                selectedWorkTaskDetail = null

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun loadWorkDeskTasks() {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                val tasks =
                    ApiClient.api.getMyWorkTasks(
                        companyId = uiState.companyId,
                        extension = uiState.extension
                    )

                workTasks = tasks

                val detailsMap = mutableMapOf<String, WorkTaskDetailResponse>()

                tasks.forEach { task ->
                    try {
                        val detail =
                            ApiClient.api.getWorkTask(
                                companyId = uiState.companyId,
                                taskId = task.taskId,
                                extension = uiState.extension
                            )

                        detailsMap[task.taskId] = detail

                    } catch (ex: Exception) {
                        ex.printStackTrace()
                    }
                }

                workDeskTaskDetailsById = detailsMap

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to load WorkDesk tasks"

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun loadWorkDeskDashboard() {
        lifecycleScope.launch {
            try {
                workDeskDashboard =
                    ApiClient.api.getWorkDeskDashboard(
                        companyId = uiState.companyId,
                        extension = uiState.extension
                    )
            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskDashboard = null

                uiState = uiState.copy(
                    status = "Failed to load WorkDesk dashboard"
                )
            }
        }
    }

    private fun createWorkDeskTask(
        title: String,
        description: String,
        priority: String,
        dueDate: String,
        requiresApproval: Boolean,
        assignedExtensions: List<String>,
        teamLeadExtension: String,
        watcherExtensions: List<String>,
        checklistItems: List<CreateWorkTaskChecklistItemRequest>
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                ApiClient.api.createWorkTask(
                    companyId = uiState.companyId,
                    request =
                        CreateWorkTaskRequest(
                            title = title,
                            description = description,
                            createdByExtension = uiState.extension,
                            assignedExtensions = assignedExtensions,
                            teamLeadExtension = teamLeadExtension,
                            watcherExtensions = watcherExtensions,
                            priority = priority,
                            dueDate = dueDate.ifBlank { null },
                            requiresApproval = requiresApproval,
                            checklistItems = checklistItems,

                            //workDeskTaskDetailsById = workDeskTaskDetailsById,
                        )
                )

                loadWorkDeskTasks()

                uiState = uiState.copy(
                    status = "Task created"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to create task"

                uiState = uiState.copy(
                    status = "Failed to create task"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun updateWorkDeskTaskStatus(
        task: WorkTaskDto,
        status: String
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                ApiClient.api.updateWorkTaskStatus(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    request = UpdateWorkTaskStatusRequest(
                        extensionNumber = uiState.extension,
                        status = status
                    )
                )

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState = uiState.copy(
                    status = "Task updated"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to update task"

                uiState = uiState.copy(
                    status = "Failed to update task"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun approveOrRejectWorkDeskTask(
        task: WorkTaskDto,
        approved: Boolean
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                println("WORKDESK APPROVAL CLICKED")
                println("TASK ID = ${task.taskId}")
                println("APPROVED = $approved")
                println("ACTOR = ${uiState.extension}")
                println("STATUS BEFORE = ${task.status}")
                println("APPROVAL BEFORE = ${task.approvalStatus}")

                val result =
                    ApiClient.api.approveWorkTask(
                        companyId = uiState.companyId,
                        taskId = task.taskId,
                        request = ApproveTaskRequest(
                            actorExtension = uiState.extension,
                            approved = approved,
                            note = if (approved) "Approved" else "Rejected"
                        )
                    )

                println("WORKDESK APPROVAL SUCCESS = $result")

                loadWorkDeskTasks()
                loadWorkDeskDashboard()

                uiState = uiState.copy(
                    status = if (approved) "Task approved" else "Task rejected"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Approval update failed"

                uiState = uiState.copy(
                    status = "Approval update failed"
                )

                println("WORKDESK APPROVAL FAILED")
                println(ex.message)

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun addWorkDeskTaskReply(
        task: WorkTaskDto,
        parentComment: WorkTaskCommentDto,
        message: String
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                ApiClient.api.addWorkTaskComment(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    request = AddWorkTaskCommentRequest(
                        extensionNumber = uiState.extension,
                        body = message,
                        parentCommentId = parentComment.commentId
                    )
                )

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState = uiState.copy(
                    status = "Reply added"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to add reply"

                uiState = uiState.copy(
                    status = "Failed to add reply"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }

    private fun openWorkDeskAttachment(url: String) {
        val cleanUrl = url.trim()

        if (cleanUrl.isBlank()) {
            uiState = uiState.copy(status = "Attachment link is empty")
            return
        }

        val browserUrl =
            when {
                cleanUrl.startsWith("http://", ignoreCase = true) ||
                        cleanUrl.startsWith("https://", ignoreCase = true) ->
                    cleanUrl

                cleanUrl.startsWith("/") ->
                    "https://softworks-us.org$cleanUrl"

                else ->
                    "https://softworks-us.org/$cleanUrl"
            }

        try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                browserUrl.toUri()
            ).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }

            startActivity(intent)

        } catch (ex: Exception) {
            ex.printStackTrace()

            uiState = uiState.copy(
                status = "Unable to open attachment"
            )
        }
    }

    private fun addWorkDeskTaskComment(
        task: WorkTaskDto,
        message: String
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                ApiClient.api.addWorkTaskComment(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    request = AddWorkTaskCommentRequest(
                        extensionNumber = uiState.extension,
                        body = message,
                        parentCommentId = null
                    )
                )

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState = uiState.copy(
                    status = "Comment added"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to add comment"

                uiState = uiState.copy(
                    status = "Failed to add comment"
                )

            } finally {
                workDeskLoading = false
            }
        }
    }



    private fun startPresenceRefresh() {
        presenceJob?.cancel()

        presenceJob = lifecycleScope.launch {
            delay(3000)

            while (uiState.registered) {
                safeRunSuspend("presence refresh") {
                    loadContactsOnce()
                }

                delay(30000)
            }
        }
    }

    private fun stopPresenceRefresh() {
        presenceJob?.cancel()
        presenceJob = null
    }

    private fun updateConferenceUi() {
        uiState = uiState.copy(
            conferenceParticipants = conferenceMembers.toList()
        )
    }

    private fun toggleWorkDeskChecklistItem(
        task: WorkTaskDto,
        item: WorkTaskChecklistItemDto,
        completed: Boolean
    ) {
        lifecycleScope.launch {
            workDeskLoading = true
            workDeskError = ""

            try {
                ApiClient.api.completeChecklistItem(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    checklistItemId = item.checklistItemId,
                    request = CompleteChecklistItemRequest(
                        actorExtension = uiState.extension,
                        isCompleted = completed
                    )
                )

                loadWorkDeskTasks()
                loadWorkDeskDashboard()
                loadWorkDeskTaskDetail(task)

                uiState = uiState.copy(
                    status = "Checklist updated"
                )

            } catch (ex: Exception) {
                ex.printStackTrace()

                workDeskError =
                    ex.message ?: "Failed to update checklist"

                uiState = uiState.copy(
                    status = "Failed to update checklist"
                )
            } finally {
                workDeskLoading = false
            }
        }
    }

    private suspend fun loadMailFolders(accountId: Long) {
        val extension = uiState.extension.trim()

        if (accountId <= 0L || extension.isBlank()) {
            mailFolders = emptyList()
            selectedMailFolderId = null
            return
        }

        mailFolders = ApiClient.api.getMailFolders(
            accountId = accountId,
            extension = extension
        )

        selectedMailFolderId =
            mailFolders.firstOrNull { it.name.equals("Inbox", ignoreCase = true) }?.id
                ?: mailFolders.firstOrNull()?.id
    }

    private fun openWorkDeskHome() {
        loadWorkDeskDashboard()
        loadWorkDeskTasks()
        loadWorkDeskCreateMeta()

        navigateSafely(Screen.WorkDesk)
    }

    private fun openWorkDeskTasks() {
        loadWorkDeskTasks()

        uiState = uiState.copy(
            selectedTaskId = "",
            selectedTaskTitle = "",
            currentScreen = Screen.WorkDeskTask
        )
    }

    private fun openWorkDeskApprovals() {
        loadWorkDeskTasks()
        loadWorkDeskDashboard()

        navigateSafely(Screen.WorkDeskApprovals)
    }

    private fun openWorkDeskTaskDetail(task: WorkTaskDto) {
        loadWorkDeskTaskDetail(task)

        uiState = uiState.copy(
            selectedTaskId = task.taskId,
            selectedTaskTitle = task.title,
            currentScreen = Screen.WorkDeskTask
        )
    }
    private fun composeReplyAll(mail: MailMessageDetailDto) {
        mailError = ""
        emailComposeMode = "replyAll"
        emailComposeSource = mail
        emailComposeInitialBody = ""
        selectedEmailAttachments = emptyList()

        uiState = uiState.copy(currentScreen = Screen.EmailCompose)
    }
    private fun sendComposedMail(request: EmailComposeRequest) {
        if (mailLoading) return

        // Keep compose state intact until the send API has completed.
        // In particular, do not clear emailComposeSource before navigating.
        mailError = ""
        mailLoading = true
        uiState = uiState.copy(status = "Sending email...")

        lifecycleScope.launch {
            try {
                val extension = uiState.extension.trim()
                val source = emailComposeSource
                val composeMode = emailComposeMode

                when (composeMode) {
                    "reply" -> {
                        if (source == null) throw Exception("Original email not found.")

                        ApiClient.api.replyMail(
                            ReplyMailRequest(
                                accountId = request.accountId,
                                originalMessageId = source.id,
                                extension = extension,
                                bodyHtml = request.bodyHtml
                            )
                        )
                    }

                    "replyAll" -> {
                        if (source == null) throw Exception("Original email not found.")

                        ApiClient.api.replyAllMail(
                            ReplyMailRequest(
                                accountId = request.accountId,
                                originalMessageId = source.id,
                                extension = extension,
                                bodyHtml = request.bodyHtml
                            )
                        )
                    }

                    "forward" -> {
                        if (source == null) throw Exception("Original email not found.")

                        ApiClient.api.forwardMail(
                            ForwardMailRequest(
                                accountId = request.accountId,
                                originalMessageId = source.id,
                                extension = extension,
                                to = request.to,
                                cc = request.cc,
                                bcc = request.bcc,
                                bodyHtml = request.bodyHtml
                            )
                        )
                    }

                    else -> {
                        ApiClient.api.sendMail(
                            SendMailRequest(
                                mailAccountId = request.accountId,
                                extension = extension,
                                to = request.to,
                                cc = request.cc,
                                bcc = request.bcc,
                                subject = request.subject,
                                bodyHtml = request.bodyHtml,
                                bodyText = request.bodyText
                            )
                        )
                    }
                }

                // The reply/send API returned successfully. Return to the
                // mailbox immediately; refresh is not part of send success.
                uiState = uiState.copy(
                    currentScreen = Screen.Email,
                    status = "Email sent successfully."
                )

                emailComposeMode = "new"
                emailComposeSource = null
                emailComposeInitialBody = ""
                selectedEmailAttachments = emptyList()

                try {
                    activeMailAccount?.id?.let { accountId ->
                        ApiClient.api.syncMailAccount(accountId, extension)
                        loadMailMessages(accountId, selectedMailFolderId)
                    }
                } catch (refreshException: CancellationException) {
                    throw refreshException
                } catch (refreshException: Exception) {
                    // The email was sent. A mailbox refresh error must not
                    // take the user back to the now-empty compose form.
                    Log.w("SIPCORE_EMAIL", "Sent; mailbox refresh failed", refreshException)
                    uiState = uiState.copy(
                        status = "Email sent. Mailbox refresh will be needed."
                    )
                }

            } catch (sendException: CancellationException) {
                throw sendException
            } catch (sendException: Exception) {
                // Preserve recipient, subject, body and attachments so the
                // user can retry or save the draft.
                Log.e("SIPCORE_EMAIL", "Unable to send email", sendException)
                mailError = sendException.message
                    ?.takeIf { it.isNotBlank() }
                    ?: "Unable to send email. Please try again."
                uiState = uiState.copy(
                    status = mailError
                )
            } finally {
                mailLoading = false
            }
        }
    }

    private fun toggleMailRead(mail: MailMessageDto) {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("toggle mail read") {
                val extension = uiState.extension.trim()
                val newReadState = !mail.isRead

                ApiClient.api.markMailRead(
                    messageId = mail.id,
                    extension = extension,
                    isRead = newReadState
                )

                mailMessages = mailMessages.map {
                    if (it.id == mail.id) it.copy(isRead = newReadState) else it
                }

                uiState = uiState.copy(
                    status = if (newReadState) "Email marked as read" else "Email marked as unread"
                )
            }

            mailLoading = false
        }
    }

    private fun deleteMailFromInbox(mail: MailMessageDto) {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("delete inbox email") {
                ApiClient.api.deleteMail(
                    messageId = mail.id,
                    extension = uiState.extension.trim()
                )

                mailMessages = mailMessages.filterNot { it.id == mail.id }

                activeMailAccount?.id?.let { accountId ->
                    loadMailFolders(accountId)
                }

                uiState = uiState.copy(status = "Email moved to Trash")
            }

            mailLoading = false
        }
    }
    private fun saveComposedMailDraft(request: EmailComposeRequest) {
        lifecycleScope.launch {
            mailError = ""
            mailLoading = true
            uiState = uiState.copy(status = "Saving draft...")

            safeRunSuspend("save email draft") {
                val extension = uiState.extension.trim()

                ApiClient.api.saveMailDraft(
                    SaveDraftRequest(
                        accountId = request.accountId,
                        extension = extension,
                        to = request.to,
                        cc = request.cc,
                        bcc = request.bcc,
                        subject = request.subject,
                        bodyHtml = request.bodyHtml,
                        attachments = request.attachments.map { it.uri }
                    )
                )

                emailComposeMode = "new"
                emailComposeSource = null
                emailComposeInitialBody = ""
                selectedEmailAttachments = emptyList()

                activeMailAccount?.id?.let { accountId ->
                    loadMailFolders(accountId)

                    val draftsFolder =
                        mailFolders.firstOrNull {
                            it.name.equals("Drafts", ignoreCase = true)
                        }

                    if (draftsFolder != null) {
                        selectedMailFolderId = draftsFolder.id
                        loadMailMessages(accountId, draftsFolder.id)
                    } else {
                        loadMailMessages(accountId, selectedMailFolderId)
                    }
                }

                uiState = uiState.copy(
                    currentScreen = Screen.Email,
                    status = "Draft saved."
                )
            }

            mailLoading = false
        }
    }

    private fun refreshEmail() {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""
            safeRunSuspend("refresh mail") {
                val accountId = activeMailAccount?.id ?: return@safeRunSuspend
                ApiClient.api.syncMailAccount(accountId, uiState.extension.trim())
                loadMailFolders(accountId)
                loadMailMessages(accountId, selectedMailFolderId)
            }
            mailLoading = false
        }
    }
    private fun selectMailFolder(folder: MailFolderDto) {
        lifecycleScope.launch {
            mailLoading = true
            selectedMailFolderId = folder.id
            activeMailAccount?.id?.let { loadMailMessages(it, folder.id) }
            mailLoading = false
        }
    }

    private val pickEmailAttachmentLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            selectedEmailAttachments = uris.map { uri ->
                EmailComposeAttachment(
                    uri = uri.toString(),
                    fileName = uri.lastPathSegment ?: "attachment"
                )
            }
        }

    private var selectedEmailAttachments by mutableStateOf<List<EmailComposeAttachment>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(this) {
            // Disable Android back button globally
        }

        safeRun("onCreate setup") {
            NotificationHelper.createChannels(this)
            SipCoreAppContext.appContext = applicationContext
            requestPermissions()

            sipManager =
                synchronized(SipCoreHolder) {
                    SipCoreHolder.manager
                        ?: SipCoreManager(this).also { manager ->
                            SipCoreHolder.manager = manager
                        }
                }

            sipManager.updateEventsListener(this)

            if (sipManager.hasActiveSession()) {
                println("MAIN ACTIVITY: active SIP session detected")
            }

            dao =
                SipCoreDatabase
                    .getDatabase(applicationContext)
                    .dao()

            ContextCompat.registerReceiver(
                this,
                chatUpdateReceiver,
                IntentFilter(chatUpdatedAction),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        requestBatteryOptimizationExemption()

        tryAutoLogin()

        // Names should be available even before the user opens Contacts.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            loadPhoneContacts()
        }

        setContent {
            SIPCoreTheme {
                SIPCoreApp(
                    state = uiState,
                    isLoggingIn = isLoggingIn,
                    messages = messages,
                    conversations = conversations,
                    selectedMessages = selectedMessages,
                    conversationInitialLoading = conversationInitialLoading,
                    conversationOlderLoading = conversationOlderLoading,
                    conversationHasMoreOlder = conversationHasMoreOlder,
                    conversationLoadError = conversationLoadError,
                    chatSearchQuery = chatSearchQuery,
                    chatSearchLoading = chatSearchLoading,
                    chatSearchResults = chatSearchResults,
                    chatSearchError = chatSearchError,
                    chatSearchHasMore = chatSearchHasMore,
                    callLogs = callLogs,
                    contacts = contacts,

                    mailMessages = mailMessages,
                    mailFolders = mailFolders,
                    selectedMailFolderId = selectedMailFolderId,

                    onSelectMailFolder = { folder ->
                        selectMailFolder(folder)
                    },

                    activeMailAccount = activeMailAccount,
                    mailLoading = mailLoading,
                    mailError = mailError,

                    onOpenEmail = {
                        openEmail()
                    },

                    onRefreshEmail = {
                        lifecycleScope.launch {
                            safeRunSuspend("refresh email") {
                                loadMailAccountsAndMessages()
                            }
                        }
                    },

                    onConvertMailToTask = { mail ->
                        convertMailToTask(mail)
                    },

                    selectedMailMessage = selectedMailMessage,

                    onOpenMailMessage = { mail ->
                        openMailMessage(mail)
                    },

                    onToggleMailRead = { mail ->
                        toggleMailRead(mail)
                    },

                    onDeleteMailFromInbox = { mail ->
                        deleteMailFromInbox(mail)
                    },

                    onBackToEmail = {
                        clearEmailAiResults()

                        selectedMailThreadId = ""
                        mailThreadMessages = emptyList()
                        selectedMailMessage = null

                        uiState = uiState.copy(
                            currentScreen = Screen.Email
                        )
                    },

                    onConnectEmailAccount = {
                        uiState = uiState.copy(
                            status =
                                "Choose a mail provider to connect your corporate email."
                        )
                    },

                    onStartMailOAuth = { provider ->
                        startMailOAuth(provider)
                    },

                    onConnectManualMail = { request ->
                        connectManualMailAccount(request)
                    },

                    workTasks = workTasks,
                    workDeskLoading = workDeskLoading,
                    workDeskError = workDeskError,
                    selectedWorkTaskDetail = selectedWorkTaskDetail,
                    workDeskDashboard = workDeskDashboard,
                    workTaskTemplates = workTaskTemplates,
                    workTaskCreators = workTaskCreators,
                    workDeskTaskDetailsById = workDeskTaskDetailsById,
                    selectedEditWorkTask = selectedEditWorkTask,
                    isEditingWorkTask = isEditingWorkTask,
                    editWorkTaskError = editWorkTaskError,

                    onCreateWorkDeskTaskFromAi = { summary, actionItems ->
                        createWorkDeskTaskDraftFromAi(
                            summary = summary,
                            actionItems = actionItems
                        )
                    },

                    onUseAiSuggestedReply = { mail, suggestedReply ->
                        openAiSuggestedReply(
                            original = mail,
                            suggestedReply = suggestedReply
                        )
                    },

                    pendingWorkDeskCreateDraft = pendingWorkDeskCreateDraft,

                    onWorkDeskCreateDraftConsumed = {
                        pendingWorkDeskCreateDraft = null
                    },

                    onEditWorkDeskTask = { task ->
                        selectedEditWorkTask = task
                        editWorkTaskError = ""

                        uiState = uiState.copy(
                            currentScreen = Screen.WorkDeskEditTask
                        )
                    },

                    onSaveMailDraft = { request ->
                        saveComposedMailDraft(request)
                    },

                    onUpdateWorkDeskTask = {
                            task,
                            title,
                            description,
                            priority,
                            dueDate,
                            requiresApproval,
                            assignedExtensions,
                            teamLeadExtension,
                            watcherExtensions,
                            checklistItems ->

                        updateWorkDeskTask(
                            task = task,
                            title = title,
                            description = description,
                            priority = priority,
                            dueDate = dueDate,
                            requiresApproval = requiresApproval,
                            assignedExtensions = assignedExtensions,
                            teamLeadExtension = teamLeadExtension,
                            watcherExtensions = watcherExtensions,
                            checklistItems =
                                checklistItems.mapIndexed { index, item ->
                                    UpdateWorkTaskChecklistItemRequest(
                                        checklistItemId = null,
                                        title = item.title.trim(),
                                        description =
                                            item.description
                                                ?.trim()
                                                ?.ifBlank { null },
                                        sortOrder = index + 1
                                    )
                                }
                        )
                    },

                    onOpenHome = {
                        navigateSafely(Screen.Home)
                    },

                    onLoadWorkDeskTaskDetail = { task ->
                        openWorkDeskTaskDetail(task)
                    },

                    onRefreshWorkDeskTaskDetail = { task ->
                        loadWorkDeskTaskDetail(task)
                    },

                    onCreateContact = { extension, name ->
                        createContact(extension, name)
                        loadContacts()
                    },

                    onToggleWorkDeskChecklistItem = {
                            task,
                            item,
                            completed ->

                        toggleWorkDeskChecklistItem(
                            task = task,
                            item = item,
                            completed = completed
                        )
                    },

                    onSendWorkDeskReply = {
                            task,
                            parentComment,
                            message ->

                        addWorkDeskTaskReply(
                            task = task,
                            parentComment = parentComment,
                            message = message
                        )
                    },

                    onOpenWorkDeskAttachment = { url ->
                        openWorkDeskAttachment(url)
                    },

                    onCreateWorkDeskTask = {
                            title,
                            description,
                            priority,
                            dueDate,
                            requiresApproval,
                            assignedExtensions,
                            teamLeadExtension,
                            watcherExtensions,
                            checklistItems ->

                        createWorkDeskTask(
                            title = title,
                            description = description,
                            priority = priority,
                            dueDate = dueDate,
                            requiresApproval = requiresApproval,
                            assignedExtensions = assignedExtensions,
                            teamLeadExtension = teamLeadExtension,
                            watcherExtensions = watcherExtensions,
                            checklistItems = checklistItems
                        )
                    },

                    onStartWorkDeskTask = { task ->
                        updateWorkDeskTaskStatus(
                            task,
                            "InProgress"
                        )
                    },

                    onHoldWorkDeskTask = { task ->
                        updateWorkDeskTaskStatus(
                            task,
                            "OnHold"
                        )
                    },

                    onCompleteWorkDeskTask = { task ->
                        updateWorkDeskTaskStatus(
                            task,
                            "Completed"
                        )
                    },

                    onApproveWorkDeskTask = { task ->
                        approveOrRejectWorkDeskTask(
                            task = task,
                            approved = true
                        )
                    },

                    onRejectWorkDeskTask = { task ->
                        approveOrRejectWorkDeskTask(
                            task = task,
                            approved = false
                        )
                    },

                    onSendWorkDeskComment = { task, message ->
                        addWorkDeskTaskComment(
                            task,
                            message
                        )
                    },

                    onUploadWorkDeskAttachment = { task ->
                        openWorkDeskAttachmentPicker(task)
                    },

                    onDownloadTaskReport = { task: WorkTaskDto ->
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "download task report"
                            ) {
                                downloadTaskReportPdf(task)
                            }
                        }
                    },

                    onTyping = {},

                    onClearHistory = {
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "clear call history"
                            ) {
                                dao.clearCallLogs()
                                loadCallHistory()
                            }
                        }
                    },

                    onOpenWorkDeskTaskDetail = { taskId, title ->
                        uiState = uiState.copy(
                            selectedTaskId = taskId,
                            selectedTaskTitle = title,
                            currentScreen = Screen.WorkDeskTask
                        )
                    },

                    onLogin = { extension, password, domain ->
                        safeRun("login") {
                            login(
                                extension,
                                password,
                                domain
                            )
                        }
                    },

                    onCall = { number ->
                        safeRun("make call") {
                            makeOutgoingCall(number)
                        }
                    },

                    onOpenWorkDesk = {
                        openWorkDeskHome()
                    },

                    onOpenWorkDeskTasks = {
                        openWorkDeskTasks()
                    },

                    onOpenWorkDeskCreateTask = {
                        navigateSafely(
                            Screen.WorkDeskCreateTask
                        )
                    },

                    onOpenWorkDeskApprovals = {
                        openWorkDeskApprovals()
                    },

                    onReject = {
                        RingbackPlayer.stop()

                        safeRun("reject call") {
                            rejectIncomingCall()

                            uiState = uiState.copy(
                                status = "Idle",
                                caller = "",
                                activeNumber = "",
                                currentScreen = Screen.DialPad
                            )
                        }
                    },

                    onHangup = {
                        RingbackPlayer.stop()

                        safeRun("hangup") {
                            hangupCall()

                            uiState = uiState.copy(
                                status = "Idle",
                                caller = "",
                                activeNumber = "",
                                currentScreen = Screen.DialPad
                            )
                        }
                    },

                    onAnswer = {
                        RingbackPlayer.stop()

                        safeRun("answer call") {
                            answerIncomingCall()

                            uiState = uiState.copy(
                                status = "Connected",
                                currentScreen = Screen.ActiveCall
                            )
                        }
                    },

                    onMute = { enabled ->
                        safeRun("mute") {
                            sipManager.mute(enabled)
                        }
                    },

                    onHold = { enabled ->
                        safeRun("hold") {
                            sipManager.hold(enabled)

                            if (!enabled) {
                                lifecycleScope.launch {
                                    delay(1000)
                                    sipManager.reconnectAudio()
                                }
                            }
                        }
                    },

                    onSpeaker = { enabled ->
                        safeRun("speaker") {
                            sipManager.speaker(enabled)
                        }
                    },

                    onSendDtmf = { digit ->
                        safeRun("dtmf") {
                            sipManager.sendDtmf(digit)
                        }
                    },

                    onOpenMessages = {
                        safeRun("open messages") {
                            loadConversations()
                            navigateSafely(Screen.Conversations)
                        }
                    },

                    onOpenHistory = {
                        safeRun("open history") {
                            loadCallLogs()
                            navigateSafely(Screen.CallHistory)
                        }
                    },

                    onComposeMail = {
                        mailError = ""
                        emailComposeMode = "new"
                        emailComposeSource = null
                        emailComposeInitialBody = ""

                        uiState = uiState.copy(
                            currentScreen = Screen.EmailCompose
                        )
                    },

                    onReplyMail = { mail ->
                        mailError = ""
                        emailComposeMode = "reply"
                        emailComposeSource = mail
                        emailComposeInitialBody = ""

                        uiState = uiState.copy(
                            currentScreen = Screen.EmailCompose
                        )
                    },

                    onReplyAllMail = { mail ->
                        composeReplyAll(mail)
                    },

                    onForwardMail = { mail ->
                        mailError = ""
                        emailComposeMode = "forward"
                        emailComposeSource = mail
                        emailComposeInitialBody = ""

                        uiState = uiState.copy(
                            currentScreen = Screen.EmailCompose
                        )
                    },

                    onSendMail = { request ->
                        sendComposedMail(request)
                    },

                    emailComposeMode = emailComposeMode,
                    emailComposeSource = emailComposeSource,
                    emailComposeInitialBody =
                        emailComposeInitialBody,

                    onBackToDialPad = {
                        safeRun("back to dialpad") {
                            navigateSafely(Screen.DialPad)
                        }
                    },

                    onSendMessage = { to, text ->
                        safeRun("send message") {
                            sendTextMessage(
                                to,
                                text
                            )
                        }
                    },

                    onOpenConversation = { extension ->
                        safeRun("open conversation") {
                            openConversation(extension)
                        }
                    },

                    onOpenProfile = {
                        safeRun("open profile") {
                            navigateSafely(Screen.Profile)
                        }
                    },

                    onOpenContacts = {
                        openContacts()
                    },

                    onNewMessage = {
                        safeRun("new message") {
                            newMessage()
                        }
                    },

                    onCallContact = { extension ->
                        safeRun("call contact") {
                            makeOutgoingCall(extension)
                        }
                    },

                    onDeleteMail = { mail ->
                        deleteMailMessage(mail)
                    },

                    onMoveMail = { mail, folder ->
                        moveMailMessage(
                            mail,
                            folder
                        )
                    },

                    onCopyMail = { mail, folder ->
                        copyMailMessage(
                            mail,
                            folder
                        )
                    },

                    onOpenMailAttachment = { attachment ->
                        openMailAttachment(attachment)
                    },

                    onMessageContact = { extension ->
                        safeRun("message contact") {
                            if (extension.isBlank()) {
                                return@safeRun
                            }

                            selectedMessages = emptyList()

                            uiState = uiState.copy(
                                currentScreen = Screen.Chat,
                                selectedConversation = extension
                            )

                            openConversation(extension)
                        }
                    },

                    onAddConference = { number ->
                        safeRun("add conference") {
                            val cleanNumber =
                                number.trim()

                            if (cleanNumber.isNotBlank()) {
                                val displayName =
                                    getDisplayNameForExtension(
                                        cleanNumber
                                    )

                                if (!conferenceMembers.contains(
                                        displayName
                                    )
                                ) {
                                    conferenceMembers.add(
                                        displayName
                                    )

                                    updateConferenceUi()
                                }

                                sipManager.addConferenceParticipant(
                                    cleanNumber
                                )
                            }
                        }
                    },

                    onRemoveConferenceParticipant = { number ->
                        safeRun(
                            "remove conference participant"
                        ) {
                            val cleanNumber =
                                extractExtensionFromDisplay(
                                    number
                                )

                            sipManager.hangupConferenceParticipant(
                                cleanNumber
                            )

                            conferenceMembers.removeAll {
                                it == number ||
                                        it == cleanNumber ||
                                        it.contains(
                                            "($cleanNumber)"
                                        )
                            }

                            val stillHasParticipants =
                                conferenceMembers.isNotEmpty()

                            SipCoreHolder.isCallActive =
                                stillHasParticipants ||
                                        uiState.activeNumber.isNotBlank()

                            SipCoreHolder.callStatus =
                                if (SipCoreHolder.isCallActive) {
                                    "Connected"
                                } else {
                                    "Call ended"
                                }

                            uiState = uiState.copy(
                                currentScreen =
                                    if (SipCoreHolder.isCallActive) {
                                        Screen.ActiveCall
                                    } else {
                                        Screen.DialPad
                                    },

                                status =
                                    if (SipCoreHolder.isCallActive) {
                                        "Connected"
                                    } else {
                                        "Call ended"
                                    },

                                conferenceParticipants =
                                    conferenceMembers.toList()
                            )
                        }
                    },

                    isCallActive =
                        SipCoreHolder.isCallActive &&
                                uiState.activeNumber.isNotBlank(),

                    onMinimizeActiveCall = {
                        minimizeActiveCall()
                    },

                    onRestoreActiveCall = {
                        restoreActiveCall()
                    },

                    // -------------------------------------------------
                    // SIPCORE MEETINGS
                    // -------------------------------------------------

                    onOpenMeetings = {
                        meetingsError = ""
                        meetingLiveMembers = emptyList()

                        uiState = uiState.copy(
                            currentScreen = Screen.MeetingHome,
                            status = "Loading meetings..."
                        )

                        loadMeetings()
                    },

                    meetings = meetings,
                    selectedMeeting = selectedMeeting,
                    meetingLiveMembers = meetingLiveMembers,
                    meetingsLoading = meetingsLoading,
                    meetingLiveLoading = meetingLiveLoading,
                    meetingActionLoading = meetingActionLoading,
                    meetingActiveAction = meetingActiveAction,
                    meetingsError = meetingsError,

                    onOpenMeetingCreate = {
                        meetingsError = ""

                        uiState = uiState.copy(
                            currentScreen = Screen.MeetingCreate,
                            status = ""
                        )
                    },

                    onBackToMeetingHome = {
                        meetingsError = ""
                        meetingLiveMembers = emptyList()

                        uiState = uiState.copy(
                            currentScreen = Screen.MeetingHome,
                            status = ""
                        )

                        loadMeetings()
                    },

                    onRefreshMeetings = {
                        loadMeetings()
                    },

                    onCreateMeeting = {
                            title,
                            description,
                            participants,
                            isInstant,
                            isRecorded ->

                        createMeeting(
                            title = title,
                            description = description,
                            participants = participants,
                            isInstant = isInstant,
                            isRecorded = isRecorded
                        )
                    },

                    onOpenMeeting = { meeting ->
                        openMeeting(meeting)
                    },

                    onJoinMeeting = { meeting ->
                        joinMeeting(meeting)
                    },

                    onStartMeeting = {
                        startMeeting()
                    },

                    onEndMeeting = {
                        endMeeting()
                    },

                    onLockMeeting = {
                        lockMeeting()
                    },

                    onUnlockMeeting = {
                        unlockMeeting()
                    },

                    onRefreshMeetingLive = {
                        refreshMeetingLive()
                    },

                    onMuteMeetingMember = { member ->
                        muteMeetingMember(member)
                    },

                    onUnmuteMeetingMember = { member ->
                        unmuteMeetingMember(member)
                    },

                    onKickMeetingMember = { member ->
                        kickMeetingMember(member)
                    },

                    // -------------------------------------------------
                    // EMAIL THREAD
                    // -------------------------------------------------

                    selectedMailThreadId =
                        selectedMailThreadId,

                    mailThreadMessages =
                        mailThreadMessages,

                    onOpenMailThread = { threadId ->
                        openMailThread(threadId)
                    },

                    onOpenSettings = {
                        openSettings()
                    },

                    selectedMailAttachment =
                        selectedMailAttachment,

                    attachmentDownloadProgress =
                        attachmentDownloadProgress,

                    attachmentLocalUri =
                        attachmentLocalUri,

                    attachmentPreviewError =
                        attachmentPreviewError,

                    onDownloadMailAttachment = { attachment ->
                        downloadMailAttachment(
                            attachment
                        )
                    },

                    onOpenMailAttachmentWith = { attachment ->
                        openMailAttachmentWith(
                            attachment
                        )
                    },

                    onShareMailAttachment = { attachment ->
                        shareMailAttachment(
                            attachment
                        )
                    },

                    onChangePassword = {
                            currentPassword,
                            newPassword,
                            confirmPassword ->

                        lifecycleScope.launch {
                            safeRunSuspend(
                                "change password"
                            ) {
                                val result =
                                    ApiClient.api.changePassword(
                                        ChangePasswordRequest(
                                            extension =
                                                uiState.extension,
                                            currentPassword =
                                                currentPassword,
                                            newPassword =
                                                newPassword,
                                            confirmPassword =
                                                confirmPassword
                                        )
                                    )

                                uiState = uiState.copy(
                                    status = result.message
                                )

                                if (result.success) {
                                    uiState = uiState.copy(
                                        status =
                                            "Password changed successfully. Please log in again."
                                    )

                                    delay(1500)

                                    stopPresenceHeartbeat()
                                    dao.clearCredentials()
                                    logout()
                                }
                            }
                        }
                    },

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

                    onAnalyzeEmailThread = {
                        analyzeEmailThreadWithAi()
                    },

                    selectedEmailAttachments =
                        selectedEmailAttachments,

                    onPickEmailAttachments = {
                        pickEmailAttachmentLauncher.launch(
                            arrayOf("*/*")
                        )
                    },

                    onRemoveEmailAttachment = { attachment ->
                        selectedEmailAttachments =
                            selectedEmailAttachments.filterNot {
                                it.uri == attachment.uri
                            }
                    },

                    onSendVoiceNote = { to, filePath ->
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "send voice note through middleware"
                            ) {
                                val cleanTo =
                                    extractExtensionFromDisplay(to)

                                val cleanFrom =
                                    uiState.extension.trim()

                                if (
                                    cleanTo.isBlank() ||
                                    cleanFrom.isBlank() ||
                                    filePath.isBlank()
                                ) {
                                    uiState = uiState.copy(
                                        status =
                                            "Voice note recipient missing"
                                    )

                                    return@safeRunSuspend
                                }

                                uiState = uiState.copy(
                                    currentScreen = Screen.Chat,
                                    selectedConversation = cleanTo,
                                    status = "Uploading voice note..."
                                )

                                val uploaded =
                                    MediaUploadHelper.uploadVoice(
                                        filePath
                                    )

                                if (
                                    !uploaded.success ||
                                    uploaded.url.isBlank()
                                ) {
                                    uiState = uiState.copy(
                                        status = "Voice upload failed"
                                    )

                                    return@safeRunSuspend
                                }

                                val messageBody =
                                    buildMediaMessage(
                                        type = "voice",
                                        url = uploaded.url,
                                        fileName = uploaded.fileName,
                                        mimeType =
                                            uploaded.mimeType
                                                ?: "audio/mp4"
                                    )

                                val now =
                                    System.currentTimeMillis()

                                val messageId =
                                    UUID.randomUUID().toString()

                                val outgoingMessage =
                                    ChatMessage(
                                        id = messageId,
                                        extension = cleanTo,
                                        body = messageBody,
                                        isMine = true,
                                        time = now,
                                        status = MessageStatus.Sending
                                    )

                                messages =
                                    (
                                            messages.filter {
                                                it.id != messageId
                                            } +
                                                    outgoingMessage
                                            )
                                        .distinctBy {
                                            it.id
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                selectedMessages =
                                    messages
                                        .filter {
                                            it.extension == cleanTo
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                dao.insertMessage(
                                    ChatMessageEntity(
                                        messageId = messageId,
                                        conversationId = cleanTo,
                                        sender = cleanFrom,
                                        body = messageBody,
                                        isMine = true,
                                        sentAt = now,
                                        status =
                                            MessageStatus.Sending.name,
                                        isDeleted = false,
                                        reaction = null,
                                        replyToId = null,
                                        replyPreview = null
                                    )
                                )

                                dao.saveConversation(
                                    ConversationEntity(
                                        extension = cleanTo,
                                        lastMessage = "Voice note",
                                        lastMessageAt = now,
                                        unreadCount = 0
                                    )
                                )

                                try {
                                    ApiClient.api.saveChatMessage(
                                        SaveChatMessageRequest(
                                            messageId = messageId,
                                            conversationId =
                                                getConversationId(
                                                    cleanFrom,
                                                    cleanTo
                                                ),
                                            senderExtension =
                                                cleanFrom,
                                            receiverExtension =
                                                cleanTo,
                                            body = messageBody,
                                            status =
                                                MessageStatus.Sent.name,
                                            isDeleted = false,
                                            reaction = null,
                                            replyToId = null,
                                            replyPreview = null
                                        )
                                    )

                                    dao.updateMessageStatus(
                                        messageId,
                                        MessageStatus.Sent.name
                                    )

                                    syncConversationFromMiddleware(
                                        cleanTo
                                    )

                                    val rows =
                                        dao.getMessages(cleanTo)

                                    selectedMessages =
                                        rows.map {
                                            it.toChatMessage()
                                        }
                                            .sortedBy {
                                                it.time
                                            }

                                    messages =
                                        (
                                                messages.filter {
                                                    it.extension != cleanTo
                                                } +
                                                        selectedMessages
                                                )
                                            .distinctBy {
                                                it.id
                                            }
                                            .sortedBy {
                                                it.time
                                            }

                                    loadConversations()

                                    uiState = uiState.copy(
                                        status = "Voice note sent"
                                    )
                                } catch (exception: Exception) {
                                    Log.e(
                                        "SIPCORE_CHAT",
                                        "Voice note failed",
                                        exception
                                    )

                                    dao.updateMessageStatus(
                                        messageId,
                                        MessageStatus.Failed.name
                                    )

                                    messages =
                                        messages.map { message ->
                                            if (message.id == messageId) {
                                                message.copy(
                                                    status =
                                                        MessageStatus.Failed
                                                )
                                            } else {
                                                message
                                            }
                                        }

                                    selectedMessages =
                                        messages
                                            .filter {
                                                it.extension == cleanTo
                                            }
                                            .sortedBy {
                                                it.time
                                            }

                                    uiState = uiState.copy(
                                        status = "Voice note failed"
                                    )
                                }
                            }
                        }
                    },

                    onAcceptCalendarInvite = { attachment ->
                        acceptCalendarInvite(attachment)
                    },

                    onTentativeCalendarInvite = { attachment ->
                        tentativeCalendarInvite(attachment)
                    },

                    onDeclineCalendarInvite = { attachment ->
                        declineCalendarInvite(attachment)
                    },

                    onSendAttachment = { to, uri ->
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "send attachment through middleware"
                            ) {
                                val cleanTo =
                                    extractExtensionFromDisplay(to)

                                val cleanFrom =
                                    uiState.extension.trim()

                                if (
                                    cleanTo.isBlank() ||
                                    cleanFrom.isBlank() ||
                                    uri.isBlank()
                                ) {
                                    uiState = uiState.copy(
                                        status =
                                            "Attachment recipient missing"
                                    )

                                    return@safeRunSuspend
                                }

                                uiState = uiState.copy(
                                    currentScreen = Screen.Chat,
                                    selectedConversation = cleanTo,
                                    status = "Uploading attachment..."
                                )

                                val uploaded =
                                    MediaUploadHelper.uploadAttachment(
                                        context = this@MainActivity,
                                        uri = uri
                                    )

                                if (
                                    !uploaded.success ||
                                    uploaded.url.isBlank()
                                ) {
                                    uiState = uiState.copy(
                                        status =
                                            "Attachment upload failed"
                                    )

                                    return@safeRunSuspend
                                }

                                val messageBody =
                                    buildMediaMessage(
                                        type = "attachment",
                                        url = uploaded.url,
                                        fileName = uploaded.fileName,
                                        mimeType =
                                            uploaded.mimeType
                                                ?: "application/octet-stream"
                                    )

                                val now =
                                    System.currentTimeMillis()

                                val messageId =
                                    UUID.randomUUID().toString()

                                val outgoingMessage =
                                    ChatMessage(
                                        id = messageId,
                                        extension = cleanTo,
                                        body = messageBody,
                                        isMine = true,
                                        time = now,
                                        status = MessageStatus.Sending
                                    )

                                messages =
                                    (
                                            messages.filter {
                                                it.id != messageId
                                            } +
                                                    outgoingMessage
                                            )
                                        .distinctBy {
                                            it.id
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                selectedMessages =
                                    messages
                                        .filter {
                                            it.extension == cleanTo
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                dao.insertMessage(
                                    ChatMessageEntity(
                                        messageId = messageId,
                                        conversationId = cleanTo,
                                        sender = cleanFrom,
                                        body = messageBody,
                                        isMine = true,
                                        sentAt = now,
                                        status =
                                            MessageStatus.Sending.name,
                                        isDeleted = false,
                                        reaction = null,
                                        replyToId = null,
                                        replyPreview = null
                                    )
                                )

                                dao.saveConversation(
                                    ConversationEntity(
                                        extension = cleanTo,
                                        lastMessage = "Attachment",
                                        lastMessageAt = now,
                                        unreadCount = 0
                                    )
                                )

                                try {
                                    ApiClient.api.saveChatMessage(
                                        SaveChatMessageRequest(
                                            messageId = messageId,
                                            conversationId =
                                                getConversationId(
                                                    cleanFrom,
                                                    cleanTo
                                                ),
                                            senderExtension =
                                                cleanFrom,
                                            receiverExtension =
                                                cleanTo,
                                            body = messageBody,
                                            status =
                                                MessageStatus.Sent.name,
                                            isDeleted = false,
                                            reaction = null,
                                            replyToId = null,
                                            replyPreview = null
                                        )
                                    )

                                    dao.updateMessageStatus(
                                        messageId,
                                        MessageStatus.Sent.name
                                    )

                                    syncConversationFromMiddleware(
                                        cleanTo
                                    )

                                    val rows =
                                        dao.getMessages(cleanTo)

                                    selectedMessages =
                                        rows.map {
                                            it.toChatMessage()
                                        }
                                            .sortedBy {
                                                it.time
                                            }

                                    messages =
                                        (
                                                messages.filter {
                                                    it.extension != cleanTo
                                                } +
                                                        selectedMessages
                                                )
                                            .distinctBy {
                                                it.id
                                            }
                                            .sortedBy {
                                                it.time
                                            }

                                    loadConversations()

                                    uiState = uiState.copy(
                                        status = "Attachment sent"
                                    )
                                } catch (exception: Exception) {
                                    Log.e(
                                        "SIPCORE_CHAT",
                                        "Attachment failed",
                                        exception
                                    )

                                    dao.updateMessageStatus(
                                        messageId,
                                        MessageStatus.Failed.name
                                    )

                                    messages =
                                        messages.map { message ->
                                            if (message.id == messageId) {
                                                message.copy(
                                                    status =
                                                        MessageStatus.Failed
                                                )
                                            } else {
                                                message
                                            }
                                        }

                                    selectedMessages =
                                        messages
                                            .filter {
                                                it.extension == cleanTo
                                            }
                                            .sortedBy {
                                                it.time
                                            }

                                    uiState = uiState.copy(
                                        status = "Attachment failed"
                                    )
                                }
                            }
                        }
                    },

                    onReactToMessage = { messageId, emoji ->
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "react message through middleware"
                            ) {
                                val cleanMessageId =
                                    messageId.trim()

                                val cleanEmoji =
                                    emoji.trim()

                                val conversationExtension =
                                    uiState.selectedConversation.trim()

                                if (
                                    cleanMessageId.isBlank() ||
                                    cleanEmoji.isBlank() ||
                                    conversationExtension.isBlank()
                                ) {
                                    return@safeRunSuspend
                                }

                                dao.updateMessageReaction(
                                    cleanMessageId,
                                    cleanEmoji
                                )

                                selectedMessages =
                                    selectedMessages.map { message ->
                                        if (
                                            message.id ==
                                            cleanMessageId
                                        ) {
                                            message.copy(
                                                reaction = cleanEmoji
                                            )
                                        } else {
                                            message
                                        }
                                    }

                                messages =
                                    messages.map { message ->
                                        if (
                                            message.id ==
                                            cleanMessageId
                                        ) {
                                            message.copy(
                                                reaction = cleanEmoji
                                            )
                                        } else {
                                            message
                                        }
                                    }

                                ApiClient.api.reactToMessage(
                                    ReactionRequest(
                                        messageId = cleanMessageId,
                                        reaction = cleanEmoji
                                    )
                                )

                                syncConversationFromMiddleware(
                                    conversationExtension
                                )

                                val rows =
                                    dao.getMessages(
                                        conversationExtension
                                    )

                                selectedMessages =
                                    rows.map {
                                        it.toChatMessage()
                                    }
                                        .sortedBy {
                                            it.time
                                        }

                                messages =
                                    (
                                            messages.filter {
                                                it.extension !=
                                                        conversationExtension
                                            } +
                                                    selectedMessages
                                            )
                                        .distinctBy {
                                            it.id
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                loadConversations()

                                uiState = uiState.copy(
                                    status = "Reaction sent"
                                )
                            }
                        }
                    },

                    onDeleteMessageRemote = { messageId ->
                        lifecycleScope.launch {
                            safeRunSuspend(
                                "delete message through middleware"
                            ) {
                                val cleanMessageId =
                                    messageId.trim()

                                val conversationExtension =
                                    uiState.selectedConversation.trim()

                                if (
                                    cleanMessageId.isBlank() ||
                                    conversationExtension.isBlank()
                                ) {
                                    return@safeRunSuspend
                                }

                                dao.markMessageDeleted(
                                    cleanMessageId
                                )

                                selectedMessages =
                                    selectedMessages.map { message ->
                                        if (
                                            message.id ==
                                            cleanMessageId
                                        ) {
                                            message.copy(
                                                isDeleted = true
                                            )
                                        } else {
                                            message
                                        }
                                    }

                                messages =
                                    messages.map { message ->
                                        if (
                                            message.id ==
                                            cleanMessageId
                                        ) {
                                            message.copy(
                                                isDeleted = true
                                            )
                                        } else {
                                            message
                                        }
                                    }

                                ApiClient.api.deleteMessage(
                                    MessageActionRequest(
                                        messageId = cleanMessageId
                                    )
                                )

                                syncConversationFromMiddleware(
                                    conversationExtension
                                )

                                val rows =
                                    dao.getMessages(
                                        conversationExtension
                                    )

                                selectedMessages =
                                    rows.map {
                                        it.toChatMessage()
                                    }
                                        .sortedBy {
                                            it.time
                                        }

                                messages =
                                    (
                                            messages.filter {
                                                it.extension !=
                                                        conversationExtension
                                            } +
                                                    selectedMessages
                                            )
                                        .distinctBy {
                                            it.id
                                        }
                                        .sortedBy {
                                            it.time
                                        }

                                loadConversations()

                                uiState = uiState.copy(
                                    status = "Message deleted"
                                )
                            }
                        }
                    },

                    conversationsLoading = conversationsLoading,
                    conversationsError = conversationsError,

                    onRefreshConversations = {
                        loadConversations()
                    },

                    onLoadOlderConversation = {
                        loadOlderConversationMessages()
                    },

                    onSearchChatMessages = { query ->
                        searchChatMessages(query)
                    },

                    onLoadMoreChatSearchResults = {
                        searchChatMessages(
                            query = chatSearchQuery,
                            loadMore = true
                        )
                    },

                    onOpenChatSearchResult = { result ->
                        val targetExtension =
                            result.otherExtension.trim()

                        if (targetExtension.isNotBlank() &&
                            !targetExtension.equals(
                                uiState.selectedConversation,
                                ignoreCase = true
                            )
                        ) {
                            openConversation(targetExtension)
                        }
                    },

                    phoneContacts =
                        phoneContacts,

                    pstnWallet =
                        pstnWallet,

                    pstnWalletLoading =
                        pstnWalletLoading,

                    pstnWalletError =
                        pstnWalletError,

                    onRefreshPstnWallet = {
                        loadPstnWallet()
                    },

                    pstnTopupLoading =
                        pstnTopupLoading,

                    pstnTopupError =
                        pstnTopupError,

                    pstnPaymentAccount =
                        pstnPaymentAccount,

                    onGeneratePstnTopup = { amount ->

                        generatePstnTopupAccount(
                            amount
                        )
                    },

                    onClearPstnPaymentAccount = {

                        pstnPaymentAccount =
                            null

                        pstnTopupError =
                            ""
                    },

                    onLogout = {

                        safeRun("logout") {

                            stopPresenceHeartbeat()

                            logout()
                        }
                    }
                )
            }
        }

        safeRun("handle intent") {
            handleIntent(intent)
        }

        restoreActiveCallIfNeeded()
    }

    private fun login(
        ext: String,
        pass: String,
        domain: String
    ) {
        if (isLoggingIn) return

        val cleanExt = ext.trim()
        val cleanPass = pass.trim()
        val cleanDomain = "4.206.202.181:5083"

        if (
            cleanExt.isBlank() ||
            cleanPass.isBlank() ||
            cleanDomain.isBlank()
        ) {
            uiState = uiState.copy(
                status = "Extension, password, and domain are required"
            )
            return
        }

        pendingLoginExtension = cleanExt
        pendingLoginPassword = cleanPass
        isLoggingIn = true

        uiState = uiState.copy(
            status = "Authenticating...",
            extension = cleanExt,
            domain = cleanDomain,
            currentScreen = Screen.Login
        )

        lifecycleScope.launch {
            try {
                if (
                    sipManager.isStartingOrStarted() &&
                    !sipManager.hasActiveSession()
                ) {
                    println("LOGIN: resetting incomplete SIP session")
                    sipManager.stop()
                    delay(300)
                }

                sipManager.start(
                    extension = cleanExt,
                    password = cleanPass,
                    domain = cleanDomain
                )
            } catch (ex: Throwable) {
                ex.printStackTrace()

                autoRegistrationStarted = false
                isLoggingIn = false
                pendingLoginPassword = null
                pendingLoginExtension = null

                uiState = uiState.copy(
                    currentScreen = Screen.Login,
                    registered = false,
                    status = formatLoginErrorMessage(ex.message)
                )
            }
        }
    }

    private suspend fun downloadTaskReportPdf(
        task: WorkTaskDto
    ) {
        if (isDownloadingTaskReport) return

        isDownloadingTaskReport = true

        try {
            uiState = uiState.copy(
                status = "Downloading task report..."
            )

            val response =
                ApiClient.api.downloadSingleTaskReportPdf(
                    companyId = uiState.companyId,
                    taskId = task.taskId,
                    extension = uiState.extension
                )

            if (!response.isSuccessful) {
                val errorText =
                    response.errorBody()?.string().orEmpty()

                uiState = uiState.copy(
                    status = errorText.ifBlank {
                        "Report download failed"
                    }
                )

                return
            }

            val body = response.body()

            if (body == null) {
                uiState = uiState.copy(
                    status = "Empty report file"
                )

                return
            }

            val safeTaskId =
                task.taskId
                    .replace("/", "_")
                    .replace("\\", "_")
                    .replace(":", "_")

            val fileName =
                "SIPCore_Task_Report_$safeTaskId.pdf"

            val resolver = contentResolver

            val contentValues =
                android.content.ContentValues().apply {
                    put(
                        android.provider.MediaStore.Downloads.DISPLAY_NAME,
                        fileName
                    )

                    put(
                        android.provider.MediaStore.Downloads.MIME_TYPE,
                        "application/pdf"
                    )

                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        put(
                            android.provider.MediaStore.Downloads.RELATIVE_PATH,
                            android.os.Environment.DIRECTORY_DOWNLOADS
                        )

                        put(
                            android.provider.MediaStore.Downloads.IS_PENDING,
                            1
                        )
                    }
                }

            val collectionUri =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
                } else {
                    android.provider.MediaStore.Files.getContentUri("external")
                }

            val fileUri =
                resolver.insert(
                    collectionUri,
                    contentValues
                ) ?: throw Exception("Unable to create download file")

            resolver.openOutputStream(fileUri)?.use { output ->
                body.byteStream().use { input ->
                    input.copyTo(output)
                }
            } ?: throw Exception("Unable to write report file")

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                contentValues.clear()

                contentValues.put(
                    android.provider.MediaStore.Downloads.IS_PENDING,
                    0
                )

                resolver.update(
                    fileUri,
                    contentValues,
                    null,
                    null
                )
            }

            uiState = uiState.copy(
                status = "Task report saved to Downloads"
            )

            loadWorkDeskTasks()
            loadWorkDeskDashboard()
            loadWorkDeskTaskDetail(task)

            val openIntent =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(
                        fileUri,
                        "application/pdf"
                    )

                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

            try {
                startActivity(
                    Intent.createChooser(
                        openIntent,
                        "Open task report"
                    )
                )
            } catch (_: Exception) {
                // File saved successfully. No PDF app installed.
            }

        } catch (ex: Exception) {
            ex.printStackTrace()

            uiState = uiState.copy(
                status = ex.message ?: "Unable to save task report"
            )

        } finally {
            isDownloadingTaskReport = false
        }
    }

    private fun tryAutoLogin() {
        if (
            autoRegistrationStarted ||
            isLoggingIn ||
            uiState.registered
        ) {
            println(
                "AUTO REGISTER SKIPPED: " +
                        "registered=${uiState.registered}, " +
                        "loggingIn=$isLoggingIn, " +
                        "activityStarted=$autoRegistrationStarted"
            )
            return
        }

        lifecycleScope.launch {
            safeRunSuspend("auto register") {
                val saved = dao.getCredentials()

                if (saved == null) {
                    autoRegistrationStarted = false
                    isLoggingIn = false

                    uiState = uiState.copy(
                        currentScreen = Screen.Login,
                        registered = false,
                        status = "Please log in"
                    )

                    return@safeRunSuspend
                }

                val cleanExtension = saved.extension.trim()
                val cleanDomain = "4.206.202.181:5083"
                val savedPassword =
                    SecureCredentialStore
                        .getPassword(this@MainActivity)
                        ?.trim()
                        .orEmpty()

                if (
                    cleanExtension.isBlank() ||
                    cleanDomain.isBlank() ||
                    savedPassword.isBlank()
                ) {
                    autoRegistrationStarted = false
                    isLoggingIn = false

                    uiState = uiState.copy(
                        currentScreen = Screen.Login,
                        registered = false,
                        extension = cleanExtension,
                        domain = cleanDomain,
                        status = "Saved login is incomplete. Please log in again."
                    )

                    return@safeRunSuspend
                }

                if (
                    autoRegistrationStarted ||
                    isLoggingIn ||
                    uiState.registered
                ) {
                    println("AUTO REGISTER SKIPPED AFTER CREDENTIAL LOAD")
                    return@safeRunSuspend
                }

                autoRegistrationStarted = true
                isLoggingIn = true

                uiState = uiState.copy(
                    currentScreen = Screen.Login,
                    registered = false,
                    extension = cleanExtension,
                    domain = cleanDomain,
                    status = "Connecting..."
                )

                try {
                    sipManager.start(
                        extension = cleanExtension,
                        password = savedPassword,
                        domain = cleanDomain
                    )
                } catch (ex: Throwable) {
                    ex.printStackTrace()

                    autoRegistrationStarted = false
                    isLoggingIn = false

                    uiState = uiState.copy(
                        currentScreen = Screen.Login,
                        registered = false,
                        status = formatLoginErrorMessage(ex.message)
                    )
                }
            }
        }
    }

    private fun ensureSipReadyFromPush() {
        safeRun("ensure sip ready from push") {
            if (
                !uiState.registered &&
                !isLoggingIn &&
                !autoRegistrationStarted &&
                !sipManager.isStartingOrStarted()
            ) {
                tryAutoLogin()
            }
        }
    }
    private fun rememberScreenBeforeCall() {
        val current = uiState.currentScreen

        if (
            current != Screen.ActiveCall &&
            current != Screen.IncomingCall &&
            current != Screen.Login
        ) {
            screenBeforeActiveCall = current
        }
    }

    private fun minimizeActiveCall() {
        if (!SipCoreHolder.isCallActive) {
            return
        }

        isCallMinimized = true

        val destination =
            when (screenBeforeActiveCall) {
                Screen.ActiveCall,
                Screen.IncomingCall,
                Screen.Login -> Screen.Home

                else -> screenBeforeActiveCall
            }

        uiState = uiState.copy(
            currentScreen = destination,
            status = uiState.status.ifBlank { "Connected" }
        )
    }

    private fun restoreActiveCall() {
        if (!SipCoreHolder.isCallActive) {
            return
        }

        isCallMinimized = false
        rememberScreenBeforeCall()

        uiState = uiState.copy(
            currentScreen = Screen.ActiveCall,
            status = uiState.status.ifBlank { "Connected" }
        )
    }

    private fun makeOutgoingCall(
        number: String
    ) {
        val cleanNumber =
            normalizeChatExtension(number)

        if (cleanNumber.isBlank()) {
            return
        }

        val savedContact =
            findSavedContact(cleanNumber)

        val cachedResolved =
            resolvedExtension(cleanNumber)

        if (savedContact == null &&
            cachedResolved == null
        ) {
            uiState =
                uiState.copy(
                    status =
                        "Checking extension..."
                )

            resolveUnknownExtension(
                cleanNumber
            ) {
                performOutgoingCall(
                    cleanNumber
                )
            }

            return
        }

        performOutgoingCall(
            cleanNumber
        )
    }

    private fun performOutgoingCall(
        cleanNumber: String
    ) {
        rememberScreenBeforeCall()
        isCallMinimized = false

        val contact =
            findSavedContact(cleanNumber)

        val resolved =
            resolvedExtension(cleanNumber)

        val effectiveStatus =
            contact?.status
                ?: resolved?.status
                ?: "Active"

        if (!effectiveStatus.equals(
                "Active",
                ignoreCase = true
            )
        ) {
            uiState = uiState.copy(
                status =
                    "Extension is not active"
            )
            return
        }

        val displayName = getDisplayNameForExtension(cleanNumber)

        currentCallNumber = cleanNumber
        currentCallIncoming = false
        callStartedAt = System.currentTimeMillis()
        callConnectedAt = 0L

        SipCoreHolder.isCallActive = true
        SipCoreHolder.activeNumber = displayName
        SipCoreHolder.callStatus = "Calling..."

        uiState = uiState.copy(
            currentScreen = Screen.ActiveCall,
            activeNumber = displayName,
            status = "Calling..."
        )

        RingbackPlayer.start(this)

        try {
            sipManager.makeCall(
                cleanNumber
            )
        } catch (exception: Exception) {
            exception.printStackTrace()

            SipCoreHolder.isCallActive = false
            SipCoreHolder.activeNumber = ""
            SipCoreHolder.callStatus = ""

            uiState = uiState.copy(
                currentScreen =
                    Screen.DialPad,
                status =
                    "Call failed"
            )
        }
    }

    private fun answerIncomingCall() {
        isCallMinimized = false

        safeRun("cancel incoming notification") {
            NotificationHelper.cancelIncomingCall(this)
        }

        val number =
            getDisplayNameForExtension(
                uiState.caller.ifBlank {
                    uiState.activeNumber
                }
            )

        uiState = uiState.copy(
            currentScreen = Screen.ActiveCall,
            activeNumber = number,
            status = "Connecting..."
        )

        // IMPORTANT:
        // Only now is the call active.
        SipCoreHolder.isCallActive = true
        SipCoreHolder.activeNumber = number
        SipCoreHolder.callStatus = "Connecting..."

        ContextCompat.startForegroundService(
            this,
            Intent(this, SipForegroundService::class.java)
        )

        try {

            sipManager.answerCall()

        } catch (ex: Exception) {

            ex.printStackTrace()

            SipCoreHolder.isCallActive = false

            uiState = uiState.copy(
                status = "Answer failed"
            )
        }
    }

    private fun rejectIncomingCall() {
        safeRun("reject native call") {
            SipCoreHolder.manager?.rejectCall()
        }

        safeRun("cancel incoming notification") {
            NotificationHelper.cancelIncomingCall(this)
        }

        SipCoreHolder.isCallActive = false
        SipCoreHolder.activeNumber = ""
        SipCoreHolder.callStatus = ""
        screenBeforeActiveCall = Screen.Home
        isCallMinimized = false

        uiState = uiState.copy(
            currentScreen = Screen.DialPad,
            status = "Call rejected",
            activeNumber = "",
            caller = ""
        )
    }

    private fun hangupCall() {
        safeRun("native hangup") {
            sipManager.hangup()
        }

        safeRun("stop timer") {
            stopCallTimer()
        }

        safeRun("cancel incoming notification") {
            NotificationHelper.cancelIncomingCall(this)
        }

        SipCoreHolder.isCallActive = false
        SipCoreHolder.activeNumber = ""
        SipCoreHolder.callStatus = ""
        screenBeforeActiveCall = Screen.Home
        isCallMinimized = false

        uiState = uiState.copy(
            currentScreen = Screen.DialPad,
            status = "Call ended",
            activeNumber = "",
            caller = ""
        )
    }

    private fun isSystemMessage(body: String): Boolean {
        return body.startsWith("SIPCORE_DELIVERED|") ||
                body.startsWith("SIPCORE_READ|") ||
                body.startsWith("SIPCORE_DELETE|") ||
                body.startsWith("SIPCORE_REACTION|")
    }

    private fun visibleMessageBody(body: String): String {
        return if (body.startsWith("SIPCORE_MSG|")) {
            body.split("|", limit = 3).getOrNull(2) ?: body
        } else {
            body
        }
    }


    private fun sendTextMessage(
        to: String,
        text: String
    ) {
        val cleanTo = to.trim()
        val cleanText = text.trim()
        val cleanFrom = uiState.extension.trim()

        if (cleanTo.isBlank() || cleanText.isBlank() || cleanFrom.isBlank()) {
            return
        }

        val contact = contacts.firstOrNull {
            it.extension == cleanTo
        }

        if (contact != null && contact.status != "Active") {
            uiState = uiState.copy(
                status = "Extension is not active"
            )
            return
        }

        val visibleText = visibleMessageBody(cleanText)
        val now = System.currentTimeMillis()
        val messageId = UUID.randomUUID().toString()

        val outgoingMessage =
            ChatMessage(
                id = messageId,
                extension = cleanTo,
                body = visibleText,
                isMine = true,
                time = now,
                status = MessageStatus.Sending
            )

        messages =
            (
                    messages.filter { it.id != messageId } +
                            outgoingMessage
                    )
                .distinctBy { it.id }
                .sortedBy { it.time }

        selectedMessages =
            messages
                .filter { it.extension == cleanTo }
                .sortedBy { it.time }

        uiState = uiState.copy(
            currentScreen = Screen.Chat,
            selectedConversation = cleanTo,
            status = "Sending message..."
        )

        lifecycleScope.launch {
            safeRunSuspend("send message through middleware") {

                dao.insertMessage(
                    ChatMessageEntity(
                        messageId = messageId,
                        conversationId = cleanTo,
                        sender = cleanFrom,
                        body = visibleText,
                        isMine = true,
                        sentAt = now,
                        status = MessageStatus.Sending.name,
                        isDeleted = false,
                        reaction = null,
                        replyToId = null,
                        replyPreview = null
                    )
                )

                dao.saveConversation(
                    ConversationEntity(
                        extension = cleanTo,
                        lastMessage = visibleText,
                        lastMessageAt = now,
                        unreadCount = 0
                    )
                )

                try {
                    ApiClient.api.saveChatMessage(
                        SaveChatMessageRequest(
                            messageId = messageId,
                            conversationId = getConversationId(
                                cleanFrom,
                                cleanTo
                            ),
                            senderExtension = cleanFrom,
                            receiverExtension = cleanTo,
                            body = visibleText,
                            status = MessageStatus.Sent.name,
                            isDeleted = false,
                            reaction = null,
                            replyToId = null,
                            replyPreview = null
                        )
                    )

                    dao.updateMessageStatus(
                        messageId,
                        MessageStatus.Sent.name
                    )

                    val sentMessage =
                        outgoingMessage.copy(
                            status = MessageStatus.Sent
                        )

                    messages =
                        messages.map {
                            if (it.id == messageId) sentMessage else it
                        }

                    syncConversationFromMiddleware(cleanTo)

                    val rows = dao.getMessages(cleanTo)

                    selectedMessages =
                        rows.map { it.toChatMessage() }
                            .sortedBy { it.time }

                    messages =
                        (
                                messages.filter { it.extension != cleanTo } +
                                        selectedMessages
                                )
                            .distinctBy { it.id }
                            .sortedBy { it.time }

                    loadConversations()

                    uiState = uiState.copy(
                        status = "Message sent"
                    )

                } catch (ex: Exception) {
                    ex.printStackTrace()

                    dao.updateMessageStatus(
                        messageId,
                        MessageStatus.Failed.name
                    )

                    messages =
                        messages.map {
                            if (it.id == messageId) {
                                it.copy(status = MessageStatus.Failed)
                            } else {
                                it
                            }
                        }

                    selectedMessages =
                        messages
                            .filter { it.extension == cleanTo }
                            .sortedBy { it.time }

                    uiState = uiState.copy(
                        status = "Message failed"
                    )
                }
            }
        }
    }

    private fun getConversationId(
        extension1: String,
        extension2: String
    ): String {
        return listOf(
            extractExtensionFromDisplay(extension1),
            extractExtensionFromDisplay(extension2)
        )
            .sorted()
            .joinToString("_")
    }


    override fun onResume() {
        super.onResume()

        restoreActiveCallIfNeeded()

        if (uiState.registered) {
            loadContacts()
            startPresenceRefresh()

            if (
                uiState.currentScreen == Screen.Chat &&
                uiState.selectedConversation.isNotBlank()
            ) {
                startChatRefresh()
            } else {
                loadConversations()
            }
        }

        if (SipCoreHolder.isCallActive) {
            sipManager.reconnectAudio()
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.MODIFY_AUDIO_SETTINGS
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(
                Manifest.permission.POST_NOTIFICATIONS
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(
                Manifest.permission.BLUETOOTH_CONNECT
            )
        }

        val missing =
            permissions.filter {
                ContextCompat.checkSelfPermission(
                    this,
                    it
                ) != PackageManager.PERMISSION_GRANTED
            }

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                missing.toTypedArray(),
                1001
            )
        }
    }

    override fun onRegistered() {
        runOnUiThread {
            safeRun("registered callback") {

                autoRegistrationStarted = false
                isLoggingIn = false

                val activeExt = pendingLoginExtension?.ifBlank { null } ?: uiState.extension
                val activePass = pendingLoginPassword?.ifBlank { null }

                if (!activePass.isNullOrBlank() && !activeExt.isNullOrBlank()) {
                    SecureCredentialStore.savePassword(
                        context = this@MainActivity,
                        password = activePass
                    )

                    lifecycleScope.launch(Dispatchers.IO) {
                        dao.saveCredentials(
                            SipCredentialEntity(
                                extension = activeExt,
                                password = "",
                                domain = uiState.domain.ifBlank { "4.206.202.181:5083" }
                            )
                        )
                    }
                }

                pendingLoginPassword = null
                pendingLoginExtension = null

                uiState = uiState.copy(
                    registered = true,
                    status = "Registered"
                )

                if (uiState.currentScreen == Screen.Login) {
                    navigateSafely(Screen.Home)
                }

                /*
                 * Start or refresh the foreground service.
                 * The service must not initialize another PJSIP Endpoint.
                 */
                val serviceIntent =
                    Intent(
                        this,
                        SipForegroundService::class.java
                    ).apply {
                        action =
                            SipForegroundService.ACTION_START
                    }

                ContextCompat.startForegroundService(
                    this,
                    serviceIntent
                )

                loadConversations()
                loadContacts()
                startPresenceHeartbeat()
                registerFirebaseToken()

                lifecycleScope.launch {
                    delay(5000)
                    startPresenceRefresh()
                }
            }
        }
    }

    override fun onRegistrationFailed(reason: String) {
        runOnUiThread {
            safeRun("registration failed") {

                autoRegistrationStarted = false
                isLoggingIn = false
                pendingLoginPassword = null
                pendingLoginExtension = null

                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        dao.clearCredentials()
                        SecureCredentialStore.savePassword(this@MainActivity, "")
                    } catch (_: Exception) {}
                }

                val errorMessage = formatLoginErrorMessage(reason)

                uiState = uiState.copy(
                    registered = false,
                    currentScreen = Screen.Login,
                    status = errorMessage
                )
            }
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onIncomingCall(caller: String) {

        safeRun("incoming call") {

            val cleanCaller =
                extractExtensionFromDisplay(caller)

            val callerName =
                getDisplayNameForExtension(cleanCaller)

            val alreadyOnActiveCall =
                SipCoreHolder.isCallActive &&
                        uiState.currentScreen != Screen.IncomingCall

            if (
                alreadyOnActiveCall ||
                conferenceMembers.isNotEmpty()
            ) {
                safeRun("reject busy call") {
                    sipManager.rejectIncomingCallBusy()
                    NotificationHelper.cancelIncomingCall(this)
                }

                return@safeRun
            }

            rememberScreenBeforeCall()
            isCallMinimized = false

            currentCallNumber =
                extractExtensionFromDisplay(cleanCaller)

            currentCallIncoming = true
            callStartedAt = System.currentTimeMillis()
            callConnectedAt = 0L

            // IMPORTANT:
            // Call is ringing, not active yet.
            SipCoreHolder.isCallActive = false
            SipCoreHolder.activeNumber = callerName
            SipCoreHolder.callStatus = "Incoming call"

            safeRun("show incoming notification") {
                NotificationHelper.showIncomingCall(
                    this,
                    callerName
                )
            }

            runOnUiThread {
                uiState = uiState.copy(
                    caller = callerName,
                    activeNumber = callerName,
                    status = "Incoming call",
                    currentScreen = Screen.IncomingCall,
                    callDurationSeconds = 0
                )
            }

            // A SIP INVITE can arrive before Android contacts finish loading.
            // Resolve the display name on IO, keeping currentCallNumber raw.
            if (findSavedContact(cleanCaller) == null &&
                PhonebookNameResolver.findName(cleanCaller, phoneContacts) == null
            ) {
                lifecycleScope.launch {
                    val deviceName = withContext(Dispatchers.IO) {
                        PhonebookNameResolver.findNameOnDevice(
                            this@MainActivity,
                            cleanCaller
                        )
                    }

                    if (deviceName != null &&
                        currentCallIncoming &&
                        PhonebookNameResolver.numberKey(currentCallNumber) ==
                        PhonebookNameResolver.numberKey(cleanCaller) &&
                        uiState.currentScreen in listOf(
                            Screen.IncomingCall,
                            Screen.ActiveCall
                        )
                    ) {
                        val label = PhonebookNameResolver.formatName(
                            deviceName,
                            cleanCaller
                        )
                        uiState = uiState.copy(
                            caller = label,
                            activeNumber = label
                        )
                        SipCoreHolder.activeNumber = label
                    }
                }
            }
        }
    }

    private fun callGroup(groupId: Long) {
        lifecycleScope.launch {
            safeRunSuspend("call group") {
                val members = dao.getContactsInGroup(groupId)

                if (members.isEmpty())
                    return@safeRunSuspend

                conferenceMembers.clear()

                val first = members.first()
                val firstDisplay = getDisplayNameForExtension(first.extension)

                conferenceMembers.add(firstDisplay)
                updateConferenceUi()

                makeOutgoingCall(first.extension)

                delay(2500)

                members.drop(1).forEach { contact ->
                    val displayName = getDisplayNameForExtension(contact.extension)

                    if (!conferenceMembers.contains(displayName)) {
                        conferenceMembers.add(displayName)
                        updateConferenceUi()
                    }

                    sipManager.addConferenceParticipant(contact.extension)
                    delay(1500)
                }
            }
        }
    }

    override fun onCallStateChanged(
        state: String
    ) {
        runOnUiThread {
            safeRun(
                "call state changed"
            ) {
                Log.d(
                    "SIPCORE_CALL_STATE",
                    """
                state=$state
                activeNumber=${uiState.activeNumber}
                currentCallNumber=$currentCallNumber
                activeMeetingId=$activeMeetingId
                meetingJoinedReported=$meetingJoinedReported
                meetingLeftReported=$meetingLeftReported
                """.trimIndent()
                )

                when (state) {

                    "Ended",
                    "Disconnected" -> {

                        /*
                         * This must run before the conferenceMembers
                         * early-return block.
                         */
                        if (activeMeetingId.isNotBlank()) {
                            reportMeetingLeftIfNeeded()
                        }

                        NotificationHelper
                            .cancelIncomingCall(
                                this
                            )

                        RingbackPlayer.stop()

                        val stillHasConferenceParticipants =
                            conferenceMembers
                                .isNotEmpty()

                        if (stillHasConferenceParticipants) {
                            SipCoreHolder.isCallActive =
                                true

                            SipCoreHolder.callStatus =
                                "Connected"

                            uiState =
                                if (isCallMinimized) {
                                    uiState.copy(
                                        status =
                                            "Participant disconnected",

                                        conferenceParticipants =
                                            conferenceMembers
                                                .toList()
                                    )
                                } else {
                                    uiState.copy(
                                        currentScreen =
                                            Screen.ActiveCall,

                                        status =
                                            "Participant disconnected",

                                        conferenceParticipants =
                                            conferenceMembers
                                                .toList()
                                    )
                                }

                            return@safeRun
                        }

                        stopCallTimer()
                        saveCallLog()

                        callConnectedAt =
                            0L

                        conferenceMembers.clear()

                        SipCoreHolder.isCallActive =
                            false

                        SipCoreHolder.activeNumber =
                            ""

                        SipCoreHolder.callStatus =
                            "Call ended"

                        screenBeforeActiveCall =
                            Screen.Home

                        isCallMinimized =
                            false

                        uiState =
                            uiState.copy(
                                currentScreen =
                                    Screen.DialPad,

                                activeNumber =
                                    "",

                                caller =
                                    "",

                                status =
                                    "Call ended",

                                conferenceParticipants =
                                    emptyList()
                            )
                    }

                    "Connected",
                    "CONFIRMED" -> {

                        RingbackPlayer.stop()

                        if (callConnectedAt == 0L) {
                            callConnectedAt =
                                System.currentTimeMillis()

                            startCallTimer()
                        }

                        val number =
                            uiState.activeNumber
                                .ifBlank {
                                    currentCallNumber
                                }
                                .ifBlank {
                                    uiState.caller
                                }

                        SipCoreHolder.isCallActive =
                            true

                        SipCoreHolder.activeNumber =
                            number

                        SipCoreHolder.callStatus =
                            "Connected"

                        uiState =
                            if (isCallMinimized) {
                                uiState.copy(
                                    activeNumber =
                                        number,

                                    caller =
                                        "",

                                    status =
                                        "Connected",

                                    conferenceParticipants =
                                        conferenceMembers
                                            .toList()
                                )
                            } else {
                                uiState.copy(
                                    currentScreen =
                                        Screen.ActiveCall,

                                    activeNumber =
                                        number,

                                    caller =
                                        "",

                                    status =
                                        "Connected",

                                    conferenceParticipants =
                                        conferenceMembers
                                            .toList()
                                )
                            }

                        /*
                         * Connected and CONFIRMED may both arrive.
                         * The meetingJoinedReported flag prevents
                         * duplicate API requests.
                         */
                        if (activeMeetingId.isNotBlank()) {
                            reportMeetingJoinedIfNeeded()
                        }
                    }

                    else -> {

                        uiState =
                            if (
                                SipCoreHolder.isCallActive &&
                                !isCallMinimized &&
                                uiState.currentScreen !=
                                Screen.IncomingCall
                            ) {
                                uiState.copy(
                                    currentScreen =
                                        Screen.ActiveCall,

                                    status =
                                        state,

                                    conferenceParticipants =
                                        conferenceMembers
                                            .toList()
                                )
                            } else {
                                uiState.copy(
                                    status =
                                        state,

                                    conferenceParticipants =
                                        conferenceMembers
                                            .toList()
                                )
                            }
                    }
                }
            }
        }
    }


    private fun sendGroupMessage(groupId: Long, text: String) {
        lifecycleScope.launch {
            safeRunSuspend("send group message") {
                val members = dao.getContactsInGroup(groupId)

                members.forEach { contact ->
                    sipManager.sendMessage(contact.extension, text)
                }
            }
        }
    }

    private fun isIncomingRemoteMessage(
        currentExtension: String,
        message: RemoteChatMessage
    ): Boolean {
        return message.receiverExtension
            .trim()
            .equals(
                currentExtension.trim(),
                ignoreCase = true
            )
    }

    // Replace every existing conversation-loading/helper block in MainActivity
// with this single block. Do not keep older versions of these functions.

    private fun loadConversations(
        forceRemote: Boolean = false
    ) {
        val currentExtension =
            normalizeChatExtension(
                uiState.extension
            )

        if (currentExtension.isBlank()) {
            conversations = emptyList()
            conversationsError = "Extension is missing."
            uiState = uiState.copy(
                status = conversationsError
            )
            return
        }

        lifecycleScope.launch {
            /*
             * Always paint Room first. This keeps the Conversations screen
             * instant even when a middleware request is required afterward.
             */
            try {
                loadConversationsFromDatabase()
            } catch (localException: Exception) {
                Log.w(
                    "SIPCORE_CONVERSATIONS",
                    "Unable to preload conversations from Room.",
                    localException
                )
            }

            val now =
                System.currentTimeMillis()

            val cacheIsFresh =
                conversationsLastRemoteSyncAt > 0L &&
                        now - conversationsLastRemoteSyncAt <
                        conversationsStaleAfterMs

            if (!forceRemote && cacheIsFresh) {
                conversationsLoading = false
                conversationsError = ""
                return@launch
            }

            /*
             * Keep existing rows visible while silently refreshing.
             * The full-screen loader is only meaningful when the cache is empty.
             */
            conversationsLoading =
                conversations.isEmpty()

            conversationsError = ""

            try {
                val remoteMessages:
                        List<RemoteChatMessage> =
                    ApiClient.api
                        .getAllMessagesForExtension(
                            extension =
                                currentExtension,
                            after = null,
                            take = 1000
                        )

                saveRemoteMessagesLocally(
                    currentExtension =
                        currentExtension,
                    remoteMessages =
                        remoteMessages
                )

                /*
                 * Re-read Room after the merge so FCM writes, optimistic local
                 * messages and middleware rows all converge into one list.
                 */
                loadConversationsFromDatabase()

                conversationsLastRemoteSyncAt =
                    System.currentTimeMillis()

                conversations
                    .map {
                        normalizeChatExtension(
                            it.extension
                        )
                    }
                    .filter {
                        it.isNotBlank() &&
                                findSavedContact(it) == null
                    }
                    .distinct()
                    .forEach {
                        resolveUnknownExtension(it)
                    }

                if (conversations.isEmpty()) {
                    uiState =
                        uiState.copy(
                            status =
                                "No conversations yet"
                        )
                }

            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_CONVERSATIONS",
                    "Unable to refresh conversations from API",
                    exception
                )

                conversationsError =
                    exception.message
                        ?.trim()
                        ?.ifBlank {
                            "Unable to refresh conversations."
                        }
                        ?: "Unable to refresh conversations."

                /*
                 * Do not clear cached rows because a background refresh failed.
                 */
                try {
                    loadConversationsFromDatabase()
                } catch (_: Exception) {
                }

                if (conversations.isEmpty()) {
                    uiState =
                        uiState.copy(
                            status =
                                conversationsError
                        )
                }
            } finally {
                conversationsLoading = false
            }
        }
    }

    private suspend fun loadConversationsFromDatabase() {
        val rows: List<ConversationEntity> = dao.getConversations()

        conversations =
            rows.map { row: ConversationEntity ->
                val contact: ContactUi? =
                    contacts.firstOrNull { item: ContactUi ->
                        normalizeChatExtension(item.extension).equals(
                            normalizeChatExtension(row.extension),
                            ignoreCase = true
                        )
                    }

                ConversationUi(
                    extension = normalizeChatExtension(row.extension),
                    lastMessage = row.lastMessage,
                    lastMessageAt = normalizeChatTimestamp(row.lastMessageAt),
                    unreadCount = row.unreadCount,
                    isOnline = contact?.isOnline ?: false,
                    status = contact?.status ?: "Unknown",
                    companyId = contact?.companyId ?: 0,
                    companyName = contact?.companyName ?: "",
                    isExternal = contact?.isExternal ?: false
                )
            }
                .filter { conversation: ConversationUi ->
                    conversation.extension.isNotBlank()
                }
                .distinctBy { conversation: ConversationUi ->
                    conversation.extension.lowercase()
                }
                .sortedByDescending { conversation: ConversationUi ->
                    normalizeChatTimestamp(conversation.lastMessageAt)
                }
    }

    private fun buildConversationsFromMessages(
        currentExtension: String,
        remoteMessages: List<RemoteChatMessage>
    ): List<ConversationUi> {
        val cleanCurrentExtension = normalizeChatExtension(currentExtension)

        if (cleanCurrentExtension.isBlank()) {
            return emptyList()
        }

        val groupedMessages: Map<String, List<RemoteChatMessage>> =
            remoteMessages
                .filter { message: RemoteChatMessage ->
                    val sender = normalizeChatExtension(message.senderExtension)
                    val receiver = normalizeChatExtension(message.receiverExtension)

                    sender.isNotBlank() &&
                            receiver.isNotBlank() &&
                            (
                                    sender.equals(cleanCurrentExtension, ignoreCase = true) ||
                                            receiver.equals(cleanCurrentExtension, ignoreCase = true)
                                    )
                }
                .groupBy { message: RemoteChatMessage ->
                    getOtherChatExtension(
                        currentExtension = cleanCurrentExtension,
                        message = message
                    )
                }

        val result = mutableListOf<ConversationUi>()

        groupedMessages.forEach { entry: Map.Entry<String, List<RemoteChatMessage>> ->
            val otherExtension = normalizeChatExtension(entry.key)

            if (
                otherExtension.isBlank() ||
                otherExtension.equals(cleanCurrentExtension, ignoreCase = true)
            ) {
                return@forEach
            }

            val orderedMessages: List<RemoteChatMessage> =
                entry.value.sortedBy { message: RemoteChatMessage ->
                    parseChatMessageTime(message.sentAt)
                }

            val latestMessage: RemoteChatMessage =
                orderedMessages.lastOrNull() ?: return@forEach

            val contact: ContactUi? =
                contacts.firstOrNull { item: ContactUi ->
                    normalizeChatExtension(item.extension).equals(
                        otherExtension,
                        ignoreCase = true
                    )
                }

            val unreadCount =
                orderedMessages.count { message: RemoteChatMessage ->
                    normalizeChatExtension(message.receiverExtension).equals(
                        cleanCurrentExtension,
                        ignoreCase = true
                    ) &&
                            !message.status.equals(
                                MessageStatus.Read.name,
                                ignoreCase = true
                            ) &&
                            !message.isDeleted
                }

            result +=
                ConversationUi(
                    extension = otherExtension,
                    lastMessage = buildChatConversationPreview(latestMessage),
                    lastMessageAt = parseChatMessageTime(latestMessage.sentAt),
                    unreadCount = unreadCount,
                    isOnline = contact?.isOnline ?: false,
                    status = contact?.status ?: "Unknown",
                    companyId = contact?.companyId ?: 0,
                    companyName = contact?.companyName ?: "",
                    isExternal = contact?.isExternal ?: false
                )
        }

        return result
            .distinctBy { conversation: ConversationUi ->
                conversation.extension.lowercase()
            }
            .sortedByDescending { conversation: ConversationUi ->
                conversation.lastMessageAt
            }
    }

    private suspend fun saveRemoteMessagesLocally(
        currentExtension: String,
        remoteMessages: List<RemoteChatMessage>
    ) {
        val cleanCurrentExtension = normalizeChatExtension(currentExtension)

        remoteMessages.forEach { remote: RemoteChatMessage ->
            val otherExtension =
                getOtherChatExtension(
                    currentExtension = cleanCurrentExtension,
                    message = remote
                )

            if (otherExtension.isBlank()) {
                return@forEach
            }

            val messageId =
                remote.messageId
                    .trim()
                    .ifBlank {
                        createRemoteChatFallbackId(remote)
                    }

            val senderExtension =
                normalizeChatExtension(remote.senderExtension)

            dao.insertMessage(
                ChatMessageEntity(
                    messageId = messageId,
                    conversationId =
                        remote.conversationId
                            .trim()
                            .ifBlank {
                                getConversationId(
                                    cleanCurrentExtension,
                                    otherExtension
                                )
                            },
                    sender = senderExtension,
                    body = remote.body,
                    isMine =
                        senderExtension.equals(
                            cleanCurrentExtension,
                            ignoreCase = true
                        ),
                    sentAt = parseChatMessageTime(remote.sentAt),
                    status =
                        remote.status
                            .trim()
                            .ifBlank { MessageStatus.Sent.name },
                    isDeleted = remote.isDeleted,
                    reaction = remote.reaction,
                    replyToId = remote.replyToId,
                    replyPreview = remote.replyPreview
                )
            )
        }

        val rebuilt: List<ConversationUi> =
            buildConversationsFromMessages(
                currentExtension = cleanCurrentExtension,
                remoteMessages = remoteMessages
            )

        rebuilt.forEach { conversation: ConversationUi ->
            dao.saveConversation(
                ConversationEntity(
                    extension = conversation.extension,
                    lastMessage = conversation.lastMessage,
                    lastMessageAt = conversation.lastMessageAt,
                    unreadCount = conversation.unreadCount
                )
            )
        }
    }

    private fun getOtherChatExtension(
        currentExtension: String,
        message: RemoteChatMessage
    ): String {
        val cleanCurrent = normalizeChatExtension(currentExtension)
        val sender = normalizeChatExtension(message.senderExtension)
        val receiver = normalizeChatExtension(message.receiverExtension)

        return when {
            sender.equals(cleanCurrent, ignoreCase = true) -> receiver
            receiver.equals(cleanCurrent, ignoreCase = true) -> sender
            else -> ""
        }
    }

    private fun normalizeChatExtension(value: String?): String {
        var result = value?.trim().orEmpty()

        if (result.startsWith("sip:", ignoreCase = true)) {
            result = result.substringAfter(":")
        }

        return result
            .substringBefore("@")
            .substringBefore(";")
            .trim()
    }

    private fun openContacts() {

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            loadPhoneContacts()
        } else {
            contactsPermissionLauncher.launch(
                Manifest.permission.READ_CONTACTS
            )
        }

        uiState =
            uiState.copy(
                currentScreen =
                    Screen.Contacts
            )
    }

    private fun normalizeChatTimestamp(value: Long): Long {
        if (value <= 0L) {
            return 0L
        }

        return if (value < 10_000_000_000L) {
            value * 1000L
        } else {
            value
        }
    }

    private fun parseChatMessageTime(value: String?): Long {
        val cleanValue = value?.trim().orEmpty()

        if (cleanValue.isBlank()) {
            return 0L
        }

        return runCatching {
            Instant.parse(cleanValue).toEpochMilli()
        }.recoverCatching {
            java.time.OffsetDateTime
                .parse(cleanValue)
                .toInstant()
                .toEpochMilli()
        }.recoverCatching {
            java.time.LocalDateTime
                .parse(cleanValue)
                .atZone(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrElse {
            normalizeChatTimestamp(cleanValue.toLongOrNull() ?: 0L)
        }
    }

    private fun buildChatConversationPreview(
        message: RemoteChatMessage
    ): String {
        if (message.isDeleted) {
            return "Message deleted"
        }

        val body = message.body.trim()

        if (body.isBlank()) {
            return "New message"
        }

        return when {
            body.contains("\"type\":\"voice\"", ignoreCase = true) ||
                    body.contains("\"type\": \"voice\"", ignoreCase = true) ->
                "Voice note"

            body.contains("\"type\":\"attachment\"", ignoreCase = true) ||
                    body.contains("\"type\": \"attachment\"", ignoreCase = true) ->
                "Attachment"

            body.contains("\"type\":\"image\"", ignoreCase = true) ||
                    body.contains("\"type\": \"image\"", ignoreCase = true) ->
                "Photo"

            else ->
                body
                    .replace("\n", " ")
                    .replace("\r", " ")
                    .trim()
        }
    }

    private fun createRemoteChatFallbackId(
        message: RemoteChatMessage
    ): String {
        val source =
            "${normalizeChatExtension(message.senderExtension)}|" +
                    "${normalizeChatExtension(message.receiverExtension)}|" +
                    "${message.sentAt}|${message.body}"

        return "remote_${source.hashCode()}"
    }


    private fun findSavedContact(
        extension: String
    ): ContactUi? {
        val clean =
            normalizeChatExtension(extension)

        return contacts.firstOrNull { contact ->
            normalizeChatExtension(
                contact.extension
            ).equals(
                clean,
                ignoreCase = true
            )
        }
    }

    private fun resolvedExtension(
        extension: String
    ): ResolveExtensionResponse? {
        val clean =
            normalizeChatExtension(extension)

        return resolvedExtensions[
            clean.lowercase()
        ]
    }

    private fun resolveUnknownExtension(
        extension: String,
        onResolved: (
            ResolveExtensionResponse?
        ) -> Unit = {}
    ) {
        val requester =
            normalizeChatExtension(
                uiState.extension
            )

        val target =
            normalizeChatExtension(extension)

        if (requester.isBlank() ||
            target.isBlank() ||
            requester.equals(
                target,
                ignoreCase = true
            )
        ) {
            onResolved(null)
            return
        }

        /*
         * Saved/federated contacts are already the preferred source because
         * they may contain locally maintained names and permissions.
         */
        if (findSavedContact(target) != null) {
            onResolved(null)
            return
        }

        resolvedExtension(target)?.let {
            onResolved(it)
            return
        }

        val cacheKey =
            target.lowercase()

        if (!resolvingExtensions.add(cacheKey)) {
            return
        }

        lifecycleScope.launch {
            try {
                val result =
                    ApiClient.api.resolveExtension(
                        requesterExtension =
                            requester,
                        targetExtension =
                            target
                    )

                if (result.success &&
                    result.exists
                ) {
                    resolvedExtensions =
                        resolvedExtensions +
                                (
                                        cacheKey to
                                                result.copy(
                                                    extension =
                                                        result.extension
                                                            .ifBlank {
                                                                target
                                                            }
                                                )
                                        )
                    onResolved(result)
                } else {
                    onResolved(null)
                }
            } catch (exception: Exception) {
                Log.w(
                    "SIPCORE_EXTENSION",
                    "Unable to resolve extension $target",
                    exception
                )
                onResolved(null)
            } finally {
                resolvingExtensions.remove(
                    cacheKey
                )
            }
        }
    }

    private fun displayDetailsForExtension(
        extension: String
    ): Pair<String, Boolean> {
        val clean =
            normalizeChatExtension(extension)

        val saved =
            findSavedContact(clean)

        if (saved != null) {
            val name =
                saved.displayName
                    .trim()
                    .ifBlank {
                        clean
                    }

            return Pair(
                name,
                saved.isOnline
            )
        }

        val resolved =
            resolvedExtension(clean)

        val name =
            resolved
                ?.name
                ?.trim()
                ?.ifBlank {
                    clean
                }
                ?: clean

        return Pair(
            name,
            resolved?.isOnline == true
        )
    }

    private fun openConversation(
        extension: String
    ) {
        val cleanExtension =
            normalizeChatExtension(extension)

        val currentExtension =
            normalizeChatExtension(uiState.extension)

        if (cleanExtension.isBlank() ||
            currentExtension.isBlank()
        ) {
            uiState = uiState.copy(
                status =
                    "Conversation extension is missing."
            )
            return
        }

        /*
         * Open the screen immediately. Existing locally cached messages remain
         * visible while the latest three-day window is refreshed.
         */
        uiState = uiState.copy(
            currentScreen = Screen.Chat,
            selectedConversation = cleanExtension,
            status = ""
        )

        resolveUnknownExtension(
            cleanExtension
        )

        conversationInitialLoading = true
        conversationOlderLoading = false
        conversationHasMoreOlder = false
        conversationOldestSentAtUtc = null
        conversationOldestMessageId = ""
        conversationLoadError = ""
        conversationHistoryExpanded = false

        chatSearchQuery = ""
        chatSearchResults = emptyList()
        chatSearchError = ""
        chatSearchHasMore = false
        chatSearchNextSentAtUtc = null
        chatSearchNextMessageId = ""

        lifecycleScope.launch {
            /*
             * Populate the thread from Room first so opening a recent
             * conversation never presents a blank page while the network call
             * is running.
             */
            try {
                val localRows =
                    dao.getMessages(cleanExtension)

                if (localRows.isNotEmpty() &&
                    uiState.selectedConversation.equals(
                        cleanExtension,
                        ignoreCase = true
                    )
                ) {
                    selectedMessages =
                        localRows
                            .map { it.toChatMessage() }
                            .distinctBy { it.id }
                            .sortedBy { it.time }
                }
            } catch (localException: Exception) {
                Log.w(
                    "SIPCORE_CHAT",
                    "Unable to preload local conversation.",
                    localException
                )
            }

            try {
                val page =
                    ApiClient.api.getConversation(
                        userA = currentExtension,
                        userB = cleanExtension,
                        recentDays = 3,
                        take = 100
                    )

                if (!page.success) {
                    throw IllegalStateException(
                        page.message.ifBlank {
                            "Unable to load conversation."
                        }
                    )
                }

                val remoteMessages =
                    page.items
                        .sortedBy {
                            parseChatMessageTime(it.sentAt)
                        }

                saveRemoteMessagesLocally(
                    currentExtension =
                        currentExtension,
                    remoteMessages =
                        remoteMessages
                )

                val freshMessages =
                    remoteMessages
                        .map { remote ->
                            remote.toChatMessage(
                                currentExtension =
                                    currentExtension,
                                conversationExtension =
                                    cleanExtension
                            )
                        }
                        .distinctBy { it.id }
                        .sortedBy { it.time }

                if (uiState.selectedConversation.equals(
                        cleanExtension,
                        ignoreCase = true
                    )
                ) {
                    /*
                     * Merge instead of replacing so locally-created messages
                     * that have not yet appeared in the API response remain
                     * visible.
                     */
                    selectedMessages =
                        (selectedMessages + freshMessages)
                            .distinctBy { it.id }
                            .sortedBy { it.time }

                    messages =
                        (
                                messages.filterNot {
                                    it.extension.equals(
                                        cleanExtension,
                                        ignoreCase = true
                                    )
                                } +
                                        selectedMessages
                                )
                            .distinctBy { it.id }
                            .sortedBy { it.time }

                    conversationHasMoreOlder =
                        page.hasMoreOlder

                    conversationOldestSentAtUtc =
                        page.oldestSentAtUtc

                    conversationOldestMessageId =
                        page.oldestMessageId
                }

                markConversationMessagesRead(
                    conversationExtension =
                        cleanExtension,
                    messages =
                        remoteMessages
                )

                /*
                 * The conversation summary was already updated while saving
                 * these remote rows. Refresh only the local conversation list;
                 * do not run a global 1000-message API request just because one
                 * thread was opened.
                 */
                loadConversationsFromDatabase()
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_CHAT",
                    "Failed to open conversation $cleanExtension",
                    exception
                )

                conversationLoadError =
                    exception.message
                        ?: "Unable to load the latest messages."

                if (selectedMessages.isEmpty()) {
                    uiState = uiState.copy(
                        status =
                            "Unable to load this conversation."
                    )
                }
            } finally {
                if (uiState.selectedConversation.equals(
                        cleanExtension,
                        ignoreCase = true
                    )
                ) {
                    conversationInitialLoading = false

                    /*
                     * Five-second polling is only a fallback. FCM pushes update
                     * the open thread immediately through chatUpdateReceiver.
                     */
                    startChatRefresh()
                }
            }
        }
    }

    private fun loadOlderConversationMessages() {
        val currentExtension =
            normalizeChatExtension(uiState.extension)

        val conversationExtension =
            normalizeChatExtension(
                uiState.selectedConversation
            )

        val cursorTime =
            conversationOldestSentAtUtc

        if (currentExtension.isBlank() ||
            conversationExtension.isBlank() ||
            cursorTime.isNullOrBlank() ||
            conversationOlderLoading ||
            !conversationHasMoreOlder
        ) {
            return
        }

        conversationOlderLoading = true
        conversationLoadError = ""
        conversationHistoryExpanded = true

        lifecycleScope.launch {
            try {
                val page =
                    ApiClient.api.getConversation(
                        userA = currentExtension,
                        userB = conversationExtension,
                        recentDays = 3,
                        take = 50,
                        beforeSentAt = cursorTime,
                        beforeMessageId =
                            conversationOldestMessageId
                                .ifBlank { null }
                    )

                if (!page.success) {
                    throw IllegalStateException(
                        page.message.ifBlank {
                            "Unable to load older messages."
                        }
                    )
                }

                val olderRemote =
                    page.items
                        .sortedBy {
                            parseChatMessageTime(it.sentAt)
                        }

                saveRemoteMessagesLocally(
                    currentExtension =
                        currentExtension,
                    remoteMessages =
                        olderRemote
                )

                val olderMessages =
                    olderRemote
                        .map { remote ->
                            remote.toChatMessage(
                                currentExtension =
                                    currentExtension,
                                conversationExtension =
                                    conversationExtension
                            )
                        }

                if (uiState.selectedConversation.equals(
                        conversationExtension,
                        ignoreCase = true
                    )
                ) {
                    selectedMessages =
                        (olderMessages + selectedMessages)
                            .distinctBy { it.id }
                            .sortedBy { it.time }

                    messages =
                        (
                                messages.filterNot {
                                    it.extension.equals(
                                        conversationExtension,
                                        ignoreCase = true
                                    )
                                } +
                                        selectedMessages
                                )
                            .distinctBy { it.id }
                            .sortedBy { it.time }

                    conversationHasMoreOlder =
                        page.hasMoreOlder

                    conversationOldestSentAtUtc =
                        page.oldestSentAtUtc
                            ?: conversationOldestSentAtUtc

                    conversationOldestMessageId =
                        page.oldestMessageId
                            .ifBlank {
                                conversationOldestMessageId
                            }
                }
            } catch (exception: Exception) {
                Log.e(
                    "SIPCORE_CHAT",
                    "Failed to load older messages.",
                    exception
                )

                conversationLoadError =
                    exception.message
                        ?: "Unable to load older messages."
            } finally {
                conversationOlderLoading = false
            }
        }
    }

    private fun searchChatMessages(
        query: String,
        loadMore: Boolean = false
    ) {
        val cleanQuery =
            query.trim()

        val currentExtension =
            normalizeChatExtension(uiState.extension)

        val conversationExtension =
            normalizeChatExtension(
                uiState.selectedConversation
            )

        chatSearchQuery = query
        chatSearchJob?.cancel()

        if (cleanQuery.length < 2 ||
            currentExtension.isBlank()
        ) {
            chatSearchLoading = false
            chatSearchResults = emptyList()
            chatSearchError = ""
            chatSearchHasMore = false
            chatSearchNextSentAtUtc = null
            chatSearchNextMessageId = ""
            return
        }

        if (loadMore &&
            (
                    chatSearchLoading ||
                            !chatSearchHasMore
                    )
        ) {
            return
        }

        chatSearchJob =
            lifecycleScope.launch {
                if (!loadMore) {
                    delay(350)
                }

                chatSearchLoading = true
                chatSearchError = ""

                try {
                    val response =
                        ApiClient.api.searchChatMessages(
                            extension =
                                currentExtension,
                            query =
                                cleanQuery,
                            otherExtension =
                                conversationExtension
                                    .ifBlank { null },
                            beforeSentAt =
                                if (loadMore) {
                                    chatSearchNextSentAtUtc
                                } else {
                                    null
                                },
                            beforeMessageId =
                                if (loadMore) {
                                    chatSearchNextMessageId
                                        .ifBlank { null }
                                } else {
                                    null
                                },
                            take = 50
                        )

                    if (!response.success) {
                        throw IllegalStateException(
                            response.message.ifBlank {
                                "Message search failed."
                            }
                        )
                    }

                    if (chatSearchQuery.trim() != cleanQuery) {
                        return@launch
                    }

                    chatSearchResults =
                        if (loadMore) {
                            (
                                    chatSearchResults +
                                            response.items
                                    )
                                .distinctBy {
                                    it.message.messageId
                                }
                        } else {
                            response.items
                                .distinctBy {
                                    it.message.messageId
                                }
                        }

                    chatSearchHasMore =
                        response.hasMore

                    chatSearchNextSentAtUtc =
                        response.nextBeforeSentAtUtc

                    chatSearchNextMessageId =
                        response.nextBeforeMessageId
                } catch (exception: Exception) {
                    if (chatSearchQuery.trim() == cleanQuery) {
                        chatSearchError =
                            exception.message
                                ?: "Unable to search messages."
                    }
                } finally {
                    if (chatSearchQuery.trim() == cleanQuery) {
                        chatSearchLoading = false
                    }
                }
            }
    }

    private fun RemoteChatMessage.toChatMessage(
        currentExtension: String,
        conversationExtension: String
    ): ChatMessage {
        val cleanMessageId =
            messageId
                .trim()
                .ifBlank {
                    createRemoteChatFallbackId(this)
                }

        val isMine =
            normalizeChatExtension(
                senderExtension
            ).equals(
                normalizeChatExtension(
                    currentExtension
                ),
                ignoreCase = true
            )

        val parsedStatus =
            runCatching {
                MessageStatus.valueOf(
                    status
                        .trim()
                        .ifBlank {
                            MessageStatus.Sent.name
                        }
                )
            }.getOrElse {
                MessageStatus.Sent
            }

        return ChatMessage(
            id = cleanMessageId,
            extension =
                normalizeChatExtension(
                    conversationExtension
                ),
            body = body,
            isMine = isMine,
            time =
                parseChatMessageTime(
                    sentAt
                ),
            status = parsedStatus,
            isDeleted = isDeleted,
            reaction = reaction,
            replyToId = replyToId,
            replyPreview = replyPreview
        )
    }

    private suspend fun markConversationMessagesRead(
        conversationExtension: String,
        messages: List<RemoteChatMessage>
    ) {
        val currentExtension =
            uiState.extension.trim()

        messages
            .filter { message ->
                message.receiverExtension
                    .trim()
                    .equals(
                        currentExtension,
                        ignoreCase = true
                    ) &&
                        !message.status.equals(
                            "Read",
                            ignoreCase = true
                        ) &&
                        message.messageId.isNotBlank()
            }
            .forEach { message ->
                try {
                    ApiClient.api.markMessageRead(
                        MessageStatusActionRequest(
                            messageId =
                                message.messageId,
                            actorExtension =
                                currentExtension
                        )
                    )

                    dao.updateMessageStatus(
                        message.messageId,
                        MessageStatus.Read.name
                    )
                } catch (exception: Exception) {
                    Log.e(
                        "SIPCORE_CONVERSATIONS",
                        "Unable to mark ${message.messageId} as read",
                        exception
                    )
                }
            }

        conversations =
            conversations.map { conversation ->
                if (conversation.extension.equals(
                        conversationExtension,
                        ignoreCase = true
                    )
                ) {
                    conversation.copy(
                        unreadCount = 0
                    )
                } else {
                    conversation
                }
            }
    }



    private fun saveCallLog() {
        val number = currentCallNumber

        if (number.isBlank()) {
            return
        }

        val duration =
            if (callConnectedAt > 0L) {
                (
                        (
                                System.currentTimeMillis() -
                                        callConnectedAt
                                ) / 1000
                        ).toInt()
            } else {
                0
            }

        val missed =
            currentCallIncoming &&
                    callConnectedAt == 0L

        lifecycleScope.launch {
            safeRunSuspend("save call log") {
                dao.insertCallLog(
                    CallLogEntity(
                        number = number,
                        time = System.currentTimeMillis(),
                        isIncoming = currentCallIncoming,
                        isMissed = missed,
                        durationSeconds = duration
                    )
                )

                loadCallLogs()
            }
        }

        currentCallNumber = ""
        currentCallIncoming = false
        callStartedAt = 0L
        callConnectedAt = 0L
    }

    private fun loadCallLogs() {
        lifecycleScope.launch {
            safeRunSuspend("load call logs") {
                val rows =
                    dao.getCallLogs()

                callLogs =
                    rows.map {
                        CallLogUi(
                            number = it.number,
                            time = it.time,
                            isIncoming = it.isIncoming,
                            isMissed = it.isMissed,
                            durationSeconds = it.durationSeconds
                        )
                    }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        safeRun("new intent") {
            handleIntent(intent)
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()

        callTimerJob = lifecycleScope.launch {
            while (true) {
                delay(1000)

                val seconds =
                    if (callConnectedAt > 0L) {
                        ((System.currentTimeMillis() - callConnectedAt) / 1000).toInt()
                    } else {
                        0
                    }

                uiState = uiState.copy(
                    callDurationSeconds = seconds
                )
            }
        }
    }

    private fun stopCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = null
        callDurationSeconds = 0

        uiState =
            uiState.copy(
                callDurationSeconds = 0
            )
    }

    private fun openMeetingFromNotification(
        meetingId: String,
        notificationCompanyId: String,
        conferenceNumber: String
    ) {
        val cleanMeetingId = meetingId.trim()

        if (cleanMeetingId.isBlank()) return

        lifecycleScope.launch {
            val effectiveCompanyId =
                if (uiState.companyId > 0) {
                    uiState.companyId
                } else {
                    notificationCompanyId.toIntOrNull() ?: 0
                }

            uiState = uiState.copy(
                selectedMeetingId = cleanMeetingId,
                selectedMeetingConferenceNumber = conferenceNumber.trim(),
                currentScreen = Screen.MeetingDetail,
                status =
                    if (effectiveCompanyId > 0)
                        "Opened meeting"
                    else
                        "Opening meeting after login..."
            )
        }
    }
    private fun logout() {
        lifecycleScope.launch {
            stopPresenceRefresh()

            safeRunSuspend("clear credentials") {
                dao.clearCredentials()
                SecureCredentialStore.clear(this@MainActivity)
            }

            safeRun("stop sip") {
                sipManager.stop()
            }

            safeRun("stop timer") {
                stopCallTimer()
            }

            safeRun("stop foreground service") {
                val stopIntent =
                    Intent(
                        this@MainActivity,
                        SipForegroundService::class.java
                    ).apply {
                        action =
                            SipForegroundService.ACTION_STOP
                    }

                startService(stopIntent)
            }

            SipCoreHolder.isCallActive = false
            SipCoreHolder.activeNumber = ""
            SipCoreHolder.callStatus = ""

            autoRegistrationStarted = false
            isLoggingIn = false

            uiState =
                SipUiState(
                    currentScreen = Screen.Login,
                    status = "Logged out",
                    registered = false
                )

            conversations = emptyList()
            selectedMessages = emptyList()
            messages = emptyList()
            callLogs = emptyList()
            contacts = emptyList()
        }
    }

    override fun onDestroy() {
        stopChatRefresh()

        try {
            unregisterReceiver(
                chatUpdateReceiver
            )
        } catch (_: Exception) {
        }

        super.onDestroy()

        // Do not stop SIP here. Only stop SIP from logout().
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        val fromPush =
            intent.getBooleanExtra("fromPush", false)

        if (fromPush) {
            safeRun("wake sip from notification intent") {
                ensureSipReadyFromPush()
            }
        }

        // -------------------------------------------------------
        // SHARE TEXT INTO SIPCORE
        // -------------------------------------------------------
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText =
                intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?.trim()
                    .orEmpty()

            if (sharedText.isNotBlank()) {
                uiState = uiState.copy(
                    currentScreen = Screen.Chat,
                    selectedConversation = "",
                    prefilledChatText = sharedText,
                    status = "Select or enter recipient to send shared text"
                )
            }

            intent.action = null
            intent.removeExtra(Intent.EXTRA_TEXT)
            intent.removeExtra("fromPush")

            return
        }

        // -------------------------------------------------------
        // OPEN MEETING FROM PUSH
        // -------------------------------------------------------
        val openMeeting =
            intent.getBooleanExtra("openMeeting", false)

        val meetingId =
            intent.getStringExtra("meetingId")
                ?.trim()
                .orEmpty()

        val meetingCompanyId =
            intent.getStringExtra("companyId")
                ?.trim()
                .orEmpty()

        val conferenceNumber =
            intent.getStringExtra("conferenceNumber")
                ?.trim()
                .orEmpty()

        if (openMeeting && meetingId.isNotBlank()) {
            openMeetingFromNotification(
                meetingId = meetingId,
                notificationCompanyId = meetingCompanyId,
                conferenceNumber = conferenceNumber
            )

            intent.removeExtra("fromPush")
            intent.removeExtra("openMeeting")
            intent.removeExtra("meetingId")
            intent.removeExtra("companyId")
            intent.removeExtra("conferenceNumber")

            return
        }

        // -------------------------------------------------------
        // OPEN WORKDESK TASK FROM PUSH
        // -------------------------------------------------------
        val openWorkDeskTask =
            intent.getBooleanExtra("openWorkDeskTask", false)

        val taskId =
            intent.getStringExtra("taskId")
                ?.trim()
                .orEmpty()

        val companyIdFromPush =
            intent.getStringExtra("companyId")
                ?.trim()
                .orEmpty()

        if (openWorkDeskTask && taskId.isNotBlank()) {
            openWorkDeskTaskFromNotification(
                taskId = taskId,
                notificationCompanyId = companyIdFromPush
            )

            intent.removeExtra("fromPush")
            intent.removeExtra("openWorkDeskTask")
            intent.removeExtra("taskId")
            intent.removeExtra("companyId")

            return
        }

        // -------------------------------------------------------
        // OPEN CHAT FROM PUSH
        // -------------------------------------------------------
        val openChat =
            intent.getBooleanExtra("openChat", false)

        val conversationExtension =
            intent.getStringExtra("conversationExtension")
                ?.trim()
                .orEmpty()

        if (!openChat || conversationExtension.isBlank()) {
            intent.removeExtra("fromPush")
            return
        }

        NotificationHelper.cancelMessage(
            this,
            conversationExtension
        )

        lifecycleScope.launch {
            safeRunSuspend("open chat from notification") {
                syncConversationFromMiddleware(conversationExtension)

                dao.markConversationRead(conversationExtension)

                val rows =
                    dao.getMessages(conversationExtension)

                selectedMessages =
                    rows.map { it.toChatMessage() }
                        .sortedBy { it.time }

                messages =
                    (
                            messages.filter {
                                it.extension != conversationExtension
                            } + selectedMessages
                            )
                        .distinctBy { it.id }
                        .sortedBy { it.time }

                loadConversations()

                runOnUiThread {
                    uiState = uiState.copy(
                        currentScreen = Screen.Chat,
                        selectedConversation = conversationExtension,
                        isChatLoading = false,
                        status = "Conversation loaded"
                    )
                }
            }
        }

        intent.removeExtra("fromPush")
        intent.removeExtra("openChat")
        intent.removeExtra("conversationExtension")
    }

    private fun newMessage() {
        selectedMessages = emptyList()

        uiState =
            uiState.copy(
                currentScreen = Screen.Chat,
                selectedConversation = ""
            )
    }



    private suspend fun loadContactsOnce() {

        val localRows =
            dao.getLocalContacts()

        val localContacts =
            localRows.map {
                ContactUi(
                    extension = it.extension,
                    displayName = cleanContactName(
                        it.displayName,
                        it.extension
                    ),
                    isOnline = false,
                    status = "Unknown",
                    companyId = 0,
                    companyName = "",
                    isExternal = false,
                    canCall = true,
                    canMessage = true,
                    canViewPresence = true,
                    canUseWorkDesk = false
                )
            }

        val fallbackContacts =
            listOf(
                ContactUi(
                    extension = "7000",
                    displayName = "SIPCore Help Desk",
                    isOnline = true,
                    status = "Active",
                    companyId = 0,
                    companyName = "SIPCore",
                    isExternal = false,
                    canCall = true,
                    canMessage = true,
                    canViewPresence = true,
                    canUseWorkDesk = false
                )
            )

        val apiContacts =
            try {

                val apiExtensions =
                    ApiClient.api.getExtensions(uiState.extension)

                val myExtension =
                    apiExtensions.firstOrNull {
                        val clean =
                            it.extension
                                .trim()
                                .ifBlank {
                                    it.sipUsername
                                        ?.trim()
                                        .orEmpty()
                                }
                                .ifBlank {
                                    it.number
                                        ?.trim()
                                        .orEmpty()
                                }

                        clean.equals(
                            uiState.extension.trim(),
                            ignoreCase = true
                        )
                    }

                val myCompanyId =
                    myExtension?.companyId ?: 0

                val myCompanyName =
                    myExtension?.companyName
                        ?.trim()
                        .orEmpty()

                val myDisplayName =
                    myExtension?.name
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: uiState.extension

                val myOutboundNumber =
                    myExtension?.outboundNumber
                        ?.trim()
                        .orEmpty()

                val effectiveOutboundNumber =
                    if (myOutboundNumber.isNotBlank()) {
                        myOutboundNumber
                    } else {
                        uiState.outboundNumber
                    }

                uiState = uiState.copy(
                    companyId = myCompanyId,
                    companyName = myCompanyName,
                    displayName = myDisplayName,
                    outboundNumber = effectiveOutboundNumber,
                    hasOutboundNumber = effectiveOutboundNumber.isNotBlank()
                )

                println("UISTATE OUTBOUND = ${uiState.outboundNumber}")
                println("MY EXTENSION = ${myExtension?.extension}")
                println("MY OUTBOUND NUMBER FROM API = $myOutboundNumber")
                println("EFFECTIVE OUTBOUND NUMBER = $effectiveOutboundNumber")
                println("MY COMPANY ID = $myCompanyId")
                println("MY COMPANY NAME = $myCompanyName")

                if (myCompanyId == 0) {

                    emptyList()

                } else {

                    apiExtensions
                        .mapNotNull { item ->

                            val cleanExtension =
                                item.extension
                                    .trim()
                                    .ifBlank {
                                        item.sipUsername
                                            ?.trim()
                                            .orEmpty()
                                    }
                                    .ifBlank {
                                        item.number
                                            ?.trim()
                                            .orEmpty()
                                    }

                            if (
                                cleanExtension.isBlank() ||
                                cleanExtension.equals(
                                    uiState.extension.trim(),
                                    ignoreCase = true
                                )
                            ) {
                                null
                            } else {
                                val isExternal =
                                    item.isExternal ||
                                            item.companyId != myCompanyId

                                val contactName =
                                    item.name
                                        ?.trim()
                                        ?.takeIf { name ->
                                            name.isNotBlank()
                                        }
                                        ?: "Extension $cleanExtension"

                                ContactUi(
                                    extension = cleanExtension,
                                    displayName = cleanContactName(
                                        contactName,
                                        cleanExtension
                                    ),
                                    isOnline =
                                        if (item.canViewPresence) {
                                            item.isOnline
                                        } else {
                                            false
                                        },
                                    status =
                                        if (item.canViewPresence) {
                                            item.status ?: "Unknown"
                                        } else {
                                            "Hidden"
                                        },
                                    companyId = item.companyId,
                                    companyName =
                                        item.companyName
                                            ?.trim()
                                            .orEmpty(),
                                    isExternal = isExternal,
                                    canCall = item.canCall,
                                    canMessage = item.canMessage,
                                    canViewPresence = item.canViewPresence,
                                    canUseWorkDesk = item.canUseWorkDesk
                                )
                            }
                        }
                        .filter {
                            it.companyId == myCompanyId || it.isExternal
                        }
                }

            } catch (ex: Exception) {

                ex.printStackTrace()

                emptyList()
            }

        contacts =
            (apiContacts + localContacts + fallbackContacts)
                .distinctBy {
                    it.extension
                }
                .sortedWith(
                    compareBy<ContactUi> {
                        it.isExternal
                    }
                        .thenBy {
                            it.companyName
                        }
                        .thenBy {
                            it.displayName
                        }
                )
    }

    private fun loadContacts() {
        lifecycleScope.launch {
            safeRunSuspend("load contacts") {
                loadContactsOnce()
            }
        }
    }

    private fun cleanContactName(
        name: String?,
        extension: String
    ): String {
        val cleanExtension =
            extension.trim()

        var cleanName =
            name
                ?.trim()
                .orEmpty()

        if (cleanName.isBlank()) {
            return "Extension $cleanExtension"
        }

        cleanName =
            cleanName
                .replace("($cleanExtension)", "")
                .trim()

        return cleanName.ifBlank {
            "Extension $cleanExtension"
        }
    }

    private fun restoreActiveCallIfNeeded() {

        safeRun("restore active call") {

            if (
                SipCoreHolder.isCallActive &&
                !isCallMinimized &&
                SipCoreHolder.callStatus != "Incoming call"
            ) {

                uiState = uiState.copy(
                    currentScreen = Screen.ActiveCall,
                    activeNumber = SipCoreHolder.activeNumber,
                    status =
                        SipCoreHolder.callStatus.ifBlank {
                            "Connected"
                        },
                    conferenceParticipants =
                        conferenceMembers.toList()
                )

                if (
                    callConnectedAt > 0L &&
                    callTimerJob == null
                ) {
                    startCallTimer()
                }
            }
        }
    }

    private fun safeRun(
        tag: String,
        block: () -> Unit
    ) {
        try {
            block()
        } catch (ex: Exception) {
            ex.printStackTrace()

            uiState =
                uiState.copy(
                    status = "$tag failed"
                )
        }
    }

    private suspend fun safeRunSuspend(
        tag: String,
        block: suspend () -> Unit
    ) {
        try {
            block()
        } catch (ex: Exception) {
            ex.printStackTrace()

            runOnUiThread {
                uiState =
                    uiState.copy(
                        status = "$tag failed"
                    )
            }
        }
    }

    private fun extractExtensionFromDisplay(value: String): String {
        return try {
            if (value.contains("(") && value.contains(")")) {
                value.substringAfter("(")
                    .substringBefore(")")
                    .trim()
            } else {
                value.trim()
            }
        } catch (_: Exception) {
            value
        }
    }

    private fun getDisplayNameForExtension(extension: String): String {
        val cleanExt = PhonebookNameResolver.dialableNumber(extension)

        val contact = findSavedContact(cleanExt)
        if (contact?.displayName?.isNotBlank() == true) {
            return PhonebookNameResolver.formatName(contact.displayName, cleanExt)
        }

        val phonebookName = PhonebookNameResolver.findName(cleanExt, phoneContacts)
        if (phonebookName != null) {
            return PhonebookNameResolver.formatName(phonebookName, cleanExt)
        }

        val resolvedName = resolvedExtension(cleanExt)?.name
        if (!resolvedName.isNullOrBlank()) {
            return PhonebookNameResolver.formatName(resolvedName, cleanExt)
        }

        return cleanExt
    }

    private fun loadGroups() {
        lifecycleScope.launch {
            safeRunSuspend("load groups") {

                val rows = dao.getGroups()

                groups = rows.map { group ->

                    val members =
                        dao.getContactsInGroup(group.id)

                    GroupUi(
                        id = group.id,
                        name = group.name,
                        memberCount = members.size
                    )
                }
            }
        }
    }

    private fun openGroup(
        groupId: Long,
        groupName: String
    ) {
        lifecycleScope.launch {
            safeRunSuspend("open group") {
                selectedGroupId = groupId
                selectedGroupName = groupName

                val rows = dao.getContactsInGroup(groupId)

                selectedGroupMembers = rows.map {
                    GroupMemberUi(
                        extension = it.extension,
                        displayName = it.displayName
                    )
                }

            }
        }
    }

    private fun createGroup(name: String) {

        lifecycleScope.launch {

            safeRunSuspend("create group") {

                if (name.isBlank())
                    return@safeRunSuspend

                dao.createGroup(
                    ContactGroupEntity(
                        name = name.trim()
                    )
                )

                loadGroups()

            }
        }
    }

    private fun createContact(
        extension: String,
        displayName: String
    ) {
        lifecycleScope.launch {
            safeRunSuspend("create contact") {

                val cleanExtension = extension.trim()
                val cleanName = displayName.trim()

                if (cleanExtension.isBlank() || cleanName.isBlank()) {
                    return@safeRunSuspend
                }

                dao.saveLocalContact(
                    LocalContactEntity(
                        extension = cleanExtension,
                        displayName = cleanName
                    )
                )

                loadContacts()
            }
        }
    }

    private fun addContactToGroup(
        groupId: Long,
        extension: String
    ) {
        lifecycleScope.launch {
            safeRunSuspend("add member") {

                val contact = contacts.firstOrNull {
                    it.extension == extension
                }

                if (contact != null) {
                    dao.saveLocalContact(
                        LocalContactEntity(
                            extension = contact.extension,
                            displayName = contact.displayName
                        )
                    )
                }

                dao.addContactToGroup(
                    ContactGroupMemberEntity(
                        groupId = groupId,
                        extension = extension
                    )
                )

                openGroup(
                    groupId,
                    selectedGroupName
                )
            }
        }
    }

    private fun removeContactFromGroup(
        groupId: Long,
        extension: String
    ) {
        lifecycleScope.launch {

            safeRunSuspend("remove member") {

                dao.removeContactFromGroup(
                    groupId,
                    extension
                )

                openGroup(
                    groupId,
                    selectedGroupName
                )
            }
        }
    }


    private fun openEmail() {
        navigateSafely(Screen.Email)

        lifecycleScope.launch {
            mailError = ""
            uiState = uiState.copy(status = "Loading email...")

            safeRunSuspend("open email") {
                loadMailAccountsAndMessages()
            }
        }
    }

    private suspend fun loadMailAccounts() {
        val companyId = uiState.companyId
        val extension = uiState.extension.trim()

        if (companyId <= 0 || extension.isBlank()) {
            mailAccounts = emptyList()
            activeMailAccount = null
            return
        }

        val accounts = ApiClient.api.getMailAccounts(
            companyId = companyId,
            extension = extension
        )

        mailAccounts = accounts

        // Select the default mailbox, otherwise the first connected mailbox
        activeMailAccount =
            accounts.firstOrNull { it.isDefault }
                ?: accounts.firstOrNull()

        activeMailAccount?.id?.let { accountId ->
            loadMailFolders(accountId)
        }
    }

    private suspend fun loadMailAccountsAndMessages() {
        loadMailAccounts()

        val extension = uiState.extension.trim()

        val defaultAccount =
            mailAccounts.firstOrNull { it.isDefault }
                ?: mailAccounts.firstOrNull()

        if (defaultAccount == null || defaultAccount.id <= 0L) {
            mailMessages = emptyList()
            uiState = uiState.copy(status = "No mailbox connected yet.")
            return
        }

        syncMailAccountSuspend(defaultAccount.id)

        val page = ApiClient.api.getMailMessages(
            accountId = activeMailAccount?.id ?: return,
            extension = uiState.extension.trim(),
            folderId = selectedMailFolderId
        )

        mailMessages = page.messages

        uiState = uiState.copy(status = "Email loaded.")
    }

    private fun acceptCalendarInvite(attachment: MailAttachmentDto) {
        uiState = uiState.copy(status = "Meeting accepted: ${attachment.fileName}")
    }

    private fun tentativeCalendarInvite(attachment: MailAttachmentDto) {
        uiState = uiState.copy(status = "Meeting marked tentative: ${attachment.fileName}")
    }

    private fun declineCalendarInvite(attachment: MailAttachmentDto) {
        uiState = uiState.copy(status = "Meeting declined: ${attachment.fileName}")
    }

    private fun deleteMailMessage(mail: MailMessageDetailDto) {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("delete email") {
                val extension = uiState.extension.trim()

                ApiClient.api.deleteMail(
                    messageId = mail.id,
                    extension = extension
                )

                mailThreadMessages = mailThreadMessages.filterNot { it.id == mail.id }
                mailMessages = mailMessages.filterNot { it.id == mail.id }

                activeMailAccount?.id?.let { accountId ->
                    loadMailFolders(accountId)
                    loadMailMessages(accountId, selectedMailFolderId)
                }

                uiState = uiState.copy(status = "Email moved to Trash")
            }

            mailLoading = false
        }
    }


    private fun moveMailMessage(mail: MailMessageDetailDto, targetFolder: MailFolderDto) {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("move email") {
                ApiClient.api.moveMail(
                    messageId = mail.id,
                    request = MoveMailRequest(
                        extension = uiState.extension.trim(),
                        targetFolderId = targetFolder.id
                    )
                )

                activeMailAccount?.id?.let { accountId ->
                    loadMailFolders(accountId)
                    loadMailMessages(accountId, selectedMailFolderId)
                }

                uiState = uiState.copy(
                    currentScreen = Screen.Email,
                    status = "Email moved"
                )
            }

            mailLoading = false
        }
    }

    private fun copyMailMessage(mail: MailMessageDetailDto, targetFolder: MailFolderDto) {
        lifecycleScope.launch {
            mailLoading = true
            mailError = ""

            safeRunSuspend("copy email") {
                ApiClient.api.copyMail(
                    messageId = mail.id,
                    request = MoveMailRequest(
                        extension = uiState.extension.trim(),
                        targetFolderId = targetFolder.id
                    )
                )

                activeMailAccount?.id?.let { accountId ->
                    loadMailFolders(accountId)
                }

                uiState = uiState.copy(status = "Email copied")
            }

            mailLoading = false
        }
    }

    private fun openMailAttachment(attachment: MailAttachmentDto) {
        selectedMailAttachment = attachment
        attachmentDownloadProgress = 0
        attachmentLocalUri = null
        attachmentPreviewError = ""

        uiState = uiState.copy(
            currentScreen = Screen.EmailAttachmentPreview,
            status = when {
                attachment.contentType.startsWith("image/", true) ->
                    "Opening image preview..."
                attachment.contentType.equals("application/pdf", true) ->
                    "Opening PDF preview..."
                attachment.contentType.startsWith("video/", true) ->
                    "Opening video attachment..."
                attachment.contentType.startsWith("audio/", true) ->
                    "Opening audio attachment..."
                else ->
                    "Opening attachment..."
            }
        )

        downloadMailAttachment(attachment)
    }

    private suspend fun loadMailMessages(
        accountId: Long,
        folderId: Long? = selectedMailFolderId
    ) {
        val page = ApiClient.api.getMailMessages(
            accountId = accountId,
            extension = uiState.extension.trim(),
            folderId = folderId
        )

        mailMessages = page.messages
    }

    private fun convertMailToTask(mail: MailMessageDto) {
        lifecycleScope.launch {
            mailError = ""
            uiState = uiState.copy(status = "Converting email to WorkDesk task...")

            safeRunSuspend("convert mail to task") {
                val companyId = uiState.companyId
                val extension = uiState.extension.trim()

                if (companyId <= 0 || extension.isBlank()) {
                    mailError = "Company or extension is not resolved yet."
                    uiState = uiState.copy(status = mailError)
                    return@safeRunSuspend
                }

                val createdTask = ApiClient.api.convertMailToTask(
                    ConvertMailToTaskRequest(
                        companyId = companyId,
                        actorExtension = extension,
                        mailMessageId = mail.id,
                        assignedExtensions = listOf(extension),
                        priority = "Normal",
                        dueDate = null
                    )
                )

                selectedWorkTaskDetail = null
                workTasks =
                    listOf(createdTask) + workTasks.filterNot { it.taskId == createdTask.taskId }

                uiState = uiState.copy(
                    selectedTaskId = createdTask.taskId,
                    selectedTaskTitle = createdTask.title,
                    currentScreen = Screen.WorkDeskTask,
                    status = "Email converted to WorkDesk task"
                )
            }
        }
    }

    private fun startMailOAuth(provider: String) {
        lifecycleScope.launch {
            mailError = ""
            uiState = uiState.copy(status = "Starting $provider email connection...")

            safeRunSuspend("start mail oauth") {
                val companyId = uiState.companyId
                val extension = uiState.extension.trim()

                if (companyId <= 0 || extension.isBlank()) {
                    mailError = "Company or extension is not resolved yet."
                    uiState = uiState.copy(status = mailError)
                    return@safeRunSuspend
                }

                val response = ApiClient.api.startMailOAuth(
                    MailOAuthStartRequest(
                        companyId = companyId,
                        extension = extension,
                        provider = provider
                    )
                )

                val url = response.authorizationUrl.trim()

                if (url.isBlank()) {
                    mailError = response.message.ifBlank {
                        "Email OAuth is not available on the server yet."
                    }
                    uiState = uiState.copy(status = mailError)
                    return@safeRunSuspend
                }

                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

                uiState = uiState.copy(
                    status = "Complete the secure email login in your browser."
                )
            }
        }
    }

    private fun connectManualMailAccount(request: ConnectMailAccountRequest) {
        lifecycleScope.launch {
            mailError = ""
            uiState = uiState.copy(status = "Connecting mailbox...")

            try {
                if (request.companyId <= 0 || request.extension.isBlank()) {
                    mailError = "Company or extension is not resolved yet."
                    uiState = uiState.copy(status = mailError)
                    return@launch
                }

                val account = ApiClient.api.connectMailAccount(request)

                if (account.id <= 0L) {
                    mailError = "Unable to connect mailbox."
                    uiState = uiState.copy(status = mailError)
                    return@launch
                }

                uiState = uiState.copy(status = "Mailbox connected successfully.")

                loadMailAccounts()
                loadMailMessages(account.id)

            } catch (e: retrofit2.HttpException) {
                val errorBody = try {
                    e.response()?.errorBody()?.string()
                } catch (_: Exception) {
                    null
                }

                mailError = errorBody?.ifBlank { "HTTP ${e.code()}" } ?: "HTTP ${e.code()}"
                uiState = uiState.copy(status = mailError)
                e.printStackTrace()

            } catch (e: Exception) {
                mailError = e.message ?: "Unknown mailbox error."
                uiState = uiState.copy(status = mailError)
                e.printStackTrace()
            }
        }
    }

    private fun syncMailAccount(accountId: Long) {
        lifecycleScope.launch {
            mailError = ""
            uiState = uiState.copy(status = "Syncing mailbox...")

            safeRunSuspend("sync mail account") {
                syncMailAccountSuspend(accountId)
                loadMailMessages(accountId)
                uiState = uiState.copy(status = "Mailbox synced.")
            }
        }
    }

    private suspend fun syncMailAccountSuspend(accountId: Long) {
        val extension = uiState.extension.trim()

        if (accountId <= 0L || extension.isBlank()) {
            mailError = "Mailbox or extension is not resolved yet."
            uiState = uiState.copy(status = mailError)
            return
        }

        ApiClient.api.syncMailAccount(
            accountId = accountId,
            extension = extension
        )
    }

    private fun navigateSafely(screen: Screen) {
        when {
            screen == Screen.ActiveCall -> {
                isCallMinimized = false

                uiState = uiState.copy(
                    currentScreen = Screen.ActiveCall
                )
            }

            screen == Screen.IncomingCall -> {
                isCallMinimized = false

                uiState = uiState.copy(
                    currentScreen = Screen.IncomingCall
                )
            }

            SipCoreHolder.isCallActive -> {
                /*
                 * Navigating away from an ongoing call must not reopen
                 * ActiveCallScreen. Treat normal navigation as minimizing
                 * the call and keep the compact call bar visible.
                 */
                isCallMinimized = true

                uiState = uiState.copy(
                    currentScreen = screen
                )
            }

            else -> {
                uiState = uiState.copy(
                    currentScreen = screen
                )
            }
        }
    }

    private fun registerFirebaseToken() {

        println("FCM: registerFirebaseToken() called")

        FirebaseMessaging
            .getInstance()
            .token
            .addOnSuccessListener { token ->

                println("FCM TOKEN FOR ${uiState.extension}: $token")

                SipCoreTokenStore.saveToken(
                    context = this,
                    token = token
                )

                lifecycleScope.launch {

                    try {

                        ApiClient.api.registerFirebaseToken(
                            FirebaseTokenRequest(
                                extension = uiState.extension,
                                token = token,
                                tokenType = "fcm",
                                platform = "android"
                            )
                        )

                        println("FCM TOKEN SENT SUCCESSFULLY")

                    } catch (ex: Exception) {

                        ex.printStackTrace()

                        println("FCM TOKEN SEND FAILED: ${ex.message}")

                        runOnUiThread {
                            uiState = uiState.copy(
                                status = "Firebase API failed"
                            )
                        }
                    }
                }
            }
            .addOnFailureListener { ex ->

                ex.printStackTrace()

                println("FCM TOKEN FETCH FAILED: ${ex.message}")

                runOnUiThread {
                    uiState = uiState.copy(
                        status = "Firebase token failed"
                    )
                }
            }
    }

    private fun requestBatteryOptimizationExemption() {
        try {
            val powerManager =
                getSystemService(POWER_SERVICE) as PowerManager

            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                ).apply {
                    data = "package:$packageName".toUri()
                }

                startActivity(intent)
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }

    private fun buildMediaMessage(
        type: String,
        url: String,
        fileName: String,
        mimeType: String
    ): String {
        return "SIPCORE_MEDIA|$type|$url|$fileName|$mimeType"
    }

    private fun buildReplyMessage(
        replyToId: String,
        replyPreview: String,
        body: String
    ): String {
        return "SIPCORE_REPLY|$replyToId|$replyPreview|$body"
    }

    private fun buildConversationId(
        a: String,
        b: String
    ): String {
        return listOf(a, b)
            .sorted()
            .joinToString("_")
    }

    private fun saveMessageToMiddleware(
        message: ChatMessage,
        receiver: String
    ) {
        println("Cloud chat backup disabled. Message kept local only: ${message.id}")
    }

    private fun loadCallHistory() {
        lifecycleScope.launch {
            safeRunSuspend("load call history") {

                val rows =
                    dao.getCallLogs()

                callLogs =
                    rows.map {
                        CallLogUi(
                            number = it.number,
                            isIncoming = it.isIncoming,
                            isMissed = it.isMissed,
                            durationSeconds = it.durationSeconds,
                            time = it.time
                        )
                    }
            }
        }
    }

    fun callerDisplayName(number: String): String {
        return getDisplayNameForExtension(number)
    }

    private suspend fun syncConversationFromMiddleware(otherExtension: String) {
        val me = uiState.extension.trim()
        val other = extractExtensionFromDisplay(otherExtension)

        if (me.isBlank() || other.isBlank()) return

        val response =
            ApiClient.api.getConversation(
                userA = me,
                userB = other,
                recentDays = 3,
                take = 100
            )

        if (!response.success) {
            throw IllegalStateException(
                response.message.ifBlank {
                    "Unable to synchronize conversation."
                }
            )
        }

        val remoteMessages: List<RemoteChatMessage> =
            response.items

        for (remote: RemoteChatMessage in remoteMessages) {
            val sender = remote.senderExtension.trim()
            val receiver = remote.receiverExtension.trim()

            val conversationId =
                if (sender == me) receiver else sender

            val existing =
                dao.getMessageByMessageId(remote.messageId)

            val remoteTime =
                parseRemoteTimeOrNull(remote.sentAt)

            val finalSentAt =
                remoteTime
                    ?: existing?.sentAt
                    ?: System.currentTimeMillis()

            dao.upsertMessage(
                ChatMessageEntity(
                    messageId = remote.messageId,
                    conversationId = conversationId,
                    sender = sender,
                    body = visibleMessageBody(remote.body),
                    isMine = sender == me,
                    sentAt = finalSentAt,
                    status = remote.status.ifBlank {
                        existing?.status ?: MessageStatus.Sent.name
                    },
                    isDeleted = remote.isDeleted,
                    reaction = remote.reaction,
                    replyToId = remote.replyToId,
                    replyPreview = remote.replyPreview
                )
            )
        }

        val latest =
            remoteMessages.maxByOrNull {
                parseRemoteTimeOrNull(it.sentAt) ?: 0L
            }

        if (latest != null) {
            val latestTime =
                parseRemoteTimeOrNull(latest.sentAt)
                    ?: dao.getConversationByExtension(other)?.lastMessageAt
                    ?: System.currentTimeMillis()

            val isChatOpen =
                uiState.currentScreen == Screen.Chat &&
                        uiState.selectedConversation == other

            val unreadCount =
                if (isChatOpen) {
                    0
                } else {
                    remoteMessages.count { remote ->
                        remote.receiverExtension.trim() == me &&
                                remote.senderExtension.trim() == other &&
                                remote.status.lowercase() != "read"
                    }
                }

            dao.saveConversation(
                ConversationEntity(
                    extension = other,
                    lastMessage = visibleMessageBody(latest.body),
                    lastMessageAt = latestTime,
                    unreadCount = unreadCount
                )
            )
        }
    }

    private fun parseRemoteTimeOrNull(value: String?): Long? {
        val clean = value
            ?.trim()
            ?.removeSurrounding("\"")
            ?: return null

        if (clean.isBlank()) return null

        return runCatching {
            java.time.Instant.parse(clean).toEpochMilli()
        }.recoverCatching {
            java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli()
        }.recoverCatching {
            java.time.LocalDateTime.parse(clean)
                .toInstant(java.time.ZoneOffset.UTC)
                .toEpochMilli()
        }.getOrNull()
    }

    private fun ChatMessageEntity.toChatMessage(): ChatMessage {
        return ChatMessage(
            id = messageId,
            extension = conversationId,
            body = body,
            isMine = isMine,
            time = sentAt,
            status = runCatching {
                MessageStatus.valueOf(status)
            }.getOrDefault(MessageStatus.Sent),
            isDeleted = isDeleted,
            reaction = reaction,
            replyToId = replyToId,
            replyPreview = replyPreview
        )
    }

    private fun parseRemoteTime(value: String): Long {
        return runCatching {
            Instant.parse(value).toEpochMilli()
        }.getOrElse {
            System.currentTimeMillis()
        }
    }

    private fun startChatRefresh() {
        chatRefreshJob?.cancel()

        chatRefreshJob =
            lifecycleScope.launch {
                /*
                 * Push is the primary real-time path.
                 * This loop is only a safety net for delayed/missed pushes.
                 */
                while (
                    uiState.currentScreen ==
                    Screen.Chat &&
                    uiState.selectedConversation
                        .isNotBlank()
                ) {
                    delay(5_000)

                    safeRunSuspend(
                        "chat fallback refresh"
                    ) {
                        val conversationExtension =
                            normalizeChatExtension(
                                uiState
                                    .selectedConversation
                            )

                        if (
                            conversationExtension
                                .isBlank()
                        ) {
                            return@safeRunSuspend
                        }

                        /*
                         * Never refresh the recent window while an older-page
                         * prepend is in flight. This prevents two list mutations
                         * from competing for the LazyColumn anchor.
                         */
                        if (conversationOlderLoading) {
                            return@safeRunSuspend
                        }

                        syncConversationFromMiddleware(
                            conversationExtension
                        )

                        reloadSelectedConversationFromDb(
                            conversationExtension
                        )

                        markVisibleIncomingMessagesRead(
                            conversationExtension
                        )

                        /*
                         * Only rebuild the list from Room. A separate global
                         * middleware fetch is unnecessary here.
                         */
                        loadConversationsFromDatabase()
                    }
                }
            }
    }

    private fun stopChatRefresh() {
        chatRefreshJob?.cancel()
        chatRefreshJob = null
    }

    private suspend fun reloadSelectedConversationFromDb(
        conversationExtension: String
    ) {
        val cleanExtension =
            extractExtensionFromDisplay(conversationExtension)

        if (cleanExtension.isBlank()) return

        val rows =
            dao.getMessages(cleanExtension)

        val roomMessages =
            rows.map { it.toChatMessage() }
                .sortedBy { it.time }

        /*
         * Some Room queries/cache windows may contain only the recent portion
         * of a thread. Once the user has expanded older history, replacing the
         * visible list with that recent window causes the exact jump back to
         * the latest-message boundary.
         *
         * Merge instead. Existing older rows stay in memory while fresh rows
         * and status changes from Room are reconciled by message id.
         */
        selectedMessages =
            if (conversationHistoryExpanded) {
                (selectedMessages + roomMessages)
                    .associateBy { it.id }
                    .values
                    .sortedBy { it.time }
            } else {
                roomMessages
            }

        messages =
            (
                    messages.filter {
                        it.extension != cleanExtension
                    } + selectedMessages
                    )
                .distinctBy { it.id }
                .sortedBy { it.time }
    }

    private suspend fun markVisibleIncomingMessagesRead(
        conversationExtension: String
    ) {
        val me = uiState.extension.trim()
        val other = extractExtensionFromDisplay(conversationExtension)

        if (me.isBlank() || other.isBlank()) return

        val rows = dao.getMessages(other)

        rows.filter {
            !it.isMine &&
                    it.sender == other &&
                    it.status.lowercase() != "Read".lowercase()
        }.forEach { message ->
            try {
                ApiClient.api.markMessageRead(
                    MessageStatusActionRequest(
                        messageId = message.messageId,
                        actorExtension = me
                    )
                )

                dao.updateMessageStatus(
                    message.messageId,
                    MessageStatus.Read.name
                )

            } catch (ex: Exception) {
                ex.printStackTrace()
            }
        }
    }

}
