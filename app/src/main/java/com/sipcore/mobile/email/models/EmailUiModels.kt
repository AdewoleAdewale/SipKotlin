package com.sipcore.mobile

import androidx.compose.runtime.Immutable
import com.google.gson.annotations.SerializedName

@Immutable
data class EmailComposeAttachment(
    val uri: String,
    val fileName: String,
    val contentType: String = "",
    val sizeBytes: Long = 0
)


data class EmailComposeRequest(
    @SerializedName("mailAccountId")
    val accountId: Long,

    @SerializedName("extension")
    val extensionNumber: String,

    val to: List<String>,
    val cc: List<String> = emptyList(),
    val bcc: List<String> = emptyList(),
    val subject: String,
    val bodyHtml: String,
    val bodyText: String = "",
    val attachments: List<EmailComposeAttachment> = emptyList(),
    val priority: String = "Normal",
    val readReceipt: Boolean = false,
    val scheduleSend: Boolean = false
)

@Immutable
data class EmailThreadItemDto(
    val threadId: String,
    val subject: String,
    val senderSummary: String,
    val preview: String,
    val latestReceivedAtUtc: String? = null,
    val messageCount: Int = 1,
    val unreadCount: Int = 0,
    val hasAttachments: Boolean = false,
    val messages: List<MailMessageDto> = emptyList()
)


data class MailAccountDto(
    val id: Long = 0,
    val companyId: Int = 0,
    val extension: String = "",
    val provider: String = "",
    val emailAddress: String = "",
    val displayName: String = "",
    val isDefault: Boolean = false,
    val isConnected: Boolean = false,
    val lastSyncAt: String? = null
)

data class MailMessageDto(
    val id: Long = 0,
    val accountId: Long = 0,
    val providerThreadId: String = "",
    val mailAccountId: Long = 0,
    val threadId: String? = "",
    val subject: String? = "",
    val fromName: String? = "",
    val fromEmail: String? = "",
    val to: List<String> = emptyList(),
    val cc: List<String> = emptyList(),
    val snippet: String? = "",
    val bodyPreview: String? = "",
    val bodyText: String? = "",
    val bodyHtml: String? = "",
    val receivedAt: String? = null,
    val receivedAtUtc: String? = null,
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val hasAttachments: Boolean = false,
    val attachmentCount: Int = 0
)



data class SendMailRequest(
    val mailAccountId: Long,
    val extension: String,
    val to: List<String>,
    val cc: List<String> = emptyList(),
    val bcc: List<String> = emptyList(),
    val subject: String,
    val bodyHtml: String,
    val bodyText: String = ""
)

data class ConvertMailToTaskRequest(
    val companyId: Int,
    val actorExtension: String,
    val mailMessageId: Long,
    val assignedExtensions: List<String> = emptyList(),
    val priority: String = "Normal",
    val dueDate: String? = null
)


data class ConnectMailAccountRequest(
    val companyId: Int,
    val extension: String,
    val provider: String,
    val emailAddress: String,
    val displayName: String = "",
    val username: String = "",
    val password: String = "",
    val imapHost: String = "",
    val imapPort: Int = 993,
    val useImapSsl: Boolean = true,
    val smtpHost: String = "",
    val smtpPort: Int = 587,
    val useSmtpSsl: Boolean = true,
    val isDefault: Boolean = true
)

data class MailOAuthStartRequest(
    val companyId: Int,
    val extension: String,
    val provider: String
)

data class MailOAuthCallbackRequest(
    val companyId: Int,
    val extension: String,
    val provider: String,
    val code: String,
    val state: String = ""
)

data class MailOAuthStartResponse(
    val provider: String = "",
    val authorizationUrl: String = "",
    val message: String = ""
)

data class MailConnectionResultDto(
    val success: Boolean = false,
    val message: String = "",
    val account: MailAccountDto? = null
)

