package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameRoom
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
import com.example.ui.theme.RealParchment
import com.example.ui.theme.RealSurface
import com.example.ui.theme.RealTextOnPaper
import com.example.ui.theme.RealTextPrimary
import com.example.ui.theme.RealTextSecondary
import com.example.ui.theme.SuccessBrass

@Composable
fun OnlineLobbyScreen(
    selectedRole: PlayerRole,
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onCreateRoom: (PlayerRole) -> Unit,
    onJoinRoom: (String) -> Unit,
    onClearError: () -> Unit
) {
    BackHandler { onBack() }

    val isEcho = selectedRole == PlayerRole.MEDIUM
    val roleAccent = if (isEcho) EchoCyan else RealAmber
    val portraitRes = if (isEcho) {
        R.drawable.img_portrait_medium_1797440904046
    } else {
        R.drawable.img_portrait_inspector_1797440904672
    }
    var joinCode by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isEcho) EchoBackground else RealBackground)
    ) {
        Image(
            painter = painterResource(id = if (isEcho) R.drawable.img_foyer_echo else R.drawable.img_foyer_real),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.22f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top Header with Chosen Character Portrait & Fixed Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lobby_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Сменить персонажа",
                            tint = RealTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    CharacterPortraitAvatar(
                        portraitRes = portraitRes,
                        contentDescription = selectedRole.displayName,
                        accentColor = roleAccent,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "GLASSBOUND • ПОДКЛЮЧЕНИЕ ПО КОДУ",
                            style = MaterialTheme.typography.titleMedium,
                            color = roleAccent
                        )
                        Text(
                            text = "${selectedRole.playerSlotLabel}: ${selectedRole.displayName} • без регистрации",
                            style = MaterialTheme.typography.labelMedium,
                            color = RealTextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (errorMessage != null) {
                ComicSurface(
                    backgroundColor = Color(0xFF47181B),
                    borderColor = EchoCrimson,
                    borderWidth = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable { onClearError() }
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Unsolved Case Two-Column Flow: Host Creates Code FIRST | Partner Joins via Code SECOND
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Panel: Create Room (Step 1 Host)
                ComicSurface(
                    backgroundColor = RealSurface,
                    borderColor = roleAccent,
                    borderWidth = 3.dp,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "1. СОЗДАТЬ ИГРУ",
                                style = MaterialTheme.typography.titleLarge,
                                color = RealAmber
                            )
                            Text(
                                text = "Первый игрок создаёт комнату и получает 6-значный код для напарника (подключение в одной Wi-Fi сети или через точку доступа).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextSecondary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RealBackground.copy(alpha = 0.72f))
                                    .border(1.5.dp, roleAccent, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CharacterPortraitAvatar(
                                    portraitRes = portraitRes,
                                    contentDescription = selectedRole.displayName,
                                    accentColor = roleAccent,
                                    size = 64.dp
                                )
                                Column {
                                    Text(
                                        text = selectedRole.playerSlotLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = roleAccent
                                    )
                                    Text(
                                        text = selectedRole.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RealTextPrimary
                                    )
                                    Text(
                                        text = selectedRole.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RealTextSecondary
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        ComicButton(
                            onClick = { onCreateRoom(selectedRole) },
                            enabled = !isLoading,
                            containerColor = roleAccent,
                            contentColor = ComicInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_room_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(Modifier.size(20.dp), ComicInk, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Создать и получить код", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Right Panel: Join by Code (Step 2 Partner)
                ComicSurface(
                    backgroundColor = EchoSurface,
                    borderColor = EchoCyan,
                    borderWidth = 3.dp,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "2. ПОДКЛЮЧИТЬСЯ ПО КОДУ",
                                style = MaterialTheme.typography.titleLarge,
                                color = EchoCyan
                            )
                            Text(
                                text = "Введите 6-значный код, который создал первый игрок. Вторая роль откроется автоматически.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EchoTextSecondary
                            )

                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { raw ->
                                    joinCode = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                },
                                label = { Text("Код комнаты (6 символов)") },
                                placeholder = { Text("A4K9M2") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = EchoTextPrimary,
                                    letterSpacing = 4.sp
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EchoCyan,
                                    unfocusedBorderColor = EchoTextSecondary,
                                    focusedLabelColor = EchoCyan,
                                    unfocusedLabelColor = EchoTextSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_room_code_input")
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        ComicButton(
                            onClick = { onJoinRoom(joinCode) },
                            enabled = !isLoading && joinCode.length == 6,
                            containerColor = EchoCyan,
                            contentColor = ComicInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("join_room_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Подключиться к игре", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WaitingRoomScreen(
    room: GameRoom?,
    roomCode: String,
    activeRole: PlayerRole,
    statusBanner: String?,
    onBack: () -> Unit,
    onStartInvestigation: () -> Unit,
    onCodeCopied: () -> Unit
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    val inspectorJoined = room != null && room.inspectorUid.isNotBlank()
    val mediumJoined = room != null && room.mediumUid.isNotBlank()
    val bothReady = inspectorJoined && mediumJoined
    val formattedCode = roomCode.chunked(1).joinToString(" ")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RealBackground)
    ) {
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
                        0.0f to RealBackground.copy(alpha = 0.85f),
                        0.5f to ComicInk.copy(alpha = 0.88f),
                        1.0f to EchoBackground.copy(alpha = 0.85f)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("waiting_room_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Покинуть зал ожидания",
                            tint = RealTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "GLASSBOUND • ЗАЛ ОЖИДАНИЯ",
                        style = MaterialTheme.typography.titleLarge,
                        color = RealAmber
                    )
                }

                WorldStatusPill(
                    isEcho = activeRole == PlayerRole.MEDIUM,
                    label = "ВЫ: ${activeRole.playerSlotLabel} • ${activeRole.displayName}"
                )
            }

            if (statusBanner != null) {
                ComicSurface(
                    backgroundColor = ComicInk.copy(alpha = 0.88f),
                    borderColor = RealAmber,
                    borderWidth = 1.5.dp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.labelLarge,
                        color = RealTextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Center Unsolved Case Duo Roster + Big Shareable Code Plaque
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WaitingPlayerSlotCard(
                    role = PlayerRole.INSPECTOR,
                    portraitRes = R.drawable.img_portrait_inspector_1797440904672,
                    joined = inspectorJoined,
                    isMe = activeRole == PlayerRole.INSPECTOR,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )

                ComicSurface(
                    backgroundColor = RealSurface,
                    borderColor = if (bothReady) SuccessBrass else RealAmber,
                    borderWidth = 3.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.weight(0.95f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text(
                            text = "КОД КОМНАТЫ",
                            style = MaterialTheme.typography.labelLarge,
                            color = RealTextSecondary
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ComicInk)
                                .border(2.dp, RealAmber, RoundedCornerShape(10.dp))
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formattedCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                ),
                                color = RealAmber,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("waiting_room_code_text")
                            )
                        }

                        ComicButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(roomCode))
                                onCodeCopied()
                            },
                            containerColor = RealBackground,
                            contentColor = RealAmber,
                            borderColor = RealAmber,
                            modifier = Modifier.fillMaxWidth().testTag("copy_room_code_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Скопировать код", style = MaterialTheme.typography.labelLarge)
                        }

                        Text(
                            text = if (bothReady) {
                                "Оба детектива подключены! Можно начинать дело."
                            } else {
                                "Передайте этот код напарнику — он подключится за второго персонажа."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (bothReady) SuccessBrass else RealTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                WaitingPlayerSlotCard(
                    role = PlayerRole.MEDIUM,
                    portraitRes = R.drawable.img_portrait_medium_1797440904046,
                    joined = mediumJoined,
                    isMe = activeRole == PlayerRole.MEDIUM,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComicButton(
                    onClick = onStartInvestigation,
                    containerColor = if (bothReady) SuccessBrass else RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("waiting_room_start_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (bothReady) "Начать расследование →" else "Войти в Фойе (пока ждём напарника)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitingPlayerSlotCard(
    role: PlayerRole,
    portraitRes: Int,
    joined: Boolean,
    isMe: Boolean,
    modifier: Modifier = Modifier
) {
    val isEcho = role == PlayerRole.MEDIUM
    val accent = if (isEcho) EchoCyan else RealAmber
    val bg = if (isEcho) EchoSurface else RealSurface
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (joined) bg else bg.copy(alpha = 0.45f))
            .border(
                width = if (joined) 3.dp else 1.5.dp,
                color = if (joined) accent else ComicInk,
                shape = shape
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(if (joined) accent else Color.Gray.copy(alpha = 0.4f))
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (isMe) "${role.playerSlotLabel} • ВЫ" else role.playerSlotLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ComicInk
            )
        }

        CharacterPortraitAvatar(
            portraitRes = portraitRes,
            contentDescription = role.displayName,
            accentColor = accent,
            size = 86.dp,
            highlighted = joined,
            modifier = Modifier.alpha(if (joined) 1f else 0.35f)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = role.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = if (joined) (if (isEcho) EchoTextPrimary else RealTextPrimary) else RealTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = role.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(ComicInk.copy(alpha = 0.65f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (joined) Icons.Default.CheckCircle else Icons.Default.HourglassTop,
                contentDescription = null,
                tint = if (joined) SuccessBrass else RealTextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (joined) "Подключён" else "Ждём по коду",
                style = MaterialTheme.typography.labelSmall,
                color = if (joined) SuccessBrass else RealTextSecondary
            )
        }
    }
}

@Composable
fun PrologueScreen(
    role: PlayerRole,
    roomCode: String,
    isSolo: Boolean,
    onContinue: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val isEcho = role == PlayerRole.MEDIUM
    val portraitRes = if (isEcho) {
        R.drawable.img_portrait_medium_1797440904046
    } else {
        R.drawable.img_portrait_inspector_1797440904672
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isEcho) EchoBackground else RealBackground)
    ) {
        Image(
            painter = painterResource(
                id = if (page == 0) R.drawable.img_foyer_real else R.drawable.img_foyer_echo
            ),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.34f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorldStatusPill(
                    isEcho = isEcho,
                    label = if (isSolo) "GLASSBOUND • СОЛО-ТЕСТ" else "GLASSBOUND • КОД: $roomCode"
                )
                ComicButton(
                    onClick = onContinue,
                    containerColor = RealSurface,
                    contentColor = RealTextPrimary,
                    modifier = Modifier.testTag("prologue_skip_button")
                ) {
                    Text("Пропустить", style = MaterialTheme.typography.labelLarge)
                }
            }

            ComicSurface(
                backgroundColor = RealParchment,
                borderColor = ComicInk,
                borderWidth = 3.5.dp,
                cornerRadius = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = if (page == 0) "ПРОЛОГ • НОЯБРЬ 1924, БЛЭКВУД-ХОЛЛ" else "РАЗДЕЛЁННЫЕ ЗЕРКАЛОМ",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF7B241C)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (page == 0) {
                            "Ночь лунного затмения и выстрел в полночь"
                        } else {
                            "Инспектор Грэм и Медиум Эвелин"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = RealTextOnPaper
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (page == 0) {
                            "Антиквар лорд Артур Блэквуд собрал четверых гостей в отрезанном бураном поместье, чтобы огласить новое завещание и показать «Зеркало Мнемозины», хранящее отпечатки воспоминаний. Ровно в полночь погас свет, грянул выстрел, и стекло треснуло. Лорд мёртв, а входные двери закованы цепью изнутри."
                        } else {
                            "Инспектор Грэм прибыл в особняк час спустя по анонимному письму («Сегодня меня убьют»). Сознание медиума Эвелин в момент выстрела затянуло в «Мир Эха» — застывший слепок последних 30 минут жизни лорда. Общайтесь через старые зеркала, раскройте тайну Фойе и доберитесь до Кабинета до рассвета."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = RealTextOnPaper
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CharacterPortraitAvatar(
                        portraitRes = portraitRes,
                        contentDescription = role.displayName,
                        accentColor = if (isEcho) EchoCyan else RealAmber,
                        size = 44.dp
                    )
                    Text(
                        text = "${role.playerSlotLabel}: ${role.displayName} (${role.subtitle})",
                        style = MaterialTheme.typography.titleMedium,
                        color = RealTextPrimary
                    )
                }

                ComicButton(
                    onClick = {
                        if (page == 0) page = 1 else onContinue()
                    },
                    containerColor = if (isEcho) EchoCyan else RealAmber,
                    contentColor = ComicInk,
                    modifier = Modifier.testTag("prologue_next_button")
                ) {
                    Text(
                        text = if (page == 0) "Далее" else "Войти в Фойе",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
