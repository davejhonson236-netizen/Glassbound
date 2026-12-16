package com.example.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.PlayerRole
import com.example.ui.theme.ComicInk
import com.example.ui.theme.EchoBackground
import com.example.ui.theme.EchoCyan
import com.example.ui.theme.EchoSurface
import com.example.ui.theme.EchoTextPrimary
import com.example.ui.theme.EchoTextSecondary
import com.example.ui.theme.RealAmber
import com.example.ui.theme.RealBackground
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary

@Composable
fun TitleScreen(
    menuVideoAudioEnabled: Boolean,
    soundEffectsEnabled: Boolean,
    onPlay: () -> Unit,
    onToggleMenuAudio: () -> Unit,
    onToggleSoundEffects: () -> Unit,
    onStartSoloTest: () -> Unit
) {
    var settingsOpen by remember { mutableStateOf(false) }

    if (settingsOpen) {
        BackHandler { settingsOpen = false }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D10)),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient blurred background behind letterboxing on ultra-wide screens
        Row(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_foyer_real),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Image(
                painter = painterResource(id = R.drawable.img_foyer_echo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8090B0E))
        )

        // Exact 16:9 Glassbound animated video stage so the title logo and characters are never clipped
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(0.dp),
            contentAlignment = Alignment.Center
        ) {
            val screenRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else 16f / 9f
            val stageModifier = if (screenRatio > 16f / 9f) {
                Modifier.fillMaxHeight().aspectRatio(16f / 9f)
            } else {
                Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            }

            BoxWithConstraints(modifier = stageModifier) {
                val stageW = maxWidth
                val stageH = maxHeight

                // Looping Glassbound animated intro video
                GlassboundMenuVideoBackground(
                    audioEnabled = menuVideoAudioEnabled,
                    modifier = Modifier.fillMaxSize()
                )

                // Interactive buttons positioned directly over the lower-center Glassbound plaques
                val buttonWidth = (stageW * 0.26f).coerceIn(176.dp, 260.dp)
                val playY = stageH * 0.742f
                val settingsY = stageH * 0.862f

                GlassboundMenuPlaqueButton(
                    text = "Играть",
                    isPrimary = true,
                    onClick = onPlay,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = playY)
                        .width(buttonWidth)
                        .heightIn(min = 48.dp)
                        .testTag("title_play_button")
                )

                GlassboundMenuPlaqueButton(
                    text = "Настройки",
                    isPrimary = false,
                    onClick = { settingsOpen = true },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = settingsY)
                        .width(buttonWidth)
                        .heightIn(min = 48.dp)
                        .testTag("title_settings_button")
                )
            }
        }

        // Quick mute toggle in top-right safe area
        IconButton(
            onClick = onToggleMenuAudio,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
                .clip(CircleShape)
                .background(ComicInk.copy(alpha = 0.65f))
                .border(1.5.dp, RealAmber.copy(alpha = 0.65f), CircleShape)
                .testTag("title_mute_toggle")
        ) {
            Icon(
                imageVector = if (menuVideoAudioEnabled) {
                    Icons.AutoMirrored.Filled.VolumeUp
                } else {
                    Icons.AutoMirrored.Filled.VolumeOff
                },
                contentDescription = if (menuVideoAudioEnabled) "Выключить звук меню" else "Включить звук меню",
                tint = RealAmber
            )
        }

        if (settingsOpen) {
            GlassboundSettingsOverlay(
                menuVideoAudioEnabled = menuVideoAudioEnabled,
                soundEffectsEnabled = soundEffectsEnabled,
                onToggleMenuAudio = onToggleMenuAudio,
                onToggleSoundEffects = onToggleSoundEffects,
                onStartSoloTest = {
                    settingsOpen = false
                    onStartSoloTest()
                },
                onClose = { settingsOpen = false }
            )
        }
    }
}

