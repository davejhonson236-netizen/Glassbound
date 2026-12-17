package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Unsolved Case tactile Mirror of Mnemosyne:
 * Zero buttons, zero hints.
 * - Touch directly on the mirror glass to place/remove your handprint across the crack.
 *   (In Solo mode, touching the glass while your own hand is already on it syncs both sides.)
 * - Once synced, Inspector manually selects Newspaper from the bottom inventory strip
 *   and taps directly onto the glowing glass to hold the newspaper against it!
 */
@Composable
fun MirrorSyncPopup(
    room: GameRoom,
    role: PlayerRole,
    isSolo: Boolean,
    newspaperSelected: Boolean,
    onTogglePresence: (Boolean) -> Unit,
    onSoloSync: () -> Unit,
    onHoldNewspaper: () -> Unit,
    onLockedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    val myPresent = if (isEcho) room.mediumAtMirror else room.inspectorAtMirror
    val synced = room.isMirrorBothPresent() || room.mirrorSynced

    val infiniteTransition = rememberInfiniteTransition(label = "mirror_pulse")
    val resonancePulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "mirror_glow"
    )

    ComicPopupFrame(
        title = "Зеркало Мнемозины",
        isEcho = isEcho,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isEcho) {
                        Brush.radialGradient(listOf(Color(0xFF122833), EchoBackground))
                    } else {
                        Brush.radialGradient(listOf(Color(0xFF2B3640), Color(0xFF171D22)))
                    }
                )
                .border(
                    width = if (synced) 3.dp else 2.dp,
                    color = if (synced) (if (isEcho) EchoCyan else RealAmber) else Color(0xFF5A4935),
                    shape = RoundedCornerShape(12.dp)
                )
                .semantics { contentDescription = "Стекло зеркала" }
                .testTag("mirror_touch_button")
                .pointerInput(isEcho, synced, myPresent, isSolo, newspaperSelected, room.newspaperHeldToMirror) {
                    detectTapGestures {
                        if (!synced) {
                            if (isSolo && myPresent) {
                                onSoloSync()
                            } else {
                                onTogglePresence(!myPresent)
                            }
                        } else if (!isEcho && !room.newspaperHeldToMirror) {
                            if (newspaperSelected) {
                                onHoldNewspaper()
                            } else {
                                onLockedFeedback()
                            }
                        }
                    }
                }
        ) {
            // Cracked mirror glass lines + spectral palm prints on left (Inspector) & right (Medium)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Antique vertical fracture line down center of mirror
                val crack = Path().apply {
                    moveTo(w * 0.49f, 0f)
                    lineTo(w * 0.52f, h * 0.28f)
                    lineTo(w * 0.47f, h * 0.52f)
                    lineTo(w * 0.53f, h * 0.77f)
                    lineTo(w * 0.49f, h)
                }
                drawPath(
                    path = crack,
                    color = if (synced) {
                        (if (isEcho) EchoCyan else RealAmber).copy(alpha = 0.7f * resonancePulse)
                    } else {
                        Color.White.copy(alpha = 0.28f)
                    },
                    style = Stroke(if (synced) 3.5f else 2f)
                )

                // Left handprint glow (Inspector presence)
                if (room.inspectorAtMirror || room.mirrorSynced) {
                    val leftCenter = Offset(w * 0.28f, h * 0.52f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(RealAmber.copy(alpha = 0.36f * resonancePulse), Color.Transparent),
                            center = leftCenter,
                            radius = h * 0.36f
                        ),
                        radius = h * 0.36f,
                        center = leftCenter
                    )
                    drawCircle(
                        color = RealAmber.copy(alpha = 0.65f),
                        radius = h * 0.14f,
                        center = leftCenter,
                        style = Stroke(2.5f)
                    )
                }

                // Right handprint glow (Medium presence)
                if (room.mediumAtMirror || room.mirrorSynced) {
                    val rightCenter = Offset(w * 0.72f, h * 0.52f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(EchoCyan.copy(alpha = 0.36f * resonancePulse), Color.Transparent),
                            center = rightCenter,
                            radius = h * 0.36f
                        ),
                        radius = h * 0.36f,
                        center = rightCenter
                    )
                    drawCircle(
                        color = EchoCyan.copy(alpha = 0.65f),
                        radius = h * 0.14f,
                        center = rightCenter,
                        style = Stroke(2.5f)
                    )
                }
            }

            // Tiny corner presence indicator dots on the antique frame (zero text)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (room.inspectorAtMirror || room.mirrorSynced) RealAmber
                            else Color.White.copy(alpha = 0.16f)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (room.mediumAtMirror || room.mirrorSynced) EchoCyan
                            else Color.White.copy(alpha = 0.16f)
                        )
                )
            }

            // Center visual: Newspaper pressed against glass (Real) OR 4 Crimson Symbols (Echo)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (!isEcho) {
                    if (room.newspaperHeldToMirror) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            InventoryItemArt(item = InventoryItem.NEWSPAPER, modifier = Modifier.size(82.dp))
                            Text(
                                text = "14 НОЯБРЯ 1924",
                                style = MaterialTheme.typography.labelLarge,
                                color = RealAmber
                            )
                        }
                    }
                } else {
                    val displaySymbols = if (room.newspaperHeldToMirror) {
                        Level1Constants.TRUNK_SOLUTION
                    } else {
                        listOf(TrunkSymbol.KEY, TrunkSymbol.HOURGLASS, TrunkSymbol.MOON, TrunkSymbol.RAVEN)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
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
                                    modifier = Modifier.size(64.dp),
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
    }
}

