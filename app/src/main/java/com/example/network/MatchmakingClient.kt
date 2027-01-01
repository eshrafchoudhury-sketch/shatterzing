package com.example.network

import com.example.social.LobbyPeer
import com.example.social.MatchInvite
import com.example.social.RankTier
import com.example.social.SkillRatingHelper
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Zero-cost global skill-based matchmaking lobby + direct friend challenge channel
 * over free TLS MQTT WebSockets (no paid APIs, no Firestore polling charges).
 */
class MatchmakingClient(
    private val scope: CoroutineScope,
    private val onStatusChange: (connected: Boolean, status: String, expandedOpen: Boolean) -> Unit,
    private val onPeersUpdated: (List<LobbyPeer>) -> Unit,
    private val onMatchFound: (roomCode: String, isHost: Boolean, opponent: LobbyPeer, rounds: Int) -> Unit,
    private val onInviteReceived: (MatchInvite) -> Unit,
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

    private val clientId = "szl_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    private val peers = ConcurrentHashMap<String, LobbyPeer>()
    private val rxLock = Any()
    private val rxBuffer = ByteArrayOutputStream()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var pingJob: Job? = null
    private var brokerIndex = 0
    private var connectedAck = false
    private var manuallyClosed = false
    private var nextPacketId = 1

    private var inQueue = false
    private var expandedOpen = false
    private var matchedLock = false
    private var queueStartedMs = 0L

    private var myName = "Shooter"
    private var mySkill = 850
    private var myRank = RankTier.ROOKIE
    private var myUid: String? = null
    private var myFriendCode: String? = null
    private var preferredRounds = 3

    private val bracketTopic: String
        get() = "shatterzing/v1/mm/lobby/${myRank.bucketKey}"
    private val openTopic = "shatterzing/v1/mm/lobby/open"
    private fun inviteTopic(uid: String) = "shatterzing/v1/mm/invite/$uid"

    fun connectAndWatchInvites(
        name: String,
        skillRating: Int,
        uid: String?,
        friendCode: String?,
        rounds: Int,
        enterLobbyQueue: Boolean,
    ) {
        myName = name.ifBlank { "Shooter" }.take(18)
        mySkill = skillRating
        myRank = SkillRatingHelper.rankTierFor(skillRating)
        myUid = uid
        myFriendCode = friendCode
        preferredRounds = rounds.coerceIn(1, 5)
        inQueue = enterLobbyQueue
        matchedLock = false
        expandedOpen = false
        if (enterLobbyQueue) {
            queueStartedMs = System.currentTimeMillis()
        }

        if (connectedAck && webSocket != null) {
            subscribeCurrentTopics()
            broadcastPresenceNow()
            if (enterLobbyQueue) startHeartbeatLoop()
            return
        }
        connectInternal(attemptIndex = 0)
    }

    fun updateIdentity(name: String, skillRating: Int, uid: String?, friendCode: String?, rounds: Int) {
        myName = name.ifBlank { "Shooter" }.take(18)
        mySkill = skillRating
        myRank = SkillRatingHelper.rankTierFor(skillRating)
        myUid = uid
        myFriendCode = friendCode
        preferredRounds = rounds.coerceIn(1, 5)
        if (connectedAck && !uid.isNullOrBlank()) {
            sendRaw(buildSubscribePacket(nextPacketId++, inviteTopic(uid)))
        }
    }

    fun leaveLobbyQueue() {
        inQueue = false
        matchedLock = false
        expandedOpen = false
        heartbeatJob?.cancel()
        heartbeatJob = null
        if (connectedAck) {
            broadcastJson(bracketTopic) {
                put("type", "bye")
                put("cid", clientId)
            }
            broadcastJson(openTopic) {
                put("type", "bye")
                put("cid", clientId)
            }
        }
        peers.clear()
        scope.launch(Dispatchers.Main) {
            onPeersUpdated(emptyList())
        }
    }

    fun challengePeer(peer: LobbyPeer) {
        if (!connectedAck || matchedLock) return
        val roomCode = OnlineRoomClient.generateRoomCode(5)
        matchedLock = true
        val topic = if (expandedOpen) openTopic else bracketTopic
        broadcastJson(topic) {
            put("type", "match_found")
            put("hostId", clientId)
            put("guestId", peer.clientId)
            put("roomCode", roomCode)
            put("rounds", preferredRounds)
            put("hostName", myName)
            put("hostSkill", mySkill)
            put("hostUid", myUid ?: "")
            put("hostCode", myFriendCode ?: "")
        }
        inQueue = false
        heartbeatJob?.cancel()
        scope.launch(Dispatchers.Main) {
            onMatchFound(roomCode, true, peer, preferredRounds)
        }
    }

    fun sendFriendChallengeInvite(friendUid: String, roomCode: String, rounds: Int) {
        if (friendUid.isBlank()) return
        if (!connectedAck) {
            connectAndWatchInvites(myName, mySkill, myUid, myFriendCode, rounds, enterLobbyQueue = false)
            scope.launch(Dispatchers.IO) {
                delay(1500L)
                publishInvite(friendUid, roomCode, rounds)
            }
        } else {
            publishInvite(friendUid, roomCode, rounds)
        }
    }

    private fun publishInvite(friendUid: String, roomCode: String, rounds: Int) {
        broadcastJson(inviteTopic(friendUid)) {
            put("type", "friend_invite")
            put("roomCode", roomCode)
            put("fromName", myName)
            put("fromUid", myUid ?: "")
            put("fromSkill", mySkill)
            put("rounds", rounds)
        }
    }

    fun disconnectAll() {
        manuallyClosed = true
        inQueue = false
        heartbeatJob?.cancel()
        heartbeatJob = null
        pingJob?.cancel()
        pingJob = null
        connectedAck = false
        try {
            webSocket?.close(1000, "bye")
        } catch (_: Exception) {
        }
        webSocket = null
        peers.clear()
    }

    private fun connectInternal(attemptIndex: Int) {
        manuallyClosed = false
        connectedAck = false
        brokerIndex = attemptIndex
        val url = brokers[brokerIndex % brokers.size]
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "mqtt")
            .build()

        synchronized(rxLock) {
            rxBuffer.reset()
        }

        scope.launch(Dispatchers.Main) {
            onStatusChange(false, "Connecting to live lobby...", false)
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
                if (!connectedAck && brokerIndex + 1 < brokers.size) {
                    val next = brokerIndex + 1
                    scope.launch(Dispatchers.IO) { connectInternal(next) }
                } else {
                    connectedAck = false
                    scope.launch(Dispatchers.Main) {
                        onStatusChange(false, "Lobby relay unavailable. Check internet or try Solo.", false)
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (manuallyClosed) return
                connectedAck = false
            }
        })
    }

    private fun subscribeCurrentTopics() {
        sendRaw(buildSubscribePacket(nextPacketId++, bracketTopic))
        if (expandedOpen) {
            sendRaw(buildSubscribePacket(nextPacketId++, openTopic))
        }
        myUid?.takeIf { it.isNotBlank() }?.let { uid ->
            sendRaw(buildSubscribePacket(nextPacketId++, inviteTopic(uid)))
        }
    }

    private fun startPingLoop() {
        pingJob?.cancel()
        pingJob = scope.launch(Dispatchers.IO) {
            while (isActive && connectedAck && !manuallyClosed) {
                delay(22_000L)
                sendRaw(byteArrayOf(0xC0.toByte(), 0x00))
            }
        }
    }

    private fun startHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch(Dispatchers.IO) {
            while (isActive && connectedAck && inQueue && !matchedLock && !manuallyClosed) {
                val elapsedSec = ((System.currentTimeMillis() - queueStartedMs) / 1000L).toInt()

                // Auto-expand skill search to open pool after 10 seconds if no close-bracket opponent matched
                if (!expandedOpen && elapsedSec >= 10) {
                    expandedOpen = true
                    sendRaw(buildSubscribePacket(nextPacketId++, openTopic))
                    scope.launch(Dispatchers.Main) {
                        onStatusChange(true, "Expanded search to all skill levels...", true)
                    }
                }

                broadcastPresenceNow()
                pruneStalePeersAndEvaluateMatch(elapsedSec)
                delay(2200L)
            }
        }
    }

    private fun broadcastPresenceNow() {
        if (!inQueue || matchedLock) return
        val writeBlock: JSONObject.() -> Unit = {
            put("type", "presence")
            put("cid", clientId)
            put("name", myName)
            put("skill", mySkill)
            put("rank", myRank.name)
            put("uid", myUid ?: "")
            put("code", myFriendCode ?: "")
            put("searching", inQueue)
        }
        broadcastJson(bracketTopic, writeBlock)
        if (expandedOpen) {
            broadcastJson(openTopic, writeBlock)
        }
    }

    private fun pruneStalePeersAndEvaluateMatch(elapsedSec: Int) {
        val now = System.currentTimeMillis()
        peers.entries.removeIf { now - it.value.lastSeenMs > 8500L }
        val sortedPeers = peers.values.sortedBy { abs(it.skillRating - mySkill) }
        scope.launch(Dispatchers.Main) {
            onPeersUpdated(sortedPeers)
        }

        if (!inQueue || matchedLock) return

        val maxSkillGap = when {
            elapsedSec < 10 -> 260
            elapsedSec < 18 -> 550
            else -> Int.MAX_VALUE
        }

        val candidate = sortedPeers.firstOrNull { peer ->
            peer.searching && abs(peer.skillRating - mySkill) <= maxSkillGap
        } ?: return

        // Deterministic tie-breaker: lexicographically smaller clientId initiates and hosts
        if (clientId < candidate.clientId) {
            challengePeer(candidate)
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
                packets.add(packetType to all.copyOfRange(idx, idx + remainingLen))
                offset = idx + remainingLen
            }
            rxBuffer.reset()
            if (offset < all.size) rxBuffer.write(all, offset, all.size - offset)
        }

        for ((type, body) in packets) {
            when (type) {
                2 -> { // CONNACK
                    if (body.size >= 2 && (body[1].toInt() and 0xFF) == 0) {
                        connectedAck = true
                        subscribeCurrentTopics()
                        startPingLoop()
                        if (inQueue) {
                            startHeartbeatLoop()
                            scope.launch(Dispatchers.Main) {
                                onStatusChange(true, "Matching in ${myRank.label} lobby...", false)
                            }
                        } else {
                            scope.launch(Dispatchers.Main) {
                                onStatusChange(true, "Ready for invites", false)
                            }
                        }
                    }
                }
                3 -> { // PUBLISH
                    if (body.size >= 2) {
                        val topicLen = ((body[0].toInt() and 0xFF) shl 8) or (body[1].toInt() and 0xFF)
                        val payloadStart = 2 + topicLen
                        if (payloadStart <= body.size) {
                            val jsonText = String(body, payloadStart, body.size - payloadStart, Charsets.UTF_8)
                            handleJsonMessage(jsonText)
                        }
                    }
                }
            }
        }
    }

    private fun handleJsonMessage(jsonText: String) {
        try {
            val obj = JSONObject(jsonText)
            when (obj.optString("type")) {
                "presence" -> {
                    val cid = obj.optString("cid")
                    if (cid.isBlank() || cid == clientId) return
                    val rankName = obj.optString("rank")
                    val peer = LobbyPeer(
                        clientId = cid,
                        name = obj.optString("name", "Shooter").ifBlank { "Shooter" }.take(18),
                        skillRating = obj.optInt("skill", 850).coerceIn(100, 5000),
                        rankTier = RankTier.entries.firstOrNull { it.name == rankName } ?: RankTier.ROOKIE,
                        uid = obj.optString("uid").ifBlank { null },
                        friendCode = obj.optString("code").ifBlank { null },
                        searching = obj.optBoolean("searching", true),
                        lastSeenMs = System.currentTimeMillis(),
                    )
                    peers[cid] = peer
                    val snapshot = peers.values.sortedBy { abs(it.skillRating - mySkill) }
                    scope.launch(Dispatchers.Main) { onPeersUpdated(snapshot) }
                }
                "bye" -> {
                    val cid = obj.optString("cid")
                    if (cid.isNotBlank()) {
                        peers.remove(cid)
                        val snapshot = peers.values.sortedBy { abs(it.skillRating - mySkill) }
                        scope.launch(Dispatchers.Main) { onPeersUpdated(snapshot) }
                    }
                }
                "match_found" -> {
                    if (!inQueue || matchedLock) return
                    val guestId = obj.optString("guestId")
                    if (guestId != clientId) return
                    val roomCode = obj.optString("roomCode").uppercase().filter { it.isLetterOrDigit() }.take(6)
                    if (roomCode.length < 4) return
                    matchedLock = true
                    inQueue = false
                    heartbeatJob?.cancel()
                    val rounds = obj.optInt("rounds", preferredRounds).coerceIn(1, 5)
                    val hostPeer = LobbyPeer(
                        clientId = obj.optString("hostId"),
                        name = obj.optString("hostName", "Opponent").ifBlank { "Opponent" }.take(18),
                        skillRating = obj.optInt("hostSkill", 850),
                        rankTier = SkillRatingHelper.rankTierFor(obj.optInt("hostSkill", 850)),
                        uid = obj.optString("hostUid").ifBlank { null },
                        friendCode = obj.optString("hostCode").ifBlank { null },
                        searching = false,
                    )
                    scope.launch(Dispatchers.Main) {
                        onMatchFound(roomCode, false, hostPeer, rounds)
                    }
                }
                "friend_invite" -> {
                    val roomCode = obj.optString("roomCode").uppercase().filter { it.isLetterOrDigit() }.take(6)
                    if (roomCode.length < 4) return
                    val invite = MatchInvite(
                        roomCode = roomCode,
                        fromName = obj.optString("fromName", "Friend").ifBlank { "Friend" }.take(18),
                        fromUid = obj.optString("fromUid").ifBlank { null },
                        fromSkill = obj.optInt("fromSkill", 850),
                        rounds = obj.optInt("rounds", 3).coerceIn(1, 5),
                    )
                    scope.launch(Dispatchers.Main) {
                        onInviteReceived(invite)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun broadcastJson(topic: String, builder: JSONObject.() -> Unit) {
        val json = JSONObject().apply(builder).toString()
        sendRaw(buildPublishPacket(topic, json))
    }

    private fun sendRaw(data: ByteArray) {
        try {
            webSocket?.send(data.toByteString())
        } catch (_: Exception) {
        }
    }

    private fun buildConnectPacket(cid: String): ByteArray {
        val varHeader = ByteArrayOutputStream().apply {
            writeUtf8("MQTT")
            write(0x04)
            write(0x02)
            write(0x00)
            write(60)
        }.toByteArray()
        val payload = ByteArrayOutputStream().apply { writeUtf8(cid) }.toByteArray()
        return wrapPacket(0x10, varHeader + payload)
    }

    private fun buildSubscribePacket(packetId: Int, topic: String): ByteArray {
        val body = ByteArrayOutputStream().apply {
            write((packetId ushr 8) and 0xFF)
            write(packetId and 0xFF)
            writeUtf8(topic)
            write(0x00)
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
}
