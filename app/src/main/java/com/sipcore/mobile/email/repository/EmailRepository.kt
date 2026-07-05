package com.sipcore.mobile

class EmailRepository(
    private val api: SipCoreApiService
) {
    suspend fun accounts(companyId: Int, extension: String): List<MailAccountDto> =
        api.getMailAccounts(companyId, extension)

    suspend fun folders(accountId: Long, extension: String): List<MailFolderDto> =
        api.getMailFolders(accountId, extension)

    suspend fun messages(
        accountId: Long,
        extension: String,
        folderId: Long? = null,
        search: String? = null,
        page: Int = 1,
        pageSize: Int = 30
    ): MailMessagePageDto = api.getMailMessages(accountId, extension, folderId, search, page, pageSize)

    suspend fun message(messageId: Long, extension: String): MailMessageDetailDto =
        api.getMailMessage(messageId, extension)

    suspend fun markRead(messageId: Long, extension: String, isRead: Boolean = true): ApiSuccessResponse =
        api.markMailRead(messageId, extension, isRead)

    suspend fun star(messageId: Long, extension: String, isStarred: Boolean = true): ApiSuccessResponse =
        api.starMail(messageId, extension, isStarred)

    suspend fun sync(accountId: Long, extension: String): ApiSuccessResponse =
        api.syncMailAccount(accountId, extension)

    suspend fun send(request: SendMailRequest) = api.sendMail(request)

    suspend fun convertToTask(request: ConvertMailToTaskRequest): WorkTaskDto =
        api.convertMailToTask(request)
}
