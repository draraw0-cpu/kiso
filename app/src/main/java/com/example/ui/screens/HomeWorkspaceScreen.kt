package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HomeLayoutMode
import com.example.data.KiraAppWidgetController
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.ui.LauncherOverlay
import com.example.ui.components.AnimeMusicWidget
import com.example.ui.components.AppIconTile
import com.example.ui.components.BatterySystemWidget
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.FolderHomeTile
import com.example.ui.components.FolderPopupDialog
import com.example.ui.components.GameSpaceMiniWidget
import com.example.ui.components.HostedSystemWidgetCard
import com.example.ui.components.KiraDynamicIsland
import com.example.ui.components.KiraMascotOverlay
import com.example.ui.components.KiraNotesWidget
import com.example.ui.theme.shapeForIconStyle
import kotlinx.coroutines.flow.StateFlow

/**
 * Flagship, zero-clutter Home Workspace:
 * - Page 0 (Swipe Right): Kira Smart Shelf (Real Android System Widgets + Kira Widgets + Recent Apps)
 * - Page 1 (Default Hero Home): Pure, breathable 1-screen Home — Frameless Editorial Clock + Dynamic Island + Clean Grid (or 1-hand Kira Flow mode) + Unified Search/Dock!
 * - Page 2+ (Swipe Left): Extra clean app pages.
 * Swipe UP anywhere on Hero Home -> App Drawer; Swipe DOWN anywhere -> Universal Spotlight!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    config: LauncherConfig,
    layoutMode: HomeLayoutMode,
    showDynamicIsland: Boolean,
    flashlightOn: Boolean,
    visibleApps: List<InstalledAppInfo>,
    recentApps: List<InstalledAppInfo>,
    gameApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    hostedWidgetIds: List<Int>,
    appWidgetController: KiraAppWidgetController,
    telemetryFlow: StateFlow<DeviceTelemetry>,
    quickNotes: List<QuickNote>,
    minimalMode: Boolean,
    editMode: Boolean,
    onToggleEditMode: (Boolean) -> Unit,
    onToggleMinimalMode: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onRequestAddSystemWidget: () -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onOpenEdgePanel: () -> Unit,
    onExecuteSwipeUp: () -> Unit,
    onExecuteSwipeDown: () -> Unit,
    onExecuteDoubleTap: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchGame: (String) -> Unit,
    onAddToGameSpace: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUnpinHomeApp: (String) -> Unit,
    onToggleDockApp: (String) -> Unit,
    onHideInVault: (String) -> Unit,
    onCreateFolder: (String, NoteAccentTag, List<String>) -> Unit,
    onUpdateFolder: (String, String, NoteAccentTag, List<String>) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onOpenClock: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onAddNote: (String, NoteAccentTag) -> Unit,
    onToggleNote: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onMascotPositionCommitted: (Float, Float) -> Unit,
    onHideMascot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()

    val appsByPkg = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
    val dockApps = remember(config.dockPackages, appsByPkg, visibleApps) {
        val resolved = config.dockPackages.mapNotNull { appsByPkg[it] }
        if (resolved.isNotEmpty()) resolved.take(4) else visibleApps.take(4)
    }
    val pinnedApps = remember(config.pinnedHomePackages, appsByPkg, visibleApps, dockApps) {
        val dockSet = dockApps.map { it.packageName }.toSet()
        val resolved = config.pinnedHomePackages.mapNotNull { appsByPkg[it] }
        if (resolved.isNotEmpty()) resolved else visibleApps.filterNot { it.packageName in dockSet }.take(12)
    }

    val heroCapacity = (config.gridColumns * 2).coerceAtMost(10)
    val heroApps = remember(pinnedApps, heroCapacity) { pinnedApps.take(heroCapacity) }
    val extraPages = remember(pinnedApps, heroCapacity, config.gridColumns, config.gridRows) {
        val rest = pinnedApps.drop(heroCapacity)
        val perPage = (config.gridColumns * (config.gridRows - 1).coerceAtLeast(3)).coerceAtLeast(12)
        if (rest.isEmpty()) emptyList() else rest.chunked(perPage)
    }

    // Page 0 = Kira Smart Shelf | Page 1 = Main Hero Home | Page 2+ = Extra App Pages
    val totalPages = 2 + extraPages.size
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })

    var selectedAppForMenu by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var activeFolderPopup by remember { mutableStateOf<AppFolder?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolder?>(null) }

    val editScale by animateFloatAsState(
        targetValue = if (editMode) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_edit_scale"
    )

    val iconDp = (54f * config.iconScale.toFloat().coerceIn(0.8f, 1.25f)).dp
    val glassAlpha = config.glassBlurAlpha.toFloat().coerceIn(0.35f, 0.94f)
    val iconShape = config.resolvedIconShape()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer {
                    scaleX = editScale
                    scaleY = editScale
                }
        ) {
            // Optional Sleek Dynamic Island Pill (centered, unobtrusive, replaces cluttered top toolbar!)
            if (!minimalMode && showDynamicIsland) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    KiraDynamicIsland(
                        telemetry = telemetry,
                        flashlightOn = flashlightOn,
                        layoutMode = layoutMode,
                        onToggleFlashlight = onToggleFlashlight,
                        onToggleLayoutMode = onToggleLayoutMode,
                        onOpenGameSpace = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                        onOpenEdgePanel = onOpenEdgePanel,
                        onMediaPrev = onMediaPrev,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext
                    )
                }
            } else if (minimalMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC12141E),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleMinimalMode)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "Hiện lại", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hiện lại", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }

            // Main Horizontal Pager: [0: Kira Shelf] <-> [1: Hero Home] <-> [2+: Extra Pages]
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when {
                    minimalMode -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 48.dp)
                        ) {
                            FramelessEditorialClock(
                                telemetry = telemetry,
                                onClockClick = onOpenClock
                            )
                        }
                    }

                    // PAGE 0 (Swipe Right): KIRA SMART SHELF (Real Android Widgets + Kira Widgets)
                    page == 0 -> {
                        KiraSmartShelfPage(
                            config = config,
                            telemetry = telemetry,
                            gameApps = gameApps,
                            recentApps = recentApps,
                            quickNotes = quickNotes,
                            hostedWidgetIds = hostedWidgetIds,
                            appWidgetController = appWidgetController,
                            glassAlpha = glassAlpha,
                            editMode = editMode,
                            onAddSystemWidget = onRequestAddSystemWidget,
                            onRemoveSystemWidget = onRemoveSystemWidget,
                            onOpenGameSpace = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                            onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
                            onOpenCustomizer = { onOpenOverlay(LauncherOverlay.CUSTOMIZER) },
                            onOpenVault = { onOpenOverlay(LauncherOverlay.VAULT) },
                            onLaunchGame = onLaunchGame,
                            onLaunchApp = onLaunchApp,
                            onMediaPrev = onMediaPrev,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onAddNote = onAddNote,
                            onToggleNote = onToggleNote,
                            onDeleteNote = onDeleteNote
                        )
                    }

                    // PAGE 1 (DEFAULT HERO HOME): PURE, ZERO-SCROLL, BREATHABLE FLAGSHIP HOME!
                    page == 1 -> {
                        if (layoutMode == HomeLayoutMode.KIRA_FLOW) {
                            KiraFlowOneHandPage(
                                telemetry = telemetry,
                                favoriteApps = pinnedApps.take(8),
                                allVisibleApps = visibleApps,
                                folders = folders,
                                appsByPkg = appsByPkg,
                                iconShape = iconShape,
                                onClockClick = onOpenClock,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = { selectedAppForMenu = it },
                                onOpenFolder = { activeFolderPopup = it },
                                onOpenSpotlight = { onOpenOverlay(LauncherOverlay.SPOTLIGHT) },
                                onToggleEditMode = { onToggleEditMode(!editMode) },
                                onDoubleTap = onExecuteDoubleTap
                            )
                        } else {
                            HeroAirGridPage(
                                telemetry = telemetry,
                                config = config,
                                heroApps = heroApps,
                                folders = folders,
                                appsByPkg = appsByPkg,
                                iconShape = iconShape,
                                iconDp = iconDp,
                                onClockClick = onOpenClock,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = { selectedAppForMenu = it },
                                onOpenFolder = { activeFolderPopup = it },
                                onSwipeUp = onExecuteSwipeUp,
                                onSwipeDown = onExecuteSwipeDown,
                                onDoubleTap = onExecuteDoubleTap,
                                onLongPressEmpty = { onToggleEditMode(!editMode) }
                            )
                        }
                    }

                    // PAGE 2+ (Swipe Left): Extra Clean App Grid Pages
                    else -> {
                        val pageApps = extraPages.getOrNull(page - 2).orEmpty()
                        var verticalDrag by remember { mutableFloatStateOf(0f) }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(config.swipeUpAction, config.swipeDownAction) {
                                    detectVerticalDragGestures(
                                        onDragStart = { verticalDrag = 0f },
                                        onDragEnd = {
                                            when {
                                                verticalDrag < -75f -> onExecuteSwipeUp()
                                                verticalDrag > 75f -> onExecuteSwipeDown()
                                            }
                                            verticalDrag = 0f
                                        }
                                    ) { _, drag -> verticalDrag += drag }
                                }
                                .pointerInput(editMode) {
                                    detectTapGestures(
                                        onDoubleTap = { onExecuteDoubleTap() },
                                        onLongPress = { onToggleEditMode(!editMode) }
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            pageApps.chunked(config.gridColumns).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    rowApps.forEach { app ->
                                        AppIconTile(
                                            app = app,
                                            iconShape = iconShape,
                                            iconSize = iconDp,
                                            showLabel = config.showLabels,
                                            onClick = { onLaunchApp(app.packageName) },
                                            onLongClick = { selectedAppForMenu = app },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(config.gridColumns - rowApps.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Minimal Page Dots + Unified Bottom Search/Dock (only shown on Classic Grid & Extra pages, hidden in minimalMode)
            if (!minimalMode && (layoutMode == HomeLayoutMode.CLASSIC_GRID || pagerState.currentPage != 1)) {
                // Clean subtle page indicator (left dot = Shelf icon, middle = Hero, right = extra)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalPages) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White
                                    else Color.White.copy(alpha = 0.42f)
                                )
                        )
                    }
                }

                // Single Sleek Search Pill (no duplicate top bar!)
                if (pagerState.currentPage >= 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha * 0.92f).coerceIn(0.45f, 0.90f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(46.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenOverlay(LauncherOverlay.SPOTLIGHT) }
                            .testTag("home_unified_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 16.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Tìm kiếm Spotlight",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Tìm kiếm Spotlight, tính toán…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("home_gamespace_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = "Không gian Trò chơi",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenOverlay(LauncherOverlay.PRESETS) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("home_presets_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Preset Studio",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Clean Floating Dock (Swipe up on Dock -> Drawer)
                var dockDrag by remember { mutableFloatStateOf(0f) }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha * 0.90f).coerceIn(0.42f, 0.88f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .pointerInput(config.swipeUpAction) {
                            detectVerticalDragGestures(
                                onDragStart = { dockDrag = 0f },
                                onDragEnd = {
                                    if (dockDrag < -50f) onExecuteSwipeUp()
                                    dockDrag = 0f
                                }
                            ) { _, drag -> dockDrag += drag }
                        }
                        .testTag("floating_dock")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            AppIconTile(
                                app = app,
                                iconShape = iconShape,
                                iconSize = 48.dp,
                                showLabel = false,
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { selectedAppForMenu = app }
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { onOpenOverlay(LauncherOverlay.DRAWER) }
                                .testTag("dock_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Mở ngăn kéo ứng dụng",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Optional Interactive Kira-chan Mascot (only if user explicitly turned it on!)
        if (config.mascotEnabled && !minimalMode && !editMode && pagerState.currentPage == 1) {
            KiraMascotOverlay(
                posX = config.mascotPosX.toFloat(),
                posY = config.mascotPosY.toFloat(),
                moodStyle = config.resolvedMascotMood(),
                telemetry = telemetry,
                onPositionCommitted = onMascotPositionCommitted,
                onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
                onOpenGameSpace = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                onHideMascot = onHideMascot
            )
        }

        // Sleek Home Edit Mode Action Bar (Long-press anywhere on Home to customize!)
        AnimatedVisibility(
            visible = editMode,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                tonalElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_edit_toolbar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EditBarAction(Icons.Rounded.Widgets, "Widget") {
                        onToggleEditMode(false)
                        onRequestAddSystemWidget()
                    }
                    EditBarAction(Icons.Rounded.CreateNewFolder, "Thư mục") {
                        onToggleEditMode(false)
                        showCreateFolderDialog = true
                    }
                    EditBarAction(
                        if (layoutMode == HomeLayoutMode.CLASSIC_GRID) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        if (layoutMode == HomeLayoutMode.CLASSIC_GRID) "Flow" else "Lưới"
                    ) {
                        onToggleLayoutMode()
                        onToggleEditMode(false)
                    }
                    EditBarAction(Icons.Rounded.Palette, "Preset") { onOpenOverlay(LauncherOverlay.PRESETS) }
                    EditBarAction(Icons.Rounded.Tune, "Cài đặt") { onOpenOverlay(LauncherOverlay.CUSTOMIZER) }
                    EditBarAction(Icons.Rounded.Check, "Xong") { onToggleEditMode(false) }
                }
            }
        }
    }

    // Folder Popup Dialog
    activeFolderPopup?.let { folder ->
        val liveFolder = folders.firstOrNull { it.id == folder.id } ?: folder
        FolderPopupDialog(
            folder = liveFolder,
            appsByPkg = appsByPkg,
            iconShape = iconShape,
            onLaunchApp = onLaunchApp,
            onEditFolder = {
                activeFolderPopup = null
                editingFolder = liveFolder
            },
            onDeleteFolder = {
                onDeleteFolder(liveFolder.id)
                activeFolderPopup = null
            },
            onDismiss = { activeFolderPopup = null }
        )
    }

    // Create / Edit Folder Dialog
    if (showCreateFolderDialog || editingFolder != null) {
        val target = editingFolder
        FolderEditorDialog(
            initialFolder = target,
            allVisibleApps = visibleApps,
            onSave = { name, accent, pkgs ->
                if (target == null) onCreateFolder(name, accent, pkgs)
                else onUpdateFolder(target.id, name, accent, pkgs)
            },
            onDismiss = {
                showCreateFolderDialog = false
                editingFolder = null
            }
        )
    }

    // Long-press App Context Action Dialog
    selectedAppForMenu?.let { app ->
        val isInDock = app.packageName in config.dockPackages
        AlertDialog(
            onDismissRequest = { selectedAppForMenu = null },
            title = { Text(app.label, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppMenuRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (isInDock) "Gỡ khỏi thanh Dock" else "Thêm vào thanh Dock nổi"
                    ) {
                        onToggleDockApp(app.packageName)
                        selectedAppForMenu = null
                    }
                    AppMenuRow(
                        icon = Icons.Rounded.SportsEsports,
                        label = "Thêm vào Không gian Trò chơi"
                    ) {
                        onAddToGameSpace(app.packageName)
                        selectedAppForMenu = null
                    }
                    AppMenuRow(
                        icon = Icons.Rounded.RemoveCircleOutline,
                        label = "Gỡ ghim khỏi màn hình chính"
                    ) {
                        onUnpinHomeApp(app.packageName)
                        selectedAppForMenu = null
                    }
                    AppMenuRow(
                        icon = Icons.Rounded.Lock,
                        label = "Ẩn vào Két riêng tư"
                    ) {
                        onHideInVault(app.packageName)
                        selectedAppForMenu = null
                    }
                    AppMenuRow(
                        icon = Icons.Rounded.Info,
                        label = "Thông tin ứng dụng"
                    ) {
                        onOpenAppInfo(app.packageName)
                        selectedAppForMenu = null
                    }
                    AppMenuRow(
                        icon = Icons.Rounded.DeleteForever,
                        label = "Gỡ cài đặt ứng dụng",
                        tint = MaterialTheme.colorScheme.error
                    ) {
                        onUninstallApp(app.packageName)
                        selectedAppForMenu = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForMenu = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun FramelessEditorialClock(
    telemetry: DeviceTelemetry,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textShadow = remember {
        Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 3f), blurRadius = 10f)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClockClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("frameless_clock_header")
    ) {
        Text(
            text = telemetry.timeText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 62.sp,
                lineHeight = 66.sp,
                fontWeight = FontWeight.Bold,
                shadow = textShadow
            ),
            color = Color.White
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${telemetry.dateText}  •  ${telemetry.jpDayLabel}",
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                shadow = textShadow
            ),
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

/**
 * Pure, breathable 1-screen Hero Page (ZERO vertical scrolling -> Swipe Up/Down gestures work everywhere instantly!)
 */
