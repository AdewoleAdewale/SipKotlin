package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WorkDeskTaskDetailView(
    task: WorkTaskDto,
    detail: WorkTaskDetailResponse?,
    extensionNumber: String,
    contacts: List<ContactUi>,
    onBack: () -> Unit,
    onStartTask: (WorkTaskDto) -> Unit,
    onHoldTask: (WorkTaskDto) -> Unit,
    onCompleteTask: (WorkTaskDto) -> Unit,
    onUploadAttachment: (WorkTaskDto) -> Unit,
    onOpenComments: (WorkTaskDto) -> Unit,
    onCallTeamLead: (String) -> Unit,
    onMessageTeamLead: (String) -> Unit,
    onCallAssignee: (String) -> Unit,
    onToggleChecklistItem: (
        task: WorkTaskDto,
        checklistItem: WorkTaskChecklistItemDto,
        completed: Boolean
    ) -> Unit,
    onOpenAttachment: (String) -> Unit,
    isReportDownloading: Boolean = false,
    onDownloadTaskReport: (WorkTaskDto) -> Unit,
) {
    val displayTask = detail?.task ?: task
    val activity = LocalContext.current as? MainActivity
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var broadcastMessage by remember { mutableStateOf("") }
    var broadcastSending by remember { mutableStateOf(false) }
    var broadcastError by remember { mutableStateOf("") }

    /*
     * Call Assignees now creates a real SIPCore meeting using the same
     * meeting options available from the Meetings module.
     */
    var showAssigneeMeetingDialog by remember { mutableStateOf(false) }
    var assigneeMeetingCreating by remember { mutableStateOf(false) }
    var assigneeMeetingError by remember { mutableStateOf("") }
    var assigneeMeetingRecorded by remember { mutableStateOf(false) }
    var assigneeMeetingAiEnabled by remember { mutableStateOf(false) }
    var assigneeMeetingPublicLink by remember { mutableStateOf(true) }
    var assigneeMeetingRequireGuestApproval by remember { mutableStateOf(false) }

    val resolvedTeamLeadExtension =
        displayTask.teamLeadExtension.ifBlank {
            detail?.assignees
                ?.firstOrNull()
                ?.extensionNumber
                .orEmpty()
        }

    val resolvedDisplayTask =
        displayTask.copy(
            teamLeadExtension = resolvedTeamLeadExtension
        )

    val isTaskClosed =
        resolvedDisplayTask.status.equals("Completed", true) ||
                resolvedDisplayTask.status.equals("Done", true) ||
                resolvedDisplayTask.status.equals("Closed", true) ||
                resolvedDisplayTask.approvalStatus.equals("Approved", true)

    val hasDueDate = workDeskHasDueDate(resolvedDisplayTask)

    val statusColor = workDeskStatusColor(resolvedDisplayTask.status)
    val priorityColor = workDeskPriorityColor(resolvedDisplayTask.priority)
    val progress = workDeskProgress(resolvedDisplayTask.status)

    val isTeamLead =
        resolvedDisplayTask.teamLeadExtension.trim()
            .equals(extensionNumber.trim(), ignoreCase = true)

    if (detail == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SIPCoreColors.DarkBlue),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = SIPCoreColors.Primary
            )
        }
        return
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            WorkDeskDetailHeader(
                title = "Task Details",
                subtitle = "Extension $extensionNumber",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(18.dp))

            WorkDeskTaskHeroCard(
                task = resolvedDisplayTask,
                contacts = contacts,
                statusColor = statusColor,
                priorityColor = priorityColor,
                progress = progress
            )

            Spacer(modifier = Modifier.height(16.dp))

            val isCreator =
                resolvedDisplayTask.createdByExtension.trim()
                    .equals(extensionNumber.trim(), ignoreCase = true)

            val isApproved =
                resolvedDisplayTask.approvalStatus.equals("Approved", true)

            val isCompleted =
                resolvedDisplayTask.status.equals("Completed", true) ||
                        resolvedDisplayTask.status.equals("Done", true) ||
                        resolvedDisplayTask.status.equals("Closed", true)

            val canDownloadReport =
                isCreator &&
                        !resolvedDisplayTask.reportDownloaded &&
                        (
                                if (resolvedDisplayTask.requiresApproval) {
                                    isApproved
                                } else {
                                    isCompleted
                                }
                                )

            WorkDeskActionSection(
                task = resolvedDisplayTask,
                isTeamLead = isTeamLead,
                isTaskClosed = isTaskClosed,
                hasDueDate = hasDueDate,
                canDownloadReport = canDownloadReport,
                isReportDownloaded = resolvedDisplayTask.reportDownloaded,
                isReportDownloading = isReportDownloading,
                onStartTask = onStartTask,
                onHoldTask = onHoldTask,
                onCompleteTask = onCompleteTask,
                onUploadAttachment = onUploadAttachment,
                onOpenComments = onOpenComments,
                onDownloadTaskReport = onDownloadTaskReport
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskAssigneeCommunicationSection(
                task = resolvedDisplayTask,
                assignees = detail.assignees,
                currentExtension = extensionNumber,
                meetingLoading = assigneeMeetingCreating,
                onCallAssignees = {
                    assigneeMeetingError = ""
                    assigneeMeetingRecorded = false
                    assigneeMeetingAiEnabled = false
                    assigneeMeetingPublicLink = true
                    assigneeMeetingRequireGuestApproval = false
                    showAssigneeMeetingDialog = true
                },
                onBroadcastAssignees = {
                    broadcastError = ""
                    broadcastMessage = ""
                    showBroadcastDialog = true
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskInfoSection(
                task = resolvedDisplayTask,
                contacts = contacts
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskAssigneesSection(
                assignees = detail.assignees,
                contacts = contacts,
                onCallAssignee = onCallAssignee
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCommunicationSection(
                teamLeadExtension = resolvedDisplayTask.teamLeadExtension,
                contacts = contacts,
                onCallTeamLead = onCallTeamLead,
                onMessageTeamLead = onMessageTeamLead
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCommentsPreviewSection(
                comments = detail.comments,
                contacts = contacts,
                onOpenComments = {
                    onOpenComments(resolvedDisplayTask)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskAttachmentsSection(
                attachments = detail.attachments,
                contacts = contacts,
                onOpenAttachment = onOpenAttachment
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskChecklistSection(
                task = resolvedDisplayTask,
                checklist = detail.checklist,
                isTaskClosed = isTaskClosed,
                onToggleChecklistItem = onToggleChecklistItem
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskWatchersSection(
                watchers = detail.watchers,
                contacts = contacts
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskTimelineSection(
                task = resolvedDisplayTask,
                activities = detail.activities,
                contacts = contacts
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAssigneeMeetingDialog) {
        val assigneeRecipients =
            detail.assignees
                .map { it.extensionNumber.trim() }
                .filter { it.isNotBlank() }
                .filterNot {
                    it.equals(
                        extensionNumber.trim(),
                        ignoreCase = true
                    )
                }
                .distinctBy { it.lowercase() }

        AlertDialog(
            onDismissRequest = {
                if (!assigneeMeetingCreating) {
                    showAssigneeMeetingDialog = false
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            },
            title = {
                Text(
                    text = "Start Assignee Meeting",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(
                            rememberScrollState()
                        )
                ) {
                    Text(
                        text =
                            "Task Meeting: ${
                                resolvedDisplayTask.title
                                    .trim()
                                    .ifBlank { "WorkDesk Task" }
                            }",
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(
                        modifier = Modifier.height(6.dp)
                    )

                    Text(
                        text =
                            "${assigneeRecipients.size} SIPCore participant${
                                if (assigneeRecipients.size == 1) "" else "s"
                            } will be invited.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (assigneeRecipients.isNotEmpty()) {
                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        assigneeRecipients.forEach { recipient ->
                            Text(
                                text =
                                    "• ${
                                        workDeskDisplayName(
                                            recipient,
                                            contacts
                                        )
                                    }",
                                style =
                                    MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    Text(
                        text = "Meeting options",
                        fontWeight = FontWeight.Bold,
                        style =
                            MaterialTheme.typography.titleSmall
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    WorkDeskMeetingOptionRow(
                        checked = assigneeMeetingRecorded,
                        title = "Record meeting",
                        subtitle =
                            "Enable meeting recording.",
                        enabled = !assigneeMeetingCreating,
                        onCheckedChange = {
                            assigneeMeetingRecorded = it
                        }
                    )

                    WorkDeskMeetingOptionRow(
                        checked = assigneeMeetingAiEnabled,
                        title = "SIPCore AI Notetaker",
                        subtitle =
                            "Allow SIPCore AI to join the live meeting and prepare notes.",
                        enabled = !assigneeMeetingCreating,
                        onCheckedChange = {
                            assigneeMeetingAiEnabled = it
                        }
                    )

                    WorkDeskMeetingOptionRow(
                        checked = assigneeMeetingPublicLink,
                        title = "Public meeting link",
                        subtitle =
                            "Generate a meet.sipcore.org link that can be copied or shared.",
                        enabled = !assigneeMeetingCreating,
                        onCheckedChange = { enabled ->
                            assigneeMeetingPublicLink = enabled

                            if (!enabled) {
                                assigneeMeetingRequireGuestApproval =
                                    false
                            }
                        }
                    )

                    WorkDeskMeetingOptionRow(
                        checked =
                            assigneeMeetingRequireGuestApproval,
                        title = "Require guest approval",
                        subtitle =
                            "Public guests must be approved before receiving room access.",
                        enabled =
                            !assigneeMeetingCreating &&
                                    assigneeMeetingPublicLink,
                        onCheckedChange = {
                            assigneeMeetingRequireGuestApproval = it
                        }
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text =
                            "This is an instant meeting. SIPCore assignees use their existing extensions, and the middleware resolves their registered email addresses for meeting notifications.",
                        style =
                            MaterialTheme.typography.labelSmall,
                        color =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (assigneeMeetingError.isNotBlank()) {
                        Spacer(
                            modifier = Modifier.height(10.dp)
                        )

                        Text(
                            text = assigneeMeetingError,
                            color =
                                MaterialTheme.colorScheme.error,
                            style =
                                MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled =
                        !assigneeMeetingCreating &&
                                assigneeRecipients.isNotEmpty(),
                    onClick = {
                        assigneeMeetingCreating = true
                        assigneeMeetingError = ""

                        activity
                            ?.startWorkDeskAssigneeMeeting(
                                task = resolvedDisplayTask,
                                assignees = detail.assignees,
                                isRecorded =
                                    assigneeMeetingRecorded,
                                allowGuestJoin =
                                    assigneeMeetingPublicLink,
                                requireGuestApproval =
                                    assigneeMeetingRequireGuestApproval,
                                enableAiNotetaker =
                                    assigneeMeetingAiEnabled
                            ) { success, resultMessage ->
                                assigneeMeetingCreating = false

                                if (success) {
                                    showAssigneeMeetingDialog = false
                                } else {
                                    assigneeMeetingError =
                                        resultMessage
                                }
                            }
                            ?: run {
                                assigneeMeetingCreating = false
                                assigneeMeetingError =
                                    "Unable to access the application activity."
                            }
                    }
                ) {
                    if (assigneeMeetingCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )

                        Spacer(
                            modifier = Modifier.width(8.dp)
                        )
                    }

                    Text(
                        text =
                            if (assigneeMeetingCreating) {
                                "Creating..."
                            } else {
                                "Start Meeting"
                            }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !assigneeMeetingCreating,
                    onClick = {
                        showAssigneeMeetingDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBroadcastDialog) {
        val recipients =
            detail.assignees
                .map { it.extensionNumber.trim() }
                .filter { it.isNotBlank() }
                .filterNot {
                    it.equals(
                        extensionNumber.trim(),
                        ignoreCase = true
                    )
                }
                .distinctBy { it.lowercase() }

        AlertDialog(
            onDismissRequest = {
                if (!broadcastSending) {
                    showBroadcastDialog = false
                }
            },
            icon = {
                Icon(
                    Icons.Default.Campaign,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            },
            title = {
                Text(
                    text = "Broadcast to Assignees",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "${recipients.size} recipient${if (recipients.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    recipients.forEach { recipient ->
                        Text(
                            text = "• ${workDeskDisplayName(recipient, contacts)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = broadcastMessage,
                        onValueChange = {
                            broadcastMessage = it
                            broadcastError = ""
                        },
                        label = {
                            Text("Message")
                        },
                        placeholder = {
                            Text("Enter the message for all assignees")
                        },
                        minLines = 4,
                        maxLines = 8,
                        enabled = !broadcastSending,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (broadcastError.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = broadcastError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled =
                        !broadcastSending &&
                                broadcastMessage.trim().isNotBlank() &&
                                recipients.isNotEmpty(),
                    onClick = {
                        val cleanMessage = broadcastMessage.trim()

                        if (cleanMessage.isBlank()) {
                            broadcastError = "Enter a message."
                            return@Button
                        }

                        broadcastSending = true
                        broadcastError = ""

                        activity?.sendWorkDeskAssigneeBroadcast(
                            task = resolvedDisplayTask,
                            assignees = detail.assignees,
                            message = cleanMessage
                        ) { success, resultMessage ->
                            broadcastSending = false

                            if (success) {
                                showBroadcastDialog = false
                                broadcastMessage = ""
                            } else {
                                broadcastError = resultMessage
                            }
                        } ?: run {
                            broadcastSending = false
                            broadcastError = "Unable to access the application activity."
                        }
                    }
                ) {
                    if (broadcastSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Text(
                        if (broadcastSending) {
                            "Sending..."
                        } else {
                            "Send Broadcast"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !broadcastSending,
                    onClick = {
                        showBroadcastDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

}

@Composable
private fun WorkDeskTaskHeroCard(
    task: WorkTaskDto,
    contacts: List<ContactUi>,
    statusColor: Color,
    priorityColor: Color,
    progress: Float
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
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
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Created by ${
                            workDeskDisplayName(
                                task.createdByExtension,
                                contacts
                            )
                        }",
                        color = Color.White.copy(alpha = 0.62f),
                        style = MaterialTheme.typography.bodySmall
                    )

                    val creatorCompany =
                        workDeskCompanyLine(
                            task.createdByExtension,
                            contacts
                        )

                    if (creatorCompany.isNotBlank()) {
                        Text(
                            text = creatorCompany,
                            color = Color.White.copy(alpha = 0.48f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = task.description?.ifBlank { "No description provided." }
                    ?: "No description provided.",
                color = Color.White.copy(alpha = 0.76f),
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkDeskDetailChip(task.status, statusColor)
                WorkDeskDetailChip(task.priority, priorityColor)

                if (task.requiresApproval) {
                    WorkDeskDetailChip(
                        task.approvalStatus,
                        Color(0xFFA855F7)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = statusColor,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${(progress * 100).toInt()}% Progress",
                color = Color.White.copy(alpha = 0.64f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun WorkDeskDetailHeader(
    title: String,
    subtitle: String,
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

        Column {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskInfoSection(
    task: WorkTaskDto,
    contacts: List<ContactUi>
) {
    WorkDeskCollapsibleSectionCard(
        title = "Task Information",
        initiallyExpanded = false
    ) {
        WorkDeskInfoRow(
            icon = Icons.Default.Business,
            label = "Workspace",
            value = "SIPCore WorkDesk"
        )

        WorkDeskPersonInfoRow(
            icon = Icons.Default.Person,
            label = "Created By",
            extension = task.createdByExtension,
            contacts = contacts
        )

        WorkDeskPersonInfoRow(
            icon = Icons.Default.SupervisorAccount,
            label = "Team Lead",
            extension = task.teamLeadExtension,
            contacts = contacts
        )

        WorkDeskInfoRow(
            icon = Icons.Default.Schedule,
            label = "Due Date",
            value = task.dueDate ?: "No Due Date"
        )

        WorkDeskInfoRow(
            icon = Icons.Default.Update,
            label = "Updated",
            value = task.updatedAt.ifBlank { "Not Updated" }
        )
    }
}

@Composable
private fun WorkDeskAssigneesSection(
    assignees: List<WorkTaskAssigneeDto>,
    contacts: List<ContactUi>,
    onCallAssignee: (String) -> Unit
) {
    WorkDeskCollapsibleSectionCard(
        title = "Assignees",
        initiallyExpanded = false
    ) {
        if (assignees.isEmpty()) {
            Text(
                text = "No assignees found.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            assignees.forEach { assignee ->
                val roleText =
                    when {
                        assignee.status.equals("Creator", true) -> "Creator"
                        assignee.canCloseTask -> "Team Lead"
                        else -> "Contributor"
                    }

                val companyLine =
                    workDeskCompanyLine(
                        assignee.extensionNumber,
                        contacts
                    )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 7.dp)
                ) {
                    Icon(
                        if (assignee.canCloseTask) Icons.Default.EmojiEvents else Icons.Default.Person,
                        contentDescription = null,
                        tint = if (assignee.canCloseTask) Color(0xFFFACC15) else SIPCoreColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = workDeskDisplayName(
                                assignee.extensionNumber,
                                contacts
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (companyLine.isNotBlank()) {
                            Text(
                                text = companyLine,
                                color = Color.White.copy(alpha = 0.45f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = roleText,
                                color = Color.White.copy(alpha = 0.55f),
                                style = MaterialTheme.typography.labelSmall
                            )

                            if (assignee.canCloseTask) {
                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    color = Color(0xFFFACC15).copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "LEAD",
                                        color = Color(0xFFFACC15),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    val assigneeContact =
                        workDeskFindContact(
                            assignee.extensionNumber,
                            contacts
                        )

                    if (assigneeContact?.canCall != false) {
                        IconButton(
                            onClick = {
                                onCallAssignee(assignee.extensionNumber)
                            }
                        ) {
                            Icon(
                                Icons.Default.Call,
                                contentDescription = "Call assignee",
                                tint = Color(0xFF22C55E)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkDeskAssigneeCommunicationSection(
    task: WorkTaskDto,
    assignees: List<WorkTaskAssigneeDto>,
    currentExtension: String,
    meetingLoading: Boolean,
    onCallAssignees: () -> Unit,
    onBroadcastAssignees: () -> Unit
) {
    val recipients =
        assignees
            .map { it.extensionNumber.trim() }
            .filter { it.isNotBlank() }
            .filterNot {
                it.equals(
                    currentExtension.trim(),
                    ignoreCase = true
                )
            }
            .distinctBy { it.lowercase() }

    WorkDeskCollapsibleSectionCard(
        title = "Assignee Communication",
        initiallyExpanded = true
    ) {
        Text(
            text =
                if (recipients.isEmpty()) {
                    "There are no other assignees available."
                } else {
                    "Start an instant meeting or send one message to all ${recipients.size} assignee${if (recipients.size == 1) "" else "s"}."
                },
            color = Color.White.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WorkDeskActionButton(
                title =
                    if (meetingLoading) {
                        "Starting..."
                    } else {
                        "Call Assignees"
                    },
                icon = Icons.Default.Groups,
                color = Color(0xFF22C55E),
                modifier = Modifier.weight(1f),
                onClick = onCallAssignees
            )

            WorkDeskActionButton(
                title = "Broadcast",
                icon = Icons.Default.Campaign,
                color = SIPCoreColors.Primary,
                modifier = Modifier.weight(1f),
                onClick = onBroadcastAssignees
            )
        }

        if (recipients.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Add at least one other assignee to use these actions.",
                color = Color(0xFFFACC15),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}


@Composable
private fun WorkDeskMeetingOptionRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme.surfaceVariant
                        .copy(alpha = 0.45f)
            ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) {
                    onCheckedChange(!checked)
                }
                .padding(
                    horizontal = 10.dp,
                    vertical = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                colors =
                    CheckboxDefaults.colors(
                        checkedColor =
                            SIPCoreColors.Primary
                    )
            )

            Spacer(
                modifier = Modifier.width(6.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontWeight =
                        FontWeight.SemiBold,
                    style =
                        MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = subtitle,
                    style =
                        MaterialTheme.typography.labelSmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WorkDeskActionSection(
    task: WorkTaskDto,
    isTeamLead: Boolean,
    isTaskClosed: Boolean,
    hasDueDate: Boolean,
    canDownloadReport: Boolean,
    isReportDownloaded: Boolean,
    isReportDownloading: Boolean,
    onStartTask: (WorkTaskDto) -> Unit,
    onHoldTask: (WorkTaskDto) -> Unit,
    onCompleteTask: (WorkTaskDto) -> Unit,
    onUploadAttachment: (WorkTaskDto) -> Unit,
    onOpenComments: (WorkTaskDto) -> Unit,
    onDownloadTaskReport: (WorkTaskDto) -> Unit,
) {
    val disableWorkflowActions =
        isTaskClosed || !hasDueDate

    WorkDeskCollapsibleSectionCard(
        title = "Actions",
        initiallyExpanded = true
    ) {
        if (!hasDueDate && !isTaskClosed) {
            Text(
                text = "Start, Hold, and Done are disabled because this task has no due date.",
                color = Color(0xFFFACC15),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (disableWorkflowActions) {
                WorkDeskDisabledActionButton(
                    title = "Start",
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f)
                )
            } else {
                WorkDeskActionButton(
                    title = "Start",
                    icon = Icons.Default.PlayArrow,
                    color = Color(0xFF3B82F6),
                    modifier = Modifier.weight(1f),
                    onClick = { onStartTask(task) }
                )
            }

            if (disableWorkflowActions) {
                WorkDeskDisabledActionButton(
                    title = "Hold",
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f)
                )
            } else {
                WorkDeskActionButton(
                    title = "Hold",
                    icon = Icons.Default.Pause,
                    color = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f),
                    onClick = { onHoldTask(task) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (disableWorkflowActions || !isTeamLead) {
                WorkDeskDisabledActionButton(
                    title = "Done",
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f)
                )
            } else {
                WorkDeskActionButton(
                    title = "Done",
                    icon = Icons.Default.Check,
                    color = Color(0xFF22C55E),
                    modifier = Modifier.weight(1f),
                    onClick = { onCompleteTask(task) }
                )
            }

            if (isTaskClosed) {
                WorkDeskDisabledActionButton(
                    title = "Upload",
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f)
                )
            } else {
                WorkDeskActionButton(
                    title = "Upload",
                    icon = Icons.Default.AttachFile,
                    color = SIPCoreColors.Primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onUploadAttachment(task) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        WorkDeskActionButton(
            title = "Open Discussion",
            icon = Icons.Default.ChatBubbleOutline,
            color = Color(0xFFA855F7),
            modifier = Modifier.fillMaxWidth(),
            onClick = { onOpenComments(task) }
        )

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isReportDownloading -> {
                WorkDeskDisabledActionButton(
                    title = "Downloading...",
                    icon = Icons.Default.HourglassTop,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            isReportDownloaded -> {
                WorkDeskDisabledActionButton(
                    title = "Report Downloaded",
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            canDownloadReport -> {
                WorkDeskActionButton(
                    title = "Download Task Report",
                    icon = Icons.Default.PictureAsPdf,
                    color = Color(0xFF22C55E),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onDownloadTaskReport(task)
                    }
                )
            }
        }
    }
}

@Composable
private fun WorkDeskCommunicationSection(
    teamLeadExtension: String,
    contacts: List<ContactUi>,
    onCallTeamLead: (String) -> Unit,
    onMessageTeamLead: (String) -> Unit
) {
    WorkDeskCollapsibleSectionCard(
        title = "Team Communication",
        initiallyExpanded = false
    ) {
        if (teamLeadExtension.isBlank()) {
            Text(
                text = "No team lead assigned to this task.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            val teamLeadContact =
                workDeskFindContact(
                    teamLeadExtension,
                    contacts
                )

            Text(
                text = workDeskDisplayName(teamLeadExtension, contacts),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )

            val teamLeadCompanyLine =
                workDeskCompanyLine(teamLeadExtension, contacts)

            if (teamLeadCompanyLine.isNotBlank()) {
                Text(
                    text = teamLeadCompanyLine,
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (teamLeadContact?.canCall != false) {
                    WorkDeskActionButton(
                        title = "Call",
                        icon = Icons.Default.Call,
                        color = Color(0xFF22C55E),
                        modifier = Modifier.weight(1f),
                        onClick = { onCallTeamLead(teamLeadExtension) }
                    )
                }

                if (teamLeadContact?.canMessage != false) {
                    WorkDeskActionButton(
                        title = "Message",
                        icon = Icons.Default.Message,
                        color = SIPCoreColors.Primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onMessageTeamLead(teamLeadExtension) }
                    )
                }
            }

            if (teamLeadContact?.canCall == false &&
                teamLeadContact.canMessage == false
            ) {
                Text(
                    text = "Calling and messaging are not enabled for this related company.",
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun WorkDeskCommentsPreviewSection(
    comments: List<WorkTaskCommentDto>,
    contacts: List<ContactUi>,
    onOpenComments: () -> Unit
) {
    WorkDeskCollapsibleSectionCard(
        title = "Recent Comments",
        initiallyExpanded = false
    ) {
        if (comments.isEmpty()) {
            Text(
                text = "No comments yet.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            comments.take(3).forEach { comment ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp)
                ) {
                    Text(
                        text = comment.body.ifBlank { "No comment text" },
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "${workDeskDisplayName(comment.extensionNumber, contacts)} • ${comment.createdAt}",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelSmall
                    )

                    val companyLine =
                        workDeskCompanyLine(
                            comment.extensionNumber,
                            contacts
                        )

                    if (companyLine.isNotBlank()) {
                        Text(
                            text = companyLine,
                            color = Color.White.copy(alpha = 0.42f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        WorkDeskActionButton(
            title = "View All Comments",
            icon = Icons.Default.ChatBubbleOutline,
            color = Color(0xFFA855F7),
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenComments
        )
    }
}

@Composable
private fun WorkDeskAttachmentsSection(
    attachments: List<WorkTaskAttachmentDto>,
    contacts: List<ContactUi>,
    onOpenAttachment: (String) -> Unit
) {
    WorkDeskCollapsibleSectionCard(
        title = "Attachments",
        initiallyExpanded = false
    ) {
        if (attachments.isEmpty()) {
            Text(
                text = "No attachments uploaded.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            attachments.forEach { attachment ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (attachment.fileUrl.isNotBlank()) {
                                onOpenAttachment(attachment.fileUrl)
                            }
                        }
                        .padding(vertical = 7.dp)
                ) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = null,
                        tint = SIPCoreColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attachment.fileName.ifBlank { "Attachment" },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = "Uploaded by ${
                                workDeskDisplayName(
                                    attachment.uploadedByExtension,
                                    contacts
                                )
                            }",
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.labelSmall
                        )

                        val companyLine =
                            workDeskCompanyLine(
                                attachment.uploadedByExtension,
                                contacts
                            )

                        if (companyLine.isNotBlank()) {
                            Text(
                                text = companyLine,
                                color = Color.White.copy(alpha = 0.42f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        Text(
                            text = "Tap to open attachment",
                            color = SIPCoreColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Icon(
                        Icons.Default.OpenInNew,
                        contentDescription = "Open attachment",
                        tint = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkDeskChecklistSection(
    task: WorkTaskDto,
    checklist: List<WorkTaskChecklistItemDto>,
    isTaskClosed: Boolean,
    onToggleChecklistItem: (
        WorkTaskDto,
        WorkTaskChecklistItemDto,
        Boolean
    ) -> Unit
) {
    WorkDeskCollapsibleSectionCard(
        title = "Checklist",
        initiallyExpanded = false
    ) {
        if (checklist.isEmpty()) {
            Text(
                text = "No checklist items.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            checklist.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 7.dp)
                ) {
                    Checkbox(
                        checked = item.isCompleted,
                        enabled = !isTaskClosed,
                        onCheckedChange = { checked ->
                            if (!isTaskClosed) {
                                onToggleChecklistItem(task, item, checked)
                            }
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SIPCoreColors.Primary,
                            uncheckedColor = Color.White.copy(alpha = 0.55f),
                            checkmarkColor = Color.White,
                            disabledCheckedColor = Color.White.copy(alpha = 0.35f),
                            disabledUncheckedColor = Color.White.copy(alpha = 0.25f)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title.ifBlank { "Checklist item" },
                            color =
                                if (isTaskClosed) Color.White.copy(alpha = 0.55f)
                                else Color.White,
                            fontWeight =
                                if (item.isCompleted) FontWeight.Normal
                                else FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                color = Color.White.copy(alpha = 0.55f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        if (item.completedByExtension.isNotBlank()) {
                            Text(
                                text = "Completed by ${
                                    workDeskDisplayName(
                                        item.completedByExtension,
                                        contacts = emptyList()
                                    )
                                }",
                                color = Color.White.copy(alpha = 0.45f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkDeskWatchersSection(
    watchers: List<WorkTaskWatcherDto>,
    contacts: List<ContactUi>
) {
    WorkDeskCollapsibleSectionCard(
        title = "Watchers",
        initiallyExpanded = false
    ) {
        if (watchers.isEmpty()) {
            Text(
                text = "No watchers.",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            watchers.forEach { watcher ->
                Column(
                    modifier = Modifier.padding(vertical = 7.dp)
                ) {
                    WorkDeskInfoRow(
                        icon = Icons.Default.Visibility,
                        label = workDeskDisplayName(
                            watcher.extensionNumber,
                            contacts
                        ),
                        value =
                            if (watcher.isActive) {
                                "Watching"
                            } else {
                                "Inactive"
                            }
                    )

                    val companyLine =
                        workDeskCompanyLine(
                            watcher.extensionNumber,
                            contacts
                        )

                    if (companyLine.isNotBlank()) {
                        Text(
                            text = companyLine,
                            color = Color.White.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkDeskTimelineSection(
    task: WorkTaskDto,
    activities: List<WorkTaskActivityDto>,
    contacts: List<ContactUi>
) {
    WorkDeskCollapsibleSectionCard(
        title = "Timeline",
        initiallyExpanded = false
    ) {
        WorkDeskTimelineItem(
            icon = Icons.Default.AddCircle,
            title = "Task Created",
            subtitle = task.createdAt.ifBlank { "No creation time" }
        )

        WorkDeskTimelineItem(
            icon = Icons.Default.Update,
            title = "Last Updated",
            subtitle = task.updatedAt.ifBlank { "No update time" }
        )

        if (task.completedAt != null) {
            WorkDeskTimelineItem(
                icon = Icons.Default.CheckCircle,
                title = "Completed",
                subtitle = task.completedAt
            )
        }

        if (task.requiresApproval) {
            WorkDeskTimelineItem(
                icon = Icons.Default.Verified,
                title = "Approval Status",
                subtitle = task.approvalStatus
            )
        }

        activities.forEach { activity ->
            WorkDeskTimelineItem(
                icon = Icons.Default.History,
                title = activity.activityText.ifBlank {
                    activity.activityType.ifBlank { "Activity" }
                },
                subtitle = "${
                    workDeskDisplayName(
                        activity.actorExtension,
                        contacts
                    )
                } • ${activity.createdAt}"
            )
        }
    }
}

@Composable
private fun WorkDeskPersonInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    extension: String,
    contacts: List<ContactUi>
) {
    val companyLine =
        workDeskCompanyLine(
            extension,
            contacts
        )

    WorkDeskInfoRow(
        icon = icon,
        label = label,
        value = workDeskDisplayName(
            extension,
            contacts
        )
    )

    if (companyLine.isNotBlank()) {
        Text(
            text = companyLine,
            color = Color.White.copy(alpha = 0.45f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 28.dp)
        )
    }
}

@Composable
private fun WorkDeskCollapsibleSectionCard(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember {
        mutableStateOf(initiallyExpanded)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expanded = !expanded
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector =
                        if (expanded) Icons.Default.ExpandLess
                        else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f)
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun WorkDeskInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 7.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = SIPCoreColors.Primary,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.52f),
                style = MaterialTheme.typography.labelSmall
            )

            Text(
                text = value,
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable { onClick() },
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskDisabledActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(48.dp),
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = title,
                color = Color.White.copy(alpha = 0.45f),
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskTimelineItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = SIPCoreColors.Primary,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.58f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun WorkDeskDetailChip(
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

private fun workDeskFindContact(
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

private fun workDeskDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val cleanExtension =
        extension.trim()

    if (cleanExtension.isBlank()) {
        return "Unknown"
    }

    val contact =
        workDeskFindContact(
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

private fun workDeskCompanyLine(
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

private fun workDeskHasDueDate(task: WorkTaskDto): Boolean {
    return !task.dueDate.isNullOrBlank()
}

private fun workDeskStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "completed", "done", "approved" -> Color(0xFF22C55E)
        "inprogress", "in progress", "started" -> Color(0xFF3B82F6)
        "hold", "on hold" -> Color(0xFFF59E0B)
        "rejected" -> Color(0xFFEF4444)
        else -> SIPCoreColors.Primary
    }
}

private fun workDeskPriorityColor(priority: String): Color {
    return when (priority.lowercase()) {
        "high", "urgent" -> Color(0xFFEF4444)
        "medium" -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }
}

private fun workDeskProgress(status: String): Float {
    return when (status.lowercase()) {
        "completed", "done", "approved" -> 1f
        "inprogress", "in progress", "started" -> 0.65f
        "hold", "on hold" -> 0.35f
        "rejected" -> 0.1f
        else -> 0.15f
    }
}
