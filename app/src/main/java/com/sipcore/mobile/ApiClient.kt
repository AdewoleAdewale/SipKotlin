package com.sipcore.mobile

import com.google.gson.annotations.SerializedName

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query
import retrofit2.http.Path
import okhttp3.ConnectionSpec
import okhttp3.TlsVersion
import java.util.concurrent.TimeUnit
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.DELETE



object ApiClient {

    private const val BASE_URL = "https://softworks-us.org/"

    private val okHttpClient: OkHttpClient by lazy {

        val modernTls = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(
                TlsVersion.TLS_1_3,
                TlsVersion.TLS_1_2,
                TlsVersion.TLS_1_1,
                TlsVersion.TLS_1_0,
            )

            .build()

        OkHttpClient.Builder()
            .connectionSpecs(
                listOf(
                    modernTls,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }


    val api: SipCoreApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SipCoreApiService::class.java)
    }
}



// =============================================================
// OSOFTPAY CLIENT
// =============================================================
//
// SIPCore API calls continue to use ApiClient above.
// OSOFTPAY uses a different host, therefore it needs its own
// Retrofit instance. The mobile app only uses this client to
// generate the temporary payment account for PSTN wallet top-up.
// Payment confirmation and wallet credit remain server-side.
// =============================================================

object OsoftPayApiClient {

    private const val BASE_URL = "https://agency.osoftpay.net/"

    private val okHttpClient: OkHttpClient by lazy {

        val modernTls = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(
                TlsVersion.TLS_1_3,
                TlsVersion.TLS_1_2
            )
            .build()

        OkHttpClient.Builder()
            .connectionSpecs(
                listOf(
                    modernTls,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val api: OsoftPayApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OsoftPayApiService::class.java)
    }
}

interface OsoftPayApiService {

    @POST("api/ConnectSipcore")
    suspend fun createVirtualAccount(
        @Body request: OsoftPayPstnTopupRequest
    ): OsoftPayVirtualAccountResponse
}



interface SipCoreApiService {
    @POST("api/firebase/register-token")
    suspend fun registerFirebaseToken(
        @Body request: FirebaseTokenRequest
    )

    @Multipart
    @POST("api/media/upload-voice")
    suspend fun uploadVoiceNote(
        @Part file: MultipartBody.Part
    ): MediaUploadResponse

    @Multipart
    @POST("api/media/upload-attachment")
    suspend fun uploadAttachment(
        @Part file: MultipartBody.Part
    ): MediaUploadResponse

    @POST("api/chat/save")
    suspend fun saveChatMessage(
        @Body request: SaveChatMessageRequest
    )

    @GET("api/chat/conversation")
    suspend fun getConversation(
        @Query("userA") userA: String,
        @Query("userB") userB: String,
        @Query("recentDays") recentDays: Int = 3,
        @Query("take") take: Int = 100,
        @Query("beforeSentAt") beforeSentAt: String? = null,
        @Query("beforeMessageId") beforeMessageId: String? = null
    ): ChatMessagePageResponse

    @GET("api/chat/search")
    suspend fun searchChatMessages(
        @Query("extension") extension: String,
        @Query("query") query: String,
        @Query("otherExtension") otherExtension: String? = null,
        @Query("beforeSentAt") beforeSentAt: String? = null,
        @Query("beforeMessageId") beforeMessageId: String? = null,
        @Query("take") take: Int = 50
    ): ChatMessageSearchResponse

    @POST("api/chat/delete")
    suspend fun deleteMessage(
        @Body request: MessageActionRequest
    )

    @POST("api/chat/reaction")
    suspend fun reactToMessage(
        @Body request: ReactionRequest
    )

    @POST("api/chat/read")
    suspend fun markMessageRead(
        @Body request: MessageStatusActionRequest
    )

    @POST("api/chat/delivered")
    suspend fun markMessageDelivered(
        @Body request: MessageStatusActionRequest
    )

    @GET("api/extensions")
    suspend fun getExtensions(
        @Query("extension") extension: String
    ): List<ExtensionDto>

    @GET("api/extensions/resolve")
    suspend fun resolveExtension(
        @Query("requesterExtension")
        requesterExtension: String,

        @Query("targetExtension")
        targetExtension: String
    ): ResolveExtensionResponse

    @POST("api/extensions/presence")
    suspend fun updatePresence(
        @Body request: PresenceRequest
    )

