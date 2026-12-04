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
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val approvalTasks = tasks.filter {
        it.requiresApproval && it.createdByExtension.trim().equals(extensionNumber.trim(), ignoreCase = true)
    }

    val pendingCount = approvalTasks.count { canShowApprovalButtons(it, extensionNumber) }
    val approvedCount = approvalTasks.count { it.approvalStatus.equals("Approved", true) }
    val rejectedCount = approvalTasks.count { it.approvalStatus.equals("Rejected", true) }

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
            WorkDeskApprovalsHeader(
                approvalCount = approvalTasks.size,
                extensionNumber = extensionNumber,
                onBack = onBack
            )

            Spacer(Modifier.height(14.dp))

            WorkDeskApprovalSummaryCard(
                pendingCount = pendingCount,
                approvedCount = approvedCount,
                rejectedCount = rejectedCount
            )

            Spacer(Modifier.height(16.dp))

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
                            title = "Unable to load approvals",
                            message = errorMessage
                        )
                    }
                }

                approvalTasks.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WorkDeskEmptyState(
                            icon = Icons.Default.Verified,
                            title = "No approval tasks",
                            message = "Tasks you created that require sign-off will appear here."
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        items(items = approvalTasks, key = { it.taskId }) { task ->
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
)
{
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
                text = "Approval Center",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Ext. $extensionNumber • $approvalCount tracked",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp
            )
        }

        AuroraGlassChip(text = "SIGN-OFF", accent = AuroraColors.Violet, showDot = true)
    }
}

@Composable
private fun WorkDeskApprovalSummaryCard(
    pendingCount: Int,
    approvedCount: Int,
    rejectedCount: Int
) {
    val total = pendingCount + approvedCount + rejectedCount

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auroraGlass(RoundedCornerShape(26.dp), fillAlpha = 0.09f)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuroraDonutChart(
            slices = listOf(
                AuroraChartSlice("Pending", pendingCount.toFloat(), AuroraColors.Amber),
                AuroraChartSlice("Approved", approvedCount.toFloat(), AuroraColors.Mint),
                AuroraChartSlice("Rejected", rejectedCount.toFloat(), AuroraColors.Rose)
            ),
            centerValue = total.toString(),
            centerLabel = "TOTAL",
            size = 98.dp,
            strokeWidth = 9.dp,
            darkSurface = true
        )

        Spacer(Modifier.width(18.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ApprovalLegendRow("Pending Review", pendingCount, AuroraColors.Amber)
            ApprovalLegendRow("Approved", approvedCount, AuroraColors.Mint)
            ApprovalLegendRow("Rejected", rejectedCount, AuroraColors.Rose)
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
private fun ApprovalLegendRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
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
    val showButtons = canShowApprovalButtons(task, extensionNumber)
    val approvalColor = when {
        task.approvalStatus.equals("Approved", true) -> AuroraColors.Mint
        task.approvalStatus.equals("Rejected", true) -> AuroraColors.Rose
        showButtons -> AuroraColors.Violet
        else -> AuroraColors.Amber
    }

    val creatorCompanyLine = approvalCompanyLine(task.createdByExtension, contacts)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .auroraGlass(RoundedCornerShape(24.dp), fillAlpha = 0.08f)
            .auroraBounceClick { onOpenTask() }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(approvalColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = approvalColor, modifier = Modifier.size(22.dp))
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
                    text = "By ${approvalDisplayName(task.createdByExtension, contacts)}",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp
                )
                if (creatorCompanyLine.isNotBlank()) {
                    Text(
                        text = creatorCompanyLine,
                        color = AuroraColors.Cyan.copy(alpha = 0.72f),
                        fontSize = 10.sp
                    )
                }
            }

            WorkDeskStatusPill(status = task.approvalStatus.ifBlank { task.status })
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
            WorkDeskApprovalMiniBadge(icon = Icons.Default.TaskAlt, text = task.status.ifBlank { "Unknown" })
            WorkDeskApprovalMiniBadge(icon = Icons.Default.PriorityHigh, text = task.priority.ifBlank { "Normal" })
            WorkDeskApprovalMiniBadge(icon = Icons.Default.Schedule, text = task.dueDate ?: "No due date")
        }

        if (showButtons) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AuroraColors.Rose.copy(alpha = 0.16f))
                        .border(1.dp, AuroraColors.Rose.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .auroraBounceClick { onRejectTask() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = AuroraColors.Rose, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reject", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF10B981), AuroraColors.Cyan))
                        )
                        .auroraBounceClick { onApproveTask() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Text(
                text = approvalStatusMessage(task),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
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