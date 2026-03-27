package com.securercs.messenger.data.remote.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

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

    fun sendMms(phoneNumber: String, filePath: String, mimeType: String): Result<Unit> {
        return try {
            val file = File(filePath)
            if (!file.exists()) {
                return Result.failure(Exception("File not found: $filePath"))
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "com.securercs.messenger.debug.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifEmpty { "image/jpeg" }
                putExtra(Intent.EXTRA_PHONE_NUMBER, phoneNumber)
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Try to send via default MMS app
            context.startActivity(Intent.createChooser(intent, "Send MMS"))
            Log.d("SmsClient", "MMS intent started for $phoneNumber with file $filePath")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SmsClient", "MMS sending failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun getDefaultSmsManager(): SmsManager? = context.getSystemService(SmsManager::class.java)
}
