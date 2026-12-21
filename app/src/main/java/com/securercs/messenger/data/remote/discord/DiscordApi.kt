package com.securercs.messenger.data.remote.discord

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface DiscordApi {
    @POST("channels/{channel_id}/messages")
    suspend fun sendMessage(
        @Path("channel_id") channelId: String,
        @Body message: DiscordMessageRequest,
        @Header("Authorization") authorization: String,
    ): Response<DiscordMessage>

    @GET("channels/{channel_id}/messages")
    suspend fun getMessages(
        @Path("channel_id") channelId: String,
        @Query("limit") limit: Int = 50,
        @Header("Authorization") authorization: String,
    ): Response<List<DiscordMessage>>
}

data class DiscordMessageRequest(
    val content: String,
)

data class DiscordMessage(
    val id: String,
    val content: String,
    val author: DiscordAuthor,
    val timestamp: String,
)

data class DiscordAuthor(
    val id: String,
    val username: String,
)