data class MailFolderDto(
    val id: Long = 0,
    val accountId: Long = 0,
    val name: String = "",
    val folderType: String = "",
    val unreadCount: Int = 0,
    val totalCount: Int = 0
)

data class MailMessageDetailDto(
    val id: Long = 0,
    val threadId: String = "",
    val providerThreadId: String = "",
    val mailAccountId: Long = 0,
    val subject: String = "",
    val fromEmail: String = "",
    val fromName: String = "",
    val snippet: String = "",
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val hasAttachments: Boolean = false,
    val receivedAtUtc: String? = null,
    val toJson: String = "[]",
    val ccJson: String = "[]",
    val bodyText: String = "",
    val bodyHtml: String = "",
    val attachments: List<MailAttachmentDto> = emptyList()
)

data class MailMessagePageDto(
    val messages: List<MailMessageDto> = emptyList(),
    val totalCount: Int = 0,
    val unreadCount: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 30,
    val hasMore: Boolean = false
)

data class MailAttachmentDto(
    val id: Long = 0,
    val fileName: String = "",
    val contentType: String = "",
    val sizeBytes: Long = 0,
    val storageUrl: String = ""
)

data class ReplyMailRequest(
    val accountId: Long,
    val originalMessageId: Long,
    val extension: String,
    val bodyHtml: String
)

data class ForwardMailRequest(
    val accountId: Long,
    val originalMessageId: Long,
    val extension: String,
    val to: List<String>,
    val cc: List<String> = emptyList(),
    val bcc: List<String> = emptyList(),
    val bodyHtml: String
)

data class SaveDraftRequest(
    val accountId: Long,
    val extension: String,
    val subject: String,
    val to: List<String>,
    val cc: List<String> = emptyList(),
    val bcc: List<String> = emptyList(),
    val bodyHtml: String,
    val attachments: List<String> = emptyList()
)

data class MoveMailRequest(
    val extension: String,
    val targetFolderId: Long
)

data class EmailAiAnalyzeRequest(
    val threadId: String,
    val messages: List<EmailAiMessageDto>
)

data class EmailAiMessageDto(
    val from: String,
    val email: String,
    val subject: String,
    val date: String,
    val body: String
)

data class EmailAiAnalyzeResponse(
    val summary: String = "",
    val actionItems: List<String> = emptyList(),
    val suggestedReply: String = "",
    val meetingDetected: Boolean = false,
    val meetingTitle: String = "",
    val meetingTime: String = ""
)


fun splitEmails(value: String): List<String> =
    value.split(",", ";", " ")
        .map { it.trim() }
        .filter { it.isNotBlank() && it.contains("@") }
        .distinctBy { it.lowercase() }

fun parseRecipientJsonOrCsv(value: String?): List<String> {
    if (value.isNullOrBlank()) return emptyList()
    val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    return emailRegex.findAll(value).map { it.value.trim() }.distinctBy { it.lowercase() }.toList()
}

fun buildReplyAllToList(sourceMail: MailMessageDetailDto?, myEmail: String): List<String> {
    if (sourceMail == null) return emptyList()
    val recipients = mutableListOf<String>()
    if (sourceMail.fromEmail.isNotBlank()) recipients.add(sourceMail.fromEmail)
    recipients.addAll(parseRecipientJsonOrCsv(sourceMail.toJson))
    return recipients.map { it.trim() }
        .filter { it.isNotBlank() && it.lowercase() != myEmail.lowercase() }
        .distinctBy { it.lowercase() }
}

fun buildReplyAllCcList(
    sourceMail: MailMessageDetailDto?,
    myEmail: String,
    alreadyInTo: List<String>
): List<String> {
    if (sourceMail == null) return emptyList()
    val toSet = alreadyInTo.map { it.lowercase() }.toSet()
    return parseRecipientJsonOrCsv(sourceMail.ccJson)
        .filter { it.lowercase() != myEmail.lowercase() }
        .filter { !toSet.contains(it.lowercase()) }
        .distinctBy { it.lowercase() }
}
