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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.graphics.vector.ImageVector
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
        uiState.pendingPickupItem != null ||
        uiState.pocketOpen ||
        uiState.hintModalOpen ||
        uiState.pauseMenuOpen ||
        uiState.pendingRewardedAdHintKey != null ||
        room?.deductionOpen == true ||
        room?.studyDoorOpened == true

    BackHandler {
        when {
            uiState.pendingRewardedAdHintKey != null -> viewModel.cancelRewardedAdWithoutReward()
            uiState.pendingPickupItem != null -> viewModel.dismissPendingPickup()
            uiState.inspectedItem != null -> viewModel.inspectInventoryItem(null)
            uiState.pocketOpen -> viewModel.closePocket()
            uiState.hintModalOpen -> viewModel.closeHintModal()
            uiState.pauseMenuOpen -> viewModel.closePauseMenu()
            uiState.activePopup != null -> viewModel.closePopup()
            uiState.whisperPanelOpen -> viewModel.toggleWhisperPanel()
            uiState.glyphNotebookOpen -> viewModel.toggleGlyphNotebook()
            room?.deductionOpen == true && !room.studyDoorOpened -> viewModel.closeDeductionBoard()
            else -> viewModel.togglePauseMenu()
        }
    }

    val blurModifier = if (hasModalOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(12.dp)
    } else {
        Modifier
    }

    val hasSubModalOverPopup = uiState.pendingPickupItem != null ||
        uiState.inspectedItem != null ||
        uiState.pocketOpen ||
        uiState.hintModalOpen ||
        uiState.pauseMenuOpen ||
        uiState.pendingRewardedAdHintKey != null

    val popupBlurModifier = if (hasSubModalOverPopup && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(10.dp)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isEcho) EchoBackground else RealBackground)
    ) {
        // 1. Clean Full-Bleed 16:9 Interactive Foyer Room (Zero floating labels or clutter)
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
                    onHotspotClick = { id ->
                        when {
                            id == HotspotId.PENCIL && !isEcho && !room.pencilPickedUp ->
                                viewModel.requestItemPickup(InventoryItem.PENCIL)
                            id == HotspotId.NEWSPAPER && !isEcho && !room.newspaperPickedUp ->
                                viewModel.requestItemPickup(InventoryItem.NEWSPAPER)
                            else -> viewModel.openHotspot(id)
                        }
                    }
                )
            }
        }

        // Subtle dark veil behind open close-ups
        if (hasModalOpen && uiState.pendingRewardedAdHintKey == null && uiState.pendingPickupItem == null && uiState.inspectedItem == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ComicInk.copy(alpha = 0.56f))
            )
        }

        // 2. Ultra-Minimalist Unsolved Case Corners:
        //    - Top-Left: single discreet menu button (≡)
        //    - Top-Right: Inventory («Инвентарь») + Rewarded-Ad Hint («Подсказка»)
        val showCornerHud = room != null &&
            uiState.pendingRewardedAdHintKey == null &&
            uiState.pendingPickupItem == null &&
            uiState.inspectedItem == null &&
            !room.studyDoorOpened

        if (showCornerHud) {
            MinimalMenuCornerButton(
                isEcho = isEcho,
                hasUnreadWhisper = uiState.unreadWhisperCount > 0,
                onClick = { viewModel.togglePauseMenu() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 12.dp, top = 8.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 12.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinimalPocketCornerButton(
                    isEcho = isEcho,
                    itemCount = room.inspectorInventory().size,
                    selectedItem = uiState.selectedItem,
                    isOpen = uiState.pocketOpen,
                    onClick = { viewModel.togglePocket() }
                )

                MinimalHintCornerButton(
                    isEcho = isEcho,
                    onClick = { viewModel.openHintModal() }
                )
            }
        }

        // 3. System-only minimal toast (only e.g. Room Code copied — never puzzle hints)
        AnimatedVisibility(
            visible = uiState.statusBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp)
        ) {
            uiState.statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ComicInk.copy(alpha = 0.84f))
                        .border(1.dp, RealAmber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = RealTextPrimary
                    )
                }
            }
        }

        // 4. Diegetic 5-second Audio-Echo Subtitle (Medium only while playing audio echo)
        AnimatedVisibility(
            visible = uiState.echoSubtitle != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 24.dp, end = 24.dp)
        ) {
            uiState.echoSubtitle?.let { subtitle ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EchoBackground.copy(alpha = 0.9f))
                        .border(1.5.dp, EchoCyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = EchoCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoCyan
                    )
                }
            }
        }

        // 5. Interactive Object Close-Up Modal (also blurs cleanly when item pickup spotlight is open on top)
        if (room != null && uiState.activePopup != null) {
            Box(modifier = Modifier.fillMaxSize().then(popupBlurModifier)) {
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
        }

        // 6. Top-Right Expandable Pocket Drawer (next to Hint)
        if (room != null && uiState.pocketOpen && !room.studyDoorOpened) {
            PocketDrawerOverlay(
                isEcho = isEcho,
                items = room.inspectorInventory(),
                selectedItem = uiState.selectedItem,
                isPuzzleOpen = uiState.activePopup != null,
                onEquipItem = { item -> viewModel.selectInventoryItem(item) },
                onInspectItem = { item -> viewModel.inspectInventoryItem(item) },
                onClose = { viewModel.closePocket() }
            )
        }

        // 7. Unsolved Case Blurred Spotlight Pickup Preview (before adding object to Pocket)
        if (uiState.pendingPickupItem != null) {
            UnsolvedCaseItemPickupPopup(
                item = uiState.pendingPickupItem,
                onConfirmPickup = { viewModel.confirmPendingPickup() },
                onDismiss = { viewModel.dismissPendingPickup() }
            )
        }

        // 8. Inventory Item Close-Up Inspection (opened from Pocket zoom icon)
        if (uiState.inspectedItem != null) {
            InventoryInspectPopup(
                item = uiState.inspectedItem,
                onClose = { viewModel.inspectInventoryItem(null) }
            )
        }

        // 8. Discreet Pause / Tools Menu (accessed from top-left ≡)
        if (room != null && uiState.pauseMenuOpen) {
            FoyerPauseMenuOverlay(
                uiState = uiState,
                room = room,
                onClose = { viewModel.closePauseMenu() },
                onSwitchSoloRole = { viewModel.switchSoloRole() },
                onToggleWhisper = { viewModel.toggleWhisperPanel() },
                onToggleGlyphNotebook = { viewModel.toggleGlyphNotebook() },
                onOpenDeduction = { viewModel.openDeductionBoard() },
                onCopyRoomCode = { viewModel.showBanner("Код $it скопирован") },
                onExitToTitle = onExitToTitle
            )
        }

        // 9. Side Overlays: Glyph Notebook (Medium) & Mirror Whisper Chat (Both)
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

        // 10. Shared Deduction Board & Level 1 Complete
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

        // 11. Rewarded-Ad Hint Modal (Top-Right Hint Button)
        if (room != null && uiState.hintModalOpen && uiState.pendingRewardedAdHintKey == null) {
            RewardedHintModal(
                room = room,
                role = role,
                unlockedHintKeys = uiState.unlockedHintKeys,
                onStartRewardedAd = { key -> viewModel.startRewardedAdForHint(key) },
                onClose = { viewModel.closeHintModal() }
            )
        }

        // 12. Full-Screen Rewarded Ad Player (unlocks hint strictly on completion)
        if (uiState.pendingRewardedAdHintKey != null) {
            RewardedAdPlayerOverlay(
                durationSeconds = 5,
                onRewardEarned = { viewModel.completeRewardedAdAndUnlockHint() },
                onDismissWithoutReward = { viewModel.cancelRewardedAdWithoutReward() }
            )
        }
    }
}

