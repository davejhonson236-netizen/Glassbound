package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlin.random.Random

data class JoinedRoomInfo(
    val roomCode: String,
    val assignedRole: PlayerRole
)

interface GameSessionRepository {
    fun observeRoom(roomCode: String): Flow<GameRoom?>
    fun observeWhispers(roomCode: String, currentUserId: String): Flow<List<WhisperMessage>>
    suspend fun createRoom(role: PlayerRole, preferredSeed: String? = null): Result<JoinedRoomInfo>
    suspend fun joinRoom(roomCode: String): Result<JoinedRoomInfo>
    suspend fun updateRoomFields(roomCode: String, fields: Map<String, Any>): Result<Unit>
    suspend fun sendWhisper(
        roomCode: String,
        role: PlayerRole,
        senderName: String,
        text: String,
        symbolTag: String,
        memberUids: List<String>
    ): Result<Unit>
    fun disconnect() {}
}

/**
 * Encodes a local Wi-Fi / hotspot IPv4 address into a 6-character checksummed room code
 * (no Google account, no registration, no external server required).
 */
object RoomCodeCodec {
    const val DEFAULT_PORT = 45924
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // 32 chars = 5 bits/char

    data class Endpoint(val host: String, val port: Int)

    fun encode(ipv4: String, port: Int = DEFAULT_PORT): String {
        val parts = ipv4.split(".").mapNotNull { it.toIntOrNull() }
        require(parts.size == 4 && parts.all { it in 0..255 }) { "Invalid IPv4: $ipv4" }
        val (a, b, c, d) = parts

        val bits: Long = when {
            a == 127 && b == 0 && c == 0 && d == 1 -> {
                val salt = Random.nextInt(256)
                val p = port.coerceIn(1, 65535)
                val check = checksum(3, p shr 8, p and 0xFF, salt)
                (3L shl 28) or (p.toLong() shl 12) or (salt.toLong() shl 4) or check.toLong()
            }
            a == 192 && b == 168 -> {
                val salt = Random.nextInt(256)
                val check = checksum(0, c, d, salt)
                (0L shl 28) or (c.toLong() shl 20) or (d.toLong() shl 12) or (salt.toLong() shl 4) or check.toLong()
            }
            a == 10 -> {
                val check = checksum(1, b, c, d)
                (1L shl 28) or (b.toLong() shl 20) or (c.toLong() shl 12) or (d.toLong() shl 4) or check.toLong()
            }
            a == 172 && b in 16..31 -> {
                val salt = Random.nextInt(16)
                val sub = b - 16
                val check = checksum(2, sub, c, d xor salt)
                (2L shl 28) or (sub.toLong() shl 24) or (c.toLong() shl 16) or (d.toLong() shl 8) or (salt.toLong() shl 4) or check.toLong()
            }
            else -> {
                // Fallback to loopback-tagged port if non-private interface
                val salt = Random.nextInt(256)
                val p = port.coerceIn(1, 65535)
                val check = checksum(3, p shr 8, p and 0xFF, salt)
                (3L shl 28) or (p.toLong() shl 12) or (salt.toLong() shl 4) or check.toLong()
            }
        }

        return buildString(6) {
            for (i in 5 downTo 0) {
                val idx = ((bits ushr (i * 5)) and 0x1FL).toInt()
                append(ALPHABET[idx])
            }
        }
    }

    fun decode(rawCode: String): Endpoint? {
        val code = rawCode.trim().uppercase()
        if (code.length != 6) return null
        var bits = 0L
        for (ch in code) {
            val idx = ALPHABET.indexOf(ch)
            if (idx < 0) return null
            bits = (bits shl 5) or idx.toLong()
        }
        val type = ((bits ushr 28) and 0x3L).toInt()
        val check = (bits and 0xFL).toInt()

        return when (type) {
            0 -> {
                val c = ((bits ushr 20) and 0xFFL).toInt()
                val d = ((bits ushr 12) and 0xFFL).toInt()
                val salt = ((bits ushr 4) and 0xFFL).toInt()
                if (checksum(0, c, d, salt) != check) return null
                Endpoint("192.168.$c.$d", DEFAULT_PORT)
            }
            1 -> {
                val b = ((bits ushr 20) and 0xFFL).toInt()
                val c = ((bits ushr 12) and 0xFFL).toInt()
                val d = ((bits ushr 4) and 0xFFL).toInt()
                if (checksum(1, b, c, d) != check) return null
                Endpoint("10.$b.$c.$d", DEFAULT_PORT)
            }
            2 -> {
                val sub = ((bits ushr 24) and 0xFL).toInt()
                val c = ((bits ushr 16) and 0xFFL).toInt()
                val d = ((bits ushr 8) and 0xFFL).toInt()
                val salt = ((bits ushr 4) and 0xFL).toInt()
                if (checksum(2, sub, c, d xor salt) != check) return null
                Endpoint("172.${16 + sub}.$c.$d", DEFAULT_PORT)
            }
            3 -> {
                val p = ((bits ushr 12) and 0xFFFFL).toInt()
                val salt = ((bits ushr 4) and 0xFFL).toInt()
                if (checksum(3, p shr 8, p and 0xFF, salt) != check) return null
                Endpoint("127.0.0.1", p)
            }
            else -> null
        }
    }

