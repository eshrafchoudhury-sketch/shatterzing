package com.example.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Zero-cost peer-to-peer-style online room sync using MQTT v3.1.1 over TLS WebSockets (OkHttp).
 * Connects two players using a short 5-character Room Code with no paid backend or API key.
 */
class OnlineRoomClient(
    private val scope: CoroutineScope,
    private val onConnectedToRoom: (roomCode: String, isHost: Boolean) -> Unit,
    private val onMessageReceived: (type: String, payload: JSONObject) -> Unit,
    private val onConnectionError: (message: String) -> Unit,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val brokers = listOf(
        "wss://broker.emqx.io:8084/mqtt",
        "wss://broker.hivemq.com:8884/mqtt",
    )

    private var webSocket: WebSocket? = null
    private var pingJob: Job? = null
    private var connectTimeoutJob: Job? = null
    private var brokerIndex = 0
    private var activeRoomCode = ""
    private var isHostRole = false
    private var clientId = ""
    private var subscribeTopic = ""
    private var publishTopic = ""
    private var connectedAck = false
    private var manuallyClosed = false
    private var nextPacketId = 1

    private val rxLock = Any()
    private val rxBuffer = ByteArrayOutputStream()

    fun hostRoom(roomCode: String) {
        connect(roomCode.uppercase().trim(), isHost = true, attemptIndex = 0)
    }

    fun joinRoom(roomCode: String) {
        connect(roomCode.uppercase().trim(), isHost = false, attemptIndex = 0)
    }

    private fun connect(roomCode: String, isHost: Boolean, attemptIndex: Int) {
        disconnect(sendLeave = false)
        manuallyClosed = false
        connectedAck = false
        activeRoomCode = roomCode
        isHostRole = isHost
        brokerIndex = attemptIndex
        clientId = "cdb_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val baseTopic = "claydiscblitz/v1/room/$roomCode"
        subscribeTopic = if (isHost) "$baseTopic/to_host" else "$baseTopic/to_guest"
        publishTopic = if (isHost) "$baseTopic/to_guest" else "$baseTopic/to_host"

        val url = brokers[brokerIndex % brokers.size]
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()

        synchronized(rxLock) {
            rxBuffer.reset()
        }

        connectTimeoutJob = scope.launch(Dispatchers.IO) {
            delay(7500L)
            if (!connectedAck && !manuallyClosed) {
                tryFallbackOrFail("Connection timed out. Check internet or try Solo Mode.")
            }
        }

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (manuallyClosed) return
                sendRaw(buildConnectPacket(clientId))
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                if (manuallyClosed) return
                handleIncomingBytes(bytes.toByteArray())
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (manuallyClosed) return
                if (!connectedAck) {
                    tryFallbackOrFail("Could not reach online relay (${t.localizedMessage ?: "network error"}).")
                } else {
                    scope.launch(Dispatchers.Main) {
                        onConnectionError("Connection lost. You can retry or switch to Solo Mode.")
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (manuallyClosed) return
                if (connectedAck) {
                    scope.launch(Dispatchers.Main) {
                        onConnectionError("Room connection closed.")
                    }
                }
            }
        })
    }

    private fun tryFallbackOrFail(errorMessage: String) {
        if (brokerIndex + 1 < brokers.size && !manuallyClosed) {
            val next = brokerIndex + 1
            val rc = activeRoomCode
            val host = isHostRole
            scope.launch(Dispatchers.IO) {
                connect(rc, host, next)
            }
        } else {
            disconnect(sendLeave = false)
            scope.launch(Dispatchers.Main) {
                onConnectionError(errorMessage)
            }
        }
    }

    fun send(type: String, fields: JSONObject.() -> Unit = {}) {
        if (!connectedAck || webSocket == null) return
        val json = JSONObject().apply {
            put("type", type)
            put("sender", clientId)
            put("ts", System.currentTimeMillis())
            fields()
        }
        sendRaw(buildPublishPacket(publishTopic, json.toString()))
    }

    fun disconnect(sendLeave: Boolean = true) {
        manuallyClosed = true
        connectTimeoutJob?.cancel()
        connectTimeoutJob = null
        pingJob?.cancel()
        pingJob = null
        if (sendLeave && connectedAck) {
            try {
                send("leave")
                sendRaw(byteArrayOf(0xE0.toByte(), 0x00)) // DISCONNECT
            } catch (_: Exception) {
            }
        }
        connectedAck = false
        try {
            webSocket?.close(1000, "bye")
        } catch (_: Exception) {
        }
        webSocket = null
    }

    private fun sendRaw(data: ByteArray) {
        try {
            webSocket?.send(data.toByteString())
        } catch (_: Exception) {
        }
    }

    private fun startPingLoop() {
        pingJob?.cancel()
        pingJob = scope.launch(Dispatchers.IO) {
            while (isActive && connectedAck && !manuallyClosed) {
                delay(22_000L)
                sendRaw(byteArrayOf(0xC0.toByte(), 0x00)) // PINGREQ
            }
        }
    }

    private fun handleIncomingBytes(chunk: ByteArray) {
        val packets = mutableListOf<Pair<Int, ByteArray>>()
        synchronized(rxLock) {
            rxBuffer.write(chunk)
            val all = rxBuffer.toByteArray()
            var offset = 0
            while (offset < all.size) {
                val header = all[offset].toInt() and 0xFF
                val packetType = header ushr 4
                var multiplier = 1
                var remainingLen = 0
                var idx = offset + 1
                var completeLen = false
                while (idx < all.size) {
                    val encoded = all[idx].toInt() and 0xFF
                    idx++
                    remainingLen += (encoded and 0x7F) * multiplier
                    if ((encoded and 0x80) == 0) {
                        completeLen = true
                        break
                    }
                    multiplier *= 128
                    if (multiplier > 128 * 128 * 128) break
                }
                if (!completeLen || idx + remainingLen > all.size) break
                val body = all.copyOfRange(idx, idx + remainingLen)
                packets.add(packetType to body)
                offset = idx + remainingLen
            }
            rxBuffer.reset()
            if (offset < all.size) {
                rxBuffer.write(all, offset, all.size - offset)
            }
        }

        for ((type, body) in packets) {
            when (type) {
                2 -> { // CONNACK
                    if (body.size >= 2 && (body[1].toInt() and 0xFF) == 0) {
                        connectedAck = true
                        connectTimeoutJob?.cancel()
                        sendRaw(buildSubscribePacket(nextPacketId++, subscribeTopic))
                        startPingLoop()
                    } else {
                        tryFallbackOrFail("Relay rejected connection.")
                    }
                }
                9 -> { // SUBACK
                    val rc = activeRoomCode
                    val host = isHostRole
                    scope.launch(Dispatchers.Main) {
                        onConnectedToRoom(rc, host)
                    }
                }
                3 -> { // PUBLISH (QoS 0)
                    if (body.size >= 2) {
                        val topicLen = ((body[0].toInt() and 0xFF) shl 8) or (body[1].toInt() and 0xFF)
                        val payloadStart = 2 + topicLen
                        if (payloadStart <= body.size) {
                            val jsonText = String(body, payloadStart, body.size - payloadStart, Charsets.UTF_8)
                            try {
                                val obj = JSONObject(jsonText)
                                val sender = obj.optString("sender")
                                if (sender != clientId) {
                                    val msgType = obj.optString("type")
                                    scope.launch(Dispatchers.Main) {
                                        onMessageReceived(msgType, obj)
                                    }
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            }
        }
    }

    private fun buildConnectPacket(clientId: String): ByteArray {
        val varHeader = ByteArrayOutputStream().apply {
            writeUtf8("MQTT")
            write(0x04) // Protocol Level 4 (MQTT 3.1.1)
            write(0x02) // Clean Session
            write(0x00)
            write(60) // KeepAlive 60s
        }.toByteArray()

        val payload = ByteArrayOutputStream().apply {
            writeUtf8(clientId)
        }.toByteArray()

        return wrapPacket(0x10, varHeader + payload)
    }

    private fun buildSubscribePacket(packetId: Int, topic: String): ByteArray {
        val body = ByteArrayOutputStream().apply {
            write((packetId ushr 8) and 0xFF)
            write(packetId and 0xFF)
            writeUtf8(topic)
            write(0x00) // QoS 0
        }.toByteArray()
        return wrapPacket(0x82, body)
    }

    private fun buildPublishPacket(topic: String, payloadJson: String): ByteArray {
        val body = ByteArrayOutputStream().apply {
            writeUtf8(topic)
            write(payloadJson.toByteArray(Charsets.UTF_8))
        }.toByteArray()
        return wrapPacket(0x30, body)
    }

    private fun wrapPacket(headerByte: Int, body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(headerByte)
        var x = body.size
        do {
            var encoded = x % 128
            x /= 128
            if (x > 0) encoded = encoded or 0x80
            out.write(encoded)
        } while (x > 0)
        out.write(body)
        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.writeUtf8(text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        write((bytes.size ushr 8) and 0xFF)
        write(bytes.size and 0xFF)
        write(bytes)
    }

    companion object {
        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun generateRoomCode(length: Int = 5): String {
            return buildString(length) {
                repeat(length) {
                    append(CODE_CHARS[Random.nextInt(CODE_CHARS.length)])
                }
            }
        }
    }
}
