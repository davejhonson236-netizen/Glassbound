package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InventoryItem
import com.example.data.TrunkSymbol
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealCrimsonAccent
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealParchmentDark

@Composable
fun ComicPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = ComicInk,
    borderWidth: Dp = 3.dp,
    cornerRadius: Dp = 10.dp,
    shadowOffset: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        // Hard cel-shaded comic ink shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(ComicInk.copy(alpha = 0.85f))
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(backgroundColor)
                .border(borderWidth, borderColor, shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ComicSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = ComicInk,
    borderWidth: Dp = 3.dp,
    cornerRadius: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 6.dp,
        content = content
    )
}

@Composable
fun ComicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    borderColor: Color = ComicInk,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.42f),
            disabledContentColor = contentColor.copy(alpha = 0.6f)
        ),
        border = BorderStroke(2.5.dp, borderColor),
        contentPadding = contentPadding,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
        content = content
    )
}

@Composable
fun TrunkSymbolCanvas(
    symbol: TrunkSymbol,
    modifier: Modifier = Modifier,
    strokeColor: Color = ComicInk,
    fillColor: Color = RealAmber,
    glowColor: Color? = null,
    flippedHorizontally: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeW = (w * 0.08f).coerceAtLeast(2.2f)

        fun px(nx: Float): Float = if (flippedHorizontally) w * (1f - nx) else w * nx
        fun py(ny: Float): Float = h * ny

        if (glowColor != null) {
            drawCircle(
                color = glowColor.copy(alpha = 0.22f),
                radius = minOf(w, h) * 0.46f,
                center = Offset(cx, cy)
            )
        }

        when (symbol) {
            TrunkSymbol.MOON -> {
                val path = Path().apply {
                    moveTo(px(0.62f), py(0.16f))
                    cubicTo(px(0.24f), py(0.20f), px(0.22f), py(0.80f), px(0.64f), py(0.84f))
                    cubicTo(px(0.45f), py(0.72f), px(0.46f), py(0.28f), px(0.62f), py(0.16f))
                    close()
                }
                drawPath(path, color = fillColor)
                drawPath(path, color = strokeColor, style = Stroke(strokeW, join = StrokeJoin.Round))
                // Small star beside crescent
                drawCircle(fillColor, radius = w * 0.06f, center = Offset(px(0.72f), py(0.44f)))
                drawCircle(strokeColor, radius = w * 0.06f, center = Offset(px(0.72f), py(0.44f)), style = Stroke(strokeW * 0.7f))
            }

            TrunkSymbol.KEY -> {
                // Antique key head + shaft + teeth
                val headCenter = Offset(px(0.32f), py(0.50f))
                val headR = minOf(w, h) * 0.19f
                drawCircle(fillColor, radius = headR, center = headCenter)
                drawCircle(strokeColor, radius = headR, center = headCenter, style = Stroke(strokeW))
                drawCircle(strokeColor.copy(alpha = 0.4f), radius = headR * 0.36f, center = headCenter)

                val shaftStart = Offset(px(0.49f), py(0.50f))
                val shaftEnd = Offset(px(0.86f), py(0.50f))
                drawLine(strokeColor, shaftStart, shaftEnd, strokeWidth = strokeW * 1.4f, cap = StrokeCap.Round)
                drawLine(fillColor, shaftStart, shaftEnd, strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)
                // Teeth
                drawLine(strokeColor, Offset(px(0.70f), py(0.50f)), Offset(px(0.70f), py(0.68f)), strokeWidth = strokeW * 1.15f, cap = StrokeCap.Round)
                drawLine(strokeColor, Offset(px(0.82f), py(0.50f)), Offset(px(0.82f), py(0.72f)), strokeWidth = strokeW * 1.15f, cap = StrokeCap.Round)
            }

            TrunkSymbol.RAVEN -> {
                // Stylized comic raven silhouette perched with outstretched wing
                val wing = Path().apply {
                    moveTo(px(0.20f), py(0.78f))
                    lineTo(px(0.46f), py(0.52f))
                    lineTo(px(0.30f), py(0.30f))
                    lineTo(px(0.58f), py(0.42f))
                    lineTo(px(0.64f), py(0.24f))
                    lineTo(px(0.84f), py(0.30f))
                    lineTo(px(0.70f), py(0.42f))
                    lineTo(px(0.62f), py(0.72f))
                    lineTo(px(0.36f), py(0.82f))
                    close()
                }
                drawPath(wing, color = fillColor)
                drawPath(wing, color = strokeColor, style = Stroke(strokeW, join = StrokeJoin.Round))
                drawCircle(strokeColor, radius = w * 0.045f, center = Offset(px(0.67f), py(0.32f)))
            }

            TrunkSymbol.HOURGLASS -> {
                val glass = Path().apply {
                    moveTo(px(0.26f), py(0.18f))
                    lineTo(px(0.74f), py(0.18f))
                    lineTo(px(0.54f), py(0.50f))
                    lineTo(px(0.74f), py(0.82f))
                    lineTo(px(0.26f), py(0.82f))
                    lineTo(px(0.46f), py(0.50f))
                    close()
                }
                drawPath(glass, color = fillColor)
                drawPath(glass, color = strokeColor, style = Stroke(strokeW, join = StrokeJoin.Round))
                drawLine(strokeColor, Offset(px(0.20f), py(0.18f)), Offset(px(0.80f), py(0.18f)), strokeWidth = strokeW * 1.2f, cap = StrokeCap.Round)
                drawLine(strokeColor, Offset(px(0.20f), py(0.82f)), Offset(px(0.80f), py(0.82f)), strokeWidth = strokeW * 1.2f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun InventoryItemArt(
    item: InventoryItem,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.07f).coerceAtLeast(2f)

        when (item) {
            InventoryItem.PENCIL -> {
                val body = Path().apply {
                    moveTo(w * 0.18f, h * 0.78f)
                    lineTo(w * 0.74f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.28f, h * 0.88f)
                    close()
                }
                drawPath(body, RealAmber)
                drawPath(body, ComicInk, style = Stroke(sw, join = StrokeJoin.Round))
                val tip = Path().apply {
                    moveTo(w * 0.18f, h * 0.78f)
                    lineTo(w * 0.10f, h * 0.92f)
                    lineTo(w * 0.28f, h * 0.88f)
                    close()
                }
                drawPath(tip, RealParchment)
                drawPath(tip, ComicInk, style = Stroke(sw))
            }

            InventoryItem.NEWSPAPER -> {
                drawRoundRect(
                    color = RealParchment,
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.72f, h * 0.68f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = ComicInk,
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.72f, h * 0.68f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(sw)
                )
                drawLine(ComicInk, Offset(w * 0.22f, h * 0.30f), Offset(w * 0.78f, h * 0.30f), strokeWidth = sw * 1.4f)
                drawLine(ComicInk.copy(alpha = 0.7f), Offset(w * 0.22f, h * 0.46f), Offset(w * 0.56f, h * 0.46f), strokeWidth = sw * 0.8f)
                drawLine(ComicInk.copy(alpha = 0.7f), Offset(w * 0.22f, h * 0.60f), Offset(w * 0.74f, h * 0.60f), strokeWidth = sw * 0.8f)
                drawLine(ComicInk.copy(alpha = 0.7f), Offset(w * 0.22f, h * 0.72f), Offset(w * 0.66f, h * 0.72f), strokeWidth = sw * 0.8f)
            }

            InventoryItem.BRASS_KEY -> {
                drawCircle(RealAmber, radius = w * 0.18f, center = Offset(w * 0.30f, h * 0.50f))
                drawCircle(ComicInk, radius = w * 0.18f, center = Offset(w * 0.30f, h * 0.50f), style = Stroke(sw))
                drawLine(ComicInk, Offset(w * 0.47f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), strokeWidth = sw * 1.7f, cap = StrokeCap.Round)
                drawLine(RealAmber, Offset(w * 0.47f, h * 0.50f), Offset(w * 0.88f, h * 0.50f), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
                drawLine(ComicInk, Offset(w * 0.72f, h * 0.50f), Offset(w * 0.72f, h * 0.68f), strokeWidth = sw * 1.2f)
                drawLine(ComicInk, Offset(w * 0.84f, h * 0.50f), Offset(w * 0.84f, h * 0.66f), strokeWidth = sw * 1.2f)
            }

            InventoryItem.HANDKERCHIEF -> {
                val cloth = Path().apply {
                    moveTo(w * 0.18f, h * 0.24f)
                    lineTo(w * 0.80f, h * 0.16f)
                    lineTo(w * 0.88f, h * 0.78f)
                    lineTo(w * 0.22f, h * 0.86f)
                    close()
                }
                drawPath(cloth, RealParchment)
                drawPath(cloth, ComicInk, style = Stroke(sw, join = StrokeJoin.Round))
                // Crimson bloodstain
                drawCircle(RealCrimsonAccent.copy(alpha = 0.88f), radius = w * 0.17f, center = Offset(w * 0.60f, h * 0.54f))
                drawCircle(RealCrimsonAccent.copy(alpha = 0.7f), radius = w * 0.09f, center = Offset(w * 0.46f, h * 0.66f))
            }

            InventoryItem.STUDY_KEY -> {
                // Ornate heavy dark-gold mansion key
                drawCircle(Color(0xFFD89A2B), radius = w * 0.21f, center = Offset(w * 0.29f, h * 0.50f))
                drawCircle(ComicInk, radius = w * 0.21f, center = Offset(w * 0.29f, h * 0.50f), style = Stroke(sw * 1.2f))
                drawCircle(EchoCrimson, radius = w * 0.08f, center = Offset(w * 0.29f, h * 0.50f))
                drawLine(ComicInk, Offset(w * 0.49f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), strokeWidth = sw * 2f, cap = StrokeCap.Round)
                drawLine(Color(0xFFD89A2B), Offset(w * 0.49f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(ComicInk, Offset(w * 0.68f, h * 0.50f), Offset(w * 0.68f, h * 0.72f), strokeWidth = sw * 1.3f)
                drawLine(ComicInk, Offset(w * 0.80f, h * 0.50f), Offset(w * 0.80f, h * 0.74f), strokeWidth = sw * 1.3f)
                drawLine(ComicInk, Offset(w * 0.88f, h * 0.50f), Offset(w * 0.88f, h * 0.68f), strokeWidth = sw * 1.3f)
            }

            InventoryItem.TUNING_FORK -> {
                val silver = Color(0xFFD7E6EE)
                // Handle stem
                drawLine(EchoCyan, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.50f, h * 0.88f), strokeWidth = sw * 1.8f, cap = StrokeCap.Round)
                drawLine(silver, Offset(w * 0.50f, h * 0.56f), Offset(w * 0.50f, h * 0.88f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawCircle(silver, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.88f))
                // U-tines
                val u = Path().apply {
                    moveTo(w * 0.30f, h * 0.16f)
                    lineTo(w * 0.30f, h * 0.44f)
                    quadraticTo(w * 0.30f, h * 0.60f, w * 0.50f, h * 0.60f)
                    quadraticTo(w * 0.70f, h * 0.60f, w * 0.70f, h * 0.44f)
                    lineTo(w * 0.70f, h * 0.16f)
                }
                drawPath(u, EchoCyan, style = Stroke(sw * 1.8f, cap = StrokeCap.Round))
                drawPath(u, silver, style = Stroke(sw * 0.9f, cap = StrokeCap.Round))
            }

            InventoryItem.MEMORY_CANDLE -> {
                // Blue flame
                val flame = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    quadraticTo(w * 0.66f, h * 0.24f, w * 0.50f, h * 0.34f)
                    quadraticTo(w * 0.34f, h * 0.24f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(flame, EchoCyan)
                drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.23f))
                // Candle wax body
                drawRoundRect(
                    color = RealParchment,
                    topLeft = Offset(w * 0.34f, h * 0.36f),
                    size = Size(w * 0.32f, h * 0.54f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = ComicInk,
                    topLeft = Offset(w * 0.34f, h * 0.36f),
                    size = Size(w * 0.32f, h * 0.54f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(sw)
                )
                drawLine(EchoCyan, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.66f, h * 0.62f), strokeWidth = sw * 0.9f)
            }

            InventoryItem.MIRROR_SHARD -> {
                val shard = Path().apply {
                    moveTo(w * 0.46f, h * 0.12f)
                    lineTo(w * 0.80f, h * 0.36f)
                    lineTo(w * 0.68f, h * 0.86f)
                    lineTo(w * 0.24f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.30f)
                    close()
                }
                drawPath(shard, Color(0xFF1A3A47))
                drawPath(shard, EchoCyan, style = Stroke(sw * 1.2f, join = StrokeJoin.Round))
                drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.36f, h * 0.30f), Offset(w * 0.64f, h * 0.58f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawCircle(EchoCrimson, radius = w * 0.08f, center = Offset(w * 0.58f, h * 0.68f))
            }
        }
    }
}

@Composable
fun HeightGlyphCanvas(
    activeLevel: Int, // 1 = top, 5 = bottom
    modifier: Modifier = Modifier,
    glowColor: Color = EchoCrimson,
    isCalibrated: Boolean = true
) {
    val activeAccent = if (isCalibrated) glowColor else EchoCyan
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        // Vertical spine
        drawLine(
            color = activeAccent.copy(alpha = if (isCalibrated) 0.45f else 0.25f),
            start = Offset(cx, h * 0.10f),
            end = Offset(cx, h * 0.90f),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = activeAccent,
            start = Offset(cx, h * 0.10f),
            end = Offset(cx, h * 0.90f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        for (level in 1..5) {
            val y = h * (0.14f + (level - 1) * 0.18f)
            val isTarget = level == activeLevel
            val halfW = if (isTarget) w * 0.38f else w * 0.16f
            if (isTarget) {
                if (isCalibrated) {
                    drawLine(
                        color = activeAccent.copy(alpha = 0.38f),
                        start = Offset(cx - halfW - 6f, y),
                        end = Offset(cx + halfW + 6f, y),
                        strokeWidth = 14f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(cx - halfW, y),
                        end = Offset(cx + halfW, y),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawLine(
                        color = EchoCyan.copy(alpha = 0.65f),
                        start = Offset(cx - halfW, y),
                        end = Offset(cx + halfW, y),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
                val diamond = Path().apply {
                    moveTo(cx, y - 10f)
                    lineTo(cx + 10f, y)
                    lineTo(cx, y + 10f)
                    lineTo(cx - 10f, y)
                    close()
                }
                drawPath(diamond, activeAccent)
                drawPath(
                    diamond,
                    if (isCalibrated) Color.White else EchoCyan.copy(alpha = 0.6f),
                    style = Stroke(2f)
                )
            } else {
                drawLine(
                    color = activeAccent.copy(alpha = 0.45f),
                    start = Offset(cx - halfW, y),
                    end = Offset(cx + halfW, y),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun ComicTagChip(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(6.dp)
    val baseMod = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(2.dp, ComicInk, shape)
        .let { m ->
            if (onClick != null) m.defaultMinSize(minHeight = 48.dp).clickable(onClick = onClick)
            else m
        }
        .padding(horizontal = 10.dp, vertical = 6.dp)

    Row(
        modifier = baseMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

@Composable
fun WorldStatusPill(
    isEcho: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    val bg = if (isEcho) EchoCyan.copy(alpha = 0.18f) else RealAmber.copy(alpha = 0.22f)
    val fg = if (isEcho) EchoCyan else RealAmber
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(2.dp, fg, shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg
        )
    }
}
