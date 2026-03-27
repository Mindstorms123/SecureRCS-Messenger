package com.securercs.messenger.data.remote.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager

class SmsClient(private val context: Context) {
    fun sendSms(phoneNumber: String, message: String): Result<Unit> {
        return try {
            val smsManager = context.getSystemService(SmsManager::class.java) ?: return Result.failure(
                Exception("SmsManager not available")
            )

        // Create pending intents for delivery and sent broadcasts
        val sentIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent("SMS_SENT"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deliveryIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent("SMS_DELIVERED"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // If message is longer than 160 characters, split it into multiple parts
        val parts = smsManager.divideMessage(message)

        smsManager.sendMultipartTextMessage(
            phoneNumber,
            null,
            parts,
            ArrayList(parts.indices.map { sentIntent }),
            ArrayList(parts.indices.map { deliveryIntent })
        )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getDefaultSmsManager(): SmsManager? = context.getSystemService(SmsManager::class.java)
}
