package com.example

import com.example.audio.EchoSoundEngine
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.GameSessionRepository
import com.example.data.HotspotId
import com.example.data.InventoryItem
import com.example.data.JoinedRoomInfo
import com.example.data.LanDirectGameSessionRepository
import com.example.data.Level1Constants
import com.example.data.Level1HintEngine
import com.example.data.PlayerRole
import com.example.data.RoomCodeCodec
import com.example.data.SoloLocalGameSessionRepository
import com.example.data.TrunkSymbol
import com.example.data.WhisperMessage
import com.example.data.WhisperSymbol
import com.example.data.applyPatchToRoom
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

/**
 * End-to-end two-character playthrough & direct code-connection verification for Glassbound Level 1 («Фойе»).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Level1PlaythroughTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        EchoSoundEngine.soundEnabled = false
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        EchoSoundEngine.soundEnabled = true
    }

    @Test
    fun `room code codec round-trips all private Wi-Fi IP ranges and rejects typos`() {
        val sampleIps = listOf(
            "192.168.1.42" to RoomCodeCodec.DEFAULT_PORT,
            "192.168.43.1" to RoomCodeCodec.DEFAULT_PORT,
            "10.0.2.15" to RoomCodeCodec.DEFAULT_PORT,
            "172.20.10.3" to RoomCodeCodec.DEFAULT_PORT,
            "127.0.0.1" to 48123
        )
        for ((ip, port) in sampleIps) {
            val code = RoomCodeCodec.encode(ip, port)
            assertEquals("Code for $ip must be 6 chars", 6, code.length)
            val decoded = RoomCodeCodec.decode(code)
            assertNotNull("Code $code for $ip must decode", decoded)
            assertEquals(ip, decoded!!.host)
            assertEquals(port, decoded.port)
        }
        assertNull(RoomCodeCodec.decode("BAD"))
        assertNull(RoomCodeCodec.decode("000000")) // invalid chars 0/O
    }

    @Test
    fun `real TCP socket two-player connection by 6-char code syncs state and whispers`() = runBlocking {
        val hostRepo = LanDirectGameSessionRepository(bindPort = 0, forceLoopback = true)
        val guestRepo = LanDirectGameSessionRepository(bindPort = 0, forceLoopback = true)
        try {
            val created = hostRepo.createRoom(PlayerRole.INSPECTOR).getOrThrow()
            assertEquals(6, created.roomCode.length)
            assertEquals(PlayerRole.INSPECTOR, created.assignedRole)

            val joined = guestRepo.joinRoom(created.roomCode).getOrThrow()
            assertEquals(created.roomCode, joined.roomCode)
            assertEquals(PlayerRole.MEDIUM, joined.assignedRole)

            // Wait briefly for initial STATE frame delivery
            val hostRoomFlow = hostRepo.observeRoom(created.roomCode) as StateFlow<GameRoom?>
            val guestRoomFlow = guestRepo.observeRoom(created.roomCode) as StateFlow<GameRoom?>
            val hostWhispersFlow = hostRepo.observeWhispers(created.roomCode, "") as StateFlow<List<WhisperMessage>>

            waitUntil {
                hostRoomFlow.value?.status == "ACTIVE" &&
                    guestRoomFlow.value?.status == "ACTIVE"
            }

            // Host updates room -> Guest receives live update over TCP socket
            hostRepo.updateRoomFields(created.roomCode, mapOf("clockUnlocked" to true, "doorGhostTriggered" to true))
            waitUntil {
                guestRoomFlow.value?.clockUnlocked == true
            }

            // Guest sends patch + Mirror Whisper -> Host receives live updates over TCP socket
            guestRepo.updateRoomFields(created.roomCode, mapOf("fireplaceGlyphsRevealed" to true))
            guestRepo.sendWhisper(
                roomCode = created.roomCode,
                role = PlayerRole.MEDIUM,
                senderName = PlayerRole.MEDIUM.displayName,
                text = "Глифы высоты над камином проявились!",
                symbolTag = WhisperSymbol.FIREPLACE.code,
                memberUids = emptyList()
            )
            waitUntil {
                hostRoomFlow.value?.fireplaceGlyphsRevealed == true &&
                    hostWhispersFlow.value.size == 1
            }

            val hostRoom = hostRoomFlow.value!!
            assertEquals(PlayerRole.INSPECTOR.displayName, hostRoom.inspectorName)
            assertEquals(PlayerRole.MEDIUM.displayName, hostRoom.mediumName)
            assertTrue(hostRoom.fireplaceGlyphsRevealed)
        } finally {
            guestRepo.disconnect()
            hostRepo.disconnect()
        }
    }

    @Test
    fun `two-player co-op full playthrough from Glassbound menu to completed level`() = runTest(testDispatcher) {
        val sharedBackend = InMemoryCoopBackend()
        val inspectorRepo = FakePeerCoopRepository(uid = "uid_inspector", backend = sharedBackend)
        val mediumRepo = FakePeerCoopRepository(uid = "uid_medium", backend = sharedBackend)

        val inspectorVm = GameViewModel(inspectorRepo, SoloLocalGameSessionRepository())
        val mediumVm = GameViewModel(mediumRepo, SoloLocalGameSessionRepository())

        // 1. Glassbound Menu -> Character Select (Игрок 1 / Игрок 2, fixed names) -> Create & Join Code -> Waiting Room
        inspectorVm.openCharacterSelect()
        assertEquals(AppScreen.CHARACTER_SELECT, inspectorVm.uiState.value.screen)
        inspectorVm.selectLobbyRole(PlayerRole.INSPECTOR)
        inspectorVm.openOnlineLobby()
        assertEquals(AppScreen.ONLINE_LOBBY, inspectorVm.uiState.value.screen)

        inspectorVm.createOnlineRoom(PlayerRole.INSPECTOR)
        advanceUntilIdle()

        val roomCode = inspectorVm.uiState.value.roomCode
        assertEquals(6, roomCode.length)
        assertEquals(AppScreen.WAITING_ROOM, inspectorVm.uiState.value.screen)
        assertEquals(PlayerRole.INSPECTOR, inspectorVm.uiState.value.activeRole)
        assertEquals("WAITING", inspectorVm.uiState.value.room?.status)

        mediumVm.openCharacterSelect()
        mediumVm.selectLobbyRole(PlayerRole.MEDIUM)
        mediumVm.openOnlineLobby()
        mediumVm.joinOnlineRoom(roomCode)
        advanceUntilIdle()

        assertEquals(AppScreen.WAITING_ROOM, mediumVm.uiState.value.screen)
        assertEquals(PlayerRole.MEDIUM, mediumVm.uiState.value.activeRole)
        assertEquals(roomCode, mediumVm.uiState.value.roomCode)
        assertEquals("ACTIVE", inspectorVm.uiState.value.room?.status)
        assertEquals(PlayerRole.INSPECTOR.displayName, mediumVm.uiState.value.room?.inspectorName)
        assertEquals(PlayerRole.MEDIUM.displayName, inspectorVm.uiState.value.room?.mediumName)
        assertEquals(2, inspectorVm.uiState.value.room?.memberUids?.size)

        inspectorVm.proceedFromWaitingRoom()
        mediumVm.proceedFromWaitingRoom()
        assertEquals(AppScreen.PROLOGUE, inspectorVm.uiState.value.screen)
        assertEquals(AppScreen.PROLOGUE, mediumVm.uiState.value.screen)

        inspectorVm.finishPrologue()
        mediumVm.finishPrologue()
        assertEquals(AppScreen.FOYER_GAME, inspectorVm.uiState.value.screen)
        assertEquals(AppScreen.FOYER_GAME, mediumVm.uiState.value.screen)

        // 2. Anti-bypass check: Deduction Board blocked before Study Key
        inspectorVm.openDeductionBoard()
        advanceUntilIdle()
        inspectorVm.pickDeductionSuspect(Level1Constants.CORRECT_SUSPECT_ID)
        inspectorVm.pickDeductionItem(Level1Constants.CORRECT_ITEM_ID)
        advanceUntilIdle()
        inspectorVm.confirmDeduction()
        advanceUntilIdle()
        assertFalse(inspectorVm.uiState.value.room!!.deductionSolved)
        inspectorVm.closeDeductionBoard()
        advanceUntilIdle()

        // 3. PUZZLE 1
        inspectorVm.openHotspot(HotspotId.PENCIL)
        inspectorVm.openHotspot(HotspotId.GUESTBOOK)
        inspectorVm.completeGuestbookRubbing()
        mediumVm.openHotspot(HotspotId.DESK_GHOST)
        mediumVm.triggerDeskGhostEcho()
        advanceUntilIdle()

        inspectorVm.openHotspot(HotspotId.ROTARY_PHONE)
        assertFalse(inspectorVm.submitPhoneDial(listOf(1, 2, 3, 4)))
        assertTrue(inspectorVm.submitPhoneDial(listOf(4, 7, 2, 9)))
        advanceUntilIdle()
        assertTrue(mediumVm.uiState.value.room!!.phoneSolved)
        inspectorVm.closePopup()

        // 4. PUZZLE 2
        inspectorVm.openHotspot(HotspotId.NEWSPAPER)
        inspectorVm.pickupNewspaper()
        advanceUntilIdle()
        inspectorVm.closePopup()

        inspectorVm.inspectInventoryItem(InventoryItem.NEWSPAPER)
        assertEquals(InventoryItem.NEWSPAPER, inspectorVm.uiState.value.inspectedItem)
        inspectorVm.inspectInventoryItem(null)

        inspectorVm.openHotspot(HotspotId.MIRROR)
        inspectorVm.setMirrorPresence(true)
        mediumVm.openHotspot(HotspotId.MIRROR)
        mediumVm.setMirrorPresence(true)
        advanceUntilIdle()
        assertTrue(inspectorVm.uiState.value.room!!.mirrorSynced)

        inspectorVm.holdNewspaperToMirror()
        advanceUntilIdle()
        assertTrue(mediumVm.uiState.value.room!!.newspaperHeldToMirror)

        mediumVm.sendWhisper("Ворон, Луна, Часы, Ключ", WhisperSymbol.RAVEN.code)
        advanceUntilIdle()
        assertEquals(1, inspectorVm.uiState.value.unreadWhisperCount)

        inspectorVm.openHotspot(HotspotId.TRUNK)
        cycleReelTo(inspectorVm, 0, TrunkSymbol.RAVEN)
        cycleReelTo(inspectorVm, 1, TrunkSymbol.MOON)
        cycleReelTo(inspectorVm, 2, TrunkSymbol.HOURGLASS)
        cycleReelTo(inspectorVm, 3, TrunkSymbol.KEY)
        assertTrue(inspectorVm.attemptTrunkUnlock(inspectorVm.uiState.value.trunkReels))
        inspectorVm.pickupBrassKey()
        inspectorVm.pickupHandkerchief()
        advanceUntilIdle()
        inspectorVm.closePopup()

        // 5. PUZZLE 3
        inspectorVm.openHotspot(HotspotId.GRANDFATHER_CLOCK)
        inspectorVm.unlockClockWithBrassKey()
        advanceUntilIdle()
        mediumVm.openHotspot(HotspotId.DOOR_GHOST)
        mediumVm.interactWithDoorGhost()
        advanceUntilIdle()
        inspectorVm.adjustClockWeights(2, 4, 1)
        advanceUntilIdle()
        assertTrue(mediumVm.uiState.value.room!!.paintingShifted)

        inspectorVm.openHotspot(HotspotId.PAINTING)
        inspectorVm.pickupStudyKey()
        advanceUntilIdle()

        // 6. Joint Deduction Board Agreement
        inspectorVm.openDeductionBoard()
        advanceUntilIdle()
        inspectorVm.pickDeductionSuspect(Level1Constants.CORRECT_SUSPECT_ID)
        inspectorVm.pickDeductionItem(Level1Constants.CORRECT_ITEM_ID)
        mediumVm.pickDeductionSuspect(Level1Constants.CORRECT_SUSPECT_ID)
        mediumVm.pickDeductionItem(Level1Constants.CORRECT_ITEM_ID)
        advanceUntilIdle()

        inspectorVm.confirmDeduction()
        advanceUntilIdle()
        mediumVm.confirmDeduction()
        advanceUntilIdle()

        assertEquals("COMPLETED", inspectorVm.uiState.value.room?.status)
        assertEquals("COMPLETED", mediumVm.uiState.value.room?.status)
        assertTrue(inspectorVm.uiState.value.room?.studyDoorOpened == true)

        inspectorVm.returnToTitle()
        mediumVm.returnToTitle()
    }

    @Test
    fun `solo test mode full playthrough switching both characters`() = runTest(testDispatcher) {
        val soloRepo = SoloLocalGameSessionRepository()
        val vm = GameViewModel(
            coopRepository = FakePeerCoopRepository("unused", InMemoryCoopBackend()),
            soloRepository = soloRepo
        )

        vm.startSoloTestSession(startWithPrologue = false)
        advanceUntilIdle()
        assertEquals(GameMode.SOLO_TEST, vm.uiState.value.gameMode)

        vm.openHotspot(HotspotId.PENCIL)
        vm.completeGuestbookRubbing()
        vm.switchSoloRole()
        vm.triggerDeskGhostEcho()
        advanceUntilIdle()
        vm.switchSoloRole()
        assertTrue(vm.submitPhoneDial(Level1Constants.PHONE_SOLUTION))
        vm.pickupNewspaper()
        vm.triggerSoloMirrorSync()
        advanceUntilIdle()
        vm.holdNewspaperToMirror()
        advanceUntilIdle()
        assertTrue(vm.attemptTrunkUnlock(Level1Constants.TRUNK_SOLUTION))
        vm.pickupBrassKey()
        vm.pickupHandkerchief()
        vm.unlockClockWithBrassKey()
        advanceUntilIdle()
        vm.switchSoloRole()
        vm.interactWithDoorGhost()
        advanceUntilIdle()
        vm.switchSoloRole()
        vm.adjustClockWeights(2, 4, 1)
        vm.pickupStudyKey()
        advanceUntilIdle()

        vm.openDeductionBoard()
        vm.pickDeductionSuspect(Level1Constants.CORRECT_SUSPECT_ID)
        vm.pickDeductionItem(Level1Constants.CORRECT_ITEM_ID)
        advanceUntilIdle()
        vm.confirmDeduction()
        advanceUntilIdle()

        assertEquals("COMPLETED", vm.uiState.value.room?.status)
        vm.returnToTitle()
    }

    @Test
    fun `rewarded ad hint unlocks strictly after full ad completion and advances with puzzles`() = runTest(testDispatcher) {
        val soloRepo = SoloLocalGameSessionRepository()
        val vm = GameViewModel(
            coopRepository = FakePeerCoopRepository("unused", InMemoryCoopBackend()),
            soloRepository = soloRepo
        )

        vm.startSoloTestSession(startWithPrologue = false)
        advanceUntilIdle()

        val initialRoom = vm.uiState.value.room!!
        val stage1 = Level1HintEngine.resolveStage(initialRoom, PlayerRole.INSPECTOR)
        assertEquals("INSP_PENCIL", stage1.id)
        val tier1Key = Level1HintEngine.hintKey(stage1.id, 1)

        // Open hint modal -> start ad -> cancel early => hint must remain locked
        vm.openHintModal()
        assertTrue(vm.uiState.value.hintModalOpen)
        vm.startRewardedAdForHint(tier1Key)
        assertEquals(tier1Key, vm.uiState.value.pendingRewardedAdHintKey)
        vm.cancelRewardedAdWithoutReward()
        assertNull(vm.uiState.value.pendingRewardedAdHintKey)
        assertFalse(tier1Key in vm.uiState.value.unlockedHintKeys)

        // Watch ad fully -> hint unlocks
        vm.startRewardedAdForHint(tier1Key)
        vm.completeRewardedAdAndUnlockHint()
        assertNull(vm.uiState.value.pendingRewardedAdHintKey)
        assertTrue(tier1Key in vm.uiState.value.unlockedHintKeys)

        // Advancing puzzle advances contextual hint stage for Inspector & Medium
        vm.openHotspot(HotspotId.PENCIL)
        advanceUntilIdle()
        val stage2 = Level1HintEngine.resolveStage(vm.uiState.value.room!!, PlayerRole.INSPECTOR)
        assertEquals("INSP_GUESTBOOK", stage2.id)
        val medStage = Level1HintEngine.resolveStage(vm.uiState.value.room!!, PlayerRole.MEDIUM)
        assertEquals("MED_DESK_GHOST", medStage.id)

        vm.returnToTitle()
    }

    @Test
    fun `pickup preview requires confirmation before adding item to pocket`() = runTest(testDispatcher) {
        val soloRepo = SoloLocalGameSessionRepository()
        val vm = GameViewModel(
            coopRepository = FakePeerCoopRepository("unused", InMemoryCoopBackend()),
            soloRepository = soloRepo
        )

        vm.startSoloTestSession(startWithPrologue = false)
        advanceUntilIdle()

        // Request pickup opens close-up preview without picking up yet
        vm.requestItemPickup(InventoryItem.PENCIL)
        assertEquals(InventoryItem.PENCIL, vm.uiState.value.pendingPickupItem)
        assertFalse(vm.uiState.value.room!!.pencilPickedUp)

        // Dismiss leaves item in scene
        vm.dismissPendingPickup()
        assertNull(vm.uiState.value.pendingPickupItem)
        assertFalse(vm.uiState.value.room!!.pencilPickedUp)

        // Confirm adds item into the pocket
        vm.requestItemPickup(InventoryItem.PENCIL)
        vm.confirmPendingPickup()
        advanceUntilIdle()
        assertNull(vm.uiState.value.pendingPickupItem)
        assertTrue(vm.uiState.value.room!!.pencilPickedUp)
        assertTrue(InventoryItem.PENCIL in vm.uiState.value.room!!.inspectorInventory())

        // Pocket toggle & item equipping
        vm.togglePocket()
        assertTrue(vm.uiState.value.pocketOpen)
        vm.selectInventoryItem(InventoryItem.PENCIL)
        assertEquals(InventoryItem.PENCIL, vm.uiState.value.selectedItem)
        vm.closePocket()
        assertFalse(vm.uiState.value.pocketOpen)

        vm.returnToTitle()
    }

    @Test
    fun `pickup preview requires confirmation before adding item to pocket`() = runTest(testDispatcher) {
        val soloRepo = SoloLocalGameSessionRepository()
        val vm = GameViewModel(
            coopRepository = FakePeerCoopRepository("unused", InMemoryCoopBackend()),
            soloRepository = soloRepo
        )

        vm.startSoloTestSession(startWithPrologue = false)
        advanceUntilIdle()

        // Request pickup opens close-up preview without picking up yet
        vm.requestItemPickup(InventoryItem.PENCIL)
        assertEquals(InventoryItem.PENCIL, vm.uiState.value.pendingPickupItem)
        assertFalse(vm.uiState.value.room!!.pencilPickedUp)

        // Dismiss leaves item in scene
        vm.dismissPendingPickup()
        assertNull(vm.uiState.value.pendingPickupItem)
        assertFalse(vm.uiState.value.room!!.pencilPickedUp)

        // Confirm adds item into the pocket
        vm.requestItemPickup(InventoryItem.PENCIL)
        vm.confirmPendingPickup()
        advanceUntilIdle()
        assertNull(vm.uiState.value.pendingPickupItem)
        assertTrue(vm.uiState.value.room!!.pencilPickedUp)
        assertTrue(InventoryItem.PENCIL in vm.uiState.value.room!!.inspectorInventory())

        // Pocket toggle & item equipping
        vm.togglePocket()
        assertTrue(vm.uiState.value.pocketOpen)
        vm.selectInventoryItem(InventoryItem.PENCIL)
        assertEquals(InventoryItem.PENCIL, vm.uiState.value.selectedItem)
        vm.closePocket()
        assertFalse(vm.uiState.value.pocketOpen)

        vm.returnToTitle()
    }

    private fun TestScope.cycleReelTo(vm: GameViewModel, index: Int, target: TrunkSymbol) {
        var safety = 0
        while (vm.uiState.value.trunkReels[index] != target && safety < 10) {
            vm.cycleTrunkReel(index)
            safety++
        }
        assertEquals(target, vm.uiState.value.trunkReels[index])
    }

    private fun waitUntil(timeoutMs: Long = 3000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            Thread.sleep(25)
        }
        assertTrue("Condition did not become true within ${timeoutMs}ms", predicate())
    }
}

private class InMemoryCoopBackend {
    val rooms = mutableMapOf<String, MutableStateFlow<GameRoom?>>()
    val whispers = mutableMapOf<String, MutableStateFlow<List<WhisperMessage>>>()

    fun createRoom(uid: String, role: PlayerRole): JoinedRoomInfo {
        val code = "BW1924"
        val room = GameRoom(
            id = code,
            roomCode = code,
            hostUid = uid,
            status = "WAITING",
            currentLevel = 1L,
            inspectorUid = if (role == PlayerRole.INSPECTOR) uid else "",
            mediumUid = if (role == PlayerRole.MEDIUM) uid else "",
            inspectorName = if (role == PlayerRole.INSPECTOR) PlayerRole.INSPECTOR.displayName else "",
            mediumName = if (role == PlayerRole.MEDIUM) PlayerRole.MEDIUM.displayName else "",
            memberUids = listOf(uid)
        )
        rooms[code] = MutableStateFlow(room)
        whispers[code] = MutableStateFlow(emptyList())
        return JoinedRoomInfo(code, role)
    }

    fun joinRoom(uid: String, code: String): JoinedRoomInfo {
        val flow = rooms[code] ?: error("Room $code not found")
        val current = flow.value ?: error("Room $code missing")
        val assigned = if (current.inspectorUid.isBlank()) PlayerRole.INSPECTOR else PlayerRole.MEDIUM
        val updated = if (assigned == PlayerRole.INSPECTOR) {
            current.copy(
                inspectorUid = uid,
                inspectorName = PlayerRole.INSPECTOR.displayName,
                memberUids = current.memberUids + uid,
                status = "ACTIVE"
            )
        } else {
            current.copy(
                mediumUid = uid,
                mediumName = PlayerRole.MEDIUM.displayName,
                memberUids = current.memberUids + uid,
                status = "ACTIVE"
            )
        }
        flow.value = updated
        return JoinedRoomInfo(code, assigned)
    }

    fun updateRoom(code: String, fields: Map<String, Any>) {
        val flow = rooms[code] ?: return
        flow.update { current ->
            val base = current ?: return@update null
            applyPatchToRoom(base, fields)
        }
    }

    fun sendWhisper(
        uid: String,
        roomCode: String,
        role: PlayerRole,
        senderName: String,
        text: String,
        symbolTag: String,
        memberUids: List<String>
    ) {
        val flow = whispers[roomCode] ?: return
        val msg = WhisperMessage(
            id = UUID.randomUUID().toString().take(8),
            senderUid = uid,
            senderRole = role.name,
            senderName = senderName.ifBlank { role.displayName },
            text = text,
            symbolTag = symbolTag,
            memberUids = memberUids
        )
        flow.update { it + msg }
    }
}

private class FakePeerCoopRepository(
    private val uid: String,
    private val backend: InMemoryCoopBackend
) : GameSessionRepository {
    override fun observeRoom(roomCode: String): Flow<GameRoom?> =
        backend.rooms.getOrPut(roomCode) { MutableStateFlow(null) }.asStateFlow()

    override fun observeWhispers(roomCode: String, currentUserId: String): Flow<List<WhisperMessage>> =
        backend.whispers.getOrPut(roomCode) { MutableStateFlow(emptyList()) }.asStateFlow()

    override suspend fun createRoom(role: PlayerRole): Result<JoinedRoomInfo> =
        Result.success(backend.createRoom(uid, role))

    override suspend fun joinRoom(roomCode: String): Result<JoinedRoomInfo> =
        Result.success(backend.joinRoom(uid, roomCode))

    override suspend fun updateRoomFields(roomCode: String, fields: Map<String, Any>): Result<Unit> {
        backend.updateRoom(roomCode, fields)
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
        backend.sendWhisper(uid, roomCode, role, senderName, text, symbolTag, memberUids)
        return Result.success(Unit)
    }
}