    @POST("api/extensions/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): ChangePasswordResponse

    @GET("api/companies/{companyId}/worktasks/dashboard/{extension}")
    suspend fun getWorkDeskDashboard(
        @Path("companyId") companyId: Int,
        @Path("extension") extension: String
    ): WorkDeskDashboardDto

    @GET("api/companies/{companyId}/worktasks/my-tasks/{extension}")
    suspend fun getMyWorkTasks(
        @Path("companyId") companyId: Int,
        @Path("extension") extension: String
    ): List<WorkTaskDto>

    @GET("api/companies/{companyId}/worktasks/{taskId}")
    suspend fun getWorkTask(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Query("extension") extension: String
    ): WorkTaskDetailResponse

    @GET("api/companies/{companyId}/worktasks/{taskId}/discussion")
    suspend fun getWorkTaskDiscussion(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Query("extension") extension: String,
        @Query("beforeCreatedAt") beforeCreatedAt: String? = null,
        @Query("beforeCommentId") beforeCommentId: String? = null,
        @Query("take") take: Int = 50
    ): WorkTaskDiscussionPageResponse

    @GET("api/companies/{companyId}/worktasks/{taskId}/discussion/search")
    suspend fun searchWorkTaskDiscussion(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Query("extension") extension: String,
        @Query("query") query: String,
        @Query("beforeCreatedAt") beforeCreatedAt: String? = null,
        @Query("beforeCommentId") beforeCommentId: String? = null,
        @Query("take") take: Int = 50
    ): WorkTaskDiscussionSearchResponse

    @POST("api/companies/{companyId}/worktasks/{taskId}/comment")
    suspend fun addWorkTaskComment(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Body request: AddWorkTaskCommentRequest
    )

    @POST("api/companies/{companyId}/worktasks/{taskId}/status")
    suspend fun updateWorkTaskStatus(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Body request: UpdateWorkTaskStatusRequest
    )

    @POST("api/companies/{companyId}/worktasks/{taskId}/approval")
    suspend fun approveWorkTask(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Body request: ApproveTaskRequest
    )

    @POST("api/companies/{companyId}/worktasks/create")
    suspend fun createWorkTask(
        @Path("companyId") companyId: Int,
        @Body request: CreateWorkTaskRequest
    ): WorkTaskDto

    @POST("api/companies/{companyId}/worktasks/{taskId}/checklist/{checklistItemId}/complete")
    suspend fun completeChecklistItem(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Path("checklistItemId") checklistItemId: String,
        @Body request: CompleteChecklistItemRequest
    )

    @Multipart
    @POST("api/companies/{companyId}/worktasks/{taskId}/upload")
    suspend fun uploadWorkTaskAttachment(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Part file: MultipartBody.Part,
        @Part("uploadedByExtension") uploadedByExtension: okhttp3.RequestBody
    ): WorkTaskAttachmentUploadResponse

    @GET("api/companies/{companyId}/worktasks/templates")
    suspend fun getWorkTaskTemplates(
        @Path("companyId") companyId: Int
    ): List<WorkTaskTemplateDto>

    @GET("api/companies/{companyId}/worktasks/creators")
    suspend fun getWorkTaskCreators(
        @Path("companyId") companyId: Int
    ): List<WorkTaskCreatorDto>

    @GET("api/companies/{companyId}/worktasks/{taskId}/reports/ai-summary/pdf")
    suspend fun downloadSingleTaskReportPdf(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Query("extension") extension: String
    ): Response<ResponseBody>

    @POST("api/companies/{companyId}/worktasks/{taskId}/update")
    suspend fun updateWorkTask(
        @Path("companyId") companyId: Int,
        @Path("taskId") taskId: String,
        @Body request: UpdateWorkTaskRequest
    ): retrofit2.Response<UpdateWorkTaskResponse>

    // -------------------------------------------------------
// EMAIL FOUNDATION
// -------------------------------------------------------

    @GET("api/v1/email/accounts")
    suspend fun getMailAccounts(
        @Query("companyId") companyId: Int,
        @Query("extension") extension: String
    ): List<MailAccountDto>

    @GET("api/v1/email/accounts/{accountId}/folders")
    suspend fun getMailFolders(
        @Path("accountId") accountId: Long,
        @Query("extension") extension: String
    ): List<MailFolderDto>

    @GET("api/v1/email/accounts/{accountId}/messages")
    suspend fun getMailMessages(
        @Path("accountId") accountId: Long,
        @Query("extension") extension: String,
        @Query("folderId") folderId: Long? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("pageSize") pageSize: Int = 30
    ): MailMessagePageDto

    @GET("api/v1/email/messages/{messageId}")
    suspend fun getMailMessage(
        @Path("messageId") messageId: Long,
        @Query("extension") extension: String
    ): MailMessageDetailDto

    @POST("api/v1/email/oauth/start")
    suspend fun startMailOAuth(
        @Body request: MailOAuthStartRequest
    ): MailOAuthStartResponse

    @POST("api/v1/email/oauth/callback")
    suspend fun completeMailOAuth(
        @Body request: MailOAuthCallbackRequest
    ): MailAccountDto

    @POST("api/v1/email/connect/imap-smtp")
    suspend fun connectMailAccount(
        @Body request: ConnectMailAccountRequest
    ): MailAccountDto

//    @POST("api/v1/email/send")
//    suspend fun sendMail(
//        @Body request: SendMailRequest
//    )

    @POST("api/v1/email/send")
    suspend fun sendMail(
        @Body request: SendMailRequest
    ): ApiSuccessResponse

    @POST("api/v1/email/accounts/{accountId}/sync")
    suspend fun syncMailAccount(
        @Path("accountId") accountId: Long,
        @Query("extension") extension: String
    ): ApiSuccessResponse

    @POST("api/v1/email/messages/{messageId}/read")
    suspend fun markMailRead(
        @Path("messageId") messageId: Long,
        @Query("extension") extension: String,
        @Query("isRead") isRead: Boolean = true
    ): ApiSuccessResponse

    @POST("api/v1/email/messages/{messageId}/star")
    suspend fun starMail(
        @Path("messageId") messageId: Long,
        @Query("extension") extension: String,
        @Query("isStarred") isStarred: Boolean = true
    ): ApiSuccessResponse

    @POST("api/v1/email/create-task")
    suspend fun convertMailToTask(
        @Body request: ConvertMailToTaskRequest
    ): WorkTaskDto

    // -------------------------------------------------------
// THREADS
// -------------------------------------------------------

    @GET("api/v1/email/threads/{threadId}")
    suspend fun getMailThread(
        @Path("threadId") threadId: String,
        @Query("extension") extension: String
    ): List<MailMessageDetailDto>

// -------------------------------------------------------
// REPLY
// -------------------------------------------------------

    @POST("api/v1/email/reply")
    suspend fun replyMail(
        @Body request: ReplyMailRequest
    ): ApiSuccessResponse

// -------------------------------------------------------
// REPLY ALL
// -------------------------------------------------------

    @POST("api/v1/email/replyall")
    suspend fun replyAllMail(
        @Body request: ReplyMailRequest
    ): ApiSuccessResponse

// -------------------------------------------------------
// FORWARD
// -------------------------------------------------------

    @POST("api/v1/email/forward")
    suspend fun forwardMail(
        @Body request: ForwardMailRequest
    ): ApiSuccessResponse

// -------------------------------------------------------
// SAVE DRAFT
// -------------------------------------------------------

    @POST("api/v1/email/draft")
    suspend fun saveMailDraft(
        @Body request: SaveDraftRequest
    ): MailMessageDetailDto

// -------------------------------------------------------
// DELETE
// -------------------------------------------------------

    @DELETE("api/v1/email/messages/{messageId}")
    suspend fun deleteMail(
        @Path("messageId") messageId: Long,
        @Query("extension") extension: String
    ): ApiSuccessResponse

// -------------------------------------------------------
// MOVE
// -------------------------------------------------------

    @POST("api/v1/email/messages/{messageId}/move")
    suspend fun moveMail(
        @Path("messageId") messageId: Long,
        @Body request: MoveMailRequest
    ): ApiSuccessResponse

// -------------------------------------------------------
// COPY
// -------------------------------------------------------

    @POST("api/v1/email/messages/{messageId}/copy")
    suspend fun copyMail(
        @Path("messageId") messageId: Long,
        @Body request: MoveMailRequest
    ): ApiSuccessResponse

// -------------------------------------------------------
// DOWNLOAD ATTACHMENT
// -------------------------------------------------------

    @GET("api/v1/email/attachments/{attachmentId}")
    suspend fun downloadMailAttachment(
        @Path("attachmentId") attachmentId: Long,
        @Query("extension") extension: String
    ): Response<ResponseBody>

    @POST("api/v1/email/ai/analyze-thread")
    suspend fun analyzeEmailThread(
        @Body request: EmailAiAnalyzeRequest
    ): EmailAiAnalyzeResponse

    //Mettings Endpoint

    @POST("api/companies/{companyId}/meetings/create")
    suspend fun createMeeting(
        @Path("companyId") companyId: Int,
        @Body request: CreateMeetingRequest
    ): CreateMeetingResponse

    @GET("api/companies/{companyId}/meetings")
    suspend fun getMeetings(
        @Path("companyId") companyId: Int,
        @Query("extension") extension: String
    ): MeetingListResponse

    @GET("api/companies/{companyId}/meetings/{meetingId}")
    suspend fun getMeeting(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Query("extension") extension: String
    ): MeetingSingleResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/start")
    suspend fun startMeeting(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingActionRequest
    ): MeetingControlResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/end")
    suspend fun endMeeting(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingActionRequest
    ): MeetingControlResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/lock")
    suspend fun lockMeeting(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingActionRequest
    ): MeetingControlResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/unlock")
    suspend fun unlockMeeting(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingActionRequest
    ): MeetingControlResponse

    @GET("api/companies/{companyId}/meetings/{meetingId}/live")
    suspend fun getLiveMeetingMembers(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Query("extension") extension: String
    ): MeetingLiveResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/mute")
    suspend fun muteMeetingMember(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingMemberActionRequest
    ): SimpleSuccessResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/unmute")
    suspend fun unmuteMeetingMember(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingMemberActionRequest
    ): SimpleSuccessResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/kick")
    suspend fun kickMeetingMember(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingMemberActionRequest
    ): SimpleSuccessResponse

    @GET("api/chat/all")
    suspend fun getAllMessagesForExtension(
        @Query("extension")
        extension: String,

        @Query("after")
        after: String? = null,

        @Query("take")
        take: Int = 500
    ): List<RemoteChatMessage>

    @GET(
        "api/companies/{companyId}/meetings/" +
                "{meetingId}/participants"
    )
    suspend fun getMeetingParticipants(
        @Path("companyId")
        companyId: Int,

        @Path("meetingId")
        meetingId: String,

        @Query("extension")
        extension: String
    ): MeetingParticipantsResponse

    @GET(
        "api/companies/{companyId}/meetings/" +
                "{meetingId}/live"
    )
    suspend fun getLiveMeetingParticipants(
        @Path("companyId")
        companyId: Int,

        @Path("meetingId")
        meetingId: String,

        @Query("extension")
        extension: String
    ): MeetingLiveResponse

    @POST(
        "api/companies/{companyId}/meetings/" +
                "{meetingId}/participants/joined"
    )
    suspend fun markMeetingParticipantJoined(
        @Path("companyId")
        companyId: Int,

        @Path("meetingId")
        meetingId: String,

        @Body
        request: MeetingParticipantPresenceRequest
    ): MeetingParticipantPresenceResponse

    @POST(
        "api/companies/{companyId}/meetings/" +
                "{meetingId}/participants/left"
    )
    suspend fun markMeetingParticipantLeft(
        @Path("companyId")
        companyId: Int,

        @Path("meetingId")
        meetingId: String,

        @Body
        request: MeetingParticipantPresenceRequest
    ): MeetingParticipantPresenceResponse

    @POST("api/companies/{companyId}/meetings/{meetingId}/media-token")
    suspend fun getMeetingMediaToken(
        @Path("companyId") companyId: Int,
        @Path("meetingId") meetingId: String,
        @Body request: MeetingMediaTokenRequest
    ): MeetingMediaTokenResponse

    @GET("api/pstn/app-wallet")
    suspend fun getPstnWallet(
        @Query("companyId") companyId: Int,
        @Query("extension") extension: String
    ): PstnWalletResponse
}

data class ApiSuccessResponse(
    val success: Boolean = false
)

data class SimpleSuccessResponse(
    val success: Boolean = false,
    val message: String? = null
)

data class UpdateWorkTaskChecklistItemRequest(
    val checklistItemId: String? = null,
    val title: String,
    val description: String? = null,
    val sortOrder: Int = 0
)

data class MeetingParticipantPresenceRequest(
    val participantCompanyId: Int,
    val extensionNumber: String
)

data class MeetingParticipantPresenceResponse(
    val success: Boolean = false,
    val message: String = "",
    val meetingId: String = "",
    val companyId: Int = 0,
    val extensionNumber: String = "",
    val joinedAt: String? = null,
    val leftAt: String? = null,
    val isLive: Boolean = false
)

data class MeetingParticipantDto(
    val participantId: Long = 0L,
    val memberId: String = "",
    val meetingId: String = "",
    val companyId: Int = 0,
    val extensionNumber: String = "",
    val displayName: String = "",
    val role: String = "Participant",
    val isInvited: Boolean = false,
    val isMuted: Boolean = false,
    val isKicked: Boolean = false,
    val joinedAt: String? = null,
    val leftAt: String? = null,
    val isLive: Boolean = false
)

data class MeetingParticipantsResponse(
    val success: Boolean = false,
    val meetingId: String = "",
    val title: String = "",
    val conferenceNumber: String = "",
    val participantCount: Int = 0,
    val participants: List<MeetingParticipantDto> = emptyList()
)

data class MeetingLiveMemberDto(
    val memberId: String = "",
    val participantId: Long = 0L,
    val companyId: Int = 0,
    val extensionNumber: String = "",
    val displayName: String = "",
    val role: String = "Participant",
    val isInvited: Boolean = false,
    val isMuted: Boolean = false,
    val isKicked: Boolean = false,
    val joinedAt: String? = null,
    val leftAt: String? = null,
    val isLive: Boolean = false
)

data class MeetingLiveResponse(
    val success: Boolean = false,
    val meetingId: String = "",
    val title: String = "",
    val conferenceNumber: String = "",
    val memberCount: Int = 0,
    val liveMembers: List<MeetingLiveMemberDto> = emptyList()
)

data class UpdateWorkTaskRequest(
    val actorExtension: String,
    val title: String,
    val description: String,
    val priority: String,
    val dueDate: String?,
    val requiresApproval: Boolean,
    val assignedExtensions: List<String>,
    val teamLeadExtension: String,
    val watcherExtensions: List<String> = emptyList(),
    val checklistItems: List<UpdateWorkTaskChecklistItemRequest> = emptyList()
)

data class UpdateWorkTaskResponse(
    val success: Boolean = false,
    val message: String = "",
    val companyId: String? = null,
    val taskId: String = "",
    val title: String = "",
    val description: String? = "",
    val priority: String = "Normal",
    val status: String = "Pending",
    val dueDate: String? = null,
    val requiresApproval: Boolean = false,
    val approvalStatus: String = "NotRequired",
    val updatedAt: String? = null,
    val teamLeadExtension: String = "",
    val assignedExtensions: List<String> = emptyList(),
    val watcherExtensions: List<String> = emptyList(),
    val checklistCount: Int = 0,
    val addedAssignees: List<String> = emptyList(),
    val removedAssignees: List<String> = emptyList(),
    val addedWatchers: List<String> = emptyList(),
    val removedWatchers: List<String> = emptyList(),
    val pushed: Int = 0
)

data class ChangePasswordRequest(
    val extension: String,
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
)

data class ChangePasswordResponse(
    val success: Boolean,
    val message: String
)
data class PresenceRequest(
    val extension: String
)

data class ResolveExtensionResponse(
    val success: Boolean = false,
    val exists: Boolean = false,
    val extension: String = "",
    val number: String = "",
    val name: String = "",
    val companyId: Int = 0,
    val companyName: String = "",
    val status: String = "",
    val isSameCompany: Boolean = false,
    val isFederated: Boolean = false,
    val relationshipStatus: String = "",
    val canCall: Boolean = false,
    val canMessage: Boolean = false,
    val canViewPresence: Boolean = false,
    val canUseWorkDesk: Boolean = false,
    val isOnline: Boolean = false,
    val lastSeenUtc: String? = null,
    val message: String = ""
)

data class FirebaseTokenRequest(
    val extension: String,
    val token: String,
    val tokenType: String,
    val platform: String
)

data class MediaUploadResponse(
    val success: Boolean,
    val url: String,
    val fileName: String,
    val mimeType: String? = null,
    val duration: Int? = null
)

data class SaveChatMessageRequest(
    val messageId: String,
    val conversationId: String,
    val senderExtension: String,
    val receiverExtension: String,
    val body: String,
    val status: String? = "Sent",
    val isDeleted: Boolean = false,
    val reaction: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null
)

data class RemoteChatMessage(
    val id: Long? = null,
    val messageId: String = "",
    val conversationId: String = "",
    val senderExtension: String = "",
    val receiverExtension: String = "",
    val body: String = "",
    val status: String = "",
    val isDeleted: Boolean = false,
    val reaction: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    @SerializedName(
        value = "sentAtUtc",
        alternate = ["sentAt"]
    )
    val sentAt: String = ""
)


data class ChatMessagePageResponse(
    val success: Boolean = false,
    val message: String = "",
    val conversationId: String = "",
    val userA: String = "",
    val userB: String = "",
    val items: List<RemoteChatMessage> = emptyList(),
    val hasMoreOlder: Boolean = false,
    val oldestSentAtUtc: String? = null,
    val oldestMessageId: String = "",
    val returned: Int = 0
)

data class ChatMessageSearchResultDto(
    val message: RemoteChatMessage = RemoteChatMessage(),
    val otherExtension: String = "",
    val isMine: Boolean = false
)

data class ChatMessageSearchResponse(
    val success: Boolean = false,
    val message: String = "",
    val query: String = "",
    val extension: String = "",
    val otherExtension: String = "",
    val items: List<ChatMessageSearchResultDto> = emptyList(),
    val hasMore: Boolean = false,
    val nextBeforeSentAtUtc: String? = null,
    val nextBeforeMessageId: String = "",
    val returned: Int = 0
)

data class MessageActionRequest(
    val messageId: String
)

data class MessageStatusActionRequest(
    val messageId: String,
    val actorExtension: String
)

data class ReactionRequest(
    val messageId: String,
    val reaction: String
)

data class WorkDeskDashboardDto(
    val total: Int = 0,
    val pending: Int = 0,
    val inProgress: Int = 0,
    val onHold: Int = 0,
    val completed: Int = 0,
    val cancelled: Int = 0,
    val overdue: Int = 0,
    val pendingApproval: Int = 0
)

data class WorkTaskDto(
    val companyId: Int = 0,
    val taskId: String = "",
    val title: String = "",
    val description: String? = "",
    val createdByExtension: String = "",
    val priority: String = "Normal",
    val status: String = "Pending",
    val dueDate: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val completedAt: String? = null,
    val requiresApproval: Boolean = false,
    val approvalStatus: String = "NotRequired",
    val teamLeadExtension: String = "",
    val reportDownloaded: Boolean = false,
    val reportDownloadedAt: String? = null,
    val reportDownloadedByExtension: String? = null
)

data class WorkTaskAssigneeDto(
    val extensionNumber: String = "",
    val status: String = "",
    val canComment: Boolean = true,
    val canUploadFiles: Boolean = true,
    val canUpdateStatus: Boolean = true,
    val canEditTask: Boolean = false,
    val canAssignUsers: Boolean = false,
    val canCloseTask: Boolean = false
)

data class WorkTaskCommentDto(
    val commentId: String,
    val taskId: String,
    val extensionNumber: String,
    val body: String,
    val createdAt: String,
    val parentCommentId: String? = null,
    val replies: List<WorkTaskCommentDto> = emptyList()
)


data class WorkTaskDiscussionPageResponse(
    val success: Boolean = false,
    val message: String = "",
    val companyId: String = "",
    val taskId: String = "",
    val items: List<WorkTaskCommentDto> = emptyList(),
    val hasMoreOlder: Boolean = false,
    val oldestCreatedAtUtc: String? = null,
    val oldestCommentId: String = "",
    val returned: Int = 0
)

data class WorkTaskDiscussionSearchResultDto(
    val comment: WorkTaskCommentDto,
    val isReply: Boolean = false,
    val parentCommentId: String = ""
)

data class WorkTaskDiscussionSearchResponse(
    val success: Boolean = false,
    val message: String = "",
    val companyId: String = "",
    val taskId: String = "",
    val query: String = "",
    val items: List<WorkTaskDiscussionSearchResultDto> = emptyList(),
    val hasMore: Boolean = false,
    val nextBeforeCreatedAtUtc: String? = null,
    val nextBeforeCommentId: String = "",
    val returned: Int = 0
)


data class WorkTaskActivityDto(
    val actorExtension: String = "",
    val activityType: String = "",
    val activityText: String = "",
    val createdAt: String = ""
)

data class WorkTaskChecklistItemDto(
    val checklistItemId: String = "",
    val title: String = "",
    val description: String = "",
    val isCompleted: Boolean = false,
    val completedByExtension: String = "",
    val completedAt: String? = null,
    val sortOrder: Int = 0
)

data class WorkTaskAttachmentDto(
    val attachmentId: String = "",
    val fileName: String = "",
    val fileType: String = "",
    val fileUrl: String = "",
    val fileSize: Long = 0,
    val uploadedByExtension: String = "",
    val uploadedAt: String = ""
)

data class WorkTaskWatcherDto(
    val extensionNumber: String = "",
    val addedByExtension: String = "",
    val addedAt: String = "",
    val isActive: Boolean = true
)

data class WorkTaskDetailResponse(
    val task: WorkTaskDto,
    val assignees: List<WorkTaskAssigneeDto> = emptyList(),
    val comments: List<WorkTaskCommentDto> = emptyList(),
    val activities: List<WorkTaskActivityDto> = emptyList(),
    val checklist: List<WorkTaskChecklistItemDto> = emptyList(),
    val attachments: List<WorkTaskAttachmentDto> = emptyList(),
    val watchers: List<WorkTaskWatcherDto> = emptyList()
)

data class AddWorkTaskCommentRequest(
    val extensionNumber: String,
    val body: String,
    val parentCommentId: String? = null
)

data class UpdateWorkTaskStatusRequest(
    val extensionNumber: String,
    val status: String
)

data class ApproveTaskRequest(
    val actorExtension: String,
    val approved: Boolean,
    val note: String = ""
)

data class CreateWorkTaskRequest(
    val title: String,
    val description: String,
    val createdByExtension: String,
    val assignedExtensions: List<String>,
    val teamLeadExtension: String,
    val watcherExtensions: List<String> = emptyList(),
    val priority: String = "Normal",
    val dueDate: String? = null,
    val requiresApproval: Boolean = false,
    val checklistItems: List<CreateWorkTaskChecklistItemRequest> = emptyList()
)

data class CompleteChecklistItemRequest(
    val actorExtension: String,
    val isCompleted: Boolean
)

data class WorkTaskAttachmentUploadResponse(
    val success: Boolean = false,
    val attachment: WorkTaskAttachmentDto,
    val pushed: Int = 0
)

data class WorkTaskTemplateDto(
    val companyId: Int = 0,
    val templateId: String = "",
    val name: String = "",
    val description: String = "",
    val defaultPriority: String = "Normal",
    val defaultDueInHours: Int = 24
)

data class CreateWorkTaskChecklistItemRequest(
    val title: String,
    val description: String? = null
)

data class WorkTaskCreatorDto(
    val id: String = "",
    val companyId: String = "",
    val extensionNumber: String = "",
    val role: String = "",
    val canCreateTasks: Boolean = false,
    val canApproveOwnCreatedTasks: Boolean = false,
    val isActive: Boolean = false,
    val addedByExtension: String = "",
    val createdAt: String = ""
)


data class MeetingExternalParticipantRequest(
    @SerializedName(value = "name", alternate = ["Name"])
    val name: String = "",

    @SerializedName(value = "email", alternate = ["Email"])
    val email: String = ""
)

data class CreateMeetingRequest(
    @SerializedName(value = "title", alternate = ["Title"])
    val title: String,

    @SerializedName(value = "description", alternate = ["Description"])
    val description: String = "",

    @SerializedName(
        value = "createdByExtension",
        alternate = ["hostExtension", "host_extension", "CreatedByExtension"]
    )
    val createdByExtension: String,

    @SerializedName(
        value = "participantExtensions",
        alternate = ["participants", "invitedExtensions", "ParticipantExtensions"]
    )
    val participantExtensions: List<String> = emptyList(),

    /*
     * Optional guests who do not have SIPCore extensions.
     * The middleware validates the name/email and uses the public meeting link
     * for their invitation/reminder emails.
     */
    @SerializedName(
        value = "externalParticipants",
        alternate = ["ExternalParticipants"]
    )
    val externalParticipants: List<MeetingExternalParticipantRequest> = emptyList(),

    @SerializedName(value = "startDateTime", alternate = ["StartDateTime", "startedAt"])
    val startDateTime: String? = null,

    @SerializedName(value = "endDateTime", alternate = ["EndDateTime", "endedAt"])
    val endDateTime: String? = null,

    @SerializedName(value = "isInstant", alternate = ["IsInstant", "instant"])
    val isInstant: Boolean = true,

    @SerializedName(value = "isRecorded", alternate = ["IsRecorded", "recorded"])
    val isRecorded: Boolean = false,

    @SerializedName(value = "autoDeleteAfterEnd", alternate = ["AutoDeleteAfterEnd"])
    val autoDeleteAfterEnd: Boolean = true,

    @SerializedName(value = "maxMembers", alternate = ["MaxMembers", "limit"])
    val maxMembers: Int = 0,

    @SerializedName(value = "allowGuestJoin", alternate = ["AllowGuestJoin"])
    val allowGuestJoin: Boolean = true,

    @SerializedName(value = "requireGuestApproval", alternate = ["RequireGuestApproval"])
    val requireGuestApproval: Boolean = false,

    @SerializedName(value = "enableAiNotetaker", alternate = ["EnableAiNotetaker"])
    val enableAiNotetaker: Boolean = false,

    @SerializedName(value = "companyId", alternate = ["CompanyId"])
    val companyId: Int? = null
)

data class MeetingActionRequest(
    val actorExtension: String
)

data class MeetingMemberActionRequest(
    val actorExtension: String,
    val memberId: String
)

data class SipCoreMeetingDto(
    @SerializedName(
        value = "meetingId",
        alternate = ["MeetingId", "meetingID", "MeetingID", "id", "Id"]
    )
    val meetingId: String = "",

    @SerializedName(value = "publicMeetingCode", alternate = ["PublicMeetingCode"])
    val publicMeetingCode: String = "",

    /*
     * Get/start/create endpoints may return JoinUrl outside the meeting object.
     * MeetingsPage copies that value here. When it is absent the app can build
     * the public URL from publicMeetingCode.
     */
    @SerializedName(value = "joinUrl", alternate = ["JoinUrl"])
    val joinUrl: String = "",

    @SerializedName(value = "companyId", alternate = ["CompanyId"])
    val companyId: Int = 0,

    @SerializedName(value = "companyName", alternate = ["CompanyName"])
    val companyName: String = "",

    @SerializedName(value = "title", alternate = ["Title"])
    val title: String = "",

    @SerializedName(value = "description", alternate = ["Description"])
    val description: String = "",

    @SerializedName(
        value = "conferenceNumber",
        alternate = ["ConferenceNumber", "conference", "Conference"]
    )
    val conferenceNumber: String = "",

    @SerializedName(value = "moderatorPin", alternate = ["ModeratorPin"])
    val moderatorPin: String = "",

    @SerializedName(value = "participantPin", alternate = ["ParticipantPin"])
    val participantPin: String = "",

    @SerializedName(
        value = "createdByExtension",
        alternate = ["CreatedByExtension", "hostExtension", "HostExtension"]
    )
    val createdByExtension: String = "",

    @SerializedName(value = "status", alternate = ["Status"])
    val status: String = "",

    @SerializedName(value = "isInstant", alternate = ["IsInstant"])
    val isInstant: Boolean = true,

    @SerializedName(value = "isLocked", alternate = ["IsLocked"])
    val isLocked: Boolean = false,

    @SerializedName(value = "isRecorded", alternate = ["IsRecorded"])
    val isRecorded: Boolean = false,

    @SerializedName(value = "allowGuestJoin", alternate = ["AllowGuestJoin"])
    val allowGuestJoin: Boolean = true,

    @SerializedName(value = "requireGuestApproval", alternate = ["RequireGuestApproval"])
    val requireGuestApproval: Boolean = false,

    @SerializedName(value = "enableAiNotetaker", alternate = ["EnableAiNotetaker"])
    val enableAiNotetaker: Boolean = false,

    @SerializedName(value = "aiNotetakerStatus", alternate = ["AiNotetakerStatus"])
    val aiNotetakerStatus: String = "",

    @SerializedName(value = "hasAiReport", alternate = ["HasAiReport"])
    val hasAiReport: Boolean = false,

    @SerializedName(
        value = "startDateTime",
        alternate = ["StartDateTime", "startedAt", "StartedAt"]
    )
    val startDateTime: String? = null,

    @SerializedName(
        value = "endDateTime",
        alternate = ["EndDateTime", "endedAt", "EndedAt"]
    )
    val endDateTime: String? = null,

    @SerializedName(
        value = "createdAt",
        alternate = ["CreatedAt", "createdAtUtc", "CreatedAtUtc"]
    )
    val createdAt: String = ""
)

data class CreateMeetingResponse(
    val success: Boolean = false,

    @SerializedName(
        value = "meetingId",
        alternate = ["MeetingId", "meetingID", "MeetingID", "id", "Id"]
    )
    val meetingId: String = "",

    val publicMeetingCode: String = "",
    val title: String = "",
    val description: String = "",
    val companyId: Int = 0,
    val companyName: String = "",
    val conferenceNumber: String = "",
    val moderatorPin: String = "",
    val participantPin: String = "",
    val status: String = "",
    val isInstant: Boolean = true,
    val isRecorded: Boolean = false,
    val enableAiNotetaker: Boolean = false,
    val aiNotetakerStatus: String = "",
    val hasAiReport: Boolean = false,
    val startDateTime: String? = null,
    val endDateTime: String? = null,
    val allowGuestJoin: Boolean = true,
    val requireGuestApproval: Boolean = false,

    @SerializedName(value = "joinUrl", alternate = ["JoinUrl"])
    val joinUrl: String = "",

    @SerializedName(value = "joinInstruction", alternate = ["JoinInstruction"])
    val joinInstruction: String = "",

    val message: String? = null
)

data class MeetingListResponse(
    val success: Boolean = false,

    @SerializedName(
        value = "meetings",
        alternate = ["Meetings", "items", "Items"]
    )
    val meetings: List<SipCoreMeetingDto> = emptyList(),

    val message: String? = null
)

data class MeetingSingleResponse(
    val success: Boolean = false,

    @SerializedName(
        value = "meeting",
        alternate = ["Meeting", "data", "Data"]
    )
    val meeting: SipCoreMeetingDto? = null,

    @SerializedName(value = "joinUrl", alternate = ["JoinUrl"])
    val joinUrl: String = "",

    val message: String? = null
)

data class MeetingControlResponse(
    val success: Boolean = false,
    val meeting: SipCoreMeetingDto? = null,

    @SerializedName(value = "joinUrl", alternate = ["JoinUrl"])
    val joinUrl: String = "",

    val message: String? = null
)

data class MeetingMediaTokenRequest(
    val actorExtension: String
)

data class MeetingMediaTokenResponse(
    val success: Boolean = false,
    val message: String? = null,
    val serverUrl: String = "",
    val token: String = "",
    val participantIdentity: String = "",
    val participantName: String = "",
    val canPublish: Boolean = false,
    val canPublishScreenShare: Boolean = false,
    val canSubscribe: Boolean = true,
    val roomName: String = "",
    val expiresAtUtc: String? = null
)

data class PstnWalletResponse(
    val success: Boolean = false,
    val wallet: PstnWalletDto? = null,
    val did: PstnDidDto? = null,
    val estimatedOutboundMinutes: Double = 0.0,
    val estimatedInboundMinutes: Double = 0.0
)

data class PstnWalletDto(
    val currency: String = "NGN",
    val balance: Double = 0.0,
    val availableBalance: Double = 0.0,
    val isActive: Boolean = false
)

data class PstnDidDto(
    val number: String = "",
    val status: String = "",
    val outboundRatePerMinute: Double = 0.0,
    val inboundRatePerMinute: Double = 0.0,
    val allowOutbound: Boolean = false,
    val allowInbound: Boolean = false
)

// =============================================================
// OSOFTPAY / PSTN WALLET TOP-UP MODELS
// =============================================================
// These fields mirror SIPCore.DidPortal.Models.OsoftPayRequest and
// OsoftPayVirtualAccountResponse.
//
// IMPORTANT:
// - purpose must be PstnWalletTopUp for wallet funding.
// - the app only generates/displays the payment account.
// - OSOFTPAY sends the successful-payment notification to SIPCore.
// - the app never credits the wallet directly.
// =============================================================

data class OsoftPayPstnTopupRequest(
    val purpose: String = "PstnWalletTopUp",
    val companyId: Int,
    val userId: Int? = null,
    val planId: Int? = null,
    val extensionId: Int? = null,
    val extension: String,
    val didNumber: String = "",
    val amount: Double,
    val companyName: String,
    val companyEmail: String,
    val callbackUrl: String = ""
)

data class OsoftPayVirtualAccountResponse(
    val success: Boolean = false,
    val status: String = "",
    val message: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val bankName: String = "",
    val amount: Double = 0.0,
    val paymentReference: String = "",
    val paymentPurpose: String = "",
    val expiry: String = ""
) {
    val isSuccessful: Boolean
        get() =
            success ||
                    status.equals(
                        "00",
                        ignoreCase = true
                    )
}
