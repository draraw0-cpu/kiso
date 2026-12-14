package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutGoogle
import com.example.model.LauncherConfig
import com.example.model.UiState
import com.example.ui.KiraLauncherViewModel
import com.example.ui.LauncherOverlay
import com.example.ui.components.KiraEdgePanelOverlay
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomizerScreen
import com.example.ui.screens.GameSpaceScreen
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.PresetStudioScreen
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SpotlightOverlay
import com.example.ui.theme.KiraLauncherTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KiraAppRoot()
        }
    }
}

@Composable
fun KiraAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        KiraLauncherTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            KiraAuthenticatedShell(
                currentUser = currentUser!!
            )
        }
    }
}

@Composable
private fun KiraAuthenticatedShell(
    currentUser: FirebaseUser
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KiraLauncherViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer { KiraLauncherViewModel(context.applicationContext) }
        }
    )

    val configState by viewModel.configState.collectAsStateWithLifecycle()
    val visibleApps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val gameApps by viewModel.gameApps.collectAsStateWithLifecycle()
    val recentApps by viewModel.recentApps.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val userPresets by viewModel.userPresets.collectAsStateWithLifecycle()
    val quickNotes by viewModel.quickNotes.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val edgePanelOpen by viewModel.edgePanelOpen.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val mediaVolume by viewModel.mediaVolume.collectAsStateWithLifecycle()
    val ramBoostInProgress by viewModel.ramBoostInProgress.collectAsStateWithLifecycle()
    val minimalMode by viewModel.minimalMode.collectAsStateWithLifecycle()
    val editMode by viewModel.editMode.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val activeConfig = (configState as? UiState.Success)?.data ?: LauncherConfig()

    KiraLauncherTheme(
        themeStyle = activeConfig.resolvedThemeStyle(),
        darkModeOption = activeConfig.resolvedDarkMode(),
        useDynamicColor = activeConfig.useDynamicColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperBackdrop(
                wallpaperId = activeConfig.wallpaperId,
                customWallpaperUri = activeConfig.customWallpaperUri
            )

            when (val state = configState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                        }
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    HomeWorkspaceScreen(
                        config = state.data,
                        visibleApps = visibleApps,
                        gameApps = gameApps,
                        folders = folders,
                        telemetryFlow = viewModel.telemetry,
                        quickNotes = quickNotes,
                        minimalMode = minimalMode,
                        editMode = editMode,
                        onToggleEditMode = viewModel::toggleEditMode,
                        onToggleMinimalMode = viewModel::toggleMinimalMode,
                        onOpenOverlay = viewModel::openOverlay,
                        onOpenEdgePanel = viewModel::openEdgePanel,
                        onExecuteSwipeUp = { viewModel.executeGesture(state.data.resolvedSwipeUp()) },
                        onExecuteSwipeDown = { viewModel.executeGesture(state.data.resolvedSwipeDown()) },
                        onExecuteDoubleTap = { viewModel.executeGesture(state.data.resolvedDoubleTap()) },
                        onLaunchApp = viewModel::launchApp,
                        onLaunchGame = viewModel::launchGame,
                        onAddToGameSpace = viewModel::addGamePackage,
                        onUninstallApp = viewModel::uninstallApp,
                        onOpenAppInfo = viewModel::openAppInfo,
                        onUnpinHomeApp = viewModel::unpinAppFromHome,
                        onToggleDockApp = viewModel::toggleDockApp,
                        onHideInVault = viewModel::hideAppInVault,
                        onCreateFolder = viewModel::createFolder,
                        onUpdateFolder = viewModel::updateFolder,
                        onDeleteFolder = viewModel::deleteFolder,
                        onOpenClock = viewModel::openClockApp,
                        onMediaPrev = viewModel::mediaPrevious,
                        onMediaPlayPause = viewModel::mediaPlayPause,
                        onMediaNext = viewModel::mediaNext,
                        onAddNote = viewModel::addQuickNote,
                        onToggleNote = viewModel::toggleQuickNote,
                        onDeleteNote = viewModel::deleteQuickNote,
                        onMascotPositionCommitted = viewModel::updateMascotPosition,
                        onHideMascot = { viewModel.toggleMascot(false) }
                    )

                    // Overlay 1: Auto-Categorized App Drawer with Recent Apps
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.DRAWER,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut()
                    ) {
                        AppDrawerOverlay(
                            config = state.data,
                            visibleApps = visibleApps,
                            recentApps = recentApps,
                            onDismiss = viewModel::closeOverlay,
                            onOpenGameSpace = { viewModel.openOverlay(LauncherOverlay.GAMESPACE) },
                            onOpenVault = { viewModel.openOverlay(LauncherOverlay.VAULT) },
                            onOpenCustomizer = { viewModel.openOverlay(LauncherOverlay.CUSTOMIZER) },
                            onLaunchApp = viewModel::launchApp,
                            onPinToHome = viewModel::pinAppToHome,
                            onToggleDock = viewModel::toggleDockApp,
                            onAddToGameSpace = viewModel::addGamePackage,
                            onHideInVault = viewModel::hideAppInVault,
                            onOpenAppInfo = viewModel::openAppInfo,
                            onUninstallApp = viewModel::uninstallApp
                        )
                    }

                    // Overlay 2: Universal Spotlight Search
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.SPOTLIGHT,
                        enter = slideInVertically { -it / 3 } + fadeIn(),
                        exit = slideOutVertically { -it / 3 } + fadeOut()
                    ) {
                        SpotlightOverlay(
                            searchProvider = viewModel::searchSpotlight,
                            onDismiss = viewModel::closeOverlay,
                            onLaunchApp = viewModel::launchApp,
                            onWebSearch = viewModel::openWebSearch,
                            onExecuteCommand = { cmd ->
                                when (cmd) {
                                    "gamespace" -> viewModel.openOverlay(LauncherOverlay.GAMESPACE)
                                    "edge_panel" -> {
                                        viewModel.closeOverlay()
                                        viewModel.openEdgePanel()
                                    }
                                    "presets" -> viewModel.openOverlay(LauncherOverlay.PRESETS)
                                    "customizer" -> viewModel.openOverlay(LauncherOverlay.CUSTOMIZER)
                                    "vault" -> viewModel.openOverlay(LauncherOverlay.VAULT)
                                    "toggle_dark" -> {
                                        viewModel.toggleQuickDarkMode()
                                        viewModel.closeOverlay()
                                    }
                                    "default_home" -> {
                                        viewModel.openHomeLauncherSettings()
                                        viewModel.closeOverlay()
                                    }
                                }
                            },
                            onCopiedNotice = viewModel::showSnackbar
                        )
                    }

                    // Overlay 3: 1-Tap Preset Studio
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.PRESETS,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        PresetStudioScreen(
                            config = state.data,
                            userPresets = userPresets,
                            onApplyBuiltIn = viewModel::applyBuiltInPreset,
                            onApplyUserPreset = viewModel::applyUserPreset,
                            onSaveCustomPreset = viewModel::saveCurrentAsCustomPreset,
                            onDeleteUserPreset = viewModel::deleteUserPreset,
                            onDismiss = viewModel::closeOverlay
                        )
                    }

                    // Overlay 4: Deep Customizer & Settings
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.CUSTOMIZER,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        CustomizerScreen(
                            config = state.data,
                            userEmail = currentUser.email,
                            onDismiss = viewModel::closeOverlay,
                            onOpenHomeSettings = viewModel::openHomeLauncherSettings,
                            onThemeStyleChange = viewModel::updateThemeStyle,
                            onDarkModeChange = viewModel::updateDarkMode,
                            onDynamicColorChange = viewModel::updateDynamicColor,
                            onWallpaperChange = viewModel::updateWallpaper,
                            onCustomWallpaperPicked = viewModel::setCustomWallpaperUri,
                            onGridChange = viewModel::updateGrid,
                            onIconShapeChange = viewModel::updateIconShape,
                            onIconScaleChange = viewModel::updateIconScale,
                            onShowLabelsChange = viewModel::updateShowLabels,
                            onGlassAlphaChange = viewModel::updateGlassAlpha,
                            onToggleWidget = viewModel::toggleWidget,
                            onToggleMascot = viewModel::toggleMascot,
                            onMascotMoodChange = viewModel::updateMascotMood,
                            onGestureChange = viewModel::updateGesture,
                            onSignOut = {
                                viewModel.closeOverlay()
                                signOutGoogle(credentialManager, scope)
                            }
                        )
                    }

                    // Overlay 5: Private App Vault
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.VAULT,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        PrivateVaultScreen(
                            hasPinConfigured = state.data.hasVaultPin(),
                            isUnlocked = vaultUnlocked,
                            hiddenApps = hiddenApps,
                            visibleApps = visibleApps,
                            iconShape = state.data.resolvedIconShape(),
                            onCreatePin = viewModel::setVaultPin,
                            onVerifyPin = viewModel::attemptUnlockVault,
                            onLaunchApp = viewModel::launchApp,
                            onHideApp = viewModel::hideAppInVault,
                            onUnhideApp = viewModel::unhideAppFromVault,
                            onDismiss = viewModel::closeOverlay
                        )
                    }

                    // Overlay 6: Kira Game Space HUD
                    AnimatedVisibility(
                        visible = activeOverlay == LauncherOverlay.GAMESPACE,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val liveTelemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                        GameSpaceScreen(
                            config = state.data,
                            telemetry = liveTelemetry,
                            gameApps = gameApps,
                            allVisibleApps = visibleApps,
                            boostInProgress = ramBoostInProgress,
                            onSelectProfile = viewModel::setGameProfile,
                            onBoostMemory = viewModel::boostGameMemory,
                            onLaunchGame = viewModel::launchGame,
                            onAddGame = viewModel::addGamePackage,
                            onRemoveGame = viewModel::removeGamePackage,
                            onOpenDndSettings = viewModel::openDndSettings,
                            onOpenDisplaySettings = viewModel::openDisplaySettings,
                            onClose = viewModel::closeOverlay
                        )
                    }

                    // Slide-in Kira Edge Quick Panel
                    KiraEdgePanelOverlay(
                        visible = edgePanelOpen,
                        flashlightOn = flashlightOn,
                        mediaVolume = mediaVolume,
                        recentApps = recentApps,
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onVolumeChange = viewModel::setMediaVolume,
                        onOpenGameSpace = { viewModel.openOverlay(LauncherOverlay.GAMESPACE) },
                        onOpenPresets = { viewModel.openOverlay(LauncherOverlay.PRESETS) },
                        onOpenWifi = viewModel::openWifiSettings,
                        onOpenBluetooth = viewModel::openBluetoothSettings,
                        onOpenDisplay = viewModel::openDisplaySettings,
                        onOpenDnd = viewModel::openDndSettings,
                        onOpenCamera = viewModel::openCameraApp,
                        onLaunchApp = viewModel::launchApp,
                        onDismiss = viewModel::closeEdgePanel
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }
    }
}
