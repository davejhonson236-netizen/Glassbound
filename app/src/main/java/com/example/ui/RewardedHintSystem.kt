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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameRoom
import com.example.data.Level1HintEngine
import com.example.data.PlayerRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCrimson
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.EchoTextPrimary
import com.example.ui.theme.EchoTextSecondary
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass
import kotlinx.coroutines.delay

/**
 * Minimalist top-right Hint button inspired by Unsolved Case.
 * The sole visible helper control on screen during gameplay.
 */
@Composable
fun MinimalHintCornerButton(
    isEcho: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = (if (isEcho) EchoBackground else ComicInk).copy(alpha = 0.72f)
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, accent.copy(alpha = 0.75f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("hud_hint_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Lightbulb,
            contentDescription = "Подсказка",
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Подсказка",
            style = MaterialTheme.typography.labelLarge,
            color = RealTextPrimary
        )
    }
}

/**
 * Minimalist Hint modal: shows unlocked hints for the current stage,
 * or prompts the player to watch a rewarded ad to unlock each hint tier.
 */
@Composable
fun RewardedHintModal(
    room: GameRoom,
    role: PlayerRole,
    unlockedHintKeys: Set<String>,
    onStartRewardedAd: (hintKey: String) -> Unit,
    onClose: () -> Unit
) {
    val isEcho = role == PlayerRole.MEDIUM
    val stage = remember(room, role) { Level1HintEngine.resolveStage(room, role) }
    val tier1Key = Level1HintEngine.hintKey(stage.id, 1)
    val tier2Key = Level1HintEngine.hintKey(stage.id, 2)
    val tier1Unlocked = tier1Key in unlockedHintKeys
    val tier2Unlocked = tier2Key in unlockedHintKeys
    val accent = if (isEcho) EchoCyan else RealAmber
    val panelBg = if (isEcho) EchoSurface else RealSurface
    val innerBg = if (isEcho) EchoBackground else RealBackground

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.74f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        ComicSurface(
            backgroundColor = panelBg,
            borderColor = accent.copy(alpha = 0.85f),
            borderWidth = 2.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.86f)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "ПОДСКАЗКА",
                            style = MaterialTheme.typography.titleLarge,
                            color = accent
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("hint_modal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = if (isEcho) EchoTextPrimary else RealTextPrimary
                        )
                    }
                }

                // Tier 1: Soft Nudge
                HintTierCard(
                    title = "Подсказка 1",
                    hintText = stage.softHint,
                    unlocked = tier1Unlocked,
                    accent = accent,
                    bg = innerBg,
                    isEcho = isEcho,
                    buttonTag = "watch_ad_hint_1_button",
                    onWatchAd = { onStartRewardedAd(tier1Key) }
                )

                // Tier 2: Direct Hint (available after Tier 1 is unlocked)
                if (tier1Unlocked) {
                    HintTierCard(
                        title = "Подсказка 2",
                        hintText = stage.directHint,
                        unlocked = tier2Unlocked,
                        accent = accent,
                        bg = innerBg,
                        isEcho = isEcho,
                        buttonTag = "watch_ad_hint_2_button",
                        onWatchAd = { onStartRewardedAd(tier2Key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HintTierCard(
    title: String,
    hintText: String,
    unlocked: Boolean,
    accent: Color,
    bg: Color,
    isEcho: Boolean,
    buttonTag: String,
    onWatchAd: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = 1.5.dp,
                color = if (unlocked) accent.copy(alpha = 0.7f) else Color.Gray.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (unlocked) accent else (if (isEcho) EchoTextSecondary else RealTextSecondary)
            )
            Icon(
                imageVector = if (unlocked) Icons.Default.Verified else Icons.Default.Lock,
                contentDescription = null,
                tint = if (unlocked) SuccessBrass else RealTextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        if (unlocked) {
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isEcho) EchoTextPrimary else RealTextPrimary
            )
        } else {
            Text(
                text = "Посмотрите короткую рекламу, чтобы открыть подсказку.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isEcho) EchoTextSecondary else RealTextSecondary
            )
            ComicButton(
                onClick = onWatchAd,
                containerColor = accent,
                contentColor = ComicInk,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTag)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Смотреть рекламу",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Full-screen Rewarded Ad player modal.
 * Unlocks the requested hint ONLY after the full ad countdown finishes;
 * closing early forfeits the reward.
 */
@Composable
fun RewardedAdPlayerOverlay(
    durationSeconds: Int = 5,
    onRewardEarned: () -> Unit,
    onDismissWithoutReward: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(durationSeconds) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    val adCompleted = secondsLeft <= 0

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ad_backdrop_motion")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ad_shimmer"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0E))
            .clickable(enabled = false, onClick = {})
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("rewarded_ad_overlay")
    ) {
        // Subtle animated cinematic backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF282018).copy(alpha = 0.55f + shimmer * 0.25f),
                        Color(0xFF0A0B0E)
                    ),
                    center = Offset(size.width * (0.35f + shimmer * 0.3f), size.height * 0.45f),
                    radius = size.maxDimension * 0.7f
                )
            )
        }

        // Top ad bar: AD badge + countdown / close
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(RealAmber)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "РЕКЛАМА",
                        style = MaterialTheme.typography.labelSmall,
                        color = ComicInk,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (adCompleted) {
                        "Награда получена"
                    } else {
                        "Подсказка откроется через $secondsLeft с"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (adCompleted) SuccessBrass else RealTextPrimary
                )
            }

            IconButton(
                onClick = {
                    if (adCompleted) {
                        onRewardEarned()
                    } else {
                        showCancelConfirm = true
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("rewarded_ad_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Закрыть рекламу",
                    tint = Color.White
                )
            }
        }

        // Center ad showcase card
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.84f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(RealAmber.copy(alpha = 0.16f))
                    .border(2.dp, RealAmber, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (adCompleted) Icons.Default.Verified else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (adCompleted) SuccessBrass else RealAmber,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "GLASSBOUND • ПАРТНЁРСКИЙ РОЛИК",
                style = MaterialTheme.typography.labelMedium,
                color = RealAmber,
                letterSpacing = 1.5.sp
            )

            Text(
                text = if (adCompleted) {
                    "Просмотр завершён — ваша подсказка готова"
                } else {
                    "Идёт показ рекламного ролика с вознаграждением..."
                },
                style = MaterialTheme.typography.headlineMedium,
                color = RealTextPrimary,
                textAlign = TextAlign.Center
            )

            val progress = ((durationSeconds - secondsLeft).toFloat() / durationSeconds.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                color = if (adCompleted) SuccessBrass else RealAmber,
                trackColor = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            if (adCompleted) {
                ComicButton(
                    onClick = onRewardEarned,
                    containerColor = SuccessBrass,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("rewarded_ad_claim_button")
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Получить подсказку", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Early close warning dialog
        if (showCancelConfirm && !adCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(enabled = false, onClick = {}),
                contentAlignment = Alignment.Center
            ) {
                ComicSurface(
                    backgroundColor = RealSurface,
                    borderColor = EchoCrimson,
                    borderWidth = 2.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.widthIn(max = 400.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Прервать просмотр?",
                            style = MaterialTheme.typography.titleLarge,
                            color = RealTextPrimary
                        )
                        Text(
                            text = "Если закрыть рекламу сейчас, подсказка не откроется.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RealTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComicButton(
                                onClick = { showCancelConfirm = false },
                                containerColor = RealAmber,
                                contentColor = ComicInk,
                                modifier = Modifier.testTag("rewarded_ad_continue_button")
                            ) {
                                Text("Продолжить", style = MaterialTheme.typography.labelLarge)
                            }
                            ComicButton(
                                onClick = onDismissWithoutReward,
                                containerColor = RealBackground,
                                contentColor = EchoCrimson,
                                borderColor = EchoCrimson,
                                modifier = Modifier.testTag("rewarded_ad_forfeit_button")
                            ) {
                                Text("Закрыть", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
