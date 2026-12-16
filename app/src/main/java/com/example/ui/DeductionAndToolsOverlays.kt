package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DeductionOption
import com.example.data.GameRoom
import com.example.data.Level1Constants
import com.example.data.PlayerRole
import com.example.data.TrunkSymbol
import com.example.data.WhisperMessage
import com.example.data.WhisperSymbol
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.EchoTextPrimary
import com.example.ui.theme.EchoTextSecondary
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealCrimsonAccent
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealParchmentDark
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextOnPaper
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass

@Composable
fun GlyphNotebookOverlay(
    room: GameRoom,
    onUpdateNote: (Int, String) -> Unit,
    onClose: () -> Unit
) {
    val notes = listOf(room.glyphNote1, room.glyphNote2, room.glyphNote3, room.glyphNote4)
    val symbols = listOf(TrunkSymbol.RAVEN, TrunkSymbol.MOON, TrunkSymbol.HOURGLASS, TrunkSymbol.KEY)
    val quickTags = listOf("I • Ворон", "II • Луна", "III • Пес. часы", "IV • Ключ", "Гири: 2-4-1")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.55f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterStart
    ) {
        ComicSurface(
            backgroundColor = EchoSurface,
            borderColor = EchoCyan,
            borderWidth = 3.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .fillMaxHeight()
                .width(370.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("БЛОКНОТ ГЛИФОВ", style = MaterialTheme.typography.titleLarge, color = EchoCyan)
                        Text("Заметки Медиума об оккультных символах", style = MaterialTheme.typography.labelSmall, color = EchoTextSecondary)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("glyph_notebook_close")) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть блокнот", tint = EchoTextPrimary)
                    }
                }
                Spacer(Modifier.height(8.dp))

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    symbols.forEachIndexed { idx, symbol ->
                        var localVal by remember(notes[idx]) { mutableStateOf(notes[idx]) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TrunkSymbolCanvas(
                                symbol = symbol,
                                modifier = Modifier.size(38.dp),
                                strokeColor = EchoCyan,
                                fillColor = EchoCrimson,
                                glowColor = EchoCrimson
                            )
                            OutlinedTextField(
                                value = localVal,
                                onValueChange = {
                                    localVal = it.take(60)
                                    onUpdateNote(idx + 1, localVal)
                                },
                                label = { Text("Глиф ${idx + 1} (${symbol.label})") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = EchoTextPrimary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EchoCyan,
                                    unfocusedBorderColor = EchoTextSecondary,
                                    focusedLabelColor = EchoCyan,
                                    unfocusedLabelColor = EchoTextSecondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("glyph_note_input_${idx + 1}")
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Быстрые пометки:", style = MaterialTheme.typography.labelMedium, color = EchoTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTags.forEachIndexed { idx, tag ->
                            ComicTagChip(
                                text = tag,
                                backgroundColor = EchoBackground,
                                contentColor = EchoCyan,
                                onClick = { onUpdateNote((idx % 4) + 1, tag) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MirrorWhisperOverlay(
    role: PlayerRole,
    whispers: List<WhisperMessage>,
    onSendWhisper: (String, String) -> Unit,
    onClose: () -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(whispers.size) {
        if (whispers.isNotEmpty()) {
            listState.animateScrollToItem(whispers.size - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.52f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterEnd
    ) {
        ComicSurface(
            backgroundColor = if (isEcho) EchoSurface else RealSurface,
            borderColor = if (isEcho) EchoCyan else RealAmber,
            borderWidth = 3.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .fillMaxHeight()
                .width(380.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ШЁПОТ ЧЕРЕЗ ЗЕРКАЛО",
                            style = MaterialTheme.typography.titleLarge,
                            color = EchoCyan
                        )
                        Text(
                            text = "Текст и быстрые символы между мирами",
                            style = MaterialTheme.typography.labelSmall,
                            color = RealTextSecondary
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("whisper_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть шёпот", tint = RealTextPrimary)
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Quick occult symbol & object ping bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WhisperSymbol.entries.forEach { sym ->
                        ComicTagChip(
                            text = sym.label,
                            backgroundColor = EchoBackground,
                            contentColor = EchoCyan,
                            onClick = { onSendWhisper("Пинг: ${sym.label}", sym.code) },
                            modifier = Modifier.testTag("whisper_ping_${sym.code.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Message stream
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ComicInk.copy(alpha = 0.36f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (whispers.isEmpty()) {
                        item {
                            Text(
                                text = "Отправьте сообщение или символ — напарник услышит его сквозь трещину зеркала.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            )
                        }
                    } else {
                        items(whispers, key = { it.id.ifBlank { "${it.senderUid}_${it.text}_${it.createdAt}" } }) { msg ->
                            val fromEcho = msg.senderRole == PlayerRole.MEDIUM.name
                            val bubbleColor = if (fromEcho) EchoBackground else Color(0xFF3A281A)
                            val borderColor = if (fromEcho) EchoCyan else RealAmber
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (fromEcho == isEcho) Alignment.End else Alignment.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bubbleColor)
                                        .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = msg.senderName.ifBlank { if (fromEcho) "Эвелин" else "Грэм" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = borderColor
                                    )
                                    val pingSym = WhisperSymbol.fromCodeOrNull(msg.symbolTag)
                                    if (pingSym != null) {
                                        Text(
                                            text = "✦ СИМВОЛ: ${pingSym.label.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EchoCrimson
                                        )
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RealTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(240) },
                        placeholder = { Text("Прошептать напарнику...") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = RealTextPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EchoCyan,
                            unfocusedBorderColor = RealTextSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whisper_text_input")
                    )
                    ComicButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendWhisper(draft, "")
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        containerColor = EchoCyan,
                        contentColor = ComicInk,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.testTag("whisper_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить шёпот", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun DeductionBoardOverlay(
    room: GameRoom,
    role: PlayerRole,
    isSolo: Boolean,
    feedback: String?,
    onPickSuspect: (String) -> Unit,
    onPickItem: (String) -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    val mySuspect = if (isEcho) room.mediumSuspectPick else room.inspectorSuspectPick
    val myItem = if (isEcho) room.mediumItemPick else room.inspectorItemPick
    val myConfirmed = if (isEcho) room.mediumConfirmed else room.inspectorConfirmed

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        ComicSurface(
            backgroundColor = RealParchment,
            borderColor = ComicInk,
            borderWidth = 3.5.dp,
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Decorative crimson detective string lines behind the board
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = RealCrimsonAccent.copy(alpha = 0.32f),
                        start = Offset(size.width * 0.12f, size.height * 0.22f),
                        end = Offset(size.width * 0.88f, size.height * 0.78f),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                    drawLine(
                        color = RealCrimsonAccent.copy(alpha = 0.26f),
                        start = Offset(size.width * 0.50f, size.height * 0.14f),
                        end = Offset(size.width * 0.50f, size.height * 0.88f),
                        strokeWidth = 2.5f
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ДОСКА ДЕДУКЦИИ • СТРАНИЦА ДНЕВНИКА (ГЛАВА I)",
                                style = MaterialTheme.typography.titleLarge,
                                color = ComicInk
                            )
                            Text(
                                text = if (isSolo) {
                                    "Сопоставьте улики из Фойе и выберите верные ответы на оба вопроса"
                                } else {
                                    "Оба игрока видят доску одновременно — согласуйте ответы и подтвердите вывод!"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = RealCrimsonAccent
                            )
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("deduction_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = "Закрыть доску дедукции", tint = ComicInk)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Two side-by-side deduction questions
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DeductionQuestionColumn(
                            questionTitle = "1. Кто пытался сбежать?",
                            options = Level1Constants.SUSPECT_OPTIONS,
                            inspectorPick = room.inspectorSuspectPick,
                            mediumPick = room.mediumSuspectPick,
                            myPick = mySuspect,
                            isSolo = isSolo,
                            onSelect = onPickSuspect,
                            tagPrefix = "deduction_suspect",
                            modifier = Modifier.weight(1f)
                        )
                        DeductionQuestionColumn(
                            questionTitle = "2. Что он спрятал в сундуке?",
                            options = Level1Constants.ITEM_OPTIONS,
                            inspectorPick = room.inspectorItemPick,
                            mediumPick = room.mediumItemPick,
                            myPick = myItem,
                            isSolo = isSolo,
                            onSelect = onPickItem,
                            tagPrefix = "deduction_item",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Footer: feedback + Confirm button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = feedback ?: if (!room.isReadyForDeduction()) {
                                "Соберите улики из сундука и найдите Ключ от Кабинета в тайнике, прежде чем выносить вердикт."
                            } else {
                                "Ключ от Кабинета найден! Сопоставьте все улики и подтвердите выводы."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (feedback != null) RealCrimsonAccent else RealTextOnPaper,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )

                        ComicButton(
                            onClick = onConfirm,
                            enabled = mySuspect.isNotBlank() && myItem.isNotBlank(),
                            containerColor = if (myConfirmed && !isSolo) SuccessBrass else RealCrimsonAccent,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("deduction_confirm_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (myConfirmed && !isSolo) "Ждём напарника..." else "Подтвердить выводы",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeductionQuestionColumn(
    questionTitle: String,
    options: List<DeductionOption>,
    inspectorPick: String,
    mediumPick: String,
    myPick: String,
    isSolo: Boolean,
    onSelect: (String) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = questionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = ComicInk
        )
        options.forEach { opt ->
            val selectedByMe = myPick == opt.id
            val pinnedByInspector = inspectorPick == opt.id
            val pinnedByMedium = mediumPick == opt.id
            val shape = RoundedCornerShape(8.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(shape)
                    .background(if (selectedByMe) RealParchmentDark else Color.White.copy(alpha = 0.65f))
                    .border(
                        width = if (selectedByMe) 2.5.dp else 1.5.dp,
                        color = if (selectedByMe) RealCrimsonAccent else ComicInk,
                        shape = shape
                    )
                    .clickable { onSelect(opt.id) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("${tagPrefix}_${opt.id.lowercase()}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = opt.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ComicInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = opt.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = RealTextOnPaper.copy(alpha = 0.8f)
                    )
                }

                // Real-time role pins showing partner choice
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (pinnedByInspector) {
                        PinBadge("Грэм", RealAmber, ComicInk)
                    }
                    if (!isSolo && pinnedByMedium) {
                        PinBadge("Эвелин", EchoCyan, ComicInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun PinBadge(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, ComicInk, CircleShape)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LevelCompleteOverlay(
    onRestartSolo: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.82f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ComicSurface(
            backgroundColor = RealSurface,
            borderColor = RealAmber,
            borderWidth = 3.5.dp,
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ГЛАВА I ПРОЙДЕНА • ДВЕРЬ В КАБИНЕТ ОТКРЫТА!",
                    style = MaterialTheme.typography.labelLarge,
                    color = EchoCyan
                )
                Text(
                    text = "Тайна Фойе раскрыта",
                    style = MaterialTheme.typography.displayMedium,
                    color = RealAmber,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Дворецкий Генрих Вуд пытался бежать в ночь затмения и спрятал в дорожном сундуке латунный ключ от часов и окровавленный платок со своими инициалами «Г.В.». Ключ из тайника за картиной отпирает массивную дверь — впереди Кабинет лорда Блэквуда.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = RealTextPrimary,
                    textAlign = TextAlign.Center
                )

                // Roadmap preview for upcoming rooms 2-5
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Level1Constants.UPCOMING_CHAPTERS.forEach { chapter ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(RealBackground)
                                .border(1.5.dp, ComicInk, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = chapter,
                                style = MaterialTheme.typography.labelSmall,
                                color = RealTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ComicButton(
                        onClick = onRestartSolo,
                        containerColor = EchoSurface,
                        contentColor = EchoCyan,
                        borderColor = EchoCyan,
                        modifier = Modifier.testTag("level_complete_replay_button")
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Пройти Фойе заново", style = MaterialTheme.typography.labelLarge)
                    }
                    ComicButton(
                        onClick = onReturnToTitle,
                        containerColor = RealAmber,
                        contentColor = ComicInk,
                        modifier = Modifier.testTag("level_complete_menu_button")
                    ) {
                        Text("В главное меню", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
