package com.sipcore.mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun WorkDeskTaskDiscussionView(
    task: WorkTaskDto,
    comments: List<WorkTaskCommentDto>,
    attachments: List<WorkTaskAttachmentDto>,
    assignees: List<WorkTaskAssigneeDto>,
    contacts: List<ContactUi>,
    extensionNumber: String,
    loading: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onSendComment: (WorkTaskDto, String) -> Unit,
    onSendReply: (WorkTaskDto, WorkTaskCommentDto, String) -> Unit,
    onUploadAttachment: (WorkTaskDto) -> Unit,
    onOpenAttachment: (String) -> Unit,
    onRefresh: (WorkTaskDto) -> Unit
) {
    var message by remember {
        mutableStateOf(TextFieldValue(""))
    }
    var replyingTo by remember { mutableStateOf<WorkTaskCommentDto?>(null) }
    var selectedComment by remember { mutableStateOf<WorkTaskCommentDto?>(null) }
    var selectedCommentCanReply by remember { mutableStateOf(false) }
    var showCommentMenu by remember { mutableStateOf(false) }
    var selectedAttachment by remember { mutableStateOf<WorkTaskAttachmentDto?>(null) }
    var showAttachmentMenu by remember { mutableStateOf(false) }

    var discussionComments by remember(task.taskId) {
        mutableStateOf(comments)
    }

    var discussionInitialLoading by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionOlderLoading by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionHasMoreOlder by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionOldestCreatedAtUtc by remember(task.taskId) {
        mutableStateOf<String?>(null)
    }

    var discussionOldestCommentId by remember(task.taskId) {
        mutableStateOf("")
    }

    var discussionError by remember(task.taskId) {
        mutableStateOf("")
    }

    var showDiscussionSearch by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionSearchQuery by remember(task.taskId) {
        mutableStateOf("")
    }

    var discussionSearchLoading by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionSearchError by remember(task.taskId) {
        mutableStateOf("")
    }

    var discussionSearchResults by remember(task.taskId) {
        mutableStateOf<List<WorkTaskDiscussionSearchResultDto>>(
            emptyList()
        )
    }

    var discussionSearchHasMore by remember(task.taskId) {
        mutableStateOf(false)
    }

    var discussionSearchNextCreatedAtUtc by remember(task.taskId) {
        mutableStateOf<String?>(null)
    }

    var discussionSearchNextCommentId by remember(task.taskId) {
        mutableStateOf("")
    }

    val appContext = LocalContext.current

    fun copyDiscussionText(value: String) {
        /*
         Copy the complete discussion body exactly as supplied by the API.
         Do not reuse reply previews or any text shortened with take(...).
         */
        val completeText =
            value
                .replace("\r\n", "\n")
                .replace("\r", "\n")

        if (completeText.isBlank()) {
            Toast.makeText(
                appContext,
                "There is no text to copy",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val clipboard =
            appContext.getSystemService(Context.CLIPBOARD_SERVICE)
                    as ClipboardManager

        val clip =
            ClipData.newPlainText(
                "SIPCore discussion",
                completeText
            )

        clipboard.setPrimaryClip(clip)

        Toast.makeText(
            appContext,
            "Full message copied",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun fullDiscussionCommentText(
        comment: WorkTaskCommentDto
    ): String {
        /*
         Always return the complete stored body. This function is kept
         separate from the 80-character reply preview shown in the composer.
         */
        return comment.body
            .replace("\r\n", "\n")
            .replace("\r", "\n")
    }

    fun shareDiscussionText(value: String) {
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, value)
            }

        appContext.startActivity(
            Intent.createChooser(shareIntent, "Share discussion item")
        )
    }

    fun attachmentShareText(attachment: WorkTaskAttachmentDto): String {
        val name = attachment.fileName.ifBlank { "Attachment" }
        val url = attachment.fileUrl.trim()
        val uploadedBy = attachment.uploadedByExtension.ifBlank { extensionNumber }
        val sharedBy = workDeskDiscussionDisplayName(uploadedBy, contacts)

        return buildString {
            append("Document shared: ")
            append(name)
            append("\nShared by: ")
            append(sharedBy)

            if (url.isNotBlank()) {
                append("\nOpen: ")
                append(url)
            }
        }
    }

    fun openDiscussionUrl(url: String) {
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

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun mergeDiscussionThreads(
        current: List<WorkTaskCommentDto>,
        incoming: List<WorkTaskCommentDto>
    ): List<WorkTaskCommentDto> {
        val byId =
            LinkedHashMap<String, WorkTaskCommentDto>()

        current.forEach { comment ->
            byId[comment.commentId] = comment
        }

        incoming.forEach { incomingComment ->
            val existing =
                byId[incomingComment.commentId]

            val replies =
                (existing?.replies.orEmpty() +
                        incomingComment.replies)
                    .associateBy { it.commentId }
                    .values
                    .sortedBy {
                        workDeskDiscussionSortMillis(
                            it.createdAt.orEmpty()
                        ) ?: Long.MIN_VALUE
                    }

            byId[incomingComment.commentId] =
                incomingComment.copy(
                    replies = replies
                )
        }

        return byId.values.sortedBy {
            workDeskDiscussionSortMillis(
                it.createdAt.orEmpty()
            ) ?: Long.MIN_VALUE
        }
    }

    suspend fun loadDiscussion(
        loadOlder: Boolean,
        preserveAnchor: Boolean = true
    ) {
        if (loadOlder) {
            if (
                discussionOlderLoading ||
                !discussionHasMoreOlder ||
                discussionOldestCreatedAtUtc.isNullOrBlank()
            ) {
                return
            }

            discussionOlderLoading = true
        } else {
            discussionInitialLoading =
                discussionComments.isEmpty()

            discussionError = ""
        }

        val anchorCommentId =
            if (loadOlder && preserveAnchor) {
                discussionComments.firstOrNull()?.commentId
            } else {
                null
            }

        try {
            val response =
                ApiClient.api.getWorkTaskDiscussion(
                    companyId = task.companyId,
                    taskId = task.taskId,
                    extension = extensionNumber,
                    beforeCreatedAt =
                        if (loadOlder) {
                            discussionOldestCreatedAtUtc
                        } else {
                            null
                        },
                    beforeCommentId =
                        if (loadOlder) {
                            discussionOldestCommentId
                        } else {
                            null
                        },
                    take =
                        if (loadOlder) 50 else 50
                )

            if (!response.success) {
                discussionError =
                    response.message.ifBlank {
                        "Unable to load task discussion."
                    }

                return
            }

            discussionComments =
                if (loadOlder) {
                    mergeDiscussionThreads(
                        response.items,
                        discussionComments
                    )
                } else {
                    mergeDiscussionThreads(
                        discussionComments,
                        response.items
                    )
                }

            discussionHasMoreOlder =
                response.hasMoreOlder

            discussionOldestCreatedAtUtc =
                response.oldestCreatedAtUtc

            discussionOldestCommentId =
                response.oldestCommentId

            if (
                loadOlder &&
                preserveAnchor &&
                !anchorCommentId.isNullOrBlank()
            ) {
                val anchorIndex =
                    discussionComments.indexOfFirst {
                        it.commentId == anchorCommentId
                    }

                if (anchorIndex >= 0) {
                    listState.scrollToItem(
                        anchorIndex
                    )
                }
            }
        } catch (error: Exception) {
            discussionError =
                error.message
                    ?: "Unable to load task discussion."
        } finally {
            discussionInitialLoading = false
            discussionOlderLoading = false
        }
    }

    suspend fun runDiscussionSearch(
        loadMore: Boolean
    ) {
        val cleanQuery =
            discussionSearchQuery.trim()

        if (cleanQuery.length < 2) {
            discussionSearchResults =
                emptyList()

            discussionSearchError =
                ""

            discussionSearchHasMore =
                false

            discussionSearchNextCreatedAtUtc =
                null

            discussionSearchNextCommentId =
                ""

            return
        }

        if (
            loadMore &&
            (
                    discussionSearchLoading ||
                            !discussionSearchHasMore
                    )
        ) {
            return
        }

        discussionSearchLoading = true
        discussionSearchError = ""

        try {
            val response =
                ApiClient.api.searchWorkTaskDiscussion(
                    companyId = task.companyId,
                    taskId = task.taskId,
                    extension = extensionNumber,
                    query = cleanQuery,
                    beforeCreatedAt =
                        if (loadMore) {
                            discussionSearchNextCreatedAtUtc
                        } else {
                            null
                        },
                    beforeCommentId =
                        if (loadMore) {
                            discussionSearchNextCommentId
                        } else {
                            null
                        },
                    take = 50
                )

            if (!response.success) {
                discussionSearchError =
                    response.message.ifBlank {
                        "Unable to search this discussion."
                    }

                return
            }

            discussionSearchResults =
                if (loadMore) {
                    (
                            discussionSearchResults +
                                    response.items
                            )
                        .associateBy {
                            it.comment.commentId
                        }
                        .values
                        .sortedByDescending {
                            workDeskDiscussionSortMillis(
                                it.comment.createdAt.orEmpty()
                            ) ?: Long.MIN_VALUE
                        }
                } else {
                    response.items
                }

            discussionSearchHasMore =
                response.hasMore

            discussionSearchNextCreatedAtUtc =
                response.nextBeforeCreatedAtUtc

            discussionSearchNextCommentId =
                response.nextBeforeCommentId
        } catch (error: Exception) {
            discussionSearchError =
                error.message
                    ?: "Unable to search this discussion."
        } finally {
            discussionSearchLoading = false
        }
    }

    val latestTask by rememberUpdatedState(task)
    val latestRefresh by rememberUpdatedState(onRefresh)

    val locked =
        task.status.equals("Completed", true) ||
                task.status.equals("Done", true) ||
                task.status.equals("Closed", true) ||
                task.status.equals("PendingApproval", true) ||
                task.status.equals("Pending Approval", true) ||
                task.status.equals("AwaitingApproval", true) ||
                task.status.equals("Awaiting Approval", true)

    val parentComments = discussionComments

    val discussionItems =
        remember(parentComments, attachments) {
            val commentItems =
                parentComments.mapIndexed { index, comment ->
                    WorkDeskDiscussionTimelineItem.CommentItem(
                        comment = comment,
                        sortMillis = workDeskDiscussionSortMillis(
                            value = comment.createdAt.orEmpty()
                        ),
                        fallbackIndex = index * 2
                    )
                }

            val attachmentItems =
                attachments.mapIndexed { index, attachment ->
                    WorkDeskDiscussionTimelineItem.AttachmentItem(
                        attachment = attachment,
                        sortMillis = workDeskDiscussionSortMillis(
                            value = attachment.uploadedAt.orEmpty()
                        ),
                        fallbackIndex = (index * 2) + 1
                    )
                }

            (commentItems + attachmentItems)
                .sortedWith { first, second ->
                    when {
                        first.sortMillis != null && second.sortMillis != null -> {
                            val timeCompare = first.sortMillis!!.compareTo(second.sortMillis!!)

                            if (timeCompare != 0) {
                                timeCompare
                            } else {
                                first.fallbackIndex.compareTo(second.fallbackIndex)
                            }
                        }

                        else -> first.fallbackIndex.compareTo(second.fallbackIndex)
                    }
                }
        }

    val itemCount = discussionItems.size

    var initialLoad by remember(task.taskId) { mutableStateOf(true) }

    val isAtBottom by remember(listState, itemCount) {
        derivedStateOf {
            if (itemCount <= 0) {
                true
            } else {
                val lastVisibleIndex =
                    listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0

                lastVisibleIndex >= itemCount - 2
            }
        }
    }

    LaunchedEffect(task.taskId) {
        loadDiscussion(
            loadOlder = false
        )

        while (true) {
            delay(5000)

            loadDiscussion(
                loadOlder = false,
                preserveAnchor = false
            )
        }
    }

    LaunchedEffect(comments) {
        if (comments.isNotEmpty()) {
            discussionComments =
                mergeDiscussionThreads(
                    discussionComments,
                    comments
                )
        }
    }

    LaunchedEffect(
        discussionSearchQuery,
        showDiscussionSearch
    ) {
        if (!showDiscussionSearch) {
            discussionSearchResults =
                emptyList()

            discussionSearchError =
                ""

            return@LaunchedEffect
        }

        val cleanQuery =
            discussionSearchQuery.trim()

        if (cleanQuery.length < 2) {
            discussionSearchResults =
                emptyList()

            discussionSearchError =
                ""

            return@LaunchedEffect
        }

        delay(350)

        runDiscussionSearch(
            loadMore = false
        )
    }

    LaunchedEffect(parentComments.size, attachments.size, loading) {
        if (loading || itemCount <= 0) return@LaunchedEffect

        if (initialLoad) {
            initialLoad = false
            listState.scrollToItem(itemCount - 1)
            return@LaunchedEffect
        }

        if (isAtBottom) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    val messageText = message.text

    val mentionQuery =
        if (messageText.contains("@")) {
            messageText.substringAfterLast("@")
        } else {
            ""
        }

    val showMentions =
        messageText.endsWith("@") ||
                (
                        messageText.contains("@") &&
                                mentionQuery.isNotBlank() &&
                                !mentionQuery.contains(" ")
                        )

    val mentionAssignees =
        assignees.filter { assignee ->
            val contact =
                workDeskDiscussionFindContact(
                    assignee.extensionNumber,
                    contacts
                )

            val allowed =
                contact?.canUseWorkDesk ?: true

            val display =
                workDeskDiscussionDisplayName(
                    assignee.extensionNumber,
                    contacts
                )

            allowed &&
                    (
                            display.contains(mentionQuery, ignoreCase = true) ||
                                    assignee.extensionNumber.contains(
                                        mentionQuery,
                                        ignoreCase = true
                                    )
                            )
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.DarkBlue)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            WorkDeskDiscussionHeader(
                task = task,
                searchVisible =
                    showDiscussionSearch,
                onToggleSearch = {
                    showDiscussionSearch =
                        !showDiscussionSearch

                    if (!showDiscussionSearch) {
                        discussionSearchQuery = ""
                        discussionSearchResults =
                            emptyList()
                    }
                },
                onBack = onBack
            )

            if (showDiscussionSearch) {
                WorkDeskDiscussionSearchPanel(
                    query =
                        discussionSearchQuery,
                    loading =
                        discussionSearchLoading,
                    errorMessage =
                        discussionSearchError,
                    results =
                        discussionSearchResults,
                    hasMore =
                        discussionSearchHasMore,
                    contacts =
                        contacts,
                    onQueryChange = {
                        discussionSearchQuery = it
                    },
                    onLoadMore = {
                        scope.launch {
                            runDiscussionSearch(
                                loadMore = true
                            )
                        }
                    },
                    onResultSelected = { result ->
                        showDiscussionSearch = false
                        discussionSearchQuery = ""

                        val parentId =
                            if (result.isReply) {
                                result.parentCommentId
                            } else {
                                result.comment.commentId
                            }

                        val index =
                            discussionComments
                                .indexOfFirst {
                                    it.commentId ==
                                            parentId
                                }

                        if (index >= 0) {
                            scope.launch {
                                listState.animateScrollToItem(
                                    index
                                )
                            }
                        } else {
                            Toast.makeText(
                                appContext,
                                "Load older discussion items to open this result",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }

            when {
                (loading || discussionInitialLoading) &&
                        parentComments.isEmpty() &&
                        attachments.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = SIPCoreColors.Primary
                        )
                    }
                }

                (
                        errorMessage.isNotBlank() ||
                                discussionError.isNotBlank()
                        ) &&
                        parentComments.isEmpty() &&
                        attachments.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text =
                                discussionError.ifBlank {
                                    errorMessage
                                },
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                parentComments.isEmpty() && attachments.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No discussion yet. Start the conversation.",
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 90.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(
                            key = "discussion-pagination"
                        ) {
                            when {
                                discussionOlderLoading -> {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    vertical = 8.dp
                                                ),
                                        horizontalArrangement =
                                            Arrangement.Center,
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier =
                                                Modifier.size(
                                                    18.dp
                                                ),
                                            strokeWidth = 2.dp,
                                            color =
                                                SIPCoreColors.Primary
                                        )

                                        Spacer(
                                            modifier =
                                                Modifier.width(
                                                    8.dp
                                                )
                                        )

                                        Text(
                                            text =
                                                "Loading older discussion...",
                                            color =
                                                Color.White.copy(
                                                    alpha = 0.6f
                                                ),
                                            style =
                                                MaterialTheme
                                                    .typography
                                                    .labelSmall
                                        )
                                    }
                                }

                                discussionHasMoreOlder -> {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                loadDiscussion(
                                                    loadOlder = true
                                                )
                                            }
                                        },
                                        modifier =
                                            Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Load older discussion",
                                            color =
                                                SIPCoreColors.Primary
                                        )
                                    }
                                }
                            }
                        }

                        items(
                            items = discussionItems,
                            key = { item -> item.key }
                        ) { item ->
                            when (item) {
                                is WorkDeskDiscussionTimelineItem.CommentItem -> {
                                    WorkDeskCommentThread(
                                        comment = item.comment,
                                        replies = item.comment.replies,
                                        contacts = contacts,
                                        extensionNumber = extensionNumber,
                                        onOpenUrl = { openDiscussionUrl(it) },
                                        onLongPressComment = { selected, canReply ->
                                            selectedComment = selected
                                            selectedCommentCanReply = canReply
                                            showCommentMenu = true
                                        }
                                    )
                                }

                                is WorkDeskDiscussionTimelineItem.AttachmentItem -> {
                                    WorkDeskAttachmentReferenceMessage(
                                        attachment = item.attachment,
                                        contacts = contacts,
                                        extensionNumber = extensionNumber,
                                        onOpenAttachment = onOpenAttachment,
                                        onLongPress = {
                                            selectedAttachment = item.attachment
                                            showAttachmentMenu = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showMentions && mentionAssignees.isNotEmpty()) {
                WorkDeskMentionPicker(
                    assignees = mentionAssignees,
                    contacts = contacts,
                    onSelect = { assignee ->
                        val beforeAt =
                            message.text.substringBeforeLast("@")

                        val mention =
                            workDeskDiscussionDisplayName(
                                assignee.extensionNumber,
                                contacts
                            )

                        val newText = "$beforeAt@$mention "
                        message = TextFieldValue(
                            text = newText,
                            selection = TextRange(newText.length)
                        )
                    }
                )
            }

            if (locked) {
                WorkDeskLockedDiscussionBar()
            } else {
                WorkDeskCommentInput(
                    value = message,
                    replyingTo = replyingTo,
                    contacts = contacts,
                    onCancelReply = {
                        replyingTo = null
                    },
                    onValueChange = {
                        message = it
                    },
                    onUploadAttachment = {
                        onUploadAttachment(task)
                    },
                    onSend = {
                        val clean = message.text.trim()

                        if (clean.isNotBlank()) {
                            val parent = replyingTo

                            if (parent != null) {
                                onSendReply(task, parent, clean)
                            } else {
                                onSendComment(task, clean)
                            }

                            message = TextFieldValue("")
                            replyingTo = null

                            scope.launch {
                                delay(350)

                                loadDiscussion(
                                    loadOlder = false,
                                    preserveAnchor = false
                                )

                                onRefresh(task)

                                delay(250)

                                val latestCount =
                                    discussionItems.size

                                if (latestCount > 0) {
                                    listState.animateScrollToItem(
                                        latestCount - 1
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }

        if (showCommentMenu && selectedComment != null) {
            WorkDeskDiscussionCommentOptionsDialog(
                comment = selectedComment!!,
                canReply = selectedCommentCanReply,
                onReply = {
                    if (selectedCommentCanReply) {
                        replyingTo = selectedComment
                    }
                    showCommentMenu = false
                },
                onCopy = {
                    val fullText =
                        fullDiscussionCommentText(
                            selectedComment!!
                        )

                    copyDiscussionText(fullText)
                    showCommentMenu = false
                },
                onShare = {
                    val fullText =
                        fullDiscussionCommentText(
                            selectedComment!!
                        )

                    shareDiscussionText(fullText)
                    showCommentMenu = false
                },
                onDismiss = {
                    showCommentMenu = false
                }
            )
        }


        if (showAttachmentMenu && selectedAttachment != null) {
            WorkDeskDiscussionAttachmentOptionsDialog(
                attachment = selectedAttachment!!,
                onOpen = {
                    val url = selectedAttachment!!.fileUrl.trim()

                    if (url.isNotBlank()) {
                        onOpenAttachment(url)
                    }

                    showAttachmentMenu = false
                },
                onCopy = {
                    copyDiscussionText(attachmentShareText(selectedAttachment!!))
                    showAttachmentMenu = false
                },
                onShare = {
                    shareDiscussionText(attachmentShareText(selectedAttachment!!))
                    showAttachmentMenu = false
                },
                onDismiss = {
                    showAttachmentMenu = false
                }
            )
        }

        if (itemCount > 0) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        end = 16.dp,
                        bottom = if (locked) 92.dp else 118.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        scope.launch {
                            listState.animateScrollToItem(itemCount - 1)
                        }
                    },
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Go to latest chat"
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkDeskDiscussionHeader(
    task: WorkTaskDto,
    searchVisible: Boolean,
    onToggleSearch: () -> Unit,
    onBack: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(SIPCoreColors.Primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.TaskAlt,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Task Discussion",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = task.title.ifBlank { "Untitled Task" },
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Color.White.copy(alpha = 0.10f)
                    )
            ) {
                Icon(
                    imageVector =
                        if (searchVisible) {
                            Icons.Default.Close
                        } else {
                            Icons.Default.Search
                        },
                    contentDescription =
                        if (searchVisible) {
                            "Close discussion search"
                        } else {
                            "Search task discussion"
                        },
                    tint = SIPCoreColors.Primary
                )
            }
        }
    }
}

@Composable
private fun WorkDeskDiscussionSearchPanel(
    query: String,
    loading: Boolean,
    errorMessage: String,
    results: List<WorkTaskDiscussionSearchResultDto>,
    hasMore: Boolean,
    contacts: List<ContactUi>,
    onQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onResultSelected:
        (WorkTaskDiscussionSearchResultDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color.White.copy(alpha = 0.04f)
            )
            .padding(
                horizontal = 16.dp,
                vertical = 10.dp
            ),
        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Search this discussion"
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                when {
                    loading -> {
                        CircularProgressIndicator(
                            modifier =
                                Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color =
                                SIPCoreColors.Primary
                        )
                    }

                    query.isNotEmpty() -> {
                        IconButton(
                            onClick = {
                                onQueryChange("")
                            }
                        ) {
                            Icon(
                                Icons.Default.Cancel,
                                contentDescription =
                                    "Clear search"
                            )
                        }
                    }
                }
            },
            singleLine = true,
            textStyle = TextStyle(
                color = Color.White
            ),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor =
                        Color.White,
                    unfocusedTextColor =
                        Color.White,
                    cursorColor =
                        SIPCoreColors.Primary,
                    focusedBorderColor =
                        SIPCoreColors.Primary,
                    unfocusedBorderColor =
                        Color.White.copy(
                            alpha = 0.18f
                        ),
                    focusedPlaceholderColor =
                        Color.White.copy(
                            alpha = 0.45f
                        ),
                    unfocusedPlaceholderColor =
                        Color.White.copy(
                            alpha = 0.45f
                        ),
                    focusedLeadingIconColor =
                        SIPCoreColors.Primary,
                    unfocusedLeadingIconColor =
                        Color.White.copy(
                            alpha = 0.55f
                        ),
                    focusedTrailingIconColor =
                        Color.White,
                    unfocusedTrailingIconColor =
                        Color.White
                ),
            keyboardOptions =
                KeyboardOptions(
                    imeAction =
                        ImeAction.Search
                )
        )

        if (errorMessage.isNotBlank()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style =
                    MaterialTheme.typography.labelSmall
            )
        }

        if (query.trim().length >= 2) {
            when {
                !loading &&
                        results.isEmpty() &&
                        errorMessage.isBlank() -> {
                    Text(
                        text =
                            "No matching discussion items.",
                        color =
                            Color.White.copy(
                                alpha = 0.55f
                            ),
                        style =
                            MaterialTheme
                                .typography
                                .bodySmall
                    )
                }

                results.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                max = 280.dp
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = results,
                            key = {
                                it.comment.commentId
                            }
                        ) { result ->
                            val comment =
                                result.comment

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onResultSelected(
                                            result
                                        )
                                    },
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            Color.White.copy(
                                                alpha = 0.08f
                                            )
                                    ),
                                shape =
                                    RoundedCornerShape(
                                        14.dp
                                    )
                            ) {
                                Column(
                                    modifier =
                                        Modifier.padding(
                                            12.dp
                                        ),
                                    verticalArrangement =
                                        Arrangement.spacedBy(
                                            4.dp
                                        )
                                ) {
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth(),
                                        horizontalArrangement =
                                            Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text =
                                                workDeskDiscussionDisplayName(
                                                    comment.extensionNumber,
                                                    contacts
                                                ),
                                            color =
                                                SIPCoreColors.Primary,
                                            fontWeight =
                                                FontWeight.SemiBold,
                                            style =
                                                MaterialTheme
                                                    .typography
                                                    .labelMedium
                                        )

                                        if (result.isReply) {
                                            Text(
                                                text = "Reply",
                                                color =
                                                    Color.White.copy(
                                                        alpha = 0.5f
                                                    ),
                                                style =
                                                    MaterialTheme
                                                        .typography
                                                        .labelSmall
                                            )
                                        }
                                    }

                                    Text(
                                        text =
                                            comment.body,
                                        color = Color.White,
                                        style =
                                            MaterialTheme
                                                .typography
                                                .bodySmall,
                                        maxLines = 3
                                    )

                                    Text(
                                        text =
                                            workDeskDiscussionFormatTime(
                                                comment.createdAt
                                            ),
                                        color =
                                            Color.White.copy(
                                                alpha = 0.42f
                                            ),
                                        style =
                                            MaterialTheme
                                                .typography
                                                .labelSmall
                                    )
                                }
                            }
                        }

                        if (hasMore) {
                            item(
                                key =
                                    "discussion-search-more"
                            ) {
                                TextButton(
                                    onClick =
                                        onLoadMore,
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Load more results",
                                        color =
                                            SIPCoreColors.Primary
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
private fun WorkDeskDiscussionAttachmentsSection(
    attachments: List<WorkTaskAttachmentDto>,
    contacts: List<ContactUi>,
    onOpenAttachment: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Shared Attachments",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(modifier = Modifier.height(10.dp))

            attachments.forEach { attachment ->
                WorkDeskAttachmentRow(
                    attachment = attachment,
                    contacts = contacts,
                    onOpenAttachment = onOpenAttachment
                )
            }
        }
    }
}

@Composable
private fun WorkDeskAttachmentRow(
    attachment: WorkTaskAttachmentDto,
    contacts: List<ContactUi>,
    onOpenAttachment: (String) -> Unit
) {
    val uploaderCompanyLine =
        workDeskDiscussionCompanyLine(
            attachment.uploadedByExtension,
            contacts
        )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (attachment.fileUrl.isNotBlank()) {
                    onOpenAttachment(attachment.fileUrl)
                }
            }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SIPCoreColors.Primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.AttachFile,
                contentDescription = null,
                tint = SIPCoreColors.Primary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = attachment.fileName.ifBlank { "Attachment" },
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )

            Text(
                text = "Uploaded by ${
                    workDeskDiscussionDisplayName(
                        attachment.uploadedByExtension,
                        contacts
                    )
                }",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall
            )

            if (uploaderCompanyLine.isNotBlank()) {
                Text(
                    text = uploaderCompanyLine,
                    color = Color.White.copy(alpha = 0.42f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Text(
                text = "Tap to open",
                color = SIPCoreColors.Primary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkDeskAttachmentReferenceMessage(
    attachment: WorkTaskAttachmentDto,
    contacts: List<ContactUi>,
    extensionNumber: String,
    onOpenAttachment: (String) -> Unit,
    onLongPress: () -> Unit
) {
    val uploaderExtension =
        attachment.uploadedByExtension.ifBlank { extensionNumber.ifBlank { "Unknown" } }

    val isMine =
        uploaderExtension.trim()
            .equals(extensionNumber.trim(), ignoreCase = true)

    val uploaderCompanyLine =
        workDeskDiscussionCompanyLine(
            uploaderExtension,
            contacts
        )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .combinedClickable(
                    onClick = {
                        if (attachment.fileUrl.isNotBlank()) {
                            onOpenAttachment(attachment.fileUrl)
                        }
                    },
                    onLongClick = onLongPress
                ),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor =
                    if (isMine)
                        SIPCoreColors.Primary
                    else
                        Color.White.copy(alpha = 0.10f)
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (isMine)
                                    Color.White.copy(alpha = 0.16f)
                                else
                                    SIPCoreColors.Primary.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = if (isMine) Color.White else SIPCoreColors.Primary
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Document shared",
                            color = Color.White.copy(alpha = 0.78f),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall
                        )

                        Text(
                            text = attachment.fileName.ifBlank { "Attachment" },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Shared by ${
                        workDeskDiscussionDisplayName(
                            uploaderExtension,
                            contacts
                        )
                    }",
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.labelSmall
                )

                if (uploaderCompanyLine.isNotBlank()) {
                    Text(
                        text = uploaderCompanyLine,
                        color = Color.White.copy(alpha = 0.44f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (attachment.uploadedAt.orEmpty().isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = attachment.uploadedAt.orEmpty(),
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                if (attachment.fileUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            onOpenAttachment(attachment.fileUrl)
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (isMine) Color.White else SIPCoreColors.Primary
                        )
                    ) {
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open document")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkDeskCommentThread(
    comment: WorkTaskCommentDto,
    replies: List<WorkTaskCommentDto>,
    contacts: List<ContactUi>,
    extensionNumber: String,
    onOpenUrl: (String) -> Unit,
    onLongPressComment: (WorkTaskCommentDto, Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        WorkDeskCommentBubble(
            comment = comment,
            contacts = contacts,
            isMine = comment.extensionNumber.trim()
                .equals(extensionNumber.trim(), ignoreCase = true),
            extensionNumber = extensionNumber,
            isReply = false,
            onOpenUrl = onOpenUrl,
            onLongPress = {
                onLongPressComment(comment, true)
            }
        )

        replies.forEach { reply ->
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.width(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(18.dp)
                            .background(
                                Color.White.copy(alpha = 0.25f)
                            )
                    )

                    Text(
                        text = "↳",
                        color = SIPCoreColors.Danger,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                WorkDeskCommentBubble(
                    comment = reply,
                    contacts = contacts,
                    isMine = reply.extensionNumber.trim()
                        .equals(extensionNumber.trim(), ignoreCase = true),
                    extensionNumber = extensionNumber,
                    isReply = true,
                    onOpenUrl = onOpenUrl,
                    onLongPress = {
                        onLongPressComment(reply, false)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkDeskCommentBubble(
    comment: WorkTaskCommentDto,
    contacts: List<ContactUi>,
    isMine: Boolean,
    extensionNumber: String,
    isReply: Boolean,
    onOpenUrl: (String) -> Unit,
    onLongPress: () -> Unit
) {
    val senderExtension =
        comment.extensionNumber.ifBlank {
            extensionNumber
        }

    val companyLine =
        workDeskDiscussionCompanyLine(
            senderExtension,
            contacts
        )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMine) 18.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor =
                    if (isMine)
                        SIPCoreColors.Primary
                    else
                        Color.White.copy(alpha = 0.10f)
            ),
            modifier = Modifier
                .widthIn(max = if (isReply) 260.dp else 300.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongPress
                )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = workDeskDiscussionDisplayName(
                        senderExtension,
                        contacts
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelSmall
                )

                if (companyLine.isNotBlank()) {
                    Text(
                        text = companyLine,
                        color = Color.White.copy(alpha = 0.52f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                WorkDeskLinkifiedDiscussionText(
                    text = comment.body.ifBlank { "No comment text" },
                    color = Color.White,
                    linkColor = if (isMine) Color.White else SIPCoreColors.Primary,
                    style = MaterialTheme.typography.bodyMedium,
                    onOpenUrl = onOpenUrl
                )

                if (comment.createdAt.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = comment.createdAt,
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                if (!isReply) {
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Reply,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "Long press to reply",
                            color = Color.White.copy(alpha = 0.60f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkDeskDiscussionCommentOptionsDialog(
    comment: WorkTaskCommentDto,
    canReply: Boolean,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Discussion options")
        },
        text = {
            Column {
                if (canReply) {
                    TextButton(onClick = onReply) {
                        Icon(Icons.Default.Reply, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reply")
                    }
                }

                TextButton(onClick = onCopy) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy")
                }

                TextButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share outside SIPCore")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun WorkDeskDiscussionAttachmentOptionsDialog(
    attachment: WorkTaskAttachmentDto,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Document options")
        },
        text = {
            Column {
                if (attachment.fileUrl.isNotBlank()) {
                    TextButton(onClick = onOpen) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open document")
                    }
                }

                TextButton(onClick = onCopy) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy document details")
                }

                TextButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share outside SIPCore")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun WorkDeskLinkifiedDiscussionText(
    text: String,
    color: Color,
    linkColor: Color,
    style: TextStyle,
    onOpenUrl: (String) -> Unit
) {
    val urlRegex =
        Regex("""((https?://)?([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(/[^\s]*)?)""")

    val matches = urlRegex.findAll(text).toList()

    if (matches.isEmpty()) {
        Text(
            text = text,
            color = color,
            style = style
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
                        color = linkColor,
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
        style = style.copy(color = color),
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
private fun WorkDeskCommentInput(
    value: TextFieldValue,
    replyingTo: WorkTaskCommentDto?,
    contacts: List<ContactUi>,
    onCancelReply: () -> Unit,
    onValueChange: (TextFieldValue) -> Unit,
    onUploadAttachment: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        color = Color.White.copy(alpha = 0.06f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            replyingTo?.let { parent ->
                val parentCompanyLine =
                    workDeskDiscussionCompanyLine(
                        parent.extensionNumber,
                        contacts
                    )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Reply,
                        contentDescription = null,
                        tint = SIPCoreColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replying to ${
                                workDeskDiscussionDisplayName(
                                    parent.extensionNumber,
                                    contacts
                                )
                            }",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall
                        )

                        if (parentCompanyLine.isNotBlank()) {
                            Text(
                                text = parentCompanyLine,
                                color = Color.White.copy(alpha = 0.52f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Text(
                            text = parent.body.take(80),
                            color = Color.White.copy(alpha = 0.62f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onCancelReply,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Cancel Reply",
                            tint = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                IconButton(
                    onClick = onUploadAttachment,
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "Upload Attachment",
                        tint = SIPCoreColors.Primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            text =
                                if (replyingTo == null)
                                    "Write a comment..."
                                else
                                    "Write a reply...",
                            color = Color.White.copy(alpha = 0.45f)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(
                            min = 50.dp,
                            max = 104.dp
                        ),
                    minLines = 1,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Default
                    ),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = SIPCoreColors.Primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        cursorColor = SIPCoreColors.Primary
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                val canSend =
                    value.text.isNotBlank()

                FloatingActionButton(
                    onClick = {
                        if (canSend) {
                            onSend()
                        }
                    },
                    containerColor =
                        if (canSend)
                            SIPCoreColors.Primary
                        else
                            Color.White.copy(alpha = 0.16f),
                    contentColor =
                        if (canSend)
                            Color.White
                        else
                            Color.White.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .size(52.dp)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Send Comment"
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkDeskMentionPicker(
    assignees: List<WorkTaskAssigneeDto>,
    contacts: List<ContactUi>,
    onSelect: (WorkTaskAssigneeDto) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.10f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "Mention assignee",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.labelSmall
            )

            Spacer(modifier = Modifier.height(6.dp))

            assignees.forEach { assignee ->
                val companyLine =
                    workDeskDiscussionCompanyLine(
                        assignee.extensionNumber,
                        contacts
                    )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(assignee)
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (
                            workDeskDiscussionFindContact(
                                assignee.extensionNumber,
                                contacts
                            )?.isExternal == true
                        ) {
                            Icons.Default.Business
                        } else {
                            Icons.Default.Person
                        },
                        contentDescription = null,
                        tint = SIPCoreColors.Primary
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Text(
                            text = workDeskDiscussionDisplayName(
                                assignee.extensionNumber,
                                contacts
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (companyLine.isNotBlank()) {
                            Text(
                                text = companyLine,
                                color = Color.White.copy(alpha = 0.48f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed class WorkDeskDiscussionTimelineItem(
    open val sortMillis: Long?,
    open val fallbackIndex: Int,
    open val key: String
) {
    data class CommentItem(
        val comment: WorkTaskCommentDto,
        override val sortMillis: Long?,
        override val fallbackIndex: Int
    ) : WorkDeskDiscussionTimelineItem(
        sortMillis = sortMillis,
        fallbackIndex = fallbackIndex,
        key = "comment_${comment.commentId}"
    )

    data class AttachmentItem(
        val attachment: WorkTaskAttachmentDto,
        override val sortMillis: Long?,
        override val fallbackIndex: Int
    ) : WorkDeskDiscussionTimelineItem(
        sortMillis = sortMillis,
        fallbackIndex = fallbackIndex,
        key = "attachment_${attachment.fileUrl.ifBlank { attachment.fileName }}_${attachment.uploadedAt.orEmpty()}_$fallbackIndex"
    )
}

private fun workDeskDiscussionSortMillis(value: String): Long? {
    val cleanValue = value.trim()

    if (cleanValue.isBlank()) {
        return null
    }

    val normalizedValue =
        cleanValue
            .replace(" ", "T")
            .replace(Regex("\\.(\\d{3})\\d+"), ".$1")

    val patterns =
        listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )

    for (pattern in patterns) {
        try {
            val formatter = SimpleDateFormat(pattern, Locale.US)
            formatter.timeZone = TimeZone.getTimeZone("UTC")
            val parsed = formatter.parse(normalizedValue)

            if (parsed != null) {
                return parsed.time
            }
        } catch (_: Exception) {
        }
    }

    return null
}

private fun workDeskDiscussionFindContact(
    extension: String,
    contacts: List<ContactUi>
): ContactUi? {
    val cleanExtension =
        extension.trim()

    if (cleanExtension.isBlank()) {
        return null
    }

    return contacts.firstOrNull {
        it.extension.trim()
            .equals(cleanExtension, ignoreCase = true)
    }
}

private fun workDeskDiscussionDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val cleanExtension =
        extension.trim()

    if (cleanExtension.isBlank()) {
        return "Unknown"
    }

    val contact =
        workDeskDiscussionFindContact(
            cleanExtension,
            contacts
        )

    if (contact == null) {
        return cleanExtension
    }

    val cleanName =
        contact.displayName
            .replace("(${contact.extension})", "")
            .replace("($cleanExtension)", "")
            .trim()
            .ifBlank { cleanExtension }

    return "$cleanName ($cleanExtension)"
}

private fun workDeskDiscussionCompanyLine(
    extension: String,
    contacts: List<ContactUi>
): String {
    val contact =
        workDeskDiscussionFindContact(
            extension,
            contacts
        ) ?: return ""

    return when {
        contact.isExternal && contact.companyName.isNotBlank() ->
            "${contact.companyName} • External"

        contact.companyName.isNotBlank() ->
            contact.companyName

        else -> ""
    }
}

@Composable
private fun WorkDeskLockedDiscussionBar() {
    Surface(
        color = Color.White.copy(alpha = 0.06f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.70f)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "Discussion is locked because this task is completed or awaiting approval.",
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun workDeskDiscussionFormatTime(
    value: String?
): String {
    val clean =
        value
            ?.trim()
            .orEmpty()

    if (clean.isBlank()) {
        return ""
    }

    val formats =
        listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm"
        )

    val parsedDate =
        formats.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(
                    pattern,
                    Locale.getDefault()
                ).apply {
                    timeZone =
                        TimeZone.getTimeZone(
                            "UTC"
                        )
                    isLenient = false
                }.parse(clean)
            }.getOrNull()
        }
            ?: return clean

    return SimpleDateFormat(
        "MMM d, h:mm a",
        Locale.getDefault()
    ).apply {
        timeZone =
            TimeZone.getDefault()
    }.format(parsedDate)
}