/**
 * Pure Unsolved Case tactile Grandfather Clock:
 * - Echo World: Spinning chaotic clock face only.
 * - Real World (Locked): Physical glass cabinet door with brass keyhole —
 *   Inspector must manually select the Brass Key in inventory and tap directly on the keyhole!
 * - Real World (Unlocked): 3 hanging brass weights on chains across 5 notches —
 *   player physically grabs and drags each brass cylinder up/down along its chain!
 */
@Composable
fun GrandfatherClockPopup(
    room: GameRoom,
    isEcho: Boolean,
    brassKeySelected: Boolean,
    onUnlockClock: () -> Unit,
    onAdjustWeights: (Int, Int, Int) -> Unit,
    onLockedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "clock_popup_spin")
    val spin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "clock_hand_spin"
    )
    var lockRattle by remember { mutableFloatStateOf(0f) }
    val animatedRattle by animateFloatAsState(
        targetValue = lockRattle,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 700f),
        finishedListener = { lockRattle = 0f },
        label = "clock_lock_rattle"
    )

    ComicPopupFrame(
        title = "Напольные часы",
        isEcho = isEcho,
        onClose = onClose
    ) {
        if (isEcho) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(176.dp)
                        .clip(CircleShape)
                        .background(EchoBackground)
                        .border(2.5.dp, EchoCyan, CircleShape),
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
            }
        } else if (!room.clockUnlocked) {
            // Physical locked wooden/glass cabinet door with tactile brass keyhole
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF332114), Color(0xFF1D120B))))
                    .border(2.5.dp, Color(0xFF6B4A27), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Physical brass padlock / keyhole plate
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animatedRattle.roundToInt(), 0) }
                        .size(width = 88.dp, height = 112.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (brassKeySelected) {
                                onUnlockClock()
                            } else {
                                lockRattle = 10f
                                onLockedFeedback()
                            }
                        }
                        .semantics { contentDescription = "Замочная скважина часов" }
                        .testTag("unlock_clock_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        // Padlock shackle
                        drawArc(
                            color = Color(0xFFB58A3C),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(cx - 22f, 10f),
                            size = Size(44f, 44f),
                            style = Stroke(7f)
                        )
                        // Brass lock body
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFDAA84A), Color(0xFF8C6220))),
                            topLeft = Offset(cx - 32f, 36f),
                            size = Size(64f, 62f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(cx - 32f, 36f),
                            size = Size(64f, 62f),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(3f)
                        )
                        // Keyhole cutout
                        drawCircle(ComicInk, radius = 8f, center = Offset(cx, 60f))
                        val slit = Path().apply {
                            moveTo(cx - 4f, 64f)
                            lineTo(cx + 4f, 64f)
                            lineTo(cx + 6f, 84f)
                            lineTo(cx - 6f, 84f)
                            close()
                        }
                        drawPath(slit, ComicInk)
                    }
                }
            }
        } else {
            // 3 physical hanging brass weights on chains — drag each weight directly up/down across 5 notches!
            val left = room.clockWeightLeft.toInt().coerceIn(1, 5)
            val center = room.clockWeightCenter.toInt().coerceIn(1, 5)
            val right = room.clockWeightRight.toInt().coerceIn(1, 5)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A110B))
                    .border(2.dp, Color(0xFF5A3F22), RoundedCornerShape(10.dp))
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraggableClockWeightTrack(
                    level = left,
                    solved = room.paintingShifted,
                    onLevelChange = { next -> onAdjustWeights(next, center, right) },
                    tag = "weight_left_track"
                )
                DraggableClockWeightTrack(
                    level = center,
                    solved = room.paintingShifted,
                    onLevelChange = { next -> onAdjustWeights(left, next, right) },
                    tag = "weight_center_track"
                )
                DraggableClockWeightTrack(
                    level = right,
                    solved = room.paintingShifted,
                    onLevelChange = { next -> onAdjustWeights(left, center, next) },
                    tag = "weight_right_track"
                )
            }
        }
    }
}

