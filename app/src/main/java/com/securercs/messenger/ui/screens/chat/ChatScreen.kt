package com.securercs.messenger.ui.screens.chat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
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
import com.securercs.messenger.utils.formatFileSize
import com.securercs.messenger.utils.getRealPathFromUri
import com.securercs.messenger.utils.getMimeType
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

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
    var showMenuDropdown by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val smsStore = remember { SmsStore(context) }
    var isBlocked by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }

    var showAttachmentSheet by remember { mutableStateOf(false) }
    var selectedAttachmentUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAttachmentName by remember { mutableStateOf("") }
    var selectedAttachmentSize by remember { mutableStateOf("") }
    var tempImageUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempImageUri != null) {
            try {
                val cursor = context.contentResolver.query(tempImageUri!!, arrayOf(OpenableColumns.SIZE), null, null, null)
                cursor?.use { c ->
                    if (c.moveToFirst()) {
                        val size = c.getLong(c.getColumnIndexOrThrow(OpenableColumns.SIZE))
                        selectedAttachmentUri = tempImageUri
                        selectedAttachmentName = "Photo_${System.currentTimeMillis()}.jpg"
                        selectedAttachmentSize = formatFileSize(size)
                        showAttachmentSheet = true
                    }
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Fehler beim Laden des Fotos: ${e.message}")
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                cursor?.use { c ->
                    if (c.moveToFirst()) {
                        val displayName = c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        val size = c.getLong(c.getColumnIndexOrThrow(OpenableColumns.SIZE))
                        selectedAttachmentUri = uri
                        selectedAttachmentName = displayName
                        selectedAttachmentSize = formatFileSize(size)
                        showAttachmentSheet = true
                    }
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Fehler beim Laden der Datei: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(conversationId) {
        // Load conversation and messages
        val conv = MessengerRepository.getConversationById(conversationId)
        conversation.value = conv

        val msgs = MessengerRepository.getMessagesForConversation(conversationId)
        messages.value = msgs

        // Load block/mute status
        if (conv != null && (conv.service == "sms" || conv.id.startsWith("sms_"))) {
            isBlocked = smsStore.isBlocked(conv.contactHandle)
            isMuted = smsStore.isMuted(conv.contactHandle)
        }

        if (msgs.isNotEmpty()) {
            // Scroll to top (showing newest messages)
            listState.animateScrollToItem(0)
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
                    IconButton(onClick = {
                        if (isSms && conversation.value != null) {
                            val phoneNumber = conversation.value!!.contactHandle
                            try {
                                val intent = Intent(Intent.ACTION_CALL).apply {
                                    data = Uri.parse("tel:$phoneNumber")
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Anruf nicht möglich: ${e.message}")
                                }
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Anrufe nur für SMS verfügbar")
                            }
                        }
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "Anruf")
                    }
                    Box {
                        IconButton(onClick = { showMenuDropdown = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Mehr")
                        }
                        DropdownMenu(
                            expanded = showMenuDropdown,
                            onDismissRequest = { showMenuDropdown = false }
                        ) {
                            // Block/Unblock
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                                text = { Text(if (isBlocked) "Entsperren" else "Blockieren") },
                                onClick = {
                                    if (conversation.value != null) {
                                        if (isBlocked) {
                                            smsStore.unblockNumber(conversation.value!!.contactHandle)
                                            isBlocked = false
                                        } else {
                                            smsStore.blockNumber(conversation.value!!.contactHandle)
                                            isBlocked = true
                                        }
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isBlocked) "Nummer blockiert" else "Blockierung aufgehoben"
                                            )
                                        }
                                    }
                                    showMenuDropdown = false
                                }
                            )

                            // Mute/Unmute
                            DropdownMenuItem(
                                leadingIcon = { Icon(if (isMuted) Icons.Default.VolumeUp else Icons.Default.VolumeOff, contentDescription = null) },
                                text = { Text(if (isMuted) "Benachrichtigungen an" else "Benachrichtigungen aus") },
                                onClick = {
                                    if (conversation.value != null) {
                                        if (isMuted) {
                                            smsStore.unmuteNumber(conversation.value!!.contactHandle)
                                            isMuted = false
                                        } else {
                                            smsStore.muteNumber(conversation.value!!.contactHandle)
                                            isMuted = true
                                        }
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isMuted) "Stummgeschaltet" else "Laut aktiviert"
                                            )
                                        }
                                    }
                                    showMenuDropdown = false
                                }
                            )

                            // Mark as read
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                text = { Text("Alle als gelesen") },
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Alle Nachrichten als gelesen markiert")
                                    }
                                    showMenuDropdown = false
                                }
                            )

                            // Delete Chat
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("Chat löschen", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenuDropdown = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }

                    // Delete Confirmation Dialog
                    if (showDeleteConfirm) {
                        AlertDialog(
                            onDismissRequest = { showDeleteConfirm = false },
                            title = { Text("Chat löschen?") },
                            text = { Text("Alle Nachrichten mit ${conversation.value?.contactName} werden gelöscht. Dies kann nicht rückgängig gemacht werden.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            if (isSms && conversation.value != null) {
                                                smsStore.clearSmsForNumber(conversation.value!!.contactHandle)
                                                snackbarHostState.showSnackbar("Chat gelöscht")
                                                showDeleteConfirm = false
                                                onBackClick()
                                            }
                                        }
                                    }
                                ) {
                                    Text("Löschen", color = MaterialTheme.colorScheme.error)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteConfirm = false }) {
                                    Text("Abbrechen")
                                }
                            }
                        )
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                reverseLayout = true
            ) {
                items(messages.value.reversed(), key = { it.id }) { message ->
                    Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                        MessageBubble(
                            content = message.content,
                            timestamp = message.timestamp,
                            isOutgoing = message.isOutgoing,
                            status = message.status,
                        )

                        // Show unread indicator for incoming messages
                        if (!message.isOutgoing) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .background(
                                        MaterialTheme.colorScheme.error,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(4.dp)
                            ) {
                                Text(
                                    "1",
                                    color = MaterialTheme.colorScheme.onError,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .imePadding(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Box {
                    var showAttachmentMenu by remember { mutableStateOf(false) }

                    IconButton(
                        onClick = {
                            if (isSms) {
                                showAttachmentMenu = true
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Anhänge nur für SMS verfügbar")
                                }
                            }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.AttachFile,
                            contentDescription = "Datei anhängen",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    DropdownMenu(
                        expanded = showAttachmentMenu,
                        onDismissRequest = { showAttachmentMenu = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.AttachFile, contentDescription = null) },
                            text = { Text("Galerie") },
                            onClick = {
                                showAttachmentMenu = false
                                galleryLauncher.launch("image/*")
                            }
                        )

                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.PhotoCamera, contentDescription = null) },
                            text = { Text("Kamera") },
                            onClick = {
                                showAttachmentMenu = false
                                try {
                                    val photoFile = File(context.cacheDir, "photo_${System.currentTimeMillis()}.jpg")
                                    photoFile.createNewFile()
                                    tempImageUri = FileProvider.getUriForFile(context, "com.securercs.messenger.debug.fileprovider", photoFile)
                                    cameraLauncher.launch(tempImageUri!!)
                                } catch (e: Exception) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Fehler: ${e.message}")
                                    }
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 120.dp),
                    placeholder = { Text("Nachricht...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    singleLine = false,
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
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Senden",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    // Attachment Preview Sheet
    if (showAttachmentSheet && selectedAttachmentUri != null) {
        AttachmentPreviewSheet(
            uri = selectedAttachmentUri!!,
            name = selectedAttachmentName,
            size = selectedAttachmentSize,
            onSend = {
                scope.launch {
                    if (conversation.value != null && isSms) {
                        val phoneNumber = conversation.value!!.contactHandle
                        val smsClient = SmsClient(context)
                        try {
                            val filePath = getRealPathFromUri(context, selectedAttachmentUri!!)
                            val mimeType = getMimeType(selectedAttachmentUri!!)
                            val result = smsClient.sendMms(phoneNumber, filePath, mimeType)
                            result.onSuccess {
                                snackbarHostState.showSnackbar("MMS gesendet")
                                selectedAttachmentUri = null
                                showAttachmentSheet = false
                            }
                            result.onFailure {
                                snackbarHostState.showSnackbar("MMS-Fehler: ${it.message}")
                            }
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Fehler: ${e.message}")
                        }
                    }
                }
            },
            onCancel = {
                selectedAttachmentUri = null
                showAttachmentSheet = false
            }
        )
    }
}

@Composable
fun AttachmentPreviewSheet(
    uri: Uri,
    name: String,
    size: String,
    onSend: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Header with close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Datei senden",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Schließen",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Image Preview
            val bitmap = remember {
                try {
                    val fd = context.contentResolver.openFileDescriptor(uri, "r")?.fileDescriptor
                    if (fd != null) {
                        android.graphics.BitmapFactory.decodeFileDescriptor(fd)
                    } else null
                } catch (e: Exception) {
                    null
                }
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // File Info
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )

                Text(
                    text = size,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Abbrechen", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onSend,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Senden", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
