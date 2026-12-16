package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameRoom
import com.example.data.HotspotId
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
import com.example.ui.theme.RealCrimsonAccent
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealParchmentDark
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextOnPaper
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass
import com.example.viewmodel.GameViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ComicPopupFrame(
    title: String,
    subtitle: String,
    isEcho: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bg = if (isEcho) EchoSurface else RealSurface
    val accent = if (isEcho) EchoCyan else RealAmber

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onClose)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.78f))
        ) {
            ComicSurface(
                backgroundColor = bg,
                borderColor = ComicInk,
                borderWidth = 3.5.dp,
                cornerRadius = 14.dp,
                modifier = modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(0.88f)
                    .clickable(enabled = false, onClick = {}) // Intercept outside dismiss
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = accent
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isEcho) EchoTextSecondary else RealTextSecondary
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("popup_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Закрыть окно",
                                tint = if (isEcho) EchoTextPrimary else RealTextPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    content()
                }
            }
        }
    }
}

@Composable
fun FoyerPopupRouter(
    hotspotId: HotspotId,
    room: GameRoom,
    role: PlayerRole,
    isSolo: Boolean,
    selectedItem: InventoryItem?,
    trunkReels: List<TrunkSymbol>,
    echoPlaying: Boolean,
    echoSubtitle: String?,
    viewModel: GameViewModel
) {
    when (hotspotId) {
        HotspotId.GUESTBOOK -> GuestbookPopup(
            room = room,
            hasPencil = room.pencilPickedUp,
            pencilSelected = selectedItem == InventoryItem.PENCIL,
            onSelectPencil = { viewModel.selectInventoryItem(InventoryItem.PENCIL) },
            onRubComplete = { viewModel.completeGuestbookRubbing() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.ROTARY_PHONE -> RotaryPhonePopup(
            room = room,
            isEcho = role == PlayerRole.MEDIUM,
            onDigitSound = { viewModel.playPhoneDialDigitSound(it) },
            onSubmitDigits = { viewModel.submitPhoneDial(it) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.DESK_GHOST -> DeskGhostPopup(
            room = room,
            echoPlaying = echoPlaying,
            echoSubtitle = echoSubtitle,
            onPlayEcho = { viewModel.triggerDeskGhostEcho() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.NEWSPAPER -> NewspaperPopup(
            room = room,
            onPickup = {
                viewModel.pickupNewspaper()
                viewModel.closePopup()
            },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.TRUNK -> TrunkPopup(
            room = room,
            reels = trunkReels,
            onCycleReel = { viewModel.cycleTrunkReel(it) },
            onAttemptUnlock = { viewModel.attemptTrunkUnlock(it) },
            onPickupBrassKey = { viewModel.pickupBrassKey() },
            onPickupHandkerchief = { viewModel.pickupHandkerchief() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.MIRROR -> MirrorSyncPopup(
            room = room,
            role = role,
            isSolo = isSolo,
            onTogglePresence = { viewModel.setMirrorPresence(it) },
            onSoloSync = { viewModel.triggerSoloMirrorSync() },
            onHoldNewspaper = { viewModel.holdNewspaperToMirror() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.GRANDFATHER_CLOCK -> GrandfatherClockPopup(
            room = room,
            isEcho = role == PlayerRole.MEDIUM,
            onUnlockClock = { viewModel.unlockClockWithBrassKey() },
            onAdjustWeights = { l, c, r -> viewModel.adjustClockWeights(l, c, r) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.DOOR_GHOST -> DoorGhostPopup(
            room = room,
            onTriggerGlyphs = { viewModel.interactWithDoorGhost() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.FIREPLACE_GLYPHS -> FireplaceGlyphsPopup(
            room = room,
            onClose = { viewModel.closePopup() }
        )

        HotspotId.PAINTING -> PaintingSafePopup(
            room = room,
            onPickupStudyKey = { viewModel.pickupStudyKey() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.FRONT_DOOR -> FrontDoorPopup(
            onClose = { viewModel.closePopup() }
        )

        HotspotId.STUDY_DOOR -> StudyDoorPopup(
            room = room,
            onOpenDeduction = { viewModel.openDeductionBoard() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.PENCIL -> viewModel.closePopup()
    }
}

@Composable
private fun GuestbookPopup(
    room: GameRoom,
    hasPencil: Boolean,
    pencilSelected: Boolean,
    onSelectPencil: () -> Unit,
    onRubComplete: () -> Unit,
    onClose: () -> Unit
) {
    var rubProgress by remember(room.guestbookRubbed) {
        mutableFloatStateOf(if (room.guestbookRubbed) 1f else 0f)
    }
    val strokes = remember { mutableStateListOf<Offset>() }

    LaunchedEffect(rubProgress) {
        if (rubProgress >= 1f && !room.guestbookRubbed) {
            onRubComplete()
        }
    }

    ComicPopupFrame(
        title = "Гостевой журнал • 14 ноября 1924",
        subtitle = "На странице видны глубокие продавленные следы от вырванного листа",
        isEcho = false,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Parchment interactive rub canvas
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .height(210.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RealParchment)
                    .border(3.dp, ComicInk, RoundedCornerShape(8.dp))
                    .testTag("guestbook_rub_canvas")
                    .pointerInput(hasPencil, pencilSelected, room.guestbookRubbed) {
                        detectDragGestures { change, _ ->
                            if (hasPencil && pencilSelected && !room.guestbookRubbed) {
                                change.consume()
                                strokes.add(change.position)
                                rubProgress = (rubProgress + 0.025f).coerceAtMost(1f)
                            }
                        }
                    }
            ) {
                // Vintage notebook ruling lines + graphite hatching strokes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (i in 1..6) {
                        val y = size.height * (i / 7f)
                        drawLine(
                            color = Color(0xFF9E8D70).copy(alpha = 0.45f),
                            start = Offset(16f, y),
                            end = Offset(size.width - 16f, y),
                            strokeWidth = 1.5f
                        )
                    }
                    // Draw user graphite strokes
                    for (i in 1 until strokes.size) {
                        val prev = strokes[i - 1]
                        val curr = strokes[i]
                        if ((curr - prev).getDistance() < 80f) {
                            drawLine(
                                color = Color(0xFF3A3530).copy(alpha = 0.35f),
                                start = prev,
                                end = curr,
                                strokeWidth = 18f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ГОСТИ УЖИНА В ЗАТМЕНИЕ:\nВ. Вейн • Е. Кроу • Г. Вуд • М. Штерн",
                        style = MaterialTheme.typography.labelMedium,
                        color = RealTextOnPaper.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    val revealAlpha = (0.07f + rubProgress * 0.93f).coerceIn(0.07f, 1f)
                    Text(
                        text = "СРОЧНЫЙ НОМЕР:",
                        style = MaterialTheme.typography.labelLarge,
                        color = RealCrimsonAccent.copy(alpha = revealAlpha)
                    )
                    Text(
                        text = "4 — 7 — 2 — 9",
                        style = MaterialTheme.typography.displayMedium,
                        color = ComicInk.copy(alpha = revealAlpha)
                    )
                    if (rubProgress >= 0.95f) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "«Цифры на диске стёрты — сверься по Эху!»",
                            style = MaterialTheme.typography.labelMedium,
                            color = RealCrimsonAccent
                        )
                    }
                }
            }

            // Right instructions & pencil tool action
            Column(
                modifier = Modifier.weight(0.8f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        room.guestbookRubbed -> "Продавленная запись полностью проявлена! Наберите 4-7-2-9 на дисковом телефоне (узнайте у Медиума, где светятся отпечатки)."
                        !hasPencil -> "Чтобы проявить продавленный след, сначала подберите графитовый карандаш, лежащий на столе слева от журнала."
                        !pencilSelected -> "Выберите карандаш в инвентаре (или нажмите кнопку ниже) и поводите пальцем по странице."
                        else -> "Водите пальцем по листу, заштриховывая продавленный след карандашом!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealTextPrimary
                )

                LinearProgressIndicator(
                    progress = { rubProgress },
                    color = RealAmber,
                    trackColor = RealBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )

                if (hasPencil && !pencilSelected && !room.guestbookRubbed) {
                    ComicButton(
                        onClick = onSelectPencil,
                        containerColor = RealAmber,
                        contentColor = ComicInk,
                        modifier = Modifier.fillMaxWidth().testTag("guestbook_equip_pencil")
                    ) {
                        Text("Взять карандаш в руку", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Accessibility helper button in case user taps instead of dragging
                if (hasPencil && pencilSelected && !room.guestbookRubbed) {
                    ComicButton(
                        onClick = { rubProgress = (rubProgress + 0.35f).coerceAtMost(1f) },
                        containerColor = RealParchmentDark,
                        contentColor = ComicInk,
                        modifier = Modifier.fillMaxWidth().testTag("guestbook_rub_tap_button")
                    ) {
                        Text("Заштриховать сильнее", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun RotaryPhonePopup(
    room: GameRoom,
    isEcho: Boolean,
    onDigitSound: (Int) -> Unit,
    onSubmitDigits: (List<Int>) -> Boolean,
    onClose: () -> Unit
) {
    val dialedDigits = remember { mutableStateListOf<Int>() }
    var lastDialedAngle by remember { mutableFloatStateOf(0f) }
    val animatedWheelAngle by animateFloatAsState(
        targetValue = lastDialedAngle,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f),
        label = "rotary_wheel_spin"
    )
    val dialOrder = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)
    // Echo World glowing fingerprint order on holes 4 -> I, 7 -> II, 2 -> III, 9 -> IV
    val echoFingerprints = mapOf(4 to "I", 7 to "II", 2 to "III", 9 to "IV")

    ComicPopupFrame(
        title = if (isEcho) "Дисковый телефон (Мир Эха)" else "Старинный дисковый телефон",
        subtitle = if (isEcho) {
            "Диск застыл в Мире Эха — присмотритесь к светящимся отпечаткам пальцев призрака"
        } else {
            "Цифры на старом диске почти полностью стёрлись от времени"
        },
        isEcho = isEcho,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular comic rotary dial
            Box(
                modifier = Modifier.size(218.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.46f
                    // Phone housing
                    drawCircle(
                        color = if (isEcho) Color(0xFF102530) else Color(0xFF231D1A),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = ComicInk,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(6f)
                    )
                    // Inner brass/teal plate
                    drawCircle(
                        color = if (isEcho) Color(0xFF1A3A48) else RealParchmentDark,
                        radius = r * 0.36f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = ComicInk,
                        radius = r * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(4f)
                    )
                    // Finger stop hook at bottom-right
                    drawLine(
                        color = if (isEcho) EchoCyan else RealAmber,
                        start = Offset(cx + r * 0.65f, cy + r * 0.42f),
                        end = Offset(cx + r * 0.96f, cy + r * 0.56f),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }

                // 10 interactive finger holes arranged around the rotary wheel
                val radiusDp = 72.dp
                dialOrder.forEachIndexed { idx, digit ->
                    // Angles arranged like a real rotary dial: 1 at top-right (-55°), counterclockwise to 0 at bottom (115°)
                    val angleDeg = -55f - idx * 25.5f + (animatedWheelAngle * 0.08f)
                    val angleRad = angleDeg * PI / 180.0
                    val xOff = (cos(angleRad) * radiusDp.value).dp
                    val yOff = (sin(angleRad) * radiusDp.value).dp
                    val echoOrder = echoFingerprints[digit]
                    val isStartMark = digit == 1

                    Box(
                        modifier = Modifier
                            .offset(x = xOff, y = yOff)
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isEcho && echoOrder != null -> EchoCyan.copy(alpha = 0.28f)
                                    isEcho -> EchoBackground.copy(alpha = 0.8f)
                                    else -> RealParchment.copy(alpha = 0.92f)
                                }
                            )
                            .border(
                                width = if (isEcho && echoOrder != null) 2.5.dp else 2.dp,
                                color = if (isEcho && echoOrder != null) EchoCyan else ComicInk,
                                shape = CircleShape
                            )
                            .testTag("phone_hole_$digit")
                            .clickable(enabled = !isEcho && !room.phoneSolved) {
                                onDigitSound(digit)
                                lastDialedAngle += 36f
                                if (dialedDigits.size < 4) {
                                    dialedDigits.add(digit)
                                    if (dialedDigits.size == 4) {
                                        val ok = onSubmitDigits(dialedDigits.toList())
                                        if (!ok) {
                                            dialedDigits.clear()
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEcho) {
                            Text(
                                text = echoOrder ?: "•",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (echoOrder != null) EchoCyan else EchoTextSecondary
                            )
                        } else {
                            Text(
                                text = if (isStartMark) "1" else "·",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isStartMark) ComicInk.copy(alpha = 0.7f) else ComicInk.copy(alpha = 0.35f)
                            )
                        }
                    }
                }

                // Center emblem text
                Text(
                    text = if (isEcho) "ЭХО" else "1924",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEcho) EchoCyan else ComicInk
                )
            }

            // Right panel: status & controls (NO plain-text cheat-sheet!)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isEcho) {
                    Text(
                        text = "На четырёх отверстиях диска всё ещё светятся свежие призрачные отпечатки пальцев (I → IV).",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EchoTextPrimary
                    )
                    Text(
                        text = "Опишите Инспектору их точное расположение по кругу относительно металлического упора справа внизу — на реальном телефоне цифры стёрты.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoTextSecondary
                    )
                } else {
                    if (room.phoneSolved) {
                        ComicSurface(
                            backgroundColor = SuccessBrass.copy(alpha = 0.2f),
                            borderColor = SuccessBrass,
                            borderWidth = 2.dp
                        ) {
                            Text(
                                text = "Звонок соединён! Из трубки доносится гулкий бой напольных часов — нить ведёт к часам и сундуку.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Набранная последовательность:",
                            style = MaterialTheme.typography.labelLarge,
                            color = RealAmber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (i in 0 until 4) {
                                val hasDigit = i < dialedDigits.size
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(RealParchment)
                                        .border(2.dp, ComicInk, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (hasDigit) "•" else "_",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = ComicInk
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Нажмите на 4 отверстия диска в нужном порядке. Заштрихованный журнал и отпечатки в Мире Эха помогут не ошибиться.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RealTextSecondary
                        )
                        ComicButton(
                            onClick = { dialedDigits.clear() },
                            containerColor = RealBackground,
                            contentColor = RealTextPrimary,
                            borderColor = RealAmber,
                            modifier = Modifier.testTag("phone_reset_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Сбросить набор", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeskGhostPopup(
    room: GameRoom,
    echoPlaying: Boolean,
    echoSubtitle: String?,
    onPlayEcho: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Призрак у телефона (Мир Эха)",
        subtitle = "Силуэт мужчины в пальто и шляпе, судорожно прижимающего трубку к уху",
        isEcho = true,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Spectral comic portrait silhouette
            Box(
                modifier = Modifier
                    .size(width = 160.dp, height = 190.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EchoBackground)
                    .border(2.5.dp, EchoCyan, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val w = size.width
                    val h = size.height
                    // Fedora hat + trenchcoat silhouette
                    val body = Path().apply {
                        moveTo(w * 0.24f, h * 0.96f)
                        lineTo(w * 0.30f, h * 0.44f)
                        lineTo(w * 0.70f, h * 0.44f)
                        lineTo(w * 0.78f, h * 0.96f)
                        close()
                    }
                    drawPath(body, EchoCyan.copy(alpha = 0.22f))
                    drawPath(body, EchoCyan, style = Stroke(3.5f))
                    // Head
                    drawCircle(EchoCyan.copy(alpha = 0.26f), radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.30f))
                    drawCircle(EchoCyan, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.30f), style = Stroke(3f))
                    // Fedora brim & crown
                    drawLine(EchoCyan, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.22f), strokeWidth = 5f, cap = StrokeCap.Round)
                    val crown = Path().apply {
                        moveTo(w * 0.32f, h * 0.22f)
                        lineTo(w * 0.38f, h * 0.08f)
                        lineTo(w * 0.62f, h * 0.08f)
                        lineTo(w * 0.68f, h * 0.22f)
                    }
                    drawPath(crown, EchoCyan.copy(alpha = 0.3f))
                    drawPath(crown, EchoCyan, style = Stroke(3f))
                    // Glowing phone handset
                    drawLine(EchoCrimson, Offset(w * 0.30f, h * 0.28f), Offset(w * 0.34f, h * 0.46f), strokeWidth = 7f, cap = StrokeCap.Round)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (echoPlaying && echoSubtitle != null) {
                        echoSubtitle
                    } else if (room.ghostAudioPlayed) {
                        "Расшифровка эха:\n«...Он запер двери изнутри... ключ и платок спрятаны в сундуке... набираю код на диске... слышишь бой часов?..»"
                    } else {
                        "Вокруг силуэта вибрирует остаточный звуковой след последних 30 минут перед убийством."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (echoPlaying) EchoCyan else EchoTextPrimary
                )

                ComicButton(
                    onClick = onPlayEcho,
                    enabled = !echoPlaying,
                    containerColor = EchoCyan,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("play_ghost_echo_button")
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (echoPlaying) "Воспроизведение эха (5 сек)..." else "Прослушать аудио-эхо (5 сек)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun NewspaperPopup(
    room: GameRoom,
    onPickup: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Газета «Вестник Блэквуда»",
        subtitle = "Свежий номер, оставленный на кожаном кресле",
        isEcho = false,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(RealParchment)
                .border(3.dp, ComicInk, RoundedCornerShape(8.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("№ 418 • ГОРНЫЙ ВЫПУСК", style = MaterialTheme.typography.labelMedium, color = RealTextOnPaper)
                Text("14 НОЯБРЯ 1924 ГОДА", style = MaterialTheme.typography.labelLarge, color = RealCrimsonAccent)
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(ComicInk))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "РЕДКОЕ ЛУННОЕ ЗАТМЕНИЕ НАД БЛЭКВУД-ХОЛЛОМ",
                style = MaterialTheme.typography.headlineMedium,
                color = ComicInk
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Сегодня ровно в полночь багровое затмение накроет горную долину. По старинной легенде антикваров, «Зеркало Мнемозины» в ночь затмения выворачивает скрытые знаки наизнанку — лишь поднеся к треснутому стеклу печатный лист с датой затмения, пока с другой стороны кто-то касается амальгамы, можно увидеть их истинный порядок.",
                style = MaterialTheme.typography.bodyMedium,
                color = RealTextOnPaper
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Светская хроника: на закрытый ужин в Блэквуд-Холл прибыли племянник лорда Виктор Вейн, графиня Елена Кроу, доктор Маркус Штерн; хозяйством руководит старший дворецкий Генрих Вуд.",
                style = MaterialTheme.typography.labelMedium,
                color = RealCrimsonAccent
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (!room.newspaperPickedUp) {
                ComicButton(
                    onClick = onPickup,
                    containerColor = RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("pickup_newspaper_button")
                ) {
                    Text("Забрать газету в инвентарь", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text("Газета уже в вашем инвентаре.", style = MaterialTheme.typography.labelLarge, color = SuccessBrass)
            }
        }
    }
}

@Composable
private fun TrunkPopup(
    room: GameRoom,
    reels: List<TrunkSymbol>,
    onCycleReel: (Int) -> Unit,
    onAttemptUnlock: (List<TrunkSymbol>) -> Boolean,
    onPickupBrassKey: () -> Unit,
    onPickupHandkerchief: () -> Unit,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = "Дорожный сундук",
        subtitle = if (room.trunkUnlocked) {
            "Крышка открыта — внутри спрятаны улики беглеца"
        } else {
            "Кодовый замок на 4 оккультных символа"
        },
        isEcho = false,
        onClose = onClose
    ) {
        if (!room.trunkUnlocked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Нажимайте на барабаны, чтобы выставить 4 символа в порядке, который назвал Медиум у зеркала:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealTextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    reels.forEachIndexed { idx, symbol ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = listOf("I", "II", "III", "IV")[idx],
                                style = MaterialTheme.typography.labelLarge,
                                color = RealAmber
                            )
                            ComicSurface(
                                backgroundColor = RealParchment,
                                borderColor = ComicInk,
                                borderWidth = 3.dp,
                                cornerRadius = 10.dp,
                                modifier = Modifier
                                    .size(width = 88.dp, height = 96.dp)
                                    .clickable { onCycleReel(idx) }
                                    .testTag("trunk_reel_$idx")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    TrunkSymbolCanvas(
                                        symbol = symbol,
                                        modifier = Modifier.size(50.dp),
                                        strokeColor = ComicInk,
                                        fillColor = RealAmber
                                    )
                                    Text(
                                        text = symbol.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ComicInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                ComicButton(
                    onClick = { onAttemptUnlock(reels) },
                    containerColor = RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("trunk_unlock_button")
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Проверить комбинацию", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            // Opened trunk contents: Brass Key + Bloodstained Handkerchief
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TrunkLootCard(
                    item = InventoryItem.BRASS_KEY,
                    pickedUp = room.brassKeyPickedUp,
                    onPickup = onPickupBrassKey,
                    tag = "pickup_brass_key_button",
                    modifier = Modifier.weight(1f)
                )
                TrunkLootCard(
                    item = InventoryItem.HANDKERCHIEF,
                    pickedUp = room.handkerchiefPickedUp,
                    onPickup = onPickupHandkerchief,
                    tag = "pickup_handkerchief_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun InventoryInspectPopup(
    item: InventoryItem,
    onClose: () -> Unit
) {
    ComicPopupFrame(
        title = item.title,
        subtitle = "Осмотр улики из инвентаря Инспектора",
        isEcho = false,
        onClose = onClose
    ) {
        if (item == InventoryItem.NEWSPAPER) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(RealParchment)
                    .border(3.dp, ComicInk, RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Text("«ВЕСТНИК БЛЭКВУДА» • 14 НОЯБРЯ 1924 ГОДА", style = MaterialTheme.typography.labelLarge, color = RealCrimsonAccent)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "РЕДКОЕ ЛУННОЕ ЗАТМЕНИЕ НАД БЛЭКВУД-ХОЛЛОМ",
                    style = MaterialTheme.typography.titleLarge,
                    color = ComicInk
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "На закрытый ужин к лорду Блэквуду прибыли: Виктор Вейн, Елена Кроу, Маркус Штерн; домом заведует старший дворецкий Генрих Вуд. Поднесите этот выпуск к Зеркалу Мнемозины при одновременном касании с обеих сторон.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealTextOnPaper
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RealBackground)
                        .border(2.5.dp, RealAmber, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    InventoryItemArt(item = item, modifier = Modifier.size(76.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleLarge, color = RealAmber)
                    Text(item.description, style = MaterialTheme.typography.bodyLarge, color = RealTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun TrunkLootCard(
    item: InventoryItem,
    pickedUp: Boolean,
    onPickup: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    ComicSurface(
        backgroundColor = RealBackground,
        borderColor = if (pickedUp) SuccessBrass else RealAmber,
        borderWidth = 2.5.dp,
        cornerRadius = 10.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InventoryItemArt(item = item, modifier = Modifier.size(58.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = RealAmber,
                textAlign = TextAlign.Center
            )
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = RealTextSecondary,
                textAlign = TextAlign.Center
            )
            if (pickedUp) {
                Text("✓ В инвентаре", style = MaterialTheme.typography.labelLarge, color = SuccessBrass)
            } else {
                ComicButton(
                    onClick = onPickup,
                    containerColor = RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.fillMaxWidth().testTag(tag)
                ) {
                    Text("Забрать", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
