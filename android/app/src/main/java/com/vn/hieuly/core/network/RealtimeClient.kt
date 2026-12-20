package com.vn.hieuly.core.network

import com.vn.hieuly.core.model.RealtimeEnvelope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class RealtimeClient(
    private val okHttp: OkHttpClient,
    private val baseUrlProvider: () -> String,
    private val tokenProvider: () -> String,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var socket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var shouldRun = false
    private var backoffMs = 2000L

    private val _events = MutableSharedFlow<RealtimeEnvelope>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeEnvelope> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    fun connect() {
        val token = tokenProvider()
        if (token.isBlank()) return
        shouldRun = true
        openSocket(token)
    }

    fun disconnect() {
        shouldRun = false
        reconnectJob?.cancel()
        socket?.close(1000, "Client closed")
        socket = null
        _connected.value = false
    }

    fun sendTyping(isTyping: Boolean) {
        val payload = """{"type":"chat_typing","payload":{"isTyping":$isTyping}}"""
        socket?.send(payload)
    }

    private fun openSocket(token: String) {
        socket?.cancel()
        val httpBase = baseUrlProvider().trim().trimEnd('/')
        val wsBase = when {
            httpBase.startsWith("https://") -> "wss://" + httpBase.removePrefix("https://")
            httpBase.startsWith("http://") -> "ws://" + httpBase.removePrefix("http://")
            else -> "wss://$httpBase"
        }
        val req = Request.Builder().url("$wsBase/api/ws?token=$token").build()
        socket = okHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                backoffMs = 2000L
                _connected.value = true
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching { json.decodeFromString<RealtimeEnvelope>(text) }
                    .getOrNull()
                    ?.let { _events.tryEmit(it) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connected.value = false
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connected.value = false
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (!shouldRun) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
            val token = tokenProvider()
            if (shouldRun && token.isNotBlank()) openSocket(token)
        }
    }
}
