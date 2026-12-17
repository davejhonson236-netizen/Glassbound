package com.example.ui

import android.media.MediaPlayer
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.EchoSoundEngine
import com.example.data.PlayerRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealCrimsonAccent
import com.example.ui.theme.RealParchment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ComicSfxCue {
    PAPER_LETTER,
    BLIZZARD_WIND,
    SEANCE_CANDLE,
    MIDNIGHT_BLACKOUT,
    GUNSHOT_SHATTER,
    IRON_CHAINS,
    PANEL_POP,
    MIRROR_VORTEX,
    MIRROR_PING,
    DRAMATIC_CHORD,
    HEARTBEAT_FINALE
}

private enum class PanelEntranceStyle {
    SLIDE_LEFT,
    SLIDE_RIGHT,
    SLIDE_TOP,
    SLIDE_BOTTOM,
    SLAM_ZOOM,
    SHARD_UNFOLD,
    CAMEO_BLOOM
}

private enum class PanelFrameGeometry {
    CUT_CORNER_LETTER,
    STEEP_PARALLELOGRAM,
    JAGGED_SHARD_BLAST,
    WIDE_BEVEL_CINEMA,
    OCTAGON_CLOCK,
    DIAGONAL_WEDGE,
    BLADE_LEFT_JAGGED,
    BLADE_RIGHT_JAGGED,
    TILT_TALL_LEFT,
    TILT_TALL_RIGHT,
    CHAMFER_PORTRAIT,
    MEDALLION_HEX
}

private const val BASE_PROLOGUE_MUSIC_VOLUME = 0.80f

private data class ComicBeatSpec(
    val page: Int,
    val stepInPage: Int,
    val durationMs: Long,
    val sfx: ComicSfxCue? = null,
    val duckVolume: Float = BASE_PROLOGUE_MUSIC_VOLUME,
    val duckHoldMs: Long = 0L,
    val triggerFlash: Boolean = false,
    val shakeIntensity: Float = 0f
)

private val PROLOGUE_BEATS = listOf(
    // Page 0: November 1924 • Blackwood Hall & Midnight Murder
    ComicBeatSpec(page = 0, stepInPage = 0, durationMs = 3200L, sfx = ComicSfxCue.PAPER_LETTER, duckVolume = 0.42f, duckHoldMs = 850L),
    ComicBeatSpec(page = 0, stepInPage = 1, durationMs = 3100L),
    ComicBeatSpec(page = 0, stepInPage = 2, durationMs = 3400L),
    ComicBeatSpec(page = 0, stepInPage = 3, durationMs = 2900L, sfx = ComicSfxCue.MIDNIGHT_BLACKOUT, duckVolume = 0.24f, duckHoldMs = 1350L),
    ComicBeatSpec(page = 0, stepInPage = 4, durationMs = 3100L, sfx = ComicSfxCue.GUNSHOT_SHATTER, duckVolume = 0.14f, duckHoldMs = 1850L, triggerFlash = true, shakeIntensity = 18f),
    ComicBeatSpec(page = 0, stepInPage = 5, durationMs = 3400L, sfx = ComicSfxCue.IRON_CHAINS, duckVolume = 0.28f, duckHoldMs = 1100L, shakeIntensity = 8f),
    // Page 1: How the Shattered Mirror Split & Linked Both Heroes
    ComicBeatSpec(page = 1, stepInPage = 0, durationMs = 3500L),
    ComicBeatSpec(page = 1, stepInPage = 1, durationMs = 3700L, sfx = ComicSfxCue.MIRROR_VORTEX, duckVolume = 0.24f, duckHoldMs = 1500L, shakeIntensity = 6f),
    ComicBeatSpec(page = 1, stepInPage = 2, durationMs = 2800L, sfx = ComicSfxCue.MIRROR_PING, duckVolume = 0.38f, duckHoldMs = 950L),
    ComicBeatSpec(page = 1, stepInPage = 3, durationMs = 3100L),
    // Page 2: Why They Can Only Solve the Murder Together
    ComicBeatSpec(page = 2, stepInPage = 0, durationMs = 2900L),
    ComicBeatSpec(page = 2, stepInPage = 1, durationMs = 3500L),
    ComicBeatSpec(page = 2, stepInPage = 2, durationMs = 3600L),
    ComicBeatSpec(page = 2, stepInPage = 3, durationMs = 3800L, sfx = ComicSfxCue.DRAMATIC_CHORD, duckVolume = 0.30f, duckHoldMs = 1200L, shakeIntensity = 10f),
    ComicBeatSpec(page = 2, stepInPage = 4, durationMs = 4000L, sfx = ComicSfxCue.HEARTBEAT_FINALE, duckVolume = 0.26f, duckHoldMs = 1750L)
)

