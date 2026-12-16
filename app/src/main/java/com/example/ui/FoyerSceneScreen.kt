package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.HotspotId
import com.example.data.InventoryItem
import com.example.data.PlayerRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.EchoTextPrimary
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class SceneHotspot(
    val id: HotspotId,
    val label: String,
    val xFrac: Float,
    val yFrac: Float,
    val wFrac: Float,
    val hFrac: Float,
    val testTag: String
)

@Composable
fun FoyerSceneScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    onExitToTitle: () -> Unit
) {
    val room = uiState.room
    val role = uiState.activeRole
    val isEcho = role == PlayerRole.MEDIUM
    val hasModalOpen = uiState.activePopup != null ||
        uiState.inspectedItem != null ||
        room?.deductionOpen == true ||
        room?.studyDoorOpened == true

    BackHandler {
        when {
            uiState.inspectedItem != null -> viewModel.inspectInventoryItem(null)
            uiState.activePopup != null -> viewModel.closePopup()
            uiState.whisperPanelOpen -> viewModel.toggleWhisperPanel()
            uiState.glyphNotebookOpen -> viewModel.toggleGlyphNotebook()
            room?.deductionOpen == true && room.studyDoorOpened == false -> viewModel.closeDeductionBoard()
            else -> onExitToTitle()
        }
    }

    val blurModifier = if (hasModalOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(14.dp)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isEcho) EchoBackground else RealBackground)
    ) {
        // 1. Main 16:9 Interactive Foyer Room Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
            contentAlignment = Alignment.Center
        ) {
            if (room != null) {
                InteractiveFoyerCanvas(
                    room = room,
                    role = role,
                    onHotspotClick = { viewModel.openHotspot(it) }
                )
            }
        }

        // Subtle dark vignette when modal is open (especially crisp fallback on API < 31)
        if (hasModalOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ComicInk.copy(alpha = 0.62f))
            )
        }

        // 2. Top Landscape HUD
        if (room != null) {
            FoyerTopHud(
                uiState = uiState,
                room = room,
                onBack = onExitToTitle,
                onSwitchSoloRole = { viewModel.switchSoloRole() },
                onToggleWhisper = { viewModel.toggleWhisperPanel() },
                onOpenDeduction = { viewModel.openDeductionBoard() },
                onShowBanner = { viewModel.showBanner(it) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // 3. Status Toast / Detective Thought Banner
        AnimatedVisibility(
            visible = uiState.statusBanner != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 60.dp, start = 24.dp, end = 24.dp)
        ) {
            uiState.statusBanner?.let { msg ->
                ComicSurface(
                    backgroundColor = if (isEcho) EchoSurface.copy(alpha = 0.96f) else RealParchment,
                    borderColor = if (isEcho) EchoCyan else ComicInk,
                    borderWidth = 2.5.dp,
                    cornerRadius = 8.dp
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEcho) EchoTextPrimary else ComicInk,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 4. Live 5-second Audio-Echo Subtitle Bar (Medium)
        AnimatedVisibility(
            visible = uiState.echoSubtitle != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 70.dp, start = 24.dp, end = 24.dp)
        ) {
            uiState.echoSubtitle?.let { subtitle ->
                ComicSurface(
                    backgroundColor = EchoBackground.copy(alpha = 0.94f),
                    borderColor = EchoCyan,
                    borderWidth = 2.5.dp,
                    cornerRadius = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Аудио-эхо",
                            tint = EchoCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = EchoCyan
                        )
                    }
                }
            }
        }

        // 5. Bottom Compact Dock (Inspector Inventory OR Medium Glyph Notebook Button)
        if (room != null && !hasModalOpen) {
            if (!isEcho) {
                InspectorInventoryDock(
                    items = room.inspectorInventory(),
                    selectedItem = uiState.selectedItem,
                    onSelectItem = { viewModel.selectInventoryItem(it) },
                    onInspectItem = { viewModel.inspectInventoryItem(it) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                MediumBottomDock(
                    room = room,
                    onToggleGlyphNotebook = { viewModel.toggleGlyphNotebook() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 5b. Inventory Clue Close-Up Inspection Popup (Newspaper re-read, Handkerchief monogram, Keys)
        if (uiState.inspectedItem != null) {
            InventoryInspectPopup(
                item = uiState.inspectedItem,
                onClose = { viewModel.inspectInventoryItem(null) }
            )
        }

        // 6. Interactive Popup Zoom Modal
        if (room != null && uiState.activePopup != null) {
            FoyerPopupRouter(
                hotspotId = uiState.activePopup,
                room = room,
                role = role,
                isSolo = uiState.gameMode == GameMode.SOLO_TEST,
                selectedItem = uiState.selectedItem,
                trunkReels = uiState.trunkReels,
                echoPlaying = uiState.echoPlaying,
                echoSubtitle = uiState.echoSubtitle,
                viewModel = viewModel
            )
        }

        // 7. Side Overlays: Glyph Notebook (Medium) & Mirror Whisper Chat (Both)
        if (room != null && uiState.glyphNotebookOpen && isEcho) {
            GlyphNotebookOverlay(
                room = room,
                onUpdateNote = { idx, text -> viewModel.updateGlyphNote(idx, text) },
                onClose = { viewModel.toggleGlyphNotebook() }
            )
        }

        if (room != null && uiState.whisperPanelOpen) {
            MirrorWhisperOverlay(
                role = role,
                whispers = uiState.whispers,
                onSendWhisper = { text, sym -> viewModel.sendWhisper(text, sym) },
                onClose = { viewModel.toggleWhisperPanel() }
            )
        }

        // 8. Shared Deduction Board Finale & Level 1 Completion Screen
        if (room != null && (room.deductionOpen || room.studyDoorOpened)) {
            if (room.studyDoorOpened) {
                LevelCompleteOverlay(
                    onRestartSolo = { viewModel.startSoloTestSession(startWithPrologue = false) },
                    onReturnToTitle = onExitToTitle
                )
            } else {
                DeductionBoardOverlay(
                    room = room,
                    role = role,
                    isSolo = uiState.gameMode == GameMode.SOLO_TEST,
                    feedback = uiState.deductionFeedback,
                    onPickSuspect = { viewModel.pickDeductionSuspect(it) },
                    onPickItem = { viewModel.pickDeductionItem(it) },
                    onConfirm = { viewModel.confirmDeduction() },
                    onClose = { viewModel.closeDeductionBoard() }
                )
            }
        }
    }
}

@Composable
private fun InteractiveFoyerCanvas(
    room: GameRoom,
    role: PlayerRole,
    onHotspotClick: (HotspotId) -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    val infiniteTransition = rememberInfiniteTransition(label = "echo_scene_fx")
    val clockSpinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "echo_clock_spin"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "echo_pulse"
    )
    val paintingShiftFrac by animateFloatAsState(
        targetValue = if (room.paintingShifted) 0.055f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "painting_shift"
    )

    val hotspots = remember(role, room.clockUnlocked, room.fireplaceGlyphsRevealed, room.pencilPickedUp, room.newspaperPickedUp) {
        if (!isEcho) {
            buildList {
                if (!room.pencilPickedUp) {
                    add(SceneHotspot(HotspotId.PENCIL, "Карандаш на столе", 0.03f, 0.70f, 0.08f, 0.09f, "hotspot_pencil"))
                }
                add(SceneHotspot(HotspotId.GUESTBOOK, "Гостевой журнал", 0.08f, 0.60f, 0.125f, 0.095f, "hotspot_guestbook"))
                add(SceneHotspot(HotspotId.ROTARY_PHONE, "Дисковый телефон", 0.12f, 0.49f, 0.10f, 0.11f, "hotspot_phone"))
                add(SceneHotspot(HotspotId.TRUNK, "Дорожный сундук", 0.20f, 0.70f, 0.20f, 0.28f, "hotspot_trunk"))
                add(SceneHotspot(HotspotId.STUDY_DOOR, "Проход в Кабинет", 0.01f, 0.24f, 0.15f, 0.30f, "hotspot_study_door"))
                add(SceneHotspot(HotspotId.FRONT_DOOR, "Входная дверь с цепями", 0.21f, 0.14f, 0.25f, 0.54f, "hotspot_front_door"))
                add(SceneHotspot(HotspotId.MIRROR, "Большое зеркало", 0.51f, 0.24f, 0.13f, 0.48f, "hotspot_mirror"))
                add(SceneHotspot(HotspotId.GRANDFATHER_CLOCK, "Напольные часы", 0.65f, 0.17f, 0.10f, 0.56f, "hotspot_clock"))
                add(SceneHotspot(HotspotId.PAINTING, "Картина над камином", 0.77f, 0.06f, 0.17f, 0.31f, "hotspot_painting"))
                if (!room.newspaperPickedUp) {
                    add(SceneHotspot(HotspotId.NEWSPAPER, "Газета на кресле", 0.83f, 0.70f, 0.14f, 0.16f, "hotspot_newspaper"))
                }
            }
        } else {
            buildList {
                add(SceneHotspot(HotspotId.DESK_GHOST, "Призрак у стола", 0.19f, 0.37f, 0.12f, 0.36f, "hotspot_desk_ghost"))
                add(SceneHotspot(HotspotId.ROTARY_PHONE, "Телефон (Мир Эха)", 0.10f, 0.52f, 0.10f, 0.14f, "hotspot_phone_echo"))
                if (room.clockUnlocked) {
                    add(SceneHotspot(HotspotId.DOOR_GHOST, "Призрак у входной двери", 0.31f, 0.25f, 0.16f, 0.44f, "hotspot_door_ghost"))
                }
                add(SceneHotspot(HotspotId.MIRROR, "Зеркало Мнемозины", 0.51f, 0.24f, 0.13f, 0.48f, "hotspot_mirror_echo"))
                add(SceneHotspot(HotspotId.GRANDFATHER_CLOCK, "Часы (Мир Эха)", 0.65f, 0.17f, 0.10f, 0.56f, "hotspot_clock_echo"))
                add(SceneHotspot(HotspotId.FIREPLACE_GLYPHS, "Глифы над камином", 0.76f, 0.38f, 0.17f, 0.34f, "hotspot_fireplace_glyphs"))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val aspect = 16f / 9f
        val fitModifier = if (maxWidth / maxHeight > aspect) {
            Modifier.fillMaxHeight().aspectRatio(aspect)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspect)
        }

        BoxWithConstraints(
            modifier = fitModifier
                .clip(RoundedCornerShape(6.dp))
                .border(3.dp, ComicInk, RoundedCornerShape(6.dp))
        ) {
            val sceneW = constraints.maxWidth.toFloat()
            val sceneH = constraints.maxHeight.toFloat()

            // Base full-color comic scene illustration
            Image(
                painter = painterResource(
                    id = if (isEcho) R.drawable.img_foyer_echo else R.drawable.img_foyer_real
                ),
                contentDescription = if (isEcho) "Фойе в Мире Эха" else "Фойе в реальном мире",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Dynamic world-state Canvas overlays drawn seamlessly over the scene art
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                if (!isEcho) {
                    // Inspector: if painting shifted, draw dark recessed wall safe & glowing Study Key!
                    if (paintingShiftFrac > 0.005f) {
                        val safeX = w * 0.79f
                        val safeY = h * 0.13f
                        val safeW = w * 0.085f
                        val safeH = h * 0.17f
                        drawRoundRect(
                            color = Color(0xFF140D09),
                            topLeft = Offset(safeX, safeY),
                            size = Size(safeW, safeH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(safeX, safeY),
                            size = Size(safeW, safeH),
                            cornerRadius = CornerRadius(6f, 6f),
                            style = Stroke(4f)
                        )
                        if (!room.studyKeyPickedUp) {
                            drawCircle(
                                color = RealAmber,
                                radius = safeW * 0.18f,
                                center = Offset(safeX + safeW * 0.48f, safeY + safeH * 0.52f)
                            )
                            drawLine(
                                color = RealAmber,
                                start = Offset(safeX + safeW * 0.48f, safeY + safeH * 0.52f),
                                end = Offset(safeX + safeW * 0.48f, safeY + safeH * 0.80f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )
                        }
                        // Shifted painting frame edge
                        drawRoundRect(
                            color = Color(0xFF5A4024).copy(alpha = 0.92f),
                            topLeft = Offset(w * (0.78f + paintingShiftFrac), h * 0.07f),
                            size = Size(w * 0.15f, h * 0.27f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(w * (0.78f + paintingShiftFrac), h * 0.07f),
                            size = Size(w * 0.15f, h * 0.27f),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(4f)
                        )
                    }

                    // Subtle thick ink comic cue for picked-up / unlocked visual feedback
                    if (room.mirrorSynced) {
                        drawRoundRect(
                            color = RealAmber.copy(alpha = 0.25f * pulseAlpha),
                            topLeft = Offset(w * 0.535f, h * 0.29f),
                            size = Size(w * 0.08f, h * 0.36f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                } else {
                    // Medium: Chaos spinning grandfather clock hands right on the clock face!
                    val clockCx = w * 0.694f
                    val clockCy = h * 0.308f
                    val rad = w * 0.017f
                    val angle1 = clockSpinAngle * (PI / 180.0)
                    val angle2 = (-clockSpinAngle * 1.9) * (PI / 180.0)
                    drawCircle(
                        color = EchoCyan.copy(alpha = 0.22f * pulseAlpha),
                        radius = rad * 1.6f,
                        center = Offset(clockCx, clockCy)
                    )
                    drawLine(
                        color = EchoCyan,
                        start = Offset(clockCx, clockCy),
                        end = Offset(
                            clockCx + (cos(angle1) * rad).toFloat(),
                            clockCy + (sin(angle1) * rad).toFloat()
                        ),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = EchoCrimson,
                        start = Offset(clockCx, clockCy),
                        end = Offset(
                            clockCx + (cos(angle2) * rad * 0.78f).toFloat(),
                            clockCy + (sin(angle2) * rad * 0.78f).toFloat()
                        ),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )

                    // Medium: Door Ghost materializes and points to fireplace once Inspector unlocks the clock!
                    if (room.clockUnlocked) {
                        val gx = w * 0.385f
                        val gy = h * 0.45f
                        val ghostPath = Path().apply {
                            moveTo(gx, gy - h * 0.13f)
                            lineTo(gx + w * 0.04f, gy - h * 0.05f)
                            // Pointing arm toward fireplace (right)
                            lineTo(gx + w * 0.11f, gy - h * 0.02f)
                            lineTo(gx + w * 0.105f, gy + h * 0.01f)
                            lineTo(gx + w * 0.04f, gy + h * 0.02f)
                            lineTo(gx + w * 0.045f, gy + h * 0.21f)
                            lineTo(gx - w * 0.045f, gy + h * 0.21f)
                            lineTo(gx - w * 0.035f, gy - h * 0.04f)
                            close()
                        }
                        drawPath(ghostPath, EchoCyan.copy(alpha = 0.28f * pulseAlpha))
                        drawPath(ghostPath, EchoCyan.copy(alpha = 0.92f), style = Stroke(3.5f))
                        drawCircle(
                            color = EchoCyan.copy(alpha = 0.35f * pulseAlpha),
                            radius = w * 0.022f,
                            center = Offset(gx, gy - h * 0.145f)
                        )
                        drawCircle(
                            color = EchoCyan,
                            radius = w * 0.022f,
                            center = Offset(gx, gy - h * 0.145f),
                            style = Stroke(3f)
                        )
                    }

                    // Medium: Blaze crimson glyphs over fireplace once Door Ghost points!
                    if (room.fireplaceGlyphsRevealed) {
                        val glowCenter = Offset(w * 0.855f, h * 0.56f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(EchoCrimson.copy(alpha = 0.42f * pulseAlpha), Color.Transparent),
                                center = glowCenter,
                                radius = w * 0.09f
                            ),
                            radius = w * 0.09f,
                            center = glowCenter
                        )
                    }
                }
            }

            // Proportional clickable hotspots (clean, no cheap glowing rectangles — pure tactile hits!)
            hotspots.forEach { hs ->
                val xPx = (hs.xFrac * sceneW).roundToInt()
                val yPx = (hs.yFrac * sceneH).roundToInt()
                val wDp = maxWidth * hs.wFrac
                val hDp = maxHeight * hs.hFrac
                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = wDp, height = hDp)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(hs.testTag)
                        .semantics { contentDescription = hs.label }
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onHotspotClick(hs.id) }
                        )
                ) {
                    // Subtle comic diegetic plaque ONLY for the Study Doorway passage so player knows where Level 2 leads
                    if (hs.id == HotspotId.STUDY_DOOR) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 6.dp, start = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(RealSurface.copy(alpha = 0.86f))
                                .border(1.5.dp, RealAmber, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "В КАБИНЕТ →",
                                style = MaterialTheme.typography.labelSmall,
                                color = RealAmber
                            )
                        }
                    }
                    // Door Ghost callout when triggered in real time
                    if (hs.id == HotspotId.DOOR_GHOST && !room.fireplaceGlyphsRevealed) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .clip(RoundedCornerShape(4.dp))
                                .background(EchoBackground.copy(alpha = 0.9f))
                                .border(1.5.dp, EchoCyan, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ПРИЗРАК!",
                                style = MaterialTheme.typography.labelSmall,
                                color = EchoCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoyerTopHud(
    uiState: GameUiState,
    room: GameRoom,
    onBack: () -> Unit,
    onSwitchSoloRole: () -> Unit,
    onToggleWhisper: () -> Unit,
    onOpenDeduction: () -> Unit,
    onShowBanner: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEcho = uiState.activeRole == PlayerRole.MEDIUM
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = if (isEcho) EchoSurface.copy(alpha = 0.92f) else RealSurface.copy(alpha = 0.92f)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left cluster: Back + Role Badge + Room Code / Solo Switch
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComicSurface(
                backgroundColor = bg,
                borderColor = ComicInk,
                borderWidth = 2.dp,
                cornerRadius = 8.dp
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("hud_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Выйти в главное меню",
                        tint = RealTextPrimary
                    )
                }
            }

            ComicSurface(
                backgroundColor = bg,
                borderColor = accent,
                borderWidth = 2.dp,
                cornerRadius = 8.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(
                        text = uiState.activeRole.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Text(
                        text = "Фойе • Загадки: ${room.solvedPuzzlesCount()}/3",
                        style = MaterialTheme.typography.labelSmall,
                        color = RealTextSecondary
                    )
                }
            }

            if (uiState.gameMode == GameMode.SOLO_TEST) {
                ComicButton(
                    onClick = onSwitchSoloRole,
                    containerColor = if (isEcho) RealAmber else EchoCyan,
                    contentColor = ComicInk,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("solo_switch_role_button")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isEcho) "За Инспектора" else "За Медиума",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                val partnerJoined = room.memberUids.size >= 2
                ComicSurface(
                    backgroundColor = bg,
                    borderColor = if (partnerJoined) SuccessBrass else RealAmber,
                    borderWidth = 2.dp,
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clip?.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                            onShowBanner("Код комнаты ${room.roomCode} скопирован!")
                        }
                        .testTag("hud_room_code_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (partnerJoined) SuccessBrass else RealAmber)
                        )
                        Column {
                            Text(
                                text = "КОД: ${room.roomCode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = RealTextPrimary
                            )
                            Text(
                                text = if (partnerJoined) "Напарник в сети" else "Ждём напарника...",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (partnerJoined) SuccessBrass else RealAmber
                            )
                        }
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Скопировать код",
                            tint = RealTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Right cluster: Deduction Board button + Mirror Whisper Chat button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val deductionReady = room.isReadyForDeduction()
            ComicButton(
                onClick = onOpenDeduction,
                containerColor = if (deductionReady) RealAmber else bg,
                contentColor = if (deductionReady) ComicInk else RealTextPrimary,
                borderColor = if (deductionReady) ComicInk else accent,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("hud_deduction_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Дедукция", style = MaterialTheme.typography.labelLarge)
            }

            ComicButton(
                onClick = onToggleWhisper,
                containerColor = bg,
                contentColor = EchoCyan,
                borderColor = EchoCyan,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("hud_whisper_button")
            ) {
                BadgedBox(
                    badge = {
                        if (uiState.unreadWhisperCount > 0) {
                            Badge(containerColor = EchoCrimson) {
                                Text("${uiState.unreadWhisperCount}", color = Color.White)
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.ChatBubble, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("Шёпот", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun InspectorInventoryDock(
    items: List<InventoryItem>,
    selectedItem: InventoryItem?,
    onSelectItem: (InventoryItem) -> Unit,
    onInspectItem: (InventoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    ComicSurface(
        backgroundColor = RealSurface.copy(alpha = 0.94f),
        borderColor = ComicInk,
        borderWidth = 3.dp,
        cornerRadius = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "УЛИКИ:",
                style = MaterialTheme.typography.labelMedium,
                color = RealAmber
            )
            if (items.isEmpty()) {
                Text(
                    text = "Осмотрите стол и кресло в фойе",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RealTextSecondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                )
            } else {
                items.forEach { item ->
                    val isSelected = selectedItem == item
                    val shape = RoundedCornerShape(8.dp)
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(shape)
                            .background(if (isSelected) RealAmber.copy(alpha = 0.28f) else RealBackground.copy(alpha = 0.72f))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.5.dp,
                                color = if (isSelected) RealAmber else ComicInk,
                                shape = shape
                            )
                            .clickable { onSelectItem(item) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("inventory_${item.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InventoryItemArt(item = item, modifier = Modifier.size(30.dp))
                        Text(
                            text = item.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) RealAmber else RealTextPrimary
                        )
                    }
                }
                if (selectedItem != null) {
                    ComicButton(
                        onClick = { onInspectItem(selectedItem) },
                        containerColor = RealParchment,
                        contentColor = ComicInk,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("inspect_selected_item_button")
                    ) {
                        Text("Осмотреть", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MediumBottomDock(
    room: GameRoom,
    onToggleGlyphNotebook: () -> Unit,
    modifier: Modifier = Modifier
) {
    ComicSurface(
        backgroundColor = EchoSurface.copy(alpha = 0.94f),
        borderColor = EchoCyan,
        borderWidth = 2.5.dp,
        cornerRadius = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ComicButton(
                onClick = onToggleGlyphNotebook,
                containerColor = EchoCyan,
                contentColor = ComicInk,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("medium_glyph_notebook_button")
            ) {
                Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Блокнот глифов", style = MaterialTheme.typography.labelLarge)
            }

            val intuitionText = when {
                !room.ghostAudioPlayed -> "Эхо шепчет у письменного стола слева..."
                !room.newspaperHeldToMirror -> "Трещина в зеркале отзывается алым светом..."
                !room.clockUnlocked -> "Стрелки напольных часов обезумели — время ждёт ключа..."
                !room.fireplaceGlyphsRevealed -> "Холодная тень шевельнулась у запертой двери..."
                !room.paintingShifted -> "Алые знаки проступили в тепле камина..."
                else -> "Оба мира готовы сложить картину в дневнике дедукции."
            }
            Text(
                text = intuitionText,
                style = MaterialTheme.typography.bodyMedium,
                color = EchoTextPrimary
            )
        }
    }
}
