package com.eva.inc.pandora.unofficial.core

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** События реального времени из wss://pro.p-on.ru/api/v5/updates/ws. */
sealed interface WsEvent {
    data object Connected : WsEvent
    data object Closed : WsEvent
    data class Message(val type: String, val data: String) : WsEvent
    data class Failure(val message: String) : WsEvent
}

class WsClient(
    private val client: OkHttpClient,
    private val url: String,
    private val userAgent: () -> String,
) {
    /**
     * Подключается к WS и генерирует события. Закрытие потока закрывает сокет.
     */
    fun connect(accessToken: String): Flow<WsEvent> = callbackFlow {
        val request = Request.Builder()
            .url("$url?access_token=$accessToken")
            .header("User-Agent", userAgent())
            .build()
        val socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                trySend(WsEvent.Connected)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val item = try {
                    ApiFactory.json.decodeFromString(WsItem.serializer(), text)
                } catch (e: Exception) {
                    null
                }
                val type = item?.type ?: ""
                val data = item?.data?.toString() ?: ""
                trySend(WsEvent.Message(type, data))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                trySend(WsEvent.Closed)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(WsEvent.Failure(t.message ?: "WS error"))
                close()
            }
        })
        awaitClose { socket.cancel() }
    }
}