@Composable
fun MotionComicPrologueScreen(
    role: PlayerRole,
    roomCode: String,
    isSolo: Boolean,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentBeatIndex by remember { mutableIntStateOf(0) }
    var soundOn by remember { mutableStateOf(EchoSoundEngine.soundEnabled) }
    val flashAlpha = remember { Animatable(0f) }
    val shakeX = remember { Animatable(0f) }
    val shakeY = remember { Animatable(0f) }
    val musicGain = remember { Animatable(BASE_PROLOGUE_MUSIC_VOLUME) }

    val currentBeat = PROLOGUE_BEATS[currentBeatIndex.coerceIn(0, PROLOGUE_BEATS.lastIndex)]
    val currentPage = currentBeat.page
    val visibleStepOnPage = currentBeat.stepInPage
    val isFinished = currentBeatIndex >= PROLOGUE_BEATS.lastIndex

    // Single unified musical atmosphere looping continuously across all 3 pages of the prologue
    val ambientPlayer = remember {
        runCatching {
            MediaPlayer.create(context, R.raw.bg_glassbound_menu)?.apply {
                isLooping = true
                val vol = if (EchoSoundEngine.soundEnabled) BASE_PROLOGUE_MUSIC_VOLUME else 0f
                setVolume(vol, vol)
                start()
            }
        }.getOrNull()
    }

    // Apply live gain (including smooth audio ducking & mute toggle) to the unified music bed
    LaunchedEffect(soundOn, musicGain.value) {
        runCatching {
            val vol = if (soundOn) musicGain.value.coerceIn(0f, 1f) else 0f
            ambientPlayer?.setVolume(vol, vol)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ambientPlayer?.stop()
                ambientPlayer?.release()
            }
        }
    }

    // Play selective key SFX with smooth music ducking, flash, camera shake & auto-pace
    LaunchedEffect(currentBeatIndex) {
        val beat = PROLOGUE_BEATS[currentBeatIndex]
        val cue = beat.sfx
        if (cue != null) {
            // Smoothly duck unified music down so gunshot / chains / glass / heartbeat punch through clearly
            launch {
                musicGain.animateTo(
                    targetValue = beat.duckVolume,
                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                )
                delay(beat.duckHoldMs)
                musicGain.animateTo(
                    targetValue = BASE_PROLOGUE_MUSIC_VOLUME,
                    animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing)
                )
            }
            launch { playCue(cue) }
        } else {
            // Ensure music rests smoothly at full unified level during quiet exposition panels
            launch {
                musicGain.animateTo(
                    targetValue = BASE_PROLOGUE_MUSIC_VOLUME,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
        }

        if (beat.triggerFlash) {
            launch {
                flashAlpha.snapTo(0.92f)
                flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
        }
        if (beat.shakeIntensity > 0f) {
            launch {
                val amp = beat.shakeIntensity
                val steps = listOf(1f, -0.85f, 0.65f, -0.45f, 0.25f, 0f)
                for (factor in steps) {
                    shakeX.snapTo(amp * factor)
                    shakeY.snapTo(amp * factor * 0.55f)
                    delay(42L)
                }
            }
        }

        if (currentBeatIndex < PROLOGUE_BEATS.lastIndex) {
            delay(beat.durationMs)
            currentBeatIndex += 1
        }
    }

    fun advanceManually() {
        if (currentBeatIndex < PROLOGUE_BEATS.lastIndex) {
            currentBeatIndex += 1
        } else {
            onContinue()
        }
    }

    // Pure jet-black Unsolved Case motion-comic stage with subtle drifting atmospheric dust/snow
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { advanceManually() }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("motion_comic_root")
    ) {
        // Ambient drifting snow (Page 1) or spectral mirror motes (Pages 2-3) on the jet-black backdrop
        CinematicAmbientParticles(isEchoAtmosphere = currentPage > 0)

        // Main comic page stage with subtle camera-shake support
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shakeX.value
                    translationY = shakeY.value
                }
                .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            when (currentPage) {
                0 -> ComicPageOneDynamicMurder(visibleStep = visibleStepOnPage)
                1 -> ComicPageTwoFracturedWorlds(visibleStep = visibleStepOnPage)
                else -> ComicPageThreeCinematicFinale(visibleStep = visibleStepOnPage)
            }
        }

        // Dramatic gunshot / lightning flash overlay
        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFF8E1).copy(alpha = flashAlpha.value))
            )
        }

        // Discreet top-left chapter watermark
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when (currentPage) {
                    0 -> "НОЯБРЬ 1924 • РОКОВАЯ ПОЛНОЧЬ В БЛЭКВУД-ХОЛЛЕ"
                    1 -> "КАК ЗЕРКАЛО СВЯЗАЛО ДВА МИРА"
                    else -> "ПОЧЕМУ РАСКРЫТЬ ДЕЛО МОЖНО ТОЛЬКО ВМЕСТЕ"
                },
                color = RealParchment.copy(alpha = 0.68f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            if (!isSolo && roomCode.isNotBlank()) {
                Text(
                    text = "• #$roomCode",
                    color = RealAmber.copy(alpha = 0.58f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Discreet top-right audio toggle + Skip button
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val next = !soundOn
                    soundOn = next
                    EchoSoundEngine.soundEnabled = next
                },
                modifier = Modifier.testTag("prologue_audio_toggle")
            ) {
                Icon(
                    imageVector = if (soundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (soundOn) "Выключить звук" else "Включить звук",
                    tint = RealParchment.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }

            TextButton(
                onClick = {
                    scope.launch { EchoSoundEngine.playComicPanelPop() }
                    onContinue()
                },
                modifier = Modifier.testTag("prologue_skip_button")
            ) {
                Text(
                    text = "Пропустить",
                    color = RealParchment.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }
        }

        // Bottom bar: page dots + tap prompt + Enter Foyer CTA
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { pageIdx ->
                    val active = pageIdx == currentPage
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 24.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) RealAmber else RealParchment.copy(alpha = 0.25f)
                            )
                    )
                }
            }

            if (!isFinished) {
                Text(
                    text = "Нажмите на экран, чтобы ускорить кадр",
                    color = RealParchment.copy(alpha = 0.44f),
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            AnimatedVisibility(
                visible = isFinished,
                enter = fadeIn(tween(340)) + scaleIn(initialScale = 0.88f),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Button(
                    onClick = {
                        scope.launch { EchoSoundEngine.playUnlockLatch() }
                        onContinue()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RealCrimsonAccent,
                        contentColor = RealParchment
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier
                        .border(1.5.dp, RealAmber.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .testTag("prologue_enter_foyer_button")
                ) {
                    Text(
                        text = "ПРОДОЛЖИТЬ",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private suspend fun playCue(cue: ComicSfxCue) {
    when (cue) {
        ComicSfxCue.PAPER_LETTER -> EchoSoundEngine.playPaperLetterOpen()
        ComicSfxCue.BLIZZARD_WIND -> EchoSoundEngine.playBlizzardWind()
        ComicSfxCue.SEANCE_CANDLE -> EchoSoundEngine.playCandleAndSeanceHum()
        ComicSfxCue.MIDNIGHT_BLACKOUT -> EchoSoundEngine.playMidnightClockAndBlackout()
        ComicSfxCue.GUNSHOT_SHATTER -> EchoSoundEngine.playGunshotAndMirrorShatter()
        ComicSfxCue.IRON_CHAINS -> EchoSoundEngine.playChainRattle()
        ComicSfxCue.PANEL_POP -> EchoSoundEngine.playComicPanelPop()
        ComicSfxCue.MIRROR_VORTEX -> EchoSoundEngine.playMirrorVortexPull()
        ComicSfxCue.MIRROR_PING -> EchoSoundEngine.playMirrorAlertPing()
        ComicSfxCue.DRAMATIC_CHORD -> EchoSoundEngine.playDramaticChord()
        ComicSfxCue.HEARTBEAT_FINALE -> EchoSoundEngine.playHeartbeatMirrorFinale()
    }
}

// =============================================================================
// PAGE 1 — VARIED ASYMMETRIC GRAPHIC-NOVEL SHAPES (6 FULL-ART HAND-INKED PANELS)
// =============================================================================

@Composable
private fun ComicPageOneDynamicMurder(visibleStep: Int) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Row: asymmetric 35% / 36% / 29% with distinct cut-corner, steep parallelogram & jagged shard frames
        Row(
            modifier = Modifier
                .weight(1.06f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Beat 0: Gloved hands breaking the crimson wax seal (Cut-Corner frame, glides from left)
            CinematicComicPanel(
                visible = visibleStep >= 0,
                geometry = PanelFrameGeometry.CUT_CORNER_LETTER,
                entrance = PanelEntranceStyle.SLIDE_LEFT,
                accentBorder = RealAmber.copy(alpha = 0.55f),
                modifier = Modifier
                    .weight(0.34f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_letter_closeup_1797514859614,
                    srcLeft = 0.02f,
                    srcTop = 0.02f,
                    srcRight = 0.98f,
                    srcBottom = 0.98f
                )
                ComicCaptionBox(
                    text = "ПИСЬМО ЛОРДА БЛЭКВУДА",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Инспектор Грэм, спешите:\nв полночь меня убьют!»",
                        tailAtBottom = false
                    )
                }
            }

            // Beat 2: Lord Blackwood unveiling the Mirror before Female Medium Evelyn & 4 guests (Steep parallelogram, drops from top)
            CinematicComicPanel(
                visible = visibleStep >= 2,
                geometry = PanelFrameGeometry.STEEP_PARALLELOGRAM,
                entrance = PanelEntranceStyle.SLIDE_TOP,
                accentBorder = EchoCyan.copy(alpha = 0.55f),
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_seance_evelyn_1797514860974,
                    srcLeft = 0.04f,
                    srcTop = 0.04f,
                    srcRight = 0.96f,
                    srcBottom = 0.96f
                )
                ComicCaptionBox(
                    text = "В ТОТ ЖЕ ВЕЧЕР В ОСОБНЯКЕ",
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 6.dp)
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 10.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Эвелин, пробудите Зеркало —\nоно хранит память прошлого!»",
                        tailAtBottom = true
                    )
                }
            }

            // Beat 4: Gunshot + Mirror shattering (Jagged explosive shard frame, high-impact slam zoom!)
            CinematicComicPanel(
                visible = visibleStep >= 4,
                geometry = PanelFrameGeometry.JAGGED_SHARD_BLAST,
                entrance = PanelEntranceStyle.SLAM_ZOOM,
                accentBorder = Color(0xFFFFE082).copy(alpha = 0.8f),
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_gunshot_shatter_1797512461250,
                    srcLeft = 0.05f,
                    srcTop = 0.05f,
                    srcRight = 0.95f,
                    srcBottom = 0.95f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    ComicSfxBurst(text = "БАХ!", fillColor = Color(0xFFFFF3C4))
                }
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 28.dp, end = 6.dp)
                ) {
                    ComicSfxBurst(text = "ТР-Р-РЕСК!", fillColor = Color(0xFFE0F7FA))
                }
                ComicCaptionBox(
                    text = "ПУЛЯ РАСКОЛОЛА ЗЕРКАЛО",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp)
                )
            }
        }

        // Bottom Row: asymmetric 38% / 29% / 33% with wide cinema bevel, octagonal clock lens & diagonal iron wedge
        Row(
            modifier = Modifier
                .weight(0.94f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Beat 1: Graham in the howling snowstorm under blood lunar eclipse (Wide beveled strip, glides up)
            CinematicComicPanel(
                visible = visibleStep >= 1,
                geometry = PanelFrameGeometry.WIDE_BEVEL_CINEMA,
                entrance = PanelEntranceStyle.SLIDE_BOTTOM,
                accentBorder = RealAmber.copy(alpha = 0.5f),
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_graham_storm_1797512458693,
                    srcLeft = 0.045f,
                    srcTop = 0.05f,
                    srcRight = 0.955f,
                    srcBottom = 0.95f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                ) {
                    ComicSfxBurst(text = "БУРАН!")
                }
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Снег отрезал особняк от мира,\nно я обязан успеть до полуночи!»",
                        tailAtBottom = false
                    )
                }
            }

            // Beat 3: Crimson-lit midnight grandfather clock XII & sparking chandelier (Octagonal zoom lens, slam zoom!)
            CinematicComicPanel(
                visible = visibleStep >= 3,
                geometry = PanelFrameGeometry.OCTAGON_CLOCK,
                entrance = PanelEntranceStyle.SLAM_ZOOM,
                accentBorder = RealCrimsonAccent.copy(alpha = 0.78f),
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_midnight_chains_1797514861708,
                    srcLeft = 0.24f,
                    srcTop = 0.02f,
                    srcRight = 0.76f,
                    srcBottom = 0.58f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 10.dp)
                ) {
                    ComicSfxBurst(text = "БОМ! КЛАЦ!")
                }
                ComicCaptionBox(
                    text = "00:00 • СВЕТ ВНЕЗАПНО ПОГАС",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
            }

            // Beat 5: Heavy rusted chains & wrought-iron padlock slamming across doors (Diagonal wedge, glides from right)
            CinematicComicPanel(
                visible = visibleStep >= 5,
                geometry = PanelFrameGeometry.DIAGONAL_WEDGE,
                entrance = PanelEntranceStyle.SLIDE_RIGHT,
                accentBorder = RealParchment.copy(alpha = 0.45f),
                modifier = Modifier
                    .weight(0.34f)
                    .fillMaxHeight()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_midnight_chains_1797514861708,
                    srcLeft = 0.22f,
                    srcTop = 0.42f,
                    srcRight = 1.0f,
                    srcBottom = 1.0f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 7.dp)
                ) {
                    ComicSfxBurst(text = "ЛЯЗГ!")
                }
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Лорд убит, а все двери\nзаперты изнутри!»",
                        tailAtBottom = false
                    )
                }
            }
        }
    }
}

