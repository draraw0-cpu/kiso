package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
import com.example.model.GestureAction
import com.example.model.InstalledAppInfo
import com.example.ui.KiraLauncherViewModel
import com.example.ui.components.AppLockPinOverlay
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

    var notificationAccessEnabled by remember { mutableStateOf(viewModel.isNotificationAccessEnabled()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationAccessEnabled = viewModel.isNotificationAccessEnabled()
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
        darkModeOption = config.resolvedDarkMode(),
        useDynamicColor = config.useDynamicColor
    ) {
        val monoTint = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()
        val monoBg = MaterialTheme.colorScheme.primaryContainer.toArgb()
        LaunchedEffect(monoTint, monoBg) {
            viewModel.updateMonochromePalette(monoTint, monoBg)
        }

        if (!isSignedIn) {
            AuthScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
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
        var showWidgetPicker by remember { mutableStateOf(false) }
        var showPageManager by remember { mutableStateOf(false) }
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

        // Zero-Recomposition, Zero-Allocation GPU Sheet Fractions
        var drawerFraction by remember { mutableStateOf(0f) }
        var spotlightFraction by remember { mutableStateOf(0f) }
        var sheetAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        val showDrawerLayer by remember { derivedStateOf { drawerFraction > 0.002f } }
        val showSpotlightLayer by remember { derivedStateOf { spotlightFraction > 0.002f } }
        val isSpotlightFullyOpen by remember { derivedStateOf { spotlightFraction > 0.85f } }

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
            when (cmdId) {
                "gamespace" -> fullScreen = FullScreenDestination.GAME_SPACE
                "studio", "customizer" -> fullScreen = FullScreenDestination.STUDIO
                "wallpaper" -> viewModel.openSystemWallpaperPicker()
                "toggle_dark" -> viewModel.toggleDarkModeQuick()
                "flow_mode" -> {
                    viewModel.setHomeLayoutMode(HomeLayoutMode.KIRA_FLOW)
                    viewModel.showBanner("Đã chuyển sang chế độ 1 tay Kira Flow")
                }
                "grid_mode" -> {
                    viewModel.setHomeLayoutMode(HomeLayoutMode.CLASSIC_GRID)
                    viewModel.showBanner("Đã chuyển sang Lưới chuẩn")
                }
                "page_manager" -> showPageManager = true
                "default_home" -> viewModel.openDefaultLauncherSettings()
            }
        }

        BackHandler(enabled = showDrawerLayer || showSpotlightLayer) {
            if (showSpotlightLayer) closeSpotlight()
            else if (showDrawerLayer) closeDrawer()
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
            // Layer 0: Real System / Custom / Curated Wallpaper
            WallpaperBackdrop(
                wallpaperId = config.wallpaperId,
                customWallpaperUri = config.customWallpaperUri
            )

            // Layer 1: Flagship OS Home Workspace (Pure GPU depth scale when Drawer/Spotlight opens)
            HomeWorkspaceScreen(
                config = config,
                layoutMode = layoutMode,
                visibleApps = visibleApps,
                folders = folders,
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
                glassOpacity = glassOpacity,
                extraHomePages = extraHomePages,
                requestedPageIndex = requestedHomePage,
                onRequestedPageHandled = { requestedHomePage = null },
                onCurrentPageChanged = { currentHomePage = it },
                onMediaPrev = { viewModel.skipMediaPrevious() },
                onMediaPlayPause = { viewModel.toggleMediaPlayPause() },
                onMediaNext = { viewModel.skipMediaNext() },
                onLaunchApp = { viewModel.requestLaunchApp(it) },
                onOpenAppMenu = { contextMenuApp = it },
                onOpenFolder = { activeFolderId = it.id },
                onReorderHomeApps = { viewModel.reorderHomePackages(it) },
                onMergeIntoFolder = { src, dst -> viewModel.mergeAppsIntoFolder(src, dst) },
                onAddAppToFolder = { folder, pkg -> viewModel.addAppToFolder(folder, pkg) },
                onUnpinHomeApp = { viewModel.unpinFromHome(it) },
                onAppInfo = { viewModel.openAppInfo(it) },
                onUninstallApp = { viewModel.requestUninstall(it) },
                onOpenSpotlight = { openSpotlight() },
                onOpenDrawer = { openDrawer() },
                onOpenGameSpace = { fullScreen = FullScreenDestination.GAME_SPACE },
                onOpenStudio = { fullScreen = FullScreenDestination.STUDIO },
                onOpenPageManager = { showPageManager = true },
                onDoubleTapHome = { executeGestureAction(config.resolvedDoubleTap()) },
                onAddSystemWidget = { showWidgetPicker = true },
                onCycleWidgetSize = { viewModel.cycleHostedWidgetSize(it) },
                onRemoveSystemWidget = { viewModel.removeHostedWidget(it) },
                onAddQuickNote = { txt, tag -> viewModel.addQuickNote(txt, tag) },
                onToggleQuickNote = { viewModel.toggleQuickNote(it) },
                onDeleteQuickNote = { viewModel.deleteQuickNote(it) },
                onOpenSystemWallpaper = { viewModel.openSystemWallpaperPicker() },
                onDraggingChanged = { isDraggingGrid = it },
                modifier = Modifier.graphicsLayer {
                    val p = maxOf(drawerFraction, spotlightFraction)
                    val s = 1f - p * 0.06f
                    scaleX = s
                    scaleY = s
                    alpha = 1f - p * 0.35f
                }
            )

            // Layer 1.5: Optional Quick Edge Handle & Liquid Glass Recent Rail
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

            // Layer 2: GPU Zero-Recomposition App Drawer Overlay (with Smart Contextual Suggestions)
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
                    onDismiss = { closeDrawer() },
                    modifier = Modifier
                        .zIndex(10f)
                        .graphicsLayer {
                            val p = drawerFraction
                            translationY = (1f - p) * size.height
                            alpha = (p * 1.4f).coerceIn(0f, 1f)
                        }
                )
            }

            // Layer 3: GPU Zero-Recomposition Spotlight + Kira Intelligence AI Overlay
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
                    onDismiss = { closeSpotlight() },
                    modifier = Modifier
                        .zIndex(12f)
                        .graphicsLayer {
                            val p = spotlightFraction
                            translationY = -(1f - p) * 140f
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

            // Layer 5: Floating Liquid Glass App Context Menu (Live Notification Preview + Per-App Customizer)
            Box(modifier = Modifier.zIndex(25f)) {
                val menuApp = contextMenuApp
                val menuCustom = menuApp?.let { appCustomizations[it.packageName] } ?: AppCustomization()
                val menuPreview = menuApp?.let { notificationPreviews[it.packageName] }
                OsAppActionMenu(
                    app = menuApp,
                    customization = menuCustom,
                    notificationPreview = menuPreview,
                    isPinnedHome = menuApp?.packageName in config.pinnedHomePackages,
                    isInDock = menuApp?.packageName in config.dockPackages,
                    isPinnedGame = menuApp?.packageName in config.gamePackages,
                    folders = folders,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochrome = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
                    onTogglePinHome = { app ->
                        if (app.packageName in config.pinnedHomePackages) viewModel.unpinFromHome(app.packageName)
                        else viewModel.pinToHome(app.packageName)
                    },
                    onToggleDock = { viewModel.toggleDockApp(it.packageName) },
                    onAddToFolder = { folder, app -> viewModel.addAppToFolder(folder, app.packageName) },
                    onToggleGame = { viewModel.togglePinnedGame(it.packageName) },
                    onSaveCustomization = { pkg, customLabel, hideLabel, lockedWithPin ->
                        viewModel.saveAppCustomization(pkg, customLabel, hideLabel, lockedWithPin)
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
                    showQuickEdgeHandle = showQuickEdgeHandle,
                    twoFingerUpAction = twoFingerUpAction,
                    iconPackManager = viewModel.iconPackManager,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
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
                    onSetShowQuickEdgeHandle = { viewModel.setShowQuickEdgeHandle(it) },
                    onSetTwoFingerUpAction = { viewModel.setTwoFingerUpAction(it) },
                    onOpenPageManager = { showPageManager = true },
                    onUseSystemWallpaper = {
                        viewModel.setWallpaperId("system")
                        viewModel.showBanner("Đã bật Hình nền gốc hệ thống")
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
