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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HomeLayoutMode
import com.example.data.HostedWidgetSpec
import com.example.data.KiraAppWidgetController
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.ui.LauncherOverlay
import com.example.ui.components.AppIconTile
import com.example.ui.components.DraggableHomeAppGrid
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.FolderHomeTile
import com.example.ui.components.FolderPopupDialog
import com.example.ui.components.HomeDragController
import com.example.ui.components.HomeDragFloatingOverlay
import com.example.ui.components.KiraDynamicIsland
import com.example.ui.components.KiraMascotOverlay
import com.example.ui.components.TopDropAction
import kotlinx.coroutines.flow.StateFlow

/**
 * Kira Launcher 3.0 Spatial 3-Zone Home Workspace:
 * - Page 0 (Swipe Right): Kira Smart Shelf (Resizable Real Android Widgets + Game Space + Notes)
 * - Page 1 (Default Hero Home): Breathable Flagship Home with true Direct Drag-and-Drop Grid,
 *   live Folder Merge, Top Drop-Zone Bar, or 1-Hand Kira Flow mode
 * - Page 2+ (Swipe Left): Extra clean app pages
 * - Continuous finger-tracking vertical drag drives GPU App Drawer (up) & Spotlight (down) at 120Hz!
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
    hostedWidgets: List<HostedWidgetSpec>,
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
    onCycleSystemWidgetSize: (Int) -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onOpenEdgePanel: () -> Unit,
    onVerticalDragStart: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onExecuteDoubleTap: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLaunchGame: (String) -> Unit,
    onAddToGameSpace: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUnpinHomeApp: (String) -> Unit,
    onToggleDockApp: (String) -> Unit,
    onHideInVault: (String) -> Unit,
    onReorderHeroApps: (List<String>) -> Unit,
    onMergeAppsIntoFolder: (sourcePkg: String, targetPkg: String) -> Unit,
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

    val heroCapacity = (config.gridColumns * 3).coerceAtMost(15)
    val heroApps = remember(pinnedApps, heroCapacity) { pinnedApps.take(heroCapacity) }
    val extraPages = remember(pinnedApps, heroCapacity, config.gridColumns, config.gridRows) {
        val rest = pinnedApps.drop(heroCapacity)
        val perPage = (config.gridColumns * (config.gridRows - 1).coerceAtLeast(3)).coerceAtLeast(12)
        if (rest.isEmpty()) emptyList() else rest.chunked(perPage)
    }

    val totalPages = 2 + extraPages.size
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    val dragController = remember { HomeDragController() }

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
            // Sleek Dynamic Island Pill (hidden while dragging an icon so top Drop-Zone Bar is clear!)
            if (!minimalMode && showDynamicIsland && !dragController.isDragging) {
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

            // Main Horizontal Pager: [0: Smart Shelf] <-> [1: Hero Home] <-> [2+: Extra Pages]
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !dragController.isDragging,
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

                    page == 0 -> {
                        KiraSmartShelfPage(
                            config = config,
                            telemetry = telemetry,
                            gameApps = gameApps,
                            recentApps = recentApps,
                            quickNotes = quickNotes,
                            hostedWidgets = hostedWidgets,
                            appWidgetController = appWidgetController,
                            glassAlpha = glassAlpha,
                            editMode = editMode,
                            onAddSystemWidget = onRequestAddSystemWidget,
                            onCycleWidgetSize = onCycleSystemWidgetSize,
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

                    page == 1 -> {
                        if (layoutMode == HomeLayoutMode.KIRA_FLOW) {
                            KiraFlowOneHandPage(
                                telemetry = telemetry,
                                favoriteApps = pinnedApps.take(8),
                                allVisibleApps = visibleApps,
                                folders = folders,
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
                                dragController = dragController,
                                onClockClick = onOpenClock,
                                onLaunchApp = onLaunchApp,
                                onQuickMenuApp = { selectedAppForMenu = it },
                                onReorderCommitted = onReorderHeroApps,
                                onMergeIntoFolder = onMergeAppsIntoFolder,
                                onDropAction = { action, app ->
                                    when (action) {
                                        TopDropAction.UNPIN -> onUnpinHomeApp(app.packageName)
                                        TopDropAction.APP_INFO -> onOpenAppInfo(app.packageName)
                                        TopDropAction.UNINSTALL -> onUninstallApp(app.packageName)
                                    }
                                },
                                onOpenFolder = { activeFolderPopup = it },
                                onVerticalDragStart = onVerticalDragStart,
                                onVerticalDragDelta = onVerticalDragDelta,
                                onVerticalDragEnd = onVerticalDragEnd,
                                onDoubleTap = onExecuteDoubleTap,
                                onLongPressEmpty = { onToggleEditMode(!editMode) }
                            )
                        }
                    }

                    else -> {
                        val pageApps = extraPages.getOrNull(page - 2).orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { onVerticalDragStart() },
                                        onDragEnd = { onVerticalDragEnd() },
                                        onDragCancel = { onVerticalDragEnd() }
                                    ) { _, drag -> onVerticalDragDelta(drag) }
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

            // Clean Page Dots + Unified Search Pill + Translucent Glass Dock
            if (!minimalMode && (layoutMode == HomeLayoutMode.CLASSIC_GRID || pagerState.currentPage != 1)) {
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

                if (pagerState.currentPage >= 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha * 0.90f).coerceIn(0.45f, 0.88f)),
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

                // Floating Glass Dock (Swipe UP continuously tracks App Drawer!)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha * 0.88f).coerceIn(0.42f, 0.86f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { onVerticalDragStart() },
                                onDragEnd = { onVerticalDragEnd() },
                                onDragCancel = { onVerticalDragEnd() }
                            ) { _, drag -> onVerticalDragDelta(drag) }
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

        // Optional Anime Companion Mascot (off by default, respects user toggle)
        if (config.mascotEnabled && !minimalMode && !editMode && !dragController.isDragging && pagerState.currentPage == 1) {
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

        // Full-Screen Floating Drag Overlay + Top Drop-Action Bar
        HomeDragFloatingOverlay(
            dragController = dragController,
            iconShape = iconShape,
            iconSize = iconDp
        )

        // Sleek Home Edit Mode Action Bar
        AnimatedVisibility(
            visible = editMode && !dragController.isDragging,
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

    // Quick Context Menu (triggered when long-pressing without dragging or from Dock/Flow)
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
fun FramelessEditorialClock(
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

@Composable
private fun HeroAirGridPage(
    telemetry: DeviceTelemetry,
    config: LauncherConfig,
    heroApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    appsByPkg: Map<String, InstalledAppInfo>,
    iconShape: IconShapeStyle,
    iconDp: Dp,
    dragController: HomeDragController,
    onClockClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onQuickMenuApp: (InstalledAppInfo) -> Unit,
    onReorderCommitted: (List<String>) -> Unit,
    onMergeIntoFolder: (sourcePkg: String, targetPkg: String) -> Unit,
    onDropAction: (TopDropAction, InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onVerticalDragStart: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPressEmpty: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { onVerticalDragStart() },
                    onDragEnd = { onVerticalDragEnd() },
                    onDragCancel = { onVerticalDragEnd() }
                ) { _, drag -> onVerticalDragDelta(drag) }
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
        Box(modifier = Modifier.padding(top = 18.dp)) {
            FramelessEditorialClock(
                telemetry = telemetry,
                onClockClick = onClockClick
            )
        }

        Spacer(modifier = Modifier.weight(1f))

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

            DraggableHomeAppGrid(
                apps = heroApps,
                columns = config.gridColumns,
                iconShape = iconShape,
                iconSize = iconDp,
                showLabels = config.showLabels,
                dragController = dragController,
                onLaunchApp = onLaunchApp,
                onQuickMenuApp = onQuickMenuApp,
                onReorderCommitted = onReorderCommitted,
                onMergeIntoFolder = onMergeIntoFolder,
                onDropAction = onDropAction
            )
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
