package com.sipcore.mobile

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class WorkDeskScreen {
    Dashboard,
    Tasks,
    TaskDetail,
    CreateTask,
    EditTask,
    Approvals,
    Discussion,
    Team
}

@Composable
fun WorkDeskHomeView(
    state: SipUiState,
    tasks: List<WorkTaskDto>,
    loading: Boolean,
    errorMessage: String,
    initialCreateDraft: WorkDeskCreateDraft? = null,
    onCreateDraftConsumed: () -> Unit = {},
    onBack: () -> Unit,
    onCreateTask: (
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
    onStartTask: (WorkTaskDto) -> Unit,
    onHoldTask: (WorkTaskDto) -> Unit,
    onCompleteTask: (WorkTaskDto) -> Unit,
    onUploadAttachment: (WorkTaskDto) -> Unit,
    onApproveTask: (WorkTaskDto) -> Unit,
    onRejectTask: (WorkTaskDto) -> Unit,
    onCallExtension: (String) -> Unit,
    onMessageExtension: (String) -> Unit,
    onSendComment: (WorkTaskDto, String) -> Unit,
    selectedTaskDetail: WorkTaskDetailResponse?,
    onLoadTaskDetail: (WorkTaskDto) -> Unit,
    onRefreshTaskDetail: (WorkTaskDto) -> Unit,
    dashboard: WorkDeskDashboardDto?,
    contacts: List<ContactUi>,
    templates: List<WorkTaskTemplateDto>,
    creators: List<WorkTaskCreatorDto>,
    onToggleChecklistItem: (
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
    taskDetailsById: Map<String, WorkTaskDetailResponse>,
    onDownloadTaskReport: (WorkTaskDto) -> Unit,
    isDownloadingTaskReport: Boolean = false,
    selectedEditTask: WorkTaskDto?,
    isEditingTask: Boolean,
    editTaskError: String,
    onEditTask: (WorkTaskDto) -> Unit,
    onUpdateTask: (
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
) {
    var workDeskScreen by remember {
        mutableStateOf(WorkDeskScreen.Dashboard)
    }

    var selectedTask by remember {
        mutableStateOf<WorkTaskDto?>(null)
    }

    LaunchedEffect(initialCreateDraft?.draftId) {
        if (initialCreateDraft != null) {
            selectedTask = null
            workDeskScreen = WorkDeskScreen.CreateTask
        }
    }

    LaunchedEffect(
        state.selectedTaskId,
        selectedTaskDetail
    ) {
        val taskId = state.selectedTaskId.trim()

        if (taskId.isNotBlank() && selectedTaskDetail != null) {
            selectedTask = selectedTaskDetail.task

            if (workDeskScreen != WorkDeskScreen.Discussion) {
                workDeskScreen = WorkDeskScreen.TaskDetail
            }
        }
    }

    val context = LocalContext.current

    when (workDeskScreen) {

        WorkDeskScreen.Dashboard -> {
            val firstLoad =
                loading && tasks.isEmpty() && dashboard == null

            if (firstLoad) {
                WorkDeskLoadingView(
                    message = "Loading WorkDesk..."
                )
            } else {
                val openTaskCount =
                    dashboard?.pending ?: tasks.count {
                        !it.status.equals("completed", true) &&
                                !it.status.equals("done", true) &&
                                !it.status.equals("cancelled", true)
                    }

                val approvalCount =
                    tasks.count {
                        it.requiresApproval &&
                                (
                                        it.approvalStatus.equals("PendingApproval", true) ||
                                                it.approvalStatus.equals("Pending", true)
                                        ) &&
                                it.createdByExtension.trim()
                                    .equals(state.extension.trim(), ignoreCase = true)
                    }

                val dueTodayCount =
                    dashboard?.overdue ?: tasks.count {
                        !it.dueDate.isNullOrBlank()
                    }

                val onlineContacts =
                    contacts.count {
                        it.canViewPresence && it.isOnline
                    }

                val recentActivities =
                    taskDetailsById.values
                        .flatMap { it.activities }
                        .sortedByDescending { it.createdAt }
                        .take(3)

                WorkDeskDashboardView(
                    extensionNumber = state.extension,
                    companyName = state.companyName,
                    userName = state.displayName.ifBlank {
                        state.extension
                    },
                    openTasks = openTaskCount,
                    pendingApprovals = approvalCount,
                    dueToday = dueTodayCount,
                    teamOnline = onlineContacts,
                    recentActivities = recentActivities,
                    contacts = contacts,
                    onBack = onBack,
                    onOpenTasks = {
                        workDeskScreen = WorkDeskScreen.Tasks
                    },
                    onOpenApprovals = {
                        workDeskScreen = WorkDeskScreen.Approvals
                    },
                    onCreateTask = {
                        onCreateDraftConsumed()
                        workDeskScreen = WorkDeskScreen.CreateTask
                    },
                    onOpenTeam = {
                        workDeskScreen = WorkDeskScreen.Team
                    },
                    onOpenReports = {}
                )
            }
        }

        WorkDeskScreen.Tasks -> {
            WorkDeskTaskListView(
                tasks = tasks,
                loading = loading,
                errorMessage = errorMessage,
                extensionNumber = state.extension,
                taskDetailsById = taskDetailsById,
                contacts = contacts,
                onBack = {
                    workDeskScreen = WorkDeskScreen.Dashboard
                },
                onOpenTask = { task ->
                    selectedTask = task
                    workDeskScreen = WorkDeskScreen.TaskDetail
                    onLoadTaskDetail(task)
                },
                onCreateTask = {
                    onCreateDraftConsumed()
                    workDeskScreen = WorkDeskScreen.CreateTask
                },
                onEditTask = { task ->
                    selectedTask = task
                    onLoadTaskDetail(task)
                    workDeskScreen = WorkDeskScreen.EditTask
                }
            )
        }



        WorkDeskScreen.CreateTask -> {
            WorkDeskCreateTaskView(
                extensionNumber = state.extension,
                companyId = state.companyId,
                contacts = contacts,
                templates = templates,
                creators = creators,
                initialDraft = initialCreateDraft,
                creating = loading,
                errorMessage = errorMessage,
                onBack = {
                    onCreateDraftConsumed()
                    workDeskScreen = WorkDeskScreen.Dashboard
                },
                onCreateTask = {
                        title,
                        description,
                        priority,
                        dueDate,
                        requiresApproval,
                        assignedExtensions,
                        teamLeadExtension,
                        watcherExtensions,
                        checklistItems ->

                    onCreateTask(
                        title,
                        description,
                        priority,
                        dueDate,
                        requiresApproval,
                        assignedExtensions,
                        teamLeadExtension,
                        watcherExtensions,
                        checklistItems
                    )

                    onCreateDraftConsumed()
                    workDeskScreen = WorkDeskScreen.Tasks
                }
            )
        }

        WorkDeskScreen.EditTask -> {

            val taskToEdit =
                selectedTask ?: selectedEditTask

            if (taskToEdit == null) {

                WorkDeskEmptyState(
                    icon = Icons.Default.ErrorOutline,
                    title = "No task selected",
                    message = "Please select a task to edit."
                )

            } else {

                val editTaskDetail =
                    selectedTaskDetail?.takeIf { detail ->
                        detail.task.taskId
                            .trim()
                            .equals(
                                taskToEdit.taskId.trim(),
                                ignoreCase = true
                            )
                    }

                LaunchedEffect(taskToEdit.taskId) {
                    if (editTaskDetail == null) {
                        onLoadTaskDetail(taskToEdit)
                    }
                }

                if (editTaskDetail == null) {

                    WorkDeskLoadingView(
                        message = "Loading task details for editing..."
                    )

                } else {

                    WorkDeskEditTaskView(
                        task = taskToEdit,
                        detail = editTaskDetail,
                        extensionNumber = state.extension,
                        companyId =
                            if (taskToEdit.companyId > 0) {
                                taskToEdit.companyId
                            } else {
                                state.companyId
                            },
                        contacts = contacts,
                        templates = templates,
                        creators = creators,
                        isSaving = isEditingTask,
                        errorMessage = editTaskError,

                        onBack = {
                            selectedTask = null
                            workDeskScreen = WorkDeskScreen.Tasks
                        },

                        onSave = {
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

                            val cleanAssignees =
                                assignedExtensions
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                                    .distinctBy { it.lowercase() }

                            val cleanTeamLead =
                                teamLeadExtension
                                    .trim()
                                    .ifBlank {
                                        cleanAssignees
                                            .firstOrNull()
                                            .orEmpty()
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
                                    .filterNot { watcher ->
                                        watcher.equals(
                                            task.createdByExtension.trim(),
                                            ignoreCase = true
                                        )
                                    }
                                    .distinctBy { it.lowercase() }

                            val cleanChecklistItems =
                                checklistItems
                                    .mapIndexedNotNull { index, item ->

                                        val cleanChecklistTitle =
                                            item.title.trim()

                                        if (cleanChecklistTitle.isBlank()) {

                                            null

                                        } else {

                                            UpdateWorkTaskChecklistItemRequest(
                                                checklistItemId =
                                                    item.checklistItemId
                                                        ?.trim()
                                                        ?.ifBlank { null },

                                                title =
                                                    cleanChecklistTitle,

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

                            onUpdateTask(
                                task,
                                title.trim(),
                                description.trim(),
                                priority.trim().ifBlank { "Normal" },
                                dueDate?.trim()?.ifBlank { null },
                                requiresApproval,
                                cleanAssignees,
                                cleanTeamLead,
                                cleanWatchers,
                                cleanChecklistItems
                            )

                            /*
                             * Do not navigate away here.
                             *
                             * The update request is asynchronous. The parent
                             * should return to the Tasks screen only after
                             * the middleware confirms a successful update.
                             */
                        }
                    )
                }
            }
        }

        WorkDeskScreen.TaskDetail -> {
            selectedTask?.let { task ->

                if (selectedTaskDetail == null) {
                    WorkDeskLoadingView(
                        message = "Loading task details..."
                    )
                } else {
                    WorkDeskTaskDetailView(
                        task = task,
                        detail = selectedTaskDetail,
                        extensionNumber = state.extension,
                        contacts = contacts,
                        onBack = {
                            workDeskScreen = WorkDeskScreen.Tasks
                        },
                        onStartTask = onStartTask,
                        onHoldTask = onHoldTask,
                        onCompleteTask = onCompleteTask,
                        onUploadAttachment = onUploadAttachment,
                        onOpenComments = { selected ->
                            selectedTask = selected
                            workDeskScreen = WorkDeskScreen.Discussion
                        },
                        onCallTeamLead = onCallExtension,
                        onMessageTeamLead = onMessageExtension,
                        onCallAssignee = onCallExtension,
                        onToggleChecklistItem = onToggleChecklistItem,
                        onOpenAttachment = { fileUrl ->
                            try {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(fileUrl)
                                )

                                context.startActivity(intent)
                            } catch (ex: Exception) {
                                ex.printStackTrace()
                            }
                        },
                        onDownloadTaskReport = onDownloadTaskReport,
                        isReportDownloading = isDownloadingTaskReport
                    )
                }

            } ?: run {
                workDeskScreen = WorkDeskScreen.Tasks
            }
        }

        WorkDeskScreen.Approvals -> {
            WorkDeskApprovalsView(
                tasks = tasks,
                contacts = contacts,
                loading = loading,
                errorMessage = errorMessage,
                extensionNumber = state.extension,
                onBack = {
                    workDeskScreen = WorkDeskScreen.Dashboard
                },
                onOpenTask = { task ->
                    selectedTask = task
                    workDeskScreen = WorkDeskScreen.TaskDetail
                    onLoadTaskDetail(task)
                },
                onApproveTask = onApproveTask,
                onRejectTask = onRejectTask
            )
        }

        WorkDeskScreen.Discussion -> {
            selectedTask?.let { task ->
                WorkDeskTaskDiscussionView(
                    task = task,
                    comments = selectedTaskDetail?.comments.orEmpty(),
                    attachments = selectedTaskDetail?.attachments.orEmpty(),
                    assignees = selectedTaskDetail?.assignees.orEmpty(),
                    contacts = contacts,
                    extensionNumber = state.extension,
                    loading = loading,
                    errorMessage = errorMessage,
                    onBack = {
                        workDeskScreen = WorkDeskScreen.TaskDetail
                    },
                    onSendComment = onSendComment,
                    onSendReply = onSendWorkDeskReply,
                    onUploadAttachment = onUploadAttachment,
                    onOpenAttachment = onOpenWorkDeskAttachment,
                    onRefresh = { refreshTask ->
                        onRefreshTaskDetail(refreshTask)
                    }
                )
            } ?: run {
                workDeskScreen = WorkDeskScreen.Tasks
            }
        }

        WorkDeskScreen.Team -> {
            WorkDeskTeamView(
                contacts = contacts.filter {
                    it.canUseWorkDesk &&
                            it.canViewPresence &&
                            it.isOnline
                },
                onBack = {
                    workDeskScreen = WorkDeskScreen.Dashboard
                },
                onCallExtension = onCallExtension,
                onMessageExtension = onMessageExtension
            )
        }
    }
}

@Composable
fun WorkDeskDashboardView(
    extensionNumber: String,
    userName: String = "User",
    openTasks: Int,
    pendingApprovals: Int,
    dueToday: Int,
    teamOnline: Int,
    recentActivities: List<WorkTaskActivityDto>,
    contacts: List<ContactUi>,
    onBack: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenApprovals: () -> Unit,
    onCreateTask: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenReports: () -> Unit,
    companyName: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .auroraFullCanvas()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WorkDeskTopBar(
                    title = "SIPCore WorkDesk",
                    subtitle = "Ext. $extensionNumber • Command Center",
                    onBack = onBack,
                    modifier = Modifier.auroraStaggerIn(0)
                )
            }

            item {
                WorkDeskHeroCard(
                    userName = workDeskCleanName(userName, extensionNumber),
                    openTasks = openTasks,
                    extensionNumber = extensionNumber,
                    companyName = companyName,
                    pendingApprovals = pendingApprovals,
                    dueToday = dueToday,
                    modifier = Modifier.auroraStaggerIn(1)
                )
            }

            item {
                WorkDeskQuickActions(
                    onCreateTask = onCreateTask,
                    onOpenTasks = onOpenTasks,
                    onOpenApprovals = onOpenApprovals,
                    onOpenTeam = onOpenTeam,
                    modifier = Modifier.auroraStaggerIn(2)
                )
            }

            item {
                WorkDeskLiveTeamCard(
                    onlineCount = teamOnline,
                    onOpenTeam = onOpenTeam,
                    modifier = Modifier.auroraStaggerIn(3)
                )
            }

            item {
                WorkDeskRecentActivityCard(
                    activities = recentActivities,
                    contacts = contacts,
                    modifier = Modifier.auroraStaggerIn(4)
                )
            }
        }

        // Gradient Floating Create Task FAB
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 20.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = AuroraPalette.Cyan,
                    spotColor = AuroraPalette.Violet
                )
                .clip(RoundedCornerShape(18.dp))
                .background(AuroraPalette.BrandGradient)
                .auroraBounceClick { onCreateTask() }
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Add, contentDescription = "Create Task", tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("New Task", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}


@Composable
private fun WorkDeskLiveTeamCard(
    onlineCount: Int,
    onOpenTeam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenTeam() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B).copy(alpha = 0.75f)
        ),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SIPCoreColors.Success.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.WifiTethering,
                    contentDescription = "Team Online",
                    tint = SIPCoreColors.Success
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Team Activity Live",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "$onlineCount WorkDesk contacts online now",
                    color = Color.White.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun WorkDeskTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        AuroraTopIconButton(
            icon = Icons.Default.ArrowBack,
            contentDescription = "Back",
            onClick = onBack
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = AuroraPalette.Cyan.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
@Composable
private fun WorkDeskHeroCard(
    userName: String,
    openTasks: Int,
    extensionNumber: String,
    companyName: String,
    pendingApprovals: Int,
    dueToday: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = AuroraPalette.Violet,
                spotColor = AuroraPalette.Cyan
            )
            .clip(RoundedCornerShape(28.dp))
            .background(AuroraPalette.PrimaryCardGradient)
            .drawBehind {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = size.height * 0.85f,
                    center = Offset(size.width * 0.94f, size.height * 0.08f)
                )
                drawCircle(
                    color = AuroraPalette.Cyan.copy(alpha = 0.14f),
                    radius = size.height * 0.50f,
                    center = Offset(size.width * 0.10f, size.height * 0.95f)
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, $userName",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = companyName.ifBlank { "Enterprise Workspace" },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                AuroraGlassChip(
                    text = "Ext. $extensionNumber",
                    accent = AuroraPalette.Mint,
                    showDot = true
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            val totalVolume = openTasks + pendingApprovals + dueToday
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuroraDonutChart(
                    slices = listOf(
                        AuroraChartSlice("Open", openTasks.toFloat(), AuroraColors.Cyan),
                        AuroraChartSlice("Approvals", pendingApprovals.toFloat(), AuroraColors.Amber),
                        AuroraChartSlice("Overdue", dueToday.toFloat(), AuroraColors.Rose)
                    ),
                    centerValue = totalVolume.toString(),
                    centerLabel = "ACTIVE",
                    size = 104.dp,
                    strokeWidth = 10.dp,
                    darkSurface = true
                )
            }
        }
    }
}
@Composable
private fun WorkDeskMetric(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WorkDeskQuickActions(
    onCreateTask: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenApprovals: () -> Unit,
    onOpenTeam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "Quick Actions",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WorkDeskActionButton(
                title = "New Task",
                icon = Icons.Default.AddTask,
                accentColor = AuroraColors.Cyan,
                onClick = onCreateTask,
                modifier = Modifier.weight(1f)
            )

            WorkDeskActionButton(
                title = "Tasks",
                icon = Icons.Default.Assignment,
                accentColor = AuroraColors.ElectricBlue,
                onClick = onOpenTasks,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WorkDeskActionButton(
                title = "Approvals",
                icon = Icons.Default.Verified,
                accentColor = AuroraColors.Violet,
                onClick = onOpenApprovals,
                modifier = Modifier.weight(1f)
            )

            WorkDeskActionButton(
                title = "Team",
                icon = Icons.Default.Groups,
                accentColor = AuroraColors.Mint,
                onClick = onOpenTeam,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WorkDeskActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color = AuroraColors.Cyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(98.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1E293B).copy(alpha = 0.75f)
        ),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun WorkDeskRecentActivityCard(
    activities: List<WorkTaskActivityDto>,
    contacts: List<ContactUi>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Recent Activity",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (activities.isEmpty()) {
                WorkDeskActivityItem("No recent activity yet")
            } else {
                activities.forEach { activity ->
                    val actor =
                        workDeskHomeDisplayName(
                            activity.actorExtension,
                            contacts
                        )

                    val companyLine =
                        workDeskHomeCompanyLine(
                            activity.actorExtension,
                            contacts
                        )

                    WorkDeskActivityItem(
                        text = "${activity.activityText.ifBlank { activity.activityType }} • $actor",
                        subText = companyLine
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkDeskActivityItem(
    text: String,
    subText: String = ""
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.padding(vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(SIPCoreColors.Primary)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = text,
                color = Color.White.copy(alpha = 0.76f),
                style = MaterialTheme.typography.bodySmall
            )

            if (subText.isNotBlank()) {
                Text(
                    text = subText,
                    color = Color.White.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun WorkDeskLoadingView(
    message: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.DarkBlue)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = SIPCoreColors.Primary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = message,
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskTeamView(
    contacts: List<ContactUi>,
    onBack: () -> Unit,
    onCallExtension: (String) -> Unit,
    onMessageExtension: (String) -> Unit
) {
    val myCompanyContacts =
        contacts
            .filter { !it.isExternal }
            .sortedBy { it.displayName }

    val externalContacts =
        contacts
            .filter { it.isExternal }
            .groupBy {
                it.companyName.ifBlank { "External Company" }
            }
            .toSortedMap()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.DarkBlue)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                WorkDeskTopBar(
                    title = "WorkDesk Team",
                    subtitle = "${contacts.size} WorkDesk contacts",
                    onBack = onBack
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            if (contacts.isEmpty()) {
                item {
                    Text(
                        text = "No WorkDesk contacts available.",
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
            }

            if (myCompanyContacts.isNotEmpty()) {
                item {
                    WorkDeskTeamSectionTitle("My Company")
                }

                items(myCompanyContacts) { contact ->
                    WorkDeskTeamMemberRow(
                        contact = contact,
                        onCallExtension = onCallExtension,
                        onMessageExtension = onMessageExtension
                    )
                }
            }

            externalContacts.forEach { (companyName, companyContacts) ->
                item {
                    WorkDeskTeamSectionTitle(companyName)
                }

                items(companyContacts.sortedBy { it.displayName }) { contact ->
                    WorkDeskTeamMemberRow(
                        contact = contact,
                        onCallExtension = onCallExtension,
                        onMessageExtension = onMessageExtension
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkDeskTeamSectionTitle(
    title: String
) {
    Text(
        text = title,
        color = Color.White.copy(alpha = 0.72f),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
    )
}

@Composable
private fun WorkDeskTeamMemberRow(
    contact: ContactUi,
    onCallExtension: (String) -> Unit,
    onMessageExtension: (String) -> Unit
) {
    val isOnline =
        contact.canViewPresence &&
                contact.isOnline

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOnline) {
                            SIPCoreColors.Success.copy(alpha = 0.18f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (contact.isExternal) Icons.Default.Business else Icons.Default.Person,
                    contentDescription = null,
                    tint =
                        if (isOnline) {
                            SIPCoreColors.Success
                        } else {
                            Color.White.copy(alpha = 0.60f)
                        }
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = workDeskContactDisplayName(contact),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (contact.companyName.isNotBlank()) {
                    Text(
                        text =
                            if (contact.isExternal) {
                                "${contact.companyName} • External"
                            } else {
                                contact.companyName
                            },
                        color = Color.White.copy(alpha = 0.50f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Text(
                    text =
                        when {
                            !contact.canViewPresence -> "Presence hidden"
                            contact.isOnline -> "Online"
                            else -> "Offline"
                        },
                    color =
                        if (isOnline) {
                            SIPCoreColors.Success
                        } else {
                            Color.White.copy(alpha = 0.62f)
                        },
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (contact.canCall) {
                IconButton(
                    onClick = {
                        onCallExtension(contact.extension)
                    }
                ) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = "Call",
                        tint = Color(0xFF22C55E)
                    )
                }
            }

            if (contact.canMessage) {
                IconButton(
                    onClick = {
                        onMessageExtension(contact.extension)
                    }
                ) {
                    Icon(
                        Icons.Default.Message,
                        contentDescription = "Message",
                        tint = SIPCoreColors.Primary
                    )
                }
            }
        }
    }
}

private fun workDeskFindContact(
    extension: String,
    contacts: List<ContactUi>
): ContactUi? {
    val clean =
        extension.trim()

    if (clean.isBlank()) {
        return null
    }

    return contacts.firstOrNull {
        it.extension.trim()
            .equals(clean, ignoreCase = true)
    }
}

private fun workDeskContactDisplayName(
    contact: ContactUi
): String {
    val cleanExtension =
        contact.extension.trim()

    val cleanName =
        contact.displayName
            .replace("(${contact.extension})", "")
            .replace("($cleanExtension)", "")
            .trim()
            .ifBlank { cleanExtension }

    return "$cleanName ($cleanExtension)"
}

private fun workDeskCleanName(
    name: String,
    extension: String
): String {
    val cleanExtension =
        extension.trim()

    return name
        .replace("($cleanExtension)", "")
        .trim()
        .ifBlank { cleanExtension }
}

private fun workDeskHomeDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val clean =
        extension.trim()

    if (clean.isBlank()) {
        return "Unknown"
    }

    val contact =
        workDeskFindContact(
            clean,
            contacts
        )

    return if (contact != null) {
        workDeskContactDisplayName(contact)
    } else {
        clean
    }
}

private fun workDeskHomeCompanyLine(
    extension: String,
    contacts: List<ContactUi>
): String {
    val contact =
        workDeskFindContact(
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