// =============================================================================
// PAGE 2 — JAGGED MIRROR-FRACTURE BLADES & TALL REACTION PANELS
// =============================================================================

@Composable
private fun ComicPageTwoFracturedWorlds(visibleStep: Int) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Beat 0: Graham in locked Real World foyer (01:00) — right edge jagged like shattered mirror!
        CinematicComicPanel(
            visible = visibleStep >= 0,
            geometry = PanelFrameGeometry.BLADE_LEFT_JAGGED,
            entrance = PanelEntranceStyle.SLIDE_LEFT,
            accentBorder = RealAmber.copy(alpha = 0.7f),
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
        ) { bubbleVisible ->
            StaticCroppedComicImage(
                drawableRes = R.drawable.comic_two_worlds_evelyn_1797514862603,
                srcLeft = 0.0f,
                srcTop = 0.0f,
                srcRight = 0.47f,
                srcBottom = 1.0f
            )
            ComicCaptionBox(
                text = "ГРЭМ • РЕАЛЬНОСТЬ • 01:00",
                backgroundColor = RealAmber,
                textColor = ComicInk,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                ComicSpeechBubble(
                    text = "«Я опоздал на час! Гости\nзаперлись, а следы стёрты!»",
                    tailAtBottom = false
                )
            }
        }

        // Beat 1: Female Medium Evelyn unconscious in séance chair, spirit pulled into the Mirror crack!
        CinematicComicPanel(
            visible = visibleStep >= 1,
            geometry = PanelFrameGeometry.BLADE_RIGHT_JAGGED,
            entrance = PanelEntranceStyle.SHARD_UNFOLD,
            accentBorder = EchoCyan.copy(alpha = 0.85f),
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
        ) { bubbleVisible ->
            StaticCroppedComicImage(
                drawableRes = R.drawable.comic_two_worlds_evelyn_1797514862603,
                srcLeft = 0.52f,
                srcTop = 0.0f,
                srcRight = 1.0f,
                srcBottom = 1.0f
            )
            ComicCaptionBox(
                text = "ЭВЕЛИН • МИР ЭХА • 23:45",
                backgroundColor = EchoCyan,
                textColor = ComicInk,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            )
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                ComicSpeechBubble(
                    text = "«Выстрел затянул мой дух в трещину —\nза полчаса до смерти лорда!»",
                    tailAtBottom = false
                )
            }
        }

        // Beat 2: Graham hears the mirror hum (slanted dramatic vertical strip)
        CinematicComicPanel(
            visible = visibleStep >= 2,
            geometry = PanelFrameGeometry.TILT_TALL_LEFT,
            entrance = PanelEntranceStyle.SLIDE_BOTTOM,
            accentBorder = RealAmber.copy(alpha = 0.6f),
            modifier = Modifier
                .weight(0.84f)
                .fillMaxHeight()
        ) { bubbleVisible ->
            StaticCroppedComicImage(
                drawableRes = R.drawable.comic_mirror_contact_evelyn_1797514863870,
                srcLeft = 0.01f,
                srcTop = 0.02f,
                srcRight = 0.45f,
                srcBottom = 0.95f
            )
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
            ) {
                ComicSfxBurst(text = "ВЗЗЗ...", fillColor = Color(0xFFFFF8E1))
            }
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 34.dp, end = 10.dp)
            ) {
                ComicQuestionBubble()
            }
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
            ) {
                ComicSpeechBubble(
                    text = "«Постойте... Из старого\nзеркала звучит голос?!»",
                    tailAtBottom = false
                )
            }
        }

        // Beat 3: Evelyn hears Graham across the glass (counter-slanted vertical strip)
        CinematicComicPanel(
            visible = visibleStep >= 3,
            geometry = PanelFrameGeometry.TILT_TALL_RIGHT,
            entrance = PanelEntranceStyle.SLIDE_TOP,
            accentBorder = EchoCyan.copy(alpha = 0.72f),
            modifier = Modifier
                .weight(0.84f)
                .fillMaxHeight()
        ) { bubbleVisible ->
            StaticCroppedComicImage(
                drawableRes = R.drawable.comic_mirror_contact_evelyn_1797514863870,
                srcLeft = 0.56f,
                srcTop = 0.02f,
                srcRight = 0.99f,
                srcBottom = 0.95f
            )
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
            ) {
                ComicSfxBurst(text = "Ш-Ш-Ш...", fillColor = Color(0xFFE0F7FA))
            }
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 34.dp, start = 10.dp)
            ) {
                ComicQuestionBubble()
            }
            StaggeredComicOverlay(
                visible = bubbleVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
            ) {
                ComicSpeechBubble(
                    text = "«Сквозь стекло я слышу\nживого в реальном доме!»",
                    tailAtBottom = false
                )
            }
        }
    }
}

