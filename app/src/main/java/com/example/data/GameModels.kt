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
    val title: String,
    val shortLabel: String,
    val description: String,
    val mysteryPrompt: String
) {
    PENCIL(
        "Графитовый карандаш",
        "Карандаш",
        "Тонкий деревянный карандаш с мягким графитом.",
        "Старый графитовый карандаш с мягким грифелем... Зачем он остался на краю стола? Неужели кто-то торопливо делал заметки или пытался скрыть запись на бумаге?"
    ),
    NEWSPAPER(
        "«Вестник Блэквуда»",
        "Газета",
        "Выпуск от 14 ноября 1924 года. Заголовок о лунном затмении и список гостей особняка обведены чернилами.",
        "Свежий выпуск от 14 ноября 1924 года... Почему дата лунного затмения обведена чернилами? Связана ли эта статья с тайной треснувшего Зеркала?"
    ),
    BRASS_KEY(
        "Латунный ключ",
        "Латунный ключ",
        "Небольшой фигурный ключ из потемневшей латуни.",
        "Небольшой латунный ключик с тонкой бородкой... От какой же шкатулки или механизма в этом холле он подходит?"
    ),
    HANDKERCHIEF(
        "Окровавленный платок",
        "Платок",
        "Тонкий шёлковый платок со свежими пятнами крови. В углу золотой нитью вышита монограмма «Г.В.».",
        "Тонкий шёлковый платок в пятнах свежей крови с вышивкой «Г.В.»... Кому принадлежат эти инициалы и почему улику спрятали под замком?"
    ),
    STUDY_KEY(
        "Ключ от Кабинета",
        "Ключ Кабинета",
        "Массивный старинный ключ с резной бородкой.",
        "Тяжёлый старинный ключ, укрытый в тайнике за картиной... Неужели именно он открывает запертый кабинет лорда?"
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
    DESK_GHOST,
    DOOR_GHOST,
    FIREPLACE_GLYPHS
}

data class DeductionOption(
    val id: String,
    val title: String,
    val detail: String
)

object Level1Constants {
    // Puzzle 1: Phone number embossed in guestbook & fingerprinted in Echo World
    val PHONE_SOLUTION = listOf(4, 7, 2, 9)

    // Puzzle 2: 4 symbols revealed via Mirror Sync + Newspaper
    val TRUNK_SOLUTION = listOf(
        TrunkSymbol.RAVEN,
        TrunkSymbol.MOON,
        TrunkSymbol.HOURGLASS,
        TrunkSymbol.KEY
    )

    // Puzzle 3: 3 clock weight heights (1 = highest, 5 = lowest)
    const val WEIGHT_LEFT_TARGET = 2
    const val WEIGHT_CENTER_TARGET = 4
    const val WEIGHT_RIGHT_TARGET = 1

    // Deduction Board Answers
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
    // Puzzle 1
    val pencilPickedUp: Boolean = false,
    val guestbookRubbed: Boolean = false,
    val ghostAudioPlayed: Boolean = false,
    val phoneSolved: Boolean = false,
    // Puzzle 2
    val newspaperPickedUp: Boolean = false,
    val inspectorAtMirror: Boolean = false,
    val mediumAtMirror: Boolean = false,
    val newspaperHeldToMirror: Boolean = false,
    val mirrorSynced: Boolean = false,
    val trunkUnlocked: Boolean = false,
    val brassKeyPickedUp: Boolean = false,
    val handkerchiefPickedUp: Boolean = false,
    // Puzzle 3
    val frontDoorInspected: Boolean = false,
    val clockUnlocked: Boolean = false,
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
