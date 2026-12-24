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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class RealtimeClient(
    baseOkHttp: OkHttpClient,
    private val baseUrlProvider: () -> String,
    private val tokenProvider: () -> String,
) {
    private val wsOkHttp: OkHttpClient = baseOkHttp.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var socket: WebSocket? = null
    @Volatile
    private var activeUrl: String = ""
    @Volatile
    private var isConnecting = false
    @Volatile
    private var shouldRun = false

    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null
    private var backoffMs = 1500L

    private val _events = MutableSharedFlow<RealtimeEnvelope>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeEnvelope> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private fun buildWsUrl(token: String): String {
        val httpBase = baseUrlProvider().trim().trimEnd('/')
        val wsBase = when {
            httpBase.startsWith("https://") -> "wss://" + httpBase.removePrefix("https://")
            httpBase.startsWith("http://") -> "ws://" + httpBase.removePrefix("http://")
            else -> "wss://$httpBase"
        }
        return "$wsBase/api/ws?token=$token"
    }

    @Synchronized
    fun connect() {
        val token = tokenProvider()
        if (token.isBlank()) return
        shouldRun = true
        val url = buildWsUrl(token)
        // Never kill an already-live or in-flight WebSocket to the same endpoint!
        if (socket != null && activeUrl == url && (_connected.value || isConnecting)) {
            return
        }
        openSocket(url)
    }

    /** Immediately tears down stale sockets and opens a fresh WebSocket (e.g. on Wi-Fi <-> 5G switch). */
    @Synchronized
    fun reconnectNow() {
        val token = tokenProvider()
        if (token.isBlank()) return
        shouldRun = true
        backoffMs = 1000L
        reconnectJob?.cancel()
        val url = buildWsUrl(token)
        openSocket(url)
    }

    @Synchronized
    fun disconnect() {
        shouldRun = false
        isConnecting = false
        activeUrl = ""
        reconnectJob?.cancel()
        heartbeatJob?.cancel()
        socket?.close(1000, "Client closed")
        socket = null
        _connected.value = false
    }

    fun sendTyping(isTyping: Boolean) {
        val payload = """{"type":"chat_typing","payload":{"isTyping":$isTyping}}"""
        socket?.send(payload)
    }

    private fun startHeartbeat(ws: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && shouldRun && socket === ws) {
                delay(25_000L)
                if (socket !== ws || !shouldRun) break
                val sent = ws.send("""{"type":"ping"}""")
                if (!sent) {
                    _connected.value = false
                    scheduleReconnect()
                    break
                }
            }
        }
    }

    @Synchronized
    private fun openSocket(url: String) {
        isConnecting = true
        activeUrl = url
        heartbeatJob?.cancel()
        socket?.cancel()
        val req = Request.Builder().url(url).build()
        val ws = wsOkHttp.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (socket !== webSocket) return
                isConnecting = false
                backoffMs = 1500L
                _connected.value = true
                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("\"type\":\"pong\"")) return
                runCatching { json.decodeFromString<RealtimeEnvelope>(text) }
                    .getOrNull()
                    ?.let { _events.tryEmit(it) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (socket !== webSocket) return
                isConnecting = false
                _connected.value = false
                heartbeatJob?.cancel()
                if (shouldRun) scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (socket !== webSocket) return
                isConnecting = false
                _connected.value = false
                heartbeatJob?.cancel()
                if (shouldRun) scheduleReconnect()
            }
        })
        socket = ws
    }

    private fun scheduleReconnect() {
        if (!shouldRun) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(20_000L)
            val token = tokenProvider()
            if (shouldRun && token.isNotBlank()) {
                openSocket(buildWsUrl(token))
            }
        }
    }
}