    private fun checksum(t: Int, x: Int, y: Int, z: Int): Int =
        ((t * 7 + x * 3 + y * 5 + z * 11 + 5) and 0xF)

    fun findLocalIpv4Address(): String {
        return try {
            val candidates = mutableListOf<Pair<Int, String>>()
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                val priority = when {
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 1
                    name.startsWith("eth") || name.startsWith("en") -> 2
                    else -> 3
                }
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            candidates.add(priority to ip)
                        }
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second ?: "127.0.0.1"
        } catch (_: Throwable) {
            "127.0.0.1"
        }
    }
}

/**
 * Direct peer-to-peer Wi-Fi / Hotspot TCP session repository.
 * Host opens a ServerSocket and shares a 6-character code; Partner enters the code to connect directly.
 */
class LanDirectGameSessionRepository(
    private val bindPort: Int = RoomCodeCodec.DEFAULT_PORT,
    private val forceLoopback: Boolean = false
) : GameSessionRepository {

    private val localUid = "detective_${UUID.randomUUID().toString().take(8)}"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _room = MutableStateFlow<GameRoom?>(null)
    private val _whispers = MutableStateFlow<List<WhisperMessage>>(emptyList())

    private var isHost = false
    private var serverSocket: ServerSocket? = null
    private var peerSocket: Socket? = null
    private var peerWriter: PrintWriter? = null
    private var ioJob: Job? = null
    private val writeLock = Any()

    override fun observeRoom(roomCode: String): Flow<GameRoom?> = _room.asStateFlow()

    override fun observeWhispers(roomCode: String, currentUserId: String): Flow<List<WhisperMessage>> =
        _whispers.asStateFlow()

    override suspend fun createRoom(role: PlayerRole, preferredSeed: String?): Result<JoinedRoomInfo> = withContext(Dispatchers.IO) {
        try {
            disconnect()
            isHost = true
            val server = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(bindPort))
            }
            serverSocket = server
            val actualPort = server.localPort
            val hostIp = if (forceLoopback) "127.0.0.1" else RoomCodeCodec.findLocalIpv4Address()
            val code = RoomCodeCodec.encode(hostIp, actualPort)

            val initialRoom = GameRoom(
                id = code,
                roomCode = code,
                hostUid = localUid,
                status = "WAITING",
                currentLevel = 1L,
                inspectorUid = if (role == PlayerRole.INSPECTOR) localUid else "",
                mediumUid = if (role == PlayerRole.MEDIUM) localUid else "",
                inspectorName = if (role == PlayerRole.INSPECTOR) PlayerRole.INSPECTOR.displayName else "",
                mediumName = if (role == PlayerRole.MEDIUM) PlayerRole.MEDIUM.displayName else "",
                memberUids = listOf(localUid)
            )
            _room.value = initialRoom
            _whispers.value = emptyList()

            ioJob = scope.launch {
                acceptLoop(server)
            }

            Result.success(JoinedRoomInfo(roomCode = code, assignedRole = role))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            disconnect()
            Result.failure(IllegalStateException("Не удалось создать комнату: ${e.localizedMessage ?: "проверьте Wi-Fi"}"))
        }
    }

    override suspend fun joinRoom(roomCode: String): Result<JoinedRoomInfo> = withContext(Dispatchers.IO) {
        try {
            disconnect()
            isHost = false
            val code = roomCode.trim().uppercase()
            val endpoint = RoomCodeCodec.decode(code)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Неверный 6-значный код комнаты. Проверьте символы у напарника.")
                )

            val socket = Socket()
            socket.connect(InetSocketAddress(endpoint.host, endpoint.port), 5000)
            socket.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
            val writer = PrintWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)

            writer.println("JOIN|uid=${WireCodec.esc(localUid)}")
            val responseLine = reader.readLine()
                ?: throw IllegalStateException("Хост закрыл соединение.")

            val (cmd, map) = WireCodec.parseFrame(responseLine)
            if (cmd == "ERROR") {
                socket.close()
                return@withContext Result.failure(
                    IllegalStateException(map["message"] ?: "Комната уже заполнена.")
                )
            }
            if (cmd != "JOINED") {
                socket.close()
                return@withContext Result.failure(IllegalStateException("Неожиданный ответ от комнаты."))
            }

            val assignedRole = PlayerRole.fromNameSafe(map["assignedRole"])
            socket.soTimeout = 0
            peerSocket = socket
            peerWriter = writer

            // Read initial STATE frame sent right after JOINED
            val stateLine = reader.readLine()
            if (stateLine != null) {
                handleIncomingClientFrame(stateLine)
            }

            ioJob = scope.launch {
                readClientLoop(reader)
            }

            Result.success(JoinedRoomInfo(roomCode = code, assignedRole = assignedRole))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            disconnect()
            Result.failure(
                IllegalStateException(
                    "Не удалось подключиться по коду. Убедитесь, что оба телефона в одной Wi-Fi сети или точке доступа."
                )
            )
        }
    }

    override suspend fun updateRoomFields(roomCode: String, fields: Map<String, Any>): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (isHost) {
                    applyRoomFieldsLocally(fields)
                    _room.value?.let { broadcastStateToPeer(it) }
                } else {
                    // Optimistic local update + send PATCH to host
                    applyRoomFieldsLocally(fields)
                    val encoded = fields.entries.joinToString("&") { (k, v) ->
                        "${WireCodec.esc(k)}=${WireCodec.esc(v.toString())}"
                    }
                    sendLineToPeer("PATCH|$encoded")
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun sendWhisper(
        roomCode: String,
        role: PlayerRole,
        senderName: String,
        text: String,
        symbolTag: String,
        memberUids: List<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trimmedText = text.trim().take(240)
            val cleanSymbol = symbolTag.trim().take(40)
            if (trimmedText.isEmpty() && cleanSymbol.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Сообщение не может быть пустым."))
            }
            val msg = WhisperMessage(
                id = UUID.randomUUID().toString().take(8),
                senderUid = localUid,
                senderRole = role.name,
                senderName = role.displayName,
                text = trimmedText,
                symbolTag = cleanSymbol,
                memberUids = memberUids,
                createdAt = System.currentTimeMillis()
            )
            if (isHost) {
                _whispers.update { it + msg }
                sendLineToPeer(WireCodec.encodeWhisper("WHISPER_ADD", msg))
            } else {
                sendLineToPeer(WireCodec.encodeWhisper("WHISPER", msg))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun disconnect() {
        ioJob?.cancel()
        ioJob = null
        synchronized(writeLock) {
            try { peerWriter?.close() } catch (_: Throwable) {}
            peerWriter = null
        }
        try { peerSocket?.close() } catch (_: Throwable) {}
        peerSocket = null
        try { serverSocket?.close() } catch (_: Throwable) {}
        serverSocket = null
    }

    private suspend fun acceptLoop(server: ServerSocket) {
        while (scope.isActive && !server.isClosed) {
            val client = try {
                server.accept()
            } catch (_: Throwable) {
                break
            }
            handleAcceptedClient(client)
        }
    }

    private fun handleAcceptedClient(client: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
            val writer = PrintWriter(OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)
            val firstLine = reader.readLine() ?: run {
                client.close()
                return
            }
            val (cmd, map) = WireCodec.parseFrame(firstLine)
            if (cmd != "JOIN") {
                writer.println("ERROR|message=${WireCodec.esc("Неверный запрос подключения.")}")
                client.close()
                return
            }

            val current = _room.value ?: run {
                writer.println("ERROR|message=${WireCodec.esc("Комната закрыта.")}")
                client.close()
                return
            }

            val partnerUid = map["uid"].orEmpty().ifBlank { "partner_${UUID.randomUUID().toString().take(6)}" }
            val assignedRole = if (current.inspectorUid.isBlank()) PlayerRole.INSPECTOR else PlayerRole.MEDIUM

            if (current.memberUids.size >= 2 && partnerUid !in current.memberUids) {
                writer.println("ERROR|message=${WireCodec.esc("Комната уже заполнена двумя игроками.")}")
                client.close()
                return
            }

            // Replace old peer socket if reconnecting
            synchronized(writeLock) {
                try { peerSocket?.close() } catch (_: Throwable) {}
                peerSocket = client
                peerWriter = writer
            }

            val updatedRoom = if (assignedRole == PlayerRole.INSPECTOR) {
                current.copy(
                    inspectorUid = partnerUid,
                    inspectorName = PlayerRole.INSPECTOR.displayName,
                    memberUids = (current.memberUids + partnerUid).distinct(),
                    status = if (current.status == "COMPLETED") "COMPLETED" else "ACTIVE",
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                current.copy(
                    mediumUid = partnerUid,
                    mediumName = PlayerRole.MEDIUM.displayName,
                    memberUids = (current.memberUids + partnerUid).distinct(),
                    status = if (current.status == "COMPLETED") "COMPLETED" else "ACTIVE",
                    updatedAt = System.currentTimeMillis()
                )
            }
            _room.value = updatedRoom

            writer.println("JOINED|assignedRole=${assignedRole.name}")
            broadcastStateToPeer(updatedRoom)
            _whispers.value.forEach { w ->
                sendLineToPeer(WireCodec.encodeWhisper("WHISPER_ADD", w))
            }

            // Listen for partner PATCH & WHISPER frames
            while (true) {
                val line = reader.readLine() ?: break
                handleIncomingHostFrame(line)
            }
        } catch (_: Throwable) {
            // Peer disconnected cleanly or timed out
        }
    }

    private fun handleIncomingHostFrame(line: String) {
        val (cmd, map) = WireCodec.parseFrame(line)
        when (cmd) {
            "PATCH" -> {
                applyRawStringPatch(map)
                _room.value?.let { broadcastStateToPeer(it) }
            }
            "WHISPER" -> {
                val msg = WireCodec.decodeWhisper(map)
                _whispers.update { it + msg }
                sendLineToPeer(WireCodec.encodeWhisper("WHISPER_ADD", msg))
            }
        }
    }

    private fun readClientLoop(reader: BufferedReader) {
        try {
            while (true) {
                val line = reader.readLine() ?: break
                handleIncomingClientFrame(line)
            }
        } catch (_: Throwable) {
            // Connection closed
        }
    }

    private fun handleIncomingClientFrame(line: String) {
        val (cmd, map) = WireCodec.parseFrame(line)
        when (cmd) {
            "STATE" -> _room.value = WireCodec.decodeRoom(map)
            "WHISPER_ADD" -> {
                val msg = WireCodec.decodeWhisper(map)
                _whispers.update { list ->
                    if (list.any { it.id == msg.id }) list else list + msg
                }
            }
        }
    }

    private fun broadcastStateToPeer(room: GameRoom) {
        sendLineToPeer(WireCodec.encodeRoom(room))
    }

    private fun sendLineToPeer(line: String) {
        synchronized(writeLock) {
            try {
                peerWriter?.println(line)
            } catch (_: Throwable) {
            }
        }
    }

    private fun applyRoomFieldsLocally(fields: Map<String, Any>) {
        _room.update { current ->
            val base = current ?: return@update null
            applyPatchToRoom(base, fields)
        }
    }

    private fun applyRawStringPatch(raw: Map<String, String>) {
        val typed = mutableMapOf<String, Any>()
        raw.forEach { (k, v) ->
            typed[k] = when (k) {
                "clockWeightLeft", "clockWeightCenter", "clockWeightRight", "currentLevel" -> v.toLongOrNull() ?: 1L
                "status", "inspectorSuspectPick", "mediumSuspectPick", "inspectorItemPick", "mediumItemPick",
                "glyphNote1", "glyphNote2", "glyphNote3", "glyphNote4" -> v
                else -> v.toBooleanStrictOrNull() ?: v
            }
        }
        applyRoomFieldsLocally(typed)
    }
}

internal fun applyPatchToRoom(current: GameRoom, fields: Map<String, Any>): GameRoom {
    var next = current
    fields.forEach { (key, value) ->
        next = when (key) {
            "status" -> next.copy(status = value as? String ?: next.status)
            "pencilPickedUp" -> next.copy(pencilPickedUp = value as? Boolean ?: next.pencilPickedUp)
            "guestbookRubbed" -> next.copy(guestbookRubbed = value as? Boolean ?: next.guestbookRubbed)
            "tuningForkPickedUp" -> next.copy(tuningForkPickedUp = value as? Boolean ?: next.tuningForkPickedUp)
            "deskGhostTuned" -> next.copy(deskGhostTuned = value as? Boolean ?: next.deskGhostTuned)
            "ghostAudioPlayed" -> next.copy(ghostAudioPlayed = value as? Boolean ?: next.ghostAudioPlayed)
            "phoneSolved" -> next.copy(phoneSolved = value as? Boolean ?: next.phoneSolved)
            "newspaperPickedUp" -> next.copy(newspaperPickedUp = value as? Boolean ?: next.newspaperPickedUp)
            "memoryCandlePickedUp" -> next.copy(memoryCandlePickedUp = value as? Boolean ?: next.memoryCandlePickedUp)
            "inspectorAtMirror" -> next.copy(inspectorAtMirror = value as? Boolean ?: next.inspectorAtMirror)
            "mediumAtMirror" -> next.copy(mediumAtMirror = value as? Boolean ?: next.mediumAtMirror)
            "newspaperHeldToMirror" -> next.copy(newspaperHeldToMirror = value as? Boolean ?: next.newspaperHeldToMirror)
            "mirrorFrostCleared" -> next.copy(mirrorFrostCleared = value as? Boolean ?: next.mirrorFrostCleared)
            "mirrorShardPickedUp" -> next.copy(mirrorShardPickedUp = value as? Boolean ?: next.mirrorShardPickedUp)
            "mirrorSynced" -> next.copy(mirrorSynced = value as? Boolean ?: next.mirrorSynced)
            "trunkUnlocked" -> next.copy(trunkUnlocked = value as? Boolean ?: next.trunkUnlocked)
            "brassKeyPickedUp" -> next.copy(brassKeyPickedUp = value as? Boolean ?: next.brassKeyPickedUp)
            "handkerchiefPickedUp" -> next.copy(handkerchiefPickedUp = value as? Boolean ?: next.handkerchiefPickedUp)
            "frontDoorInspected" -> next.copy(frontDoorInspected = value as? Boolean ?: next.frontDoorInspected)
            "clockUnlocked" -> next.copy(clockUnlocked = value as? Boolean ?: next.clockUnlocked)
            "clockGearsAligned" -> next.copy(clockGearsAligned = value as? Boolean ?: next.clockGearsAligned)
            "doorGhostTriggered" -> next.copy(doorGhostTriggered = value as? Boolean ?: next.doorGhostTriggered)
            "fireplaceGlyphsRevealed" -> next.copy(fireplaceGlyphsRevealed = value as? Boolean ?: next.fireplaceGlyphsRevealed)
            "clockWeightLeft" -> next.copy(clockWeightLeft = (value as? Number)?.toLong() ?: next.clockWeightLeft)
            "clockWeightCenter" -> next.copy(clockWeightCenter = (value as? Number)?.toLong() ?: next.clockWeightCenter)
            "clockWeightRight" -> next.copy(clockWeightRight = (value as? Number)?.toLong() ?: next.clockWeightRight)
            "paintingShifted" -> next.copy(paintingShifted = value as? Boolean ?: next.paintingShifted)
            "studyKeyPickedUp" -> next.copy(studyKeyPickedUp = value as? Boolean ?: next.studyKeyPickedUp)
            "deductionOpen" -> next.copy(deductionOpen = value as? Boolean ?: next.deductionOpen)
            "inspectorSuspectPick" -> next.copy(inspectorSuspectPick = value as? String ?: next.inspectorSuspectPick)
            "mediumSuspectPick" -> next.copy(mediumSuspectPick = value as? String ?: next.mediumSuspectPick)
            "inspectorItemPick" -> next.copy(inspectorItemPick = value as? String ?: next.inspectorItemPick)
            "mediumItemPick" -> next.copy(mediumItemPick = value as? String ?: next.mediumItemPick)
            "inspectorConfirmed" -> next.copy(inspectorConfirmed = value as? Boolean ?: next.inspectorConfirmed)
            "mediumConfirmed" -> next.copy(mediumConfirmed = value as? Boolean ?: next.mediumConfirmed)
            "deductionSolved" -> next.copy(deductionSolved = value as? Boolean ?: next.deductionSolved)
            "studyDoorOpened" -> next.copy(studyDoorOpened = value as? Boolean ?: next.studyDoorOpened)
            "glyphNote1" -> next.copy(glyphNote1 = value as? String ?: next.glyphNote1)
            "glyphNote2" -> next.copy(glyphNote2 = value as? String ?: next.glyphNote2)
            "glyphNote3" -> next.copy(glyphNote3 = value as? String ?: next.glyphNote3)
            "glyphNote4" -> next.copy(glyphNote4 = value as? String ?: next.glyphNote4)
            else -> next
        }
    }
    if (next.inspectorAtMirror && next.mediumAtMirror && !next.mirrorSynced) {
        next = next.copy(mirrorSynced = true)
    }
    return next.copy(updatedAt = System.currentTimeMillis())
}

private object WireCodec {
    fun esc(s: String): String = buildString(s.length) {
        for (ch in s) {
            when (ch) {
                '%' -> append("%25")
                '|' -> append("%7C")
                '&' -> append("%26")
                '=' -> append("%3D")
                '\n' -> append("%0A")
                '\r' -> append("%0D")
                ',' -> append("%2C")
                else -> append(ch)
            }
        }
    }

    fun unesc(s: String): String = buildString(s.length) {
        var i = 0
        while (i < s.length) {
            if (s[i] == '%' && i + 2 < s.length) {
                val code = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (code != null) {
                    append(code.toChar())
                    i += 3
                    continue
                }
            }
            append(s[i])
            i++
        }
    }

    fun parseFrame(line: String): Pair<String, Map<String, String>> {
        val bar = line.indexOf('|')
        if (bar < 0) return line to emptyMap()
        val cmd = line.substring(0, bar)
        val body = line.substring(bar + 1)
        val map = mutableMapOf<String, String>()
        if (body.isNotEmpty()) {
            body.split('&').forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    map[unesc(pair.substring(0, eq))] = unesc(pair.substring(eq + 1))
                }
            }
        }
        return cmd to map
    }

    fun encodeRoom(r: GameRoom): String {
        val fields = listOf(
            "id" to r.id,
            "roomCode" to r.roomCode,
            "hostUid" to r.hostUid,
            "status" to r.status,
            "currentLevel" to r.currentLevel.toString(),
            "inspectorUid" to r.inspectorUid,
            "mediumUid" to r.mediumUid,
            "inspectorName" to r.inspectorName,
            "mediumName" to r.mediumName,
            "memberUids" to r.memberUids.joinToString(";"),
            "pencilPickedUp" to r.pencilPickedUp.toString(),
            "guestbookRubbed" to r.guestbookRubbed.toString(),
            "tuningForkPickedUp" to r.tuningForkPickedUp.toString(),
            "deskGhostTuned" to r.deskGhostTuned.toString(),
            "ghostAudioPlayed" to r.ghostAudioPlayed.toString(),
            "phoneSolved" to r.phoneSolved.toString(),
            "newspaperPickedUp" to r.newspaperPickedUp.toString(),
            "memoryCandlePickedUp" to r.memoryCandlePickedUp.toString(),
            "inspectorAtMirror" to r.inspectorAtMirror.toString(),
            "mediumAtMirror" to r.mediumAtMirror.toString(),
            "newspaperHeldToMirror" to r.newspaperHeldToMirror.toString(),
            "mirrorFrostCleared" to r.mirrorFrostCleared.toString(),
            "mirrorShardPickedUp" to r.mirrorShardPickedUp.toString(),
            "mirrorSynced" to r.mirrorSynced.toString(),
            "trunkUnlocked" to r.trunkUnlocked.toString(),
            "brassKeyPickedUp" to r.brassKeyPickedUp.toString(),
            "handkerchiefPickedUp" to r.handkerchiefPickedUp.toString(),
            "frontDoorInspected" to r.frontDoorInspected.toString(),
            "clockUnlocked" to r.clockUnlocked.toString(),
            "clockGearsAligned" to r.clockGearsAligned.toString(),
            "doorGhostTriggered" to r.doorGhostTriggered.toString(),
            "fireplaceGlyphsRevealed" to r.fireplaceGlyphsRevealed.toString(),
            "clockWeightLeft" to r.clockWeightLeft.toString(),
            "clockWeightCenter" to r.clockWeightCenter.toString(),
            "clockWeightRight" to r.clockWeightRight.toString(),
            "paintingShifted" to r.paintingShifted.toString(),
            "studyKeyPickedUp" to r.studyKeyPickedUp.toString(),
            "deductionOpen" to r.deductionOpen.toString(),
            "inspectorSuspectPick" to r.inspectorSuspectPick,
            "mediumSuspectPick" to r.mediumSuspectPick,
            "inspectorItemPick" to r.inspectorItemPick,
            "mediumItemPick" to r.mediumItemPick,
            "inspectorConfirmed" to r.inspectorConfirmed.toString(),
            "mediumConfirmed" to r.mediumConfirmed.toString(),
            "deductionSolved" to r.deductionSolved.toString(),
            "studyDoorOpened" to r.studyDoorOpened.toString(),
            "glyphNote1" to r.glyphNote1,
            "glyphNote2" to r.glyphNote2,
            "glyphNote3" to r.glyphNote3,
            "glyphNote4" to r.glyphNote4,
            "createdAt" to r.createdAt.toString(),
            "updatedAt" to r.updatedAt.toString()
        )
        return "STATE|" + fields.joinToString("&") { (k, v) -> "${esc(k)}=${esc(v)}" }
    }

    fun decodeRoom(m: Map<String, String>): GameRoom = GameRoom(
        id = m["id"].orEmpty(),
        roomCode = m["roomCode"].orEmpty(),
        hostUid = m["hostUid"].orEmpty(),
        status = m["status"].orEmpty().ifBlank { "ACTIVE" },
        currentLevel = m["currentLevel"]?.toLongOrNull() ?: 1L,
        inspectorUid = m["inspectorUid"].orEmpty(),
        mediumUid = m["mediumUid"].orEmpty(),
        inspectorName = m["inspectorName"].orEmpty(),
        mediumName = m["mediumName"].orEmpty(),
        memberUids = m["memberUids"].orEmpty().split(";").filter { it.isNotBlank() },
        pencilPickedUp = m["pencilPickedUp"]?.toBooleanStrictOrNull() ?: false,
        guestbookRubbed = m["guestbookRubbed"]?.toBooleanStrictOrNull() ?: false,
        tuningForkPickedUp = m["tuningForkPickedUp"]?.toBooleanStrictOrNull() ?: false,
        deskGhostTuned = m["deskGhostTuned"]?.toBooleanStrictOrNull() ?: false,
        ghostAudioPlayed = m["ghostAudioPlayed"]?.toBooleanStrictOrNull() ?: false,
        phoneSolved = m["phoneSolved"]?.toBooleanStrictOrNull() ?: false,
        newspaperPickedUp = m["newspaperPickedUp"]?.toBooleanStrictOrNull() ?: false,
        memoryCandlePickedUp = m["memoryCandlePickedUp"]?.toBooleanStrictOrNull() ?: false,
        inspectorAtMirror = m["inspectorAtMirror"]?.toBooleanStrictOrNull() ?: false,
        mediumAtMirror = m["mediumAtMirror"]?.toBooleanStrictOrNull() ?: false,
        newspaperHeldToMirror = m["newspaperHeldToMirror"]?.toBooleanStrictOrNull() ?: false,
        mirrorFrostCleared = m["mirrorFrostCleared"]?.toBooleanStrictOrNull() ?: false,
        mirrorShardPickedUp = m["mirrorShardPickedUp"]?.toBooleanStrictOrNull() ?: false,
        mirrorSynced = m["mirrorSynced"]?.toBooleanStrictOrNull() ?: false,
        trunkUnlocked = m["trunkUnlocked"]?.toBooleanStrictOrNull() ?: false,
        brassKeyPickedUp = m["brassKeyPickedUp"]?.toBooleanStrictOrNull() ?: false,
        handkerchiefPickedUp = m["handkerchiefPickedUp"]?.toBooleanStrictOrNull() ?: false,
        frontDoorInspected = m["frontDoorInspected"]?.toBooleanStrictOrNull() ?: false,
        clockUnlocked = m["clockUnlocked"]?.toBooleanStrictOrNull() ?: false,
        clockGearsAligned = m["clockGearsAligned"]?.toBooleanStrictOrNull() ?: false,
        doorGhostTriggered = m["doorGhostTriggered"]?.toBooleanStrictOrNull() ?: false,
        fireplaceGlyphsRevealed = m["fireplaceGlyphsRevealed"]?.toBooleanStrictOrNull() ?: false,
        clockWeightLeft = m["clockWeightLeft"]?.toLongOrNull() ?: 3L,
        clockWeightCenter = m["clockWeightCenter"]?.toLongOrNull() ?: 3L,
        clockWeightRight = m["clockWeightRight"]?.toLongOrNull() ?: 3L,
        paintingShifted = m["paintingShifted"]?.toBooleanStrictOrNull() ?: false,
        studyKeyPickedUp = m["studyKeyPickedUp"]?.toBooleanStrictOrNull() ?: false,
        deductionOpen = m["deductionOpen"]?.toBooleanStrictOrNull() ?: false,
        inspectorSuspectPick = m["inspectorSuspectPick"].orEmpty(),
        mediumSuspectPick = m["mediumSuspectPick"].orEmpty(),
        inspectorItemPick = m["inspectorItemPick"].orEmpty(),
        mediumItemPick = m["mediumItemPick"].orEmpty(),
        inspectorConfirmed = m["inspectorConfirmed"]?.toBooleanStrictOrNull() ?: false,
        mediumConfirmed = m["mediumConfirmed"]?.toBooleanStrictOrNull() ?: false,
        deductionSolved = m["deductionSolved"]?.toBooleanStrictOrNull() ?: false,
        studyDoorOpened = m["studyDoorOpened"]?.toBooleanStrictOrNull() ?: false,
        glyphNote1 = m["glyphNote1"].orEmpty(),
        glyphNote2 = m["glyphNote2"].orEmpty(),
        glyphNote3 = m["glyphNote3"].orEmpty(),
        glyphNote4 = m["glyphNote4"].orEmpty(),
        createdAt = m["createdAt"]?.toLongOrNull() ?: System.currentTimeMillis(),
        updatedAt = m["updatedAt"]?.toLongOrNull() ?: System.currentTimeMillis()
    )

    fun encodeWhisper(cmd: String, w: WhisperMessage): String {
        val fields = listOf(
            "id" to w.id,
            "senderUid" to w.senderUid,
            "senderRole" to w.senderRole,
            "senderName" to w.senderName,
            "text" to w.text,
            "symbolTag" to w.symbolTag,
            "memberUids" to w.memberUids.joinToString(";"),
            "createdAt" to w.createdAt.toString()
        )
        return "$cmd|" + fields.joinToString("&") { (k, v) -> "${esc(k)}=${esc(v)}" }
    }

    fun decodeWhisper(m: Map<String, String>): WhisperMessage = WhisperMessage(
        id = m["id"].orEmpty().ifBlank { UUID.randomUUID().toString().take(8) },
        senderUid = m["senderUid"].orEmpty(),
        senderRole = m["senderRole"].orEmpty().ifBlank { PlayerRole.INSPECTOR.name },
        senderName = m["senderName"].orEmpty(),
        text = m["text"].orEmpty(),
        symbolTag = m["symbolTag"].orEmpty(),
        memberUids = m["memberUids"].orEmpty().split(";").filter { it.isNotBlank() },
        createdAt = m["createdAt"]?.toLongOrNull() ?: System.currentTimeMillis()
    )
}