// =============================================================================
// PAGE 3 — ASYMMETRIC CINEMATIC FINALE WITH HEX-MEDALLION PALM TOUCH CAMEO
// =============================================================================

@Composable
private fun ComicPageThreeCinematicFinale(visibleStep: Int) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Side (51%): Wide split panorama + two chamfered hero portraits
        Column(
            modifier = Modifier
                .weight(0.51f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Beat 0: Dual Foyer split by glowing fracture
            CinematicComicPanel(
                visible = visibleStep >= 0,
                geometry = PanelFrameGeometry.WIDE_BEVEL_CINEMA,
                entrance = PanelEntranceStyle.SLIDE_TOP,
                accentBorder = EchoCyan.copy(alpha = 0.6f),
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxWidth()
            ) { _ ->
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        StaticCroppedComicImage(
                            drawableRes = R.drawable.img_foyer_real,
                            srcLeft = 0.05f,
                            srcTop = 0.14f,
                            srcRight = 0.95f,
                            srcBottom = 0.86f
                        )
                    }
                    Box(
                        Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(listOf(RealAmber, EchoCyan, Color.White, EchoCyan))
                            )
                    )
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        StaticCroppedComicImage(
                            drawableRes = R.drawable.img_foyer_echo,
                            srcLeft = 0.05f,
                            srcTop = 0.14f,
                            srcRight = 0.95f,
                            srcBottom = 0.86f
                        )
                    }
                }
                ComicCaptionBox(
                    text = "ВСЕ ЗЕРКАЛА ДОМА СВЯЗАЛИ НАСТОЯЩЕЕ И ПРОШЛОЕ",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )
            }

            // Bottom-Left Row: Graham & Female Medium Evelyn explaining WHY they need each other
            Row(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Beat 1: Inspector Graham — has physical hands, blind to the erased past
                CinematicComicPanel(
                    visible = visibleStep >= 1,
                    geometry = PanelFrameGeometry.CHAMFER_PORTRAIT,
                    entrance = PanelEntranceStyle.SLIDE_LEFT,
                    accentBorder = RealAmber.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) { bubbleVisible ->
                    StaticCroppedComicImage(
                        drawableRes = R.drawable.img_portrait_inspector_1797440904672,
                        srcLeft = 0.04f,
                        srcTop = 0.0f,
                        srcRight = 0.96f,
                        srcBottom = 0.92f
                    )
                    StaggeredComicOverlay(
                        visible = bubbleVisible,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(5.dp)
                    ) {
                        ComicSpeechBubble(
                            text = "«Мои руки вскроют замки,\nно я слеп — убийца всё скрыл!»",
                            tailAtBottom = true
                        )
                    }
                }

                // Beat 2: Female Medium Evelyn — sees ghosts & hidden clues, cannot touch physical things
                CinematicComicPanel(
                    visible = visibleStep >= 2,
                    geometry = PanelFrameGeometry.CHAMFER_PORTRAIT,
                    entrance = PanelEntranceStyle.SLIDE_BOTTOM,
                    accentBorder = EchoCyan.copy(alpha = 0.8f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) { bubbleVisible ->
                    StaticCroppedComicImage(
                        drawableRes = R.drawable.img_portrait_medium_1797440904046,
                        srcLeft = 0.05f,
                        srcTop = 0.03f,
                        srcRight = 0.95f,
                        srcBottom = 0.95f
                    )
                    StaggeredComicOverlay(
                        visible = bubbleVisible,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(5.dp)
                    ) {
                        ComicSpeechBubble(
                            text = "«А я вижу призраков и знаки,\nно как дух ничего не возьму!»",
                            tailAtBottom = true
                        )
                    }
                }
            }
        }

        // Right Side (49%): Shared danger before dawn + cooperative pact palms on glass!
        Column(
            modifier = Modifier
                .weight(0.49f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Beat 3: Shared realization & life-or-death stakes before dawn
            CinematicComicPanel(
                visible = visibleStep >= 3,
                geometry = PanelFrameGeometry.DIAGONAL_WEDGE,
                entrance = PanelEntranceStyle.SLAM_ZOOM,
                accentBorder = RealCrimsonAccent.copy(alpha = 0.85f),
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxWidth()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_mirror_contact_evelyn_1797514863870,
                    srcLeft = 0.04f,
                    srcTop = 0.02f,
                    srcRight = 0.96f,
                    srcBottom = 0.66f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 5.dp, start = 6.dp, end = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Убийца ещё в доме — мы нужны друг другу!»",
                        tailAtBottom = true,
                        boldHighlight = true
                    )
                }
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp, start = 6.dp, end = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«До рассвета он найдёт моё тело\nи не выпустит тебя живым!»",
                        tailAtBottom = false
                    )
                }
            }

            // Beat 4: Cooperative pact — Evelyn's visions + Graham's hands across 5 rooms
            CinematicComicPanel(
                visible = visibleStep >= 4,
                geometry = PanelFrameGeometry.MEDALLION_HEX,
                entrance = PanelEntranceStyle.CAMEO_BLOOM,
                accentBorder = EchoCyan.copy(alpha = 0.9f),
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxWidth()
            ) { bubbleVisible ->
                StaticCroppedComicImage(
                    drawableRes = R.drawable.comic_mirror_contact_evelyn_1797514863870,
                    srcLeft = 0.28f,
                    srcTop = 0.34f,
                    srcRight = 0.72f,
                    srcBottom = 0.96f
                )
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 6.dp)
                ) {
                    ComicSpeechBubble(text = "«Твои видения и мои руки!»", tailAtBottom = true)
                }
                StaggeredComicOverlay(
                    visible = bubbleVisible,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 6.dp)
                ) {
                    ComicSpeechBubble(
                        text = "«Найдём убийцу вместе —\nпока не наступил рассвет!»",
                        tailAtBottom = false,
                        boldHighlight = true
                    )
                }
            }
        }
    }
}

