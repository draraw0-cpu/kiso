package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.auth.configureAppCheck
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.HomeLayoutMode
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.AppShortcutItem
import com.example.model.BuiltInWidgetType
import com.example.model.DarkModeOption
import com.example.model.GestureAction
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.ui.KiraLauncherViewModel
import com.example.ui.components.AiHomeOrganizerSheet
import com.example.ui.components.AppLockPinOverlay
import com.example.ui.components.CountdownEventDialog
import com.example.ui.components.HomeEditOverlay
import com.example.ui.components.OsAppActionMenu
import com.example.ui.components.OsGlassFolderPopup
import com.example.ui.components.OsPageManagerOverlay
import com.example.ui.components.QuickEdgeHandleOverlay
import com.example.ui.components.SystemWidgetPickerSheet
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomizerScreen
import com.example.ui.screens.GameSpaceScreen
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.SpotlightOverlay
import com.example.ui.theme.KiraLauncherTheme
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.effectiveSupportsDarkWallpaperInk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private enum class FullScreenDestination {
    NONE,
    GAME_SPACE,
    STUDIO
}

class MainActivity : ComponentActivity() {

    private val viewModel: KiraLauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check BEFORE any Firebase / AI Logic / ViewModel access
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            KiraLauncherApp(viewModel = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetController.startListening()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetController.stopListening()
    }
}