class SoloLocalGameSessionRepository : GameSessionRepository {
    companion object {
        const val SOLO_ROOM_CODE = "SOLO24"
        const val SOLO_UID = "solo_detective"
    }

    private val _room = MutableStateFlow(createInitialSoloRoom())
    private val _whispers = MutableStateFlow(
        listOf(
            WhisperMessage(
                id = "welcome_1",
                senderUid = SOLO_UID,
                senderRole = PlayerRole.MEDIUM.name,
                senderName = PlayerRole.MEDIUM.displayName,
                text = "Грэм, ты слышишь меня сквозь зеркало? Переключай роли в верхней панели, чтобы исследовать оба мира.",
                symbolTag = WhisperSymbol.MIRROR.code,
                memberUids = listOf(SOLO_UID),
                createdAt = System.currentTimeMillis()
            )
        )
    )

    private fun createInitialSoloRoom(): GameRoom = GameRoom(
        id = SOLO_ROOM_CODE,
        roomCode = SOLO_ROOM_CODE,
        hostUid = SOLO_UID,
        status = "ACTIVE",
        currentLevel = 1L,
        inspectorUid = SOLO_UID,
        mediumUid = SOLO_UID,
        inspectorName = PlayerRole.INSPECTOR.displayName,
        mediumName = PlayerRole.MEDIUM.displayName,
        memberUids = listOf(SOLO_UID),
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )

