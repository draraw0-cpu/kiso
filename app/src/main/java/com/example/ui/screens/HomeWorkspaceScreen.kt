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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.KiraMascotOverlay
import com.example.ui.components.KiraNotesWidget
import com.example.ui.components.SpotlightBarWidget

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    config: LauncherConfig,
    visibleApps: List<InstalledAppInfo>,
    telemetry: DeviceTelemetry,
    quickNotes: List<QuickNote>,
    minimalMode: Boolean,
    editMode: Boolean,
    onToggleEditMode: (Boolean) -> Unit,
    onToggleMinimalMode: () -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onExecuteSwipeUp: () -> Unit,
    onExecuteSwipeDown: () -> Unit,
    onExecuteDoubleTap: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUnpinHomeApp: (String) -> Unit,
    onToggleDockApp: (String) -> Unit,
    onHideInVault: (String) -> Unit,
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
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val editScale by animateFloatAsState(
        targetValue = if (editMode) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "home_edit_scale"
    )

    val iconDp = (54f * config.iconScale.toFloat().coerceIn(0.8f, 1.3f)).dp
    val glassAlpha = config.glassBlurAlpha.toFloat().coerceIn(0.30f, 0.94f)
    val iconShape = config.resolvedIconShape()

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(config.swipeUpAction, config.swipeDownAction) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        when {
                            dragAccum < -95f -> onExecuteSwipeUp()
                            dragAccum > 95f -> onExecuteSwipeDown()
                        }
                        dragAccum = 0f
                    }
                ) { _, dragAmount ->
                    dragAccum += dragAmount
                }
            }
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
                .scale(editScale)
        ) {
            // Top subtle status pill bar for quick access
            if (!minimalMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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

            // Multi-page Workspace Pager
            HorizontalPager(
                state = pagerState,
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
                                    onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
                                    onOpenVault = { onOpenOverlay(LauncherOverlay.VAULT) }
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

                        // Primary pinned app grid rows on Page 0
                        val page0Apps = pinnedApps.take(config.gridColumns * 2)
                        if (page0Apps.isNotEmpty()) {
                            item("p0_grid") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 6.dp)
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
                                            text = "Trang mở rộng sẵn sàng ✨",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Vuốt lên mở Ngăn kéo ứng dụng và nhấn giữ bất kỳ ứng dụng nào để ghim thêm ra đây!",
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

            // Page indicator dots + Drawer handle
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

                // Floating Glass Pill Dock
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha + 0.05f).coerceAtMost(0.92f)),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .border(
                            width = 1.2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(32.dp)
                        )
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

        // Interactive Kira-chan Mascot
        if (config.mascotEnabled && !minimalMode && !editMode) {
            KiraMascotOverlay(
                posX = config.mascotPosX.toFloat(),
                posY = config.mascotPosY.toFloat(),
                moodStyle = config.resolvedMascotMood(),
                telemetry = telemetry,
                onPositionCommitted = onMascotPositionCommitted,
                onOpenPresets = { onOpenOverlay(LauncherOverlay.PRESETS) },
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
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_edit_toolbar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EditBarAction(Icons.Rounded.Palette, "Preset") { onOpenOverlay(LauncherOverlay.PRESETS) }
                    EditBarAction(Icons.Rounded.Tune, "Tùy biến") { onOpenOverlay(LauncherOverlay.CUSTOMIZER) }
                    EditBarAction(Icons.Rounded.Lock, "Két ẩn") { onOpenOverlay(LauncherOverlay.VAULT) }
                    EditBarAction(Icons.Rounded.VisibilityOff, "Gọn gàng") {
                        onToggleEditMode(false)
                        onToggleMinimalMode()
                    }
                    EditBarAction(Icons.Rounded.Check, "Xong") { onToggleEditMode(false) }
                }
            }
        }
    }

    // Long-press App Context Action Dialog
    selectedAppForMenu?.let { app ->
        val isInDock = app.packageName in config.dockPackages
        AlertDialog(
            onDismissRequest = { selectedAppForMenu = null },
            title = { Text(app.label, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppMenuRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (isInDock) "Gỡ khỏi thanh Dock" else "Thêm vào thanh Dock nổi"
                    ) {
                        onToggleDockApp(app.packageName)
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