@Composable
private fun GlassboundMenuVideoBackground(
    audioEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember { mutableStateOf<Surface?>(null) }

    LaunchedEffect(audioEnabled, mediaPlayerRef) {
        val vol = if (audioEnabled) 0.72f else 0f
        try {
            mediaPlayerRef?.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    DisposableEffect(lifecycleOwner, mediaPlayerRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    try {
                        if (mediaPlayerRef?.isPlaying == true) mediaPlayerRef?.pause()
                    } catch (_: Throwable) {
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    try {
                        mediaPlayerRef?.start()
                    } catch (_: Throwable) {
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayerRef?.stop()
                mediaPlayerRef?.release()
            } catch (_: Throwable) {
            }
            mediaPlayerRef = null
            try {
                surfaceRef?.release()
            } catch (_: Throwable) {
            }
            surfaceRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        try {
                            val surface = Surface(surfaceTexture)
                            surfaceRef = surface
                            val afd = context.resources.openRawResourceFd(R.raw.bg_glassbound_menu)
                            val player = MediaPlayer().apply {
                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                                setSurface(surface)
                                isLooping = true
                                val vol = if (audioEnabled) 0.72f else 0f
                                setVolume(vol, vol)
                                setOnPreparedListener { mp ->
                                    mp.start()
                                }
                                prepareAsync()
                            }
                            mediaPlayerRef = player
                        } catch (_: Throwable) {
                            // Safe fallback if video codec is unavailable in headless environment
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) = Unit

                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                        try {
                            mediaPlayerRef?.stop()
                            mediaPlayerRef?.release()
                        } catch (_: Throwable) {
                        }
                        mediaPlayerRef = null
                        try {
                            surfaceRef?.release()
                        } catch (_: Throwable) {
                        }
                        surfaceRef = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                }
            }
        }
    )
}

