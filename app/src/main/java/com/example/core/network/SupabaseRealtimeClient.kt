package com.example.core.network

import com.example.core.security.SupabaseConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Connects to Supabase Realtime Phoenix WebSocket and triggers [onRemoteChange]
 * whenever any group-scoped row changes in toys, sessions, payments, expenses,
 * group_members, or backup_logs.
 */
class SupabaseRealtimeClient(
    private val scope: CoroutineScope,
    private val onRemoteChange: () -> Unit
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var activeGroupId: String? = null
    private var activeToken: String? = null
    private var refCounter = 1

    fun connect(groupId: String, accessToken: String) {
        if (!SupabaseConfig.isConfigured) return
        if (activeGroupId == groupId && activeToken == accessToken && webSocket != null) return
        disconnect()
        activeGroupId = groupId
        activeToken = accessToken

        val request = Request.Builder()
            .url(SupabaseConfig.realtimeWebSocketUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val tables = listOf("toys", "sessions", "payments", "expenses", "group_members", "backup_logs")
                val pgChanges = JSONArray().apply {
                    tables.forEach { tbl ->
                        put(
                            JSONObject()
                                .put("event", "*")
                                .put("schema", "public")
                                .put("table", tbl)
                                .put("filter", "group_id=eq.$groupId")
                        )
                    }
                }
                val joinMsg = JSONObject()
                    .put("topic", "realtime:group:$groupId")
                    .put("event", "phx_join")
                    .put(
                        "payload", JSONObject()
                            .put("config", JSONObject().put("postgres_changes", pgChanges))
                            .put("access_token", accessToken)
                    )
                    .put("ref", (refCounter++).toString())
                ws.send(joinMsg.toString())

                heartbeatJob?.cancel()
                heartbeatJob = scope.launch(Dispatchers.IO) {
                    while (true) {
                        delay(25_000L)
                        val hb = JSONObject()
                            .put("topic", "phoenix")
                            .put("event", "heartbeat")
                            .put("payload", JSONObject())
                            .put("ref", (refCounter++).toString())
                        ws.send(hb.toString())
                    }
                }
            }

            override fun onMessage(ws: WebSocket, text: String) {
                val event = runCatching { JSONObject(text).optString("event") }.getOrDefault("")
                if (event == "postgres_changes") {
                    onRemoteChange()
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
                webSocket = null
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                heartbeatJob?.cancel()
                webSocket = null
            }
        })
    }

    fun disconnect() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.close(1000, "Switching context")
        webSocket = null
        activeGroupId = null
        activeToken = null
    }
}
