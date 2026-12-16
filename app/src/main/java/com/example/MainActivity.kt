package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameMode
import com.example.data.LanDirectGameSessionRepository
import com.example.data.PlayerRole
import com.example.data.SoloLocalGameSessionRepository
import com.example.ui.CharacterSelectScreen
import com.example.ui.FoyerSceneScreen
import com.example.ui.OnlineLobbyScreen
import com.example.ui.PrologueScreen
import com.example.ui.TitleScreen
import com.example.ui.WaitingRoomScreen
import com.example.ui.theme.TwoSidesMirrorTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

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
    val viewModel: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                GameViewModel(
                    coopRepository = LanDirectGameSessionRepository(),
                    soloRepository = SoloLocalGameSessionRepository()
                )
            }
        }
    )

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

            AppScreen.ONLINE_LOBBY -> OnlineLobbyScreen(
                selectedRole = uiState.selectedLobbyRole,
                isLoading = uiState.loading,
                errorMessage = uiState.errorMessage,
                onBack = { viewModel.backToCharacterSelect() },
                onCreateRoom = { role -> viewModel.createOnlineRoom(role) },
                onJoinRoom = { code -> viewModel.joinOnlineRoom(code) },
                onClearError = { viewModel.clearError() }
            )

            AppScreen.WAITING_ROOM -> WaitingRoomScreen(
                room = uiState.room,
                roomCode = uiState.roomCode,
                activeRole = uiState.activeRole,
                statusBanner = uiState.statusBanner,
                onBack = { viewModel.backToCharacterSelect() },
                onStartInvestigation = { viewModel.proceedFromWaitingRoom() },
                onCodeCopied = { viewModel.showBanner("Код комнаты ${uiState.roomCode} скопирован!") }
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
