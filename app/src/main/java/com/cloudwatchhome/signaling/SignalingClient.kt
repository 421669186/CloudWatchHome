package com.cloudwatchhome.signaling

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

interface SignalingListener {
    fun onConnected()
    fun onMessage(type: String, data: JSONObject)
    fun onDisconnected()
    fun onError(error: String)
}

class SignalingClient(
    private val serverUrl: String,
    private val listener: SignalingListener
) {
    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null

    fun connect() {
        val request = Request.Builder().url(serverUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: okhttp3.Response) {
                listener.onConnected()
            }

            override fun onMessage(ws: WebSocket, text: String) {
                val json = JSONObject(text)
                val type = json.getString("type")
                listener.onMessage(type, json)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                listener.onDisconnected()
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: okhttp3.Response?) {
                listener.onError(t.message ?: "Unknown error")
            }
        })
    }

    fun sendMessage(type: String, data: Map<String, Any>) {
        val json = JSONObject().apply {
            put("type", type)
            data.forEach { (key, value) -> put(key, value) }
        }
        webSocket?.send(json.toString())
    }

    fun disconnect() {
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
    }
}
