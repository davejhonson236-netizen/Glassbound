package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Illustrated Chapter I Finale («Дверь в Кабинет открыта»).
 * Full-bleed atmospheric artwork of Lord Blackwood's creaking oak Study Door
 * with warm amber & spectral cyan light particles and concise Unsolved Case epilogue.
 */
@Composable
fun LevelCompleteOverlay(
    onRestartSolo: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "epilogue_fx")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "epilogue_drift"
    )
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "epilogue_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk)
    ) {
        // Full-bleed custom Chapter I finale illustration
        Image(
            painter = painterResource(id = R.drawable.img_study_door_epilogue_1797602111280),
            contentDescription = "Тяжёлые двери Кабинета лорда Блэквуда приоткрываются",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Atmospheric dual-world light bloom + gentle floating embers/dust motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Left warm amber lantern beam
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(RealAmber.copy(alpha = 0.24f * breath), Color.Transparent),
                    center = Offset(w * 0.28f, h * 0.46f),
                    radius = w * 0.36f
                ),
                radius = w * 0.36f,
                center = Offset(w * 0.28f, h * 0.46f)
            )
            // Right spectral cyan mirror reflection bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EchoCyan.copy(alpha = 0.22f * breath), Color.Transparent),
                    center = Offset(w * 0.74f, h * 0.46f),
                    radius = w * 0.36f
                ),
                radius = w * 0.36f,
                center = Offset(w * 0.74f, h * 0.46f)
            )
            // Drifting golden & cyan light specks
            for (i in 0 until 22) {
                val seedX = ((i * 73 + 17) % 100) / 100f
                val seedY = ((i * 41 + 9) % 100) / 100f
                val isCyan = i % 2 == 1
                val y = if (isCyan) {
                    (seedY - drift + 1f) % 1f
                } else {
                    (seedY + drift * 0.7f) % 1f
                }
                val x = (seedX + sin((drift * 2f * PI + i).toDouble()).toFloat() * 0.018f).coerceIn(0f, 1f)
                val alpha = 0.25f + 0.55f * sin((y * PI).toDouble()).toFloat().coerceIn(0f, 1f)
                drawCircle(
                    color = (if (isCyan) EchoCyan else RealAmber).copy(alpha = alpha * 0.7f),
                    radius = if (i % 3 == 0) 3.8f else 2.2f,
                    center = Offset(w * x, h * y)
                )
            }
        }

        // Cinema vignette ensuring razor-sharp legibility at the bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ComicInk.copy(alpha = 0.45f),
                        0.38f to Color.Transparent,
                        0.68f to ComicInk.copy(alpha = 0.78f),
                        1.0f to ComicInk.copy(alpha = 0.96f)
                    )
                )
        )

        // Top editorial chapter stamp
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ComicInk.copy(alpha = 0.76f))
                .border(1.dp, RealAmber.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = "ГЛАВА I • ФОЙЕ ПРОЙДЕНО",
                style = MaterialTheme.typography.labelLarge,
                color = EchoCyan
            )
        }

        // Bottom atmospheric epilogue & actions
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Дверь в Кабинет открыта",
                style = MaterialTheme.typography.displayMedium,
                color = RealAmber,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Тяжёлый засов поддаётся ключу из тайника. В глубине особняка ждут ответы на загадку платка «Г.В.» и полуночного отражения в Осколке Мнемозины...",
                style = MaterialTheme.typography.bodyMedium,
                color = RealTextPrimary.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Продолжение следует • Глава II «Кабинет лорда»",
                style = MaterialTheme.typography.labelMedium,
                color = RealTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ComicButton(
                    onClick = onRestartSolo,
                    containerColor = EchoSurface.copy(alpha = 0.92f),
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