// =============================================================================
// CINEMATIC PANEL ENGINE — DIVERSE SHAPES, CHOREOGRAPHED ENTRANCES & STAGGERED BUBBLES
// =============================================================================

@Composable
private fun CinematicComicPanel(
    visible: Boolean,
    geometry: PanelFrameGeometry,
    entrance: PanelEntranceStyle,
    accentBorder: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(bubbleVisible: Boolean) -> Unit
) {
    var bubbleReady by remember(visible) { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(230L)
            bubbleReady = true
        } else {
            bubbleReady = false
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when (entrance) {
            PanelEntranceStyle.SLAM_ZOOM -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
            PanelEntranceStyle.CAMEO_BLOOM -> spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessLow
            )
            else -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "panel_progress"
    )

    val shape = remember(geometry) { buildPanelShape(geometry) }

    val tx: Float
    val ty: Float
    val sc: Float
    val rotZ: Float
    when (entrance) {
        PanelEntranceStyle.SLIDE_LEFT -> {
            tx = -72f * (1f - progress)
            ty = 0f
            sc = 0.96f + 0.04f * progress
            rotZ = -1.6f * (1f - progress)
        }
        PanelEntranceStyle.SLIDE_RIGHT -> {
            tx = 72f * (1f - progress)
            ty = 0f
            sc = 0.96f + 0.04f * progress
            rotZ = 1.6f * (1f - progress)
        }
        PanelEntranceStyle.SLIDE_TOP -> {
            tx = 0f
            ty = -56f * (1f - progress)
            sc = 0.96f + 0.04f * progress
            rotZ = 0f
        }
        PanelEntranceStyle.SLIDE_BOTTOM -> {
            tx = 0f
            ty = 56f * (1f - progress)
            sc = 0.96f + 0.04f * progress
            rotZ = 0f
        }
        PanelEntranceStyle.SLAM_ZOOM -> {
            tx = 0f
            ty = 0f
            sc = 1.24f - 0.24f * progress
            rotZ = -2.5f * (1f - progress)
        }
        PanelEntranceStyle.SHARD_UNFOLD -> {
            tx = 40f * (1f - progress)
            ty = -28f * (1f - progress)
            sc = 0.86f + 0.14f * progress
            rotZ = 3.2f * (1f - progress)
        }
        PanelEntranceStyle.CAMEO_BLOOM -> {
            tx = 0f
            ty = 18f * (1f - progress)
            sc = 0.72f + 0.28f * progress
            rotZ = 0f
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                translationX = tx
                translationY = ty
                scaleX = sc
                scaleY = sc
                rotationZ = rotZ
            }
            .clip(shape)
            .background(Color(0xFF110E0B))
            .border(width = 2.4.dp, color = accentBorder, shape = shape)
            .border(width = 1.2.dp, color = Color.Black, shape = shape)
    ) {
        if (visible || progress > 0.01f) {
            content(bubbleReady)
        }
    }
}

