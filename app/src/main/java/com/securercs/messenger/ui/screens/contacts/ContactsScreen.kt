package com.securercs.messenger.ui.screens.contacts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.securercs.messenger.contacts.ContactsProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen() {
    val context = LocalContext.current
    val contactsList = remember { mutableStateOf(listOf<String>()) }
    val error = remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            val provider = ContactsProvider(context)
            val contacts = provider.getContacts()

            if (contacts.isEmpty()) {
                error.value = "Keine Kontakte gefunden"
            } else {
                contactsList.value = contacts.map { contact ->
                    "${contact.name} - ${contact.phoneNumbers.firstOrNull() ?: contact.emails.firstOrNull() ?: "Keine Nummer"}"
                }
            }
        } catch (e: Exception) {
            error.value = "Fehler: ${e.localizedMessage}"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kontakte (${contactsList.value.size})") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (error.value.isNotEmpty()) {
                Text(
                    text = error.value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (contactsList.value.isEmpty()) {
                Text(
                    text = "Lädt Kontakte...",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                contactsList.value.forEach { contact ->
                    Text(
                        text = contact,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}
