package com.sipcore.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@Composable
fun WorkDeskTaskListView(
    tasks: List<WorkTaskDto>,
    taskDetailsById: Map<String, WorkTaskDetailResponse>,
    contacts: List<ContactUi>,
    loading: Boolean,
    errorMessage: String,
    extensionNumber: String,
    onBack: () -> Unit,
    onOpenTask: (WorkTaskDto) -> Unit,
    onEditTask: (WorkTaskDto) -> Unit,
    onCreateTask: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredTasks =
        tasks.filter { task ->
            val query = searchQuery.trim()

            val creatorName =
                workDeskTaskListDisplayName(task.createdByExtension, contacts)

            val teamLeadName =
                workDeskTaskListDisplayName(task.teamLeadExtension, contacts)

            val creatorCompany =
                workDeskTaskListCompanyLine(task.createdByExtension, contacts)

            val teamLeadCompany =
                workDeskTaskListCompanyLine(task.teamLeadExtension, contacts)

            query.isBlank() ||
                    task.title.contains(query, true) ||
                    task.description.orEmpty().contains(query, true) ||
                    task.status.contains(query, true) ||
                    task.priority.contains(query, true) ||
                    task.approvalStatus.contains(query, true) ||
                    task.createdByExtension.contains(query, true) ||
                    task.teamLeadExtension.contains(query, true) ||
                    creatorName.contains(query, true) ||
                    teamLeadName.contains(query, true) ||
                    creatorCompany.contains(query, true) ||
                    teamLeadCompany.contains(query, true)
        }

    val groupedTasks =
        remember(filteredTasks) {
            filteredTasks
                .groupBy { task ->
                    workDeskTaskListGroupFor(task)
                }
        }

    val orderedGroups =
        remember(groupedTasks) {
            WorkDeskTaskStatusGroup.displayOrder
                .mapNotNull { group ->
                    val groupTasks =
                        groupedTasks[group]
                            .orEmpty()
                            .sortedWith(
                                compareBy<WorkTaskDto> {
                                    workDeskTaskListDueSortValue(it.dueDate)
                                }.thenByDescending {
                                    workDeskTaskListCreatedSortValue(it.createdAt)
                                }
                            )

                    if (groupTasks.isEmpty()) {
                        null
                    } else {
                        group to groupTasks
                    }
                }
        }

    val expandedGroups =
        remember {
            mutableStateMapOf<WorkDeskTaskStatusGroup, Boolean>()
        }

    LaunchedEffect(filteredTasks.size) {
        WorkDeskTaskStatusGroup.displayOrder.forEach { group ->
            if (expandedGroups[group] == null) {
                expandedGroups[group] =
                    group.defaultExpanded
            }
        }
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
                .padding(horizontal = 18.dp)
        ) {
            WorkDeskTasksHeader(
                extensionNumber = extensionNumber,
                taskCount = filteredTasks.size,
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(14.dp))

            WorkDeskTaskSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SIPCoreColors.Primary)
                    }
                }

                errorMessage.isNotBlank() -> {
                    WorkDeskEmptyState(
                        icon = Icons.Default.ErrorOutline,
                        title = "Unable to load tasks",
                        message = errorMessage
                    )
                }

                filteredTasks.isEmpty() -> {
                    WorkDeskEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = "No tasks found",
                        message =
                            if (searchQuery.isBlank())
                                "Create your first WorkDesk task."
                            else
                                "No task matches your search."
                    )
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        orderedGroups.forEach { (group, groupTasks) ->
                            item(
                                key = "header_${group.name}"
                            ) {
                                WorkDeskTaskStatusGroupHeader(
                                    group = group,
                                    taskCount = groupTasks.size,
                                    expanded =
                                        expandedGroups[group]
                                            ?: group.defaultExpanded,
                                    onToggle = {
                                        val current =
                                            expandedGroups[group]
                                                ?: group.defaultExpanded

                                        expandedGroups[group] =
                                            !current
                                    }
                                )
                            }

                            if (
                                expandedGroups[group]
                                    ?: group.defaultExpanded
                            ) {
                                items(
                                    items = groupTasks,
                                    key = { task ->
                                        "${group.name}_${task.taskId}"
                                    }
                                ) { task ->
                                    WorkDeskTaskCard(
                                        task = task,
                                        detail =
                                            taskDetailsById[task.taskId],
                                        contacts = contacts,
                                        currentExtension =
                                            extensionNumber,
                                        onClick = {
                                            onOpenTask(task)
                                        },
                                        onEditTask = {
                                            onEditTask(task)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateTask,
            containerColor = SIPCoreColors.Primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 22.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create Task")
        }
    }
}

@Composable
private fun WorkDeskTasksHeader(
    extensionNumber: String,
    taskCount: Int,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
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

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "My Tasks",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Extension $extensionNumber • $taskCount Tasks",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskTaskSearchBar(
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = SIPCoreColors.Primary
            )
        },
        trailingIcon = {
            if (value.isNotBlank()) {
                IconButton(
                    onClick = { onValueChange("") }
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        },
        placeholder = {
            Text(
                text = "Search tasks, people, company, status...",
                color = Color.White.copy(alpha = 0.45f)
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = SIPCoreColors.Primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            focusedContainerColor = Color.White.copy(alpha = 0.08f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
            cursorColor = SIPCoreColors.Primary
        )
    )
}


private enum class WorkDeskTaskStatusGroup(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val defaultExpanded: Boolean
) {
    Overdue(
        title = "Overdue",
        subtitle = "Tasks past their due date",
        icon = Icons.Default.WarningAmber,
        color = Color(0xFFEF4444),
        defaultExpanded = true
    ),
    InProgress(
        title = "In Progress",
        subtitle = "Tasks currently being worked on",
        icon = Icons.Default.PlayCircleOutline,
        color = Color(0xFF3B82F6),
        defaultExpanded = true
    ),
    Pending(
        title = "Pending",
        subtitle = "Tasks waiting to be started",
        icon = Icons.Default.PendingActions,
        color = SIPCoreColors.Primary,
        defaultExpanded = true
    ),
    OnHold(
        title = "On Hold",
        subtitle = "Tasks temporarily paused",
        icon = Icons.Default.PauseCircleOutline,
        color = Color(0xFFF59E0B),
        defaultExpanded = false
    ),
    AwaitingApproval(
        title = "Awaiting Approval",
        subtitle = "Tasks waiting for approval",
        icon = Icons.Default.Approval,
        color = Color(0xFFA855F7),
        defaultExpanded = false
    ),
    Completed(
        title = "Completed",
        subtitle = "Finished and approved tasks",
        icon = Icons.Default.TaskAlt,
        color = Color(0xFF22C55E),
        defaultExpanded = false
    ),
    Rejected(
        title = "Rejected",
        subtitle = "Tasks that were rejected",
        icon = Icons.Default.Cancel,
        color = Color(0xFFEF4444),
        defaultExpanded = false
    ),
    Other(
        title = "Other",
        subtitle = "Tasks with another status",
        icon = Icons.Default.MoreHoriz,
        color = Color.White.copy(alpha = 0.65f),
        defaultExpanded = false
    );

    companion object {
        val displayOrder =
            listOf(
                Overdue,
                InProgress,
                Pending,
                OnHold,
                AwaitingApproval,
                Completed,
                Rejected,
                Other
            )
    }
}

@Composable
private fun WorkDeskTaskStatusGroupHeader(
    group: WorkDeskTaskStatusGroup,
    taskCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                group.color.copy(alpha = 0.12f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        group.color.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = group.icon,
                    contentDescription = null,
                    tint = group.color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style =
                            MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color =
                            group.color.copy(alpha = 0.20f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = taskCount.toString(),
                            color = group.color,
                            fontWeight = FontWeight.Bold,
                            style =
                                MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(
                                horizontal = 9.dp,
                                vertical = 4.dp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = group.subtitle,
                    color = Color.White.copy(alpha = 0.58f),
                    style =
                        MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                imageVector =
                    if (expanded)
                        Icons.Default.ExpandLess
                    else
                        Icons.Default.ExpandMore,
                contentDescription =
                    if (expanded)
                        "Collapse ${group.title}"
                    else
                        "Expand ${group.title}",
                tint = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

private fun workDeskTaskListGroupFor(
    task: WorkTaskDto
): WorkDeskTaskStatusGroup {
    val normalizedStatus =
        task.status
            .trim()
            .lowercase()
            .replace("_", " ")
            .replace("-", " ")

    val normalizedApproval =
        task.approvalStatus
            .trim()
            .lowercase()
            .replace("_", " ")
            .replace("-", " ")

    val isCompleted =
        normalizedStatus in setOf(
            "completed",
            "complete",
            "done",
            "closed",
            "approved"
        ) ||
                normalizedApproval == "approved"

    if (
        !isCompleted &&
        workDeskTaskListIsOverdue(task.dueDate)
    ) {
        return WorkDeskTaskStatusGroup.Overdue
    }

    return when {
        isCompleted ->
            WorkDeskTaskStatusGroup.Completed

        normalizedStatus in setOf(
            "inprogress",
            "in progress",
            "started",
            "active",
            "working"
        ) ->
            WorkDeskTaskStatusGroup.InProgress

        normalizedStatus in setOf(
            "hold",
            "on hold",
            "paused"
        ) ->
            WorkDeskTaskStatusGroup.OnHold

        normalizedStatus in setOf(
            "pendingapproval",
            "pending approval",
            "awaitingapproval",
            "awaiting approval"
        ) ||
                normalizedApproval in setOf(
            "pending",
            "pending approval",
            "awaiting approval"
        ) ->
            WorkDeskTaskStatusGroup.AwaitingApproval

        normalizedStatus in setOf(
            "rejected",
            "declined",
            "cancelled",
            "canceled"
        ) ||
                normalizedApproval == "rejected" ->
            WorkDeskTaskStatusGroup.Rejected

        normalizedStatus in setOf(
            "",
            "pending",
            "not started",
            "new",
            "open",
            "assigned",
            "todo",
            "to do"
        ) ->
            WorkDeskTaskStatusGroup.Pending

        else ->
            WorkDeskTaskStatusGroup.Other
    }
}

private fun workDeskTaskListIsOverdue(
    dueDate: String?
): Boolean {
    val due =
        workDeskTaskListParseDate(dueDate)
            ?: return false

    val endOfDueDay =
        Calendar.getInstance().apply {
            time = due
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.time

    return endOfDueDay.before(
        Calendar.getInstance().time
    )
}

private fun workDeskTaskListDueSortValue(
    dueDate: String?
): Long {
    return workDeskTaskListParseDate(dueDate)?.time
        ?: Long.MAX_VALUE
}

private fun workDeskTaskListCreatedSortValue(
    createdAt: String
): Long {
    return workDeskTaskListParseDate(createdAt)?.time
        ?: 0L
}

private fun workDeskTaskListParseDate(
    rawValue: String?
): java.util.Date? {
    val clean =
        rawValue
            ?.trim()
            .orEmpty()

    if (clean.isBlank()) {
        return null
    }

    val normalized =
        clean
            .replace(" ", "T")
            .replace(
                Regex("\\.(\\d{3})\\d+"),
                ".$1"
            )

    val patterns =
        listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd"
        )

    patterns.forEach { pattern ->
        try {
            val formatter =
                SimpleDateFormat(
                    pattern,
                    Locale.US
                ).apply {
                    isLenient = false

                    if (
                        pattern.endsWith("'Z'") ||
                        pattern.endsWith("X") ||
                        pattern.endsWith("XX") ||
                        pattern.endsWith("XXX")
                    ) {
                        timeZone =
                            TimeZone.getTimeZone("UTC")
                    }
                }

            formatter.parse(normalized)?.let {
                return it
            }
        } catch (_: Exception) {
            // Try the next supported format.
        }
    }

    return null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkDeskTaskCard(
    task: WorkTaskDto,
    detail: WorkTaskDetailResponse?,
    contacts: List<ContactUi>,
    currentExtension: String,
    onClick: () -> Unit,
    onEditTask: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val statusColor =
        when (task.status.lowercase()) {
            "completed", "done", "approved" -> Color(0xFF22C55E)
            "inprogress", "in progress", "started" -> Color(0xFF3B82F6)
            "hold", "on hold" -> Color(0xFFF59E0B)
            "rejected" -> Color(0xFFEF4444)
            else -> SIPCoreColors.Primary
        }

    val priorityColor =
        when (task.priority.lowercase()) {
            "high", "urgent" -> Color(0xFFEF4444)
            "medium" -> Color(0xFFF59E0B)
            else -> Color(0xFF22C55E)
        }

    val progress =
        when (task.status.lowercase()) {
            "completed", "done", "approved" -> 1f
            "inprogress", "in progress", "started" -> 0.65f
            "hold", "on hold" -> 0.35f
            "rejected" -> 0.1f
            else -> 0.15f
        }

    val isMine =
        task.createdByExtension.trim()
            .equals(currentExtension.trim(), ignoreCase = true)

    val isClosed =
        task.status.equals("Completed", true) ||
                task.status.equals("Done", true) ||
                task.status.equals("Closed", true) ||
                task.approvalStatus.equals("Approved", true)

    val canEdit =
        isMine && !isClosed

    val teamLeadExtension =
        task.teamLeadExtension.ifBlank {
            detail?.task?.teamLeadExtension.orEmpty().ifBlank {
                detail?.assignees
                    ?.firstOrNull()
                    ?.extensionNumber
                    .orEmpty()
            }
        }

    val creatorName =
        workDeskTaskListDisplayName(task.createdByExtension, contacts)

    val creatorCompanyLine =
        workDeskTaskListCompanyLine(task.createdByExtension, contacts)

    val teamLeadName =
        workDeskTaskListDisplayName(teamLeadExtension, contacts)

    val teamLeadCompanyLine =
        workDeskTaskListCompanyLine(teamLeadExtension, contacts)

    val teamLeadContact =
        workDeskTaskListFindContact(teamLeadExtension, contacts)

    val teamLeadOnline =
        teamLeadContact?.canViewPresence == true &&
                (
                        teamLeadContact.status.equals("Online", true) ||
                                teamLeadContact.status.equals("Available", true) ||
                                teamLeadContact.status.equals("Registered", true) ||
                                teamLeadContact.status.equals("Active", true) ||
                                teamLeadContact.status.equals("Reachable", true) ||
                                teamLeadContact.status.equals("Ready", true) ||
                                teamLeadContact.status.equals("Connected", true)
                        )

    val parentCommentCount = detail?.comments?.size ?: 0
    val attachmentCount = detail?.attachments?.size ?: 0

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (canEdit) {
                            showMenu = true
                        }
                    }
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White.copy(alpha = 0.08f)
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            contentDescription = null,
                            tint = statusColor
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title.ifBlank { "Untitled Task" },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text =
                                if (isMine) {
                                    "Created by you ($currentExtension)"
                                } else {
                                    "Created by $creatorName"
                                },
                            color = Color.White.copy(alpha = 0.60f),
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (creatorCompanyLine.isNotBlank()) {
                            Text(
                                text = creatorCompanyLine,
                                color = Color.White.copy(alpha = 0.42f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        if (canEdit) {
                            Text(
                                text = "Long press to edit",
                                color = SIPCoreColors.Primary,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    WorkDeskPresenceDot(isOnline = teamLeadOnline)

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.50f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = task.description?.ifBlank { "No description provided." }
                        ?: "No description provided.",
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkDeskChip(task.status, statusColor)
                    WorkDeskChip(task.priority, priorityColor)

                    if (task.requiresApproval) {
                        WorkDeskChip(task.approvalStatus, Color(0xFFA855F7))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    color = statusColor,
                    trackColor = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${(progress * 100).toInt()}% Progress",
                    color = Color.White.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.labelSmall
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column {
                    WorkDeskSmallInfo(
                        icon = Icons.Default.SupervisorAccount,
                        text = "Lead: $teamLeadName"
                    )

                    if (teamLeadCompanyLine.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = teamLeadCompanyLine,
                            color = Color.White.copy(alpha = 0.42f),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    WorkDeskSmallInfo(
                        icon = Icons.Default.Schedule,
                        text = task.dueDate ?: "No due date"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    WorkDeskMiniBadge(
                        icon = Icons.Default.Business,
                        text = "WorkDesk"
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    WorkDeskMiniBadge(
                        icon = Icons.Default.ChatBubbleOutline,
                        text = parentCommentCount.toString()
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    WorkDeskMiniBadge(
                        icon = Icons.Default.AttachFile,
                        text = attachmentCount.toString()
                    )

                    if (teamLeadContact?.isExternal == true) {
                        Spacer(modifier = Modifier.width(8.dp))

                        WorkDeskMiniBadge(
                            icon = Icons.Default.Business,
                            text = "External"
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text("Edit Task")
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null
                    )
                },
                onClick = {
                    showMenu = false
                    onEditTask()
                }
            )
        }
    }
}

/* keep the rest of your helper functions from the old page unchanged */
private fun workDeskTaskListFindContact(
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

private fun workDeskTaskListDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val cleanExtension =
        extension.trim()

    if (cleanExtension.isBlank()) {
        return "No lead"
    }

    val contact =
        workDeskTaskListFindContact(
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

private fun workDeskTaskListCompanyLine(
    extension: String,
    contacts: List<ContactUi>
): String {
    val contact =
        workDeskTaskListFindContact(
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
private fun WorkDeskPresenceDot(
    isOnline: Boolean
) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(
                if (isOnline) Color(0xFF22C55E) else Color(0xFFEF4444)
            )
    )
}

@Composable
private fun WorkDeskSmallInfo(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.50f),
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = text,
            color = Color.White.copy(alpha = 0.70f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WorkDeskMiniBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(50)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.58f),
                modifier = Modifier.size(14.dp)
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = text,
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun WorkDeskChip(
    text: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun WorkDeskEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                tint = SIPCoreColors.Primary,
                modifier = Modifier.size(54.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message,
                color = Color.White.copy(alpha = 0.65f)
            )
        }
    }
}