@Composable
private fun MinimalMenuCornerButton(
    isEcho: Boolean,
    hasUnreadWhisper: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = (if (isEcho) EchoBackground else ComicInk).copy(alpha = 0.65f)
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick)
            .testTag("hud_menu_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Меню",
            tint = RealTextPrimary.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
        if (hasUnreadWhisper) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(EchoCrimson)
            )
        }
    }
}

@Composable
private fun FoyerPauseMenuOverlay(
    uiState: GameUiState,
    room: GameRoom,
    onClose: () -> Unit,
    onSwitchSoloRole: () -> Unit,
    onToggleWhisper: () -> Unit,
    onToggleGlyphNotebook: () -> Unit,
    onOpenDeduction: () -> Unit,
    onCopyRoomCode: (String) -> Unit,
    onExitToTitle: () -> Unit
) {
    val context = LocalContext.current
    val isEcho = uiState.activeRole == PlayerRole.MEDIUM
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = if (isEcho) EchoSurface else RealSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.68f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.TopStart
    ) {
        ComicSurface(
            backgroundColor = bg,
            borderColor = accent.copy(alpha = 0.75f),
            borderWidth = 2.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .widthIn(min = 250.dp, max = 310.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.activeRole.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("pause_menu_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть меню",
                            tint = RealTextPrimary
                        )
                    }
                }

                if (uiState.gameMode == GameMode.ONLINE_COOP) {
                    val partnerJoined = room.memberUids.size >= 2
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ComicInk.copy(alpha = 0.45f))
                            .border(
                                1.dp,
                                if (partnerJoined) SuccessBrass else RealAmber.copy(alpha = 0.6f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clip?.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                                onCopyRoomCode(room.roomCode)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("hud_room_code_chip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "КОД: ${room.roomCode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = RealTextPrimary
                            )
                            Text(
                                text = if (partnerJoined) "Напарник подключён" else "Ожидание напарника",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (partnerJoined) SuccessBrass else RealTextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Скопировать код",
                            tint = RealTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    PauseMenuActionRow(
                        icon = Icons.Default.SwapHoriz,
                        label = if (isEcho) "Переключиться: Инспектор Грэм" else "Переключиться: Медиум Эвелин",
                        accent = if (isEcho) RealAmber else EchoCyan,
                        tag = "solo_switch_role_button",
                        onClick = onSwitchSoloRole
                    )
                }

                PauseMenuActionRow(
                    icon = Icons.Default.ChatBubble,
                    label = if (uiState.unreadWhisperCount > 0) {
                        "Шёпот через зеркало (${uiState.unreadWhisperCount})"
                    } else {
                        "Шёпот через зеркало"
                    },
                    accent = EchoCyan,
                    tag = "hud_whisper_button",
                    onClick = onToggleWhisper
                )

                if (isEcho) {
                    PauseMenuActionRow(
                        icon = Icons.Default.EditNote,
                        label = "Блокнот глифов",
                        accent = EchoCyan,
                        tag = "medium_glyph_notebook_button",
                        onClick = onToggleGlyphNotebook
                    )
                }

                PauseMenuActionRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "Доска дедукции",
                    accent = RealAmber,
                    tag = "hud_deduction_button",
                    onClick = onOpenDeduction
                )

                PauseMenuActionRow(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    label = "Выйти в главное меню",
                    accent = RealTextSecondary,
                    tag = "hud_back_button",
                    onClick = onExitToTitle
                )
            }
        }
    }
}

