package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.audio.TactileHaptics
import com.example.data.GameRoom
import com.example.data.HotspotId
import com.example.data.InventoryItem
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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class GraphiteStroke(val start: Offset, val end: Offset)

@Composable
fun ComicPopupFrame(
    title: String,
    subtitle: String? = null,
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
            .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 70.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.8f))
        ) {
            ComicSurface(
                backgroundColor = bg,
                borderColor = accent.copy(alpha = 0.55f),
                borderWidth = 1.5.dp,
                cornerRadius = 12.dp,
                modifier = modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(0.84f)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEcho) EchoTextSecondary else RealTextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("popup_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Закрыть",
                                tint = if (isEcho) EchoTextPrimary else RealTextPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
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
            pencilSelected = selectedItem == InventoryItem.PENCIL,
            onShadeSound = { viewModel.playPencilShadeSound() },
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
            tuningForkSelected = selectedItem == InventoryItem.TUNING_FORK,
            echoPlaying = echoPlaying,
            echoSubtitle = echoSubtitle,
            onTuningPulseSound = { viewModel.playTuningForkSound(locked = false) },
            onTuningComplete = { viewModel.completeDeskGhostTuning() },
            onPlayEcho = { viewModel.triggerDeskGhostEcho() },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.NEWSPAPER -> NewspaperPopup(
            room = room,
            onPickup = {
                viewModel.requestItemPickup(InventoryItem.NEWSPAPER)
            },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.TRUNK -> TrunkPopup(
            room = room,
            reels = trunkReels,
            onStepReel = { idx, delta ->
                viewModel.playMechanicalClick(1)
                viewModel.stepTrunkReel(idx, delta)
            },
            onAttemptUnlock = { viewModel.attemptTrunkUnlock(it) },
            onPickupBrassKey = { viewModel.requestItemPickup(InventoryItem.BRASS_KEY) },
            onPickupHandkerchief = { viewModel.requestItemPickup(InventoryItem.HANDKERCHIEF) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.MIRROR -> MirrorSyncPopup(
            room = room,
            role = role,
            isSolo = isSolo,
            newspaperSelected = selectedItem == InventoryItem.NEWSPAPER,
            memoryCandleSelected = selectedItem == InventoryItem.MEMORY_CANDLE,
            onTogglePresence = { viewModel.setMirrorPresence(it) },
            onSoloSync = { viewModel.triggerSoloMirrorSync() },
            onHoldNewspaper = { viewModel.holdNewspaperToMirror() },
            onFrostMeltSound = { viewModel.playFrostMeltSound() },
            onClearMirrorFrost = { viewModel.clearMirrorFrost() },
            onPickupMirrorShard = { viewModel.requestItemPickup(InventoryItem.MIRROR_SHARD) },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.GRANDFATHER_CLOCK -> GrandfatherClockPopup(
            room = room,
            isEcho = role == PlayerRole.MEDIUM,
            brassKeySelected = selectedItem == InventoryItem.BRASS_KEY,
            mirrorShardSelected = selectedItem == InventoryItem.MIRROR_SHARD,
            onUnlockClock = { viewModel.unlockClockWithBrassKey() },
            onGearTurnSound = { aligned -> viewModel.playClockGearSound(aligned) },
            onAlignClockGears = { viewModel.completeClockGearsAlignment() },
            onAdjustWeights = { l, c, r -> viewModel.adjustClockWeights(l, c, r) },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.DOOR_GHOST -> DoorGhostPopup(
            room = room,
            onTriggerGlyphs = { viewModel.interactWithDoorGhost() },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.FIREPLACE_GLYPHS -> FireplaceGlyphsPopup(
            room = room,
            onEmberSound = { calibrated -> viewModel.playEmberSound(calibrated) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.PAINTING -> PaintingSafePopup(
            room = room,
            onPickupStudyKey = { viewModel.requestItemPickup(InventoryItem.STUDY_KEY) },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.FRONT_DOOR -> FrontDoorPopup(
            onClose = { viewModel.closePopup() }
        )

        HotspotId.STUDY_DOOR -> StudyDoorPopup(
            room = room,
            studyKeySelected = selectedItem == InventoryItem.STUDY_KEY,
            onUnlockStudyDoor = { viewModel.unlockStudyDoorWithKey() },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.PENCIL,
        HotspotId.TUNING_FORK,
        HotspotId.MEMORY_CANDLE -> viewModel.closePopup()
    }
}

/**
 * Pure Unsolved Case tactile Guestbook:
 * Zero buttons, zero progress bars, zero hints, and ZERO pre-rub digit visibility.
 * Each of the 4 embossed digits only emerges inside the graphite once the player
 * manually equips the Pencil and physically shades across that specific spot on the page.
 */
@Composable
private fun GuestbookPopup(
    room: GameRoom,
    pencilSelected: Boolean,
    onShadeSound: () -> Unit,
    onRubComplete: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val digitProgress = remember(room.guestbookRubbed) {
        val initVal = if (room.guestbookRubbed) 1f else 0f
        mutableStateListOf(initVal, initVal, initVal, initVal)
    }
    var pageSize by remember { mutableStateOf(IntSize.Zero) }
    val strokes = remember { mutableStateListOf<GraphiteStroke>() }
    var lastSoundMs by remember { mutableStateOf(0L) }

    val allDigitsRevealed = digitProgress.all { it >= 1f }
    LaunchedEffect(allDigitsRevealed) {
        if (allDigitsRevealed && !room.guestbookRubbed) {
            TactileHaptics.resonancePulse(context)
            onRubComplete()
        }
    }

    // 4 non-linear 2x2 quadrants across the parchment sheet so Inspector learns WHICH 4 digits (2,4,7,9),
    // while ONLY Medium's Echo Phone reveals the dialing order I -> IV (4 -> 7 -> 2 -> 9).
    val quadrantBounds = listOf(
        Pair(0.06f..0.48f, 0.30f..0.63f), // TL
        Pair(0.50f..0.94f, 0.30f..0.63f), // TR
        Pair(0.06f..0.48f, 0.60f..0.94f), // BL
        Pair(0.50f..0.94f, 0.60f..0.94f)  // BR
    )
    val quadrantCenters = listOf(
        Offset(0.27f, 0.47f),
        Offset(0.73f, 0.47f),
        Offset(0.27f, 0.77f),
        Offset(0.73f, 0.77f)
    )
    val seedConfig = room.seedConfig()
    val digitLabels = remember(seedConfig) { seedConfig.guestbookDigits.map { it.toString() } }

    ComicPopupFrame(
        title = "Гостевой журнал",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RealParchment)
                .border(2.5.dp, ComicInk, RoundedCornerShape(8.dp))
                .onSizeChanged { pageSize = it }
                .testTag("guestbook_rub_canvas")
                .pointerInput(pencilSelected, room.guestbookRubbed) {
                    detectDragGestures { change, dragAmount ->
                        if (pencilSelected && !room.guestbookRubbed) {
                            change.consume()
                            val end = change.position
                            val start = end - dragAmount
                            val dist = hypot(dragAmount.x, dragAmount.y)
                            if (dist in 1f..120f) {
                                strokes.add(GraphiteStroke(start, end))
                                TactileHaptics.lightTick(context, minIntervalMs = 60L)
                                val now = System.currentTimeMillis()
                                if (now - lastSoundMs > 135L) {
                                    lastSoundMs = now
                                    onShadeSound()
                                }
                                val w = pageSize.width.coerceAtLeast(1).toFloat()
                                val h = pageSize.height.coerceAtLeast(1).toFloat()
                                val nx = end.x / w
                                val ny = end.y / h
                                quadrantBounds.forEachIndexed { idx, (xRange, yRange) ->
                                    if (nx in xRange && ny in yRange) {
                                        digitProgress[idx] = (digitProgress[idx] + dist / 480f).coerceAtMost(1f)
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            // Parchment ruling lines, graphite charcoal shading, and realistic pencil hatching strokes
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..8) {
                    val y = size.height * (i / 9f)
                    drawLine(
                        color = Color(0xFF9E8D70).copy(alpha = 0.42f),
                        start = Offset(18f, y),
                        end = Offset(size.width - 18f, y),
                        strokeWidth = 1.4f
                    )
                }
                // Faint torn-page edge near top
                drawLine(
                    color = Color(0xFF8B775B).copy(alpha = 0.55f),
                    start = Offset(size.width * 0.08f, 16f),
                    end = Offset(size.width * 0.92f, 20f),
                    strokeWidth = 1.8f
                )
                // Soft localized charcoal smudge only where each embossed quadrant has been shaded
                quadrantCenters.forEachIndexed { idx, cFrac ->
                    val reveal = ((digitProgress[idx] - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    if (reveal > 0.01f) {
                        val center = Offset(size.width * cFrac.x, size.height * cFrac.y)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2B2621).copy(alpha = 0.78f * reveal),
                                    Color(0xFF3A342E).copy(alpha = 0.42f * reveal),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.height * 0.22f
                            ),
                            radius = size.height * 0.22f,
                            center = center
                        )
                    }
                }
                // User's actual pencil strokes
                strokes.forEach { s ->
                    drawLine(
                        color = Color(0xFF342F2A).copy(alpha = 0.30f),
                        start = s.start,
                        end = s.end,
                        strokeWidth = 22f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "14 НОЯБРЯ 1924\nВ. Вейн • Е. Кроу • Г. Вуд • М. Штерн",
                    style = MaterialTheme.typography.labelMedium,
                    color = RealTextOnPaper.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Four completely hidden scattered digits: 0% visible until individually shaded over with graphite
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(0 to 1, 2 to 3).forEach { (leftIdx, rightIdx) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(leftIdx, rightIdx).forEach { idx ->
                                val reveal = ((digitProgress[idx] - 0.18f) / 0.82f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier.size(width = 56.dp, height = 56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (reveal > 0.01f) {
                                        Text(
                                            text = digitLabels[idx],
                                            style = MaterialTheme.typography.displaySmall,
                                            color = Color(0xFF171411).copy(alpha = 0.55f * reveal),
                                            modifier = Modifier.offset(x = 1.5.dp, y = 1.5.dp)
                                        )
                                        Text(
                                            text = digitLabels[idx],
                                            style = MaterialTheme.typography.displaySmall,
                                            color = RealParchment.copy(alpha = 0.96f * reveal)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Authentic physical Rotary Dial Telephone:
 * In the Real World, the player puts a finger inside a dial hole and physically drags it
 * clockwise all the way to the brass finger stop; releasing springs the dial back and registers the digit.
 * Zero hint prose, zero text reset button (tap the cradle hook bar on the left to hang up/reset).
 */
@Composable
private fun RotaryPhonePopup(
    room: GameRoom,
    isEcho: Boolean,
    onDigitSound: (Int) -> Unit,
    onSubmitDigits: (List<Int>) -> Boolean,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val dialedDigits = remember { mutableStateListOf<Int>() }
    var activeDigit by remember { mutableStateOf<Int?>(null) }
    var dragRotationDeg by remember { mutableFloatStateOf(0f) }
    var lastTouchAngleDeg by remember { mutableFloatStateOf(0f) }
    var hitStop by remember { mutableStateOf(false) }
    var dialSize by remember { mutableStateOf(IntSize.Zero) }
    val dialShake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val smoothWheelDeg by animateFloatAsState(
        targetValue = dragRotationDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "rotary_physical_wheel"
    )
    val dialOrder = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)
    // Echo World glowing fingerprints derived from Seed, visible ONLY after Tuning Fork tunes the Desk Ghost
    val seedConfig = room.seedConfig()
    val echoFingerprints = remember(seedConfig, isEcho, room.deskGhostTuned) {
        if (!isEcho || !room.deskGhostTuned) {
            emptyMap()
        } else {
            val romans = listOf("I", "II", "III", "IV")
            seedConfig.phoneDigits.withIndex().associate { (i, d) -> d to romans[i] }
        }
    }
    // Finger stop sits at +36° (bottom-right)
    val stopAngleDeg = 36f

    fun baseAngleForIndex(idx: Int): Float = -55f - idx * 25.5f

    fun maxClockwiseRotationForIndex(idx: Int): Float {
        // Angle from hole's resting position clockwise to the stop at +36°
        val base = baseAngleForIndex(idx)
        return (stopAngleDeg - base).coerceAtLeast(35f)
    }

    ComicPopupFrame(
        title = "Дисковый телефон",
        isEcho = isEcho,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Physical cradle hang-up switch (Inspector resets partial dial by tapping cradle)
            if (!isEcho && !room.phoneSolved) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 4 subtle mechanical counter dots
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 0 until 4) {
                            val filled = i < dialedDigits.size
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) RealAmber else Color.Transparent)
                                    .border(1.5.dp, RealAmber.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                    }
                    // Tactile brass cradle plunger (tap to hang up / clear)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF231D1A))
                            .border(1.5.dp, RealAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable {
                                dialedDigits.clear()
                                onDigitSound(1)
                            }
                            .semantics { contentDescription = "Рычаг сброса" }
                            .testTag("phone_reset_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            drawLine(
                                color = RealAmber,
                                start = Offset(4f, size.height * 0.35f),
                                end = Offset(size.width - 4f, size.height * 0.35f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = RealAmber,
                                start = Offset(size.width * 0.5f, size.height * 0.35f),
                                end = Offset(size.width * 0.5f, size.height * 0.85f),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Center: Physical Interactive Rotary Dial Wheel
            Box(
                modifier = Modifier
                    .size(226.dp)
                    .offset { IntOffset(dialShake.value.roundToInt(), 0) }
                    .onSizeChanged { dialSize = it }
                    .testTag("rotary_phone_wheel")
                    .pointerInput(isEcho, room.phoneSolved) {
                        if (isEcho || room.phoneSolved) return@pointerInput
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val cx = dialSize.width / 2f
                                val cy = dialSize.height / 2f
                                val radius = dialSize.width * 0.33f
                                // Find nearest finger hole under finger
                                var bestIdx = -1
                                var bestDist = Float.MAX_VALUE
                                dialOrder.indices.forEach { idx ->
                                    val rad = baseAngleForIndex(idx) * PI / 180.0
                                    val hx = cx + (cos(rad) * radius).toFloat()
                                    val hy = cy + (sin(rad) * radius).toFloat()
                                    val d = hypot(startOffset.x - hx, startOffset.y - hy)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                if (bestIdx >= 0 && bestDist < dialSize.width * 0.16f) {
                                    activeDigit = dialOrder[bestIdx]
                                    hitStop = false
                                    dragRotationDeg = 0f
                                    lastTouchAngleDeg = (atan2(startOffset.y - cy, startOffset.x - cx) * 180.0 / PI).toFloat()
                                } else {
                                    activeDigit = null
                                }
                            },
                            onDrag = { change, _ ->
                                val digit = activeDigit ?: return@detectDragGestures
                                change.consume()
                                val idx = dialOrder.indexOf(digit)
                                val cx = dialSize.width / 2f
                                val cy = dialSize.height / 2f
                                val curAngle = (atan2(change.position.y - cy, change.position.x - cx) * 180.0 / PI).toFloat()
                                var delta = curAngle - lastTouchAngleDeg
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                lastTouchAngleDeg = curAngle

                                val maxRot = maxClockwiseRotationForIndex(idx)
                                val nextRot = (dragRotationDeg + delta).coerceIn(0f, maxRot)
                                dragRotationDeg = nextRot
                                if (!hitStop && nextRot >= maxRot * 0.78f) {
                                    hitStop = true
                                    TactileHaptics.mechanicalClick(context)
                                    onDigitSound(digit)
                                }
                            },
                            onDragEnd = {
                                val digit = activeDigit
                                val reachedStop = hitStop
                                activeDigit = null
                                hitStop = false
                                dragRotationDeg = 0f
                                if (digit != null && reachedStop) {
                                    if (dialedDigits.size < 4) {
                                        dialedDigits.add(digit)
                                        if (dialedDigits.size == 4) {
                                            val ok = onSubmitDigits(dialedDigits.toList())
                                            if (ok) {
                                                TactileHaptics.resonancePulse(context)
                                            } else {
                                                TactileHaptics.errorBuzz(context)
                                                dialedDigits.clear()
                                                scope.launch {
                                                    dialShake.snapTo(14f)
                                                    dialShake.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.24f, stiffness = 950f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                activeDigit = null
                                hitStop = false
                                dragRotationDeg = 0f
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val visualRot = if (activeDigit != null) dragRotationDeg else smoothWheelDeg

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.47f
                    // Phone housing ring
                    drawCircle(
                        color = if (isEcho) Color(0xFF0E212B) else Color(0xFF1F1A17),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = if (room.phoneSolved && !isEcho) SuccessBrass else ComicInk,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(5f)
                    )
                    // Inner brass/echo plate
                    drawCircle(
                        color = if (isEcho) Color(0xFF173542) else RealParchmentDark,
                        radius = r * 0.34f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = ComicInk,
                        radius = r * 0.34f,
                        center = Offset(cx, cy),
                        style = Stroke(3.5f)
                    )
                    // 10 rotating finger holes
                    val holeOrbit = r * 0.70f
                    val holeR = r * 0.165f
                    dialOrder.forEachIndexed { idx, digit ->
                        val angleDeg = baseAngleForIndex(idx) + visualRot
                        val angleRad = angleDeg * PI / 180.0
                        val hx = cx + (cos(angleRad) * holeOrbit).toFloat()
                        val hy = cy + (sin(angleRad) * holeOrbit).toFloat()
                        val hasEchoPrint = isEcho && echoFingerprints.containsKey(digit)
                        val isDragged = activeDigit == digit

                        drawCircle(
                            color = when {
                                isDragged -> RealAmber.copy(alpha = 0.85f)
                                hasEchoPrint -> EchoCyan.copy(alpha = 0.32f)
                                isEcho && !room.deskGhostTuned -> EchoCrimson.copy(alpha = 0.14f)
                                isEcho -> EchoBackground.copy(alpha = 0.88f)
                                else -> RealParchment.copy(alpha = 0.92f)
                            },
                            radius = holeR,
                            center = Offset(hx, hy)
                        )
                        drawCircle(
                            color = when {
                                hasEchoPrint -> EchoCyan
                                isEcho && !room.deskGhostTuned -> EchoCrimson.copy(alpha = 0.55f)
                                else -> ComicInk
                            },
                            radius = holeR,
                            center = Offset(hx, hy),
                            style = Stroke(if (hasEchoPrint) 3f else 2.2f)
                        )
                    }
                    // Fixed metal finger stop hook at +36° bottom-right
                    val stopRad = stopAngleDeg * PI / 180.0
                    drawLine(
                        color = if (isEcho) EchoCyan else RealAmber,
                        start = Offset(cx + (cos(stopRad) * r * 0.56f).toFloat(), cy + (sin(stopRad) * r * 0.56f).toFloat()),
                        end = Offset(cx + (cos(stopRad) * r * 1.01f).toFloat(), cy + (sin(stopRad) * r * 1.01f).toFloat()),
                        strokeWidth = 8f,
                        cap = StrokeCap.Round
                    )
                }

                // Minimal diegetic marks inside holes (I-IV fingerprints in Echo; faint noise if untuned)
                val radiusDp = 74.dp
                dialOrder.forEachIndexed { idx, digit ->
                    val angleDeg = baseAngleForIndex(idx) + visualRot
                    val angleRad = angleDeg * PI / 180.0
                    val xOff = (cos(angleRad) * radiusDp.value).dp
                    val yOff = (sin(angleRad) * radiusDp.value).dp
                    val echoOrder = echoFingerprints[digit]
                    val label = when {
                        isEcho && room.deskGhostTuned -> echoOrder ?: ""
                        isEcho -> if (digit in seedConfig.phoneDigits) "~" else ""
                        digit == 1 -> "1"
                        else -> ""
                    }
                    if (label.isNotEmpty()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isEcho && room.deskGhostTuned) EchoCyan
                            else if (isEcho) EchoCrimson.copy(alpha = 0.72f)
                            else ComicInk.copy(alpha = 0.55f),
                            modifier = Modifier.offset(x = xOff, y = yOff)
                        )
                    }
                }

                Text(
                    text = if (isEcho) {
                        if (room.deskGhostTuned) "ЭХО" else "ПОМЕХИ"
                    } else {
                        "1924"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEcho && !room.deskGhostTuned) EchoCrimson else if (isEcho) EchoCyan else ComicInk
                )
            }
        }
    }
}

/**
 * Tactile Desk Ghost with Tuning Fork Resonance Oscilloscope:
 * - Before tuning: Medium must equip the Tuning Fork and drag the brass/cyan Resonance Slider
 *   until the live cyan waveform locks onto the crimson spectral frequency!
 * - Once tuned: Touching the spectral silhouette plays the 5-second audio echo and clarifies
 *   the glowing Roman numerals inside the Echo Rotary Phone.
 */
@Composable
private fun DeskGhostPopup(
    room: GameRoom,
    tuningForkSelected: Boolean,
    echoPlaying: Boolean,
    echoSubtitle: String?,
    onTuningPulseSound: () -> Unit,
    onTuningComplete: () -> Unit,
    onPlayEcho: () -> Unit,
    onLockedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val targetFrequency = remember(room.roomCode) { room.seedConfig().deskGhostFrequency }
    var sliderFrequency by remember(room.deskGhostTuned) {
        mutableFloatStateOf(if (room.deskGhostTuned) targetFrequency else 0.16f)
    }
    var sliderWidthPx by remember { mutableFloatStateOf(1f) }
    var lastForkPingMs by remember { mutableStateOf(0L) }
    val sliderShake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "ghost_echo_ripple")
    val ripple by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_phase"
    )

    val freqDelta = abs(sliderFrequency - targetFrequency)
    val resonanceRatio = (1f - (freqDelta / 0.45f)).coerceIn(0f, 1f)

    ComicPopupFrame(
        title = "Призрак у телефона",
        isEcho = true,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 176.dp, height = 200.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EchoBackground)
                    .border(
                        width = if (echoPlaying || room.deskGhostTuned) 2.5.dp else 1.5.dp,
                        color = if (room.deskGhostTuned) EchoCyan else EchoCrimson.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .semantics { contentDescription = "Силуэт призрака у телефона" }
                    .testTag("play_ghost_echo_button")
                    .pointerInput(echoPlaying, room.deskGhostTuned) {
                        detectTapGestures(
                            onPress = {
                                if (!room.deskGhostTuned) {
                                    onLockedFeedback()
                                } else if (!echoPlaying) {
                                    onPlayEcho()
                                }
                                tryAwaitRelease()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val w = size.width
                    val h = size.height
                    val handsetCenter = Offset(w * 0.32f, h * 0.36f)
                    val ringCount = if (echoPlaying || room.deskGhostTuned) 3 else 1
                    val waveColor = if (room.deskGhostTuned) EchoCyan else EchoCrimson
                    for (i in 0 until ringCount) {
                        val phase = (ripple + i / 3f) % 1f
                        drawCircle(
                            color = waveColor.copy(alpha = (1f - phase) * if (echoPlaying) 0.55f else 0.25f),
                            radius = w * (0.14f + phase * 0.42f),
                            center = handsetCenter,
                            style = Stroke(2.2f)
                        )
                    }
                    // Coat silhouette
                    val body = Path().apply {
                        moveTo(w * 0.24f, h * 0.96f)
                        lineTo(w * 0.30f, h * 0.44f)
                        lineTo(w * 0.70f, h * 0.44f)
                        lineTo(w * 0.78f, h * 0.96f)
                        close()
                    }
                    drawPath(body, EchoCyan.copy(alpha = if (room.deskGhostTuned) 0.24f else 0.10f))
                    drawPath(body, if (room.deskGhostTuned) EchoCyan else EchoCyan.copy(alpha = 0.55f), style = Stroke(3.2f))
                    drawCircle(EchoCyan.copy(alpha = 0.24f), radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.30f))
                    drawCircle(EchoCyan, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.30f), style = Stroke(3f))
                    drawLine(EchoCyan, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.22f), strokeWidth = 5f, cap = StrokeCap.Round)
                    val crown = Path().apply {
                        moveTo(w * 0.32f, h * 0.22f)
                        lineTo(w * 0.38f, h * 0.08f)
                        lineTo(w * 0.62f, h * 0.08f)
                        lineTo(w * 0.68f, h * 0.22f)
                    }
                    drawPath(crown, EchoCyan.copy(alpha = 0.28f))
                    drawPath(crown, EchoCyan, style = Stroke(3f))
                    // Glowing handset
                    drawLine(EchoCrimson, Offset(w * 0.30f, h * 0.28f), Offset(w * 0.34f, h * 0.46f), strokeWidth = 7f, cap = StrokeCap.Round)
                }
            }

            if (!room.deskGhostTuned) {
                // Oscilloscope waveform alignment + physical Tuning Fork resonance slider
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EchoBackground)
                            .border(1.5.dp, EchoCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            val w = size.width
                            val h = size.height
                            val midY = h * 0.5f

                            // Target crimson phantom wave
                            val targetPath = Path()
                            val livePath = Path()
                            val steps = 64
                            for (i in 0..steps) {
                                val t = i / steps.toFloat()
                                val x = t * w
                                val targetCycles = 1.6f + targetFrequency * 4.2f
                                val liveCycles = 1.6f + sliderFrequency * 4.2f
                                val phaseShift = ripple * (2f * PI.toFloat())
                                val ty = midY + sin(t * targetCycles * 2f * PI.toFloat() + phaseShift) * (h * 0.30f)
                                val ly = midY + sin(t * liveCycles * 2f * PI.toFloat() + phaseShift) * (h * 0.30f)
                                if (i == 0) {
                                    targetPath.moveTo(x, ty)
                                    livePath.moveTo(x, ly)
                                } else {
                                    targetPath.lineTo(x, ty)
                                    livePath.lineTo(x, ly)
                                }
                            }
                            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, midY), Offset(w, midY), strokeWidth = 1.5f)
                            drawPath(targetPath, EchoCrimson.copy(alpha = 0.80f), style = Stroke(3.2f, cap = StrokeCap.Round))
                            drawPath(
                                livePath,
                                if (resonanceRatio > 0.86f) SuccessBrass else EchoCyan,
                                style = Stroke(if (tuningForkSelected) 3.4f else 2.2f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Tactile horizontal brass/cyan tuning track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .offset { IntOffset(sliderShake.value.roundToInt(), 0) }
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A161D))
                            .border(
                                1.5.dp,
                                if (tuningForkSelected) EchoCyan else EchoCrimson.copy(alpha = 0.55f),
                                RoundedCornerShape(10.dp)
                            )
                            .onSizeChanged { sliderWidthPx = it.width.coerceAtLeast(1).toFloat() }
                            .semantics { contentDescription = "Регулятор резонанса камертона" }
                            .testTag("desk_ghost_frequency_slider")
                            .pointerInput(tuningForkSelected, room.deskGhostTuned, targetFrequency) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        if (!tuningForkSelected) {
                                            TactileHaptics.errorBuzz(context)
                                            onLockedFeedback()
                                            scope.launch {
                                                sliderShake.snapTo(12f)
                                                sliderShake.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = 850f))
                                            }
                                        } else {
                                            val frac = (start.x / sliderWidthPx).coerceIn(0.10f, 0.92f)
                                            sliderFrequency = frac
                                            TactileHaptics.lightTick(context)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        if (!tuningForkSelected) return@detectDragGestures
                                        val frac = (change.position.x / sliderWidthPx).coerceIn(0.10f, 0.92f)
                                        sliderFrequency = frac
                                        val dist = abs(sliderFrequency - targetFrequency)
                                        TactileHaptics.lightTick(context, minIntervalMs = if (dist < 0.16f) 45L else 85L)
                                        val now = System.currentTimeMillis()
                                        if (dist < 0.18f && now - lastForkPingMs > 280L) {
                                            lastForkPingMs = now
                                            onTuningPulseSound()
                                        }
                                        if (dist <= 0.055f) {
                                            TactileHaptics.resonancePulse(context)
                                            onTuningComplete()
                                        }
                                    },
                                    onDragEnd = {
                                        if (tuningForkSelected && abs(sliderFrequency - targetFrequency) <= 0.055f) {
                                            TactileHaptics.resonancePulse(context)
                                            onTuningComplete()
                                        }
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val cy = h * 0.5f
                            // Engraved ticks
                            for (i in 1..9) {
                                val x = w * (i / 10f)
                                drawLine(
                                    color = EchoCyan.copy(alpha = 0.24f),
                                    start = Offset(x, h * 0.24f),
                                    end = Offset(x, h * 0.76f),
                                    strokeWidth = 2f
                                )
                            }
                            drawLine(
                                color = EchoCyan.copy(alpha = 0.55f),
                                start = Offset(w * 0.08f, cy),
                                end = Offset(w * 0.92f, cy),
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                            val knobX = w * sliderFrequency.coerceIn(0.10f, 0.92f)
                            drawCircle(
                                color = if (tuningForkSelected) EchoCyan else EchoCrimson.copy(alpha = 0.65f),
                                radius = 16f,
                                center = Offset(knobX, cy)
                            )
                            drawCircle(
                                color = ComicInk,
                                radius = 16f,
                                center = Offset(knobX, cy),
                                style = Stroke(2.5f)
                            )
                            // Mini tuning fork emblem inside thumb
                            drawLine(
                                color = ComicInk,
                                start = Offset(knobX - 4f, cy - 8f),
                                end = Offset(knobX - 4f, cy + 2f),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = ComicInk,
                                start = Offset(knobX + 4f, cy - 8f),
                                end = Offset(knobX + 4f, cy + 2f),
                                strokeWidth = 2.4f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val quote = when {
                        echoPlaying && echoSubtitle != null -> echoSubtitle
                        room.ghostAudioPlayed -> "«...Он запер двери изнутри... ключ и платок спрятаны в сундуке... набираю код на диске... слышишь бой часов?..»"
                        else -> ""
                    }
                    if (quote.isNotEmpty()) {
                        Text(
                            text = quote,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (echoPlaying) EchoCyan else EchoTextPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Physical vintage newspaper sheet:
 * Drag downward (pull into inventory) or tap the folded corner curl to collect it — no UI button.
 */
@Composable
private fun NewspaperPopup(
    room: GameRoom,
    onPickup: () -> Unit,
    onClose: () -> Unit
) {
    var pullOffsetY by remember { mutableFloatStateOf(0f) }

    ComicPopupFrame(
        title = "«Вестник Блэквуда»",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, pullOffsetY.roundToInt()) }
                .clip(RoundedCornerShape(8.dp))
                .background(RealParchment)
                .border(2.5.dp, ComicInk, RoundedCornerShape(8.dp))
                .pointerInput(room.newspaperPickedUp) {
                    if (room.newspaperPickedUp) return@pointerInput
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            pullOffsetY = (pullOffsetY + dragAmount).coerceIn(0f, 90f)
                        },
                        onDragEnd = {
                            if (pullOffsetY > 44f) {
                                onPickup()
                            } else {
                                pullOffsetY = 0f
                            }
                        },
                        onDragCancel = { pullOffsetY = 0f }
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("№ 418", style = MaterialTheme.typography.labelMedium, color = RealTextOnPaper)
                    Text("14 НОЯБРЯ 1924", style = MaterialTheme.typography.labelLarge, color = RealCrimsonAccent)
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(ComicInk))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "ЛУННОЕ ЗАТМЕНИЕ НАД БЛЭКВУД-ХОЛЛОМ",
                    style = MaterialTheme.typography.titleLarge,
                    color = ComicInk
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "В полночь багровое затмение накроет долину. Хроника: на ужин в особняк прибыли Виктор Вейн, Елена Кроу и доктор Маркус Штерн; хозяйством ведает старший дворецкий Генрих Вуд. По преданию антикваров, Зеркало Мнемозины в ночь затмения отражает лишь печатный лист с датой этой ночи.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealTextOnPaper
                )
            }

            // Physical folded page corner curl in bottom-right — tap or drag down to take newspaper
            if (!room.newspaperPickedUp) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .clickable { onPickup() }
                        .semantics { contentDescription = "Взять газету" }
                        .testTag("pickup_newspaper_button")
                ) {
                    val corner = Path().apply {
                        moveTo(size.width, size.height)
                        lineTo(size.width * 0.25f, size.height)
                        lineTo(size.width, size.height * 0.25f)
                        close()
                    }
                    drawPath(corner, Color(0xFF4B3D2C))
                    val fold = Path().apply {
                        moveTo(size.width * 0.25f, size.height)
                        lineTo(size.width * 0.42f, size.height * 0.42f)
                        lineTo(size.width, size.height * 0.25f)
                        close()
                    }
                    drawPath(fold, RealParchmentDark)
                    drawPath(fold, ComicInk, style = Stroke(2f))
                }
            }
        }
    }
}

/**
 * Pure tactile Travel Trunk:
 * - Closed: 4 physical brass combination drums (swipe vertically up/down to spin each wheel)
 *   + a physical sliding brass clasp below that the player drags downward to pull open!
 * - Open: Velvet-lined interior with Brass Key & Handkerchief resting directly inside —
 *   tap directly on each physical object to pick it up (no text cards, no "Take" buttons!).
 */
@Composable
private fun TrunkPopup(
    room: GameRoom,
    reels: List<TrunkSymbol>,
    onStepReel: (Int, Int) -> Unit,
    onAttemptUnlock: (List<TrunkSymbol>) -> Boolean,
    onPickupBrassKey: () -> Unit,
    onPickupHandkerchief: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var latchPullPx by remember { mutableFloatStateOf(0f) }
    val animatedLatchPx by animateFloatAsState(
        targetValue = latchPullPx,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "trunk_latch_pull"
    )
    val trunkShake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    ComicPopupFrame(
        title = "Дорожный сундук",
        isEcho = false,
        onClose = onClose
    ) {
        if (!room.trunkUnlocked && !room.phoneSolved) {
            // Locked brass security shutter tied to the rotary phone chime relay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .offset { IntOffset(trunkShake.value.roundToInt(), 0) }
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF423220), Color(0xFF281D12))
                        )
                    )
                    .border(2.5.dp, RealAmber.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                    .clickable {
                        TactileHaptics.errorBuzz(context)
                        onAttemptUnlock(reels)
                        scope.launch {
                            trunkShake.snapTo(12f)
                            trunkShake.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = 900f))
                        }
                    }
                    .semantics { contentDescription = "Запертый сундук: ожидает звонка" }
                    .testTag("trunk_phone_locked_shutter"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Brass shutter horizontal slats + corner rivets
                    for (i in 1..3) {
                        val y = h * (i / 4f)
                        drawLine(
                            color = ComicInk.copy(alpha = 0.6f),
                            start = Offset(12f, y),
                            end = Offset(w - 12f, y),
                            strokeWidth = 3f
                        )
                    }
                    listOf(
                        Offset(20f, 20f), Offset(w - 20f, 20f),
                        Offset(20f, h - 20f), Offset(w - 20f, h - 20f)
                    ).forEach { rivet ->
                        drawCircle(RealAmber.copy(alpha = 0.65f), radius = 4.5f, center = rivet)
                        drawCircle(ComicInk, radius = 4.5f, center = rivet, style = Stroke(1.5f))
                    }
                    // Center rotary-bell & keyhole seal indicating electrical relay link to telephone
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val r = h * 0.27f
                    drawCircle(Color(0xFF1D150D), radius = r, center = Offset(cx, cy))
                    drawCircle(RealAmber, radius = r, center = Offset(cx, cy), style = Stroke(3.2f))
                    // Mini rotary dial holes around perimeter
                    for (a in 0 until 8) {
                        val rad = (a * 36.0 - 150.0) * PI / 180.0
                        drawCircle(
                            color = RealAmber.copy(alpha = 0.78f),
                            radius = 4f,
                            center = Offset(cx + (cos(rad) * r * 0.65f).toFloat(), cy + (sin(rad) * r * 0.65f).toFloat())
                        )
                    }
                    // Bell dome silhouette inside dial center
                    drawArc(
                        color = RealAmber,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - r * 0.28f, cy - r * 0.24f),
                        size = Size(r * 0.56f, r * 0.48f),
                        style = Stroke(2.4f)
                    )
                }
            }
        } else if (!room.trunkUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(trunkShake.value.roundToInt(), 0) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 4 physical mechanical symbol drums: swipe up/down to spin each wheel
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    reels.forEachIndexed { idx, symbol ->
                        var dragAccum by remember(idx) { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 104.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF7B613E), RealParchment, Color(0xFF7B613E))
                                    )
                                )
                                .border(2.5.dp, ComicInk, RoundedCornerShape(10.dp))
                                .pointerInput(idx) {
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccum += dragAmount
                                            if (dragAccum > 28f) {
                                                TactileHaptics.mechanicalClick(context)
                                                onStepReel(idx, 1)
                                                dragAccum = 0f
                                            } else if (dragAccum < -28f) {
                                                TactileHaptics.mechanicalClick(context)
                                                onStepReel(idx, -1)
                                                dragAccum = 0f
                                            }
                                        },
                                        onDragEnd = { dragAccum = 0f },
                                        onDragCancel = { dragAccum = 0f }
                                    )
                                }
                                .semantics { contentDescription = "Барабан ${idx + 1}: ${symbol.label}" }
                                .testTag("trunk_reel_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            TrunkSymbolCanvas(
                                symbol = symbol,
                                modifier = Modifier.size(56.dp),
                                strokeColor = ComicInk,
                                fillColor = RealAmber
                            )
                        }
                    }
                }

                // Physical brass sliding clasp — drag downward to pull open the lock!
                Box(
                    modifier = Modifier
                        .size(width = 128.dp, height = 56.dp)
                        .offset { IntOffset(0, animatedLatchPx.roundToInt()) }
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFD9A648), Color(0xFF8C6220))
                            )
                        )
                        .border(2.5.dp, ComicInk, RoundedCornerShape(10.dp))
                        .pointerInput(reels) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    latchPullPx = (latchPullPx + dragAmount).coerceIn(0f, 32f)
                                },
                                onDragEnd = {
                                    if (latchPullPx >= 16f) {
                                        val ok = onAttemptUnlock(reels)
                                        if (ok) {
                                            TactileHaptics.heavyUnlock(context)
                                        } else {
                                            TactileHaptics.errorBuzz(context)
                                            scope.launch {
                                                trunkShake.snapTo(14f)
                                                trunkShake.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.24f, stiffness = 950f)
                                                )
                                            }
                                        }
                                    }
                                    latchPullPx = 0f
                                },
                                onDragCancel = { latchPullPx = 0f }
                            )
                        }
                        .semantics { contentDescription = "Защёлка сундука" }
                        .testTag("trunk_unlock_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Horizontal brass grip ridges on the clasp
                        for (i in -1..1) {
                            val y = size.height * 0.5f + i * 7f
                            drawLine(
                                color = ComicInk.copy(alpha = 0.65f),
                                start = Offset(size.width * 0.25f, y),
                                end = Offset(size.width * 0.75f, y),
                                strokeWidth = 2.5f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        } else {
            // Open velvet-lined trunk interior: tap physical objects directly!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF421C22), Color(0xFF1F0D11))
                        )
                    )
                    .border(2.5.dp, RealAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!room.brassKeyPickedUp) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(CircleShape)
                                .clickable { onPickupBrassKey() }
                                .semantics { contentDescription = InventoryItem.BRASS_KEY.title }
                                .testTag("pickup_brass_key_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            InventoryItemArt(item = InventoryItem.BRASS_KEY, modifier = Modifier.size(84.dp))
                        }
                    }
                    if (!room.handkerchiefPickedUp) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(CircleShape)
                                .clickable { onPickupHandkerchief() }
                                .semantics { contentDescription = InventoryItem.HANDKERCHIEF.title }
                                .testTag("pickup_handkerchief_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            InventoryItemArt(item = InventoryItem.HANDKERCHIEF, modifier = Modifier.size(84.dp))
                        }
                    }
                    if (room.brassKeyPickedUp && room.handkerchiefPickedUp) {
                        Text(
                            text = "Пусто.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = RealTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryInspectPopup(
    item: InventoryItem,
    onClose: () -> Unit
) {
    DetailedItemInspectPopup(
        item = item,
        onClose = onClose
    )
}
