package com.example.data

data class HintStage(
    val id: String,
    val softHint: String,
    val directHint: String
)

/**
 * Contextual, role-aware hint engine for Glassbound Level 1 («Фойе»).
 * Hints are never shown automatically — players unlock them one tier at a time
 * exclusively through the top-right Rewarded Ad Hint button.
 */
object Level1HintEngine {

    fun resolveStage(room: GameRoom, role: PlayerRole): HintStage {
        return when (role) {
            PlayerRole.INSPECTOR -> resolveInspectorStage(room)
            PlayerRole.MEDIUM -> resolveMediumStage(room)
        }
    }

    fun hintKey(stageId: String, tier: Int): String = "${stageId}_T$tier"

    private fun resolveInspectorStage(room: GameRoom): HintStage = when {
        !room.pencilPickedUp -> HintStage(
            id = "INSP_PENCIL",
            softHint = "Внимательно осмотрите письменный стол слева — там лежит небольшой инструмент.",
            directHint = "Подберите графитовый карандаш на левом краю стола рядом с гостевым журналом."
        )

        !room.guestbookRubbed -> HintStage(
            id = "INSP_GUESTBOOK",
            softHint = "В гостевом журнале на столе осталась вмятина от вырванной страницы.",
            directHint = "Откройте гостевой журнал, выберите карандаш и заштрихуйте страницу, чтобы проявить четыре цифры."
        )

        !room.phoneSolved -> HintStage(
            id = "INSP_PHONE",
            softHint = "Цифры на дисковом телефоне стёрлись, но в Мире Эха на отверстиях остались следы.",
            directHint = "Сверьтесь с Медиумом по расположению отпечатков на диске и наберите 4 — 7 — 2 — 9."
        )

        !room.newspaperPickedUp -> HintStage(
            id = "INSP_NEWSPAPER",
            softHint = "Обратите внимание на кресло в правой части фойе.",
            directHint = "Осмотрите кожаное кресло справа и заберите газету «Вестник Блэквуда»."
        )

        !room.mirrorSynced -> HintStage(
            id = "INSP_MIRROR_SYNC",
            softHint = "Большое треснутое зеркало в центре реагирует, когда оба мира касаются его одновременно.",
            directHint = "Подойдите к зеркалу и коснитесь стекла одновременно с Медиумом."
        )

        !room.newspaperHeldToMirror -> HintStage(
            id = "INSP_MIRROR_NEWSPAPER",
            softHint = "В газете упоминается дата затмения и свойство Зеркала Мнемозины.",
            directHint = "Откройте зеркало в резонансе и поднесите газету к стеклу — Медиум увидит правильный порядок символов."
        )

        !room.trunkUnlocked -> HintStage(
            id = "INSP_TRUNK",
            softHint = "Дорожный сундук слева снизу заперт на четыре оккультных барабана.",
            directHint = "Попросите Медиума продиктовать порядок символов в зеркале (I–IV) и выставите его на замке сундука."
        )

        !room.brassKeyPickedUp || !room.handkerchiefPickedUp -> HintStage(
            id = "INSP_TRUNK_LOOT",
            softHint = "Замок сундука уже открыт — проверьте всё, что лежит внутри.",
            directHint = "Откройте дорожный сундук и заберите оба предмета: латунный ключ и окровавленный платок."
        )

        !room.clockUnlocked -> HintStage(
            id = "INSP_CLOCK_LOCK",
            softHint = "Небольшой латунный ключ из сундука подходит к одному из предметов справа от зеркала.",
            directHint = "Откройте напольные часы латунным ключом."
        )

        !room.paintingShifted -> HintStage(
            id = "INSP_CLOCK_WEIGHTS",
            softHint = "Внутри часов три гири на цепях — в Мире Эха должно появиться указание на их высоту.",
            directHint = "Дождитесь, пока Медиум проследит за призраком у двери и назовёт высоты трёх глифов над камином, затем выставите гири."
        )

        !room.studyKeyPickedUp -> HintStage(
            id = "INSP_PAINTING_SAFE",
            softHint = "После срабатывания механизма в стене над камином что-то изменилось.",
            directHint = "Осмотрите сдвинувшуюся картину над камином и заберите Ключ от Кабинета из тайника."
        )

        else -> HintStage(
            id = "INSP_DEDUCTION",
            softHint = "Все улики собраны — пора сопоставить инициалы и вынести вердикт у двери в Кабинет.",
            directHint = "Откройте проход в Кабинет слева (или Доску дедукции в меню), сопоставьте монограмму «Г.В.» со списком гостей и подтвердите выводы вместе с Медиумом."
        )
    }

    private fun resolveMediumStage(room: GameRoom): HintStage = when {
        !room.ghostAudioPlayed -> HintStage(
            id = "MED_DESK_GHOST",
            softHint = "В левой части комнаты рядом со столом застыла призрачная фигура.",
            directHint = "Коснитесь призрака у письменного стола и прослушайте его звуковое эхо."
        )

        !room.phoneSolved -> HintStage(
            id = "MED_PHONE",
            softHint = "Осмотрите дисковый телефон слева — в Мире Эха на нём заметны светящиеся следы.",
            directHint = "Откройте телефон в Мире Эха и опишите Инспектору расположение четырёх светящихся отверстий I → IV."
        )

        !room.mirrorSynced -> HintStage(
            id = "MED_MIRROR_SYNC",
            softHint = "В центральном зеркале проступают перевёрнутые знаки — нужна связь с реальным миром.",
            directHint = "Откройте зеркало и коснитесь стекла одновременно с Инспектором."
        )

        !room.newspaperHeldToMirror -> HintStage(
            id = "MED_MIRROR_WAIT",
            softHint = "Знаки в зеркале перевёрнуты — Инспектор должен поднести к стеклу предмет с датой затмения.",
            directHint = "Скажите Инспектору взять газету с кресла и поднести её к зеркалу во время резонанса."
        )

        !room.trunkUnlocked -> HintStage(
            id = "MED_TRUNK_SYMBOLS",
            softHint = "Теперь символы в зеркале выстроены по порядку — передайте их напарнику.",
            directHint = "Откройте зеркало и продиктуйте Инспектору порядок символов I → IV для замка сундука."
        )

        !room.clockUnlocked -> HintStage(
            id = "MED_CLOCK_WAIT",
            softHint = "Стрелки напольных часов справа от зеркала бешено вращаются.",
            directHint = "Сообщите Инспектору, что нужно открыть напольные часы ключом из сундука."
        )

        !room.fireplaceGlyphsRevealed -> HintStage(
            id = "MED_DOOR_GHOST",
            softHint = "После открытия часов у входной двери в центре проявился новый силуэт.",
            directHint = "Коснитесь призрака у входной двери и проследите за его жестом в сторону камина."
        )

        !room.paintingShifted -> HintStage(
            id = "MED_FIREPLACE_GLYPHS",
            softHint = "Над камином справа проступили три вертикальных алых знака.",
            directHint = "Осмотрите стену над камином, посчитайте высоту светящейся отметки (от 1 сверху до 5 снизу) на каждом глифе и передайте Инспектору."
        )

        else -> HintStage(
            id = "MED_DEDUCTION",
            softHint = "Тайник открыт — осталось согласовать выводы на Доске дедукции.",
            directHint = "Откройте Доску дедукции в меню слева сверху, обсудите с Инспектором монограмму на платке и вместе подтвердите ответы."
        )
    }
}