@Composable
private fun StaggeredComicOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val popScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.76f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bubble_pop_scale"
    )
    val popAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "bubble_pop_alpha"
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = popAlpha
            scaleX = popScale
            scaleY = popScale
        }
    ) {
        if (visible || popAlpha > 0.01f) {
            content()
        }
    }
}

private fun buildPanelShape(geometry: PanelFrameGeometry): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    when (geometry) {
        PanelFrameGeometry.CUT_CORNER_LETTER -> {
            // Crisp cut top-right & bottom-left graphic-novel frame
            moveTo(0f, 0f)
            lineTo(w * 0.88f, 0f)
            lineTo(w, h * 0.16f)
            lineTo(w * 0.96f, h)
            lineTo(w * 0.09f, h)
            lineTo(0f, h * 0.86f)
            close()
        }
        PanelFrameGeometry.STEEP_PARALLELOGRAM -> {
            moveTo(w * 0.07f, 0f)
            lineTo(w, 0f)
            lineTo(w * 0.93f, h)
            lineTo(0f, h)
            close()
        }
        PanelFrameGeometry.JAGGED_SHARD_BLAST -> {
            // Explosive dynamic shard polygon for the midnight gunshot & shattering mirror!
            moveTo(w * 0.06f, h * 0.02f)
            lineTo(w * 0.98f, 0f)
            lineTo(w, h * 0.42f)
            lineTo(w * 0.94f, h * 0.52f)
            lineTo(w * 0.99f, h * 0.96f)
            lineTo(w * 0.04f, h)
            lineTo(0f, h * 0.56f)
            lineTo(w * 0.05f, h * 0.44f)
            close()
        }
        PanelFrameGeometry.WIDE_BEVEL_CINEMA -> {
            moveTo(w * 0.02f, 0f)
            lineTo(w * 0.98f, 0f)
            lineTo(w, h * 0.12f)
            lineTo(w * 0.98f, h)
            lineTo(0f, h)
            lineTo(0f, h * 0.12f)
            close()
        }
        PanelFrameGeometry.OCTAGON_CLOCK -> {
            val cx = w * 0.14f
            val cy = h * 0.14f
            moveTo(cx, 0f)
            lineTo(w - cx, 0f)
            lineTo(w, cy)
            lineTo(w, h - cy)
            lineTo(w - cx, h)
            lineTo(cx, h)
            lineTo(0f, h - cy)
            lineTo(0f, cy)
            close()
        }
        PanelFrameGeometry.DIAGONAL_WEDGE -> {
            moveTo(w * 0.05f, 0f)
            lineTo(w, h * 0.04f)
            lineTo(w * 0.96f, h)
            lineTo(0f, h * 0.96f)
            close()
        }
        PanelFrameGeometry.BLADE_LEFT_JAGGED -> {
            // Right vertical edge fractured like a lightning mirror crack!
            moveTo(0f, 0f)
            lineTo(w * 0.97f, 0f)
            lineTo(w * 0.92f, h * 0.28f)
            lineTo(w, h * 0.48f)
            lineTo(w * 0.91f, h * 0.72f)
            lineTo(w * 0.98f, h)
            lineTo(0f, h)
            close()
        }
        PanelFrameGeometry.BLADE_RIGHT_JAGGED -> {
            // Left vertical edge mirrors the lightning fracture!
            moveTo(w * 0.06f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w * 0.05f, h)
            lineTo(0f, h * 0.72f)
            lineTo(w * 0.08f, h * 0.48f)
            lineTo(0f, h * 0.28f)
            close()
        }
        PanelFrameGeometry.TILT_TALL_LEFT -> {
            moveTo(w * 0.04f, 0f)
            lineTo(w, h * 0.02f)
            lineTo(w * 0.95f, h)
            lineTo(0f, h * 0.98f)
            close()
        }
        PanelFrameGeometry.TILT_TALL_RIGHT -> {
            moveTo(0f, h * 0.02f)
            lineTo(w * 0.96f, 0f)
            lineTo(w, h * 0.98f)
            lineTo(w * 0.05f, h)
            close()
        }
        PanelFrameGeometry.CHAMFER_PORTRAIT -> {
            val c = w * 0.09f
            moveTo(c, 0f)
            lineTo(w, 0f)
            lineTo(w, h - c)
            lineTo(w - c, h)
            lineTo(0f, h)
            lineTo(0f, c)
            close()
        }
        PanelFrameGeometry.MEDALLION_HEX -> {
            // Dramatic cinematic wide-hexagon focal medallion for the palm-on-glass finale!
            moveTo(w * 0.10f, 0f)
            lineTo(w * 0.90f, 0f)
            lineTo(w, h * 0.50f)
            lineTo(w * 0.90f, h)
            lineTo(w * 0.10f, h)
            lineTo(0f, h * 0.50f)
            close()
        }
    }
}

