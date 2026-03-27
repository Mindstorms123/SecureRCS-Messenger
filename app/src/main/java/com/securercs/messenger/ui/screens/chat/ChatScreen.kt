package com.securercs.messenger.ui.screens.chat

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.securercs.messenger.data.model.ChatMessage
import com.securercs.messenger.data.model.Conversation
import com.securercs.messenger.data.preferences.SmsStore
import com.securercs.messenger.data.remote.sms.SmsClient
import com.securercs.messenger.data.repository.MessengerRepository
import com.securercs.messenger.ui.components.Avatar
import com.securercs.messenger.ui.components.MessageBubble
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val conversation = remember { mutableStateOf<Conversation?>(null) }
    val messages = remember { mutableStateOf(emptyList<ChatMessage>()) }
    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(conversationId) {
        // Load conversation and messages
        val conv = MessengerRepository.getConversationById(conversationId)
        conversation.value = conv

        val msgs = MessengerRepository.getMessagesForConversation(conversationId)
        messages.value = msgs

        if (msgs.isNotEmpty()) {
            listState.animateScrollToItem(msgs.size - 1)
        }
    }

    if (conversation.value == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Lädt Konversation...")
        }
        return
    }

    val serviceColor = MessengerRepository.getServiceColor(conversation.value!!.service)
    val isSms = conversation.value!!.service == "sms" || conversationId.startsWith("sms_")

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
                    }
                },
                title = {
                    conversation.value?.let { conv ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Avatar(
                                initials = conv.avatarInitials,
                                backgroundColor = conv.avatarColor,
                                size = 36.dp
                            )
                            Column {
                                Text(
                                    text = conv.contactName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = conv.service.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Call, contentDescription = "Anruf")
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Mehr")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 8.dp)
            ) {
                items(messages.value, key = { it.id }) { message ->
                    MessageBubble(
                        content = message.content,
                        timestamp = message.timestamp,
                        isOutgoing = message.isOutgoing,
                        status = message.status,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .imePadding(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {}) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "Datei anhängen",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    modifier = Modifier
                        .weight(1f),
                    placeholder = { Text("Nachricht...") },
                    maxLines = 3,
                )

                IconButton(
                    onClick = {
                        if (messageText.isNotEmpty()) {
                            if (isSms) {
                                // Send SMS
                                val smsClient = SmsClient(context)
                                val phoneNumber = conversation.value!!.contactHandle
                                scope.launch {
                                    // Check if it's a test number
                                    if (phoneNumber == "+TEST") {
                                        // Send test message
                                        val smsStore = SmsStore(context)
                                        val sentMessage = messageText
                                        smsStore.addSmsMessage(phoneNumber, sentMessage, isOutgoing = true)
                                        snackbarHostState.showSnackbar("Test-Nachricht gesendet")
                                        messageText = ""

                                        // Simulate response after 1 second
                                        delay(1000)
                                        val echoResponse = "Echo: $sentMessage"
                                        smsStore.addSmsMessage(phoneNumber, echoResponse, isOutgoing = false)
                                    } else {
                                        val result = smsClient.sendSms(phoneNumber, messageText)
                                        result.onSuccess {
                                            val smsStore = SmsStore(context)
                                            smsStore.addSmsMessage(phoneNumber, messageText, isOutgoing = true)
                                            snackbarHostState.showSnackbar("SMS gesendet")
                                            messageText = ""
                                        }
                                        result.onFailure { error ->
                                            snackbarHostState.showSnackbar("SMS-Fehler: ${error.message}")
                                        }
                                    }
                                }
                            } else {
                                // Send via other service
                                MessengerRepository.sendMessage(conversationId, messageText)
                                messageText = ""
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Senden",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