@Composable
private fun GlassboundMenuPlaqueButton(
    text: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    val borderBrush = Brush.horizontalGradient(
        colors = if (isPrimary) {
            listOf(Color(0xFF9C7238), Color(0xFFE7BD6B), Color(0xFF9C7238))
        } else {
            listOf(Color(0xFF6B5334), Color(0xFFB58C52), Color(0xFF6B5334))
        }
    )
    val bgBrush = Brush.verticalGradient(
        colors = if (isPrimary) {
            listOf(Color(0xF52A2118), Color(0xFA16110D))
        } else {
            listOf(Color(0xF2211B16), Color(0xFA120F0C))
        }
    )

    Box(
        modifier = modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(bgBrush)
            .border(width = 2.dp, brush = borderBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = if (isPrimary) Color(0xFFF6E6C4) else Color(0xFFD9C7A8),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GlassboundSettingsOverlay(
    menuVideoAudioEnabled: Boolean,
    soundEffectsEnabled: Boolean,
    onToggleMenuAudio: () -> Unit,
    onToggleSoundEffects: () -> Unit,
    onStartSoloTest: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ComicInk.copy(alpha = 0.78f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        ComicSurface(
            backgroundColor = RealSurface,
            borderColor = RealAmber,
            borderWidth = 3.dp,
            cornerRadius = 12.dp,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.86f)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = RealAmber)
                        Text("НАСТРОЙКИ • GLASSBOUND", style = MaterialTheme.typography.titleLarge, color = RealAmber)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("settings_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть настройки", tint = RealTextPrimary)
                    }
                }

                SettingsToggleRow(
                    title = "Звук и атмосфера заставки",
                    subtitle = "Дождь, гром и музыка главного меню",
                    checked = menuVideoAudioEnabled,
                    onCheckedChange = { onToggleMenuAudio() },
                    tag = "settings_menu_audio_switch"
                )

                SettingsToggleRow(
                    title = "Звуковые эффекты расследования",
                    subtitle = "Эхо призрака, диск телефона, резонанс зеркала",
                    checked = soundEffectsEnabled,
                    onCheckedChange = { onToggleSoundEffects() },
                    tag = "settings_sfx_switch"
                )

                ComicButton(
                    onClick = onStartSoloTest,
                    containerColor = EchoSurface,
                    contentColor = EchoCyan,
                    borderColor = EchoCyan,
                    modifier = Modifier.fillMaxWidth().testTag("settings_solo_test_button")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Режим соло-теста (обе роли на одном экране)", style = MaterialTheme.typography.labelLarge)
                }

                Text(
                    text = "Glassbound • Уровень I: Фойе Блэквуд-Холла (1924)",
                    style = MaterialTheme.typography.labelSmall,
                    color = RealTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(RealBackground.copy(alpha = 0.7f))
            .border(1.5.dp, ComicInk, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = RealTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = RealTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ComicInk,
                checkedTrackColor = RealAmber
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun CharacterSelectScreen(
    selectedRole: PlayerRole,
    onSelectRole: (PlayerRole) -> Unit,
    onBack: () -> Unit,
    onContinueOnline: () -> Unit,
    onStartSoloTest: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RealBackground)
    ) {
        // Subtle split atmosphere behind character selection
        Row(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_foyer_real),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Image(
                painter = painterResource(id = R.drawable.img_foyer_echo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to RealBackground.copy(alpha = 0.86f),
                        0.5f to ComicInk.copy(alpha = 0.88f),
                        1.0f to EchoBackground.copy(alpha = 0.86f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("character_select_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад в главное меню",
                            tint = RealTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "GLASSBOUND • ВЫБОР ПЕРСОНАЖА",
                            style = MaterialTheme.typography.titleLarge,
                            color = RealAmber
                        )
                        Text(
                            text = "Выберите Игрока 1 или Игрока 2 — как в Unsolved Case, у каждого свой мир",
                            style = MaterialTheme.typography.labelMedium,
                            color = RealTextSecondary
                        )
                    }
                }

                ComicButton(
                    onClick = onStartSoloTest,
                    containerColor = EchoSurface,
                    contentColor = EchoCyan,
                    borderColor = EchoCyan,
                    modifier = Modifier.testTag("solo_test_button")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Соло-тест", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Center: Two Side-by-Side Unsolved Case Player Dossier Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerDossierCard(
                    role = PlayerRole.INSPECTOR,
                    portraitRes = R.drawable.img_portrait_inspector_1797440904672,
                    tagline = "Расследует физический особняк: гостевой журнал, дисковый телефон, дорожный сундук и гири часов.",
                    selected = selectedRole == PlayerRole.INSPECTOR,
                    onClick = { onSelectRole(PlayerRole.INSPECTOR) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("select_player_1_card")
                )

                PlayerDossierCard(
                    role = PlayerRole.MEDIUM,
                    portraitRes = R.drawable.img_portrait_medium_1797440904046,
                    tagline = "Видит Мир Эха: призраков прошлого, отпечатки на диске, алые руны зеркала и глифы у камина.",
                    selected = selectedRole == PlayerRole.MEDIUM,
                    onClick = { onSelectRole(PlayerRole.MEDIUM) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("select_player_2_card")
                )
            }

            // Bottom bar: Fixed character confirmation + Continue to Create/Join Code Screen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorldStatusPill(
                    isEcho = selectedRole == PlayerRole.MEDIUM,
                    label = "ВЫБРАН: ${selectedRole.playerSlotLabel} • ${selectedRole.displayName}"
                )

                ComicButton(
                    onClick = onContinueOnline,
                    containerColor = if (selectedRole == PlayerRole.MEDIUM) EchoCyan else RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("continue_to_connect_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Далее: подключение по коду",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerDossierCard(
    role: PlayerRole,
    portraitRes: Int,
    tagline: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEcho = role == PlayerRole.MEDIUM
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = if (isEcho) EchoSurface else RealSurface
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .shadow(if (selected) 10.dp else 3.dp, shape)
            .clip(shape)
            .background(if (selected) bg else bg.copy(alpha = 0.62f))
            .border(
                width = if (selected) 3.5.dp else 2.dp,
                color = if (selected) accent else ComicInk,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CharacterPortraitAvatar(
                portraitRes = portraitRes,
                contentDescription = role.displayName,
                accentColor = accent,
                size = 112.dp,
                highlighted = selected
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(accent)
                            .border(1.5.dp, ComicInk, RoundedCornerShape(5.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = role.playerSlotLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ComicInk
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Выбран",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = role.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (isEcho) EchoTextPrimary else RealTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = role.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )

                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isEcho) EchoTextSecondary else RealTextSecondary
                )
            }
        }
    }
}

@Composable
fun CharacterPortraitAvatar(
    portraitRes: Int,
    contentDescription: String,
    accentColor: Color,
    size: Dp,
    highlighted: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(if (highlighted) 8.dp else 2.dp, shape)
            .clip(shape)
            .background(ComicInk)
            .border(
                width = if (highlighted) 3.dp else 2.dp,
                color = if (highlighted) accentColor else ComicInk,
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = portraitRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
