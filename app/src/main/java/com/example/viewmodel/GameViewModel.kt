package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.EchoSoundEngine
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.GameSessionRepository
import com.example.data.HotspotId
import com.example.data.InventoryItem
import com.example.data.PlayerRole
import com.example.data.SoloLocalGameSessionRepository
import com.example.data.TrunkSymbol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    TITLE,
    CHARACTER_SELECT,
    ONLINE_LOBBY,
    WAITING_ROOM,
    PROLOGUE,
    FOYER_GAME
}

/**
 * Diegetic visual shimmer emitted on the Foyer scene when the partner resolves
 * a linked cross-world step (no noisy popup banners — pure Unsolved Case visual cue).
 */
enum class CrossWorldPulse {
    PHONE_SOLVED,
    MIRROR_SYNCED,
    MIRROR_FROST_CLEARED,
    CLOCK_UNLOCKED,
    CLOCK_GEARS_ALIGNED,
    PAINTING_SHIFTED
}

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val gameMode: GameMode = GameMode.SOLO_TEST,
    val selectedLobbyRole: PlayerRole = PlayerRole.INSPECTOR,
    val activeRole: PlayerRole = PlayerRole.INSPECTOR,
    val roomCode: String = "",
    val room: GameRoom? = null,
    val activePopup: HotspotId? = null,
    val selectedItem: InventoryItem? = null,
    val inspectedItem: InventoryItem? = null,
    val pendingPickupItem: InventoryItem? = null,
    val pocketOpen: Boolean = false,
    val trunkReels: List<TrunkSymbol> = listOf(
        TrunkSymbol.MOON,
        TrunkSymbol.MOON,
        TrunkSymbol.MOON,
        TrunkSymbol.MOON
    ),
    val pauseMenuOpen: Boolean = false,
    val hintModalOpen: Boolean = false,
    val pendingRewardedAdHintKey: String? = null,
    val unlockedHintKeys: Set<String> = emptySet(),
    val crossWorldPulse: CrossWorldPulse? = null,
    val echoSubtitle: String? = null,
    val echoPlaying: Boolean = false,
    val statusBanner: String? = null,
    val menuVideoAudioEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val loading: Boolean = false,
    val errorMessage: String? = null
)