@Composable
private fun KiraLauncherApp(viewModel: KiraLauncherViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val userDisplayName by viewModel.userDisplayName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val layoutMode by viewModel.homeLayoutMode.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val visibleApps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val suggestedApps by viewModel.suggestedApps.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val quickNotes by viewModel.quickNotes.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val selectedIconPack by viewModel.selectedIconPack.collectAsStateWithLifecycle()
    val monochromeIcons by viewModel.monochromeIcons.collectAsStateWithLifecycle()
    val hostedWidgets by viewModel.hostedWidgets.collectAsStateWithLifecycle()
    val gameApps by viewModel.gameApps.collectAsStateWithLifecycle()
    val perGameProfiles by viewModel.perGameProfiles.collectAsStateWithLifecycle()
    val autoDndOnGame by viewModel.autoDndOnGame.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val telemetryHistory by viewModel.telemetryHistory.collectAsStateWithLifecycle()
    val spotlightQuery by viewModel.spotlightQuery.collectAsStateWithLifecycle()
    val spotlightResults by viewModel.spotlightResults.collectAsStateWithLifecycle()
    val spotlightAiState by viewModel.spotlightAiState.collectAsStateWithLifecycle()
    val gamingAiState by viewModel.gamingAiState.collectAsStateWithLifecycle()
    val drawerSearchQuery by viewModel.drawerSearchQuery.collectAsStateWithLifecycle()
    val selectedDrawerCategory by viewModel.selectedDrawerCategory.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    // Kira 5.0 Live OS & Personalization Flows
    val appCustomizations by viewModel.appCustomizations.collectAsStateWithLifecycle()
    val badgeCounts by viewModel.badgeCounts.collectAsStateWithLifecycle()
    val notificationPreviews by viewModel.notificationPreviews.collectAsStateWithLifecycle()
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val glassOpacity by viewModel.glassOpacity.collectAsStateWithLifecycle()
    val showNotificationBadges by viewModel.showNotificationBadges.collectAsStateWithLifecycle()
    val showLiveMediaCapsule by viewModel.showLiveMediaCapsule.collectAsStateWithLifecycle()
    val showQuickEdgeHandle by viewModel.showQuickEdgeHandle.collectAsStateWithLifecycle()
    val twoFingerUpAction by viewModel.twoFingerUpAction.collectAsStateWithLifecycle()
    val extraHomePages by viewModel.extraHomePages.collectAsStateWithLifecycle()
    val pendingUnlockApp by viewModel.pendingUnlockApp.collectAsStateWithLifecycle()

    // Kira 6.0 Flows: 4 Flagship Skins, Wallpaper Contrast, Free-Cell Grid, Interactive Notifications & Game Sessions
    val visualSkin by viewModel.visualSkin.collectAsStateWithLifecycle()
    val showHomeSearchPill by viewModel.showHomeSearchPill.collectAsStateWithLifecycle()
    val wallpaperContrast by viewModel.wallpaperContrast.collectAsStateWithLifecycle()
    val homeGridSlots by viewModel.homeGridSlots.collectAsStateWithLifecycle()
    val notificationsByPackage by viewModel.notificationsByPackage.collectAsStateWithLifecycle()
    val gameSessions by viewModel.gameSessions.collectAsStateWithLifecycle()
    val shelfBriefingState by viewModel.shelfBriefingState.collectAsStateWithLifecycle()

    // Kira 6.5 Ultimate Flows: Cloud Layout Backups, AI Auto-Organizer, Countdown Events, World Clock & Hardware Quick Toggles
    val cloudLayoutBackups by viewModel.cloudLayoutBackups.collectAsStateWithLifecycle()
    val aiOrganizerState by viewModel.aiOrganizerState.collectAsStateWithLifecycle()
    val countdownEvents by viewModel.countdownEvents.collectAsStateWithLifecycle()
    val worldClockPresetIndex by viewModel.worldClockPresetIndex.collectAsStateWithLifecycle()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsStateWithLifecycle()
    val isWifiConnected by viewModel.isWifiConnected.collectAsStateWithLifecycle()
    val networkLabel by viewModel.networkLabel.collectAsStateWithLifecycle()

    var notificationAccessEnabled by remember { mutableStateOf(viewModel.isNotificationAccessEnabled()) }
    var hasShortcutPermission by remember { mutableStateOf(viewModel.hasShortcutPermission()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationAccessEnabled = viewModel.isNotificationAccessEnabled()
                hasShortcutPermission = viewModel.hasShortcutPermission()
                viewModel.onLauncherResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Silent auto sign-in check on boot if not signed in
    LaunchedEffect(Unit) {
        if (!isSignedIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { viewModel.onUserAuthenticated() },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    // Auto-dismiss transient pill banner
    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(2_200L)
            viewModel.clearBanner()
        }
    }

    KiraLauncherTheme(
        themeStyle = config.resolvedThemeStyle(),
        visualSkin = visualSkin,
        wallpaperContrast = wallpaperContrast,
        darkModeOption = config.resolvedDarkMode(),
        useDynamicColor = config.useDynamicColor
    ) {
        val atelier = LocalKiraAtelier.current
        val hostView = LocalView.current
        val monoTint = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()
        val monoBg = MaterialTheme.colorScheme.primaryContainer.toArgb()
        LaunchedEffect(monoTint, monoBg) {
            viewModel.updateMonochromePalette(monoTint, monoBg)
        }

        if (!isSignedIn) {
            val authLightBars = effectiveSupportsDarkWallpaperInk(
                wallpaperId = atelier.defaultWallpaperId,
                skin = visualSkin,
                systemContrast = wallpaperContrast
            )
            SideEffect {
                val window = (context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, hostView).apply {
                    isAppearanceLightStatusBars = authLightBars
                    isAppearanceLightNavigationBars = atelier.isLightPalette
                }
            }
            AuthScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                selectedSkin = visualSkin,
                onSelectSkin = { viewModel.setVisualSkin(it) },
                onGoogleSignIn = {
                    isSigningIn = true
                    authError = null
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isSigningIn = false
                            viewModel.onUserAuthenticated()
                        },
                        onAuthError = { msg ->
                            isSigningIn = false
                            authError = msg
                        },
                        onAuthCancelled = {
                            isSigningIn = false
                        },
                        scope = scope
                    )
                }
            )
            return@KiraLauncherTheme
        }

        // ---- Active Authenticated Launcher 5.0 Shell (ZERO Loading Spinner on Home!) ----
        var fullScreen by remember { mutableStateOf(FullScreenDestination.NONE) }
        var activeFolderId by remember { mutableStateOf<String?>(null) }
        var contextMenuApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
        var contextMenuShortcuts by remember { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
        var showWidgetPicker by remember { mutableStateOf(false) }

        LaunchedEffect(contextMenuApp) {
            val target = contextMenuApp
            contextMenuShortcuts = if (target != null) {
                viewModel.loadAppShortcuts(target.packageName)
            } else {
                emptyList()
            }
        }
        var showPageManager by remember { mutableStateOf(false) }
        var showHomeEditMode by remember { mutableStateOf(false) }
        var showCountdownDialog by remember { mutableStateOf(false) }
        var edgeHandleExpanded by remember { mutableStateOf(false) }
        var currentHomePage by remember { mutableIntStateOf(1) }
        var requestedHomePage by remember { mutableStateOf<Int?>(null) }
        var pendingBindWidgetId by remember { mutableIntStateOf(-1) }
        var isDraggingGrid by remember { mutableStateOf(false) }
        var rootHeightPx by remember { mutableIntStateOf(1920) }

        val activeFolder: AppFolder? = remember(activeFolderId, folders) {
            activeFolderId?.let { id -> folders.firstOrNull { it.id == id } }
        }
        val appMap = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
        val pinnedHomeApps = remember(config.pinnedHomePackages, appMap) {
            config.pinnedHomePackages.mapNotNull { appMap[it] }
        }
        val recentEdgeApps = remember(config.recentPackages, appMap, suggestedApps) {
            val fromRecent = config.recentPackages.mapNotNull { appMap[it] }.take(5)
            fromRecent.ifEmpty { suggestedApps.take(5) }
        }

        // Zero-Recomposition, Zero-Allocation GPU Sheet & Depth Fractions
        var drawerFraction by remember { mutableFloatStateOf(0f) }
        var spotlightFraction by remember { mutableFloatStateOf(0f) }
        var shelfBlurFraction by remember { mutableFloatStateOf(0f) }
        var sheetAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        val modalDepthFraction by animateFloatAsState(
            targetValue = if (activeFolderId != null || showPageManager || contextMenuApp != null) 0.90f else 0f,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "modal_depth_fraction"
        )
        val unifiedDepthFraction by remember {
            derivedStateOf {
                maxOf(drawerFraction, spotlightFraction, modalDepthFraction, shelfBlurFraction)
            }
        }

        val showDrawerLayer by remember { derivedStateOf { drawerFraction > 0.002f } }
        val showSpotlightLayer by remember { derivedStateOf { spotlightFraction > 0.002f } }
        val isSpotlightFullyOpen by remember { derivedStateOf { spotlightFraction > 0.85f } }

        // Dynamic Edge-to-Edge Status Bar & Navigation Bar Icon Polarity (Light/Dark Ink Sync)
        val activeWallpaperId = config.wallpaperId.ifBlank { atelier.defaultWallpaperId }
        val homeLightBars = effectiveSupportsDarkWallpaperInk(
            wallpaperId = activeWallpaperId,
            skin = visualSkin,
            systemContrast = wallpaperContrast
        )
        val effectiveLightStatusBars = when {
            fullScreen != FullScreenDestination.NONE -> atelier.isLightPalette
            showDrawerLayer || showSpotlightLayer -> atelier.isLightPalette
            else -> homeLightBars
        }
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, hostView).apply {
                isAppearanceLightStatusBars = effectiveLightStatusBars
                isAppearanceLightNavigationBars = if (showDrawerLayer || showSpotlightLayer || fullScreen != FullScreenDestination.NONE) {
                    atelier.isLightPalette
                } else {
                    homeLightBars
                }
            }
        }

        val sheetSpring = remember {
            spring<Float>(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
        }

        fun animateDrawerTo(target: Float, initialVelocity: Float = 0f) {
            sheetAnimJob?.cancel()
            sheetAnimJob = scope.launch {
                spotlightFraction = 0f
                edgeHandleExpanded = false
                androidx.compose.animation.core.animate(
                    initialValue = drawerFraction,
                    targetValue = target,
                    initialVelocity = initialVelocity,
                    animationSpec = sheetSpring
                ) { value, _ ->
                    drawerFraction = value
                }
                if (target <= 0.01f) viewModel.updateDrawerSearchQuery("")
            }
        }

        fun animateSpotlightTo(target: Float, initialVelocity: Float = 0f) {
            sheetAnimJob?.cancel()
            sheetAnimJob = scope.launch {
                drawerFraction = 0f
                edgeHandleExpanded = false
                androidx.compose.animation.core.animate(
                    initialValue = spotlightFraction,
                    targetValue = target,
                    initialVelocity = initialVelocity,
                    animationSpec = sheetSpring
                ) { value, _ ->
                    spotlightFraction = value
                }
                if (target <= 0.01f) {
                    viewModel.updateSpotlightQuery("")
                    viewModel.clearSpotlightAi()
                }
            }
        }

        fun openDrawer() = animateDrawerTo(1f)
        fun closeDrawer() = animateDrawerTo(0f)
        fun openSpotlight() = animateSpotlightTo(1f)
        fun closeSpotlight() = animateSpotlightTo(0f)

        fun executeGestureAction(action: GestureAction) {
            when (action) {
                GestureAction.OPEN_DRAWER -> openDrawer()
                GestureAction.OPEN_GAMESPACE -> fullScreen = FullScreenDestination.GAME_SPACE
                GestureAction.OPEN_PRESETS, GestureAction.OPEN_VAULT -> fullScreen = FullScreenDestination.STUDIO
                GestureAction.OPEN_SPOTLIGHT -> openSpotlight()
                GestureAction.TOGGLE_MINIMAL -> viewModel.setShowLabels(!config.showLabels)
            }
        }

        fun executeLauncherCommand(cmdId: String) {
            when {
                cmdId == "gamespace" -> fullScreen = FullScreenDestination.GAME_SPACE
                cmdId == "studio" || cmdId == "customizer" -> fullScreen = FullScreenDestination.STUDIO
                cmdId == "spotlight" -> openSpotlight()
                cmdId == "wallpaper" -> viewModel.openSystemWallpaperPicker()
                cmdId == "toggle_dark" -> viewModel.toggleDarkModeQuick()
                cmdId == "flow_mode" -> {
                    viewModel.setHomeLayoutMode(HomeLayoutMode.KIRA_FLOW)
                    viewModel.showBanner("Đã chuyển sang chế độ 1 tay Kira Flow")
                }
                cmdId == "grid_mode" -> {
                    viewModel.setHomeLayoutMode(HomeLayoutMode.CLASSIC_GRID)
                    viewModel.showBanner("Đã chuyển sang Lưới chuẩn")
                }
                cmdId == "page_manager" -> showPageManager = true
                cmdId == "default_home" -> viewModel.openDefaultLauncherSettings()
                cmdId == "skin_liquid" -> viewModel.setVisualSkin(KiraVisualSkin.LIQUID_GLASS)
                cmdId == "skin_material" -> viewModel.setVisualSkin(KiraVisualSkin.MATERIAL_PURE)
                cmdId == "skin_cyber" -> viewModel.setVisualSkin(KiraVisualSkin.CYBER_MONO)
                cmdId == "skin_niagara" -> viewModel.setVisualSkin(KiraVisualSkin.NIAGARA_FLOW)
                cmdId == "add_widget_clock" -> viewModel.addBuiltInWidget(BuiltInWidgetType.CLOCK_HERO, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_battery" -> viewModel.addBuiltInWidget(BuiltInWidgetType.BATTERY_RING, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_media" -> viewModel.addBuiltInWidget(BuiltInWidgetType.LIVE_MEDIA, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_notes" -> viewModel.addBuiltInWidget(BuiltInWidgetType.QUICK_NOTES, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_game" -> viewModel.addBuiltInWidget(BuiltInWidgetType.GAME_STRIP, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_calendar" -> viewModel.addBuiltInWidget(BuiltInWidgetType.CALENDAR_COUNTDOWN, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_worldclock" -> viewModel.addBuiltInWidget(BuiltInWidgetType.WORLD_CLOCK_FOCUS, currentHomePage.coerceAtLeast(1))
                cmdId == "add_widget_toggles" -> viewModel.addBuiltInWidget(BuiltInWidgetType.QUICK_TOGGLES, currentHomePage.coerceAtLeast(1))
                cmdId == "ai_organize_home" -> {
                    closeSpotlight()
                    viewModel.generateAiHomeOrganization()
                }
                cmdId.startsWith("open_app:") -> {
                    val pkg = cmdId.removePrefix("open_app:").trim()
                    if (pkg.isNotBlank()) viewModel.launchPackageByName(pkg)
                }
            }
        }

        fun executeSwipeUpTarget(target: String) {
            when {
                target.startsWith("APP:") -> {
                    val pkg = target.removePrefix("APP:").trim()
                    if (pkg.isNotBlank()) viewModel.launchPackageByName(pkg)
                }
                target.startsWith("CMD:") -> {
                    executeLauncherCommand(target.removePrefix("CMD:").trim())
                }
            }
        }

        // Android 14-16 Predictive Back Gestures with real progress-driven spring animations
        PredictiveBackHandler(enabled = showSpotlightLayer) { progressFlow ->
            try {
                sheetAnimJob?.cancel()
                progressFlow.collect { backEvent ->
                    spotlightFraction = (1f - backEvent.progress).coerceIn(0f, 1f)
                }
                closeSpotlight()
            } catch (_: CancellationException) {
                openSpotlight()
            }
        }

        PredictiveBackHandler(enabled = showDrawerLayer && !showSpotlightLayer) { progressFlow ->
            try {
                sheetAnimJob?.cancel()
                progressFlow.collect { backEvent ->
                    drawerFraction = (1f - backEvent.progress).coerceIn(0f, 1f)
                }
                closeDrawer()
            } catch (_: CancellationException) {
                openDrawer()
            }
        }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                viewModel.setCustomWallpaperUri(uri.toString())
            }
        }

        val widgetBindLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val id = pendingBindWidgetId
            pendingBindWidgetId = -1
            if (id != -1) {
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.addHostedWidget(id)
                } else {
                    viewModel.widgetController.deleteWidgetId(id)
                }
            }
        }

        val isHomeInteractive = fullScreen == FullScreenDestination.NONE &&
            activeFolderId == null &&
            contextMenuApp == null &&
            !showPageManager &&
            !showHomeEditMode &&
            pendingUnlockApp == null &&
            !isDraggingGrid

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { if (it.height > 0) rootHeightPx = it.height }
                // Multi-Touch Gestures 2.0 (Pinch-In -> Page Manager; 2-Finger Swipe Up -> Custom Action)
                .pointerInput(isHomeInteractive, twoFingerUpAction) {
                    if (!isHomeInteractive) return@pointerInput
                    awaitEachGesture {
                        var initialDistance = -1f
                        var initialCentroidY = -1f
                        var fired = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2 && !fired && drawerFraction <= 0.05f && spotlightFraction <= 0.05f) {
                                val p0 = pressed[0].position
                                val p1 = pressed[1].position
                                val dist = hypot(p0.x - p1.x, p0.y - p1.y)
                                val centroidY = (p0.y + p1.y) * 0.5f
                                if (initialDistance < 0f) {
                                    initialDistance = dist
                                    initialCentroidY = centroidY
                                } else {
                                    val distDelta = initialDistance - dist
                                    val upDelta = initialCentroidY - centroidY
                                    if (distDelta > 105f && dist < initialDistance * 0.78f) {
                                        fired = true
                                        pressed.forEach { it.consume() }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showPageManager = true
                                    } else if (upDelta > 125f && abs(distDelta) < 85f) {
                                        fired = true
                                        pressed.forEach { it.consume() }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        executeGestureAction(twoFingerUpAction)
                                    }
                                }
                            }
                        }
                    }
                }
                // Unified Root 1-Finger Vertical Gesture Dispatcher (0 coroutine allocations per frame!)
                .pointerInput(isHomeInteractive) {
                    if (!isHomeInteractive) return@pointerInput

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var initialDy = 0f
                        val dragChange = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            initialDy = over
                            change.consume()
                        } ?: return@awaitEachGesture

                        val targetMode = when {
                            drawerFraction > 0.5f && initialDy > 0f -> 1
                            spotlightFraction > 0.5f && initialDy < 0f -> 2
                            drawerFraction <= 0.05f && spotlightFraction <= 0.05f && initialDy < 0f -> 1
                            drawerFraction <= 0.05f && spotlightFraction <= 0.05f && initialDy > 0f -> 2
                            else -> 0
                        }
                        if (targetMode == 0) return@awaitEachGesture

                        sheetAnimJob?.cancel()
                        val travelPx = (rootHeightPx * 0.55f).coerceAtLeast(320f)
                        velocityTracker.addPosition(dragChange.uptimeMillis, dragChange.position)

                        verticalDrag(dragChange.id) { change ->
                            val dy = change.positionChange().y
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            if (targetMode == 1) {
                                drawerFraction = (drawerFraction - dy / travelPx).coerceIn(0f, 1f)
                            } else {
                                spotlightFraction = (spotlightFraction + dy / travelPx).coerceIn(0f, 1f)
                            }
                        }

                        val velocityY = velocityTracker.calculateVelocity().y
                        if (targetMode == 1) {
                            val shouldOpen = velocityY < -600f || (velocityY <= 600f && drawerFraction > 0.32f)
                            animateDrawerTo(if (shouldOpen) 1f else 0f, initialVelocity = -velocityY / travelPx)
                        } else {
                            val shouldOpen = velocityY > 600f || (velocityY >= -600f && spotlightFraction > 0.32f)
                            animateSpotlightTo(if (shouldOpen) 1f else 0f, initialVelocity = velocityY / travelPx)
                        }
                    }
                }
        ) {
            // Layers 0 + 1 wrapped in continuous GPU-accelerated Android 12+ RenderEffect backdrop blur
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val depth = unifiedDepthFraction
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && depth > 0.02f) {
                            val radiusPx = (depth * 48f).coerceIn(1f, 48f)
                            renderEffect = RenderEffect.createBlurEffect(
                                radiusPx,
                                radiusPx,
                                Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        } else {
                            renderEffect = null
                        }
                    }
            ) {
                // Layer 0: Depth-Reactive 12-Artwork / Custom / Live System Wallpaper
                WallpaperBackdrop(
                    wallpaperId = config.wallpaperId,
                    customWallpaperUri = config.customWallpaperUri,
                    depthFraction = unifiedDepthFraction
                )

                // Layer 1: Flagship OS 8.0 Free-Cell Home Workspace
                HomeWorkspaceScreen(
                    config = config,
                    layoutMode = layoutMode,
                    visibleApps = visibleApps,
                    recentGames = gameApps,
                    folders = folders,
                    homeGridSlots = homeGridSlots,
                    quickNotes = quickNotes,
                    telemetry = telemetry,
                    hostedWidgets = hostedWidgets,
                    widgetController = viewModel.widgetController,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    appCustomizations = appCustomizations,
                    badgeCounts = badgeCounts,
                    showBadges = showNotificationBadges,
                    activeMedia = activeMedia,
                    showLiveMediaCapsule = showLiveMediaCapsule,
                    showHomeSearchPill = showHomeSearchPill,
                    isEditMode = showHomeEditMode,
                    glassOpacity = glassOpacity,
                    extraHomePages = extraHomePages,
                    requestedPageIndex = requestedHomePage,
                    onRequestedPageHandled = { requestedHomePage = null },
                    onCurrentPageChanged = { currentHomePage = it },
                    onShelfBlurProgressChanged = { shelfBlurFraction = it },
                    onMediaPrev = { viewModel.skipMediaPrevious() },
                    onMediaPlayPause = { viewModel.toggleMediaPlayPause() },
                    onMediaNext = { viewModel.skipMediaNext() },
                    onMediaSeek = { posMs -> viewModel.seekMediaTo(posMs) },
                    onOpenMediaApp = { pkg -> viewModel.launchPackageByName(pkg) },
                    onLaunchApp = { app, view, rect -> viewModel.requestLaunchApp(app, view, rect) },
                    onOpenAppMenu = { contextMenuApp = it },
                    onOpenFolder = { activeFolderId = it.id },
                    onMoveGridSlot = { slotId, col, row, cols -> viewModel.moveGridSlot(slotId, col, row, cols) },
                    onResizeGridSlot = { slotId, cols -> viewModel.resizeGridSlot(slotId, cols) },
                    onMoveGridSlotToPage = { slotId, targetPage, cols -> viewModel.moveGridSlotToPage(slotId, targetPage, cols) },
                    onRemoveGridSlot = { viewModel.removeGridSlot(it) },
                    onMergeIntoFolder = { src, dst -> viewModel.mergeAppsIntoFolder(src, dst) },
                    onAddAppToFolder = { folder, pkg -> viewModel.addAppToFolder(folder, pkg) },
                    onAppInfo = { viewModel.openAppInfo(it) },
                    onUninstallApp = { viewModel.requestUninstall(it) },
                    onTriggerSwipeUp = { target -> executeSwipeUpTarget(target) },
                    countdownEvents = countdownEvents,
                    onAddCountdownClick = { showCountdownDialog = true },
                    worldClockPresetIndex = worldClockPresetIndex,
                    onCycleWorldClock = { viewModel.cycleWorldClockPreset() },
                    isFlashlightOn = isFlashlightOn,
                    isWifiConnected = isWifiConnected,
                    networkLabel = networkLabel,
                    isDarkTheme = config.resolvedDarkMode() == DarkModeOption.DARK,
                    onToggleFlashlight = { viewModel.toggleFlashlight() },
                    onOpenInternetPanel = { viewModel.openInternetPanel() },
                    onOpenBluetoothSettings = { viewModel.openBluetoothSettings() },
                    onToggleDarkMode = { viewModel.toggleDarkModeQuick() },
                    onOpenSpotlight = { openSpotlight() },
                    onOpenGameSpace = { fullScreen = FullScreenDestination.GAME_SPACE },
                    onOpenStudio = { fullScreen = FullScreenDestination.STUDIO },
                    onOpenNotificationSettings = { viewModel.openNotificationAccessSettings() },
                    onOpenPageManager = { showPageManager = true },
                    onEnterEditMode = { showHomeEditMode = true },
                    onDoubleTapHome = { executeGestureAction(config.resolvedDoubleTap()) },
                    onAddSystemWidget = { showWidgetPicker = true },
                    onCycleWidgetSize = { viewModel.cycleHostedWidgetSize(it) },
                    onRemoveSystemWidget = { viewModel.removeHostedWidget(it) },
                    onAddQuickNote = { txt, tag -> viewModel.addQuickNote(txt, tag) },
                    onToggleQuickNote = { viewModel.toggleQuickNote(it) },
                    onDeleteQuickNote = { viewModel.deleteQuickNote(it) },
                    onOpenSystemWallpaper = { viewModel.openSystemWallpaperPicker() },
                    shelfBriefingState = shelfBriefingState,
                    onRefreshShelfBriefing = { viewModel.generateSmartShelfBriefing() },
                    onRunBriefingCommand = { cmd -> executeLauncherCommand(cmd) },
                    onDraggingChanged = { isDraggingGrid = it },
                    modifier = Modifier.graphicsLayer {
                        val p = maxOf(drawerFraction, spotlightFraction, modalDepthFraction * 0.65f)
                        val s = 1f - p * 0.075f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - p * 0.32f
                    }
                )
            }

            // Layer 1.2: OS Long-Press Empty Wallpaper Edit Bar, 12-Wallpaper Gallery & Built-in Widget Gallery
            AnimatedVisibility(
                visible = showHomeEditMode && fullScreen == FullScreenDestination.NONE,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(18f)
            ) {
                HomeEditOverlay(
                    currentSkin = visualSkin,
                    currentWallpaperId = config.wallpaperId,
                    glassOpacity = glassOpacity,
                    onSelectSkin = { viewModel.setVisualSkin(it) },
                    onSelectWallpaper = { viewModel.setWallpaperId(it) },
                    onPickCustomWallpaper = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAddBuiltInWidget = { type ->
                        viewModel.addBuiltInWidget(type, preferredPage = currentHomePage.coerceAtLeast(1))
                    },
                    onAddAndroidSystemWidget = { showWidgetPicker = true },
                    onResetDefaultLayout = { viewModel.resetDefaultHomeLayout() },
                    onOpenWallpaperPicker = { viewModel.openSystemWallpaperPicker() },
                    onOpenPageManager = { showPageManager = true },
                    onOpenStudio = { fullScreen = FullScreenDestination.STUDIO },
                    onTriggerAiOrganize = { viewModel.generateAiHomeOrganization() },
                    onDismiss = { showHomeEditMode = false }
                )
            }

            // Layer 1.5: Optional Quick Edge Handle & Liquid Glass Recent Rail (Default OFF for clean Home)
            if (showQuickEdgeHandle && isHomeInteractive && !showDrawerLayer && !showSpotlightLayer) {
                QuickEdgeHandleOverlay(
                    enabled = true,
                    expanded = edgeHandleExpanded,
                    recentApps = recentEdgeApps,
                    glassOpacity = glassOpacity,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onToggleExpanded = { edgeHandleExpanded = it },
                    onLaunchApp = { viewModel.requestLaunchApp(it) },
                    onOpenSpotlight = { openSpotlight() },
                    onOpenGameSpace = { fullScreen = FullScreenDestination.GAME_SPACE },
                    onOpenStudio = { fullScreen = FullScreenDestination.STUDIO },
                    modifier = Modifier.zIndex(8f)
                )
            }

            // Layer 2: Translucent GPU 1:1 Pull-to-Dismiss App Drawer Overlay
            if (showDrawerLayer) {
                AppDrawerOverlay(
                    apps = visibleApps,
                    suggestedApps = suggestedApps,
                    appCustomizations = appCustomizations,
                    badgeCounts = badgeCounts,
                    showBadges = showNotificationBadges,
                    searchQuery = drawerSearchQuery,
                    selectedCategory = selectedDrawerCategory,
                    gridColumns = config.gridColumns,
                    iconShape = config.resolvedIconShape(),
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    onSearchQueryChange = { viewModel.updateDrawerSearchQuery(it) },
                    onSelectCategory = { viewModel.selectDrawerCategory(it) },
                    onLaunchApp = { app ->
                        closeDrawer()
                        viewModel.requestLaunchApp(app)
                    },
                    onOpenAppMenu = { contextMenuApp = it },
                    onPullDismissDelta = { dyPx ->
                        sheetAnimJob?.cancel()
                        val travelPx = (rootHeightPx * 0.55f).coerceAtLeast(320f)
                        drawerFraction = (drawerFraction - dyPx / travelPx).coerceIn(0f, 1f)
                    },
                    onPullDismissEnd = { velocityY ->
                        val travelPx = (rootHeightPx * 0.55f).coerceAtLeast(320f)
                        val shouldClose = velocityY > 550f || drawerFraction < 0.72f
                        animateDrawerTo(if (shouldClose) 0f else 1f, initialVelocity = -velocityY / travelPx)
                    },
                    onDismiss = { closeDrawer() },
                    modifier = Modifier
                        .zIndex(10f)
                        .graphicsLayer {
                            val p = drawerFraction
                            translationY = (1f - p) * size.height * 0.42f
                            scaleX = 0.96f + p * 0.04f
                            scaleY = 0.96f + p * 0.04f
                            alpha = (p * 1.35f).coerceIn(0f, 1f)
                        }
                )
            }

            // Layer 3: Translucent GPU 1:1 Spotlight + Kira AI Overlay
            if (showSpotlightLayer) {
                SpotlightOverlay(
                    query = spotlightQuery,
                    results = spotlightResults,
                    aiState = spotlightAiState,
                    isActive = isSpotlightFullyOpen,
                    appCustomizations = appCustomizations,
                    badgeCounts = badgeCounts,
                    showBadges = showNotificationBadges,
                    iconShape = config.resolvedIconShape(),
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    onQueryChange = { viewModel.updateSpotlightQuery(it) },
                    onAskAi = { viewModel.askSpotlightAi(it) },
                    onClearAi = { viewModel.clearSpotlightAi() },
                    onLaunchApp = { viewModel.requestLaunchApp(it) },
                    onRunCommand = { cmdId -> executeLauncherCommand(cmdId) },
                    onWebSearch = { viewModel.openWebSearch(it) },
                    onPullDismissDelta = { dyPx ->
                        sheetAnimJob?.cancel()
                        val travelPx = (rootHeightPx * 0.45f).coerceAtLeast(280f)
                        spotlightFraction = (spotlightFraction + dyPx / travelPx).coerceIn(0f, 1f)
                    },
                    onPullDismissEnd = { velocityY ->
                        val travelPx = (rootHeightPx * 0.45f).coerceAtLeast(280f)
                        val shouldClose = velocityY < -520f || spotlightFraction < 0.72f
                        animateSpotlightTo(if (shouldClose) 0f else 1f, initialVelocity = velocityY / travelPx)
                    },
                    onDismiss = { closeSpotlight() },
                    modifier = Modifier
                        .zIndex(12f)
                        .graphicsLayer {
                            val p = spotlightFraction
                            translationY = -(1f - p) * 120f
                            scaleX = 0.97f + p * 0.03f
                            scaleY = 0.97f + p * 0.03f
                            alpha = p.coerceIn(0f, 1f)
                        }
                )
            }

            // Layer 4: Authentic Frosted Glass Folder Popup
            Box(modifier = Modifier.zIndex(20f)) {
                OsGlassFolderPopup(
                    folder = activeFolder,
                    allApps = visibleApps,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochrome = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onLaunchApp = { viewModel.requestLaunchApp(it) },
                    onRemoveAppFromFolder = { folder, pkg -> viewModel.removeAppFromFolder(folder, pkg) },
                    onAddAppToFolder = { folder, pkg -> viewModel.addAppToFolder(folder, pkg) },
                    onRenameFolder = { folder, newName -> viewModel.renameFolder(folder, newName) },
                    onDeleteFolder = { viewModel.deleteFolder(it) },
                    onDismiss = { activeFolderId = null }
                )
            }

            // Layer 5: Floating Liquid Glass App Action Menu (Real App Shortcuts + Interactive Notifications + Swipe-Up Customizer)
            Box(modifier = Modifier.zIndex(25f)) {
                val menuApp = contextMenuApp
                val menuCustom = menuApp?.let { appCustomizations[it.packageName] } ?: AppCustomization()
                val menuPreview = menuApp?.let { notificationPreviews[it.packageName] }
                val menuNotifications = menuApp?.let { notificationsByPackage[it.packageName] }.orEmpty()
                OsAppActionMenu(
                    app = menuApp,
                    customization = menuCustom,
                    notificationPreview = menuPreview,
                    activeNotifications = menuNotifications,
                    shortcuts = contextMenuShortcuts,
                    hasShortcutPermission = hasShortcutPermission,
                    allApps = visibleApps,
                    isPinnedHome = menuApp?.packageName in config.pinnedHomePackages,
                    isInDock = menuApp?.packageName in config.dockPackages,
                    isPinnedGame = menuApp?.packageName in config.gamePackages,
                    folders = folders,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochrome = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onOpenNotification = { key -> viewModel.openActiveNotification(key) },
                    onDismissNotification = { key -> viewModel.dismissActiveNotification(key) },
                    onLaunchShortcut = { sc -> viewModel.launchAppShortcut(sc) },
                    onOpenDefaultLauncherSettings = { viewModel.openDefaultLauncherSettings() },
                    onTogglePinHome = { app ->
                        if (app.packageName in config.pinnedHomePackages) viewModel.unpinFromHome(app.packageName)
                        else viewModel.pinToHome(app.packageName)
                    },
                    onToggleDock = { viewModel.toggleDockApp(it.packageName) },
                    onAddToFolder = { folder, app -> viewModel.addAppToFolder(folder, app.packageName) },
                    onToggleGame = { viewModel.togglePinnedGame(it.packageName) },
                    onSaveCustomization = { pkg, customLabel, hideLabel, lockedWithPin, swipeUpTarget ->
                        viewModel.saveAppCustomization(pkg, customLabel, hideLabel, lockedWithPin, swipeUpTarget)
                    },
                    onHideApp = { viewModel.toggleHiddenApp(it.packageName) },
                    onOpenInfo = { viewModel.openAppInfo(it.packageName) },
                    onUninstall = { viewModel.requestUninstall(it.packageName) },
                    onDismiss = { contextMenuApp = null }
                )
            }

            // Layer 5.5: Pinch-to-Overview Home Page Manager
            AnimatedVisibility(
                visible = showPageManager,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.zIndex(28f)
            ) {
                OsPageManagerOverlay(
                    currentPage = currentHomePage,
                    pinnedApps = pinnedHomeApps,
                    folders = folders,
                    gridColumns = config.gridColumns,
                    extraHomePages = extraHomePages,
                    hostedWidgetCount = hostedWidgets.size,
                    quickNotesCount = quickNotes.size,
                    glassOpacity = glassOpacity,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onSelectPage = { idx -> requestedHomePage = idx },
                    onAddPage = { viewModel.addExtraHomePage() },
                    onRemoveExtraPage = { viewModel.removeExtraHomePage() },
                    onOpenWallpaper = { viewModel.openSystemWallpaperPicker() },
                    onOpenStudio = { fullScreen = FullScreenDestination.STUDIO },
                    onDismiss = { showPageManager = false }
                )
            }

            // Layer 6: Full-Screen Game Space Pro 2.0 or Kira Studio 5.0
            AnimatedVisibility(
                visible = fullScreen == FullScreenDestination.GAME_SPACE,
                enter = fadeIn() + slideInVertically { it / 10 },
                exit = fadeOut() + slideOutVertically { it / 10 },
                modifier = Modifier.zIndex(30f)
            ) {
                GameSpaceScreen(
                    games = gameApps,
                    allApps = visibleApps,
                    appCustomizations = appCustomizations,
                    pinnedGamePackages = config.gamePackages,
                    globalProfile = config.resolvedGameProfile(),
                    perGameProfiles = perGameProfiles,
                    autoDndOnGame = autoDndOnGame,
                    telemetry = telemetry,
                    telemetryHistory = telemetryHistory,
                    gameSessions = gameSessions,
                    gamingAiState = gamingAiState,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onSamplingActiveChanged = { viewModel.setGameSpaceSamplingActive(it) },
                    onAnalyzeWithAi = { viewModel.analyzeGamingWithAi() },
                    onLaunchGame = { viewModel.launchGame(it) },
                    onSetGlobalProfile = { viewModel.setGlobalGameProfile(it) },
                    onSetPerGameProfile = { pkg, prof -> viewModel.setGameSpecificProfile(pkg, prof) },
                    onTogglePinnedGame = { viewModel.togglePinnedGame(it) },
                    onToggleAutoDnd = { viewModel.setAutoDndOnGame(it) },
                    onOpenDndSettings = { viewModel.openDndAccessSettings() },
                    onMeasurePing = { viewModel.measureNetworkPing() },
                    onBack = { fullScreen = FullScreenDestination.NONE }
                )
            }

            AnimatedVisibility(
                visible = fullScreen == FullScreenDestination.STUDIO,
                enter = fadeIn() + slideInVertically { it / 10 },
                exit = fadeOut() + slideOutVertically { it / 10 },
                modifier = Modifier.zIndex(30f)
            ) {
                CustomizerScreen(
                    config = config,
                    visualSkin = visualSkin,
                    layoutMode = layoutMode,
                    allApps = installedApps,
                    previewApps = visibleApps.take(5),
                    iconPacks = iconPacks,
                    selectedIconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    glassOpacity = glassOpacity,
                    notificationAccessEnabled = notificationAccessEnabled,
                    showNotificationBadges = showNotificationBadges,
                    showLiveMediaCapsule = showLiveMediaCapsule,
                    showHomeSearchPill = showHomeSearchPill,
                    showQuickEdgeHandle = showQuickEdgeHandle,
                    twoFingerUpAction = twoFingerUpAction,
                    iconPackManager = viewModel.iconPackManager,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    onSelectVisualSkin = { viewModel.setVisualSkin(it) },
                    onApplyPreset = { viewModel.applyBuiltInPreset(it) },
                    onSetLayoutMode = { viewModel.setHomeLayoutMode(it) },
                    onSetDarkMode = { viewModel.setDarkMode(it) },
                    onSetDynamicColor = { viewModel.setUseDynamicColor(it) },
                    onSetGridColumns = { viewModel.setGridColumns(it) },
                    onSetIconShape = { viewModel.setIconShape(it) },
                    onSetIconScale = { viewModel.setIconScale(it) },
                    onSetShowLabels = { viewModel.setShowLabels(it) },
                    onSetGlassOpacity = { viewModel.setGlassOpacity(it) },
                    onOpenNotificationAccessSettings = { viewModel.openNotificationAccessSettings() },
                    onSetShowNotificationBadges = { viewModel.setShowNotificationBadges(it) },
                    onSetShowLiveMediaCapsule = { viewModel.setShowLiveMediaCapsule(it) },
                    onSetShowHomeSearchPill = { viewModel.setShowHomeSearchPill(it) },
                    onSetShowQuickEdgeHandle = { viewModel.setShowQuickEdgeHandle(it) },
                    onSetTwoFingerUpAction = { viewModel.setTwoFingerUpAction(it) },
                    onOpenPageManager = { showPageManager = true },
                    onResetHomeLayout = { viewModel.resetDefaultHomeLayout() },
                    onSelectWallpaper = { viewModel.setWallpaperId(it) },
                    onUseSystemWallpaper = {
                        viewModel.setWallpaperId("system")
                        viewModel.showBanner("Đã bật hình nền gốc hệ thống")
                    },
                    onOpenSystemWallpaperPicker = { viewModel.openSystemWallpaperPicker() },
                    onPickPhotoWallpaper = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectIconPack = { viewModel.setSelectedIconPack(it) },
                    onRefreshIconPacks = { viewModel.refreshIconPacks() },
                    onSetMonochromeIcons = { viewModel.setMonochromeIcons(it) },
                    onSetDoubleTapAction = { viewModel.setDoubleTapAction(it) },
                    onToggleHiddenApp = { viewModel.toggleHiddenApp(it) },
                    onVerifyPin = { viewModel.verifyVaultPin(it) },
                    onSetPin = { viewModel.setVaultPin(it) },
                    onOpenDefaultLauncherSettings = { viewModel.openDefaultLauncherSettings() },
                    cloudBackups = cloudLayoutBackups,
                    onSaveCloudBackup = { name -> viewModel.saveCloudLayoutBackup(name) },
                    onRestoreCloudBackup = { backup -> viewModel.restoreCloudLayoutBackup(backup) },
                    onDeleteCloudBackup = { id -> viewModel.deleteCloudLayoutBackup(id) },
                    onTriggerAiOrganize = { viewModel.generateAiHomeOrganization() },
                    onSignOut = {
                        fullScreen = FullScreenDestination.NONE
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = { viewModel.onUserSignedOut() }
                        )
                    },
                    onBack = { fullScreen = FullScreenDestination.NONE }
                )
            }

            // Layer 7: PIN App Lock Gate Overlay
            Box(modifier = Modifier.zIndex(40f)) {
                AppLockPinOverlay(
                    pendingApp = pendingUnlockApp,
                    onVerifyAndLaunch = { pin -> viewModel.unlockAndLaunchPendingApp(pin) },
                    onDismiss = { viewModel.dismissPendingUnlock() }
                )
            }

            // Kira 6.5 Ultimate: AI Home Auto-Organizer Preview Sheet
            aiOrganizerState?.let { organizerUiState ->
                AiHomeOrganizerSheet(
                    state = organizerUiState,
                    installedApps = visibleApps,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onApply = { plan -> viewModel.applyAiHomeOrganization(plan) },
                    onRetry = { viewModel.generateAiHomeOrganization() },
                    onDismiss = { viewModel.clearAiOrganizer() }
                )
            }

            // Kira 6.5 Ultimate: Countdown Event Manager Dialog
            if (showCountdownDialog) {
                CountdownEventDialog(
                    events = countdownEvents,
                    onAddEvent = { title, epochDay -> viewModel.addCountdownEvent(title, epochDay) },
                    onDeleteEvent = { id -> viewModel.deleteCountdownEvent(id) },
                    onDismiss = { showCountdownDialog = false }
                )
            }

            // Real Android AppWidget Picker Bottom Sheet
            if (showWidgetPicker) {
                SystemWidgetPickerSheet(
                    controller = viewModel.widgetController,
                    onWidgetSelected = { selected ->
                        showWidgetPicker = false
                        val allocatedId = viewModel.widgetController.allocateWidgetId()
                        val bound = viewModel.widgetController.tryBindWidget(allocatedId, selected.provider)
                        if (bound) {
                            viewModel.addHostedWidget(allocatedId)
                        } else {
                            pendingBindWidgetId = allocatedId
                            widgetBindLauncher.launch(
                                viewModel.widgetController.createBindIntent(allocatedId, selected.provider)
                            )
                        }
                    },
                    onDismiss = { showWidgetPicker = false }
                )
            }

            // Subtle Floating Status Toast Pill
            AnimatedVisibility(
                visible = statusBanner != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp, start = 24.dp, end = 24.dp)
                    .zIndex(50f)
            ) {
                statusBanner?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.82f),
                        tonalElevation = 6.dp
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
