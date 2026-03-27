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
    private var messageCache: Map<String, List<SmsMessage>>? = null
    private var conversationCache: List<SmsConversation>? = null
    private val blockedNumbers = mutableSetOf<String>()
    private val mutedNumbers = mutableSetOf<String>()

    init {
        // Load blocked/muted numbers from SharedPreferences
        blockedNumbers.addAll(prefs.getStringSet("blocked_numbers", setOf()) ?: setOf())
        mutedNumbers.addAll(prefs.getStringSet("muted_numbers", setOf()) ?: setOf())
    }

    fun addSmsMessage(phoneNumber: String, message: String, isOutgoing: Boolean) {
        try {
            val timestamp = LocalDateTime.now().format(formatter)

            // Speichere jede SMS einzeln mit eindeutigem Key
            val key = "sms_${System.currentTimeMillis()}_${phoneNumber.hashCode()}"
            val smsData = "$phoneNumber|$message|$timestamp|$isOutgoing"
            prefs.edit().putString(key, smsData).commit()

            Log.d("SmsStore", "SMS gespeichert: $phoneNumber - $message")

            // Invalidate caches
            messageCache = null
            conversationCache = null
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Speichern der SMS: ${e.message}")
        }
    }

    fun getSmsMessages(phoneNumber: String): List<SmsMessage> {
        return try {
            // Check cache first
            messageCache?.get(phoneNumber)?.let { return it }

            // Load from SharedPreferences if not cached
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

            // Update cache with all messages for all numbers
            if (messageCache == null) {
                messageCache = buildMessageCache()
            }

            messageCache?.get(phoneNumber) ?: messages
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Laden der SMS: ${e.message}")
            emptyList()
        }
    }

    private fun buildMessageCache(): Map<String, List<SmsMessage>> {
        val cache = mutableMapOf<String, MutableList<SmsMessage>>()
        val allPrefs = prefs.all

        for ((key, value) in allPrefs) {
            if (key.startsWith("sms_") && value is String) {
                try {
                    val parts = value.split("|")
                    if (parts.size >= 4) {
                        val phoneNumber = parts[0]
                        cache.getOrPut(phoneNumber) { mutableListOf() }.add(
                            SmsMessage(
                                id = key,
                                phoneNumber = phoneNumber,
                                message = parts[1],
                                timestamp = parts[2],
                                isOutgoing = parts[3].toBoolean()
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.w("SmsStore", "Fehler beim Parsen von SMS: $value")
                }
            }
        }

        return cache
    }

    fun getSmsConversations(): List<SmsConversation> {
        return try {
            // Check cache first
            conversationCache?.let { return it }

            // Build from message cache
            val messageCache = messageCache ?: buildMessageCache()
            this.messageCache = messageCache

            val conversations = messageCache.map { (phoneNumber, messages) ->
                val lastMsg = messages.lastOrNull()
                SmsConversation(
                    phoneNumber = phoneNumber,
                    lastMessage = lastMsg?.message ?: "",
                    lastMessageTime = lastMsg?.timestamp ?: "",
                    messages = messages
                )
            }

            conversationCache = conversations
            conversations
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
            editor.commit()

            // Invalidate caches
            messageCache = null
            conversationCache = null
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Löschen der SMS: ${e.message}")
        }
    }

    fun clearSmsForNumber(phoneNumber: String) {
        try {
            val allPrefs = prefs.all
            val editor = prefs.edit()

            for ((key, value) in allPrefs) {
                if (key.startsWith("sms_") && value is String) {
                    val parts = value.split("|")
                    if (parts.isNotEmpty() && parts[0] == phoneNumber) {
                        editor.remove(key)
                    }
                }
            }
            editor.commit()

            // Invalidate caches
            messageCache = messageCache?.filterKeys { it != phoneNumber }?.toMutableMap()
            conversationCache = null

            Log.d("SmsStore", "Chat für $phoneNumber gelöscht")
        } catch (e: Exception) {
            Log.e("SmsStore", "Fehler beim Löschen des SMS-Chats: ${e.message}")
        }
    }

    fun blockNumber(phoneNumber: String) {
        blockedNumbers.add(phoneNumber)
        prefs.edit().putStringSet("blocked_numbers", blockedNumbers).commit()
        Log.d("SmsStore", "Nummer blockiert: $phoneNumber")
    }

    fun unblockNumber(phoneNumber: String) {
        blockedNumbers.remove(phoneNumber)
        prefs.edit().putStringSet("blocked_numbers", blockedNumbers).commit()
        Log.d("SmsStore", "Blockierung aufgehoben: $phoneNumber")
    }

    fun isBlocked(phoneNumber: String): Boolean = blockedNumbers.contains(phoneNumber)

    fun muteNumber(phoneNumber: String) {
        mutedNumbers.add(phoneNumber)
        prefs.edit().putStringSet("muted_numbers", mutedNumbers).commit()
        Log.d("SmsStore", "Nummer stummgeschaltet: $phoneNumber")
    }

    fun unmuteNumber(phoneNumber: String) {
        mutedNumbers.remove(phoneNumber)
        prefs.edit().putStringSet("muted_numbers", mutedNumbers).commit()
        Log.d("SmsStore", "Stummschaltung aufgehoben: $phoneNumber")
    }

    fun isMuted(phoneNumber: String): Boolean = mutedNumbers.contains(phoneNumber)
}