    fun resetSoloSession() {
        _room.value = createInitialSoloRoom()
        _whispers.value = listOf(
            WhisperMessage(
                id = "welcome_${UUID.randomUUID().toString().take(6)}",
                senderUid = SOLO_UID,
                senderRole = PlayerRole.MEDIUM.name,
                senderName = PlayerRole.MEDIUM.displayName,
                text = "Грэм, ты слышишь меня сквозь зеркало? Исследуй фойе и переключайся между мирами.",
                symbolTag = WhisperSymbol.MIRROR.code,
                memberUids = listOf(SOLO_UID),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    override fun observeRoom(roomCode: String): Flow<GameRoom?> = _room.asStateFlow()

    override fun observeWhispers(roomCode: String, currentUserId: String): Flow<List<WhisperMessage>> =
        _whispers.asStateFlow()

    override suspend fun createRoom(role: PlayerRole, preferredSeed: String?): Result<JoinedRoomInfo> {
        resetSoloSession()
        return Result.success(JoinedRoomInfo(SOLO_ROOM_CODE, role))
    }

    override suspend fun joinRoom(roomCode: String): Result<JoinedRoomInfo> {
        return Result.success(JoinedRoomInfo(SOLO_ROOM_CODE, PlayerRole.INSPECTOR))
    }

    override suspend fun updateRoomFields(roomCode: String, fields: Map<String, Any>): Result<Unit> {
        _room.update { current -> applyPatchToRoom(current, fields) }
        return Result.success(Unit)
    }

    override suspend fun sendWhisper(
        roomCode: String,
        role: PlayerRole,
        senderName: String,
        text: String,
        symbolTag: String,
        memberUids: List<String>
    ): Result<Unit> {
        val msg = WhisperMessage(
            id = UUID.randomUUID().toString().take(8),
            senderUid = SOLO_UID,
            senderRole = role.name,
            senderName = role.displayName,
            text = text.trim().take(240),
            symbolTag = symbolTag.trim().take(40),
            memberUids = memberUids,
            createdAt = System.currentTimeMillis()
        )
        _whispers.update { it + msg }
        return Result.success(Unit)
    }
}
