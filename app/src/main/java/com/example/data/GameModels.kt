package com.example.data

enum class PlayerRole(val playerSlotLabel: String, val displayName: String, val subtitle: String) {
    INSPECTOR("ИГРОК 1", "Инспектор Грэм", "Реальный мир • 01:00"),
    MEDIUM("ИГРОК 2", "Медиум Эвелин", "Мир Эха • 23:45");

    companion object {
        fun fromNameSafe(raw: String?): PlayerRole =
            entries.firstOrNull { it.name == raw } ?: INSPECTOR
    }
}

enum class GameMode {
    ONLINE_COOP,
    SOLO_TEST
}

enum class InventoryItem(
    val ownerRole: PlayerRole,
    val title: String,
    val shortLabel: String,
    val description: String,
    val mysteryPrompt: String
) {
    // Inspector items (Real World)
    PENCIL(
        PlayerRole.INSPECTOR,
        "Графитовый карандаш",
        "Карандаш",
        "Тонкий деревянный карандаш с мягким графитом.",
        "Старый графитовый карандаш с мягким грифелем... Зачем он остался на краю стола? Неужели кто-то торопливо делал заметки или пытался скрыть запись на бумаге?"
    ),
    NEWSPAPER(
        PlayerRole.INSPECTOR,
        "«Вестник Блэквуда»",
        "Газета",
        "Выпуск от 14 ноября 1924 года. На ужине присутствуют В. Вейн, Е. Кроу, М. Штерн и старший дворецкий Генрих Вуд. В заметке упомянуто Зеркало Мнемозины и ночь затмения.",
        "Свежий выпуск от 14 ноября 1924 года... Почему дата лунного затмения обведена чернилами, а на полях заметка о Зеркале Мнемозины?"
    ),
    BRASS_KEY(
        PlayerRole.INSPECTOR,
        "Латунный ключ",
        "Латунный ключ",
        "Небольшой фигурный ключ из потемневшей латуни.",
        "Небольшой латунный ключик с тонкой бородкой... От какой же шкатулки или механизма в этом холле он подходит?"
    ),
    HANDKERCHIEF(
        PlayerRole.INSPECTOR,
        "Окровавленный платок",
        "Платок",
        "Тонкий шёлковый платок со свежими пятнами крови. В углу золотой нитью вышита монограмма «Г.В.».",
        "Тонкий шёлковый платок в пятнах свежей крови с вышивкой «Г.В.»... Кому принадлежат эти инициалы и почему улику спрятали под замком?"
    ),
    STUDY_KEY(
        PlayerRole.INSPECTOR,
        "Ключ от Кабинета",
        "Ключ Кабинета",
        "Массивный старинный ключ с резной бородкой.",
        "Тяжёлый старинный ключ, укрытый в тайнике за картиной... Неужели именно он открывает запертый кабинет лорда?"
    ),

    // Medium items (Echo World)
    TUNING_FORK(
        PlayerRole.MEDIUM,
        "Камертон Эха",
        "Камертон",
        "Серебряный камертон с гравировкой ворона. Настраивает частоту призрачных голосов у письменного стола.",
        "Холодный серебряный камертон... Почему его зубцы всё ещё тихо вибрируют над столом, словно пытаются поймать застрявший в прошлом голос?"
    ),
    MEMORY_CANDLE(
        PlayerRole.MEDIUM,
        "Свеча памяти",
        "Свеча",
        "Восковая свеча с синеватым пламенем, обмотанная серебряной нитью. Её жар топит потустороннюю изморозь на зеркале.",
        "Синеватое пламя этой свечи не отбрасывает теней... Способен ли её холодный жар растопить потусторонний иней?"
    ),
    MIRROR_SHARD(
        PlayerRole.MEDIUM,
        "Осколок Мнемозины",
        "Осколок",
        "Отражает миг полуночи 00:00: чёрная перчатка старшего дворецкого сжимает револьвер. Зубчатая грань служит ключом к шестерням часов Эха.",
        "В остром зеркальном сколе застыла тень: чёрная перчатка у курка и стрелки на полуночи... Не хватает ли этого фрагмента механизму часов?"
    )
}

enum class TrunkSymbol(val label: String) {
    MOON("Луна"),
    KEY("Ключ"),
    RAVEN("Ворон"),
    HOURGLASS("Пес. часы")
}

enum class WhisperSymbol(val code: String, val label: String) {
    MOON("MOON", "Луна"),
    KEY("KEY", "Ключ"),
    RAVEN("RAVEN", "Ворон"),
    HOURGLASS("HOURGLASS", "Пес. часы"),
    PHONE("PHONE", "Телефон"),
    MIRROR("MIRROR", "Зеркало"),
    CLOCK("CLOCK", "Часы"),
    FIREPLACE("FIREPLACE", "Камин");

    companion object {
        fun fromCodeOrNull(code: String): WhisperSymbol? =
            entries.firstOrNull { it.code == code }
    }
}