class GameViewModel(
    private val coopRepository: GameSessionRepository,
    private val soloRepository: SoloLocalGameSessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var roomObserverJob: Job? = null
    private var bannerJob: Job? = null
    private var echoJob: Job? = null
    private var crossWorldPulseJob: Job? = null

    private fun currentRepo(): GameSessionRepository =
        if (_uiState.value.gameMode == GameMode.ONLINE_COOP) coopRepository else soloRepository

    fun openCharacterSelect() {
        _uiState.update {
            it.copy(
                screen = AppScreen.CHARACTER_SELECT,
                errorMessage = null
            )
        }
    }

    fun selectLobbyRole(role: PlayerRole) {
        _uiState.update { it.copy(selectedLobbyRole = role) }
    }

    fun toggleMenuVideoAudio() {
        _uiState.update { it.copy(menuVideoAudioEnabled = !it.menuVideoAudioEnabled) }
    }

    fun toggleSoundEffects() {
        _uiState.update { state ->
            val next = !state.soundEffectsEnabled
            EchoSoundEngine.soundEnabled = next
            state.copy(soundEffectsEnabled = next)
        }
    }

    fun openOnlineLobby() {
        _uiState.update {
            it.copy(
                screen = AppScreen.ONLINE_LOBBY,
                gameMode = GameMode.ONLINE_COOP,
                errorMessage = null
            )
        }
    }

    fun backToCharacterSelect() {
        stopObservers()
        coopRepository.disconnect()
        _uiState.update {
            it.copy(
                screen = AppScreen.CHARACTER_SELECT,
                room = null,
                roomCode = "",
                loading = false,
                errorMessage = null
            )
        }
    }

    fun onAuthSessionChanged() {
        if (_uiState.value.gameMode == GameMode.ONLINE_COOP) {
            stopObservers()
            coopRepository.disconnect()
            _uiState.update {
                it.copy(
                    room = null,
                    roomCode = "",
                    activePopup = null,
                    selectedItem = null,
                    inspectedItem = null,
                    pendingPickupItem = null,
                    pocketOpen = false,
                    crossWorldPulse = null,
                    errorMessage = null
                )
            }
        }
    }

    fun startSoloTestSession(startWithPrologue: Boolean = true) {
        stopObservers()
        coopRepository.disconnect()
        soloRepository.resetSoloSession()
        val prev = _uiState.value
        _uiState.value = GameUiState(
            screen = if (startWithPrologue) AppScreen.PROLOGUE else AppScreen.FOYER_GAME,
            gameMode = GameMode.SOLO_TEST,
            selectedLobbyRole = prev.selectedLobbyRole,
            activeRole = PlayerRole.INSPECTOR,
            roomCode = SoloLocalGameSessionRepository.SOLO_ROOM_CODE,
            menuVideoAudioEnabled = prev.menuVideoAudioEnabled,
            soundEffectsEnabled = prev.soundEffectsEnabled
        )
        attachSessionObservers(roomCode = SoloLocalGameSessionRepository.SOLO_ROOM_CODE)
    }

    fun createOnlineRoom(role: PlayerRole, preferredSeed: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            val result = coopRepository.createRoom(role, preferredSeed)
            result.onSuccess { info ->
                stopObservers()
                _uiState.update {
                    it.copy(
                        screen = AppScreen.WAITING_ROOM,
                        gameMode = GameMode.ONLINE_COOP,
                        selectedLobbyRole = info.assignedRole,
                        activeRole = info.assignedRole,
                        roomCode = info.roomCode,
                        loading = false,
                        errorMessage = null
                    )
                }
                attachSessionObservers(info.roomCode)
                showBanner("Дело создано • Сид: ${info.roomCode}")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось создать комнату."
                    )
                }
            }
        }
    }

    fun joinOnlineRoom(codeInput: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            val result = coopRepository.joinRoom(codeInput)
            result.onSuccess { info ->
                stopObservers()
                _uiState.update {
                    it.copy(
                        screen = AppScreen.WAITING_ROOM,
                        gameMode = GameMode.ONLINE_COOP,
                        selectedLobbyRole = info.assignedRole,
                        activeRole = info.assignedRole,
                        roomCode = info.roomCode,
                        loading = false,
                        errorMessage = null
                    )
                }
                attachSessionObservers(info.roomCode)
                showBanner("Подключено к Сиду ${info.roomCode} • Роль: ${info.assignedRole.displayName}")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось подключиться по Сиду."
                    )
                }
            }
        }
    }

    fun proceedFromWaitingRoom() {
        _uiState.update { it.copy(screen = AppScreen.PROLOGUE) }
    }

    fun finishPrologue() {
        _uiState.update { it.copy(screen = AppScreen.FOYER_GAME) }
    }

    fun returnToTitle() {
        stopObservers()
        coopRepository.disconnect()
        val prev = _uiState.value
        _uiState.value = GameUiState(
            screen = AppScreen.TITLE,
            selectedLobbyRole = prev.selectedLobbyRole,
            menuVideoAudioEnabled = prev.menuVideoAudioEnabled,
            soundEffectsEnabled = prev.soundEffectsEnabled
        )
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun stopObservers() {
        roomObserverJob?.cancel()
        crossWorldPulseJob?.cancel()
        roomObserverJob = null
        crossWorldPulseJob = null
    }

    private fun attachSessionObservers(roomCode: String) {
        val repo = currentRepo()
        roomObserverJob = viewModelScope.launch {
            repo.observeRoom(roomCode)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing room", error)
                    _uiState.update {
                        it.copy(errorMessage = error.localizedMessage ?: "Ошибка синхронизации комнаты")
                    }
                }
                .collect { room ->
                    val prevRoom = _uiState.value.room
                    _uiState.update { it.copy(room = room) }
                    if (room != null && prevRoom != null) {
                        handleCrossPlayerEvents(prevRoom, room)
                    }
                }
        }
    }

    private fun emitCrossWorldPulse(pulse: CrossWorldPulse) {
        crossWorldPulseJob?.cancel()
        crossWorldPulseJob = viewModelScope.launch {
            _uiState.update { it.copy(crossWorldPulse = pulse) }
            delay(2500)
            _uiState.update { state ->
                if (state.crossWorldPulse == pulse) state.copy(crossWorldPulse = null) else state
            }
        }
    }

    private fun handleCrossPlayerEvents(prev: GameRoom, next: GameRoom) {
        val role = _uiState.value.activeRole
        if (!prev.phoneSolved && next.phoneSolved && role == PlayerRole.MEDIUM) {
            emitCrossWorldPulse(CrossWorldPulse.PHONE_SOLVED)
            viewModelScope.launch { EchoSoundEngine.playClockChime() }
        }
        if (!prev.newspaperHeldToMirror && next.newspaperHeldToMirror && role == PlayerRole.MEDIUM) {
            emitCrossWorldPulse(CrossWorldPulse.MIRROR_SYNCED)
            viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
        }
        if (!prev.mirrorFrostCleared && next.mirrorFrostCleared && role == PlayerRole.INSPECTOR) {
            emitCrossWorldPulse(CrossWorldPulse.MIRROR_FROST_CLEARED)
            viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
        }
        if (!prev.clockUnlocked && next.clockUnlocked && role == PlayerRole.MEDIUM) {
            emitCrossWorldPulse(CrossWorldPulse.CLOCK_UNLOCKED)
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
        }
        if (!prev.clockGearsAligned && next.clockGearsAligned && role == PlayerRole.INSPECTOR) {
            emitCrossWorldPulse(CrossWorldPulse.CLOCK_GEARS_ALIGNED)
            viewModelScope.launch { EchoSoundEngine.playClockChime() }
        }
        if (!prev.paintingShifted && next.paintingShifted) {
            emitCrossWorldPulse(CrossWorldPulse.PAINTING_SHIFTED)
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
        }
        if (!prev.studyDoorOpened && next.studyDoorOpened) {
            _uiState.update {
                it.copy(
                    activePopup = null,
                    pauseMenuOpen = false,
                    pocketOpen = false,
                    hintModalOpen = false,
                    selectedItem = null
                )
            }
            if (role == PlayerRole.MEDIUM) {
                viewModelScope.launch { EchoSoundEngine.playHeavyStudyDoorUnlock() }
            }
        }
    }

    // Solo Test helper: instantly toggle between Inspector and Medium
    fun switchSoloRole() {
        if (_uiState.value.gameMode != GameMode.SOLO_TEST) return
        val nextRole = if (_uiState.value.activeRole == PlayerRole.INSPECTOR) {
            PlayerRole.MEDIUM
        } else {
            PlayerRole.INSPECTOR
        }
        _uiState.update {
            it.copy(
                activeRole = nextRole,
                activePopup = null,
                selectedItem = null,
                inspectedItem = null,
                pendingPickupItem = null,
                pocketOpen = false,
                pauseMenuOpen = false,
                hintModalOpen = false,
                crossWorldPulse = null
            )
        }
    }

    fun selectInventoryItem(item: InventoryItem) {
        _uiState.update {
            val toggled = if (it.selectedItem == item) null else item
            it.copy(selectedItem = toggled)
        }
    }

    fun inspectInventoryItem(item: InventoryItem?) {
        _uiState.update { it.copy(inspectedItem = item, pocketOpen = false) }
    }

    fun togglePocket() {
        _uiState.update {
            it.copy(
                pocketOpen = !it.pocketOpen,
                pauseMenuOpen = false,
                hintModalOpen = false
            )
        }
    }

    fun closePocket() {
        _uiState.update { it.copy(pocketOpen = false) }
    }

    fun requestItemPickup(item: InventoryItem) {
        viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
        _uiState.update {
            it.copy(
                pendingPickupItem = item,
                pocketOpen = false,
                pauseMenuOpen = false
            )
        }
    }

    fun dismissPendingPickup() {
        _uiState.update { it.copy(pendingPickupItem = null) }
    }

    fun confirmPendingPickup() {
        val item = _uiState.value.pendingPickupItem ?: return
        _uiState.update {
            it.copy(
                pendingPickupItem = null,
                activePopup = if (item == InventoryItem.NEWSPAPER && it.activePopup == HotspotId.NEWSPAPER) {
                    null
                } else {
                    it.activePopup
                }
            )
        }
        when (item) {
            InventoryItem.PENCIL -> pickupPencil()
            InventoryItem.NEWSPAPER -> pickupNewspaper()
            InventoryItem.BRASS_KEY -> pickupBrassKey()
            InventoryItem.HANDKERCHIEF -> pickupHandkerchief()
            InventoryItem.STUDY_KEY -> pickupStudyKey()
            InventoryItem.TUNING_FORK -> pickupTuningFork()
            InventoryItem.MEMORY_CANDLE -> pickupMemoryCandle()
            InventoryItem.MIRROR_SHARD -> pickupMirrorShard()
        }
    }

    fun pickupPencil() {
        val room = _uiState.value.room ?: return
        if (room.pencilPickedUp) return
        updateRoom(mapOf("pencilPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
    }

    fun pickupTuningFork() {
        val room = _uiState.value.room ?: return
        if (room.tuningForkPickedUp) return
        updateRoom(mapOf("tuningForkPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playTuningForkHarmonic(locked = false) }
    }

    fun pickupMemoryCandle() {
        val room = _uiState.value.room ?: return
        if (room.memoryCandlePickedUp) return
        updateRoom(mapOf("memoryCandlePickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playEmberSizzle(calibrated = false) }
    }

    fun pickupMirrorShard() {
        val room = _uiState.value.room ?: return
        if (room.mirrorShardPickedUp) return
        updateRoom(mapOf("mirrorShardPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
    }

    fun cycleTrunkReel(index: Int) {
        stepTrunkReel(index, 1)
    }

    fun stepTrunkReel(index: Int, delta: Int) {
        if (index !in 0..3) return
        _uiState.update { state ->
            val updated = state.trunkReels.toMutableList()
            val count = TrunkSymbol.entries.size
            val nextOrd = ((updated[index].ordinal + delta) % count + count) % count
            updated[index] = TrunkSymbol.entries[nextOrd]
            state.copy(trunkReels = updated)
        }
    }

    fun openHotspot(hotspotId: HotspotId) {
        val room = _uiState.value.room ?: return
        val role = _uiState.value.activeRole

        // Direct pickup shortcuts for unit tests; live UI routes via requestItemPickup()
        if (hotspotId == HotspotId.PENCIL && role == PlayerRole.INSPECTOR) {
            pickupPencil()
            return
        }
        if (hotspotId == HotspotId.TUNING_FORK && role == PlayerRole.MEDIUM) {
            pickupTuningFork()
            return
        }
        if (hotspotId == HotspotId.MEMORY_CANDLE && role == PlayerRole.MEDIUM) {
            pickupMemoryCandle()
            return
        }

        // Front door inspection logs discovery and opens popup
        if (hotspotId == HotspotId.FRONT_DOOR && role == PlayerRole.INSPECTOR && !room.frontDoorInspected) {
            updateRoom(mapOf("frontDoorInspected" to true))
        }

        _uiState.update { it.copy(activePopup = hotspotId, pauseMenuOpen = false, pocketOpen = false) }
    }

    fun closePopup() {
        _uiState.update { it.copy(activePopup = null) }
    }

    fun togglePauseMenu() {
        _uiState.update { it.copy(pauseMenuOpen = !it.pauseMenuOpen, pocketOpen = false) }
    }

    fun closePauseMenu() {
        _uiState.update { it.copy(pauseMenuOpen = false) }
    }

    fun openHintModal() {
        _uiState.update { it.copy(hintModalOpen = true, pauseMenuOpen = false, pocketOpen = false) }
    }

    fun closeHintModal() {
        _uiState.update { it.copy(hintModalOpen = false) }
    }

    fun startRewardedAdForHint(hintKey: String) {
        _uiState.update {
            it.copy(
                pendingRewardedAdHintKey = hintKey,
                hintModalOpen = true
            )
        }
    }

    fun completeRewardedAdAndUnlockHint() {
        _uiState.update { state ->
            val key = state.pendingRewardedAdHintKey
            if (key == null) {
                state
            } else {
                state.copy(
                    pendingRewardedAdHintKey = null,
                    unlockedHintKeys = state.unlockedHintKeys + key,
                    hintModalOpen = true
                )
            }
        }
    }

    fun cancelRewardedAdWithoutReward() {
        _uiState.update {
            it.copy(pendingRewardedAdHintKey = null)
        }
    }

    // --- UNIQUE MECHANISM & ATMOSPHERE SFX HELPERS ---

    fun playPencilShadeSound() {
        viewModelScope.launch { EchoSoundEngine.playPencilShadePulse() }
    }

    fun playTuningForkSound(locked: Boolean) {
        viewModelScope.launch { EchoSoundEngine.playTuningForkHarmonic(locked) }
    }

    fun playFrostMeltSound() {
        viewModelScope.launch { EchoSoundEngine.playFrostMeltCrackle() }
    }

    fun playClockGearSound(aligned: Boolean) {
        viewModelScope.launch { EchoSoundEngine.playClockGearClunk(aligned) }
    }

    fun playEmberSound(calibrated: Boolean) {
        viewModelScope.launch { EchoSoundEngine.playEmberSizzle(calibrated) }
    }

    fun playDistantThunderSound() {
        viewModelScope.launch { EchoSoundEngine.playDistantThunder() }
    }

    // --- PUZZLE 1: Guestbook, Tuning Fork + Desk Ghost, Rotary Phone ---

    fun completeGuestbookRubbing() {
        val room = _uiState.value.room ?: return
        if (room.guestbookRubbed) return
        updateRoom(mapOf("guestbookRubbed" to true))
        viewModelScope.launch { EchoSoundEngine.playPaperLetterOpen() }
    }

    fun completeDeskGhostTuning() {
        val room = _uiState.value.room ?: return
        if (!room.tuningForkPickedUp) return
        if (!room.deskGhostTuned) {
            updateRoom(mapOf("deskGhostTuned" to true, "ghostAudioPlayed" to true))
            viewModelScope.launch { EchoSoundEngine.playTuningForkHarmonic(locked = true) }
        }
        triggerDeskGhostEcho()
    }

    fun triggerDeskGhostEcho() {
        if (_uiState.value.echoPlaying) return
        val room = _uiState.value.room ?: return
        if (!room.deskGhostTuned) {
            // Require Tuning Fork frequency alignment first; gentle feedback click
            viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
            return
        }
        if (!room.ghostAudioPlayed) {
            updateRoom(mapOf("ghostAudioPlayed" to true))
        }
        echoJob?.cancel()
        echoJob = viewModelScope.launch {
            _uiState.update { it.copy(echoPlaying = true) }
            launch { EchoSoundEngine.playGhostEcho5Seconds() }
            val lines = listOf(
                "«...Он запер двери изнутри... я не успеваю...»",
                "«*щёлк-щёлк* ...ключ и платок спрятаны в сундуке...»",
                "«*щёлк-щёлк-щёлк* ...набираю код на диске... слышишь бой часов?..»"
            )
            for (line in lines) {
                _uiState.update { it.copy(echoSubtitle = line) }
                delay(1600)
            }
            _uiState.update { it.copy(echoPlaying = false, echoSubtitle = null) }
        }
    }

    fun playPhoneDialDigitSound(digit: Int) {
        viewModelScope.launch {
            val pulses = if (digit == 0) 10 else digit.coerceIn(1, 9)
            EchoSoundEngine.playDialClick(minOf(pulses, 5))
        }
    }

    fun playMechanicalClick(pulses: Int = 1) {
        viewModelScope.launch {
            EchoSoundEngine.playDialClick(pulses.coerceIn(1, 3))
        }
    }

    fun submitPhoneDial(digits: List<Int>): Boolean {
        val room = _uiState.value.room ?: return false
        val target = room.seedConfig().phoneDigits
        return if (digits == target) {
            updateRoom(mapOf("phoneSolved" to true))
            viewModelScope.launch { EchoSoundEngine.playClockChime() }
            true
        } else {
            viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
            false
        }
    }

    // --- PUZZLE 2: Newspaper, Mirror Sync, Candle Frost Sweep, Mirror Shard, Travel Trunk ---

    fun pickupNewspaper() {
        val room = _uiState.value.room ?: return
        if (room.newspaperPickedUp) return
        updateRoom(mapOf("newspaperPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playPaperLetterOpen() }
    }

    fun setMirrorPresence(present: Boolean) {
        val role = _uiState.value.activeRole
        val room = _uiState.value.room ?: return
        val updates = mutableMapOf<String, Any>()
        if (role == PlayerRole.INSPECTOR) {
            updates["inspectorAtMirror"] = present
            if (present && room.mediumAtMirror) {
                updates["mirrorSynced"] = true
                viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
            }
        } else {
            updates["mediumAtMirror"] = present
            if (present && room.inspectorAtMirror) {
                updates["mirrorSynced"] = true
                viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
            }
        }
        updateRoom(updates)
    }

    fun triggerSoloMirrorSync() {
        if (_uiState.value.gameMode != GameMode.SOLO_TEST) return
        updateRoom(
            mapOf(
                "inspectorAtMirror" to true,
                "mediumAtMirror" to true,
                "mirrorSynced" to true
            )
        )
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
    }

    fun holdNewspaperToMirror() {
        val room = _uiState.value.room ?: return
        if (!room.newspaperPickedUp) return
        if (!room.isMirrorBothPresent() && !room.mirrorSynced) return
        updateRoom(
            mapOf(
                "mirrorSynced" to true,
                "newspaperHeldToMirror" to true
            )
        )
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
    }

    fun clearMirrorFrost() {
        val room = _uiState.value.room ?: return
        if (!room.memoryCandlePickedUp || !room.newspaperHeldToMirror) return
        if (room.mirrorFrostCleared) return
        updateRoom(mapOf("mirrorFrostCleared" to true))
        viewModelScope.launch {
            EchoSoundEngine.playFrostMeltCrackle()
            EchoSoundEngine.playMirrorResonance()
        }
    }

    fun attemptTrunkUnlock(symbols: List<TrunkSymbol>): Boolean {
        val room = _uiState.value.room ?: return false
        if (!room.phoneSolved) {
            viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
            return false
        }
        val target = room.seedConfig().trunkSymbols
        return if (symbols == target) {
            updateRoom(mapOf("trunkUnlocked" to true))
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
            true
        } else {
            viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
            false
        }
    }

    fun pickupBrassKey() {
        updateRoom(mapOf("brassKeyPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
    }

    fun pickupHandkerchief() {
        updateRoom(mapOf("handkerchiefPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
    }

    // --- PUZZLE 3: Grandfather Clock, Echo Clock Gears, Door Ghost, Fireplace Glyphs, Painting Safe ---

    fun unlockClockWithBrassKey() {
        val room = _uiState.value.room ?: return
        if (!room.brassKeyPickedUp) return
        updateRoom(mapOf("clockUnlocked" to true))
        viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
    }

    fun completeClockGearsAlignment() {
        val room = _uiState.value.room ?: return
        if (!room.clockUnlocked || !room.mirrorShardPickedUp) return
        if (room.clockGearsAligned) return
        updateRoom(
            mapOf(
                "clockGearsAligned" to true,
                "doorGhostTriggered" to true
            )
        )
        viewModelScope.launch {
            EchoSoundEngine.playClockGearClunk(aligned = true)
            EchoSoundEngine.playClockChime()
        }
    }

    fun interactWithDoorGhost() {
        val room = _uiState.value.room ?: return
        if (!room.clockUnlocked || !room.clockGearsAligned) return
        updateRoom(mapOf("fireplaceGlyphsRevealed" to true))
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
    }

    fun adjustClockWeights(left: Int, center: Int, right: Int) {
        val room = _uiState.value.room ?: return
        val cfg = room.seedConfig()
        val l = left.coerceIn(1, 5)
        val c = center.coerceIn(1, 5)
        val r = right.coerceIn(1, 5)
        val solved = l == cfg.weightLeft &&
            c == cfg.weightCenter &&
            r == cfg.weightRight

        val updates = mutableMapOf<String, Any>(
            "clockWeightLeft" to l.toLong(),
            "clockWeightCenter" to c.toLong(),
            "clockWeightRight" to r.toLong()
        )
        if (solved) {
            updates["paintingShifted"] = true
            viewModelScope.launch { EchoSoundEngine.playClockChime() }
        } else {
            viewModelScope.launch { EchoSoundEngine.playClockGearClunk(aligned = false) }
        }
        updateRoom(updates)
    }

    fun pickupStudyKey() {
        updateRoom(mapOf("studyKeyPickedUp" to true))
        viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
    }

    // --- FINALE: Unlock Study Door Directly with Study Key ---

    fun unlockStudyDoorWithKey() {
        val room = _uiState.value.room ?: return
        if (!room.studyKeyPickedUp || room.studyDoorOpened) return
        updateRoom(
            mapOf(
                "studyDoorOpened" to true,
                "status" to "COMPLETED"
            )
        )
        _uiState.update {
            it.copy(
                activePopup = null,
                selectedItem = null,
                pocketOpen = false,
                pauseMenuOpen = false,
                hintModalOpen = false
            )
        }
        viewModelScope.launch { EchoSoundEngine.playHeavyStudyDoorUnlock() }
    }

    private fun updateRoom(fields: Map<String, Any>) {
        val code = _uiState.value.roomCode
        if (code.isBlank()) return
        viewModelScope.launch {
            val result = currentRepo().updateRoomFields(code, fields)
            result.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Ошибка сохранения хода.")
                }
            }
        }
    }

    fun showBanner(message: String) {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = message) }
            delay(4200)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopObservers()
        coopRepository.disconnect()
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
