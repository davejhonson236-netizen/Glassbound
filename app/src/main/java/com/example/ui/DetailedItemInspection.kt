package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InventoryItem
import com.example.data.PlayerRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealCrimsonAccent
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealParchmentDark
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextOnPaper
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary

/**
 * Unsolved Case-style close-up object inspection popup shown BEFORE an item enters the pocket.
 * Background around the object is softly blurred/dimmed, showing a high-detail prop illustration
 * and an atmospheric question-based mystery observation (no puzzle spoilers).
 */
@Composable
fun UnsolvedCaseItemPickupPopup(
    item: InventoryItem,
    onConfirmPickup: () -> Unit,
    onDismiss: () -> Unit
) {
    ItemSpotlightModalShell(
        item = item,
        bodyText = item.mysteryPrompt,
        isPickupMode = true,
        onConfirmPickup = onConfirmPickup,
        onClose = onDismiss
    )
}

/**
 * Detailed close-up inspection when examining an item already stored inside the Pocket.
 */
@Composable
fun DetailedItemInspectPopup(
    item: InventoryItem,
    onClose: () -> Unit
) {
    ItemSpotlightModalShell(
        item = item,
        bodyText = item.description,
        isPickupMode = false,
        onConfirmPickup = onClose,
        onClose = onClose
    )
}

