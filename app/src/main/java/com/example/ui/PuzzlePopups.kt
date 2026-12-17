package com.example.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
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
import kotlin.math.PI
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
            onTogglePresence = { viewModel.setMirrorPresence(it) },
            onSoloSync = { viewModel.triggerSoloMirrorSync() },
            onHoldNewspaper = { viewModel.holdNewspaperToMirror() },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.GRANDFATHER_CLOCK -> GrandfatherClockPopup(
            room = room,
            isEcho = role == PlayerRole.MEDIUM,
            brassKeySelected = selectedItem == InventoryItem.BRASS_KEY,
            onUnlockClock = { viewModel.unlockClockWithBrassKey() },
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
            onOpenDeduction = { viewModel.openDeductionBoard() },
            onLockedFeedback = { viewModel.playMechanicalClick(1) },
            onClose = { viewModel.closePopup() }
        )

        HotspotId.PENCIL -> viewModel.closePopup()
    }
}

/**
 * Pure Unsolved Case tactile Guestbook:
 * Zero buttons, zero progress bars, zero hints.
 * Player must manually pick the Pencil from the bottom inventory strip
 * and physically rub back and forth across the embossed paper to shade out the hidden digits.
 */
@Composable
private fun GuestbookPopup(
    room: GameRoom,
    pencilSelected: Boolean,
    onRubComplete: () -> Unit,
    onClose: () -> Unit
) {
    var rubbedDistance by remember(room.guestbookRubbed) {
        mutableFloatStateOf(if (room.guestbookRubbed) 1f else 0f)
    }
    var pageSize by remember { mutableStateOf(IntSize.Zero) }
    val strokes = remember { mutableStateListOf<GraphiteStroke>() }

    LaunchedEffect(rubbedDistance) {
        if (rubbedDistance >= 1f && !room.guestbookRubbed) {
            onRubComplete()
        }
    }

    ComicPopupFrame(
        title = "Гостевой журнал",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(218.dp)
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
                                // Only shading over the embossed lower-center area reveals the indentation
                                val w = pageSize.width.coerceAtLeast(1).toFloat()
                                val h = pageSize.height.coerceAtLeast(1).toFloat()
                                val inEmbossedZone = end.x in (w * 0.16f)..(w * 0.84f) &&
                                    end.y in (h * 0.36f)..(h * 0.88f)
                                if (inEmbossedZone) {
                                    // Requires authentic back-and-forth pencil shading (~2200px total stroke)
                                    rubbedDistance = (rubbedDistance + dist / 2200f).coerceAtMost(1f)
                                }
                            }
                        }
                    }
                }
        ) {
            // Parchment ruling lines, realistic graphite hatching strokes, and subtle paper grain
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..7) {
                    val y = size.height * (i / 8f)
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
                // If already rubbed in saved state, show shaded graphite patch
                if (room.guestbookRubbed && strokes.isEmpty()) {
                    drawRoundRect(
                        color = Color(0xFF423D36).copy(alpha = 0.28f),
                        topLeft = Offset(size.width * 0.2f, size.height * 0.48f),
                        size = Size(size.width * 0.6f, size.height * 0.34f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
                // User's actual pencil strokes
                strokes.forEach { s ->
                    drawLine(
                        color = Color(0xFF3A3530).copy(alpha = 0.26f),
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "14 НОЯБРЯ 1924\nВ. Вейн • Е. Кроу • Г. Вуд • М. Штерн",
                    style = MaterialTheme.typography.labelMedium,
                    color = RealTextOnPaper.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Barely perceptible blind indentation until physically shaded with graphite
                val revealAlpha = (0.035f + rubbedDistance * 0.965f).coerceIn(0.035f, 1f)
                Text(
                    text = "4 — 7 — 2 — 9",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color(0xFF231F1B).copy(alpha = revealAlpha),
                    modifier = Modifier.padding(bottom = 18.dp)
                )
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
    val dialedDigits = remember { mutableStateListOf<Int>() }
    var activeDigit by remember { mutableStateOf<Int?>(null) }
    var dragRotationDeg by remember { mutableFloatStateOf(0f) }
    var lastTouchAngleDeg by remember { mutableFloatStateOf(0f) }
    var hitStop by remember { mutableStateOf(false) }
    var dialSize by remember { mutableStateOf(IntSize.Zero) }

    val smoothWheelDeg by animateFloatAsState(
        targetValue = dragRotationDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "rotary_physical_wheel"
    )
    val dialOrder = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)
    // Echo World glowing fingerprints: 4 -> I, 7 -> II, 2 -> III, 9 -> IV
    val echoFingerprints = mapOf(4 to "I", 7 to "II", 2 to "III", 9 to "IV")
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
                                            if (!ok) {
                                                dialedDigits.clear()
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
                                isEcho -> EchoBackground.copy(alpha = 0.88f)
                                else -> RealParchment.copy(alpha = 0.92f)
                            },
                            radius = holeR,
                            center = Offset(hx, hy)
                        )
                        drawCircle(
                            color = if (hasEchoPrint) EchoCyan else ComicInk,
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

                // Minimal diegetic marks inside holes (I-IV fingerprints in Echo; faint worn "1" in Real)
                val radiusDp = 74.dp
                dialOrder.forEachIndexed { idx, digit ->
                    val angleDeg = baseAngleForIndex(idx) + visualRot
                    val angleRad = angleDeg * PI / 180.0
                    val xOff = (cos(angleRad) * radiusDp.value).dp
                    val yOff = (sin(angleRad) * radiusDp.value).dp
                    val echoOrder = echoFingerprints[digit]
                    val label = when {
                        isEcho -> echoOrder ?: ""
                        digit == 1 -> "1"
                        else -> ""
                    }
                    if (label.isNotEmpty()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isEcho) EchoCyan else ComicInk.copy(alpha = 0.55f),
                            modifier = Modifier.offset(x = xOff, y = yOff)
                        )
                    }
                }

                Text(
                    text = if (isEcho) "ЭХО" else "1924",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEcho) EchoCyan else ComicInk
                )
            }
        }
    }
}

