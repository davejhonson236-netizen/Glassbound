package com.example.data

data class HintStage(
    val id: String,
    val softHint: String,
    val directHint: String
)

/**
 * Contextual, role-aware hint engine for Glassbound Level 1 («Фойе»).
 * Uses the room's deterministic Seed (`room.seedConfig()`) so direct hints always match the active Seed.
 */
object Level1HintEngine {

    fun resolveStage(room: GameRoom, role: PlayerRole): HintStage {
        val cfg = room.seedConfig()
        return when (role) {
            PlayerRole.INSPECTOR -> resolveInspectorStage(room, cfg)
            PlayerRole.MEDIUM -> resolveMediumStage(room, cfg)
        }
    }

    fun hintKey(stageId: String, tier: Int): String = "${stageId}_T$tier"

    private fun resolveInspectorStage(room: GameRoom, cfg: Level1SeedConfig): HintStage = when {
        !room.pencilPickedUp -> HintStage(
            id = "INSP_PENCIL",
            softHint = "Внимательно осмотрите письменный стол слева — там лежит небольшой инструмент.",
            directHint = "Подберите графитовый карандаш на левом краю стола рядом с гостевым журналом."
        )

        !room.guestbookRubbed -> HintStage(
            id = "INSP_GUESTBOOK",
            softHint = "В гостевом журнале на столе осталась вмятина от вырванной страницы.",
            directHint = "Откройте гостевой журнал, выберите карандаш в Инвентаре и заштрихуйте страницу, чтобы проявить четыре цифры."
        )

        !room.phoneSolved -> HintStage(
            id = "INSP_PHONE",
            softHint = "Цифры на дисковом телефоне стёрлись — Медиум должен настроить эхо за столом и продиктовать порядок I–IV.",
            directHint = "Дождитесь, пока Медиум прояснит отпечатки I–IV на диске Эха, и наберите ${cfg.phoneDigits.joinToString(" — ")}."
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
            directHint = "Откройте зеркало в резонансе, выберите газету в Инвентаре и поднесите её к стеклу."
        )

        !room.trunkUnlocked -> HintStage(
            id = "INSP_TRUNK",
            softHint = "Дорожный сундук слева снизу заперт на четыре оккультных барабана — Медиуму нужно растопить изморозь на зеркале.",
            directHint = "Попросите Медиума расчистить иней в зеркале и продиктовать порядок символов: ${cfg.trunkSymbols.joinToString(" — ") { it.label }}."
        )

        !room.brassKeyPickedUp || !room.handkerchiefPickedUp -> HintStage(
            id = "INSP_TRUNK_LOOT",
            softHint = "Замок сундука уже открыт — проверьте всё, что лежит внутри.",
            directHint = "Откройте дорожный сундук и заберите оба предмета: латунный ключ и окровавленный платок."
        )

        !room.clockUnlocked -> HintStage(
            id = "INSP_CLOCK_LOCK",
            softHint = "Небольшой латунный ключ из сундука подходит к одному из предметов справа от зеркала.",
            directHint = "Выберите латунный ключ в Инвентаре и откройте им замок напольных часов."
        )

        !room.paintingShifted -> HintStage(
            id = "INSP_CLOCK_WEIGHTS",
            softHint = "Внутри часов три гири на цепях — Медиум должен остановить вихрь в часах Эха и прочесть высоты над камином.",
            directHint = "Выставите три гири на уровнях (сверху 1..5): ${cfg.weightLeft} — ${cfg.weightCenter} — ${cfg.weightRight}."
        )

        !room.studyKeyPickedUp -> HintStage(
            id = "INSP_PAINTING_SAFE",
            softHint = "После срабатывания механизма в стене над камином что-то изменилось.",
            directHint = "Откройте картину над камином, сдвиньте раму вправо и заберите Ключ от Кабинета из тайника."
        )

        else -> HintStage(
            id = "INSP_STUDY_DOOR",
            softHint = "Ключ от Кабинета у вас в руках — пора отпереть тяжёлую дверь слева от письменного стола.",
            directHint = "Выберите Ключ от Кабинета в Инвентаре, откройте дверь в Кабинет слева и поверните ключ в замочной скважине."
        )
    }

