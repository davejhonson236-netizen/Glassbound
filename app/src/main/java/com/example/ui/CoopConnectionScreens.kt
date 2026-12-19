package com.example.ui

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.data.FirestoreGameSessionRepository
import com.example.data.GameRoom
import com.example.data.PlayerRole
import com.example.data.findActivity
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Composable
fun OnlineLobbyScreen(
    currentUser: FirebaseUser?,
    selectedRole: PlayerRole,
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onCreateRoom: (PlayerRole, String?) -> Unit,
    onJoinRoom: (String) -> Unit,
    onClearError: () -> Unit,
    onSignedOut: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEcho = selectedRole == PlayerRole.MEDIUM
    val roleAccent = if (isEcho) EchoCyan else RealAmber
    val portraitRes = if (isEcho) {
        R.drawable.img_portrait_medium_1797440904046
    } else {
        R.drawable.img_portrait_inspector_1797440904672
    }

    var customSeed by remember { mutableStateOf(FirestoreGameSessionRepository.generateRandomSeed()) }
    var joinCode by remember { mutableStateOf("") }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Silent Credential Manager attempt on entering Online Lobby when not yet signed in
    LaunchedEffect(Unit) {
        if (currentUser != null) return@LaunchedEffect
        val activity = context.findActivity() ?: return@LaunchedEffect
        try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(context.getString(R.string.default_web_client_id))
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(googleCred.idToken, null)
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Authorized silent credentials unavailable — show explicit Google Sign-In button
        }
    }

    fun launchInteractiveGoogleSignIn() {
        val activity = context.findActivity()
        if (activity == null) {
            authError = "Не удалось открыть окно входа Google."
            return
        }
        scope.launch {
            authBusy = true
            authError = null
            try {
                val credentialManager = CredentialManager.create(context)
                val signInOption = GetSignInWithGoogleOption.Builder(
                    context.getString(R.string.default_web_client_id)
                ).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    ).await()
                } else {
                    authError = "Получен неподдерживаемый тип учётных данных."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: GetCredentialCancellationException) {
                // User dismissed account chooser cleanly
            } catch (e: GetCredentialException) {
                Log.w("OnlineLobbyAuth", "Credential Manager sign-in error", e)
                authError = "Не удалось войти через Google. Проверьте интернет и повторите."
            } catch (e: Exception) {
                Log.e("OnlineLobbyAuth", "Firebase sign-in failed", e)
                authError = e.localizedMessage ?: "Ошибка авторизации Google."
            } finally {
                authBusy = false
            }
        }
    }

    fun signOutGoogle() {
        scope.launch {
            authBusy = true
            try {
                withContext(NonCancellable) {
                    Firebase.auth.signOut()
                    try {
                        CredentialManager.create(context)
                            .clearCredentialState(ClearCredentialStateRequest())
                    } catch (_: Throwable) {
                    }
                }
                onSignedOut()
            } finally {
                authBusy = false
            }
        }
    }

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
            // Top Header with Chosen Character Portrait & Account Status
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
                            text = "GLASSBOUND • ИНТЕРНЕТ ПО СИДУ",
                            style = MaterialTheme.typography.titleMedium,
                            color = roleAccent
                        )
                        Text(
                            text = "${selectedRole.playerSlotLabel}: ${selectedRole.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RealTextPrimary
                        )
                    }
                }

                if (currentUser != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ComicInk.copy(alpha = 0.65f))
                                .border(1.dp, SuccessBrass.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = SuccessBrass, modifier = Modifier.size(16.dp))
                            Text(
                                text = currentUser.displayName?.take(18)
                                    ?: currentUser.email?.substringBefore("@")?.take(18)
                                    ?: "В сети",
                                style = MaterialTheme.typography.labelMedium,
                                color = RealTextPrimary
                            )
                        }
                        IconButton(
                            onClick = { signOutGoogle() },
                            enabled = !authBusy && !isLoading,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ComicInk.copy(alpha = 0.55f))
                                .testTag("google_sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Выйти из аккаунта Google",
                                tint = RealTextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            val displayedError = authError ?: errorMessage
            if (displayedError != null) {
                ComicSurface(
                    backgroundColor = Color(0xFF47181B),
                    borderColor = EchoCrimson,
                    borderWidth = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable {
                            authError = null
                            onClearError()
                        }
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (currentUser == null) {
                // Auth Gate: Zero Firestore queries run before Google Sign-In succeeds
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    ComicSurface(
                        backgroundColor = RealSurface,
                        borderColor = roleAccent,
                        borderWidth = 3.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth(0.86f)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = roleAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "ВХОД ДЛЯ ИГРЫ ПО ИНТЕРНЕТУ",
                                style = MaterialTheme.typography.titleLarge,
                                color = roleAccent,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Войдите через Google, чтобы вы с напарником могли подключиться в один общий Сид дела из любой точки мира. Головоломки генерируются локально из Сида — сервер передаёт только прогресс.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RealTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            ComicButton(
                                onClick = { launchInteractiveGoogleSignIn() },
                                enabled = !authBusy,
                                containerColor = roleAccent,
                                contentColor = ComicInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_sign_in_button")
                            ) {
                                if (authBusy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), ComicInk, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Войти через Google", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                // Unsolved Case Two-Column Shared-Seed Flow:
                // Left: Create Case with Custom/Random 6-char Seed | Right: Join Partner's Seed over Internet
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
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
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "1. СОЗДАТЬ ДЕЛО ПО СИДУ",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = RealAmber
                                )
                                Text(
                                    text = "Выберите или придумайте общий 6-значный Сид дела и передайте его напарнику.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RealTextSecondary
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customSeed,
                                        onValueChange = { raw ->
                                            customSeed = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                        },
                                        label = { Text("Сид дела (6 символов)") },
                                        placeholder = { Text("CASE24") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        textStyle = MaterialTheme.typography.titleLarge.copy(
                                            color = RealTextPrimary,
                                            letterSpacing = 3.sp
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = roleAccent,
                                            unfocusedBorderColor = RealTextSecondary,
                                            focusedLabelColor = roleAccent,
                                            unfocusedLabelColor = RealTextSecondary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("create_seed_input")
                                    )
                                    IconButton(
                                        onClick = {
                                            customSeed = FirestoreGameSessionRepository.generateRandomSeed()
                                        },
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ComicInk.copy(alpha = 0.65f))
                                            .border(1.5.dp, roleAccent, RoundedCornerShape(10.dp))
                                            .testTag("reroll_seed_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Casino,
                                            contentDescription = "Новый случайный Сид",
                                            tint = roleAccent
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            ComicButton(
                                onClick = {
                                    onCreateRoom(selectedRole, customSeed.takeIf { it.length == 6 })
                                },
                                enabled = !isLoading && (customSeed.isEmpty() || customSeed.length == 6),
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
                                    Text("Создать дело", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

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
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "2. ВОЙТИ В СИД НАПАРНИКА",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EchoCyan
                                )
                                Text(
                                    text = "Введите 6-значный Сид напарника — вы подключитесь по интернету и получите вторую роль.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EchoTextSecondary
                                )

                                OutlinedTextField(
                                    value = joinCode,
                                    onValueChange = { raw ->
                                        joinCode = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    },
                                    label = { Text("Сид комнаты (6 символов)") },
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

                            Spacer(Modifier.height(10.dp))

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
                                Text("Подключиться по Сиду", style = MaterialTheme.typography.labelLarge)
                            }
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

            // Center Unsolved Case Duo Roster + Big Shareable Seed Plaque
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
                            text = "СИД ДЕЛА",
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
                            Text("Скопировать Сид", style = MaterialTheme.typography.labelLarge)
                        }

                        Text(
                            text = if (bothReady) {
                                "Оба детектива подключены! Можно начинать дело."
                            } else {
                                "Передайте этот Сид напарнику — он подключится по интернету за второго персонажа."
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
                text = if (joined) "Подключён" else "Ждём по Сиду",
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
    MotionComicPrologueScreen(
        role = role,
        roomCode = roomCode,
        isSolo = isSolo,
        onContinue = onContinue
    )
}
