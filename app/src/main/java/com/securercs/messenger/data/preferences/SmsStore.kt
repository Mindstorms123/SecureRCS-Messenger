package com.securercs.messenger.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class SmsMessage(
    val id: String,
    val phoneNumber: String,
    val message: String,
    val timestamp: String,
    val isOutgoing: Boolean
)

data class SmsConversation(
    val phoneNumber: String,
    val lastMessage: String,
    val lastMessageTime: String,
    val messages: List<SmsMessage>
)

class SmsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("sms_store", Context.MODE_PRIVATE)
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")

    fun addSmsMessage(phoneNumber: String, message: String, isOutgoing: Boolean) {
        try {
            val timestamp = LocalDateTime.now().format(formatter)
            val id = System.currentTimeMillis().toString()

            // Speichere jede SMS einzeln mit eindeutigem Key
            val key = "sms_${System.currentTimeMillis()}_${phoneNumber.hashCode()}"
            val smsData = "$phoneNumber|$message|$timestamp|$isOutgoing"
            prefs.edit().putString(key, smsData).apply()

            Log.d("SmsStore", "SMS gespeichert: $phoneNumber - $message")
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Speichern der SMS: ${e.message}")
        }
    }

    fun getSmsMessages(phoneNumber: String): List<SmsMessage> {
        return try {
            val messages = mutableListOf<SmsMessage>()
            val allPrefs = prefs.all

            for ((key, value) in allPrefs) {
                if (key.startsWith("sms_") && value is String) {
                    val parts = value.split("|")
                    if (parts.size == 4 && parts[0] == phoneNumber) {
                        messages.add(
                            SmsMessage(
                                id = key,
                                phoneNumber = parts[0],
                                message = parts[1],
                                timestamp = parts[2],
                                isOutgoing = parts[3].toBoolean()
                            )
                        )
                    }
                }
            }
            messages
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Laden der SMS: ${e.message}")
            emptyList()
        }
    }

    fun getSmsConversations(): List<SmsConversation> {
        return try {
            val messages = getSmsMessagesAll()
            val phoneNumbers = messages.map { it.phoneNumber }.distinct()

            phoneNumbers.mapNotNull { phoneNumber ->
                val phoneMessages = messages.filter { it.phoneNumber == phoneNumber }
                if (phoneMessages.isNotEmpty()) {
                    val lastMsg = phoneMessages.lastOrNull()
                    SmsConversation(
                        phoneNumber = phoneNumber,
                        lastMessage = lastMsg?.message ?: "",
                        lastMessageTime = lastMsg?.timestamp ?: "",
                        messages = phoneMessages
                    )
                } else null
            }
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Laden der Konversationen: ${e.message}")
            emptyList()
        }
    }

    private fun getSmsMessagesAll(): List<SmsMessage> {
        return try {
            val messages = mutableListOf<SmsMessage>()
            val allPrefs = prefs.all

            for ((key, value) in allPrefs) {
                if (key.startsWith("sms_") && value is String) {
                    try {
                        val parts = value.split("|")
                        if (parts.size >= 4) {
                            messages.add(
                                SmsMessage(
                                    id = key,
                                    phoneNumber = parts[0],
                                    message = parts[1],
                                    timestamp = parts[2],
                                    isOutgoing = parts[3].toBoolean()
                                )
                            )
                        }
                    } catch (e: Exception) {
                        Log.w("SmsStore", "Konnte SMS nicht parsen: $value")
                    }
                }
            }
            messages
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearSms() {
        try {
            val allPrefs = prefs.all
            val editor = prefs.edit()
            for ((key, _) in allPrefs) {
                if (key.startsWith("sms_")) {
                    editor.remove(key)
                }
            }
            editor.apply()
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Löschen der SMS: ${e.message}")
        }
    }
}
