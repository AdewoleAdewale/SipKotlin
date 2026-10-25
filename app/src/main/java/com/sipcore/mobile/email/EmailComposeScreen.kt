package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailComposeScreen(
    activeMailAccount: MailAccountDto?,
    mode: String,
    sourceMail: MailMessageDetailDto?,
    initialBody: String = "",
    onBack: () -> Unit,
    onSend: (EmailComposeRequest) -> Unit,
    sending: Boolean = false,
    sendError: String = "",
    selectedAttachments: List<EmailComposeAttachment> = emptyList(),
    onPickAttachments: () -> Unit = {},
    onRemoveAttachment: (EmailComposeAttachment) -> Unit = {},
    onPickPhoto: () -> Unit = onPickAttachments,
    onRecordVoice: () -> Unit = {},
    onSaveDraft: (EmailComposeRequest) -> Unit = {},
    onAiAssist: (String) -> Unit = {},
    extensionNumber: String,
) {
    var to by remember { mutableStateOf("") }
    var cc by remember { mutableStateOf("") }
    var bcc by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var showCcBcc by remember { mutableStateOf(false) }

    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var bullets by remember { mutableStateOf(false) }
    var numbered by remember { mutableStateOf(false) }

    var align by remember { mutableStateOf("Left") }
    var textColor by remember { mutableStateOf("Default") }
    var priority by remember { mutableStateOf("Normal") }
    var readReceipt by remember { mutableStateOf(false) }
    var scheduleSend by remember { mutableStateOf(false) }
    var signatureEnabled by remember { mutableStateOf(true) }
    var selectedTemplate by remember { mutableStateOf("None") }
    var linkText by remember { mutableStateOf("") }
    // This state is owned by MainActivity so a failed request can re-enable
    // Send without resetting the recipient, subject or message body.
    val isSending = sending

    val accountId = activeMailAccount?.id ?: 0L

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = SIPCoreColors.TextPrimary,
        unfocusedTextColor = SIPCoreColors.TextPrimary,
        focusedLabelColor = SIPCoreColors.DarkBlue,
        unfocusedLabelColor = SIPCoreColors.TextSecondary,
        focusedBorderColor = SIPCoreColors.Primary,
        unfocusedBorderColor = SIPCoreColors.Border,
        cursorColor = SIPCoreColors.Primary,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = SIPCoreColors.Primary,
        selectedLabelColor = Color.White,
        containerColor = Color(0xFFF4F7FB),
        labelColor = SIPCoreColors.DarkBlue
    )

    val outlinedButtonColors =
        ButtonDefaults.outlinedButtonColors(
            contentColor = SIPCoreColors.DarkBlue,
            containerColor = Color.White
        )

    LaunchedEffect(
        mode,
        sourceMail?.id,
        activeMailAccount?.emailAddress,
        initialBody
    ) {
        val myEmail =
            activeMailAccount
                ?.emailAddress
                ?.trim()
                ?.lowercase()
                .orEmpty()

        val cleanInitialBody =
            initialBody.trim()

        val originalBody =
            cleanMailText(
                sourceMail
                    ?.bodyText
                    ?.ifBlank {
                        sourceMail.bodyHtml
                    }
                    .orEmpty()
            )

        val originalMessage =
            buildString {
                if (sourceMail != null) {
                    appendLine()
                    appendLine()
                    appendLine("---- Original Message ----")
                    appendLine(
                        "From: ${
                            sourceMail.fromName.ifBlank {
                                sourceMail.fromEmail
                            }
                        } <${sourceMail.fromEmail}>"
                    )

                    if (!sourceMail.receivedAtUtc.isNullOrBlank()) {
                        appendLine(
                            "Date: ${sourceMail.receivedAtUtc}"
                        )
                    }

                    if (sourceMail.subject.isNotBlank()) {
                        appendLine(
                            "Subject: ${sourceMail.subject}"
                        )
                    }

                    appendLine()

                    if (originalBody.isNotBlank()) {
                        append(originalBody)
                    }
                }
            }

        when (mode) {
            "reply" -> {
                to = sourceMail?.fromEmail.orEmpty()
                cc = ""
                bcc = ""
                showCcBcc = false

                subject =
                    sourceMail
                        ?.subject
                        ?.let {
                            if (it.startsWith("Re:", true)) {
                                it
                            } else {
                                "Re: $it"
                            }
                        }
                        .orEmpty()

                body =
                    buildString {
                        if (cleanInitialBody.isNotBlank()) {
                            append(cleanInitialBody)
                        }

                        append(originalMessage)
                    }
            }

            "replyAll" -> {
                val allTo =
                    buildReplyAllToList(
                        sourceMail,
                        myEmail
                    )

                val allCc =
                    buildReplyAllCcList(
                        sourceMail,
                        myEmail,
                        allTo
                    )

                to = allTo.joinToString(", ")
                cc = allCc.joinToString(", ")
                bcc = ""
                showCcBcc = allCc.isNotEmpty()

                subject =
                    sourceMail
                        ?.subject
                        ?.let {
                            if (it.startsWith("Re:", true)) {
                                it
                            } else {
                                "Re: $it"
                            }
                        }
                        .orEmpty()

                body =
                    buildString {
                        if (cleanInitialBody.isNotBlank()) {
                            append(cleanInitialBody)
                        }

                        append(originalMessage)
                    }
            }

            "forward" -> {
                to = ""
                cc = ""
                bcc = ""
                showCcBcc = false

                subject =
                    sourceMail
                        ?.subject
                        ?.let {
                            if (it.startsWith("Fwd:", true)) {
                                it
                            } else {
                                "Fwd: $it"
                            }
                        }
                        .orEmpty()

                body =
                    buildString {
                        if (cleanInitialBody.isNotBlank()) {
                            append(cleanInitialBody)
                            appendLine()
                            appendLine()
                        }

                        appendLine("---- Forwarded Message ----")

                        if (sourceMail != null) {
                            appendLine(
                                "From: ${
                                    sourceMail.fromName.ifBlank {
                                        sourceMail.fromEmail
                                    }
                                } <${sourceMail.fromEmail}>"
                            )

                            if (!sourceMail.receivedAtUtc.isNullOrBlank()) {
                                appendLine(
                                    "Date: ${sourceMail.receivedAtUtc}"
                                )
                            }

                            if (sourceMail.subject.isNotBlank()) {
                                appendLine(
                                    "Subject: ${sourceMail.subject}"
                                )
                            }

                            appendLine()

                            if (originalBody.isNotBlank()) {
                                append(originalBody)
                            }
                        }
                    }
            }

            else -> {
                to = ""
                cc = ""
                bcc = ""
                subject = ""
                showCcBcc = false
                body = cleanInitialBody
            }
        }

    }

    val htmlBody =
        remember(
            body,
            bold,
            italic,
            underline,
            bullets,
            numbered,
            align,
            textColor,
            signatureEnabled
        ) {
            buildEnterpriseHtmlBody(
                body,
                bold,
                italic,
                underline,
                bullets,
                numbered,
                align,
                textColor,
                signatureEnabled,
                activeMailAccount?.emailAddress ?: ""
            )
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        EmailHeader(
            title =
                when (mode) {
                    "reply" -> "Reply Email"
                    "replyAll" -> "Reply All"
                    "forward" -> "Forward Email"
                    else -> "New Email"
                },
            subtitle = activeMailAccount?.emailAddress ?: "No mailbox selected",
            onBack = onBack,
            onOpenDrawer = {},
            onRefresh = {},
            showRefresh = false
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 140.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "From: ${activeMailAccount?.emailAddress ?: "No mailbox"}",
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        OutlinedTextField(
                            value = to,
                            onValueChange = { to = it },
                            label = { Text("To") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = fieldColors,
                            enabled = !isSending
                        )

                        TextButton(
                            onClick = { showCcBcc = !showCcBcc },
                            enabled = !isSending
                        ) {
                            Text(
                                text = if (showCcBcc) "Hide CC/BCC" else "Add CC/BCC",
                                color = SIPCoreColors.Primary
                            )
                        }

                        if (showCcBcc) {
                            OutlinedTextField(
                                value = cc,
                                onValueChange = { cc = it },
                                label = { Text("CC") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = fieldColors,
                                enabled = !isSending
                            )

                            OutlinedTextField(
                                value = bcc,
                                onValueChange = { bcc = it },
                                label = { Text("BCC") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = fieldColors,
                                enabled = !isSending
                            )
                        }

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = fieldColors,
                            enabled = !isSending
                        )

                        ComposeToolbar(
                            bold = bold,
                            italic = italic,
                            underline = underline,
                            bullets = bullets,
                            numbered = numbered,
                            align = align,
                            textColor = textColor,
                            chipColors = chipColors,
                            outlinedButtonColors = outlinedButtonColors,
                            onBold = { bold = !bold },
                            onItalic = { italic = !italic },
                            onUnderline = { underline = !underline },
                            onBullets = { bullets = !bullets },
                            onNumbered = { numbered = !numbered },
                            onAlign = { align = it },
                            onTextColor = { textColor = it },
                            onAttach = onPickAttachments,
                            onPhoto = onPickPhoto,
                            onVoice = onRecordVoice,
                            onEmoji = { body += " 😊" },
                            onInsertLink = {
                                if (linkText.isNotBlank()) {
                                    body += "\n$linkText"
                                    linkText = ""
                                }
                            }
                        )

                        OutlinedTextField(
                            value = linkText,
                            onValueChange = { linkText = it },
                            label = { Text("Insert hyperlink") },
                            placeholder = { Text("https://example.com") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = fieldColors,
                            enabled = !isSending
                        )

                        if (selectedAttachments.isNotEmpty()) {
                            AttachmentPreviewList(
                                attachments = selectedAttachments,
                                onRemoveAttachment = onRemoveAttachment
                            )
                        }

                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = {
                                Text(
                                    if (initialBody.isNotBlank()) {
                                        "Message — AI draft loaded"
                                    } else {
                                        "Message"
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            maxLines = 24,
                            colors = fieldColors,
                            enabled = !isSending
                        )

                        ComposeEnterpriseOptions(
                            priority = priority,
                            onPriorityChange = { priority = it },
                            readReceipt = readReceipt,
                            onReadReceiptChange = { readReceipt = it },
                            scheduleSend = scheduleSend,
                            onScheduleSendChange = { scheduleSend = it },
                            signatureEnabled = signatureEnabled,
                            onSignatureChange = { signatureEnabled = it },
                            selectedTemplate = selectedTemplate,
                            onTemplateSelected = {
                                selectedTemplate = it
                                body = applyMailTemplate(it, body)
                            },
                            onAiAssist = { onAiAssist(body) },
                            chipColors = chipColors,
                            outlinedButtonColors = outlinedButtonColors
                        )

                        if (isSending) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFEAF2FF)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = SIPCoreColors.Primary
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Text(
                                        text = "Sending email, please wait...",
                                        color = SIPCoreColors.DarkBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        if (sendError.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFFFEBEE)
                                )
                            ) {
                                Text(
                                    text = sendError,
                                    modifier = Modifier.padding(14.dp),
                                    color = Color(0xFFB71C1C),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (accountId > 0L && !isSending) {
                                        onSaveDraft(
                                            EmailComposeRequest(
                                                accountId = accountId,
                                                extensionNumber = extensionNumber.trim(),
                                                to = splitEmails(to),
                                                cc = splitEmails(cc),
                                                bcc = splitEmails(bcc),
                                                subject = subject.trim(),
                                                bodyHtml = htmlBody,
                                                bodyText = body,
                                                attachments = selectedAttachments,
                                                priority = priority,
                                                readReceipt = readReceipt,
                                                scheduleSend = scheduleSend
                                            )
                                        )
                                    }
                                },
                                enabled = !isSending,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = outlinedButtonColors
                            ) {
                                Text(
                                    text = "Save Draft",
                                    color = SIPCoreColors.DarkBlue,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    if (accountId > 0L && !isSending) {
                                        onSend(
                                            EmailComposeRequest(
                                                accountId = accountId,
                                                extensionNumber = extensionNumber.trim(),
                                                to = splitEmails(to),
                                                cc = splitEmails(cc),
                                                bcc = splitEmails(bcc),
                                                subject = subject.trim(),
                                                bodyHtml = htmlBody,
                                                bodyText = body,
                                                attachments = selectedAttachments,
                                                priority = priority,
                                                readReceipt = readReceipt,
                                                scheduleSend = scheduleSend
                                            )
                                        )
                                    }
                                },
                                enabled = accountId > 0L && !isSending,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSending) Color.Gray else SIPCoreColors.Primary,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color.Gray,
                                    disabledContentColor = Color.White
                                )
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        text = "Sending...",
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )

                                    Spacer(Modifier.width(6.dp))

                                    Text(
                                        text = if (scheduleSend) "Schedule" else "Send",
                                        maxLines = 1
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
fun ComposeToolbar(
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    bullets: Boolean,
    numbered: Boolean,
    align: String,
    textColor: String,
    chipColors: SelectableChipColors,
    outlinedButtonColors: ButtonColors,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onBullets: () -> Unit,
    onNumbered: () -> Unit,
    onAlign: (String) -> Unit,
    onTextColor: (String) -> Unit,
    onAttach: () -> Unit,
    onPhoto: () -> Unit,
    onVoice: () -> Unit,
    onEmoji: () -> Unit,
    onInsertLink: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComposeChip("B", bold, chipColors, onBold)
            ComposeChip("I", italic, chipColors, onItalic)
            ComposeChip("U", underline, chipColors, onUnderline)
            ComposeChip("• List", bullets, chipColors, onBullets)
            ComposeChip("1. List", numbered, chipColors, onNumbered)
            ComposeChip("Left", align == "Left", chipColors) { onAlign("Left") }
            ComposeChip("Center", align == "Center", chipColors) { onAlign("Center") }
            ComposeChip("Right", align == "Right", chipColors) { onAlign("Right") }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactComposeButton("File", outlinedButtonColors, onAttach) {
                Icon(
                    Icons.Default.AttachFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            CompactComposeButton("Photo", outlinedButtonColors, onPhoto)
            CompactComposeButton("Voice", outlinedButtonColors, onVoice)
            CompactComposeButton("Emoji", outlinedButtonColors, onEmoji)

            CompactComposeButton("Link", outlinedButtonColors, onInsertLink) {
                Icon(
                    Icons.Default.Link,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            ComposeChip("Blue", textColor == "Blue", chipColors) { onTextColor("Blue") }
            ComposeChip("Red", textColor == "Red", chipColors) { onTextColor("Red") }
        }
    }
}

@Composable
fun CompactComposeButton(
    text: String,
    colors: ButtonColors,
    onClick: () -> Unit,
    icon: @Composable (() -> Unit)? = null
) {
    OutlinedButton(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(6.dp))
        }

        Text(
            text = text,
            color = SIPCoreColors.DarkBlue,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun ComposeChip(
    label: String,
    selected: Boolean,
    chipColors: SelectableChipColors,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        colors = chipColors,
        label = {
            Text(
                text = label,
                color = if (selected) Color.White else SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    )
}

@Composable
fun AttachmentPreviewList(
    attachments: List<EmailComposeAttachment>,
    onRemoveAttachment: (EmailComposeAttachment) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        attachments.forEach { attachment ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = null,
                        tint = SIPCoreColors.DarkBlue
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        text = attachment.fileName,
                        modifier = Modifier.weight(1f),
                        color = SIPCoreColors.DarkBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    IconButton(
                        onClick = { onRemoveAttachment(attachment) }
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove",
                            tint = SIPCoreColors.Danger
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ComposeEnterpriseOptions(
    priority: String,
    onPriorityChange: (String) -> Unit,
    readReceipt: Boolean,
    onReadReceiptChange: (Boolean) -> Unit,
    scheduleSend: Boolean,
    onScheduleSendChange: (Boolean) -> Unit,
    signatureEnabled: Boolean,
    onSignatureChange: (Boolean) -> Unit,
    selectedTemplate: String,
    onTemplateSelected: (String) -> Unit,
    onAiAssist: () -> Unit,
    chipColors: SelectableChipColors,
    outlinedButtonColors: ButtonColors
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F7FB))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Enterprise Options",
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("High", "Normal", "Low").forEach {
                    ComposeChip(
                        label = "Priority: $it",
                        selected = priority == it,
                        chipColors = chipColors
                    ) {
                        onPriorityChange(it)
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComposeChip("Read Receipt", readReceipt, chipColors) {
                    onReadReceiptChange(!readReceipt)
                }

                ComposeChip("Schedule Send", scheduleSend, chipColors) {
                    onScheduleSendChange(!scheduleSend)
                }

                ComposeChip("Signature", signatureEnabled, chipColors) {
                    onSignatureChange(!signatureEnabled)
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("None", "Follow Up", "Meeting", "Support", "Sales").forEach {
                    ComposeChip(
                        label = it,
                        selected = selectedTemplate == it,
                        chipColors = chipColors
                    ) {
                        onTemplateSelected(it)
                    }
                }

                CompactComposeButton(
                    text = "AI Assist",
                    colors = outlinedButtonColors,
                    onClick = onAiAssist
                )
            }
        }
    }
}
