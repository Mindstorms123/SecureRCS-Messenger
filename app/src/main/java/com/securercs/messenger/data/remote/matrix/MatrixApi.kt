package com.securercs.messenger.data.remote.matrix

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Path

interface MatrixApi {
    @POST("_matrix/client/v3/login")
    suspend fun login(@Body request: MatrixLoginRequest): Response<MatrixLoginResponse>

    @PUT("_matrix/client/v3/rooms/{roomId}/send/m.room.message/{txnId}")
    suspend fun sendMessage(
        @Path("roomId") roomId: String,
        @Path("txnId") txnId: String,
        @Body message: MatrixMessageBody,
        @Query("access_token") accessToken: String,
    ): Response<MatrixSendResponse>

    @GET("_matrix/client/v3/sync")
    suspend fun sync(
        @Query("access_token") accessToken: String,
        @Query("since") since: String? = null,
    ): Response<MatrixSyncResponse>
}

data class MatrixLoginRequest(
    val type: String = "m.login.password",
    val user: String,
    val password: String,
)

data class MatrixLoginResponse(
    val user_id: String,
    val access_token: String,
    val room_id: String? = null,
)

data class MatrixMessageBody(
    val msgtype: String = "m.text",
    val body: String,
)

data class MatrixSendResponse(
    val event_id: String,
)

data class MatrixSyncResponse(
    val rooms: MatrixRooms? = null,
    val next_batch: String? = null,
)

data class MatrixRooms(
    val join: Map<String, MatrixJoinedRoom>? = null,
)

data class MatrixJoinedRoom(
    val timeline: MatrixTimeline? = null,
)

data class MatrixTimeline(
    val events: List<MatrixEvent>? = null,
)

data class MatrixEvent(
    val type: String,
    val content: JsonObject?,
    val sender: String?,
    val origin_server_ts: Long? = null,
)