enum class HotspotId {
    PENCIL,
    GUESTBOOK,
    ROTARY_PHONE,
    NEWSPAPER,
    TRUNK,
    MIRROR,
    GRANDFATHER_CLOCK,
    PAINTING,
    FRONT_DOOR,
    STUDY_DOOR,
    TUNING_FORK,
    MEMORY_CANDLE,
    DESK_GHOST,
    DOOR_GHOST,
    FIREPLACE_GLYPHS
}

data class DeductionOption(
    val id: String,
    val title: String,
    val detail: String
)

/**
 * Deterministic Level 1 configuration derived purely from the shared 6-character Seed (`roomCode`).
 * Zero extra Firestore storage or network traffic is needed: both devices compute identical puzzles locally.
 */
data class Level1SeedConfig(
    val phoneDigits: List<Int>,
    val guestbookDigits: List<Int>,
    val trunkSymbols: List<TrunkSymbol>,
    val weightLeft: Int,
    val weightCenter: Int,
    val weightRight: Int,
    val deskGhostFrequency: Float,
    val clockGearOffsets: List<Int>
) {
    companion object {
        private val CANONICAL = Level1SeedConfig(
            phoneDigits = listOf(4, 7, 2, 9),
            guestbookDigits = listOf(7, 2, 9, 4),
            trunkSymbols = listOf(
                TrunkSymbol.RAVEN,
                TrunkSymbol.MOON,
                TrunkSymbol.HOURGLASS,
                TrunkSymbol.KEY
            ),
            weightLeft = 2,
            weightCenter = 4,
            weightRight = 1,
            deskGhostFrequency = 0.68f,
            clockGearOffsets = listOf(3, 8, 5)
        )

        fun forRoomCode(rawCode: String): Level1SeedConfig {
            val code = rawCode.trim().uppercase()
            if (code.isBlank() || code == "SOLO24" || code == "SOLO01" || code == "BW1924") {
                return CANONICAL
            }

            // Deterministic FNV-1a 64-bit hash + LCG so any two devices generate identical puzzles from the Seed
            var hash = 0xCBF29CE484222325uL
            for (ch in code) {
                hash = hash xor ch.code.toULong()
                hash *= 0x100000001B3uL
            }
            var state = hash xor (hash shr 33)
            fun nextInt(bound: Int): Int {
                state = state * 6364136223846793005uL + 1442695040888963407uL
                val v = ((state shr 32) and 0x7FFFFFFFuL).toInt()
                return v % bound
            }

            val digitPool = (0..9).toMutableList()
            for (i in digitPool.lastIndex downTo 1) {
                val j = nextInt(i + 1)
                val tmp = digitPool[i]
                digitPool[i] = digitPool[j]
                digitPool[j] = tmp
            }
            val phone = digitPool.take(4)
            // Cyclic non-trivial permutation so guestbook order never leaks dialing order
            val guestbook = listOf(phone[1], phone[3], phone[0], phone[2])

            val symbolPool = TrunkSymbol.entries.toMutableList()
            for (i in symbolPool.lastIndex downTo 1) {
                val j = nextInt(i + 1)
                val tmp = symbolPool[i]
                symbolPool[i] = symbolPool[j]
                symbolPool[j] = tmp
            }

            var wL = 1 + nextInt(5)
            var wC = 1 + nextInt(5)
            var wR = 1 + nextInt(5)
            if (wL == 3 && wC == 3 && wR == 3) {
                wL = 2
                wR = 4
            }
            if (wL == wC && wC == wR) {
                wC = if (wC == 5) 1 else wC + 1
            }

            val freq = 0.28f + nextInt(55) / 100f // 0.28..0.82
            val gears = listOf(
                1 + nextInt(11),
                1 + nextInt(11),
                1 + nextInt(11)
            )

            return Level1SeedConfig(
                phoneDigits = phone,
                guestbookDigits = guestbook,
                trunkSymbols = symbolPool,
                weightLeft = wL,
                weightCenter = wC,
                weightRight = wR,
                deskGhostFrequency = freq,
                clockGearOffsets = gears
            )
        }
    }
}

object Level1Constants {
    // Canonical default values (kept for compatibility with tests & fallback)
    val PHONE_SOLUTION = listOf(4, 7, 2, 9)

    val TRUNK_SOLUTION = listOf(
        TrunkSymbol.RAVEN,
        TrunkSymbol.MOON,
        TrunkSymbol.HOURGLASS,
        TrunkSymbol.KEY
    )

    const val WEIGHT_LEFT_TARGET = 2
    const val WEIGHT_CENTER_TARGET = 4
    const val WEIGHT_RIGHT_TARGET = 1

    const val CORRECT_SUSPECT_ID = "HENRIK_WOOD"
    const val CORRECT_ITEM_ID = "KEY_AND_HANDKERCHIEF"