@Composable
private fun DraggableClockWeightTrack(
    level: Int,
    solved: Boolean,
    onLevelChange: (Int) -> Unit,
    tag: String
) {
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var draggingFraction by remember { mutableStateOf<Float?>(null) }
    var currentCommittedLevel by remember(level) { mutableIntStateOf(level) }

    fun fractionForLevel(lvl: Int): Float = 0.14f + (lvl - 1) * 0.18f

    fun levelForFraction(frac: Float): Int {
        val raw = ((frac - 0.14f) / 0.18f).roundToInt() + 1
        return raw.coerceIn(1, 5)
    }

    val targetFraction = draggingFraction ?: fractionForLevel(level)
    val smoothFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "weight_chain_y"
    )

    Box(
        modifier = Modifier
            .width(88.dp)
            .height(194.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(RealBackground)
            .border(
                width = 2.dp,
                color = if (solved) SuccessBrass else ComicInk,
                shape = RoundedCornerShape(8.dp)
            )
            .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1).toFloat() }
            .semantics { contentDescription = "Гиря на цепи" }
            .testTag(tag)
            .pointerInput(solved, level) {
                if (solved) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.y / trackHeightPx).coerceIn(0.10f, 0.90f)
                        draggingFraction = frac
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val base = draggingFraction ?: fractionForLevel(currentCommittedLevel)
                        val nextFrac = (base + dragAmount / trackHeightPx).coerceIn(0.10f, 0.90f)
                        draggingFraction = nextFrac
                        val snapped = levelForFraction(nextFrac)
                        if (snapped != currentCommittedLevel) {
                            currentCommittedLevel = snapped
                            onLevelChange(snapped)
                        }
                    },
                    onDragEnd = { draggingFraction = null },
                    onDragCancel = { draggingFraction = null }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            // 5 engraved brass height notches
            for (n in 1..5) {
                val y = size.height * fractionForLevel(n)
                drawLine(
                    color = RealAmber.copy(alpha = 0.28f),
                    start = Offset(10f, y),
                    end = Offset(size.width - 10f, y),
                    strokeWidth = 2f
                )
            }
            val weightY = size.height * smoothFraction
            // Hanging chain links
            drawLine(
                color = RealAmber.copy(alpha = 0.85f),
                start = Offset(cx, 0f),
                end = Offset(cx, weightY - 16f),
                strokeWidth = 4.5f
            )
            // Heavy brass cylinder weight
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    if (solved) listOf(Color(0xFF7CA354), SuccessBrass, Color(0xFF60823E))
                    else listOf(Color(0xFF9C6D24), RealAmber, Color(0xFF7A531A))
                ),
                topLeft = Offset(cx - 20f, weightY - 18f),
                size = Size(40f, 42f),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRoundRect(
                color = ComicInk,
                topLeft = Offset(cx - 20f, weightY - 18f),
                size = Size(40f, 42f),
                cornerRadius = CornerRadius(7f, 7f),
                style = Stroke(2.5f)
            )
        }
    }
}

