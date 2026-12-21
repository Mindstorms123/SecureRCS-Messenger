package com.securercs.messenger.data.preferences

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson

class CredentialsStore(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        "messenger_credentials",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val gson = Gson()

    // Matrix
    fun saveMatrixCredentials(homeserver: String, userId: String, accessToken: String, roomId: String) {
        val creds = MatrixCredentials(homeserver, userId, accessToken, roomId)
        encryptedPrefs.edit().putString(KEY_MATRIX_CREDS, gson.toJson(creds)).apply()
    }

    fun getMatrixCredentials(): MatrixCredentials? {
        val json = encryptedPrefs.getString(KEY_MATRIX_CREDS, null) ?: return null
        return gson.fromJson(json, MatrixCredentials::class.java)
    }

    // Discord
    fun saveDiscordCredentials(botToken: String, channelId: String) {
        val creds = DiscordCredentials(botToken, channelId)
        encryptedPrefs.edit().putString(KEY_DISCORD_CREDS, gson.toJson(creds)).apply()
    }

    fun getDiscordCredentials(): DiscordCredentials? {
        val json = encryptedPrefs.getString(KEY_DISCORD_CREDS, null) ?: return null
        return gson.fromJson(json, DiscordCredentials::class.java)
    }

    // Slack
    fun saveSlackCredentials(webhookUrl: String, botToken: String, channelId: String) {
        val creds = SlackCredentials(webhookUrl, botToken, channelId)
        encryptedPrefs.edit().putString(KEY_SLACK_CREDS, gson.toJson(creds)).apply()
    }

    fun getSlackCredentials(): SlackCredentials? {
        val json = encryptedPrefs.getString(KEY_SLACK_CREDS, null) ?: return null
        return gson.fromJson(json, SlackCredentials::class.java)
    }

    fun clearService(service: String) {
        when (service.lowercase()) {
            "matrix" -> encryptedPrefs.edit().remove(KEY_MATRIX_CREDS).apply()
            "discord" -> encryptedPrefs.edit().remove(KEY_DISCORD_CREDS).apply()
            "slack" -> encryptedPrefs.edit().remove(KEY_SLACK_CREDS).apply()
        }
    }

    companion object {
        private const val KEY_MATRIX_CREDS = "matrix_credentials"
        private const val KEY_DISCORD_CREDS = "discord_credentials"
        private const val KEY_SLACK_CREDS = "slack_credentials"
    }
}

data class MatrixCredentials(
    val homeserver: String,
    val userId: String,
    val accessToken: String,
    val roomId: String,
)

data class DiscordCredentials(
    val botToken: String,
    val channelId: String,
)

data class SlackCredentials(
    val webhookUrl: String,
    val botToken: String,
    val channelId: String,
)
