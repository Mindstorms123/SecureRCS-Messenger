package com.securercs.messenger.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)

            for (message in messages) {
                val sender = message.originatingAddress ?: "Unknown"
                val body = message.messageBody
                val timestamp = message.timestampMillis

                Log.d("SmsReceiver", "SMS from $sender: $body at $timestamp")

                // Here you could store the SMS in a database or notify the app
                // For now, we just log it
            }
        }
    }
}
