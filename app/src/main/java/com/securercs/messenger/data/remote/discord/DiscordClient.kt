package com.securercs.messenger.data.remote.discord

import com.securercs.messenger.data.preferences.DiscordCredentials
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class DiscordClient(private val credentials: DiscordCredentials) {
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://discord.com/api/v10/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(DiscordApi::class.java)

    suspend fun sendMessage(content: String): Result<String> = try {
        val response = api.sendMessage(
            channelId = credentials.channelId,
            message = DiscordMessageRequest(content = content),
            authorization = "Bot ${credentials.botToken}",
        )

        if (response.isSuccessful && response.body() != null) {
            Result.success(response.body()!!.id)
        } else {
            Result.failure(Exception("Discord send failed: ${response.code()} ${response.message()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchMessages(limit: Int = 50): Result<List<DiscordMessage>> = try {
        val response = api.getMessages(
            channelId = credentials.channelId,
            limit = limit,
            authorization = "Bot ${credentials.botToken}",
        )

        if (response.isSuccessful && response.body() != null) {
            Result.success(response.body()!!)
        } else {
            Result.failure(Exception("Discord fetch failed: ${response.code()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
