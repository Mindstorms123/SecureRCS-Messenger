package com.securercs.messenger.data.remote.slack

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface SlackApi {
    @POST()
    suspend fun sendMessageViaWebhook(
        @Body message: SlackMessageRequest,
    ): Response<Unit>

    @GET("conversations.history")
    suspend fun getHistory(
        @Query("channel") channelId: String,
        @Query("limit") limit: Int = 50,
        @Header("Authorization") authorization: String,
    ): Response<SlackHistoryResponse>
}

data class SlackMessageRequest(
    val text: String,
    val channel: String? = null,
)

data class SlackHistoryResponse(
    val messages: List<SlackMessage>? = null,
    val ok: Boolean,
)

data class SlackMessage(
    val text: String,
    val user: String,
    val ts: String,
)