    private fun resolveMediumStage(room: GameRoom, cfg: Level1SeedConfig): HintStage = when {
        !room.tuningForkPickedUp -> HintStage(
            id = "MED_TUNING_FORK",
            softHint = "На левом краю письменного стола в Мире Эха тихо звенит металлический предмет.",
            directHint = "Подберите «Камертон Эха» слева на письменном столе в Инвентарь."
        )

        !room.deskGhostTuned -> HintStage(
            id = "MED_DESK_GHOST",
            softHint = "Волны вокруг призрака у стола сбиты в шум — нужен инструмент, настраивающий звук.",
            directHint = "Выберите «Камертон Эха» в Инвентаре, откройте призрака у стола и совместите белую и голубую волны ползунком частоты."
        )

        !room.phoneSolved -> HintStage(
            id = "MED_PHONE",
            softHint = "Теперь на дисковом телефоне в Мире Эха проявились чёткие отпечатки I → IV.",
            directHint = "Откройте телефон в Мире Эха и передайте Инспектору расположение светящихся отверстий I → IV (${cfg.phoneDigits.joinToString(" — ")})."
        )

        !room.memoryCandlePickedUp -> HintStage(
            id = "MED_MEMORY_CANDLE",
            softHint = "На кресле справа от камина в Мире Эха мерцает холодный синий огонёк.",
            directHint = "Подберите «Свечу памяти» с кресла справа в Инвентарь."
        )

        !room.mirrorSynced -> HintStage(
            id = "MED_MIRROR_SYNC",
            softHint = "В центральном зеркале застыла трещина — нужна связь с реальным миром.",
            directHint = "Откройте зеркало и коснитесь стекла одновременно с Инспектором."
        )

        !room.newspaperHeldToMirror -> HintStage(
            id = "MED_MIRROR_WAIT",
            softHint = "На стекле проступили четыре пустые печати и серп затмения — Инспектор должен поднести газету с датой ночи.",
            directHint = "Скажите Инспектору взять газету с кресла и поднести её к зеркалу во время резонанса."
        )

        !room.mirrorFrostCleared -> HintStage(
            id = "MED_MIRROR_FROST",
            softHint = "Символы на стекле скованы плотным потусторонним инеем — нужен холодный огонь.",
            directHint = "Выберите «Свечу памяти» в Инвентаре, откройте зеркало и проведите пальцем по четырём замёрзшим печатям."
        )

        !room.mirrorShardPickedUp -> HintStage(
            id = "MED_MIRROR_SHARD",
            softHint = "После таяния инея у нижней кромки зеркала блеснул отколовшийся фрагмент стекла.",
            directHint = "Откройте зеркало и заберите «Осколок Мнемозины» — он пригодится для механизма напольных часов."
        )

        !room.trunkUnlocked -> HintStage(
            id = "MED_TRUNK_SYMBOLS",
            softHint = "Теперь четыре символа в зеркале сияют чисто — продиктуйте их порядок напарнику.",
            directHint = "Продиктуйте Инспектору символы I–IV: ${cfg.trunkSymbols.joinToString(" — ") { it.label }}."
        )

        !room.clockUnlocked -> HintStage(
            id = "MED_CLOCK_WAIT",
            softHint = "Механизм напольных часов всё ещё заперт со стороны реального мира.",
            directHint = "Сообщите Инспектору, что нужно открыть напольные часы латунным ключом из сундука."
        )

        !room.clockGearsAligned -> HintStage(
            id = "MED_CLOCK_GEARS",
            softHint = "Стрелки часов Эха бешено вращаются — в центральном шпинделе не хватает зеркального регулятора.",
            directHint = "Выберите «Осколок Мнемозины» в Инвентаре, вставьте его в центр часов Эха и поверните три шестерни рисками вверх (на 12)."
        )

        !room.fireplaceGlyphsRevealed -> HintStage(
            id = "MED_DOOR_GHOST",
            softHint = "Часы остановлены! У входной двери проявился призрак, указывающий вправо.",
            directHint = "Коснитесь призрака у двери и проведите вправо по направлению его жеста к камину."
        )

        !room.paintingShifted -> HintStage(
            id = "MED_FIREPLACE_GLYPHS",
            softHint = "Над камином открылись три колонны с углями — откалибруйте отвесы, чтобы найти точные высоты.",
            directHint = "В камине проведите отвес вверх/вниз на каждой колонне, пока не вспыхнут уровни ${cfg.weightLeft} — ${cfg.weightCenter} — ${cfg.weightRight}, и передайте их Инспектору."
        )

        else -> HintStage(
            id = "MED_STUDY_WAIT",
            softHint = "Тайник за картиной открыт! Осталось дождаться, пока Инспектор отопрёт дверь в Кабинет.",
            directHint = "Сообщите Инспектору, что нужно забрать Ключ от Кабинета за сдвинутой картиной и отпереть тяжёлую дверь слева."
        )
    }
}
