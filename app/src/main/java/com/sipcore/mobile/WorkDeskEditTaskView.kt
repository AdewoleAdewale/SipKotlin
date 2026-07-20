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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDeskEditTaskView(
    task: WorkTaskDto,
    detail: WorkTaskDetailResponse?,
    extensionNumber: String,
    companyId: Int,
    contacts: List<ContactUi>,
    templates: List<WorkTaskTemplateDto>,
    creators: List<WorkTaskCreatorDto>,
    isSaving: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val taskDetail = detail?.task ?: task

    var title by remember(task.taskId) {
        mutableStateOf(taskDetail.title)
    }
    val logTag = "WORKDESK_EDIT"
    var description by remember(task.taskId) {
        mutableStateOf(taskDetail.description.orEmpty())
    }

    var priority by remember(task.taskId) {
        mutableStateOf(taskDetail.priority.ifBlank { "Normal" })
    }

    var dueDate by remember(task.taskId) {
        mutableStateOf(taskDetail.dueDate.orEmpty())
    }

    var requiresApproval by remember(task.taskId) {
        mutableStateOf(taskDetail.requiresApproval)
    }

    var selectedAssignees by remember(task.taskId) {
        mutableStateOf(
            detail?.assignees
                ?.map { it.extensionNumber }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.ifEmpty { listOf(extensionNumber) }
                ?: listOf(extensionNumber)
        )
    }

    var selectedWatchers by remember(task.taskId) {
        mutableStateOf(
            detail?.watchers
                ?.filter { it.isActive }
                ?.map { it.extensionNumber }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: emptyList()
        )
    }

    var checklistInput by remember { mutableStateOf("") }
    var checklistDescriptionInput by remember { mutableStateOf("") }

    var checklistItems by remember(task.taskId, detail) {
        mutableStateOf<List<UpdateWorkTaskChecklistItemRequest>>(
            detail?.checklist
                ?.mapIndexed { index, checklist ->
                    UpdateWorkTaskChecklistItemRequest(
                        checklistItemId =
                            checklist.checklistItemId
                                .ifBlank { null },
                        title = checklist.title,
                        description =
                            checklist.description
                                .ifBlank { null },
                        sortOrder =
                            if (checklist.sortOrder > 0)
                                checklist.sortOrder
                            else
                                index + 1
                    )
                }
                ?: emptyList()
        )
    }

    var warningMessage by remember { mutableStateOf("") }
    var selectedTemplateId by remember { mutableStateOf("") }
    var showAssigneePicker by remember { mutableStateOf(false) }
    var showWatcherPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isCreator =
        taskDetail.createdByExtension.trim()
            .equals(extensionNumber.trim(), ignoreCase = true)

    val workDeskContacts =
        contacts
            .filter {
                it.canUseWorkDesk
            }
            .sortedWith(
                compareBy<ContactUi> { it.isExternal }
                    .thenBy { it.companyName }
                    .thenBy { it.displayName }
            )

    val finalAssignees =
        selectedAssignees
            .filter { it.isNotBlank() }
            .distinct()

    val finalTeamLead =
        finalAssignees.firstOrNull().orEmpty()

    val finalWatchers =
        selectedWatchers
            .filterNot { watcher ->
                finalAssignees.any { assignee ->
                    assignee.trim()
                        .equals(watcher.trim(), ignoreCase = true)
                }
            }
            .distinct()

    val canSubmit =
        isCreator &&
                title.trim().isNotBlank() &&
                finalAssignees.isNotEmpty() &&
                !isSaving

    LaunchedEffect(
        task.taskId,
        isCreator,
        title,
        finalAssignees,
        finalTeamLead,
        finalWatchers,
        checklistItems,
        isSaving,
        canSubmit
    ) {
        Log.d(
            "WORKDESK_EDIT",
            """
        Edit screen state:
        taskId=${task.taskId}
        taskCreator=${taskDetail.createdByExtension}
        currentExtension=$extensionNumber
        isCreator=$isCreator
        titleBlank=${title.trim().isBlank()}
        assignees=$finalAssignees
        teamLead=$finalTeamLead
        watchers=$finalWatchers
        checklistCount=${checklistItems.size}
        isSaving=$isSaving
        canSubmit=$canSubmit
        """.trimIndent()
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            WorkDeskEditHeader(
                onBack = onBack,
                extensionNumber = extensionNumber
            )

            Spacer(modifier = Modifier.height(18.dp))

            WorkDeskEditHeroCard()

            Spacer(modifier = Modifier.height(16.dp))

            if (templates.isNotEmpty()) {
                WorkDeskEditSection(title = "Template") {
                    templates.forEach { template ->
                        WorkDeskEditSelectableRow(
                            title = template.name.ifBlank { "Task Template" },
                            subtitle = template.description.ifBlank {
                                "Priority: ${template.defaultPriority}"
                            },
                            selected = selectedTemplateId == template.templateId,
                            icon = Icons.Default.Description
                        ) {
                            selectedTemplateId = template.templateId
                            title = template.name
                            description = template.description
                            priority = template.defaultPriority.ifBlank { "Normal" }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            WorkDeskEditSection(title = "Task Details") {
                WorkDeskEditTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Task Title",
                    placeholder = "Enter task title",
                    leadingIcon = Icons.Default.Title
                )

                Spacer(modifier = Modifier.height(12.dp))

                WorkDeskEditTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description",
                    placeholder = "Describe the task",
                    leadingIcon = Icons.Default.Description,
                    minLines = 4
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Priority") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorkDeskEditPriorityButton(
                        title = "Normal",
                        selected = priority == "Normal",
                        color = Color(0xFF22C55E),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "Normal" }
                    )

                    WorkDeskEditPriorityButton(
                        title = "Medium",
                        selected = priority == "Medium",
                        color = Color(0xFFF59E0B),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "Medium" }
                    )

                    WorkDeskEditPriorityButton(
                        title = "High",
                        selected = priority == "High",
                        color = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "High" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Assignment") {
                Text(
                    text = "Only the task creator can edit assignment.",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        showAssigneePicker = true
                    },
                    enabled = isCreator,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f)
                    )
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Assignees (${finalAssignees.size})")
                }

                Spacer(modifier = Modifier.height(12.dp))

                WorkDeskEditInfoMiniRow(
                    icon = Icons.Default.SupervisorAccount,
                    title = "Team Lead",
                    value = finalTeamLead.ifBlank { "No assignee selected" }
                )

                if (finalAssignees.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    finalAssignees.forEach { ext ->
                        WorkDeskEditInfoMiniRow(
                            icon = Icons.Default.Person,
                            title = "Assignee",
                            value = workDeskEditDisplayName(ext, contacts)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Watchers") {
                Text(
                    text = "Watchers can follow task updates but cannot be assignees.",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        showWatcherPicker = true
                    },
                    enabled = isCreator,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f)
                    )
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Watchers (${finalWatchers.size})")
                }

                if (finalWatchers.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No watchers selected.",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))

                    finalWatchers.forEach { ext ->
                        WorkDeskEditInfoMiniRow(
                            icon = Icons.Default.Visibility,
                            title = "Watcher",
                            value = workDeskEditDisplayName(ext, contacts)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Checklist") {
                WorkDeskEditTextField(
                    value = checklistInput,
                    onValueChange = { checklistInput = it },
                    label = "Checklist Item",
                    placeholder = "Example: Verify outbound calls",
                    leadingIcon = Icons.Default.Checklist
                )

                Spacer(modifier = Modifier.height(10.dp))

                WorkDeskEditTextField(
                    value = checklistDescriptionInput,
                    onValueChange = { checklistDescriptionInput = it },
                    label = "Checklist Description",
                    placeholder = "Optional details for this checklist item",
                    leadingIcon = Icons.Default.Description,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val cleanTitle = checklistInput.trim()
                        val cleanDescription = checklistDescriptionInput.trim()

                        if (cleanTitle.isNotBlank()) {
                            checklistItems =
                                checklistItems +
                                        UpdateWorkTaskChecklistItemRequest(
                                            checklistItemId = null,
                                            title = cleanTitle,
                                            description =
                                                cleanDescription.ifBlank { null },
                                            sortOrder = checklistItems.size + 1
                                        )

                            checklistInput = ""
                            checklistDescriptionInput = ""
                        }
                    },
                    enabled = isCreator,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Checklist Item", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                checklistItems.forEach { item ->
                    WorkDeskEditChecklistRow(
                        title = item.title,
                        description = item.description.orEmpty(),
                        onRemove = {
                            checklistItems = checklistItems - item
                        }
                    )
                }

                if (checklistItems.isEmpty()) {
                    Text(
                        text = "No checklist items added.",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Approval") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = null,
                        tint = SIPCoreColors.Primary
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Requires Approval",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = "Task creator must approve before completion.",
                            color = Color.White.copy(alpha = 0.60f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Switch(
                        checked = requiresApproval,
                        onCheckedChange = {
                            if (isCreator) {
                                requiresApproval = it
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SIPCoreColors.Primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskEditSection(title = "Due Date") {
                WorkDeskEditSelectableRow(
                    title = if (dueDate.isBlank()) "Select Due Date" else dueDate,
                    subtitle = "Tap to choose a date or leave empty for open-ended task",
                    selected = dueDate.isNotBlank(),
                    icon = Icons.Default.Schedule
                ) {
                    if (isCreator) {
                        showDatePicker = true
                    }
                }

                if (dueDate.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = {
                            dueDate = ""
                        }
                    ) {
                        Text("Clear Due Date")
                    }
                }
            }

            if (warningMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = warningMessage,
                    color = Color(0xFFF59E0B),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (errorMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFEF4444),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {

                    Log.d(logTag, "========================================")
                    Log.d(logTag, "SAVE BUTTON CLICKED")
                    Log.d(logTag, "Task ID: ${task.taskId}")
                    Log.d(logTag, "Company ID parameter: $companyId")
                    Log.d(logTag, "Task company ID: ${task.companyId}")
                    Log.d(logTag, "Actor extension: $extensionNumber")
                    Log.d(logTag, "Is creator: $isCreator")
                    Log.d(logTag, "Can submit: $canSubmit")
                    Log.d(logTag, "Is saving: $isSaving")

                    val cleanTitle =
                        title.trim()

                    val cleanDescription =
                        description.trim()

                    val cleanPriority =
                        priority.trim()
                            .ifBlank { "Normal" }

                    val cleanDueDate =
                        dueDate.trim()
                            .ifBlank { null }

                    val cleanChecklistItems =
                        checklistItems.mapIndexedNotNull { index, item ->

                            val itemTitle =
                                item.title.trim()

                            if (itemTitle.isBlank()) {

                                Log.w(
                                    logTag,
                                    "Ignoring empty checklist item at index $index"
                                )

                                null

                            } else {

                                UpdateWorkTaskChecklistItemRequest(
                                    checklistItemId =
                                        item.checklistItemId
                                            ?.trim()
                                            ?.ifBlank { null },

                                    title =
                                        itemTitle,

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

                    Log.d(logTag, "Title: $cleanTitle")
                    Log.d(logTag, "Description: $cleanDescription")
                    Log.d(logTag, "Priority: $cleanPriority")
                    Log.d(logTag, "Due date: $cleanDueDate")
                    Log.d(logTag, "Requires approval: $requiresApproval")
                    Log.d(logTag, "Assignees: $finalAssignees")
                    Log.d(logTag, "Team lead: $finalTeamLead")
                    Log.d(logTag, "Watchers: $finalWatchers")
                    Log.d(
                        logTag,
                        "Checklist count: ${cleanChecklistItems.size}"
                    )

                    cleanChecklistItems.forEachIndexed { index, item ->
                        Log.d(
                            logTag,
                            """
                Checklist[$index]:
                id=${item.checklistItemId}
                title=${item.title}
                description=${item.description}
                sortOrder=${item.sortOrder}
                """.trimIndent()
                        )
                    }

                    when {
                        !isCreator -> {
                            Log.e(
                                logTag,
                                "SAVE BLOCKED: Current extension is not task creator."
                            )

                            warningMessage =
                                "Only the task creator can edit this task."
                        }

                        cleanTitle.isBlank() -> {
                            Log.e(
                                logTag,
                                "SAVE BLOCKED: Task title is empty."
                            )

                            warningMessage =
                                "Task title is required."
                        }

                        finalAssignees.isEmpty() -> {
                            Log.e(
                                logTag,
                                "SAVE BLOCKED: No assignee selected."
                            )

                            warningMessage =
                                "At least one assignee is required."
                        }

                        finalTeamLead.isBlank() -> {
                            Log.e(
                                logTag,
                                "SAVE BLOCKED: Team lead is empty."
                            )

                            warningMessage =
                                "A team lead is required."
                        }

                        isSaving -> {
                            Log.w(
                                logTag,
                                "SAVE BLOCKED: Update already in progress."
                            )
                        }

                        else -> {
                            warningMessage = ""

                            Log.d(
                                logTag,
                                "VALIDATION PASSED — CALLING onSave"
                            )

                            try {
                                onSave(
                                    task,
                                    cleanTitle,
                                    cleanDescription,
                                    cleanPriority,
                                    cleanDueDate,
                                    requiresApproval,
                                    finalAssignees,
                                    finalTeamLead,
                                    finalWatchers,
                                    cleanChecklistItems
                                )

                                Log.d(
                                    logTag,
                                    "onSave CALLBACK INVOKED"
                                )

                            } catch (exception: Exception) {
                                Log.e(
                                    logTag,
                                    "ERROR WHILE INVOKING onSave",
                                    exception
                                )

                                warningMessage =
                                    exception.message
                                        ?: "Unable to start task update."
                            }
                        }
                    }
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    disabledContainerColor =
                        Color.White.copy(alpha = 0.12f)
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Save Changes",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(90.dp))
        }
    }

    if (showAssigneePicker) {
        WorkDeskEditContactPickerDialog(
            title = "Edit Assignees",
            contacts =
                workDeskContacts.filterNot { contact ->
                    selectedWatchers.any { watcher ->
                        watcher.trim()
                            .equals(contact.extension.trim(), ignoreCase = true)
                    }
                },
            selectedExtensions = selectedAssignees,
            onDismiss = {
                showAssigneePicker = false
            },
            onToggle = { extension ->
                selectedAssignees =
                    if (
                        selectedAssignees.any {
                            it.trim().equals(extension.trim(), ignoreCase = true)
                        }
                    ) {
                        selectedAssignees.filterNot {
                            it.trim().equals(extension.trim(), ignoreCase = true)
                        }
                    } else {
                        selectedWatchers =
                            selectedWatchers.filterNot {
                                it.trim().equals(extension.trim(), ignoreCase = true)
                            }

                        selectedAssignees + extension
                    }

                warningMessage = ""
            }
        )
    }

    if (showWatcherPicker) {
        WorkDeskEditContactPickerDialog(
            title = "Edit Watchers",
            contacts =
                workDeskContacts.filterNot { contact ->
                    finalAssignees.any { assignee ->
                        assignee.trim()
                            .equals(contact.extension.trim(), ignoreCase = true)
                    }
                },
            selectedExtensions = selectedWatchers,
            onDismiss = {
                showWatcherPicker = false
            },
            onToggle = { extension ->
                if (
                    finalAssignees.any {
                        it.trim().equals(extension.trim(), ignoreCase = true)
                    }
                ) {
                    warningMessage =
                        "This user is already assigned and cannot be added as a watcher."
                } else {
                    selectedWatchers =
                        if (
                            selectedWatchers.any {
                                it.trim().equals(extension.trim(), ignoreCase = true)
                            }
                        ) {
                            selectedWatchers.filterNot {
                                it.trim().equals(extension.trim(), ignoreCase = true)
                            }
                        } else {
                            selectedWatchers + extension
                        }

                    warningMessage = ""
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()

        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis

                        if (millis != null) {
                            dueDate =
                                SimpleDateFormat(
                                    "yyyy-MM-dd",
                                    Locale.getDefault()
                                ).format(Date(millis))
                        }

                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun WorkDeskEditHeader(
    extensionNumber: String,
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
                text = "Edit Task",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Extension $extensionNumber",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskEditHeroCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = SIPCoreColors.Primary.copy(alpha = 0.22f)
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(SIPCoreColors.Primary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = null,
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "Edit WorkDesk Task",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Update task details, assignees, watchers, checklist, approval, and due date.",
                    color = Color.White.copy(alpha = 0.70f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun WorkDeskEditSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            content()
        }
    }
}

@Composable
private fun WorkDeskEditTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier.fillMaxWidth(),
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(label)
        },
        placeholder = {
            Text(
                text = placeholder,
                color = Color.White.copy(alpha = 0.38f)
            )
        },
        leadingIcon = {
            Icon(
                leadingIcon,
                contentDescription = null,
                tint = SIPCoreColors.Primary
            )
        },
        minLines = minLines,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = SIPCoreColors.Primary,
            unfocusedLabelColor = Color.White.copy(alpha = 0.65f),
            focusedBorderColor = SIPCoreColors.Primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            cursorColor = SIPCoreColors.Primary,
            focusedContainerColor = Color.White.copy(alpha = 0.08f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
        )
    )
}

@Composable
private fun WorkDeskEditPriorityButton(
    title: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clickable { onClick() },
        color =
            if (selected) {
                color.copy(alpha = 0.20f)
            } else {
                Color.White.copy(alpha = 0.07f)
            },
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color =
                    if (selected) {
                        color
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    },
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskEditSelectableRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color =
            if (selected) {
                SIPCoreColors.Primary.copy(alpha = 0.18f)
            } else {
                Color.White.copy(alpha = 0.06f)
            }
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint =
                    if (selected) {
                        SIPCoreColors.Primary
                    } else {
                        Color.White.copy(alpha = 0.65f)
                    }
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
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

            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary
                )
            }
        }
    }
}

@Composable
private fun WorkDeskEditInfoMiniRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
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
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall
            )

            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskEditChecklistRow(
    title: String,
    description: String,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(
                Color.White.copy(alpha = 0.06f),
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = SIPCoreColors.Primary,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )

            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = description,
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun WorkDeskEditContactPickerDialog(
    title: String,
    contacts: List<ContactUi>,
    selectedExtensions: List<String>,
    onDismiss: () -> Unit,
    onToggle: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        title = {
            Text(title)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                contacts.forEach { contact ->
                    val selected =
                        selectedExtensions.any {
                            it.trim()
                                .equals(contact.extension.trim(), ignoreCase = true)
                        }

                    WorkDeskEditSelectableRow(
                        title = workDeskEditContactLabel(contact),
                        subtitle = workDeskEditContactSubtitle(contact),
                        selected = selected,
                        icon =
                            if (contact.isExternal) {
                                Icons.Default.Business
                            } else {
                                Icons.Default.Person
                            }
                    ) {
                        onToggle(contact.extension)
                    }
                }

                if (contacts.isEmpty()) {
                    Text("No available contacts")
                }
            }
        }
    )
}

private fun workDeskEditContactLabel(contact: ContactUi): String {
    val name =
        if (contact.displayName.isNotBlank()) {
            "${contact.displayName} (${contact.extension})"
        } else {
            contact.extension
        }

    return when {
        contact.isExternal && contact.companyName.isNotBlank() ->
            "$name • ${contact.companyName} • External"

        contact.companyName.isNotBlank() ->
            "$name • ${contact.companyName}"

        else ->
            name
    }
}

private fun workDeskEditContactSubtitle(contact: ContactUi): String {
    return when {
        contact.isExternal && contact.companyName.isNotBlank() ->
            "${contact.companyName} • External • ${contact.status.ifBlank { "Contact" }}"

        contact.companyName.isNotBlank() ->
            "${contact.companyName} • ${contact.status.ifBlank { "Contact" }}"

        else ->
            contact.status.ifBlank { "Contact" }
    }
}

private fun workDeskEditDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val cleanExtension = extension.trim()

    if (cleanExtension.isBlank()) {
        return "Unknown"
    }

    val contact =
        contacts.firstOrNull {
            it.extension.trim()
                .equals(cleanExtension, ignoreCase = true)
        }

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