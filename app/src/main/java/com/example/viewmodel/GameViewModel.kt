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
import com.example.data.Level1Constants
import com.example.data.PlayerRole
import com.example.data.SoloLocalGameSessionRepository
import com.example.data.TrunkSymbol
import com.example.data.WhisperMessage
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

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val gameMode: GameMode = GameMode.SOLO_TEST,
    val selectedLobbyRole: PlayerRole = PlayerRole.INSPECTOR,
    val activeRole: PlayerRole = PlayerRole.INSPECTOR,
    val roomCode: String = "",
    val room: GameRoom? = null,
    val whispers: List<WhisperMessage> = emptyList(),
    val activePopup: HotspotId? = null,
    val selectedItem: InventoryItem? = null,
    val inspectedItem: InventoryItem? = null,
    val trunkReels: List<TrunkSymbol> = listOf(
        TrunkSymbol.MOON,
        TrunkSymbol.MOON,
        TrunkSymbol.MOON,
        TrunkSymbol.MOON
    ),
    val whisperPanelOpen: Boolean = false,
    val glyphNotebookOpen: Boolean = false,
    val unreadWhisperCount: Int = 0,
    val echoSubtitle: String? = null,
    val echoPlaying: Boolean = false,
    val statusBanner: String? = null,
    val deductionFeedback: String? = null,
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
    private var whisperObserverJob: Job? = null
    private var bannerJob: Job? = null
    private var echoJob: Job? = null
    private var lastSeenWhisperCount = 0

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

    fun startSoloTestSession(startWithPrologue: Boolean = true) {
        stopObservers()
        coopRepository.disconnect()
        soloRepository.resetSoloSession()
        lastSeenWhisperCount = 1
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
        attachSessionObservers(
            roomCode = SoloLocalGameSessionRepository.SOLO_ROOM_CODE,
            currentUserId = SoloLocalGameSessionRepository.SOLO_UID
        )
    }

    fun createOnlineRoom(role: PlayerRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            val result = coopRepository.createRoom(role)
            result.onSuccess { info ->
                stopObservers()
                lastSeenWhisperCount = 0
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
                attachSessionObservers(info.roomCode, "local_peer")
                showBanner("Комната ${info.roomCode} создана! Передайте код напарнику.")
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
                lastSeenWhisperCount = 0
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
                attachSessionObservers(info.roomCode, "local_peer")
                showBanner("Подключено к комнате ${info.roomCode} • Роль: ${info.assignedRole.displayName}")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось подключиться к комнате."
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
        whisperObserverJob?.cancel()
        roomObserverJob = null
        whisperObserverJob = null
    }

    private fun attachSessionObservers(roomCode: String, currentUserId: String) {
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

        whisperObserverJob = viewModelScope.launch {
            repo.observeWhispers(roomCode, currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing whispers", error)
                }
                .collect { list ->
                    _uiState.update { state ->
                        val unread = if (state.whisperPanelOpen) {
                            lastSeenWhisperCount = list.size
                            0
                        } else {
                            (list.size - lastSeenWhisperCount).coerceAtLeast(0)
                        }
                        state.copy(whispers = list, unreadWhisperCount = unread)
                    }
                }
        }
    }

    private fun handleCrossPlayerEvents(prev: GameRoom, next: GameRoom) {
        val role = _uiState.value.activeRole
        if (!prev.clockUnlocked && next.clockUnlocked && role == PlayerRole.MEDIUM) {
            showBanner("В Мире Эха у входной двери появился призрак и указывает на камин!")
        }
        if (!prev.newspaperHeldToMirror && next.newspaperHeldToMirror && role == PlayerRole.MEDIUM) {
            viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
            showBanner("Газета отразилась в трещине! Порядок алых символов на зеркале прояснился.")
        }
        if (!prev.paintingShifted && next.paintingShifted) {
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
            showBanner("Щёлкнул скрытый механизм — картина над камином сдвинулась!")
        }
        if (!prev.deductionOpen && next.deductionOpen) {
            _uiState.update { it.copy(activePopup = null) }
            showBanner("Открыта совместная Доска дедукции!")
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
                glyphNotebookOpen = false
            )
        }
        showBanner("Переключение мира: ${nextRole.displayName}")
    }

    fun selectInventoryItem(item: InventoryItem) {
        _uiState.update {
            val toggled = if (it.selectedItem == item) null else item
            it.copy(selectedItem = toggled)
        }
    }

    fun inspectInventoryItem(item: InventoryItem?) {
        _uiState.update { it.copy(inspectedItem = item) }
    }

    fun cycleTrunkReel(index: Int) {
        if (index !in 0..3) return
        _uiState.update { state ->
            val updated = state.trunkReels.toMutableList()
            val nextOrd = (updated[index].ordinal + 1) % TrunkSymbol.entries.size
            updated[index] = TrunkSymbol.entries[nextOrd]
            state.copy(trunkReels = updated)
        }
    }

    fun openHotspot(hotspotId: HotspotId) {
        val room = _uiState.value.room ?: return
        val role = _uiState.value.activeRole

        // Direct pickup for Pencil on table
        if (hotspotId == HotspotId.PENCIL && role == PlayerRole.INSPECTOR) {
            if (!room.pencilPickedUp) {
                updateRoom(mapOf("pencilPickedUp" to true))
                _uiState.update { it.copy(selectedItem = InventoryItem.PENCIL) }
                showBanner("Подобран предмет: Графитовый карандаш")
            } else {
                showBanner("Карандаш уже у вас в инвентаре.")
            }
            return
        }

        // Front door inspection logs discovery and opens popup
        if (hotspotId == HotspotId.FRONT_DOOR && role == PlayerRole.INSPECTOR && !room.frontDoorInspected) {
            updateRoom(mapOf("frontDoorInspected" to true))
        }

        _uiState.update { it.copy(activePopup = hotspotId) }
    }

    fun closePopup() {
        _uiState.update { it.copy(activePopup = null) }
    }

    fun toggleWhisperPanel() {
        _uiState.update { state ->
            val opening = !state.whisperPanelOpen
            if (opening) {
                lastSeenWhisperCount = state.whispers.size
            }
            state.copy(
                whisperPanelOpen = opening,
                unreadWhisperCount = if (opening) 0 else state.unreadWhisperCount
            )
        }
    }

    fun toggleGlyphNotebook() {
        _uiState.update { it.copy(glyphNotebookOpen = !it.glyphNotebookOpen) }
    }

    // --- PUZZLE 1: Guestbook, Desk Ghost Audio-Echo, Rotary Phone ---

    fun completeGuestbookRubbing() {
        val room = _uiState.value.room ?: return
        if (room.guestbookRubbed) return
        updateRoom(mapOf("guestbookRubbed" to true))
        showBanner("Проявился продавленный номер: 4 — 7 — 2 — 9!")
    }

    fun triggerDeskGhostEcho() {
        if (_uiState.value.echoPlaying) return
        val room = _uiState.value.room ?: return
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

    fun submitPhoneDial(digits: List<Int>): Boolean {
        return if (digits == Level1Constants.PHONE_SOLUTION) {
            updateRoom(mapOf("phoneSolved" to true))
            viewModelScope.launch { EchoSoundEngine.playClockChime() }
            showBanner("В трубке раздался гулкий бой напольных часов! (Загадка 1 решена)")
            true
        } else {
            showBanner("В трубке только треск и помехи. Сверьтесь с отпечатками в Мире Эха!")
            false
        }
    }

    // --- PUZZLE 2: Newspaper, Mirror Sync, Travel Trunk ---

    fun pickupNewspaper() {
        val room = _uiState.value.room ?: return
        if (room.newspaperPickedUp) return
        updateRoom(mapOf("newspaperPickedUp" to true))
        _uiState.update { it.copy(selectedItem = InventoryItem.NEWSPAPER) }
        showBanner("Газета «Вестник Блэквуда» добавлена в инвентарь.")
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
        showBanner("Зеркало Мнемозины в резонансе! Оба мира синхронизированы.")
    }

    fun holdNewspaperToMirror() {
        val room = _uiState.value.room ?: return
        if (!room.newspaperPickedUp) {
            showBanner("Сначала заберите газету с кожаного кресла справа.")
            return
        }
        if (!room.isMirrorBothPresent() && !room.mirrorSynced) {
            showBanner("Нужна одновременная синхронизация: Медиум должен коснуться зеркала!")
            return
        }
        updateRoom(
            mapOf(
                "mirrorSynced" to true,
                "newspaperHeldToMirror" to true
            )
        )
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
        showBanner("Вы поднесли газету к стеклу! Медиум теперь видит истинный порядок 4 символов.")
    }

    fun attemptTrunkUnlock(symbols: List<TrunkSymbol>): Boolean {
        return if (symbols == Level1Constants.TRUNK_SOLUTION) {
            updateRoom(mapOf("trunkUnlocked" to true))
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
            showBanner("Замок дорожного сундука щёлкнул! Внутри спрятаны улики. (Загадка 2 решена)")
            true
        } else {
            showBanner("Замок не поддаётся. Попросите Медиума продиктовать порядок символов на зеркале.")
            false
        }
    }

    fun pickupBrassKey() {
        updateRoom(mapOf("brassKeyPickedUp" to true))
        _uiState.update { it.copy(selectedItem = InventoryItem.BRASS_KEY) }
        showBanner("Подобран Латунный ключ — подойдёт к замку напольных часов.")
    }

    fun pickupHandkerchief() {
        updateRoom(mapOf("handkerchiefPickedUp" to true))
        showBanner("Ключевая улика: Окровавленный платок с инициалами «Г.В.»!")
    }

    // --- PUZZLE 3: Grandfather Clock, Door Ghost, Fireplace Glyphs, Painting Safe ---

    fun unlockClockWithBrassKey() {
        val room = _uiState.value.room ?: return
        if (!room.brassKeyPickedUp) {
            showBanner("Стеклянная дверца часов заперта на латунный замок. Нужен ключ.")
            return
        }
        updateRoom(
            mapOf(
                "clockUnlocked" to true,
                "doorGhostTriggered" to true
            )
        )
        viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
        showBanner("Дверца часов открыта! В Мире Эха у входной двери отозвался призрак.")
    }

    fun interactWithDoorGhost() {
        val room = _uiState.value.room ?: return
        if (!room.clockUnlocked) {
            showBanner("Здесь лишь ледяная тишина. Дождитесь, пока Инспектор отопрёт часы.")
            return
        }
        updateRoom(mapOf("fireplaceGlyphsRevealed" to true))
        viewModelScope.launch { EchoSoundEngine.playMirrorResonance() }
        showBanner("Призрак обернулся и указал на камин! Над очагом вспыхнули 3 алых глифа высоты.")
    }

    fun adjustClockWeights(left: Int, center: Int, right: Int) {
        val l = left.coerceIn(1, 5)
        val c = center.coerceIn(1, 5)
        val r = right.coerceIn(1, 5)
        val solved = l == Level1Constants.WEIGHT_LEFT_TARGET &&
            c == Level1Constants.WEIGHT_CENTER_TARGET &&
            r == Level1Constants.WEIGHT_RIGHT_TARGET

        val updates = mutableMapOf<String, Any>(
            "clockWeightLeft" to l.toLong(),
            "clockWeightCenter" to c.toLong(),
            "clockWeightRight" to r.toLong()
        )
        if (solved) {
            updates["paintingShifted"] = true
            viewModelScope.launch {
                EchoSoundEngine.playClockChime()
            }
            showBanner("Гири в равновесии! Картина над камином сдвинулась, открыв тайник. (Загадка 3 решена)")
        } else {
            viewModelScope.launch { EchoSoundEngine.playDialClick(1) }
        }
        updateRoom(updates)
    }

    fun pickupStudyKey() {
        updateRoom(mapOf("studyKeyPickedUp" to true))
        _uiState.update { it.copy(selectedItem = InventoryItem.STUDY_KEY) }
        showBanner("Получен Ключ от Кабинета! Теперь можно открыть Доску дедукции у двери.")
    }

    // --- GLYPH NOTEBOOK (Medium) ---

    fun updateGlyphNote(slotIndex: Int, value: String) {
        val key = when (slotIndex) {
            1 -> "glyphNote1"
            2 -> "glyphNote2"
            3 -> "glyphNote3"
            else -> "glyphNote4"
        }
        updateRoom(mapOf(key to value.trim().take(60)))
    }

    // --- DEDUCTION BOARD (Shared Finale) ---

    fun openDeductionBoard() {
        updateRoom(mapOf("deductionOpen" to true))
        _uiState.update { it.copy(activePopup = null, deductionFeedback = null) }
    }

    fun closeDeductionBoard() {
        updateRoom(mapOf("deductionOpen" to false))
        _uiState.update { it.copy(deductionFeedback = null) }
    }

    fun pickDeductionSuspect(optionId: String) {
        val role = _uiState.value.activeRole
        val updates = if (role == PlayerRole.INSPECTOR) {
            mapOf("inspectorSuspectPick" to optionId, "inspectorConfirmed" to false)
        } else {
            mapOf("mediumSuspectPick" to optionId, "mediumConfirmed" to false)
        }
        _uiState.update { it.copy(deductionFeedback = null) }
        updateRoom(updates)
    }

    fun pickDeductionItem(optionId: String) {
        val role = _uiState.value.activeRole
        val updates = if (role == PlayerRole.INSPECTOR) {
            mapOf("inspectorItemPick" to optionId, "inspectorConfirmed" to false)
        } else {
            mapOf("mediumItemPick" to optionId, "mediumConfirmed" to false)
        }
        _uiState.update { it.copy(deductionFeedback = null) }
        updateRoom(updates)
    }

    fun confirmDeduction() {
        val room = _uiState.value.room ?: return
        val role = _uiState.value.activeRole
        val isSolo = _uiState.value.gameMode == GameMode.SOLO_TEST

        val mySuspect = if (role == PlayerRole.INSPECTOR) room.inspectorSuspectPick else room.mediumSuspectPick
        val myItem = if (role == PlayerRole.INSPECTOR) room.inspectorItemPick else room.mediumItemPick

        if (!room.studyKeyPickedUp) {
            _uiState.update {
                it.copy(deductionFeedback = "Чтобы открыть дверь в Кабинет, сначала найдите Ключ от Кабинета в тайнике Фойе!")
            }
            return
        }

        if (mySuspect.isBlank() || myItem.isBlank()) {
            _uiState.update { it.copy(deductionFeedback = "Выберите ответы на оба вопроса перед подтверждением.") }
            return
        }

        if (isSolo) {
            // In Solo mode, validate directly from active player's selections and mirror to both roles
            val correct = mySuspect == Level1Constants.CORRECT_SUSPECT_ID &&
                myItem == Level1Constants.CORRECT_ITEM_ID
            if (correct) {
                updateRoom(
                    mapOf(
                        "inspectorSuspectPick" to mySuspect,
                        "mediumSuspectPick" to mySuspect,
                        "inspectorItemPick" to myItem,
                        "mediumItemPick" to myItem,
                        "inspectorConfirmed" to true,
                        "mediumConfirmed" to true,
                        "deductionSolved" to true,
                        "studyDoorOpened" to true,
                        "status" to "COMPLETED"
                    )
                )
                viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
            } else {
                _uiState.update {
                    it.copy(
                        deductionFeedback = "Версия не сходится с уликами. Сопоставьте инициалы на находке из сундука со списком гостей в газете и журнале."
                    )
                }
            }
            return
        }

        // Online Co-op: require both players to confirm matching correct answers
        val otherConfirmed = if (role == PlayerRole.INSPECTOR) room.mediumConfirmed else room.inspectorConfirmed
        val otherSuspect = if (role == PlayerRole.INSPECTOR) room.mediumSuspectPick else room.inspectorSuspectPick
        val otherItem = if (role == PlayerRole.INSPECTOR) room.mediumItemPick else room.inspectorItemPick

        if (!otherConfirmed) {
            val confirmField = if (role == PlayerRole.INSPECTOR) "inspectorConfirmed" else "mediumConfirmed"
            updateRoom(mapOf(confirmField to true))
            _uiState.update { it.copy(deductionFeedback = "Ваш вывод зафиксирован. Ожидаем подтверждения напарника...") }
            return
        }

        val agreed = mySuspect == otherSuspect && myItem == otherItem
        val correct = mySuspect == Level1Constants.CORRECT_SUSPECT_ID &&
            myItem == Level1Constants.CORRECT_ITEM_ID

        if (agreed && correct) {
            updateRoom(
                mapOf(
                    "inspectorConfirmed" to true,
                    "mediumConfirmed" to true,
                    "deductionSolved" to true,
                    "studyDoorOpened" to true,
                    "status" to "COMPLETED"
                )
            )
            viewModelScope.launch { EchoSoundEngine.playUnlockLatch() }
        } else if (!agreed) {
            updateRoom(mapOf("inspectorConfirmed" to false, "mediumConfirmed" to false))
            _uiState.update {
                it.copy(deductionFeedback = "Ваши выводы с напарником разошлись! Обсудите через зеркало и выберите одинаковые ответы.")
            }
        } else {
            updateRoom(mapOf("inspectorConfirmed" to false, "mediumConfirmed" to false))
            _uiState.update {
                it.copy(deductionFeedback = "Неверный вывод. Перепроверьте инициалы на платке из сундука и эхо призрака.")
            }
        }
    }

    // --- MIRROR WHISPERS ---

    fun sendWhisper(text: String, symbolTag: String = "") {
        val state = _uiState.value
        val room = state.room ?: return
        val senderName = if (state.activeRole == PlayerRole.INSPECTOR) {
            room.inspectorName.ifBlank { PlayerRole.INSPECTOR.displayName }
        } else {
            room.mediumName.ifBlank { PlayerRole.MEDIUM.displayName }
        }
        viewModelScope.launch {
            val result = currentRepo().sendWhisper(
                roomCode = state.roomCode,
                role = state.activeRole,
                senderName = senderName,
                text = text,
                symbolTag = symbolTag,
                memberUids = room.memberUids
            )
            result.onFailure { err ->
                showBanner(err.localizedMessage ?: "Не удалось отправить шёпот.")
            }
        }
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
