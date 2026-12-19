package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreGameSessionRepository
import com.example.data.GameMode
import com.example.data.PlayerRole
import com.example.data.SoloLocalGameSessionRepository
import com.example.data.authStateFlow
import com.example.ui.CharacterSelectScreen
import com.example.ui.FoyerSceneScreen
import com.example.ui.OnlineLobbyScreen
import com.example.ui.PrologueScreen
import com.example.ui.TitleScreen
import com.example.ui.WaitingRoomScreen
import com.example.ui.theme.TwoSidesMirrorTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GlassboundApp()
        }
    }
}

@Composable
fun GlassboundApp() {
    val context = LocalContext.current
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val firestoreDb = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    val coopRepo = remember(currentUser?.uid, firestoreDb, auth) {
        FirestoreGameSessionRepository(db = firestoreDb, auth = auth)
    }

    val viewModel: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                GameViewModel(
                    coopRepository = coopRepo,
                    soloRepository = SoloLocalGameSessionRepository()
                )
            }
        }
    )

    // Ensure any live online observers drop cleanly if Google account signs out/changes
    LaunchedEffect(currentUser?.uid) {
        if (currentUser == null) {
            viewModel.onAuthSessionChanged()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEchoTheme = uiState.screen == AppScreen.FOYER_GAME &&
        uiState.activeRole == PlayerRole.MEDIUM

    TwoSidesMirrorTheme(isEchoWorld = isEchoTheme) {
        when (uiState.screen) {
            AppScreen.TITLE -> TitleScreen(
                menuVideoAudioEnabled = uiState.menuVideoAudioEnabled,
                soundEffectsEnabled = uiState.soundEffectsEnabled,
                onPlay = { viewModel.openCharacterSelect() },
                onToggleMenuAudio = { viewModel.toggleMenuVideoAudio() },
                onToggleSoundEffects = { viewModel.toggleSoundEffects() },
                onStartSoloTest = { viewModel.startSoloTestSession(startWithPrologue = true) }
            )

            AppScreen.CHARACTER_SELECT -> CharacterSelectScreen(
                selectedRole = uiState.selectedLobbyRole,
                onSelectRole = { viewModel.selectLobbyRole(it) },
                onBack = { viewModel.returnToTitle() },
                onContinueOnline = { viewModel.openOnlineLobby() },
                onStartSoloTest = { viewModel.startSoloTestSession(startWithPrologue = true) }
            )

            AppScreen.ONLINE_LOBBY -> key(currentUser?.uid) {
                OnlineLobbyScreen(
                    currentUser = currentUser,
                    selectedRole = uiState.selectedLobbyRole,
                    isLoading = uiState.loading,
                    errorMessage = uiState.errorMessage,
                    onBack = { viewModel.backToCharacterSelect() },
                    onCreateRoom = { role, seed -> viewModel.createOnlineRoom(role, seed) },
                    onJoinRoom = { code -> viewModel.joinOnlineRoom(code) },
                    onClearError = { viewModel.clearError() },
                    onSignedOut = { viewModel.onAuthSessionChanged() }
                )
            }

            AppScreen.WAITING_ROOM -> WaitingRoomScreen(
                room = uiState.room,
                roomCode = uiState.roomCode,
                activeRole = uiState.activeRole,
                statusBanner = uiState.statusBanner,
                onBack = { viewModel.backToCharacterSelect() },
                onStartInvestigation = { viewModel.proceedFromWaitingRoom() },
                onCodeCopied = { viewModel.showBanner("Сид дела ${uiState.roomCode} скопирован!") }
            )

            AppScreen.PROLOGUE -> PrologueScreen(
                role = uiState.activeRole,
                roomCode = uiState.roomCode,
                isSolo = uiState.gameMode == GameMode.SOLO_TEST,
                onContinue = { viewModel.finishPrologue() }
            )

            AppScreen.FOYER_GAME -> FoyerSceneScreen(
                uiState = uiState,
                viewModel = viewModel,
                onExitToTitle = { viewModel.returnToTitle() }
            )
        }
    }
}
