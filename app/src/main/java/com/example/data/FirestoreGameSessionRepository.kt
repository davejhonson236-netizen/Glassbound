package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class FirestoreRoomDoc(
    val roomCode: String = "",
    val hostUid: String = "",
    val status: String = "WAITING",
    val currentLevel: Long = 1L,
    val inspectorUid: String = "",
    val mediumUid: String = "",
    val inspectorName: String = "",
    val mediumName: String = "",
    val memberUids: List<String> = emptyList(),
    val pencilPickedUp: Boolean = false,
    val guestbookRubbed: Boolean = false,
    val tuningForkPickedUp: Boolean = false,
    val deskGhostTuned: Boolean = false,
    val ghostAudioPlayed: Boolean = false,
    val phoneSolved: Boolean = false,
    val newspaperPickedUp: Boolean = false,
    val memoryCandlePickedUp: Boolean = false,
    val inspectorAtMirror: Boolean = false,
    val mediumAtMirror: Boolean = false,
    val newspaperHeldToMirror: Boolean = false,
    val mirrorFrostCleared: Boolean = false,
    val mirrorShardPickedUp: Boolean = false,
    val mirrorSynced: Boolean = false,
    val trunkUnlocked: Boolean = false,
    val brassKeyPickedUp: Boolean = false,
    val handkerchiefPickedUp: Boolean = false,
    val frontDoorInspected: Boolean = false,
    val clockUnlocked: Boolean = false,
    val clockGearsAligned: Boolean = false,
    val doorGhostTriggered: Boolean = false,
    val fireplaceGlyphsRevealed: Boolean = false,
    val clockWeightLeft: Long = 3L,
    val clockWeightCenter: Long = 3L,
    val clockWeightRight: Long = 3L,
    val paintingShifted: Boolean = false,
    val studyKeyPickedUp: Boolean = false,
    val deductionOpen: Boolean = false,
    val inspectorSuspectPick: String = "",
    val mediumSuspectPick: String = "",
    val inspectorItemPick: String = "",
    val mediumItemPick: String = "",
    val inspectorConfirmed: Boolean = false,
    val mediumConfirmed: Boolean = false,
    val deductionSolved: Boolean = false,
    val studyDoorOpened: Boolean = false,
    val glyphNote1: String = "",
    val glyphNote2: String = "",
    val glyphNote3: String = "",
    val glyphNote4: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreWhisperDoc(
    val senderUid: String = "",
    val senderRole: String = "INSPECTOR",
    val senderName: String = "",
    val text: String = "",
    val symbolTag: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Lightweight Internet Co-op Repository backed by Firebase Firestore.
 * Two players anywhere in the world connect via a shared 6-character Seed (`roomCode`).
 * All puzzles are deterministically derived from the Seed locally on each device,
 * keeping server usage minimal (~30 tiny document updates for an entire Level 1 session).
 */
class FirestoreGameSessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : GameSessionRepository {

    companion object {
        private const val ROOMS_COLLECTION = "rooms"
        private const val WHISPERS_COLLECTION = "whispers"
        private const val SEED_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val VALID_SEED_REGEX = Regex("^[A-Z0-9]{6}$")

        fun generateRandomSeed(): String = buildString(6) {
            repeat(6) {
                append(SEED_ALPHABET[Random.nextInt(SEED_ALPHABET.length)])
            }
        }
    }

    @Volatile
    private var lastObservedRoom: GameRoom? = null

    override fun observeRoom(roomCode: String): Flow<GameRoom?> {
        val currentUid = auth.currentUser?.uid
        val code = normalizeSeed(roomCode)
        if (currentUid.isNullOrBlank() || !VALID_SEED_REGEX.matches(code)) {
            return emptyFlow()
        }
        val path = "$ROOMS_COLLECTION/$code"
        return callbackFlow {
            val reg = db.collection(ROOMS_COLLECTION).document(code)
                .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snap != null && snap.exists()) {
                        val room = snap.toGameRoom()
                        lastObservedRoom = room
                        trySend(room)
                    } else {
                        lastObservedRoom = null
                        trySend(null)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    override fun observeWhispers(roomCode: String, currentUserId: String): Flow<List<WhisperMessage>> {
        val uid = auth.currentUser?.uid ?: currentUserId
        val code = normalizeSeed(roomCode)
        if (uid.isBlank() || !VALID_SEED_REGEX.matches(code)) {
            return emptyFlow()
        }
        return callbackFlow {
            val reg = db.collection(ROOMS_COLLECTION).document(code)
                .collection(WHISPERS_COLLECTION)
                .whereArrayContains("memberUids", uid)
                .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val list = snap?.documents
                        ?.map { doc -> doc.toWhisperMessage() }
                        ?.sortedBy { it.createdAt }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    override suspend fun createRoom(role: PlayerRole, preferredSeed: String?): Result<JoinedRoomInfo> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Сначала войдите через Google, чтобы играть по интернету."))

        val customRaw = preferredSeed?.trim()?.uppercase().orEmpty()
        if (customRaw.isNotEmpty() && !VALID_SEED_REGEX.matches(customRaw)) {
            return Result.failure(IllegalArgumentException("Сид должен состоять ровно из 6 латинских букв или цифр."))
        }

        val code = if (customRaw.isNotEmpty()) customRaw else generateRandomSeed()
        val docRef = db.collection(ROOMS_COLLECTION).document(code)
        val path = "$ROOMS_COLLECTION/$code"

        return try {
            // First check if a room with this Seed already exists (supports reconnect or quick Seed sharing)
            val existingSnap = try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Non-member get on an already ACTIVE room throws PERMISSION_DENIED by security rules
                if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                    return Result.failure(
                        IllegalStateException("Сид $code уже занят другой игрой. Выберите другой Сид или подключитесь по нему.")
                    )
                }
                handleFirestoreError(e, OperationType.GET, path)
            }

            if (existingSnap.exists()) {
                val existing = existingSnap.toGameRoom()
                if (uid in existing.memberUids) {
                    val myRole = if (existing.inspectorUid == uid) PlayerRole.INSPECTOR else PlayerRole.MEDIUM
                    lastObservedRoom = existing
                    return Result.success(JoinedRoomInfo(code, myRole))
                }
                return Result.failure(
                    IllegalStateException("Комната с Сидом $code уже создана — нажмите «Подключиться по Сиду».")
                )
            }

            val payload = hashMapOf<String, Any>(
                "roomCode" to code,
                "hostUid" to uid,
                "status" to "WAITING",
                "currentLevel" to 1L,
                "inspectorUid" to if (role == PlayerRole.INSPECTOR) uid else "",
                "mediumUid" to if (role == PlayerRole.MEDIUM) uid else "",
                "inspectorName" to if (role == PlayerRole.INSPECTOR) PlayerRole.INSPECTOR.displayName else "",
                "mediumName" to if (role == PlayerRole.MEDIUM) PlayerRole.MEDIUM.displayName else "",
                "memberUids" to listOf(uid),
                "pencilPickedUp" to false,
                "guestbookRubbed" to false,
                "tuningForkPickedUp" to false,
                "deskGhostTuned" to false,
                "ghostAudioPlayed" to false,
                "phoneSolved" to false,
                "newspaperPickedUp" to false,
                "memoryCandlePickedUp" to false,
                "inspectorAtMirror" to false,
                "mediumAtMirror" to false,
                "newspaperHeldToMirror" to false,
                "mirrorFrostCleared" to false,
                "mirrorShardPickedUp" to false,
                "mirrorSynced" to false,
                "trunkUnlocked" to false,
                "brassKeyPickedUp" to false,
                "handkerchiefPickedUp" to false,
                "frontDoorInspected" to false,
                "clockUnlocked" to false,
                "clockGearsAligned" to false,
                "doorGhostTriggered" to false,
                "fireplaceGlyphsRevealed" to false,
                "clockWeightLeft" to 3L,
                "clockWeightCenter" to 3L,
                "clockWeightRight" to 3L,
                "paintingShifted" to false,
                "studyKeyPickedUp" to false,
                "deductionOpen" to false,
                "inspectorSuspectPick" to "",
                "mediumSuspectPick" to "",
                "inspectorItemPick" to "",
                "mediumItemPick" to "",
                "inspectorConfirmed" to false,
                "mediumConfirmed" to false,
                "deductionSolved" to false,
                "studyDoorOpened" to false,
                "glyphNote1" to "",
                "glyphNote2" to "",
                "glyphNote3" to "",
                "glyphNote4" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            try {
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
            }

            Result.success(JoinedRoomInfo(code, role))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun joinRoom(roomCode: String): Result<JoinedRoomInfo> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Сначала войдите через Google, чтобы подключиться по Сиду."))

        val code = normalizeSeed(roomCode)
        if (!VALID_SEED_REGEX.matches(code)) {
            return Result.failure(IllegalArgumentException("Введите 6-значный Сид из латинских букв и цифр."))
        }

        val docRef = db.collection(ROOMS_COLLECTION).document(code)
        val path = "$ROOMS_COLLECTION/$code"

        return try {
            val snap = try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                    return Result.failure(IllegalStateException("Комната с Сидом $code уже заполнена другими игроками."))
                }
                handleFirestoreError(e, OperationType.GET, path)
            }

            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Комната с Сидом $code не найдена. Проверьте символы у напарника."))
            }

            val existing = snap.toGameRoom()
            // Reconnect if user is already a member of this Seed
            if (uid in existing.memberUids) {
                val myRole = if (existing.inspectorUid == uid) PlayerRole.INSPECTOR else PlayerRole.MEDIUM
                lastObservedRoom = existing
                return Result.success(JoinedRoomInfo(code, myRole))
            }

            if (existing.status != "WAITING" || existing.memberUids.size >= 2) {
                return Result.failure(IllegalStateException("Комната с Сидом $code уже занята двумя игроками."))
            }

            val assignedRole = if (existing.inspectorUid.isBlank()) PlayerRole.INSPECTOR else PlayerRole.MEDIUM
            val updates = if (assignedRole == PlayerRole.INSPECTOR) {
                mapOf(
                    "inspectorUid" to uid,
                    "inspectorName" to PlayerRole.INSPECTOR.displayName,
                    "memberUids" to (existing.memberUids + uid).distinct(),
                    "status" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "mediumUid" to uid,
                    "mediumName" to PlayerRole.MEDIUM.displayName,
                    "memberUids" to (existing.memberUids + uid).distinct(),
                    "status" to "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            try {
                docRef.update(updates).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }

            Result.success(JoinedRoomInfo(code, assignedRole))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateRoomFields(roomCode: String, fields: Map<String, Any>): Result<Unit> {
        if (auth.currentUser == null) {
            return Result.failure(IllegalStateException("Требуется авторизация Google."))
        }
        val code = normalizeSeed(roomCode)
        if (!VALID_SEED_REGEX.matches(code)) {
            return Result.failure(IllegalArgumentException("Некорректный Сид комнаты."))
        }

        // Deduplicate unchanged milestone fields to minimize Firestore Spark writes
        val current = lastObservedRoom
        val filtered = if (current != null && current.roomCode == code) {
            fields.filter { (key, newVal) -> hasFieldChanged(current, key, newVal) }
        } else {
            fields
        }
        if (filtered.isEmpty()) {
            return Result.success(Unit)
        }

        val payload = filtered.toMutableMap().apply {
            this["updatedAt"] = FieldValue.serverTimestamp()
        }
        val path = "$ROOMS_COLLECTION/$code"
        return try {
            db.collection(ROOMS_COLLECTION).document(code).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                try {
                    handleFirestoreError(e, OperationType.UPDATE, path)
                } catch (wrapped: Exception) {
                    wrapped
                }
            )
        }
    }

    override suspend fun sendWhisper(
        roomCode: String,
        role: PlayerRole,
        senderName: String,
        text: String,
        symbolTag: String,
        memberUids: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Требуется авторизация Google."))
        val code = normalizeSeed(roomCode)
        if (!VALID_SEED_REGEX.matches(code)) {
            return Result.failure(IllegalArgumentException("Некорректный Сид комнаты."))
        }

        val trimmedText = text.trim().take(240)
        val cleanSymbol = symbolTag.trim().take(40)
        if (trimmedText.isEmpty() && cleanSymbol.isEmpty()) {
            return Result.failure(IllegalArgumentException("Сообщение не может быть пустым."))
        }

        val whisperId = UUID.randomUUID().toString().replace("-", "").take(16)
        val effectiveMembers = (memberUids.ifEmpty { lastObservedRoom?.memberUids ?: listOf(uid) }).distinct().take(2)
        val path = "$ROOMS_COLLECTION/$code/$WHISPERS_COLLECTION/$whisperId"

        val payload = hashMapOf<String, Any>(
            "senderUid" to uid,
            "senderRole" to role.name,
            "senderName" to senderName.ifBlank { role.displayName }.take(60),
            "text" to trimmedText,
            "symbolTag" to cleanSymbol,
            "memberUids" to effectiveMembers,
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            db.collection(ROOMS_COLLECTION).document(code)
                .collection(WHISPERS_COLLECTION).document(whisperId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                try {
                    handleFirestoreError(e, OperationType.CREATE, path)
                } catch (wrapped: Exception) {
                    wrapped
                }
            )
        }
    }

    override fun disconnect() {
        lastObservedRoom = null
    }

    private fun normalizeSeed(raw: String): String =
        raw.trim().uppercase().filter { it.isLetterOrDigit() }.take(6)

    private fun hasFieldChanged(room: GameRoom, key: String, value: Any): Boolean = when (key) {
        "status" -> room.status != value
        "currentLevel" -> room.currentLevel != (value as? Number)?.toLong()
        "pencilPickedUp" -> room.pencilPickedUp != value
        "guestbookRubbed" -> room.guestbookRubbed != value
        "tuningForkPickedUp" -> room.tuningForkPickedUp != value
        "deskGhostTuned" -> room.deskGhostTuned != value
        "ghostAudioPlayed" -> room.ghostAudioPlayed != value
        "phoneSolved" -> room.phoneSolved != value
        "newspaperPickedUp" -> room.newspaperPickedUp != value
        "memoryCandlePickedUp" -> room.memoryCandlePickedUp != value
        "inspectorAtMirror" -> room.inspectorAtMirror != value
        "mediumAtMirror" -> room.mediumAtMirror != value
        "newspaperHeldToMirror" -> room.newspaperHeldToMirror != value
        "mirrorFrostCleared" -> room.mirrorFrostCleared != value
        "mirrorShardPickedUp" -> room.mirrorShardPickedUp != value
        "mirrorSynced" -> room.mirrorSynced != value
        "trunkUnlocked" -> room.trunkUnlocked != value
        "brassKeyPickedUp" -> room.brassKeyPickedUp != value
        "handkerchiefPickedUp" -> room.handkerchiefPickedUp != value
        "frontDoorInspected" -> room.frontDoorInspected != value
        "clockUnlocked" -> room.clockUnlocked != value
        "clockGearsAligned" -> room.clockGearsAligned != value
        "doorGhostTriggered" -> room.doorGhostTriggered != value
        "fireplaceGlyphsRevealed" -> room.fireplaceGlyphsRevealed != value
        "clockWeightLeft" -> room.clockWeightLeft != (value as? Number)?.toLong()
        "clockWeightCenter" -> room.clockWeightCenter != (value as? Number)?.toLong()
        "clockWeightRight" -> room.clockWeightRight != (value as? Number)?.toLong()
        "paintingShifted" -> room.paintingShifted != value
        "studyKeyPickedUp" -> room.studyKeyPickedUp != value
        "deductionOpen" -> room.deductionOpen != value
        "inspectorSuspectPick" -> room.inspectorSuspectPick != value
        "mediumSuspectPick" -> room.mediumSuspectPick != value
        "inspectorItemPick" -> room.inspectorItemPick != value
        "mediumItemPick" -> room.mediumItemPick != value
        "inspectorConfirmed" -> room.inspectorConfirmed != value
        "mediumConfirmed" -> room.mediumConfirmed != value
        "deductionSolved" -> room.deductionSolved != value
        "studyDoorOpened" -> room.studyDoorOpened != value
        "glyphNote1" -> room.glyphNote1 != value
        "glyphNote2" -> room.glyphNote2 != value
        "glyphNote3" -> room.glyphNote3 != value
        "glyphNote4" -> room.glyphNote4 != value
        else -> true
    }

    private fun DocumentSnapshot.toGameRoom(): GameRoom {
        val dto = toObject(FirestoreRoomDoc::class.java)
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()

        if (dto == null) {
            return GameRoom(id = id, roomCode = id, createdAt = createdTs, updatedAt = updatedTs)
        }
        return GameRoom(
            id = id,
            roomCode = dto.roomCode.ifBlank { id },
            hostUid = dto.hostUid,
            status = dto.status,
            currentLevel = dto.currentLevel,
            inspectorUid = dto.inspectorUid,
            mediumUid = dto.mediumUid,
            inspectorName = dto.inspectorName,
            mediumName = dto.mediumName,
            memberUids = dto.memberUids,
            pencilPickedUp = dto.pencilPickedUp,
            guestbookRubbed = dto.guestbookRubbed,
            tuningForkPickedUp = dto.tuningForkPickedUp,
            deskGhostTuned = dto.deskGhostTuned,
            ghostAudioPlayed = dto.ghostAudioPlayed,
            phoneSolved = dto.phoneSolved,
            newspaperPickedUp = dto.newspaperPickedUp,
            memoryCandlePickedUp = dto.memoryCandlePickedUp,
            inspectorAtMirror = dto.inspectorAtMirror,
            mediumAtMirror = dto.mediumAtMirror,
            newspaperHeldToMirror = dto.newspaperHeldToMirror,
            mirrorFrostCleared = dto.mirrorFrostCleared,
            mirrorShardPickedUp = dto.mirrorShardPickedUp,
            mirrorSynced = dto.mirrorSynced,
            trunkUnlocked = dto.trunkUnlocked,
            brassKeyPickedUp = dto.brassKeyPickedUp,
            handkerchiefPickedUp = dto.handkerchiefPickedUp,
            frontDoorInspected = dto.frontDoorInspected,
            clockUnlocked = dto.clockUnlocked,
            clockGearsAligned = dto.clockGearsAligned,
            doorGhostTriggered = dto.doorGhostTriggered,
            fireplaceGlyphsRevealed = dto.fireplaceGlyphsRevealed,
            clockWeightLeft = dto.clockWeightLeft,
            clockWeightCenter = dto.clockWeightCenter,
            clockWeightRight = dto.clockWeightRight,
            paintingShifted = dto.paintingShifted,
            studyKeyPickedUp = dto.studyKeyPickedUp,
            deductionOpen = dto.deductionOpen,
            inspectorSuspectPick = dto.inspectorSuspectPick,
            mediumSuspectPick = dto.mediumSuspectPick,
            inspectorItemPick = dto.inspectorItemPick,
            mediumItemPick = dto.mediumItemPick,
            inspectorConfirmed = dto.inspectorConfirmed,
            mediumConfirmed = dto.mediumConfirmed,
            deductionSolved = dto.deductionSolved,
            studyDoorOpened = dto.studyDoorOpened,
            glyphNote1 = dto.glyphNote1,
            glyphNote2 = dto.glyphNote2,
            glyphNote3 = dto.glyphNote3,
            glyphNote4 = dto.glyphNote4,
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    private fun DocumentSnapshot.toWhisperMessage(): WhisperMessage {
        val dto = toObject(FirestoreWhisperDoc::class.java)
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: System.currentTimeMillis()
        if (dto == null) {
            return WhisperMessage(id = id, createdAt = createdTs)
        }
        return WhisperMessage(
            id = id,
            senderUid = dto.senderUid,
            senderRole = dto.senderRole,
            senderName = dto.senderName,
            text = dto.text,
            symbolTag = dto.symbolTag,
            memberUids = dto.memberUids,
            createdAt = createdTs
        )
    }
}