@Composable
private fun PauseMenuActionRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ComicInk.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = RealTextPrimary
        )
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
                    add(SceneHotspot(HotspotId.PENCIL, "Карандаш", 0.03f, 0.70f, 0.08f, 0.09f, "hotspot_pencil"))
                }
                add(SceneHotspot(HotspotId.GUESTBOOK, "Гостевой журнал", 0.08f, 0.60f, 0.125f, 0.095f, "hotspot_guestbook"))
                add(SceneHotspot(HotspotId.ROTARY_PHONE, "Телефон", 0.12f, 0.49f, 0.10f, 0.11f, "hotspot_phone"))
                add(SceneHotspot(HotspotId.TRUNK, "Сундук", 0.20f, 0.70f, 0.20f, 0.28f, "hotspot_trunk"))
                add(SceneHotspot(HotspotId.STUDY_DOOR, "Проход в Кабинет", 0.01f, 0.24f, 0.15f, 0.30f, "hotspot_study_door"))
                add(SceneHotspot(HotspotId.FRONT_DOOR, "Входная дверь", 0.21f, 0.14f, 0.25f, 0.54f, "hotspot_front_door"))
                add(SceneHotspot(HotspotId.MIRROR, "Зеркало", 0.51f, 0.24f, 0.13f, 0.48f, "hotspot_mirror"))
                add(SceneHotspot(HotspotId.GRANDFATHER_CLOCK, "Напольные часы", 0.65f, 0.17f, 0.10f, 0.56f, "hotspot_clock"))
                add(SceneHotspot(HotspotId.PAINTING, "Картина", 0.77f, 0.06f, 0.17f, 0.31f, "hotspot_painting"))
                if (!room.newspaperPickedUp) {
                    add(SceneHotspot(HotspotId.NEWSPAPER, "Газета", 0.83f, 0.70f, 0.14f, 0.16f, "hotspot_newspaper"))
                }
            }
        } else {
            buildList {
                add(SceneHotspot(HotspotId.DESK_GHOST, "Призрак у стола", 0.19f, 0.37f, 0.12f, 0.36f, "hotspot_desk_ghost"))
                add(SceneHotspot(HotspotId.ROTARY_PHONE, "Телефон", 0.10f, 0.52f, 0.10f, 0.14f, "hotspot_phone_echo"))
                if (room.clockUnlocked) {
                    add(SceneHotspot(HotspotId.DOOR_GHOST, "Призрак у двери", 0.31f, 0.25f, 0.16f, 0.44f, "hotspot_door_ghost"))
                }
                add(SceneHotspot(HotspotId.MIRROR, "Зеркало", 0.51f, 0.24f, 0.13f, 0.48f, "hotspot_mirror_echo"))
                add(SceneHotspot(HotspotId.GRANDFATHER_CLOCK, "Часы", 0.65f, 0.17f, 0.10f, 0.56f, "hotspot_clock_echo"))
                add(SceneHotspot(HotspotId.FIREPLACE_GLYPHS, "Камин", 0.76f, 0.38f, 0.17f, 0.34f, "hotspot_fireplace_glyphs"))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val aspect = 16f / 9f
        val fitModifier = if (maxWidth / maxHeight > aspect) {
            Modifier.fillMaxHeight().aspectRatio(aspect)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspect)
        }

        BoxWithConstraints(modifier = fitModifier) {
            val sceneW = constraints.maxWidth.toFloat()
            val sceneH = constraints.maxHeight.toFloat()

            // Base full-color 2D scene illustration
            Image(
                painter = painterResource(
                    id = if (isEcho) R.drawable.img_foyer_echo else R.drawable.img_foyer_real
                ),
                contentDescription = if (isEcho) "Фойе в Мире Эха" else "Фойе в реальном мире",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Diegetic world-state art changes only (no UI text or icons)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                if (!isEcho) {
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

                    if (room.mirrorSynced) {
                        drawRoundRect(
                            color = RealAmber.copy(alpha = 0.22f * pulseAlpha),
                            topLeft = Offset(w * 0.535f, h * 0.29f),
                            size = Size(w * 0.08f, h * 0.36f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                    }
                } else {
                    // Spinning clock hands in Echo World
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

                    // Door Ghost silhouette pointing toward fireplace once clock is unlocked
                    if (room.clockUnlocked) {
                        val gx = w * 0.385f
                        val gy = h * 0.45f
                        val ghostPath = Path().apply {
                            moveTo(gx, gy - h * 0.13f)
                            lineTo(gx + w * 0.04f, gy - h * 0.05f)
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

                    // Crimson glow over fireplace once Door Ghost points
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

            // Pure invisible tactile hotspots — zero floating text, zero glowing icons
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
                )
            }
        }
    }
}