@Composable
private fun CinematicAmbientParticles(isEchoAtmosphere: Boolean) {
    val infinite = rememberInfiniteTransition(label = "comic_ambient")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val count = 26
        val particleColor = if (isEchoAtmosphere) EchoCyan else RealParchment
        for (i in 0 until count) {
            val seed = (i * 73 % 100) / 100f
            val xFrac = (seed + phase * (if (isEchoAtmosphere) 0.18f else 0.35f) + i * 0.037f) % 1f
            val yFrac = if (isEchoAtmosphere) {
                (1f - ((i * 0.11f + phase * (0.4f + seed * 0.4f)) % 1f))
            } else {
                (i * 0.13f + phase * (0.55f + seed * 0.45f)) % 1f
            }
            val radius = (1.3f + (i % 3) * 0.9f).dp.toPx()
            val alpha = 0.08f + (i % 4) * 0.05f
            drawCircle(
                color = particleColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(size.width * xFrac, size.height * yFrac)
            )
        }
    }
}

/**
 * Draws an exact normalized sub-rectangle from a static drawable ImageBitmap with center-crop
 * aspect preservation so outer margins are cleanly trimmed and diptychs split seamlessly.
 */
@Composable
private fun StaticCroppedComicImage(
    @DrawableRes drawableRes: Int,
    srcLeft: Float = 0f,
    srcTop: Float = 0f,
    srcRight: Float = 1f,
    srcBottom: Float = 1f,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap = ImageBitmap.imageResource(id = drawableRes)
    Canvas(modifier = modifier.fillMaxSize()) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val regionLeft = (srcLeft * bw).coerceIn(0f, bw - 1f)
        val regionTop = (srcTop * bh).coerceIn(0f, bh - 1f)
        val regionW = ((srcRight - srcLeft) * bw).coerceAtLeast(1f)
        val regionH = ((srcBottom - srcTop) * bh).coerceAtLeast(1f)

        val dstRatio = size.width / size.height.coerceAtLeast(1f)
        val srcRatio = regionW / regionH

        val cropW: Float
        val cropH: Float
        if (srcRatio > dstRatio) {
            cropH = regionH
            cropW = regionH * dstRatio
        } else {
            cropW = regionW
            cropH = regionW / dstRatio
        }

        val finalLeft = (regionLeft + (regionW - cropW) * 0.5f).coerceIn(0f, bw - 1f)
        val finalTop = (regionTop + (regionH - cropH) * 0.5f).coerceIn(0f, bh - 1f)
        val finalW = cropW.coerceAtMost(bw - finalLeft).coerceAtLeast(1f)
        val finalH = cropH.coerceAtMost(bh - finalTop).coerceAtLeast(1f)

        drawImage(
            image = bitmap,
            srcOffset = IntOffset(finalLeft.roundToInt(), finalTop.roundToInt()),
            srcSize = IntSize(finalW.roundToInt(), finalH.roundToInt()),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
        )
    }
}

