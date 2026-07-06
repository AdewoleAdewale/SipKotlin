package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MeetingHomeView(
    meetings: List<SipCoreMeetingDto>,
    onCreateMeeting: () -> Unit,
    onOpenMeeting: (SipCoreMeetingDto) -> Unit,
    onJoinMeeting: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var searchText by remember { mutableStateOf("") }

    val filteredMeetings =
        remember(meetings, searchText) {
            val q = searchText.trim().lowercase()

            if (q.isBlank()) {
                meetings
            } else {
                meetings.filter { meeting ->
                    meeting.title.lowercase().contains(q) ||
                            meeting.conferenceNumber.lowercase().contains(q) ||
                            meeting.status.lowercase().contains(q) ||
                            meeting.createdByExtension.lowercase().contains(q)
                }
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(18.dp)
    ) {
        Text(
            text = "SIPCore Meetings",
            color = SIPCoreColors.DarkBlue,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Secure voice meetings powered by your SIPCore phone system.",
            color = SIPCoreColors.TextSecondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCreateMeeting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.VideoCall, null)
                Spacer(Modifier.width(6.dp))
                Text("New Meeting")
            }

            OutlinedButton(
                onClick = onRefresh,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = SIPCoreColors.Primary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(6.dp))
                Text("Refresh")
            }
        }

        Spacer(Modifier.height(14.dp))

        MeetingSearchField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = "Search meetings"
        )

        Spacer(Modifier.height(14.dp))

        when {
            meetings.isEmpty() -> {
                EmptyMeetingCard(
                    title = "No meetings yet",
                    body = "Create a meeting and share the conference number with your team."
                )
            }

            filteredMeetings.isEmpty() -> {
                EmptyMeetingCard(
                    title = "No meeting found",
                    body = "Try another search keyword."
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredMeetings) { meeting ->
                        MeetingCard(
                            meeting = meeting,
                            onOpenMeeting = onOpenMeeting,
                            onJoinMeeting = onJoinMeeting
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeetingSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = SIPCoreColors.TextSecondary
            )
        },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = SIPCoreColors.TextSecondary
            )
        },
        trailingIcon = {
            if (value.isNotBlank()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = SIPCoreColors.TextSecondary
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        colors = sipCoreTextFieldColors(),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun EmptyMeetingCard(
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.VideoCall,
                contentDescription = null,
                tint = SIPCoreColors.Primary,
                modifier = Modifier.size(34.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = title,
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = body,
                color = SIPCoreColors.TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun MeetingCard(
    meeting: SipCoreMeetingDto,
    onOpenMeeting: (SipCoreMeetingDto) -> Unit,
    onJoinMeeting: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenMeeting(meeting) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SIPCoreColors.Primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoCall,
                        contentDescription = null,
                        tint = SIPCoreColors.Primary
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meeting.title.ifBlank { "SIPCore Meeting" },
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )

                    Text(
                        text = "Conference ${meeting.conferenceNumber}",
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 13.sp
                    )

                    if (meeting.createdByExtension.isNotBlank()) {
                        Text(
                            text = "Host ${meeting.createdByExtension}",
                            color = SIPCoreColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                MeetingStatusBadge(meeting.status)
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = { onJoinMeeting(meeting.conferenceNumber) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Call, null)
                Spacer(Modifier.width(6.dp))
                Text("Join Meeting")
            }
        }
    }
}

@Composable
private fun MeetingStatusBadge(status: String) {
    val cleanStatus = status.ifBlank { "Scheduled" }

    val bg =
        when (cleanStatus.lowercase()) {
            "live" -> SIPCoreColors.Success.copy(alpha = 0.14f)
            "ended", "expired", "cancelled" -> SIPCoreColors.Danger.copy(alpha = 0.12f)
            else -> SIPCoreColors.Primary.copy(alpha = 0.12f)
        }

    val fg =
        when (cleanStatus.lowercase()) {
            "live" -> SIPCoreColors.Success
            "ended", "expired", "cancelled" -> SIPCoreColors.Danger
            else -> SIPCoreColors.Primary
        }

    Text(
        text = cleanStatus,
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
fun MeetingCreateView(
    contacts: List<ContactUi>,
    currentExtension: String,
    onBack: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        participants: List<String>,
        isInstant: Boolean,
        isRecorded: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isInstant by remember { mutableStateOf(true) }
    var isRecorded by remember { mutableStateOf(false) }
    var selectedParticipants by remember { mutableStateOf(setOf<String>()) }
    var participantSearch by remember { mutableStateOf("") }

    val filteredContacts =
        remember(contacts, participantSearch, currentExtension) {
            val q = participantSearch.trim().lowercase()

            contacts
                .filter { it.extension != currentExtension }
                .filter { contact ->
                    q.isBlank() ||
                            contact.displayName.lowercase().contains(q) ||
                            contact.extension.lowercase().contains(q)
                }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(18.dp)
    ) {
        Text(
            text = "Create Meeting",
            color = SIPCoreColors.DarkBlue,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Set up a SIPCore conference room for your team.",
            color = SIPCoreColors.TextSecondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Meeting title") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = sipCoreTextFieldColors(),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            colors = sipCoreTextFieldColors(),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(Modifier.height(12.dp))

        MeetingOptionRow(
            checked = isInstant,
            title = "Start immediately",
            subtitle = "The meeting becomes live after creation.",
            onCheckedChange = { isInstant = it }
        )

        MeetingOptionRow(
            checked = isRecorded,
            title = "Record meeting",
            subtitle = "Enable recording on the conference room.",
            onCheckedChange = { isRecorded = it }
        )

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Invite participants",
                color = SIPCoreColors.DarkBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${selectedParticipants.size} selected",
                color = SIPCoreColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        MeetingSearchField(
            value = participantSearch,
            onValueChange = { participantSearch = it },
            placeholder = "Search participants"
        )

        Spacer(Modifier.height(10.dp))

        if (filteredContacts.isEmpty()) {
            EmptyMeetingCard(
                title = "No participants found",
                body = "Try another name or extension."
            )

            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredContacts) { contact ->
                    val selected = selectedParticipants.contains(contact.extension)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName.ifBlank { contact.extension },
                                    color = SIPCoreColors.DarkBlue,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    text = contact.extension,
                                    color = SIPCoreColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            Checkbox(
                                checked = selected,
                                onCheckedChange = {
                                    selectedParticipants =
                                        if (selected) {
                                            selectedParticipants - contact.extension
                                        } else {
                                            selectedParticipants + contact.extension
                                        }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = SIPCoreColors.Primary,
                                    uncheckedColor = SIPCoreColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = SIPCoreColors.Primary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Cancel")
            }

            Button(
                onClick = {
                    onCreate(
                        title.ifBlank { "SIPCore Meeting" },
                        description,
                        selectedParticipants.toList(),
                        isInstant,
                        isRecorded
                    )
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SIPCoreColors.Primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Create")
            }
        }
    }
}

@Composable
private fun MeetingOptionRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = SIPCoreColors.Primary,
                    uncheckedColor = SIPCoreColors.TextSecondary
                )
            )

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    text = title,
                    color = SIPCoreColors.DarkBlue,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = subtitle,
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
}

@Composable
fun MeetingDetailView(
    meeting: SipCoreMeetingDto?,
    meetingId: String,
    conferenceNumber: String,
    currentExtension: String,
    onBack: () -> Unit,
    onJoin: (String) -> Unit,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onRefreshLive: () -> Unit,
    liveMembersText: String
) {
    val title =
        meeting?.title?.ifBlank { "SIPCore Meeting" }
            ?: "SIPCore Meeting"

    val number =
        meeting?.conferenceNumber?.ifBlank { conferenceNumber }
            ?: conferenceNumber

    val status =
        meeting?.status ?: ""

    val isHost =
        meeting?.createdByExtension == currentExtension

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SIPCoreColors.Background)
            .systemBarsPadding()
            .padding(18.dp)
    ) {
        Text(
            text = title,
            color = SIPCoreColors.DarkBlue,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Meeting ID: $meetingId",
            color = SIPCoreColors.TextSecondary,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    text = "Conference Number",
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )

                Text(
                    text = number.ifBlank { "-" },
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(10.dp))

                MeetingStatusBadge(status)

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Participant PIN: ${meeting?.participantPin ?: "-"}",
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = { onJoin(number) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = SIPCoreColors.Primary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Call, null)
            Spacer(Modifier.width(8.dp))
            Text("Join Meeting")
        }

        Spacer(Modifier.height(10.dp))

        if (isHost) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onStart,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SIPCoreColors.Primary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Start")
                }

                OutlinedButton(
                    onClick = onEnd,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SIPCoreColors.Danger
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("End")
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onLock,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SIPCoreColors.Primary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Lock, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Lock")
                }

                OutlinedButton(
                    onClick = onUnlock,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SIPCoreColors.Primary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.LockOpen, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Unlock")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Live Members",
                        color = SIPCoreColors.DarkBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = onRefreshLive,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = SIPCoreColors.Primary
                        )
                    ) {
                        Icon(Icons.Default.Refresh, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = liveMembersText.ifBlank { "No live member data yet." },
                    color = SIPCoreColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = SIPCoreColors.Primary
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Back")
        }
    }
}

@Composable
private fun sipCoreTextFieldColors(): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = SIPCoreColors.DarkBlue,
        unfocusedTextColor = SIPCoreColors.DarkBlue,
        focusedLabelColor = SIPCoreColors.Primary,
        unfocusedLabelColor = SIPCoreColors.TextSecondary,
        focusedBorderColor = SIPCoreColors.Primary,
        unfocusedBorderColor = SIPCoreColors.TextSecondary.copy(alpha = 0.4f),
        cursorColor = SIPCoreColors.Primary,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )
}