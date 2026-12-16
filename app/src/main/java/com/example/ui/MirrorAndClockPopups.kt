package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.GameRoom
import com.example.data.InventoryItem
import com.example.data.Level1Constants
import com.example.data.PlayerRole
import com.example.data.TrunkSymbol
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.EchoTextPrimary
import com.example.ui.theme.EchoTextSecondary
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MirrorSyncPopup(
    room: GameRoom,
    role: PlayerRole,
    isSolo: Boolean,
    onTogglePresence: (Boolean) -> Unit,
    onSoloSync: () -> Unit,
    onHoldNewspaper: () -> Unit,
    onClose: () -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    val myPresent = if (isEcho) room.mediumAtMirror else room.inspectorAtMirror
    val partnerPresent = if (isEcho) room.inspectorAtMirror else room.mediumAtMirror
    val synced = room.isMirrorBothPresent() || room.mirrorSynced

    ComicPopupFrame(
        title = "Зеркало Мнемозины • Точка синхронизации",
        subtitle = if (synced) {
            "Резонанс установлен — два мира соприкоснулись!"
        } else {
            "Инспектор и Медиум должны одновременно коснуться стекла"
        },
        isEcho = isEcho,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Mirror Glass Visual (Real reflection vs Echo 4 crimson symbols)
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .height(215.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isEcho) EchoBackground else Color(0xFF28323B))
                    .border(
                        width = 3.5.dp,
                        color = if (synced) (if (isEcho) EchoCyan else RealAmber) else ComicInk,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isEcho) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (room.newspaperHeldToMirror) {
                                "ГАЗЕТА ОТРАЖЕНА В ЗЕРКАЛЕ"
                            } else if (synced) {
                                "СТЕКЛО ВИБРИРУЕТ — СЛЫШЕН ГОЛОС ЭВЕЛИН"
                            } else {
                                "ТРЕСНУТОЕ СТАРИННОЕ ЗЕРКАЛО"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (synced) RealAmber else RealTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (room.newspaperHeldToMirror) {
                            InventoryItemArt(item = InventoryItem.NEWSPAPER, modifier = Modifier.size(64.dp))
                            Text(
                                text = "«14 НОЯБРЯ 1924 • ЛУННОЕ ЗАТМЕНИЕ»\nМедиум теперь видит верный порядок 4 символов для дорожного сундука!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealParchment,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "Сквозь мутную амальгаму проступает холодный бирюзовый отблеск из Мира Эха.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Medium sees the 4 crimson occult symbols (flipped & unnumbered before newspaper; aligned I-IV after!)
                    val displaySymbols = if (room.newspaperHeldToMirror) {
                        Level1Constants.TRUNK_SOLUTION
                    } else {
                        listOf(TrunkSymbol.KEY, TrunkSymbol.HOURGLASS, TrunkSymbol.MOON, TrunkSymbol.RAVEN)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (room.newspaperHeldToMirror) {
                                "ПОРЯДОК СИМВОЛОВ ДЛЯ СУНДУКА:"
                            } else {
                                "4 ПЕРЕВЁРНУТЫХ АЛЫХ СИМВОЛА (НУЖНА ГАЗЕТА)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (room.newspaperHeldToMirror) EchoCyan else EchoCrimson,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            displaySymbols.forEachIndexed { idx, sym ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (room.newspaperHeldToMirror) {
                                            listOf("I", "II", "III", "IV")[idx]
                                        } else "?",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (room.newspaperHeldToMirror) EchoCyan else EchoCrimson
                                    )
                                    TrunkSymbolCanvas(
                                        symbol = sym,
                                        modifier = Modifier.size(56.dp),
                                        strokeColor = if (room.newspaperHeldToMirror) EchoCyan else EchoCrimson,
                                        fillColor = EchoCrimson.copy(alpha = 0.85f),
                                        glowColor = EchoCrimson,
                                        flippedHorizontally = !room.newspaperHeldToMirror
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Right: Sync Presence Badges & Action Controls
            Column(
                modifier = Modifier.weight(0.9f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SyncPresenceRow(
                    label = "Инспектор Грэм",
                    active = room.inspectorAtMirror || room.mirrorSynced,
                    activeColor = RealAmber
                )
                SyncPresenceRow(
                    label = "Медиум Эвелин",
                    active = room.mediumAtMirror || room.mirrorSynced,
                    activeColor = EchoCyan
                )

                if (!synced) {
                    ComicButton(
                        onClick = { onTogglePresence(!myPresent) },
                        containerColor = if (myPresent) SuccessBrass else (if (isEcho) EchoCyan else RealAmber),
                        contentColor = ComicInk,
                        modifier = Modifier.fillMaxWidth().testTag("mirror_touch_button")
                    ) {
                        Icon(Icons.Default.PanTool, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (myPresent) "Ладонь на стекле (ждём...)" else "Коснуться зеркала",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (isSolo) {
                        ComicButton(
                            onClick = onSoloSync,
                            containerColor = EchoSurface,
                            contentColor = EchoCyan,
                            borderColor = EchoCyan,
                            modifier = Modifier.fillMaxWidth().testTag("mirror_solo_sync_button")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Синхронизировать (соло)", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (!isEcho && !room.newspaperHeldToMirror) {
                    ComicButton(
                        onClick = onHoldNewspaper,
                        enabled = synced && room.newspaperPickedUp,
                        containerColor = RealAmber,
                        contentColor = ComicInk,
                        modifier = Modifier.fillMaxWidth().testTag("mirror_hold_newspaper_button")
                    ) {
                        Text(
                            text = if (!room.newspaperPickedUp) {
                                "Нужна газета с кресла"
                            } else {
                                "Поднести газету к стеклу"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (isEcho && !room.newspaperHeldToMirror && synced) {
                    Text(
                        text = "Резонанс активен! Скажите Инспектору поднести газету с датой затмения к зеркалу.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncPresenceRow(label: String, active: Boolean, activeColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ComicInk.copy(alpha = 0.45f))
            .border(1.5.dp, if (active) activeColor else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = RealTextPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else Color.Gray)
            )
            Text(
                text = if (active) "У зеркала" else "Нет",
                style = MaterialTheme.typography.labelMedium,
                color = if (active) activeColor else RealTextSecondary
            )
        }
    }
}

@Composable
fun GrandfatherClockPopup(
    room: GameRoom,
    isEcho: Boolean,
    onUnlockClock: () -> Unit,
    onAdjustWeights: (Int, Int, Int) -> Unit,
    onClose: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "clock_popup_spin")
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "clock_hand_spin"
    )

    ComicPopupFrame(
        title = if (isEcho) "Напольные часы (Мир Эха)" else "Напольные часы с гирями",
        subtitle = when {
            isEcho -> "Стрелки хаотично вращаются — часы связаны с призраком у двери и камином"
            !room.clockUnlocked -> "Стеклянная дверца закрыта на небольшой латунный навесной замок"
            room.paintingShifted -> "Механизм сработал! Картина над камином сдвинулась."
            else -> "Выставьте 3 латунные гири по высоте (уровни 1–5) по подсказке Медиума"
        },
        isEcho = isEcho,
        onClose = onClose
    ) {
        if (isEcho) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(EchoBackground)
                        .border(3.dp, EchoCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension * 0.45f
                        for (i in 0 until 12) {
                            val a = i * 30.0 * PI / 180.0
                            drawLine(
                                EchoCyan.copy(alpha = 0.6f),
                                Offset(cx + (cos(a) * r * 0.82f).toFloat(), cy + (sin(a) * r * 0.82f).toFloat()),
                                Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                                strokeWidth = 3f
                            )
                        }
                        val a1 = spin * PI / 180.0
                        val a2 = -spin * 1.7 * PI / 180.0
                        drawLine(EchoCyan, Offset(cx, cy), Offset(cx + (cos(a1) * r * 0.78f).toFloat(), cy + (sin(a1) * r * 0.78f).toFloat()), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(EchoCrimson, Offset(cx, cy), Offset(cx + (cos(a2) * r * 0.56f).toFloat(), cy + (sin(a2) * r * 0.56f).toFloat()), strokeWidth = 4f, cap = StrokeCap.Round)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (room.clockUnlocked) {
                            "Инспектор отпер дверцу часов! Срочно осмотрите Призрака у входной двери — он указывает на камин!"
                        } else {
                            "Бешеное вращение стрелок привлекает внимание к этим часам. Пусть Инспектор откроет навесной замок латунным ключом из сундука."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = EchoTextPrimary
                    )
                }
            }
        } else if (!room.clockUnlocked) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = RealAmber, modifier = Modifier.size(56.dp))
                Text(
                    text = if (room.brassKeyPickedUp) {
                        "У вас есть Латунный ключ из дорожного сундука! Отоприте дверцу часов."
                    } else {
                        "Дверца заперта. Найдите латунный ключ в дорожном сундуке."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = RealTextPrimary,
                    textAlign = TextAlign.Center
                )
                ComicButton(
                    onClick = onUnlockClock,
                    enabled = room.brassKeyPickedUp,
                    containerColor = RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("unlock_clock_button")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Открыть латунным ключом", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            // 3 movable brass weights on chains (levels 1 = top .. 5 = bottom)
            val left = room.clockWeightLeft.toInt().coerceIn(1, 5)
            val center = room.clockWeightCenter.toInt().coerceIn(1, 5)
            val right = room.clockWeightRight.toInt().coerceIn(1, 5)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClockWeightColumn(
                    label = "ЛЕВАЯ",
                    level = left,
                    solved = room.paintingShifted,
                    onUp = { onAdjustWeights(left - 1, center, right) },
                    onDown = { onAdjustWeights(left + 1, center, right) },
                    tagPrefix = "weight_left"
                )
                ClockWeightColumn(
                    label = "ЦЕНТР",
                    level = center,
                    solved = room.paintingShifted,
                    onUp = { onAdjustWeights(left, center - 1, right) },
                    onDown = { onAdjustWeights(left, center + 1, right) },
                    tagPrefix = "weight_center"
                )
                ClockWeightColumn(
                    label = "ПРАВАЯ",
                    level = right,
                    solved = room.paintingShifted,
                    onUp = { onAdjustWeights(left, center, right - 1) },
                    onDown = { onAdjustWeights(left, center, right + 1) },
                    tagPrefix = "weight_right"
                )
            }
        }
    }
}

@Composable
private fun ClockWeightColumn(
    label: String,
    level: Int,
    solved: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    tagPrefix: String
) {
    val romanLevels = listOf("I", "II", "III", "IV", "V")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$label • ${romanLevels[(level - 1).coerceIn(0, 4)]}",
            style = MaterialTheme.typography.labelLarge,
            color = if (solved) SuccessBrass else RealAmber
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onUp,
                    enabled = !solved && level > 1,
                    modifier = Modifier.testTag("${tagPrefix}_up")
                ) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Поднять гирю $label", tint = RealAmber)
                }
                IconButton(
                    onClick = onDown,
                    enabled = !solved && level < 5,
                    modifier = Modifier.testTag("${tagPrefix}_down")
                ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Опустить гирю $label", tint = RealAmber)
                }
            }
            // Visual chain & brass cylinder weight across 5 notched height marks
            Box(
                modifier = Modifier
                    .size(width = 66.dp, height = 160.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RealBackground)
                    .border(2.5.dp, ComicInk, RoundedCornerShape(8.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    // 5 height notch lines
                    for (n in 1..5) {
                        val y = size.height * (0.14f + (n - 1) * 0.18f)
                        drawLine(
                            color = RealTextSecondary.copy(alpha = 0.35f),
                            start = Offset(8f, y),
                            end = Offset(size.width - 8f, y),
                            strokeWidth = 2f
                        )
                    }
                    val weightY = size.height * (0.14f + (level - 1) * 0.18f)
                    // Chain from top to weight
                    drawLine(
                        color = RealAmber.copy(alpha = 0.8f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, weightY),
                        strokeWidth = 4f
                    )
                    // Brass cylinder weight
                    drawRoundRect(
                        color = if (solved) SuccessBrass else RealAmber,
                        topLeft = Offset(cx - 16f, weightY - 12f),
                        size = androidx.compose.ui.geometry.Size(32f, 34f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(cx - 16f, weightY - 12f),
                        size = androidx.compose.ui.geometry.Size(32f, 34f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                        style = Stroke(3f)
                    )
                }
            }
        }
    }
}

@Composable
fun DoorGhostPopup(
    room: GameRoom,
    onTriggerGlyphs: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Призрак у входной двери",
        subtitle = "Реакция в реальном времени на открытие напольных часов",
        isEcho = true,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (room.fireplaceGlyphsRevealed) {
                    "Призрак застыл, вытянув руку прямо к камину! Осмотрите стену у камина — там вспыхнули 3 алых глифа высоты."
                } else {
                    "Едва Инспектор отпер замок напольных часов, у запертой двери проявился тревожный силуэт. Он медленно оборачивается к вам..."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = EchoTextPrimary,
                textAlign = TextAlign.Center
            )
            if (!room.fireplaceGlyphsRevealed) {
                ComicButton(
                    onClick = onTriggerGlyphs,
                    containerColor = EchoCyan,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("door_ghost_follow_gaze_button")
                ) {
                    Text("Проследить за жестом призрака →", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun FireplaceGlyphsPopup(
    room: GameRoom,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Стена над камином (Мир Эха)",
        subtitle = if (room.fireplaceGlyphsRevealed) {
            "3 пылающих алых глифа высоты для гирь в напольных часах"
        } else {
            "Обычная сажа и холодный пепел — следов пока не видно"
        },
        isEcho = true,
        onClose = onClose
    ) {
        if (!room.fireplaceGlyphsRevealed) {
            Text(
                text = "В очаге мелькают слабые искры, но глифы ещё не проявились. Дождитесь, пока Инспектор отопрёт напольные часы, и обратитесь к Призраку у входной двери.",
                style = MaterialTheme.typography.bodyLarge,
                color = EchoTextSecondary,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val glyphs = listOf(
                        Pair("I", Level1Constants.WEIGHT_LEFT_TARGET),
                        Pair("II", Level1Constants.WEIGHT_CENTER_TARGET),
                        Pair("III", Level1Constants.WEIGHT_RIGHT_TARGET)
                    )
                    glyphs.forEach { (numeral, level) ->
                        ComicSurface(
                            backgroundColor = EchoBackground,
                            borderColor = EchoCrimson,
                            borderWidth = 2.5.dp,
                            cornerRadius = 10.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(numeral, style = MaterialTheme.typography.labelLarge, color = EchoCyan)
                                HeightGlyphCanvas(
                                    activeLevel = level,
                                    modifier = Modifier.size(width = 84.dp, height = 128.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Посчитайте на каком из пяти делений сверху горит метка каждого глифа — и передайте Инспектору положение для трёх гирь.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoTextPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PaintingSafePopup(
    room: GameRoom,
    onPickupStudyKey: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = if (room.paintingShifted) "Тайник за картиной" else "Картина над камином",
        subtitle = if (room.paintingShifted) {
            "Потайная ниша в стене открыта!"
        } else {
            "Тяжёлая рама намертво закреплена скрытым механизмом"
        },
        isEcho = false,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!room.paintingShifted) {
                Text(
                    text = "Вы ощупываете резную раму пейзажа — за полотном явно слышится пустота, но сдвинуть её силой невозможно. Похоже, замок связан с противовесом напольных часов.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = RealTextPrimary,
                    textAlign = TextAlign.Center
                )
            } else {
                InventoryItemArt(item = InventoryItem.STUDY_KEY, modifier = Modifier.size(72.dp))
                Text(
                    text = if (room.studyKeyPickedUp) {
                        "Тайник пуст. Ключ от Кабинета уже у вас — пройдите к двери в Кабинет или откройте Доску дедукции!"
                    } else {
                        "В нише лежит массивный старинный Ключ от Кабинета лорда Блэквуда!"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = RealTextPrimary,
                    textAlign = TextAlign.Center
                )
                if (!room.studyKeyPickedUp) {
                    ComicButton(
                        onClick = onPickupStudyKey,
                        containerColor = RealAmber,
                        contentColor = ComicInk,
                        modifier = Modifier.testTag("pickup_study_key_button")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Забрать Ключ от Кабинета", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun FrontDoorPopup(onClose: () -> Unit) {
    ComicPopupFrame(
        title = "Входная дверь с цепями",
        subtitle = "За витражами бушует ледяной ноябрьский буран",
        isEcho = false,
        onClose = onClose
    ) {
        Text(
            text = "Массивные дубовые створки опутаны тяжёлой железной цепью и заперты на амбарный замок изнутри. Кто-то намеренно отрезал путь к бегству, когда раздался выстрел. Выбраться через парадный вход невозможно — нужно идти вглубь особняка, в Кабинет лорда.",
            style = MaterialTheme.typography.bodyLarge,
            color = RealTextPrimary,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
fun StudyDoorPopup(
    room: GameRoom,
    onOpenDeduction: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Проход вглубь особняка (Кабинет)",
        subtitle = "Финал Уровня I «Фойе»",
        isEcho = false,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val ready = room.isReadyForDeduction()
            Text(
                text = if (ready) {
                    "У вас есть Ключ от Кабинета и ключевая улика — окровавленный платок «Г.В.». Перед тем как открыть дверь, заполните вместе с Медиумом Доску дедукции!"
                } else {
                    "Дверь в Кабинет заперта. Чтобы открыть её и перейти на 2-й уровень, найдите ключевые улики в сундуке и достаньте Ключ от Кабинета из тайника за картиной."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = RealTextPrimary,
                textAlign = TextAlign.Center
            )
            ComicButton(
                onClick = onOpenDeduction,
                containerColor = if (ready) RealAmber else RealBackground,
                contentColor = if (ready) ComicInk else RealTextPrimary,
                borderColor = RealAmber,
                modifier = Modifier.testTag("study_door_open_deduction_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Открыть Доску дедукции", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