@Composable
private fun ComicSpeechBubble(
    text: String,
    tailAtBottom: Boolean,
    boldHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!tailAtBottom) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 7.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.5f, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, color = Color(0xFFFFFDF7))
                drawLine(Color.Black, Offset(size.width * 0.5f, 0f), Offset(0f, size.height), strokeWidth = 2.dp.toPx())
                drawLine(Color.Black, Offset(size.width * 0.5f, 0f), Offset(size.width, size.height), strokeWidth = 2.dp.toPx())
            }
        }
        Box(
            modifier = Modifier
                .background(Color(0xFFFFFDF7), RoundedCornerShape(18.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = text,
                color = ComicInk,
                fontSize = if (boldHighlight) 11.5.sp else 10.sp,
                lineHeight = if (boldHighlight) 13.5.sp else 12.sp,
                fontWeight = if (boldHighlight) FontWeight.Black else FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        if (tailAtBottom) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 7.dp)) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width * 0.5f, size.height)
                    close()
                }
                drawPath(path, color = Color(0xFFFFFDF7))
                drawLine(Color.Black, Offset(0f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 2.dp.toPx())
                drawLine(Color.Black, Offset(size.width, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 2.dp.toPx())
            }
        }
    }
}

@Composable
private fun ComicQuestionBubble(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(28.dp)
            .background(Color(0xFFFFFDF7), CircleShape)
            .border(2.dp, Color.Black, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "?",
            color = ComicInk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun ComicSfxBurst(
    text: String,
    fillColor: Color = Color(0xFFFFFDF7),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val rxOuter = size.width * 0.54f
            val ryOuter = size.height * 0.58f
            val rxInner = size.width * 0.42f
            val ryInner = size.height * 0.42f
            val spikes = 12
            val path = Path()
            for (i in 0 until spikes * 2) {
                val angle = (i * PI / spikes).toFloat()
                val rx = if (i % 2 == 0) rxOuter else rxInner
                val ry = if (i % 2 == 0) ryOuter else ryInner
                val x = cx + cos(angle) * rx
                val y = cy + sin(angle) * ry
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = fillColor)
            drawPath(
                path,
                color = Color.Black,
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Miter)
            )
        }
        Text(
            text = text,
            color = ComicInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ComicCaptionBox(
    text: String,
    backgroundColor: Color = Color(0xFFF3E2B3),
    textColor: Color = ComicInk,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(2.dp))
            .border(1.8.dp, Color.Black, RoundedCornerShape(2.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center
        )
    }
}