/**
 * Pure tactile Desk Ghost:
 * No "Listen" button — player physically touches / holds directly on the spectral silhouette
 * to tune into its 5-second audio echo.
 */
@Composable
private fun DeskGhostPopup(
    room: GameRoom,
    echoPlaying: Boolean,
    echoSubtitle: String?,
    onPlayEcho: () -> Unit,
    onClose: () -> Unit
) {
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
                        width = if (echoPlaying) 2.5.dp else 1.5.dp,
                        color = if (echoPlaying) EchoCyan else EchoCyan.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .semantics { contentDescription = "Силуэт призрака у телефона" }
                    .testTag("play_ghost_echo_button")
                    .pointerInput(echoPlaying) {
                        detectTapGestures(
                            onPress = {
                                if (!echoPlaying) {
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
                    // Concentric echo wave rings radiating from handset
                    val handsetCenter = Offset(w * 0.32f, h * 0.36f)
                    val ringCount = if (echoPlaying) 3 else 1
                    for (i in 0 until ringCount) {
                        val phase = (ripple + i / 3f) % 1f
                        drawCircle(
                            color = EchoCyan.copy(alpha = (1f - phase) * if (echoPlaying) 0.55f else 0.22f),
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
                    drawPath(body, EchoCyan.copy(alpha = 0.20f))
                    drawPath(body, EchoCyan, style = Stroke(3.2f))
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
    var latchPullPx by remember { mutableFloatStateOf(0f) }
    val animatedLatchPx by animateFloatAsState(
        targetValue = latchPullPx,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "trunk_latch_pull"
    )

    ComicPopupFrame(
        title = "Дорожный сундук",
        isEcho = false,
        onClose = onClose
    ) {
        if (!room.trunkUnlocked) {
            Column(
                modifier = Modifier.fillMaxWidth(),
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
                                                onStepReel(idx, 1)
                                                dragAccum = 0f
                                            } else if (dragAccum < -28f) {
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
                                        onAttemptUnlock(reels)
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
