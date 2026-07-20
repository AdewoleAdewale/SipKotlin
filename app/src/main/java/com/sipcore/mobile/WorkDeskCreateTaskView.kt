package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

data class WorkDeskCreateDraft(
    val draftId: String = System.currentTimeMillis().toString(),
    val title: String = "",
    val description: String = "",
    val priority: String = "Normal",
    val dueDate: String = "",
    val requiresApproval: Boolean = false,
    val checklistItems: List<CreateWorkTaskChecklistItemRequest> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDeskCreateTaskView(
    extensionNumber: String,
    companyId: Int,
    contacts: List<ContactUi>,
    templates: List<WorkTaskTemplateDto>,
    creators: List<WorkTaskCreatorDto>,
    initialDraft: WorkDeskCreateDraft? = null,
    creating: Boolean = false,
    errorMessage: String = "",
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
    ) -> Unit
) {
    val draftKey = initialDraft?.draftId ?: "blank-task"

    var title by remember(draftKey) {
        mutableStateOf(initialDraft?.title.orEmpty())
    }

    var description by remember(draftKey) {
        mutableStateOf(initialDraft?.description.orEmpty())
    }

    var priority by remember(draftKey) {
        mutableStateOf(initialDraft?.priority?.ifBlank { "Normal" } ?: "Normal")
    }

    var dueDate by remember(draftKey) {
        mutableStateOf(initialDraft?.dueDate.orEmpty())
    }

    var requiresApproval by remember(draftKey) {
        mutableStateOf(initialDraft?.requiresApproval ?: false)
    }

    var assignToSelf by remember(draftKey) { mutableStateOf(true) }

    var selectedAssignees by remember(draftKey) {
        mutableStateOf<List<String>>(listOf(extensionNumber))
    }

    var selectedWatchers by remember(draftKey) {
        mutableStateOf<List<String>>(emptyList())
    }

    var checklistInput by remember(draftKey) { mutableStateOf("") }
    var checklistDescriptionInput by remember(draftKey) { mutableStateOf("") }

    var checklistItems by remember(draftKey) {
        mutableStateOf(initialDraft?.checklistItems.orEmpty())
    }

    var warningMessage by remember(draftKey) { mutableStateOf("") }
    var selectedTemplateId by remember(draftKey) { mutableStateOf("") }
    var showAssigneePicker by remember { mutableStateOf(false) }
    var showWatcherPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isCreator =
        creators.any {
            it.extensionNumber.trim()
                .equals(extensionNumber.trim(), ignoreCase = true) &&
                    it.isActive &&
                    it.canCreateTasks
        }

    val workDeskContacts =
        contacts
            .filter {
                !it.extension.trim()
                    .equals(extensionNumber.trim(), ignoreCase = true)
            }
            .filter {
                it.canUseWorkDesk
            }
            .sortedWith(
                compareBy<ContactUi> { it.isExternal }
                    .thenBy { it.companyName }
                    .thenBy { it.displayName }
            )

    val finalAssignees =
        if (isCreator) {
            if (assignToSelf) {
                listOf(extensionNumber)
            } else {
                selectedAssignees
                    .filterNot {
                        it.trim()
                            .equals(extensionNumber.trim(), ignoreCase = true)
                    }
                    .distinct()
            }
        } else {
            listOf(extensionNumber)
        }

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
        title.trim().isNotBlank() &&
                finalAssignees.isNotEmpty() &&
                !creating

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
            WorkDeskCreateHeader(
                onBack = onBack,
                extensionNumber = extensionNumber
            )

            Spacer(modifier = Modifier.height(18.dp))

            WorkDeskCreateHeroCard()

            if (initialDraft != null) {
                Spacer(modifier = Modifier.height(12.dp))

                WorkDeskAiDraftNoticeCard()
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (templates.isNotEmpty()) {
                WorkDeskCreateSection(title = "Template") {
                    templates.forEach { template ->
                        WorkDeskSelectableRow(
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

            WorkDeskCreateSection(title = "Task Details") {
                WorkDeskTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Task Title",
                    placeholder = "Enter task title",
                    leadingIcon = Icons.Default.Title
                )

                Spacer(modifier = Modifier.height(12.dp))

                WorkDeskTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description",
                    placeholder = "Describe the task",
                    leadingIcon = Icons.Default.Description,
                    minLines = 4
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCreateSection(title = "Priority") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorkDeskPriorityButton(
                        title = "Normal",
                        selected = priority == "Normal",
                        color = Color(0xFF22C55E),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "Normal" }
                    )

                    WorkDeskPriorityButton(
                        title = "Medium",
                        selected = priority == "Medium",
                        color = Color(0xFFF59E0B),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "Medium" }
                    )

                    WorkDeskPriorityButton(
                        title = "High",
                        selected = priority == "High",
                        color = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f),
                        onClick = { priority = "High" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCreateSection(title = "Assignment") {
                if (!isCreator) {
                    WorkDeskSelectableRow(
                        title = "Assign to Me",
                        subtitle = "Non-creators can only assign tasks to themselves.",
                        selected = true,
                        icon = Icons.Default.Person
                    ) {}
                } else {
                    WorkDeskSelectableRow(
                        title = "Assign to Me",
                        subtitle = "Only you will be assigned.",
                        selected = assignToSelf,
                        icon = Icons.Default.Person
                    ) {
                        assignToSelf = true
                        selectedAssignees = listOf(extensionNumber)
                        selectedWatchers =
                            selectedWatchers.filterNot {
                                it.trim()
                                    .equals(extensionNumber.trim(), ignoreCase = true)
                            }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    WorkDeskSelectableRow(
                        title = "Assign Others",
                        subtitle = "${finalAssignees.size} selected",
                        selected = !assignToSelf,
                        icon = Icons.Default.Groups
                    ) {
                        assignToSelf = false
                        selectedAssignees =
                            selectedAssignees.filterNot {
                                it.trim()
                                    .equals(extensionNumber.trim(), ignoreCase = true)
                            }
                        showAssigneePicker = true
                    }

                    if (!assignToSelf) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                showAssigneePicker = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SIPCoreColors.Primary
                            )
                        ) {
                            Icon(
                                Icons.Default.Groups,
                                contentDescription = null
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text("Select Assignees")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                WorkDeskInfoMiniRow(
                    icon = Icons.Default.SupervisorAccount,
                    title = "Team Lead",
                    value = finalTeamLead.ifBlank {
                        "No assignee selected"
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCreateSection(title = "Watchers") {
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
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary
                    )
                ) {
                    Icon(
                        Icons.Default.Visibility,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text("Select Watchers (${finalWatchers.size})")
                }

                if (finalWatchers.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "No watchers selected.",
                        color = Color.White.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCreateSection(title = "Checklist") {
                WorkDeskTextField(
                    value = checklistInput,
                    onValueChange = {
                        checklistInput = it
                    },
                    label = "Checklist Item",
                    placeholder = "Example: Verify outbound calls",
                    leadingIcon = Icons.Default.Checklist
                )

                Spacer(modifier = Modifier.height(10.dp))

                WorkDeskTextField(
                    value = checklistDescriptionInput,
                    onValueChange = {
                        checklistDescriptionInput = it
                    },
                    label = "Checklist Description",
                    placeholder = "Optional details for this checklist item",
                    leadingIcon = Icons.Default.Description,
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val cleanTitle = checklistInput.trim()
                        val cleanDescription =
                            checklistDescriptionInput.trim()

                        if (cleanTitle.isNotBlank()) {
                            checklistItems =
                                checklistItems +
                                        CreateWorkTaskChecklistItemRequest(
                                            title = cleanTitle,
                                            description =
                                                cleanDescription.ifBlank { null }
                                        )

                            checklistInput = ""
                            checklistDescriptionInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SIPCoreColors.Primary
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add Checklist",
                        tint = Color.White
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Add Checklist Item",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                checklistItems.forEachIndexed { index, item ->
                    WorkDeskChecklistCreateRow(
                        title = item.title,
                        description = item.description.orEmpty(),
                        onTitleChange = { updatedTitle ->
                            checklistItems = checklistItems.mapIndexed { itemIndex, existing ->
                                if (itemIndex == index) {
                                    CreateWorkTaskChecklistItemRequest(
                                        title = updatedTitle,
                                        description = existing.description
                                    )
                                } else {
                                    existing
                                }
                            }
                        },
                        onDescriptionChange = { updatedDescription ->
                            checklistItems = checklistItems.mapIndexed { itemIndex, existing ->
                                if (itemIndex == index) {
                                    CreateWorkTaskChecklistItemRequest(
                                        title = existing.title,
                                        description = updatedDescription.ifBlank { null }
                                    )
                                } else {
                                    existing
                                }
                            }
                        },
                        onRemove = {
                            checklistItems = checklistItems.filterIndexed { itemIndex, _ ->
                                itemIndex != index
                            }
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

            WorkDeskCreateSection(title = "Approval") {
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
                            requiresApproval = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SIPCoreColors.Primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskCreateSection(title = "Due Date") {
                WorkDeskSelectableRow(
                    title = if (dueDate.isBlank()) {
                        "Select Due Date"
                    } else {
                        dueDate
                    },
                    subtitle = "Tap to choose a date",
                    selected = dueDate.isNotBlank(),
                    icon = Icons.Default.Schedule
                ) {
                    showDatePicker = true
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
                    val cleanChecklistItems =
                        checklistItems.mapNotNull { item ->
                            val cleanTitle = item.title.trim()

                            if (cleanTitle.isBlank()) {
                                null
                            } else {
                                CreateWorkTaskChecklistItemRequest(
                                    title = cleanTitle,
                                    description = item.description
                                        ?.trim()
                                        ?.ifBlank { null }
                                )
                            }
                        }

                    onCreateTask(
                        title.trim(),
                        description.trim(),
                        priority,
                        dueDate.trim(),
                        requiresApproval,
                        finalAssignees,
                        finalTeamLead,
                        finalWatchers,
                        cleanChecklistItems
                    )
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    disabledContainerColor = Color.White.copy(alpha = 0.12f)
                )
            ) {
                if (creating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.AddTask,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Create Task",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(90.dp))
        }
    }

    if (showAssigneePicker) {
        WorkDeskContactPickerDialog(
            title = "Select Assignees",
            contacts =
                workDeskContacts
                    .filterNot { contact ->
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
        WorkDeskContactPickerDialog(
            title = "Select Watchers",
            contacts =
                workDeskContacts
                    .filterNot { contact ->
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
        val datePickerState =
            rememberDatePickerState()

        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis =
                            datePickerState.selectedDateMillis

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

private fun contactLabel(contact: ContactUi): String {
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

private fun contactSubtitle(contact: ContactUi): String {
    return when {
        contact.isExternal && contact.companyName.isNotBlank() ->
            "${contact.companyName} • External • ${contact.status.ifBlank { "Contact" }}"

        contact.companyName.isNotBlank() ->
            "${contact.companyName} • ${contact.status.ifBlank { "Contact" }}"

        else ->
            contact.status.ifBlank { "Contact" }
    }
}

@Composable
private fun WorkDeskCreateHeader(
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
                text = "Create Task",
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
private fun WorkDeskCreateHeroCard() {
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
                    Icons.Default.Assignment,
                    contentDescription = null,
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "New WorkDesk Task",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Assign, track, approve, and discuss work.",
                    color = Color.White.copy(alpha = 0.70f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun WorkDeskAiDraftNoticeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = SIPCoreColors.Primary.copy(alpha = 0.16f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = SIPCoreColors.Primary
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Prepared from Email AI",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Review and update the task details and checklist before creating it.",
                    color = Color.White.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun WorkDeskCreateSection(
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
private fun WorkDeskTextField(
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
private fun WorkDeskPriorityButton(
    title: String,
    selected: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clickable {
                onClick()
            },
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
private fun WorkDeskSelectableRow(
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
            .clickable {
                onClick()
            },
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
private fun WorkDeskInfoMiniRow(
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
private fun WorkDeskChecklistCreateRow(
    title: String,
    description: String,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.06f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Checklist Item",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            WorkDeskTextField(
                value = title,
                onValueChange = onTitleChange,
                label = "Title",
                placeholder = "Checklist item title",
                leadingIcon = Icons.Default.Checklist
            )

            Spacer(modifier = Modifier.height(8.dp))

            WorkDeskTextField(
                value = description,
                onValueChange = onDescriptionChange,
                label = "Description",
                placeholder = "Optional checklist details",
                leadingIcon = Icons.Default.Description,
                minLines = 2
            )
        }
    }
}

@Composable
private fun WorkDeskContactPickerDialog(
    title: String,
    contacts: List<ContactUi>,
    selectedExtensions: List<String>,
    onDismiss: () -> Unit,
    onToggle: (String) -> Unit
) {
    var searchQuery by remember {
        mutableStateOf("")
    }

    val cleanSearchQuery =
        searchQuery
            .trim()
            .lowercase(Locale.getDefault())

    val filteredContacts =
        remember(
            contacts,
            selectedExtensions,
            cleanSearchQuery
        ) {
            contacts
                .filter { contact ->
                    if (cleanSearchQuery.isBlank()) {
                        true
                    } else {
                        contact.displayName
                            .lowercase(Locale.getDefault())
                            .contains(cleanSearchQuery) ||
                                contact.extension
                                    .lowercase(Locale.getDefault())
                                    .contains(cleanSearchQuery) ||
                                contact.companyName
                                    .lowercase(Locale.getDefault())
                                    .contains(cleanSearchQuery) ||
                                contact.status
                                    .lowercase(Locale.getDefault())
                                    .contains(cleanSearchQuery)
                    }
                }
                .sortedWith(
                    compareByDescending<ContactUi> { contact ->
                        selectedExtensions.any { selectedExtension ->
                            selectedExtension
                                .trim()
                                .equals(
                                    contact.extension.trim(),
                                    ignoreCase = true
                                )
                        }
                    }
                        .thenBy { it.isExternal }
                        .thenBy { it.companyName.lowercase(Locale.getDefault()) }
                        .thenBy { it.displayName.lowercase(Locale.getDefault()) }
                        .thenBy { it.extension }
                )
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text =
                        if (selectedExtensions.isEmpty()) {
                            "Done"
                        } else {
                            "Done (${selectedExtensions.size})"
                        }
                )
            }
        },
        dismissButton = {
            if (searchQuery.isNotBlank()) {
                TextButton(
                    onClick = {
                        searchQuery = ""
                    }
                ) {
                    Text("Clear Search")
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                Text(
                    text =
                        "${selectedExtensions.size} selected • " +
                                "${filteredContacts.size} of ${contacts.size} contacts",
                    color =
                        MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    style =
                        MaterialTheme.typography
                            .labelMedium
                )
            }
        },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = 280.dp,
                            max = 560.dp
                        )
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = {
                        Text("Search contacts")
                    },
                    placeholder = {
                        Text(
                            "Search by name, extension, or company"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector =
                                Icons.Default.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                }
                            ) {
                                Icon(
                                    imageVector =
                                        Icons.Default.Close,
                                    contentDescription =
                                        "Clear search"
                                )
                            }
                        }
                    },
                    shape =
                        RoundedCornerShape(16.dp)
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                when {
                    contacts.isEmpty() -> {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            contentAlignment =
                                Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector =
                                        Icons.Default.PersonOff,
                                    contentDescription = null,
                                    tint =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    modifier =
                                        Modifier.size(38.dp)
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(8.dp)
                                )

                                Text(
                                    text =
                                        "No available contacts",
                                    color =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                )
                            }
                        }
                    }

                    filteredContacts.isEmpty() -> {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            contentAlignment =
                                Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector =
                                        Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    modifier =
                                        Modifier.size(38.dp)
                                )

                                Spacer(
                                    modifier =
                                        Modifier.height(8.dp)
                                )

                                Text(
                                    text =
                                        "No contacts match \"$searchQuery\"",
                                    color =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            verticalArrangement =
                                Arrangement.spacedBy(6.dp),
                            contentPadding =
                                PaddingValues(
                                    bottom = 8.dp
                                )
                        ) {
                            items(
                                items = filteredContacts,
                                key = { contact ->
                                    buildString {
                                        append(contact.extension)
                                        append("_")
                                        append(contact.companyName)
                                    }
                                }
                            ) { contact ->
                                val selected =
                                    selectedExtensions.any {
                                        it.trim().equals(
                                            contact.extension.trim(),
                                            ignoreCase = true
                                        )
                                    }

                                WorkDeskSelectableRow(
                                    title =
                                        contactLabel(contact),
                                    subtitle =
                                        contactSubtitle(contact),
                                    selected = selected,
                                    icon =
                                        if (contact.isExternal) {
                                            Icons.Default.Business
                                        } else {
                                            Icons.Default.Person
                                        }
                                ) {
                                    onToggle(
                                        contact.extension
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}