@Composable
private fun HeroAirGridPage(
    telemetry: DeviceTelemetry,
    config: LauncherConfig,
    heroApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    appsByPkg: Map<String, InstalledAppInfo>,
    iconShape: IconShapeStyle,
    iconDp: androidx.compose.ui.unit.Dp,
    onClockClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPressEmpty: () -> Unit
) {
    var verticalDrag by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(config.swipeUpAction, config.swipeDownAction) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDrag = 0f },
                    onDragEnd = {
                        when {
                            verticalDrag < -70f -> onSwipeUp()
                            verticalDrag > 70f -> onSwipeDown()
                        }
                        verticalDrag = 0f
                    }
                ) { _, drag -> verticalDrag += drag }
            }
            .pointerInput(config.doubleTapAction) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onLongPressEmpty() }
                )
            }
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Frameless Clock (generous whitespace, zero heavy box)
        Box(modifier = Modifier.padding(top = 18.dp)) {
            FramelessEditorialClock(
                telemetry = telemetry,
                onClockClick = onClockClick
            )
        }

        // Open Wallpaper Breathing Space
        Spacer(modifier = Modifier.weight(1f))

        // Bottom-Anchored Thumb-Reachable Folders + Crisp App Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            if (folders.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(folders, key = { it.id }) { folder ->
                        FolderHomeTile(
                            folder = folder,
                            appsByPkg = appsByPkg,
                            onClick = { onOpenFolder(folder) }
                        )
                    }
                }
            }

            heroApps.chunked(config.gridColumns).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowApps.forEach { app ->
                        AppIconTile(
                            app = app,
                            iconShape = iconShape,
                            iconSize = iconDp,
                            showLabel = config.showLabels,
                            onClick = { onLaunchApp(app.packageName) },
                            onLongClick = { onLongPressApp(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(config.gridColumns - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Niagara-inspired One-Handed Ergonomic Mode ("Kira Flow"):
 * Favorites list on the left + smooth drag-to-filter A-Z thumb scroller on the right edge!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KiraFlowOneHandPage(
    telemetry: DeviceTelemetry,
    favoriteApps: List<InstalledAppInfo>,
    allVisibleApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    appsByPkg: Map<String, InstalledAppInfo>,
    iconShape: IconShapeStyle,
    onClockClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onOpenSpotlight: () -> Unit,
    onToggleEditMode: () -> Unit,
    onDoubleTap: () -> Unit
) {
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    val alphabet = remember(allVisibleApps) {
        allVisibleApps.map { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.distinct().sorted()
    }
    val displayedApps = remember(activeLetter, favoriteApps, allVisibleApps) {
        if (activeLetter == null) favoriteApps
        else allVisibleApps.filter { (it.label.firstOrNull()?.uppercaseChar() ?: '#') == activeLetter }
    }
    val shape = remember(iconShape) { shapeForIconStyle(iconShape) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onToggleEditMode() }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                FramelessEditorialClock(
                    telemetry = telemetry,
                    onClockClick = onClockClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (activeLetter != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = activeLetter.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(onClick = { activeLetter = null }) {
                            Text("Về Yêu thích", color = Color.White)
                        }
                    }
                } else if (folders.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        items(folders, key = { it.id }) { folder ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xAA141624),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenFolder(folder) }
                            ) {
                                Text(
                                    text = "${folder.name} (${folder.packages.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(displayedApps, key = { it.packageName }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0x550D101B))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(app.label.take(1).uppercase(), fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    item("flow_spotlight_pill") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x99121524),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSpotlight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tìm kiếm tất cả ứng dụng…", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Right-edge 1-Hand A-Z Wave Rail
            if (alphabet.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x660E101A))
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "★",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeLetter == null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { activeLetter = null }
                            .padding(2.dp)
                    )
                    alphabet.take(22).forEach { letter ->
                        val isSelected = activeLetter == letter
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.80f),
                            modifier = Modifier
                                .clickable { activeLetter = if (isSelected) null else letter }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Page 0 (Swipe Right from Home): Kira Smart Shelf
 * Houses REAL Android System Widgets + Kira Game Space / Notes / Battery / Music widgets so Page 1 stays spotless!
 */
@Composable
private fun KiraSmartShelfPage(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    gameApps: List<InstalledAppInfo>,
    recentApps: List<InstalledAppInfo>,
    quickNotes: List<QuickNote>,
    hostedWidgetIds: List<Int>,
    appWidgetController: KiraAppWidgetController,
    glassAlpha: Float,
    editMode: Boolean,
    onAddSystemWidget: () -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenVault: () -> Unit,
    onLaunchGame: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onAddNote: (String, NoteAccentTag) -> Unit,
    onToggleNote: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("kira_smart_shelf"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("shelf_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Kệ Tiện Ích Kira",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Widget Android thật • Game Space • Ghi chú",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
                FilledTonalButton(
                    onClick = onAddSystemWidget,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("shelf_add_system_widget_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Widget", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // REAL Android System AppWidgets pinned by user
        items(hostedWidgetIds, key = { "sys_widget_$it" }) { widgetId ->
            HostedSystemWidgetCard(
                widgetId = widgetId,
                controller = appWidgetController,
                glassAlpha = glassAlpha,
                showRemoveAction = editMode,
                onRemove = { onRemoveSystemWidget(widgetId) }
            )
        }

        if ("GAMESPACE" in config.enabledWidgets) {
            item("shelf_gamespace") {
                GameSpaceMiniWidget(
                    games = gameApps,
                    profile = config.resolvedGameProfile(),
                    telemetry = telemetry,
                    glassAlpha = glassAlpha,
                    onOpenGameSpace = onOpenGameSpace,
                    onLaunchGame = onLaunchGame
                )
            }
        }

        if ("NOTES" in config.enabledWidgets) {
            item("shelf_notes") {
                KiraNotesWidget(
                    notes = quickNotes,
                    glassAlpha = glassAlpha,
                    onAddNote = onAddNote,
                    onToggleNote = onToggleNote,
                    onDeleteNote = onDeleteNote
                )
            }
        }

        if ("BATTERY" in config.enabledWidgets) {
            item("shelf_battery") {
                BatterySystemWidget(
                    telemetry = telemetry,
                    glassAlpha = glassAlpha,
                    onOpenPresets = onOpenPresets,
                    onOpenCustomizer = onOpenCustomizer,
                    onOpenVault = onOpenVault
                )
            }
        }

        if ("MUSIC" in config.enabledWidgets) {
            item("shelf_music") {
                AnimeMusicWidget(
                    glassAlpha = glassAlpha,
                    onPrevious = onMediaPrev,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext
                )
            }
        }

        if (recentApps.isNotEmpty()) {
            item("shelf_recents") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), MaterialTheme.shapes.large)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Mở gần đây",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentApps, key = { "shelf_recent_${it.packageName}" }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = config.resolvedIconShape(),
                                    iconSize = 46.dp,
                                    showLabel = true,
                                    onLightWallpaperLabelShadow = false,
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = {},
                                    modifier = Modifier.width(66.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AppMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
