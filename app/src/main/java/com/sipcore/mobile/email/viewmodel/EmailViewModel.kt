package com.sipcore.mobile

import androidx.compose.runtime.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class EmailViewModel(
    private val repository: EmailRepository,
    private val scope: CoroutineScope
) {
    var accounts by mutableStateOf<List<MailAccountDto>>(emptyList())
        private set
    var activeAccount by mutableStateOf<MailAccountDto?>(null)
        private set
    var folders by mutableStateOf<List<MailFolderDto>>(emptyList())
        private set
    var selectedFolderId by mutableStateOf<Long?>(null)
        private set
    var messages by mutableStateOf<List<MailMessageDto>>(emptyList())
        private set
    var selectedMessage by mutableStateOf<MailMessageDetailDto?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
        private set

    fun load(companyId: Int, extension: String) {
        scope.launch {
            loading = true
            error = ""
            runCatching {
                accounts = repository.accounts(companyId, extension)
                activeAccount = accounts.firstOrNull { it.isDefault } ?: accounts.firstOrNull()
                activeAccount?.id?.let { accountId ->
                    folders = repository.folders(accountId, extension)
                    selectedFolderId = folders.firstOrNull { it.name.equals("Inbox", true) }?.id ?: folders.firstOrNull()?.id
                    messages = repository.messages(accountId, extension, selectedFolderId).messages
                }
            }.onFailure { error = it.message ?: "Unable to load email." }
            loading = false
        }
    }

    fun selectFolder(folder: MailFolderDto, extension: String) {
        scope.launch {
            loading = true
            selectedFolderId = folder.id
            runCatching {
                activeAccount?.id?.let { messages = repository.messages(it, extension, folder.id).messages }
            }.onFailure { error = it.message ?: "Unable to load folder." }
            loading = false
        }
    }

    fun refresh(extension: String) {
        scope.launch {
            loading = true
            runCatching {
                activeAccount?.id?.let { accountId ->
                    repository.sync(accountId, extension)
                    folders = repository.folders(accountId, extension)
                    messages = repository.messages(accountId, extension, selectedFolderId).messages
                }
            }.onFailure { error = it.message ?: "Unable to refresh email." }
            loading = false
        }
    }

    fun openMessage(mail: MailMessageDto, extension: String, onOpened: () -> Unit) {
        scope.launch {
            loading = true
            runCatching {
                repository.markRead(mail.id, extension, true)
                selectedMessage = repository.message(mail.id, extension)
                messages = messages.map { if (it.id == mail.id) it.copy(isRead = true) else it }
                onOpened()
            }.onFailure { error = it.message ?: "Unable to open email." }
            loading = false
        }
    }
}
