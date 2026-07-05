package com.sipcore.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EmailSearchScreen(
    query: String,
    results: List<MailMessageDto>,
    loading: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenMessage: (MailMessageDto) -> Unit,
    onConvertToTask: (MailMessageDto) -> Unit
) {
    var searchText by remember(query) { mutableStateOf(query) }
    Column(modifier = Modifier.fillMaxSize().background(SIPCoreColors.Background).statusBarsPadding().navigationBarsPadding()) {
        EmailHeader("Search Mail", "from:, to:, subject:, has:attachment", onBack, onOpenDrawer, {}, showRefresh = false)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            label = { Text("Search email") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            trailingIcon = { IconButton(onClick = { onSearch(searchText) }) { Icon(Icons.Default.Search, contentDescription = "Search") } }
                        )
                        Text("Try: from:carlos subject:proposal has:attachment", color = SIPCoreColors.TextSecondary)
                    }
                }
            }
            if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            if (errorMessage.isNotBlank()) item { Text(errorMessage, color = SIPCoreColors.Danger) }
            if (!loading && results.isEmpty()) item { Text("No results found.", color = SIPCoreColors.TextSecondary, fontWeight = FontWeight.SemiBold) }
            items(results, key = { it.id }) { mail ->
                EmailMessageCard(mail, onOpen = { onOpenMessage(mail) }, onConvertToTask = { onConvertToTask(mail) })
            }
        }
    }
}
