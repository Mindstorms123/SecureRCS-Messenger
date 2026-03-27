package com.securercs.messenger.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.securercs.messenger.data.preferences.SmsStore

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            try {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                val smsStore = SmsStore(context)

                for (message in messages) {
                    val sender = message.originatingAddress ?: "Unknown"
                    val body = message.messageBody
                    val timestamp = message.timestampMillis

                    Log.d("SmsReceiver", "SMS from $sender: $body at $timestamp")

                    // Store SMS in local storage
                    smsStore.addSmsMessage(
                        phoneNumber = sender,
                        message = body,
                        isOutgoing = false
                    )
                }
            } catch (e: Exception) {
                Log.e("SmsReceiver", "Error processing SMS: ${e.message}")
            }
        }
    }
}