    val SUSPECT_OPTIONS = listOf(
        DeductionOption(
            id = "VICTOR_VANE",
            title = "Виктор Вейн",
            detail = "Племянник лорда Блэквуда"
        ),
        DeductionOption(
            id = "HELENA_CROW",
            title = "Елена Кроу",
            detail = "Графиня и коллекционер антиквариата"
        ),
        DeductionOption(
            id = "HENRIK_WOOD",
            title = "Генрих Вуд",
            detail = "Старший дворецкий поместья"
        ),
        DeductionOption(
            id = "MARCUS_STERN",
            title = "Маркус Штерн",
            detail = "Личный врач лорда"
        )
    )

    val ITEM_OPTIONS = listOf(
        DeductionOption(
            id = "REVOLVER",
            title = "Орудие убийства",
            detail = "Револьвер с одной пустой гильзой"
        ),
        DeductionOption(
            id = "KEY_AND_HANDKERCHIEF",
            title = "Латунный ключ и платок",
            detail = "Ключ от часов и окровавленный шёлковый платок"
        ),
        DeductionOption(
            id = "FAKE_WILL",
            title = "Новое завещание",
            detail = "Свиток с сургучной печатью лорда"
        ),
        DeductionOption(
            id = "MIRROR_SHARD",
            title = "Осколок Зеркала",
            detail = "Фрагмент Зеркала Мнемозины"
        )
    )

    val UPCOMING_CHAPTERS = listOf(
        "Глава II • Кабинет лорда (скоро)",
        "Глава III • Библиотека теней (скоро)",
        "Глава IV • Комната сеанса (скоро)",
        "Глава V • Зал Мнемозины (скоро)"
    )
}

data class GameRoom(
    val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val status: String = "WAITING",
    val currentLevel: Long = 1L,
    val inspectorUid: String = "",
    val mediumUid: String = "",
    val inspectorName: String = "",
    val mediumName: String = "",
    val memberUids: List<String> = emptyList(),
    // Puzzle 1 (Inspector + Medium)
    val pencilPickedUp: Boolean = false,
    val guestbookRubbed: Boolean = false,
    val tuningForkPickedUp: Boolean = false,
    val deskGhostTuned: Boolean = false,
    val ghostAudioPlayed: Boolean = false,
    val phoneSolved: Boolean = false,
    // Puzzle 2 (Inspector + Medium)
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
    // Puzzle 3 (Inspector + Medium)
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
    // Deduction Board
    val deductionOpen: Boolean = false,
    val inspectorSuspectPick: String = "",
    val mediumSuspectPick: String = "",
    val inspectorItemPick: String = "",
    val mediumItemPick: String = "",
    val inspectorConfirmed: Boolean = false,
    val mediumConfirmed: Boolean = false,
    val deductionSolved: Boolean = false,
    val studyDoorOpened: Boolean = false,
    // Medium Glyph Notebook
    val glyphNote1: String = "",
    val glyphNote2: String = "",
    val glyphNote3: String = "",
    val glyphNote4: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun inspectorInventory(): List<InventoryItem> = buildList {
        if (pencilPickedUp) add(InventoryItem.PENCIL)
        if (newspaperPickedUp) add(InventoryItem.NEWSPAPER)
        if (brassKeyPickedUp) add(InventoryItem.BRASS_KEY)
        if (handkerchiefPickedUp) add(InventoryItem.HANDKERCHIEF)
        if (studyKeyPickedUp) add(InventoryItem.STUDY_KEY)
    }

    fun mediumInventory(): List<InventoryItem> = buildList {
        if (tuningForkPickedUp) add(InventoryItem.TUNING_FORK)
        if (memoryCandlePickedUp) add(InventoryItem.MEMORY_CANDLE)
        if (mirrorShardPickedUp) add(InventoryItem.MIRROR_SHARD)
    }

    fun inventoryFor(role: PlayerRole): List<InventoryItem> =
        if (role == PlayerRole.INSPECTOR) inspectorInventory() else mediumInventory()

    fun sharedReadOnlyCluesForMedium(): List<InventoryItem> = buildList {
        if (newspaperPickedUp) add(InventoryItem.NEWSPAPER)
        if (handkerchiefPickedUp) add(InventoryItem.HANDKERCHIEF)
    }

    fun seedConfig(): Level1SeedConfig = Level1SeedConfig.forRoomCode(roomCode)

    fun isMirrorBothPresent(): Boolean = inspectorAtMirror && mediumAtMirror

    fun isReadyForDeduction(): Boolean = handkerchiefPickedUp && studyKeyPickedUp

    fun solvedPuzzlesCount(): Int {
        var count = 0
        if (phoneSolved) count++
        if (trunkUnlocked) count++
        if (paintingShifted) count++
        return count
    }
}

data class WhisperMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderRole: String = "INSPECTOR",
    val senderName: String = "",
    val text: String = "",
    val symbolTag: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)
