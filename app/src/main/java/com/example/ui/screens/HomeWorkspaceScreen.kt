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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.ui.LauncherOverlay
import com.example.ui.components.AnimeClockWidget
import com.example.ui.components.AnimeMusicWidget
import com.example.ui.components.AppIconTile
import com.example.ui.components.BatterySystemWidget
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.FolderHomeTile
import com.example.ui.components.FolderPopupDialog
import com.example.ui.components.GameSpaceMiniWidget
import com.example.ui.components.KiraMascotOverlay
import com.example.ui.components.KiraNotesWidget
import com.example.ui.components.SpotlightBarWidget
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    config: LauncherConfig,
    visibleApps: List<InstalledAppInfo>,
    gameApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    telemetryFlow: StateFlow<DeviceTelemetry>,
    quickNotes: List<QuickNote>,
    minimalMode: Boolean,
    editMode: Boolean,
    onToggleEditMode: (Boolean) -> Unit,
    onToggleMinimalMode: () -> Unit,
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
        if (resolved.isNotEmpty()) resolved.take(5) else visibleApps.take(4)
    }
    val pinnedApps = remember(config.pinnedHomePackages, appsByPkg, visibleApps, dockApps) {
        val dockSet = dockApps.map { it.packageName }.toSet()
        val resolved = config.pinnedHomePackages.mapNotNull { appsByPkg[it] }
        if (resolved.isNotEmpty()) resolved else visibleApps.filterNot { it.packageName in dockSet }.take(12)
    }

    val perPage = (config.gridColumns * (config.gridRows - 1).coerceAtLeast(3)).coerceAtLeast(8)
    val extraPages = remember(pinnedApps, perPage) {
        val rest = pinnedApps.drop(config.gridColumns * 2)
        if (rest.isEmpty()) emptyList() else rest.chunked(perPage)
    }
    val pageCount = 1 + extraPages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    var selectedAppForMenu by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var activeFolderPopup by remember { mutableStateOf<AppFolder?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<AppFolder?>(null) }

    val editScale by animateFloatAsState(
        targetValue = if (editMode) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_edit_scale"
    )

    val iconDp = (54f * config.iconScale.toFloat().coerceIn(0.8f, 1.3f)).dp
    val glassAlpha = config.glassBlurAlpha.toFloat().coerceIn(0.30f, 0.94f)
    val iconShape = config.resolvedIconShape()

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(config.doubleTapAction, editMode) {
                detectTapGestures(
                    onDoubleTap = { onExecuteDoubleTap() },
                    onLongPress = { onToggleEditMode(!editMode) }
                )
            }
    ) {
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
            // Top Quick Pill Bar (Swipe down here cleanly triggers swipe-down gesture without conflicting with LazyColumn!)
            if (!minimalMode) {
                var headerDrag by remember { mutableFloatStateOf(0f) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(config.swipeDownAction) {
                            detectVerticalDragGestures(
                                onDragStart = { headerDrag = 0f },
                                onDragEnd = {
                                    if (headerDrag > 65f) onExecuteSwipeDown()
                                    headerDrag = 0f
                                }
                            ) { _, dragAmount ->
                                headerDrag += dragAmount
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha * 0.9f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenOverlay(LauncherOverlay.PRESETS) }
                            .testTag("home_preset_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Preset hiện tại",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = config.resolvedThemeStyle().displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha * 0.9f)
                        ) {
                            IconButton(
                                onClick = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("home_gamespace_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = "Không gian Trò chơi",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha * 0.9f)
                        ) {
                            IconButton(
                                onClick = { showCreateFolderDialog = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("home_add_folder_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = "Tạo thư mục ứng dụng",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha * 0.9f)
                        ) {
                            IconButton(
                                onClick = { onOpenOverlay(LauncherOverlay.CUSTOMIZER) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("home_customizer_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Tùy biến Kira Launcher",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha * 0.9f)
                        ) {
                            IconButton(
                                onClick = { onOpenOverlay(LauncherOverlay.SPOTLIGHT) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("home_spotlight_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Mở Spotlight",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.80f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleMinimalMode)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "Hiện lại giao diện", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hiện lại", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Multi-page Workspace Pager (zero outer vertical drag conflict -> buttery 120fps scroll!)
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (minimalMode) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
                            AnimeClockWidget(
                                telemetry = telemetry,
                                glassAlpha = glassAlpha * 0.85f,
                                onClockClick = onOpenClock
                            )
                        }
                    }
                } else if (page == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if ("CLOCK" in config.enabledWidgets) {
                            item("w_clock") {
                                AnimeClockWidget(
                                    telemetry = telemetry,
                                    glassAlpha = glassAlpha,
                                    onClockClick = onOpenClock
                                )
                            }
                        }
                        if ("SEARCH" in config.enabledWidgets) {
                            item("w_search") {
                                SpotlightBarWidget(
                                    glassAlpha = glassAlpha,
                                    onOpenSpotlight = { onOpenOverlay(LauncherOverlay.SPOTLIGHT) },
                                    onOpenGameSpace = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                                    onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
                                    onOpenVault = { onOpenOverlay(LauncherOverlay.VAULT) }
                                )
                            }
                        }
                        if ("GAMESPACE" in config.enabledWidgets) {
                            item("w_gamespace") {
                                GameSpaceMiniWidget(
                                    games = gameApps,
                                    profile = config.resolvedGameProfile(),
                                    telemetry = telemetry,
                                    glassAlpha = glassAlpha,
                                    onOpenGameSpace = { onOpenOverlay(LauncherOverlay.GAMESPACE) },
                                    onLaunchGame = onLaunchGame
                                )
                            }
                        }
                        if ("BATTERY" in config.enabledWidgets) {
                            item("w_battery") {
                                BatterySystemWidget(
                                    telemetry = telemetry,
                                    glassAlpha = glassAlpha,
                                    onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
                                    onOpenCustomizer = { onOpenOverlay(LauncherOverlay.CUSTOMIZER) },
                                    onOpenVault = { onOpenOverlay(LauncherOverlay.VAULT) }
                                )
                            }
                        }
                        if ("MUSIC" in config.enabledWidgets) {
                            item("w_music") {
                                AnimeMusicWidget(
                                    glassAlpha = glassAlpha,
                                    onPrevious = onMediaPrev,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext
                                )
                            }
                        }
                        if ("NOTES" in config.enabledWidgets) {
                            item("w_notes") {
                                KiraNotesWidget(
                                    notes = quickNotes,
                                    glassAlpha = glassAlpha,
                                    onAddNote = onAddNote,
                                    onToggleNote = onToggleNote,
                                    onDeleteNote = onDeleteNote
                                )
                            }
                        }

                        // Home App Folders Strip
                        if (folders.isNotEmpty()) {
                            item("home_folders_row") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    items(folders, key = { it.id }) { folder ->
                                        FolderHomeTile(
                                            folder = folder,
                                            appsByPkg = appsByPkg,
                                            onClick = { activeFolderPopup = folder }
                                        )
                                    }
                                }
                            }
                        }

                        // Primary pinned app grid rows on Page 0
                        val page0Apps = pinnedApps.take(config.gridColumns * 2)
                        if (page0Apps.isNotEmpty()) {
                            item("p0_grid") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    page0Apps.chunked(config.gridColumns).forEach { rowApps ->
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

                        item("p0_spacer") { Spacer(modifier = Modifier.height(12.dp)) }
                    }
                } else {
                    // Secondary Pinned Apps Page
                    val pageApps = extraPages.getOrNull(page - 1).orEmpty()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (pageApps.isEmpty()) {
                            item("empty_page") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Trang mở rộng sẵn sàng",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Vuốt lên từ thanh Dock để mở Ngăn kéo ứng dụng và nhấn giữ app để ghim thêm ra đây!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        TextButton(onClick = { onOpenOverlay(LauncherOverlay.DRAWER) }) {
                                            Text("Mở Ngăn kéo ứng dụng")
                                        }
                                    }
                                }
                            }
                        } else {
                            pageApps.chunked(config.gridColumns).forEachIndexed { rowIdx, rowApps ->
                                item("p${page}_row_$rowIdx") {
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
            }

            // Page indicator dots + Floating Glass Pill Dock (Swipe up on Dock cleanly opens Drawer!)
            if (!minimalMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pageCount) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (active) 20.dp else 7.dp, height = 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.55f)
                                )
                        )
                    }
                }

                var dockDrag by remember { mutableFloatStateOf(0f) }
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha + 0.05f).coerceAtMost(0.92f)),
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .border(
                            width = 1.1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(32.dp)
                        )
                        .pointerInput(config.swipeUpAction) {
                            detectVerticalDragGestures(
                                onDragStart = { dockDrag = 0f },
                                onDragEnd = {
                                    if (dockDrag < -55f) onExecuteSwipeUp()
                                    dockDrag = 0f
                                }
                            ) { _, dragAmount ->
                                dockDrag += dragAmount
                            }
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
                        dockApps.take(4).forEach { app ->
                            AppIconTile(
                                app = app,
                                iconShape = iconShape,
                                iconSize = 50.dp,
                                showLabel = false,
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { selectedAppForMenu = app }
                            )
                        }
                        // Dedicated Kira App Drawer Pill Button in Dock
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { onOpenOverlay(LauncherOverlay.DRAWER) }
                                .testTag("dock_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Mở ngăn kéo ứng dụng",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right-Edge Quick Sidebar Handle (48dp accessible touch target)
        if (!minimalMode && !editMode) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 30.dp, height = 76.dp)
                    .clickable(onClick = onOpenEdgePanel)
                    .testTag("edge_panel_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
                )
            }
        }

        // Interactive Kira-chan Mascot
        if (config.mascotEnabled && !minimalMode && !editMode) {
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

        // Home Edit Mode Floating Bar (triggered on long-press of empty home canvas)
        AnimatedVisibility(
            visible = editMode,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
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
                    EditBarAction(Icons.Rounded.CreateNewFolder, "Thư mục") {
                        onToggleEditMode(false)
                        showCreateFolderDialog = true
                    }
                    EditBarAction(Icons.Rounded.SportsEsports, "Game") { onOpenOverlay(LauncherOverlay.GAMESPACE) }
                    EditBarAction(Icons.Rounded.Palette, "Preset") { onOpenOverlay(LauncherOverlay.PRESETS) }
                    EditBarAction(Icons.Rounded.Tune, "Tùy biến") { onOpenOverlay(LauncherOverlay.CUSTOMIZER) }
                    EditBarAction(Icons.Rounded.VisibilityOff, "Gọn") {
                        onToggleEditMode(false)
                        onToggleMinimalMode()
                    }
                    EditBarAction(Icons.Rounded.Check, "Xong") { onToggleEditMode(false) }
                }
            }
        }
    }

    // Folder Popup Dialog
    activeFolderPopup?.let { folder ->
        // Always reflect latest snapshot of this folder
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
                if (target == null) {
                    onCreateFolder(name, accent, pkgs)
                } else {
                    onUpdateFolder(target.id, name, accent, pkgs)
                }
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
private fun EditBarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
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
