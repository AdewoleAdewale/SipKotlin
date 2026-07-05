package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WorkDeskApprovalsView(
    tasks: List<WorkTaskDto>,
    contacts: List<ContactUi>,
    loading: Boolean,
    errorMessage: String,
    extensionNumber: String,
    onBack: () -> Unit,
    onOpenTask: (WorkTaskDto) -> Unit,
    onApproveTask: (WorkTaskDto) -> Unit,
    onRejectTask: (WorkTaskDto) -> Unit
) {
    val approvalTasks =
        tasks.filter {
            it.requiresApproval &&
                    it.createdByExtension.trim()
                        .equals(extensionNumber.trim(), ignoreCase = true)
        }

    val pendingApprovalTasks =
        approvalTasks.filter {
            canShowApprovalButtons(it, extensionNumber)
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
            WorkDeskApprovalsHeader(
                approvalCount = approvalTasks.size,
                extensionNumber = extensionNumber,
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(16.dp))

            WorkDeskApprovalSummaryCard(
                pendingCount = pendingApprovalTasks.size,
                approvedCount = approvalTasks.count {
                    it.approvalStatus.equals("Approved", true)
                },
                rejectedCount = approvalTasks.count {
                    it.approvalStatus.equals("Rejected", true)
                }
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
                    WorkDeskApprovalEmptyState(
                        icon = Icons.Default.ErrorOutline,
                        title = "Unable to load approvals",
                        message = errorMessage
                    )
                }

                approvalTasks.isEmpty() -> {
                    WorkDeskApprovalEmptyState(
                        icon = Icons.Default.Verified,
                        title = "No approval tasks",
                        message = "Tasks you created that require approval will appear here."
                    )
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(approvalTasks) { task ->
                            WorkDeskApprovalCard(
                                task = task,
                                contacts = contacts,
                                extensionNumber = extensionNumber,
                                onOpenTask = { onOpenTask(task) },
                                onApproveTask = { onApproveTask(task) },
                                onRejectTask = { onRejectTask(task) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun canShowApprovalButtons(
    task: WorkTaskDto,
    extensionNumber: String
): Boolean {
    val cleanStatus =
        task.status.trim().lowercase()

    val cleanApprovalStatus =
        task.approvalStatus.trim().lowercase()

    val createdByMe =
        task.createdByExtension.trim()
            .equals(extensionNumber.trim(), ignoreCase = true)

    val taskIsAwaitingApproval =
        cleanStatus == "awaitingapproval" ||
                cleanStatus == "awaiting approval" ||
                cleanStatus == "pendingapproval" ||
                cleanStatus == "pending approval"

    val notProcessed =
        cleanApprovalStatus != "approved" &&
                cleanApprovalStatus != "rejected"

    return createdByMe &&
            task.requiresApproval &&
            taskIsAwaitingApproval &&
            notProcessed
}

@Composable
private fun WorkDeskApprovalsHeader(
    approvalCount: Int,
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

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Approval Center",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Extension $extensionNumber • $approvalCount items",
                color = Color.White.copy(alpha = 0.65f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskApprovalSummaryCard(
    pendingCount: Int,
    approvedCount: Int,
    rejectedCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.08f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WorkDeskApprovalMetric("Pending", pendingCount.toString(), Color(0xFFF59E0B))
            WorkDeskApprovalMetric("Approved", approvedCount.toString(), Color(0xFF22C55E))
            WorkDeskApprovalMetric("Rejected", rejectedCount.toString(), Color(0xFFEF4444))
        }
    }
}

@Composable
private fun WorkDeskApprovalMetric(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = label,
            color = Color.White.copy(alpha = 0.66f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WorkDeskApprovalCard(
    task: WorkTaskDto,
    contacts: List<ContactUi>,
    extensionNumber: String,
    onOpenTask: () -> Unit,
    onApproveTask: () -> Unit,
    onRejectTask: () -> Unit
) {
    val showButtons =
        canShowApprovalButtons(task, extensionNumber)

    val approvalColor =
        when {
            task.approvalStatus.equals("Approved", true) -> Color(0xFF22C55E)
            task.approvalStatus.equals("Rejected", true) -> Color(0xFFEF4444)
            showButtons -> Color(0xFFA855F7)
            else -> Color(0xFFF59E0B)
        }

    val creatorCompanyLine =
        approvalCompanyLine(task.createdByExtension, contacts)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenTask() },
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
                        .background(approvalColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = null,
                        tint = approvalColor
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
                        text = "Created by ${approvalDisplayName(task.createdByExtension, contacts)}",
                        color = Color.White.copy(alpha = 0.60f),
                        style = MaterialTheme.typography.bodySmall
                    )

                    if (creatorCompanyLine.isNotBlank()) {
                        Text(
                            text = creatorCompanyLine,
                            color = Color.White.copy(alpha = 0.45f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                WorkDeskApprovalChip(
                    text = task.approvalStatus.ifBlank { task.status },
                    color = approvalColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = task.description?.ifBlank { "No description provided." }
                    ?: "No description provided.",
                color = Color.White.copy(alpha = 0.74f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkDeskApprovalMiniBadge(
                    icon = Icons.Default.TaskAlt,
                    text = task.status.ifBlank { "Unknown" }
                )

                WorkDeskApprovalMiniBadge(
                    icon = Icons.Default.PriorityHigh,
                    text = task.priority.ifBlank { "Normal" }
                )

                WorkDeskApprovalMiniBadge(
                    icon = Icons.Default.Schedule,
                    text = task.dueDate ?: "No due date"
                )
            }

            if (showButtons) {
                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorkDeskApprovalActionButton(
                        text = "Reject",
                        icon = Icons.Default.Close,
                        color = Color(0xFFEF4444),
                        modifier = Modifier.weight(1f),
                        onClick = onRejectTask
                    )

                    WorkDeskApprovalActionButton(
                        text = "Approve",
                        icon = Icons.Default.Check,
                        color = Color(0xFF22C55E),
                        modifier = Modifier.weight(1f),
                        onClick = onApproveTask
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = approvalStatusMessage(task),
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private fun approvalStatusMessage(task: WorkTaskDto): String {
    return when {
        task.approvalStatus.equals("Approved", true) ->
            "This task has already been approved."

        task.approvalStatus.equals("Rejected", true) ->
            "This task has already been rejected."

        else ->
            "Approve and Reject buttons appear when task status is Awaiting Approval."
    }
}

private fun approvalFindContact(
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

private fun approvalDisplayName(
    extension: String,
    contacts: List<ContactUi>
): String {
    val clean =
        extension.trim()

    if (clean.isBlank()) {
        return "Unknown"
    }

    val contact =
        approvalFindContact(clean, contacts)

    if (contact == null) {
        return clean
    }

    val cleanName =
        contact.displayName
            .replace("(${contact.extension})", "")
            .replace("($clean)", "")
            .trim()
            .ifBlank { clean }

    return "$cleanName ($clean)"
}

private fun approvalCompanyLine(
    extension: String,
    contacts: List<ContactUi>
): String {
    val contact =
        approvalFindContact(extension, contacts)
            ?: return ""

    return when {
        contact.isExternal && contact.companyName.isNotBlank() ->
            "${contact.companyName} • External"

        contact.companyName.isNotBlank() ->
            contact.companyName

        else -> ""
    }
}

@Composable
private fun WorkDeskApprovalChip(
    text: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text.ifBlank { "Pending" },
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun WorkDeskApprovalMiniBadge(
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
private fun WorkDeskApprovalActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(46.dp)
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
                text = text,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WorkDeskApprovalEmptyState(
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