package com.sipcore.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmailAccountSetupView(
    state: SipUiState,
    onClose: () -> Unit,
    onStartOAuth: (String) -> Unit,
    onConnectManual: (ConnectMailAccountRequest) -> Unit
) {
    var provider by remember { mutableStateOf("Microsoft365") }
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var imapHost by remember { mutableStateOf("") }
    var smtpHost by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf("") }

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

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Link, contentDescription = null, tint = SIPCoreColors.Primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose Provider", color = SIPCoreColors.DarkBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    ProviderChipRow(provider) { provider = it }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when (provider) {
                            "Microsoft365" -> "Connect Outlook, Microsoft 365 or Exchange Online using OAuth."
                            "GoogleWorkspace" -> "Connect Gmail or Google Workspace using OAuth."
                            "Exchange" -> "Use Exchange/IMAP settings for corporate mailboxes."
                            else -> "Use IMAP for receiving mail and SMTP for sending mail."
                        },
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 13.sp
                    )
                    if (provider == "Microsoft365" || provider == "GoogleWorkspace") {
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { onStartOAuth(provider) }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = SIPCoreColors.Primary)) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Continue Secure Login")
                        }
                    } else {
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(email, { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(displayName, { displayName = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(password, { password = it }, label = { Text("Password / App Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(imapHost, { imapHost = it }, label = { Text("IMAP Host") }, placeholder = { Text("imap.company.com") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(smtpHost, { smtpHost = it }, label = { Text("SMTP Host") }, placeholder = { Text("smtp.company.com") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
                        if (localError.isNotBlank()) { Spacer(Modifier.height(10.dp)); Text(localError, color = SIPCoreColors.Danger, fontSize = 13.sp) }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                val cleanEmail = email.trim()
                                val cleanUser = username.trim().ifBlank { cleanEmail }
                                if (cleanEmail.isBlank() || password.isBlank() || imapHost.isBlank() || smtpHost.isBlank()) {
                                    localError = "Email, password, IMAP host and SMTP host are required."
                                    return@Button
                                }
                                localError = ""
                                onConnectManual(ConnectMailAccountRequest(state.companyId, state.extension.trim(), provider, cleanEmail, displayName.trim(), cleanUser, password, imapHost.trim(), 993, true, smtpHost.trim(), 587, true, true))
                                onClose()
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SIPCoreColors.Primary)
                        ) { Text("Connect Mailbox") }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderChipRow(selected: String, onSelected: (String) -> Unit) {
    val providers = listOf("Microsoft365" to "Microsoft 365", "GoogleWorkspace" to "Google Workspace", "Exchange" to "Exchange", "IMAP" to "IMAP/SMTP")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        providers.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (key, label) ->
                    FilterChip(
                        selected = selected == key,
                        onClick = { onSelected(key) },
                        modifier = Modifier.weight(1f),
                        label = { Text(label, color = if (selected == key) Color.White else SIPCoreColors.DarkBlue, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SIPCoreColors.Primary, selectedLabelColor = Color.White, containerColor = Color(0xFFF4F7FB), labelColor = SIPCoreColors.DarkBlue),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected == key, borderColor = SIPCoreColors.Border, selectedBorderColor = SIPCoreColors.Primary)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyEmailState(onConnectEmail: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp).navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Email, contentDescription = null, tint = SIPCoreColors.Primary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("Connect Corporate Email", color = SIPCoreColors.DarkBlue, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text("Connect Microsoft 365, Google Workspace, Exchange, IMAP or SMTP so emails can live beside calls, chats and WorkDesk tasks.", color = SIPCoreColors.TextSecondary)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onConnectEmail, shape = RoundedCornerShape(50)) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Add Email Account") }
            }
        }
    }
}
