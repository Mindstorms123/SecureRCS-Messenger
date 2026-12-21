package com.securercs.messenger.data.remote.slack

import com.securercs.messenger.data.preferences.SlackCredentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SlackClient(private val credentials: SlackCredentials) {
    suspend fun sendMessage(content: String): Result<Unit> = try {
        val client = OkHttpClient.Builder().build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://hooks.slack.com/") // Dummy base, webhook is full URL
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(SlackApi::class.java)
        val webhookUrl = credentials.webhookUrl

        // For Webhook, we send directly to the webhook URL using OkHttp
        val json = """{"text":"$content","channel":"${credentials.channelId}"}"""
        val mediaType = "application/json".toMediaType()
        val requestBody = json.toRequestBody(mediaType)

        val response = client.newCall(
            okhttp3.Request.Builder()
                .url(webhookUrl)
                .post(requestBody)
                .build()
        ).execute()

        if (response.isSuccessful) {
            Result.success(Unit)
        } else {
            Result.failure(Exception("Slack webhook failed: ${response.code}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchMessages(): Result<List<SlackMessage>> = try {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://slack.com/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(SlackApi::class.java)
        val response = api.getHistory(
            channelId = credentials.channelId,
            authorization = "Bearer ${credentials.botToken}",
        )

        if (response.isSuccessful && response.body() != null) {
            Result.success(response.body()!!.messages ?: emptyList())
        } else {
            Result.failure(Exception("Slack fetch failed: ${response.code()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
