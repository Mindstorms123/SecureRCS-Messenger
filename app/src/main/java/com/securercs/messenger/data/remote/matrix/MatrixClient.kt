package com.securercs.messenger.data.remote.matrix

import com.securercs.messenger.data.preferences.MatrixCredentials
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MatrixClient(private val credentials: MatrixCredentials) {
    private val retrofit = Retrofit.Builder()
        .baseUrl("${credentials.homeserver}/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(MatrixApi::class.java)

    suspend fun sendMessage(content: String): Result<String> = try {
        val txnId = System.currentTimeMillis().toString()
        val response = api.sendMessage(
            roomId = credentials.roomId,
            txnId = txnId,
            message = MatrixMessageBody(body = content),
            accessToken = credentials.accessToken,
        )

        if (response.isSuccessful && response.body() != null) {
            Result.success(response.body()!!.event_id)
        } else {
            Result.failure(Exception("Matrix send failed: ${response.code()} ${response.message()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sync(): Result<List<MatrixMessage>> = try {
        val response = api.sync(accessToken = credentials.accessToken)

        if (response.isSuccessful && response.body() != null) {
            val messages = mutableListOf<MatrixMessage>()
            response.body()!!.rooms?.join?.forEach { (roomId, room) ->
                room.timeline?.events?.forEach { event ->
                    if (event.type == "m.room.message") {
                        val body = event.content?.get("body")?.asString ?: ""
                        val msgType = event.content?.get("msgtype")?.asString ?: ""
                        if (msgType == "m.text") {
                            messages.add(
                                MatrixMessage(
                                    id = "${event.origin_server_ts}",
                                    sender = event.sender ?: "unknown",
                                    content = body,
                                    timestamp = event.origin_server_ts ?: 0,
                                )
                            )
                        }
                    }
                }
            }
            Result.success(messages)
        } else {
            Result.failure(Exception("Matrix sync failed: ${response.code()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        suspend fun login(
            homeserver: String,
            username: String,
            password: String,
            roomId: String,
        ): Result<MatrixCredentials> = try {
            val retrofit = Retrofit.Builder()
                .baseUrl("$homeserver/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            val api = retrofit.create(MatrixApi::class.java)
            val response = api.login(MatrixLoginRequest(user = username, password = password))

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val credentials = MatrixCredentials(
                    homeserver = homeserver,
                    userId = body.user_id,
                    accessToken = body.access_token,
                    roomId = roomId,
                )
                Result.success(credentials)
            } else {
                Result.failure(Exception("Matrix login failed: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class MatrixMessage(
    val id: String,
    val sender: String,
    val content: String,
    val timestamp: Long,
)