/**
 * Pure Unsolved Case tactile Door Ghost:
 * No button! Player physically drags/swipes horizontally rightward along the ghost's pointing arm
 * to follow its gesture toward the fireplace and ignite the 3 crimson glyphs.
 */
@Composable
fun DoorGhostPopup(
    room: GameRoom,
    onTriggerGlyphs: () -> Unit,
    onClose: () -> Unit
) {
    var swipeProgress by remember(room.fireplaceGlyphsRevealed) {
        mutableFloatStateOf(if (room.fireplaceGlyphsRevealed) 1f else 0f)
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    ComicPopupFrame(
        title = "Призрак у двери",
        isEcho = true,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(EchoBackground)
                .border(2.dp, EchoCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .onSizeChanged { canvasSize = it }
                .semantics { contentDescription = "Призрак указывает вправо" }
                .testTag("door_ghost_follow_gaze_button")
                .pointerInput(room.fireplaceGlyphsRevealed) {
                    if (room.fireplaceGlyphsRevealed) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            if (dragAmount > 0f) {
                                val width = canvasSize.width.coerceAtLeast(1).toFloat()
                                swipeProgress = (swipeProgress + dragAmount / (width * 0.45f)).coerceIn(0f, 1f)
                                if (swipeProgress >= 0.92f) {
                                    onTriggerGlyphs()
                                }
                            }
                        },
                        onDragEnd = {
                            if (swipeProgress < 0.92f) swipeProgress = 0f
                        },
                        onDragCancel = {
                            if (swipeProgress < 0.92f) swipeProgress = 0f
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Spectral figure on the left pointing rightward toward embers on the right
                val gx = w * 0.28f
                val gy = h * 0.56f
                val body = Path().apply {
                    moveTo(gx, gy - h * 0.24f)
                    lineTo(gx + w * 0.08f, gy - h * 0.08f)
                    lineTo(gx + w * 0.24f, gy - h * 0.04f)
                    lineTo(gx + w * 0.23f, gy + h * 0.03f)
                    lineTo(gx + w * 0.08f, gy + h * 0.05f)
                    lineTo(gx + w * 0.10f, gy + h * 0.38f)
                    lineTo(gx - w * 0.09f, gy + h * 0.38f)
                    lineTo(gx - w * 0.07f, gy - h * 0.08f)
                    close()
                }
                drawPath(body, EchoCyan.copy(alpha = 0.24f))
                drawPath(body, EchoCyan, style = Stroke(3.2f))
                drawCircle(EchoCyan.copy(alpha = 0.28f), radius = h * 0.11f, center = Offset(gx, gy - h * 0.31f))
                drawCircle(EchoCyan, radius = h * 0.11f, center = Offset(gx, gy - h * 0.31f), style = Stroke(3f))

                // Glowing trace extending rightward as player follows the pointing gesture
                val trailStartX = gx + w * 0.24f
                val trailEndX = trailStartX + (w * 0.36f) * swipeProgress
                if (swipeProgress > 0.02f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(EchoCyan, EchoCrimson),
                            startX = trailStartX,
                            endX = trailEndX
                        ),
                        start = Offset(trailStartX, gy - h * 0.01f),
                        end = Offset(trailEndX, gy - h * 0.01f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }

                // Distant crimson hearth glow on the right
                val emberAlpha = 0.14f + swipeProgress * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(EchoCrimson.copy(alpha = emberAlpha), Color.Transparent),
                        center = Offset(w * 0.86f, gy),
                        radius = h * 0.42f
                    ),
                    radius = h * 0.42f,
                    center = Offset(w * 0.86f, gy)
                )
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
        title = "Камин",
        isEcho = true,
        onClose = onClose
    ) {
        if (!room.fireplaceGlyphsRevealed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EchoBackground)
                    .border(1.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Холодный пепел.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = RealTextSecondary
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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
                        borderWidth = 2.dp,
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
        }
    }
}

/**
 * Pure Unsolved Case tactile Painting & Wall Safe:
 * - Before clock weights are solved: dragging the gilded painting rattles slightly and resists.
 * - After clock mechanism unlocks it (`room.paintingShifted`): the painting sits slightly ajar;
 *   player physically slides the painting frame rightward to reveal the dark wall safe,
 *   then taps directly on the Study Key inside!
 */
@Composable
fun PaintingSafePopup(
    room: GameRoom,
    onPickupStudyKey: () -> Unit,
    onLockedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    var slidePx by remember(room.paintingShifted) {
        mutableFloatStateOf(if (room.paintingShifted) 36f else 0f)
    }
    var boxWidthPx by remember { mutableFloatStateOf(1f) }
    val animatedSlidePx by animateFloatAsState(
        targetValue = slidePx,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "painting_slide_px"
    )
    val safeExposed = room.paintingShifted && slidePx >= boxWidthPx * 0.34f

    ComicPopupFrame(
        title = if (safeExposed) "Тайник" else "Картина",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF140D09))
                .border(2.dp, Color(0xFF473321), RoundedCornerShape(10.dp))
                .onSizeChanged { boxWidthPx = it.width.coerceAtLeast(1).toFloat() },
            contentAlignment = Alignment.Center
        ) {
            // Recessed wall safe behind the painting (left-center)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 42.dp)
                    .size(width = 148.dp, height = 148.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0C0806))
                    .border(2.5.dp, Color(0xFF3E2F23), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (room.paintingShifted && !room.studyKeyPickedUp) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .clickable(enabled = safeExposed) { onPickupStudyKey() }
                            .semantics { contentDescription = InventoryItem.STUDY_KEY.title }
                            .testTag("pickup_study_key_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        InventoryItemArt(item = InventoryItem.STUDY_KEY, modifier = Modifier.size(78.dp))
                    }
                }
            }

            // Movable gilded oil-painting frame covering the wall safe
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedSlidePx.roundToInt(), 0) }
                    .size(width = 250.dp, height = 176.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B343E), Color(0xFF1D241E), Color(0xFF15120F))
                        )
                    )
                    .border(8.dp, Color(0xFF7B5B2E), RoundedCornerShape(6.dp))
                    .pointerInput(room.paintingShifted, boxWidthPx) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                if (!room.paintingShifted) {
                                    // Locked resistance: barely budges 8px
                                    slidePx = (slidePx + dragAmount * 0.15f).coerceIn(-8f, 8f)
                                } else {
                                    val maxSlide = boxWidthPx * 0.48f
                                    slidePx = (slidePx + dragAmount).coerceIn(24f, maxSlide)
                                }
                            },
                            onDragEnd = {
                                if (!room.paintingShifted) {
                                    slidePx = 0f
                                    onLockedFeedback()
                                } else {
                                    val maxSlide = boxWidthPx * 0.46f
                                    slidePx = if (slidePx > boxWidthPx * 0.24f) maxSlide else 36f
                                }
                            },
                            onDragCancel = {
                                if (!room.paintingShifted) slidePx = 0f
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Atmospheric moonlit manor silhouette painted on canvas
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    drawCircle(
                        color = Color(0xFFD6B985).copy(alpha = 0.72f),
                        radius = size.minDimension * 0.14f,
                        center = Offset(size.width * 0.74f, size.height * 0.28f)
                    )
                    val hill = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.65f)
                        lineTo(size.width * 0.38f, size.height * 0.45f)
                        lineTo(size.width * 0.68f, size.height * 0.72f)
                        lineTo(size.width, size.height * 0.56f)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(hill, Color(0xFF0E0D0C))
                }
            }
        }
    }
}

