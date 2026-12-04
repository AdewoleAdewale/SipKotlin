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
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    val filteredTasks = remember(tasks, contacts, searchQuery) {
        val query = searchQuery.trim()
        tasks.filter { task ->
            val creatorName = workDeskTaskListDisplayName(task.createdByExtension, contacts)
            val teamLeadName = workDeskTaskListDisplayName(task.teamLeadExtension, contacts)
            val creatorCompany = workDeskTaskListCompanyLine(task.createdByExtension, contacts)
            val teamLeadCompany = workDeskTaskListCompanyLine(task.teamLeadExtension, contacts)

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
    }

    val groupedTasks = remember(filteredTasks) {
        filteredTasks.groupBy { workDeskTaskListGroupFor(it) }
    }

    val orderedGroups = remember(groupedTasks) {
        WorkDeskTaskStatusGroup.displayOrder.mapNotNull { group ->
            val groupTasks = groupedTasks[group]
                .orEmpty()
                .sortedWith(
                    compareBy<WorkTaskDto> { workDeskTaskListDueSortValue(it.dueDate) }
                        .thenByDescending { workDeskTaskListCreatedSortValue(it.createdAt) }
                )
            if (groupTasks.isEmpty()) null else group to groupTasks
        }
    }

    val expandedGroups = remember { mutableStateMapOf<WorkDeskTaskStatusGroup, Boolean>() }

    LaunchedEffect(filteredTasks.size) {
        WorkDeskTaskStatusGroup.displayOrder.forEach { group ->
            if (expandedGroups[group] == null) expandedGroups[group] = group.defaultExpanded
        }
    }

    val overdueCount = groupedTasks[WorkDeskTaskStatusGroup.Overdue]?.size ?: 0
    val inProgressCount = groupedTasks[WorkDeskTaskStatusGroup.InProgress]?.size ?: 0
    val pendingCount = groupedTasks[WorkDeskTaskStatusGroup.Pending]?.size ?: 0
    val completedCount = groupedTasks[WorkDeskTaskStatusGroup.Completed]?.size ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .auroraFullCanvas()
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
                overdueCount = overdueCount,
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            // Compact Pipeline Telemetry Strip
            if (filteredTasks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1E293B).copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AuroraGlassChip(text = "$inProgressCount Active", accent = AuroraColors.Cyan, showDot = true)
                        AuroraGlassChip(text = "$pendingCount Pending", accent = AuroraColors.Amber, showDot = true)
                        AuroraGlassChip(text = "$completedCount Done", accent = AuroraColors.Mint, showDot = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    AuroraSegmentedBar(
                        segments = listOf(
                            overdueCount.toFloat() to AuroraColors.Rose,
                            inProgressCount.toFloat() to AuroraColors.Cyan,
                            pendingCount.toFloat() to AuroraColors.Amber,
                            completedCount.toFloat() to AuroraColors.Mint
                        ),
                        height = 6.dp
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            AuroraDarkSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search tasks, people, company, status..."
            )

            Spacer(Modifier.height(14.dp))

            when {
                loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AuroraColors.Cyan)
                    }
                }

                errorMessage.isNotBlank() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WorkDeskEmptyState(
                            icon = Icons.Default.ErrorOutline,
                            title = "Unable to load tasks",
                            message = errorMessage
                        )
                    }
                }

                filteredTasks.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WorkDeskEmptyState(
                            icon = Icons.Default.SearchOff,
                            title = "No tasks found",
                            message = if (searchQuery.isBlank()) "Create your first WorkDesk task."
                            else "No task matches your search."
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        orderedGroups.forEach { (group, groupTasks) ->
                            item(key = "header_${group.name}") {
                                WorkDeskTaskStatusGroupHeader(
                                    group = group,
                                    taskCount = groupTasks.size,
                                    expanded = expandedGroups[group] ?: group.defaultExpanded,
                                    onToggle = {
                                        val current = expandedGroups[group] ?: group.defaultExpanded
                                        expandedGroups[group] = !current
                                    }
                                )
                            }

                            if (expandedGroups[group] ?: group.defaultExpanded) {
                                items(
                                    items = groupTasks,
                                    key = { "${group.name}_${it.taskId}" }
                                ) { task ->
                                    WorkDeskTaskCard(
                                        task = task,
                                        detail = taskDetailsById[task.taskId],
                                        contacts = contacts,
                                        currentExtension = extensionNumber,
                                        onClick = { onOpenTask(task) },
                                        onEditTask = { onEditTask(task) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Luminous BrandGradient FAB
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 22.dp)
                .size(58.dp)
                .shadow(18.dp, CircleShape, ambientColor = AuroraColors.Cyan, spotColor = AuroraColors.Violet)
                .clip(CircleShape)
                .background(AuroraGradients.Brand)
                .auroraBounceClick { onCreateTask() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create Task", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}
@Composable
private fun WorkDeskTasksHeader(
    extensionNumber: String,
    taskCount: Int,
    overdueCount: Int,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .auroraGlass(RoundedCornerShape(14.dp), fillAlpha = 0.12f)
                .auroraBounceClick { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "My Tasks",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Ext. $extensionNumber • $taskCount tasks",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp
            )
        }

        if (overdueCount > 0) {
            AuroraGlassChip(
                text = "$overdueCount Overdue",
                accent = AuroraColors.Rose,
                showDot = true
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
)
{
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1E293B).copy(alpha = 0.80f))
            .border(1.dp, group.color.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .auroraBounceClick { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(group.color.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = group.icon,
                contentDescription = null,
                tint = group.color,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = group.subtitle,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp
            )
        }

        Text(
            text = taskCount.toString(),
            color = group.color,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(group.color.copy(alpha = 0.18f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )

        Spacer(Modifier.width(6.dp))

        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.72f)
        )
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

    val statusColor = when (task.status.lowercase()) {
        "completed", "done", "approved" -> AuroraColors.Mint
        "inprogress", "in progress", "started" -> AuroraColors.Cyan
        "hold", "on hold" -> AuroraColors.Amber
        "rejected" -> AuroraColors.Rose
        else -> AuroraColors.ElectricBlue
    }

    val progress = when (task.status.lowercase()) {
        "completed", "done", "approved" -> 1f
        "inprogress", "in progress", "started" -> 0.65f
        "hold", "on hold" -> 0.35f
        "rejected" -> 0.1f
        else -> 0.15f
    }

    val isMine = task.createdByExtension.trim().equals(currentExtension.trim(), ignoreCase = true)
    val isClosed = task.status.equals("Completed", true) ||
        task.status.equals("Done", true) ||
        task.status.equals("Closed", true) ||
        task.approvalStatus.equals("Approved", true)
    val canEdit = isMine && !isClosed

    val teamLeadExtension = task.teamLeadExtension.ifBlank {
        detail?.task?.teamLeadExtension.orEmpty().ifBlank {
            detail?.assignees?.firstOrNull()?.extensionNumber.orEmpty()
        }
    }

    val creatorName = workDeskTaskListDisplayName(task.createdByExtension, contacts)
    val creatorCompanyLine = workDeskTaskListCompanyLine(task.createdByExtension, contacts)
    val teamLeadName = workDeskTaskListDisplayName(teamLeadExtension, contacts)
    val teamLeadContact = workDeskTaskListFindContact(teamLeadExtension, contacts)

    val teamLeadOnline = teamLeadContact?.canViewPresence == true && (
        teamLeadContact.isOnline || teamLeadContact.status.lowercase() in setOf(
            "online", "available", "registered", "active", "reachable", "ready", "connected"
        )
    )

    val parentCommentCount = detail?.comments?.size ?: 0
    val attachmentCount = detail?.attachments?.size ?: 0

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1E293B).copy(alpha = 0.88f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { if (canEdit) showMenu = true }
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title.ifBlank { "Untitled Task" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isMine) "Created by you ($currentExtension)" else "By $creatorName",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (creatorCompanyLine.isNotBlank()) {
                        Text(
                            text = creatorCompanyLine,
                            color = AuroraColors.Cyan.copy(alpha = 0.72f),
                            fontSize = 10.sp
                        )
                    }
                }

                if (teamLeadOnline) {
                    AuroraPulseDot(color = AuroraColors.Mint, size = 7)
                } else {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }

                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.55f))
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = task.description?.ifBlank { "No description provided." } ?: "No description provided.",
                color = Color.White.copy(alpha = 0.74f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkDeskStatusPill(status = task.status)
                WorkDeskPriorityBadge(priority = task.priority)
                if (task.requiresApproval) {
                    WorkDeskStatusPill(status = task.approvalStatus.ifBlank { "Approval" })
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Progress", color = Color.White.copy(alpha = 0.52f), fontSize = 11.sp)
                Text("${(progress * 100).toInt()}%", color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(5.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = statusColor,
                trackColor = Color.White.copy(alpha = 0.10f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    WorkDeskSmallInfo(icon = Icons.Default.SupervisorAccount, text = "Lead: $teamLeadName")
                    Spacer(Modifier.height(4.dp))
                    WorkDeskSmallInfo(icon = Icons.Default.Schedule, text = task.dueDate ?: "No due date")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkDeskMiniBadge(icon = Icons.Default.ChatBubbleOutline, text = parentCommentCount.toString())
                    WorkDeskMiniBadge(icon = Icons.Default.AttachFile, text = attachmentCount.toString())
                    if (canEdit) {
                        WorkDeskMiniBadge(icon = Icons.Default.Edit, text = "Edit")
                    }
                }
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Edit Task") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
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