@Composable
private fun ItemSpotlightModalShell(
    item: InventoryItem,
    bodyText: String,
    isPickupMode: Boolean,
    onConfirmPickup: () -> Unit,
    onClose: () -> Unit
) {
    val isEchoItem = item.ownerRole == PlayerRole.MEDIUM
    val accent = if (isEchoItem) EchoCyan else RealAmber
    val surfaceBg = if (isEchoItem) EchoSurface else RealSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        (if (isEchoItem) EchoBackground else Color(0xFF140F0B)).copy(alpha = 0.58f),
                        Color(0xFF04070A).copy(alpha = 0.88f)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(
                initialScale = 0.9f,
                animationSpec = spring(dampingRatio = 0.78f)
            )
        ) {
            ComicSurface(
                backgroundColor = surfaceBg.copy(alpha = 0.96f),
                borderColor = accent.copy(alpha = 0.78f),
                borderWidth = 1.8.dp,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.86f)
                    .clickable(enabled = false, onClick = {})
                    .testTag(if (isPickupMode) "item_pickup_preview_modal" else "item_inspect_modal")
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("item_preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = RealTextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Illuminated Museum/Detective Close-Up Stage
                        Box(
                            modifier = Modifier
                                .size(width = 216.dp, height = 188.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = if (isEchoItem) {
                                            listOf(
                                                Color(0xFF173A4A),
                                                Color(0xFF0C1F29),
                                                Color(0xFF071117)
                                            )
                                        } else {
                                            listOf(
                                                Color(0xFF3E2D1E),
                                                Color(0xFF1F160F),
                                                Color(0xFF120C08)
                                            )
                                        }
                                    )
                                )
                                .border(1.5.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            DetailedInventoryItemArtwork(
                                item = item,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            )
                        }

                        // Right: Item Title + Newspaper Clues / Mysterious Question Caption + Action
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 264.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )

                            if (item == InventoryItem.NEWSPAPER) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(RealParchment.copy(alpha = 0.14f))
                                        .border(1.dp, RealAmber.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "14 НОЯБРЯ 1924 • НОЧЬ ЗАТМЕНИЯ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RealAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "«Лунное затмение накроет долину в полночь. На закрытом ужине присутствуют: Виктор Вейн, Елена Кроу, доктор Маркус Штерн и старший дворецкий Генрих Вуд.»",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RealParchment.copy(alpha = 0.92f),
                                            lineHeight = 15.sp
                                        )
                                        Text(
                                            text = "«По преданию антикваров, Зеркало Мнемозины в ночь затмения отражает лишь печатный лист с датой этой ночи.»",
                                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                            color = RealAmber.copy(alpha = 0.95f),
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }

                            Text(
                                text = bodyText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic
                                ),
                                color = RealTextPrimary.copy(alpha = 0.92f),
                                lineHeight = 18.sp
                            )

                            if (isPickupMode) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = onConfirmPickup,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = ComicInk
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("confirm_pickup_button")
                                    ) {
                                        Text(
                                            text = "В инвентарь",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    TextButton(
                                        onClick = onClose,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("cancel_pickup_button")
                                    ) {
                                        Text(
                                            text = "Оставить",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = RealTextSecondary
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
 * Top-right Pocket / Satchel corner button placed next to the Hint button.
 * Displays a custom detective pocket icon, item count, and active equipped item thumbnail.
 */
@Composable
fun MinimalPocketCornerButton(
    isEcho: Boolean,
    itemCount: Int,
    selectedItem: InventoryItem?,
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = (if (isEcho) EchoBackground else ComicInk).copy(alpha = if (isOpen) 0.92f else 0.72f)
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(bg)
            .border(
                width = if (isOpen || selectedItem != null) 2.dp else 1.5.dp,
                color = accent.copy(alpha = if (isOpen || selectedItem != null) 0.95f else 0.75f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { contentDescription = "Инвентарь" }
            .testTag("hud_pocket_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Custom Detective Satchel / Pocket Icon
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            // Satchel body
            drawRoundRect(
                color = accent.copy(alpha = 0.24f),
                topLeft = Offset(w * 0.12f, h * 0.30f),
                size = Size(w * 0.76f, h * 0.60f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(w * 0.12f, h * 0.30f),
                size = Size(w * 0.76f, h * 0.60f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(2.2f)
            )
            // Curved flap
            val flap = Path().apply {
                moveTo(w * 0.12f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.60f)
                lineTo(w * 0.88f, h * 0.36f)
            }
            drawPath(flap, accent, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Brass clasp
            drawCircle(accent, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.59f))
            // Top strap
            drawArc(
                color = accent,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.30f, h * 0.08f),
                size = Size(w * 0.40f, h * 0.34f),
                style = Stroke(2.2f)
            )
        }

        Text(
            text = "Инвентарь",
            style = MaterialTheme.typography.labelLarge,
            color = RealTextPrimary
        )

        if (selectedItem != null) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f))
                    .border(1.2.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                InventoryItemArt(item = selectedItem, modifier = Modifier.size(18.dp))
            }
        } else if (itemCount > 0) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f))
                    .border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = itemCount.toString(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
        }
    }
}

/**
 * Top-right expandable Pocket overlay anchored cleanly below the Pocket/Hint buttons.
 * Inspector can equip/select items to use on puzzles or zoom into their close-up;
 * Medium can view shared clues collected by the Inspector.
 */
@Composable
fun PocketDrawerOverlay(
    isEcho: Boolean,
    items: List<InventoryItem>,
    sharedEvidence: List<InventoryItem>,
    selectedItem: InventoryItem?,
    isPuzzleOpen: Boolean,
    onEquipItem: (InventoryItem) -> Unit,
    onInspectItem: (InventoryItem) -> Unit,
    onClose: () -> Unit
) {
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = if (isEcho) EchoSurface else RealSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 64.dp, end = 12.dp, start = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.TopEnd
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut()
        ) {
            ComicSurface(
                backgroundColor = bg.copy(alpha = 0.97f),
                borderColor = accent.copy(alpha = 0.78f),
                borderWidth = 1.8.dp,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .widthIn(min = 250.dp, max = 330.dp)
                    .clickable(enabled = false, onClick = {})
                    .testTag("pocket_drawer")
            ) {
                Column(
                    modifier = Modifier
                        .padding(12.dp)
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEcho) "Инвентарь Эха" else "Инвентарь",
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("pocket_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Закрыть инвентарь",
                                tint = RealTextSecondary
                            )
                        }
                    }

                    if (items.isEmpty() && sharedEvidence.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ComicInk.copy(alpha = 0.35f))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(vertical = 20.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Пока пусто...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        items.forEach { item ->
                            val isSelected = selectedItem == item
                            val slotShape = RoundedCornerShape(9.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(slotShape)
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else ComicInk.copy(alpha = 0.42f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.16f),
                                        shape = slotShape
                                    )
                                    .clickable {
                                        onEquipItem(item)
                                        if (isPuzzleOpen) {
                                            onClose()
                                        }
                                    }
                                    .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("inventory_${item.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background((if (isEcho) EchoBackground else RealBackground).copy(alpha = 0.85f))
                                        .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    InventoryItemArt(item = item, modifier = Modifier.size(30.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) accent else RealTextPrimary
                                    )
                                    if (isSelected) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "В руках",
                                                fontSize = 10.sp,
                                                color = accent
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onInspectItem(item) },
                                    modifier = Modifier.testTag("inspect_${item.name.lowercase()}_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Осмотреть ${item.title}",
                                        tint = RealTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (sharedEvidence.isNotEmpty()) {
                            Text(
                                text = "Улики напарника (осмотр)",
                                style = MaterialTheme.typography.labelSmall,
                                color = RealTextSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            sharedEvidence.forEach { evidence ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ComicInk.copy(alpha = 0.3f))
                                        .border(1.dp, RealAmber.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                        .clickable { onInspectItem(evidence) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InventoryItemArt(item = evidence, modifier = Modifier.size(28.dp))
                                    Text(
                                        text = evidence.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RealAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = "Осмотреть ${evidence.title}",
                                        tint = RealTextSecondary,
                                        modifier = Modifier.size(18.dp)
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

/**
 * High-detail painterly & inked close-up Canvas props for the Unsolved Case inspection view.
 */
@Composable
fun DetailedInventoryItemArtwork(
    item: InventoryItem,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        when (item) {
            InventoryItem.PENCIL -> {
                // Soft table drop shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.48f),
                    topLeft = Offset(w * 0.12f, h * 0.66f),
                    size = Size(w * 0.78f, h * 0.18f)
                )
                // Faint graphite smudge test stroke beneath tip
                drawLine(
                    color = Color(0xFF8C867C).copy(alpha = 0.25f),
                    start = Offset(w * 0.13f, h * 0.74f),
                    end = Offset(w * 0.28f, h * 0.78f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )

                withTransform({
                    rotate(degrees = -28f, pivot = Offset(cx, cy))
                }) {
                    val left = w * 0.14f
                    val right = w * 0.86f
                    val bodyStart = left + w * 0.13f
                    val ferruleStart = right - w * 0.12f
                    val eraserStart = right - w * 0.045f
                    val halfT = h * 0.095f

                    // Eraser
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFD98880), Color(0xFFB55C54), Color(0xFF853E38))
                        ),
                        topLeft = Offset(eraserStart, cy - halfT * 0.88f),
                        size = Size(right - eraserStart, halfT * 1.76f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(eraserStart, cy - halfT * 0.88f),
                        size = Size(right - eraserStart, halfT * 1.76f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(2.6f)
                    )

                    // Ribbed brass ferrule
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFEBD089), Color(0xFFB88836), Color(0xFF6B4B19), Color(0xFFC49442))
                        ),
                        topLeft = Offset(ferruleStart, cy - halfT * 0.96f),
                        size = Size(eraserStart - ferruleStart, halfT * 1.92f)
                    )
                    drawRect(
                        color = ComicInk,
                        topLeft = Offset(ferruleStart, cy - halfT * 0.96f),
                        size = Size(eraserStart - ferruleStart, halfT * 1.92f),
                        style = Stroke(2.5f)
                    )
                    for (rib in 1..3) {
                        val rx = ferruleStart + (eraserStart - ferruleStart) * (rib / 4f)
                        drawLine(ComicInk.copy(alpha = 0.7f), Offset(rx, cy - halfT * 0.9f), Offset(rx, cy + halfT * 0.9f), strokeWidth = 2f)
                    }

                    // 3 shaded hexagonal wooden facets
                    drawRect(
                        color = Color(0xFFE3A842), // Top lit facet
                        topLeft = Offset(bodyStart, cy - halfT),
                        size = Size(ferruleStart - bodyStart, halfT * 0.65f)
                    )
                    drawRect(
                        color = Color(0xFFB97723), // Center warm facet
                        topLeft = Offset(bodyStart, cy - halfT * 0.35f),
                        size = Size(ferruleStart - bodyStart, halfT * 0.75f)
                    )
                    drawRect(
                        color = Color(0xFF7D4B14), // Bottom shadow facet
                        topLeft = Offset(bodyStart, cy + halfT * 0.40f),
                        size = Size(ferruleStart - bodyStart, halfT * 0.60f)
                    )
                    // Subtle facet ridge seams + gold stamp notches
                    drawLine(ComicInk.copy(alpha = 0.32f), Offset(bodyStart, cy - halfT * 0.35f), Offset(ferruleStart, cy - halfT * 0.35f), strokeWidth = 1.6f)
                    drawLine(ComicInk.copy(alpha = 0.40f), Offset(bodyStart, cy + halfT * 0.40f), Offset(ferruleStart, cy + halfT * 0.40f), strokeWidth = 1.6f)
                    drawRect(
                        color = ComicInk,
                        topLeft = Offset(bodyStart, cy - halfT),
                        size = Size(ferruleStart - bodyStart, halfT * 2f),
                        style = Stroke(2.8f)
                    )
                    // Gold foil stamp lines near ferrule
                    drawLine(Color(0xFFFBE49B), Offset(ferruleStart - w * 0.14f, cy), Offset(ferruleStart - w * 0.05f, cy), strokeWidth = 2.2f)

                    // Shaved raw wood cone with notched collar teeth
                    val woodCone = Path().apply {
                        moveTo(bodyStart, cy - halfT)
                        lineTo(bodyStart + w * 0.015f, cy - halfT * 0.4f)
                        lineTo(bodyStart, cy)
                        lineTo(bodyStart + w * 0.015f, cy + halfT * 0.4f)
                        lineTo(bodyStart, cy + halfT)
                        lineTo(left, cy)
                        close()
                    }
                    drawPath(
                        woodCone,
                        Brush.verticalGradient(listOf(Color(0xFFF3DEC0), Color(0xFFD5B084), Color(0xFF9F784E)))
                    )
                    drawPath(woodCone, ComicInk, style = Stroke(2.6f, join = StrokeJoin.Round))
                    // Grain lines on wood cone
                    drawLine(Color(0xFF8C6239).copy(alpha = 0.45f), Offset(bodyStart, cy - halfT * 0.35f), Offset(left + w * 0.045f, cy - halfT * 0.10f), strokeWidth = 1.4f)
                    drawLine(Color(0xFF8C6239).copy(alpha = 0.45f), Offset(bodyStart, cy + halfT * 0.35f), Offset(left + w * 0.045f, cy + halfT * 0.10f), strokeWidth = 1.4f)

                    // Graphite lead cone + specular gleam
                    val leadTip = Path().apply {
                        moveTo(left + w * 0.048f, cy - halfT * 0.36f)
                        lineTo(left, cy)
                        lineTo(left + w * 0.048f, cy + halfT * 0.36f)
                        close()
                    }
                    drawPath(leadTip, Color(0xFF28282B))
                    drawLine(Color(0xFF8A8E96), Offset(left + w * 0.012f, cy - halfT * 0.07f), Offset(left + w * 0.042f, cy - halfT * 0.22f), strokeWidth = 2f)
                    drawPath(leadTip, ComicInk, style = Stroke(2.2f, join = StrokeJoin.Round))
                }
            }

            InventoryItem.NEWSPAPER -> {
                // Soft drop shadow
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.74f, h * 0.74f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Bottom peeking sheet
                withTransform({ rotate(degrees = 4f, pivot = Offset(cx, cy)) }) {
                    drawRoundRect(
                        color = RealParchmentDark,
                        topLeft = Offset(w * 0.14f, h * 0.13f),
                        size = Size(w * 0.72f, h * 0.74f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(w * 0.14f, h * 0.13f),
                        size = Size(w * 0.72f, h * 0.74f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(2.4f)
                    )
                }
                // Main tilted broadsheet front page
                withTransform({ rotate(degrees = -3f, pivot = Offset(cx, cy)) }) {
                    val left = w * 0.13f
                    val top = h * 0.11f
                    val sheetW = w * 0.74f
                    val sheetH = h * 0.76f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(RealParchment, Color(0xFFE7D2AA), RealParchmentDark),
                            start = Offset(left, top),
                            end = Offset(left + sheetW, top + sheetH)
                        ),
                        topLeft = Offset(left, top),
                        size = Size(sheetW, sheetH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(left, top),
                        size = Size(sheetW, sheetH),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(3f)
                    )

                    // Masthead header bars
                    val pad = w * 0.04f
                    drawLine(ComicInk, Offset(left + pad, top + sheetH * 0.14f), Offset(left + sheetW - pad, top + sheetH * 0.14f), strokeWidth = 4f)
                    drawLine(ComicInk, Offset(left + pad, top + sheetH * 0.25f), Offset(left + sheetW - pad, top + sheetH * 0.25f), strokeWidth = 2.5f)
                    // Masthead ink blocks
                    drawRect(ComicInk, topLeft = Offset(left + sheetW * 0.16f, top + sheetH * 0.055f), size = Size(sheetW * 0.68f, sheetH * 0.055f))

                    // Highlighted date bar with red ink circle
                    val dateCenter = Offset(left + sheetW * 0.70f, top + sheetH * 0.195f)
                    drawLine(RealCrimsonAccent, Offset(left + sheetW * 0.10f, top + sheetH * 0.195f), Offset(left + sheetW * 0.35f, top + sheetH * 0.195f), strokeWidth = 3f)
                    drawLine(RealCrimsonAccent, Offset(left + sheetW * 0.50f, top + sheetH * 0.195f), Offset(left + sheetW * 0.88f, top + sheetH * 0.195f), strokeWidth = 3f)
                    drawOval(
                        color = RealCrimsonAccent,
                        topLeft = Offset(dateCenter.x - sheetW * 0.22f, dateCenter.y - sheetH * 0.055f),
                        size = Size(sheetW * 0.44f, sheetH * 0.11f),
                        style = Stroke(2.6f)
                    )

                    // Engraved circular eclipse woodcut frame on the left
                    val artBoxTop = top + sheetH * 0.31f
                    val artBoxLeft = left + pad
                    val artBoxSize = sheetW * 0.38f
                    drawRect(Color(0xFF1F1B18), topLeft = Offset(artBoxLeft, artBoxTop), size = Size(artBoxSize, artBoxSize * 1.05f))
                    drawRect(ComicInk, topLeft = Offset(artBoxLeft, artBoxTop), size = Size(artBoxSize, artBoxSize * 1.05f), style = Stroke(2f))
                    val moonCenter = Offset(artBoxLeft + artBoxSize * 0.5f, artBoxTop + artBoxSize * 0.52f)
                    drawCircle(RealCrimsonAccent, radius = artBoxSize * 0.28f, center = moonCenter)
                    drawCircle(Color(0xFF1F1B18), radius = artBoxSize * 0.22f, center = Offset(moonCenter.x + artBoxSize * 0.09f, moonCenter.y - artBoxSize * 0.04f))

                    // Two justified newspaper text columns
                    val col2Left = artBoxLeft + artBoxSize + pad * 0.7f
                    val col2Right = left + sheetW - pad
                    for (lineIdx in 0..7) {
                        val y = artBoxTop + lineIdx * (sheetH * 0.072f)
                        val startX = if (lineIdx < 5) col2Left else artBoxLeft
                        val wFactor = if (lineIdx == 7) 0.65f else 1f
                        drawLine(
                            color = RealTextOnPaper.copy(alpha = 0.75f),
                            start = Offset(startX, y),
                            end = Offset(startX + (col2Right - startX) * wFactor, y),
                            strokeWidth = if (lineIdx == 0) 3.4f else 2.2f
                        )
                    }

                    // Folded corner shadow
                    val cornerSize = sheetW * 0.14f
                    val curl = Path().apply {
                        moveTo(left + sheetW - cornerSize, top + sheetH)
                        lineTo(left + sheetW, top + sheetH - cornerSize)
                        lineTo(left + sheetW, top + sheetH)
                        close()
                    }
                    drawPath(curl, Color(0xFF8C7351))
                }
            }

            InventoryItem.BRASS_KEY -> {
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.16f, h * 0.65f),
                    size = Size(w * 0.70f, h * 0.16f)
                )
                withTransform({ rotate(degrees = -22f, pivot = Offset(cx, cy)) }) {
                    val bowCenter = Offset(w * 0.28f, cy)
                    val bowR = minOf(w, h) * 0.17f
                    val brassGrad = Brush.linearGradient(
                        listOf(Color(0xFFF6D98E), Color(0xFFC89132), Color(0xFF7B5215)),
                        start = Offset(w * 0.1f, cy - bowR),
                        end = Offset(w * 0.85f, cy + bowR)
                    )

                    // Trefoil pierced antique bow lobes
                    val lobeOffsets = listOf(
                        Offset(0f, -bowR * 0.56f),
                        Offset(-bowR * 0.52f, bowR * 0.28f),
                        Offset(bowR * 0.52f, bowR * 0.28f)
                    )
                    lobeOffsets.forEach { off ->
                        drawCircle(brassGrad, radius = bowR * 0.64f, center = bowCenter + off)
                        drawCircle(ComicInk, radius = bowR * 0.64f, center = bowCenter + off, style = Stroke(2.8f))
                    }
                    drawCircle(brassGrad, radius = bowR * 0.78f, center = bowCenter)
                    drawCircle(Color(0xFF1F160F), radius = bowR * 0.34f, center = bowCenter)
                    drawCircle(ComicInk, radius = bowR * 0.34f, center = bowCenter, style = Stroke(2.2f))

                    // Shaft + turned decorative collars
                    val shaftStart = bowCenter.x + bowR * 0.72f
                    val shaftEnd = w * 0.86f
                    val shaftHalf = h * 0.036f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFF5D88B), Color(0xFFB87F24), Color(0xFF6B4610))),
                        topLeft = Offset(shaftStart, cy - shaftHalf),
                        size = Size(shaftEnd - shaftStart, shaftHalf * 2f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(shaftStart, cy - shaftHalf),
                        size = Size(shaftEnd - shaftStart, shaftHalf * 2f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(2.6f)
                    )
                    // Raised collar rings
                    for (rx in listOf(shaftStart + w * 0.04f, shaftStart + w * 0.08f)) {
                        drawRoundRect(
                            color = Color(0xFFF6D98E),
                            topLeft = Offset(rx, cy - shaftHalf * 1.65f),
                            size = Size(w * 0.022f, shaftHalf * 3.3f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(rx, cy - shaftHalf * 1.65f),
                            size = Size(w * 0.022f, shaftHalf * 3.3f),
                            cornerRadius = CornerRadius(3f, 3f),
                            style = Stroke(2f)
                        )
                    }

                    // Stepped teeth bit with beveled highlights
                    val bit = Path().apply {
                        moveTo(w * 0.67f, cy + shaftHalf)
                        lineTo(w * 0.67f, cy + h * 0.16f)
                        lineTo(w * 0.73f, cy + h * 0.16f)
                        lineTo(w * 0.73f, cy + h * 0.10f)
                        lineTo(w * 0.77f, cy + h * 0.10f)
                        lineTo(w * 0.77f, cy + h * 0.19f)
                        lineTo(w * 0.84f, cy + h * 0.19f)
                        lineTo(w * 0.84f, cy + shaftHalf)
                        close()
                    }
                    drawPath(bit, brassGrad)
                    drawPath(bit, ComicInk, style = Stroke(2.6f, join = StrokeJoin.Round))
                }
            }

            InventoryItem.HANDKERCHIEF -> {
                // Soft silk shadow
                drawOval(
                    color = Color.Black.copy(alpha = 0.42f),
                    topLeft = Offset(w * 0.14f, h * 0.68f),
                    size = Size(w * 0.72f, h * 0.18f)
                )
                // Draped silk cloth polygon with gentle wave edges
                val cloth = Path().apply {
                    moveTo(w * 0.14f, h * 0.25f)
                    quadraticTo(w * 0.48f, h * 0.15f, w * 0.83f, h * 0.18f)
                    quadraticTo(w * 0.89f, h * 0.52f, w * 0.86f, h * 0.78f)
                    quadraticTo(w * 0.52f, h * 0.88f, w * 0.19f, h * 0.82f)
                    quadraticTo(w * 0.11f, h * 0.54f, w * 0.14f, h * 0.25f)
                    close()
                }
                drawPath(
                    cloth,
                    Brush.linearGradient(
                        listOf(Color(0xFFF6ECD9), Color(0xFFE7D6B8), Color(0xFFCBB48F)),
                        start = Offset(w * 0.15f, h * 0.18f),
                        end = Offset(w * 0.85f, h * 0.85f)
                    )
                )
                // Diagonal fold shading crease
                val fold = Path().apply {
                    moveTo(w * 0.16f, h * 0.62f)
                    quadraticTo(w * 0.48f, h * 0.44f, w * 0.83f, h * 0.24f)
                    lineTo(w * 0.85f, h * 0.36f)
                    quadraticTo(w * 0.50f, h * 0.54f, w * 0.18f, h * 0.72f)
                    close()
                }
                drawPath(fold, Color(0xFFB39B77).copy(alpha = 0.28f))
                drawPath(cloth, ComicInk, style = Stroke(3f, join = StrokeJoin.Round))

                // Stitched dashed hem border
                val hem = Path().apply {
                    moveTo(w * 0.19f, h * 0.29f)
                    lineTo(w * 0.78f, h * 0.23f)
                    lineTo(w * 0.81f, h * 0.74f)
                    lineTo(w * 0.23f, h * 0.77f)
                    close()
                }
                drawPath(
                    hem,
                    color = Color(0xFF9F845D).copy(alpha = 0.65f),
                    style = Stroke(
                        width = 1.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                )

                // Layered realistic crimson bloodstains
                drawOval(
                    color = RealCrimsonAccent.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.46f, h * 0.36f),
                    size = Size(w * 0.28f, h * 0.26f)
                )
                drawCircle(
                    color = Color(0xFF6B0F1A).copy(alpha = 0.86f),
                    radius = minOf(w, h) * 0.12f,
                    center = Offset(w * 0.60f, h * 0.48f)
                )
                drawCircle(
                    color = RealCrimsonAccent.copy(alpha = 0.78f),
                    radius = minOf(w, h) * 0.06f,
                    center = Offset(w * 0.49f, h * 0.58f)
                )
                drawCircle(
                    color = Color(0xFF6B0F1A).copy(alpha = 0.72f),
                    radius = minOf(w, h) * 0.035f,
                    center = Offset(w * 0.71f, h * 0.62f)
                )
                drawCircle(
                    color = RealCrimsonAccent.copy(alpha = 0.65f),
                    radius = minOf(w, h) * 0.024f,
                    center = Offset(w * 0.43f, h * 0.45f)
                )

                // Embroidered golden thread monogram "Г.В." in bottom-left corner
                val mx = w * 0.27f
                val my = h * 0.62f
                val gold = Color(0xFFC48B28)
                // Letter "Г"
                drawLine(gold, Offset(mx, my), Offset(mx, my + h * 0.09f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(gold, Offset(mx, my), Offset(mx + w * 0.045f, my), strokeWidth = 3f, cap = StrokeCap.Round)
                // Dot
                drawCircle(gold, radius = 2.2f, center = Offset(mx + w * 0.058f, my + h * 0.085f))
                // Letter "В"
                val vx = mx + w * 0.078f
                drawLine(gold, Offset(vx, my), Offset(vx, my + h * 0.09f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawArc(gold, -90f, 180f, false, topLeft = Offset(vx - 4f, my), size = Size(w * 0.045f, h * 0.045f), style = Stroke(2.8f))
                drawArc(gold, -90f, 180f, false, topLeft = Offset(vx - 4f, my + h * 0.045f), size = Size(w * 0.05f, h * 0.045f), style = Stroke(2.8f))
            }

            InventoryItem.STUDY_KEY -> {
                drawOval(
                    color = Color.Black.copy(alpha = 0.48f),
                    topLeft = Offset(w * 0.14f, h * 0.66f),
                    size = Size(w * 0.74f, h * 0.17f)
                )
                withTransform({ rotate(degrees = -18f, pivot = Offset(cx, cy)) }) {
                    val bowCenter = Offset(w * 0.26f, cy)
                    val bowR = minOf(w, h) * 0.21f
                    val heavyGold = Brush.linearGradient(
                        listOf(Color(0xFFF3CA6C), Color(0xFFC5821E), Color(0xFF5D3809)),
                        start = Offset(w * 0.08f, cy - bowR),
                        end = Offset(w * 0.90f, cy + bowR)
                    )

                    // Baroque 4-lobe clover bow
                    for (angleDeg in listOf(0f, 90f, 180f, 270f)) {
                        val rad = angleDeg * Math.PI / 180.0
                        val off = Offset(
                            (kotlin.math.cos(rad) * bowR * 0.56f).toFloat(),
                            (kotlin.math.sin(rad) * bowR * 0.56f).toFloat()
                        )
                        drawCircle(heavyGold, radius = bowR * 0.54f, center = bowCenter + off)
                        drawCircle(ComicInk, radius = bowR * 0.54f, center = bowCenter + off, style = Stroke(3f))
                    }
                    drawCircle(heavyGold, radius = bowR * 0.72f, center = bowCenter)
                    drawCircle(ComicInk, radius = bowR * 0.72f, center = bowCenter, style = Stroke(2.8f))

                    // Deep ruby-crimson jewel inlay in the heart of the bow
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFE03E52), EchoCrimson, Color(0xFF420810))),
                        radius = bowR * 0.34f,
                        center = bowCenter
                    )
                    drawCircle(ComicInk, radius = bowR * 0.34f, center = bowCenter, style = Stroke(2.4f))
                    drawCircle(Color.White.copy(alpha = 0.55f), radius = bowR * 0.09f, center = Offset(bowCenter.x - bowR * 0.1f, bowCenter.y - bowR * 0.1f))

                    // Heavy fluted shaft
                    val shaftStart = bowCenter.x + bowR * 0.74f
                    val shaftEnd = w * 0.89f
                    val shaftHalf = h * 0.044f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFF3CA6C), Color(0xFFB57618), Color(0xFF5D3809))),
                        topLeft = Offset(shaftStart, cy - shaftHalf),
                        size = Size(shaftEnd - shaftStart, shaftHalf * 2f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(shaftStart, cy - shaftHalf),
                        size = Size(shaftEnd - shaftStart, shaftHalf * 2f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(3f)
                    )

                    // Heavy decorative collar bands
                    for (rx in listOf(shaftStart + w * 0.03f, shaftStart + w * 0.08f, w * 0.62f)) {
                        drawRoundRect(
                            color = Color(0xFFF5D585),
                            topLeft = Offset(rx, cy - shaftHalf * 1.65f),
                            size = Size(w * 0.025f, shaftHalf * 3.3f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        drawRoundRect(
                            color = ComicInk,
                            topLeft = Offset(rx, cy - shaftHalf * 1.65f),
                            size = Size(w * 0.025f, shaftHalf * 3.3f),
                            cornerRadius = CornerRadius(3f, 3f),
                            style = Stroke(2.2f)
                        )
                    }

                    // Intricate mortise warded bit
                    val bit = Path().apply {
                        moveTo(w * 0.67f, cy + shaftHalf)
                        lineTo(w * 0.67f, cy + h * 0.22f)
                        lineTo(w * 0.72f, cy + h * 0.22f)
                        lineTo(w * 0.72f, cy + h * 0.13f)
                        lineTo(w * 0.76f, cy + h * 0.13f)
                        lineTo(w * 0.76f, cy + h * 0.24f)
                        lineTo(w * 0.82f, cy + h * 0.24f)
                        lineTo(w * 0.82f, cy + h * 0.14f)
                        lineTo(w * 0.86f, cy + h * 0.14f)
                        lineTo(w * 0.86f, cy + h * 0.20f)
                        lineTo(w * 0.89f, cy + h * 0.20f)
                        lineTo(w * 0.89f, cy + shaftHalf)
                        close()
                    }
                    drawPath(bit, heavyGold)
                    drawPath(bit, ComicInk, style = Stroke(2.8f, join = StrokeJoin.Round))
                }
            }

            InventoryItem.TUNING_FORK -> {
                drawOval(
                    color = Color.Black.copy(alpha = 0.50f),
                    topLeft = Offset(w * 0.16f, h * 0.72f),
                    size = Size(w * 0.68f, h * 0.16f)
                )
                // Vibrating cyan acoustic resonance rings around tines
                for (ring in 1..3) {
                    drawCircle(
                        color = EchoCyan.copy(alpha = 0.24f / ring),
                        radius = minOf(w, h) * (0.16f + ring * 0.10f),
                        center = Offset(cx, h * 0.34f),
                        style = Stroke(2.2f)
                    )
                }
                withTransform({ rotate(degrees = -16f, pivot = Offset(cx, cy)) }) {
                    val forkSilver = Brush.horizontalGradient(
                        listOf(Color(0xFF8AA8B8), Color(0xFFE7F4FB), Color(0xFF6B8A9B))
                    )
                    // Weighted base ball + stem
                    drawCircle(forkSilver, radius = w * 0.068f, center = Offset(cx, h * 0.85f))
                    drawCircle(ComicInk, radius = w * 0.068f, center = Offset(cx, h * 0.85f), style = Stroke(2.6f))
                    drawRoundRect(
                        brush = forkSilver,
                        topLeft = Offset(cx - w * 0.036f, h * 0.55f),
                        size = Size(w * 0.072f, h * 0.28f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = ComicInk,
                        topLeft = Offset(cx - w * 0.036f, h * 0.55f),
                        size = Size(w * 0.072f, h * 0.28f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(2.4f)
                    )
                    // U-shaped sculpted silver tines
                    val tines = Path().apply {
                        moveTo(w * 0.33f, h * 0.14f)
                        lineTo(w * 0.33f, h * 0.44f)
                        quadraticTo(w * 0.33f, h * 0.58f, cx, h * 0.58f)
                        quadraticTo(w * 0.67f, h * 0.58f, w * 0.67f, h * 0.44f)
                        lineTo(w * 0.67f, h * 0.14f)
                    }
                    drawPath(tines, Color(0xFF1A2B36), style = Stroke(w * 0.095f, cap = StrokeCap.Round))
                    drawPath(tines, forkSilver, style = Stroke(w * 0.065f, cap = StrokeCap.Round))
                    // Raven glyph inlay on stem
                    drawCircle(EchoCyan, radius = w * 0.018f, center = Offset(cx, h * 0.68f))
                    drawLine(EchoCyan, Offset(cx - w * 0.025f, h * 0.74f), Offset(cx + w * 0.025f, h * 0.74f), strokeWidth = 2.2f)
                }
            }

            InventoryItem.MEMORY_CANDLE -> {
                drawOval(
                    color = Color.Black.copy(alpha = 0.50f),
                    topLeft = Offset(w * 0.22f, h * 0.78f),
                    size = Size(w * 0.56f, h * 0.14f)
                )
                // Brass saucer holder
                drawOval(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF6A4E22), Color(0xFFD9AE5F), Color(0xFF6A4E22))),
                    topLeft = Offset(w * 0.24f, h * 0.74f),
                    size = Size(w * 0.52f, h * 0.14f)
                )
                drawOval(
                    color = ComicInk,
                    topLeft = Offset(w * 0.24f, h * 0.74f),
                    size = Size(w * 0.52f, h * 0.14f),
                    style = Stroke(2.6f)
                )
                // Beeswax pillar with melted wax drips
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFBEB299), Color(0xFFF3E6CA), Color(0xFF9C8D73))),
                    topLeft = Offset(w * 0.36f, h * 0.36f),
                    size = Size(w * 0.28f, h * 0.44f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = ComicInk,
                    topLeft = Offset(w * 0.36f, h * 0.36f),
                    size = Size(w * 0.28f, h * 0.44f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(2.8f)
                )
                // Coiled silver rune wire around wax
                for (wy in listOf(0.50f, 0.60f, 0.70f)) {
                    drawLine(
                        color = EchoCyan.copy(alpha = 0.85f),
                        start = Offset(w * 0.36f, h * wy),
                        end = Offset(w * 0.64f, h * (wy + 0.04f)),
                        strokeWidth = 3f
                    )
                }
                // Wick
                drawLine(ComicInk, Offset(cx, h * 0.36f), Offset(cx, h * 0.31f), strokeWidth = 3f)
                // Occult cyan-white flame halo + teardrop flame
                drawCircle(
                    brush = Brush.radialGradient(listOf(EchoCyan.copy(alpha = 0.45f), Color.Transparent)),
                    radius = minOf(w, h) * 0.26f,
                    center = Offset(cx, h * 0.21f)
                )
                val flame = Path().apply {
                    moveTo(cx, h * 0.08f)
                    quadraticTo(w * 0.62f, h * 0.22f, cx, h * 0.32f)
                    quadraticTo(w * 0.38f, h * 0.22f, cx, h * 0.08f)
                    close()
                }
                drawPath(flame, Brush.verticalGradient(listOf(Color.White, EchoCyan, Color(0xFF176F82))))
                drawPath(flame, EchoCyan, style = Stroke(2f))
            }

            InventoryItem.MIRROR_SHARD -> {
                drawOval(
                    color = Color.Black.copy(alpha = 0.52f),
                    topLeft = Offset(w * 0.16f, h * 0.74f),
                    size = Size(w * 0.68f, h * 0.15f)
                )
                // Jagged bevelled glass shard outline
                val shard = Path().apply {
                    moveTo(w * 0.48f, h * 0.10f)
                    lineTo(w * 0.80f, h * 0.32f)
                    lineTo(w * 0.72f, h * 0.84f)
                    lineTo(w * 0.28f, h * 0.80f)
                    lineTo(w * 0.20f, h * 0.36f)
                    close()
                }
                drawPath(
                    shard,
                    Brush.linearGradient(
                        listOf(Color(0xFF1B3A47), Color(0xFF0E1D26), Color(0xFF285566)),
                        start = Offset(w * 0.2f, h * 0.1f),
                        end = Offset(w * 0.8f, h * 0.85f)
                    )
                )
                // Reflection inside the glass: 00:00 clock hands + black-gloved silhouette gripping revolver
                val clockCenter = Offset(w * 0.50f, h * 0.36f)
                drawCircle(EchoCyan.copy(alpha = 0.32f), radius = w * 0.14f, center = clockCenter, style = Stroke(2.2f))
                // Midnight hands pointing straight up to 12
                drawLine(Color.White.copy(alpha = 0.85f), clockCenter, Offset(clockCenter.x, clockCenter.y - w * 0.11f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(EchoCyan, clockCenter, Offset(clockCenter.x + w * 0.02f, clockCenter.y - w * 0.08f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                // Gloved hand & revolver barrel reflection
                val glove = Path().apply {
                    moveTo(w * 0.32f, h * 0.72f)
                    lineTo(w * 0.46f, h * 0.58f)
                    lineTo(w * 0.66f, h * 0.54f)
                    lineTo(w * 0.68f, h * 0.62f)
                    lineTo(w * 0.48f, h * 0.76f)
                    close()
                }
                drawPath(glove, Color(0xFF0B0E11))
                drawPath(glove, EchoCyan.copy(alpha = 0.55f), style = Stroke(2f))
                // Gun muzzle glint + crimson blood speck
                drawCircle(EchoCrimson.copy(alpha = 0.85f), radius = w * 0.045f, center = Offset(w * 0.65f, h * 0.66f))
                // Specular glass highlight bevel & jagged silver edge
                drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.30f, h * 0.34f), Offset(w * 0.54f, h * 0.22f), strokeWidth = 3f)
                drawPath(shard, EchoCyan, style = Stroke(3.2f, join = StrokeJoin.Miter))
            }
        }
    }
}