@Composable
fun FrontDoorPopup(onClose: () -> Unit) {
    ComicPopupFrame(
        title = "Входная дверь",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1F1610))
                .border(2.dp, Color(0xFF4F3824), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                // Heavy iron chains crisscrossing the oak doors
                drawLine(Color(0xFF5D6268), Offset(0f, h * 0.30f), Offset(w, h * 0.70f), strokeWidth = 10f)
                drawLine(Color(0xFF5D6268), Offset(0f, h * 0.70f), Offset(w, h * 0.30f), strokeWidth = 10f)
                drawCircle(Color(0xFF3E4247), radius = 26f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(ComicInk, radius = 26f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(3.5f))
            }
        }
    }
}

/**
 * Pure Unsolved Case tactile Study Door:
 * Physical heavy oak door with ornate brass keyhole — no shortcut button!
 * Inspector must manually select the Study Key from the bottom inventory strip
 * and tap directly on the keyhole to unlock the door and open the Deduction Board!
 */
@Composable
fun StudyDoorPopup(
    room: GameRoom,
    studyKeySelected: Boolean,
    onOpenDeduction: () -> Unit,
    onLockedFeedback: () -> Unit,
    onClose: () -> Unit
) {
    var rattle by remember { mutableFloatStateOf(0f) }
    val animatedRattle by animateFloatAsState(
        targetValue = rattle,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 700f),
        finishedListener = { rattle = 0f },
        label = "study_door_rattle"
    )

    ComicPopupFrame(
        title = "Дверь в Кабинет",
        isEcho = false,
        onClose = onClose
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2D1D12), Color(0xFF1A100A))))
                .border(2.5.dp, Color(0xFF6B4A27), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Ornate antique brass lock escutcheon & keyhole
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedRattle.roundToInt(), 0) }
                    .size(width = 86.dp, height = 136.dp)
                    .clip(RoundedCornerShape(43.dp))
                    .clickable {
                        if (studyKeySelected && room.studyKeyPickedUp) {
                            onOpenDeduction()
                        } else {
                            rattle = 10f
                            onLockedFeedback()
                        }
                    }
                    .semantics { contentDescription = "Замочная скважина двери в Кабинет" }
                    .testTag("study_door_open_deduction_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFDAA84A), Color(0xFF7B541B))),
                        topLeft = Offset(10f, 8f),
                        size = Size(size.width - 20f, size.height - 16f),
                        cornerRadius = CornerRadius(36f, 36f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(10f, 8f),
                        size = Size(size.width - 20f, size.height - 16f),
                        cornerRadius = CornerRadius(36f, 36f),
                        style = Stroke(3f)
                    )
                    // Keyhole silhouette
                    drawCircle(ComicInk, radius = 10f, center = Offset(cx, cy - 10f))
                    val slit = Path().apply {
                        moveTo(cx - 5f, cy - 4f)
                        lineTo(cx + 5f, cy - 4f)
                        lineTo(cx + 8f, cy + 28f)
                        lineTo(cx - 8f, cy + 28f)
                        close()
                    }
                    drawPath(slit, ComicInk)
                }
            }
        }
    }
}
