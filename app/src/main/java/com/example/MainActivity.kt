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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.model.AppFolder
import com.example.model.GestureAction
import com.example.model.InstalledAppInfo
import com.example.ui.KiraLauncherViewModel
import com.example.ui.components.OsAppActionMenu
import com.example.ui.components.OsGlassFolderPopup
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

private enum class FullScreenDestination {
    NONE,
    GAME_SPACE,
    STUDIO
}

class MainActivity : ComponentActivity() {

    private val viewModel: KiraLauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val userDisplayName by viewModel.userDisplayName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val layoutMode by viewModel.homeLayoutMode.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val visibleApps by viewModel.visibleApps.collectAsStateWithLifecycle()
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
    val spotlightQuery by viewModel.spotlightQuery.collectAsStateWithLifecycle()
    val spotlightResults by viewModel.spotlightResults.collectAsStateWithLifecycle()
    val drawerSearchQuery by viewModel.drawerSearchQuery.collectAsStateWithLifecycle()
    val selectedDrawerCategory by viewModel.selectedDrawerCategory.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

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
        // Keep monochrome icon palette synced with Material 3 dynamic/theme colorScheme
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

        // ---- Active Authenticated Launcher Shell (ZERO Loading Spinner on Home!) ----
        var fullScreen by remember { mutableStateOf(FullScreenDestination.NONE) }
        var activeFolderId by remember { mutableStateOf<String?>(null) }
        var contextMenuApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
        var showWidgetPicker by remember { mutableStateOf(false) }
        var pendingBindWidgetId by remember { mutableIntStateOf(-1) }
        var isDraggingGrid by remember { mutableStateOf(false) }
        var rootHeightPx by remember { mutableIntStateOf(1920) }

        val activeFolder: AppFolder? = remember(activeFolderId, folders) {
            activeFolderId?.let { id -> folders.firstOrNull { it.id == id } }
        }

        // Zero-Recomposition, Zero-Allocation GPU Sheet Fractions (ONLY read in graphicsLayer or boolean derivedStateOf!)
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
                androidx.compose.animation.core.animate(
                    initialValue = spotlightFraction,
                    targetValue = target,
                    initialVelocity = initialVelocity,
                    animationSpec = sheetSpring
                ) { value, _ ->
                    spotlightFraction = value
                }
                if (target <= 0.01f) viewModel.updateSpotlightQuery("")
            }
        }

        fun openDrawer() = animateDrawerTo(1f)
        fun closeDrawer() = animateDrawerTo(0f)
        fun openSpotlight() = animateSpotlightTo(1f)
        fun closeSpotlight() = animateSpotlightTo(0f)

        // Back handling for GPU sheets
        BackHandler(enabled = showDrawerLayer || showSpotlightLayer) {
            if (showSpotlightLayer) closeSpotlight()
            else if (showDrawerLayer) closeDrawer()
        }

        // Real Android Photo Picker (zero storage permission needed)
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

        // Real Android AppWidget Bind Activity Launcher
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { if (it.height > 0) rootHeightPx = it.height }
                // Unified Root Vertical Gesture Dispatcher (0 coroutine allocations per frame!)
                .pointerInput(fullScreen, activeFolderId, contextMenuApp, isDraggingGrid) {
                    val canHandleRootSwipe = fullScreen == FullScreenDestination.NONE &&
                        activeFolderId == null &&
                        contextMenuApp == null &&
                        !isDraggingGrid
                    if (!canHandleRootSwipe) return@pointerInput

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
                onLaunchApp = { viewModel.launchApp(it) },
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
                onDoubleTapHome = {
                    when (config.resolvedDoubleTap()) {
                        GestureAction.OPEN_DRAWER -> openDrawer()
                        GestureAction.OPEN_GAMESPACE -> fullScreen = FullScreenDestination.GAME_SPACE
                        else -> openSpotlight()
                    }
                },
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

            // Layer 2: GPU Zero-Recomposition App Drawer Overlay
            if (showDrawerLayer) {
                AppDrawerOverlay(
                    apps = visibleApps,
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
                        viewModel.launchApp(app)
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

            // Layer 3: GPU Zero-Recomposition Spotlight Overlay
            if (showSpotlightLayer) {
                SpotlightOverlay(
                    query = spotlightQuery,
                    results = spotlightResults,
                    isActive = isSpotlightFullyOpen,
                    iconShape = config.resolvedIconShape(),
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    onQueryChange = { viewModel.updateSpotlightQuery(it) },
                    onLaunchApp = { viewModel.launchApp(it) },
                    onRunCommand = { cmdId ->
                        when (cmdId) {
                            "gamespace" -> fullScreen = FullScreenDestination.GAME_SPACE
                            "customizer" -> fullScreen = FullScreenDestination.STUDIO
                            "wallpaper" -> viewModel.openSystemWallpaperPicker()
                            "toggle_dark" -> viewModel.toggleDarkModeQuick()
                            "default_home" -> viewModel.openDefaultLauncherSettings()
                        }
                    },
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
                    onLaunchApp = { viewModel.launchApp(it) },
                    onRemoveAppFromFolder = { folder, pkg -> viewModel.removeAppFromFolder(folder, pkg) },
                    onAddAppToFolder = { folder, pkg -> viewModel.addAppToFolder(folder, pkg) },
                    onRenameFolder = { folder, newName -> viewModel.renameFolder(folder, newName) },
                    onDeleteFolder = { viewModel.deleteFolder(it) },
                    onDismiss = { activeFolderId = null }
                )
            }

            // Layer 5: Floating Frosted Glass App Context Menu (Zero AlertDialogs!)
            Box(modifier = Modifier.zIndex(25f)) {
                val menuApp = contextMenuApp
                OsAppActionMenu(
                    app = menuApp,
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
                    onHideApp = { viewModel.toggleHiddenApp(it.packageName) },
                    onOpenInfo = { viewModel.openAppInfo(it.packageName) },
                    onUninstall = { viewModel.requestUninstall(it.packageName) },
                    onDismiss = { contextMenuApp = null }
                )
            }

            // Layer 6: Full-Screen Pro Game Space or OS Studio
            AnimatedVisibility(
                visible = fullScreen == FullScreenDestination.GAME_SPACE,
                enter = fadeIn() + slideInVertically { it / 10 },
                exit = fadeOut() + slideOutVertically { it / 10 },
                modifier = Modifier.zIndex(30f)
            ) {
                GameSpaceScreen(
                    games = gameApps,
                    allApps = visibleApps,
                    pinnedGamePackages = config.gamePackages,
                    globalProfile = config.resolvedGameProfile(),
                    perGameProfiles = perGameProfiles,
                    autoDndOnGame = autoDndOnGame,
                    telemetry = telemetry,
                    iconPackManager = viewModel.iconPackManager,
                    iconPackPkg = selectedIconPack,
                    monochromeIcons = monochromeIcons,
                    iconShape = config.resolvedIconShape(),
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
