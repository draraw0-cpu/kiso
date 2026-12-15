package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HomeLayoutMode
import com.example.data.HostedWidgetSpec
import com.example.data.IconPackManager
import com.example.data.KiraAppWidgetController
import com.example.model.ActiveMediaState
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.ui.components.DraggableOsGrid
import com.example.ui.components.KiraAppIconGraphic
import com.example.ui.components.LiveMediaCapsule
import com.example.ui.components.liquidGlass

/**
 * Clean, Breathable Flagship OS Home Workspace (Kira Launcher 5.0):
 * - Page 0: Smart Shelf (Real Resizable Widgets & Cloud Quick Notes)
 * - Page 1..N: Liquid Glass 2.0 Grid + Editorial At-a-Glance Clock + Live Media Capsule + Notification Badges
 * - Bottom: Liquid Glass 2.0 Floating Dock + Ultra-Slim Search / Kira AI / Game Space / Studio Pill
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    config: LauncherConfig,
    layoutMode: HomeLayoutMode,
    visibleApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    quickNotes: List<QuickNote>,
    telemetry: DeviceTelemetry,
    hostedWidgets: List<HostedWidgetSpec>,
    widgetController: KiraAppWidgetController,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    appCustomizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    showBadges: Boolean,
    activeMedia: ActiveMediaState?,
    showLiveMediaCapsule: Boolean,
    glassOpacity: Float,
    extraHomePages: Int,
    requestedPageIndex: Int?,
    onRequestedPageHandled: () -> Unit,
    onCurrentPageChanged: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onReorderHomeApps: (List<String>) -> Unit,
    onMergeIntoFolder: (String, String) -> Unit,
    onAddAppToFolder: (AppFolder, String) -> Unit,
    onUnpinHomeApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenPageManager: () -> Unit,
    onDoubleTapHome: () -> Unit,
    onAddSystemWidget: () -> Unit,
    onCycleWidgetSize: (HostedWidgetSpec) -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onAddQuickNote: (String, NoteAccentTag) -> Unit,
    onToggleQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (QuickNote) -> Unit,
    onOpenSystemWallpaper: () -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val appMap = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
    val dockApps = remember(config.dockPackages, appMap) {
        config.dockPackages.mapNotNull { appMap[it] }.take(5)
    }
    val pinnedApps = remember(config.pinnedHomePackages, appMap) {
        config.pinnedHomePackages.mapNotNull { appMap[it] }
    }

    val columns = config.gridColumns.coerceIn(4, 5)
    val iconShape = config.resolvedIconShape()
    val iconSize = (54.dp * config.iconScale.toFloat().coerceIn(0.85f, 1.18f))

    val page1Capacity = (columns * 3 - folders.size).coerceAtLeast(columns * 2)
    val page1Apps = remember(pinnedApps, page1Capacity) { pinnedApps.take(page1Capacity) }
    val overflowPages = remember(pinnedApps, page1Capacity, columns) {
        val rest = pinnedApps.drop(page1Capacity)
        if (rest.isEmpty()) emptyList() else rest.chunked(columns * 5)
    }

    val secondaryPageCount = maxOf(overflowPages.size, extraHomePages.coerceIn(0, 3))
    val totalPages = if (layoutMode == HomeLayoutMode.KIRA_FLOW) 2 else (2 + secondaryPageCount)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    var isDraggingIcon by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        onCurrentPageChanged(pagerState.currentPage)
    }

    LaunchedEffect(requestedPageIndex, totalPages) {
        val target = requestedPageIndex ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        pagerState.animateScrollToPage(clamped)
        onRequestedPageHandled()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onDoubleTapHome() })
            }
            .testTag("home_workspace_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isDraggingIcon,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when {
                    page == 0 -> {
                        KiraSmartShelfPage(
                            telemetry = telemetry,
                            hostedWidgets = hostedWidgets,
                            widgetController = widgetController,
                            quickNotes = quickNotes,
                            onAddSystemWidget = onAddSystemWidget,
                            onCycleWidgetSize = onCycleWidgetSize,
                            onRemoveSystemWidget = onRemoveSystemWidget,
                            onAddQuickNote = onAddQuickNote,
                            onToggleQuickNote = onToggleQuickNote,
                            onDeleteQuickNote = onDeleteQuickNote,
                            onOpenGameSpace = onOpenGameSpace,
                            onOpenStudio = onOpenStudio,
                            onOpenSystemWallpaper = onOpenSystemWallpaper
                        )
                    }

                    layoutMode == HomeLayoutMode.KIRA_FLOW -> {
                        KiraFlowOneHandPage(
                            telemetry = telemetry,
                            favoriteApps = pinnedApps.ifEmpty { dockApps },
                            allVisibleApps = visibleApps,
                            iconPackManager = iconPackManager,
                            iconPackPkg = iconPackPkg,
                            monochromeIcons = monochromeIcons,
                            iconShape = iconShape,
                            onLaunchApp = onLaunchApp,
                            onOpenAppMenu = onOpenAppMenu
                        )
                    }

                    page == 1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp)
                        ) {
                            Spacer(modifier = Modifier.height(14.dp))
                            AtAGlanceEditorialHeader(
                                telemetry = telemetry,
                                onClickClock = onOpenStudio
                            )
                            if (showLiveMediaCapsule) {
                                LiveMediaCapsule(
                                    media = activeMedia,
                                    glassOpacity = glassOpacity,
                                    onPrevious = onMediaPrev,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            DraggableOsGrid(
                                folders = folders,
                                apps = page1Apps,
                                allAppMap = appMap,
                                appCustomizations = appCustomizations,
                                badgeCounts = badgeCounts,
                                showBadges = showBadges,
                                glassOpacity = glassOpacity,
                                columns = columns,
                                iconSize = iconSize,
                                iconShape = iconShape,
                                showLabels = config.showLabels,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochrome = monochromeIcons,
                                onLaunchApp = onLaunchApp,
                                onOpenAppMenu = onOpenAppMenu,
                                onOpenFolder = onOpenFolder,
                                onReorderApps = { reorderedPage1 ->
                                    val rest = pinnedApps.drop(page1Capacity).map { it.packageName }
                                    onReorderHomeApps(reorderedPage1 + rest)
                                },
                                onMergeIntoFolder = onMergeIntoFolder,
                                onAddAppToExistingFolder = onAddAppToFolder,
                                onUnpinApp = onUnpinHomeApp,
                                onAppInfo = onAppInfo,
                                onUninstallApp = onUninstallApp,
                                onDraggingChanged = { dragging ->
                                    isDraggingIcon = dragging
                                    onDraggingChanged(dragging)
                                }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    else -> {
                        val overflowIdx = page - 2
                        val pageApps = overflowPages.getOrNull(overflowIdx).orEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            if (pageApps.isEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .liquidGlass(RoundedCornerShape(24.dp), baseAlpha = glassOpacity)
                                            .clickable(onClick = onOpenDrawer)
                                            .padding(horizontal = 22.dp, vertical = 18.dp)
                                    ) {
                                        Text(
                                            text = "Trang trống ${overflowIdx + 2}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Vuốt lên để ghim thêm ứng dụng yêu thích",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            } else {
                                DraggableOsGrid(
                                    folders = emptyList(),
                                    apps = pageApps,
                                    allAppMap = appMap,
                                    appCustomizations = appCustomizations,
                                    badgeCounts = badgeCounts,
                                    showBadges = showBadges,
                                    glassOpacity = glassOpacity,
                                    columns = columns,
                                    iconSize = iconSize,
                                    iconShape = iconShape,
                                    showLabels = config.showLabels,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = iconPackPkg,
                                    monochrome = monochromeIcons,
                                    onLaunchApp = onLaunchApp,
                                    onOpenAppMenu = onOpenAppMenu,
                                    onOpenFolder = onOpenFolder,
                                    onReorderApps = { reorderedSlice ->
                                        val full = pinnedApps.map { it.packageName }.toMutableList()
                                        val startIdx = page1Capacity + overflowIdx * (columns * 5)
                                        reorderedSlice.forEachIndexed { idx, pkg ->
                                            if (startIdx + idx in full.indices) {
                                                full[startIdx + idx] = pkg
                                            }
                                        }
                                        onReorderHomeApps(full)
                                    },
                                    onMergeIntoFolder = onMergeIntoFolder,
                                    onAddAppToExistingFolder = onAddAppToFolder,
                                    onUnpinApp = onUnpinHomeApp,
                                    onAppInfo = onAppInfo,
                                    onUninstallApp = onUninstallApp,
                                    onDraggingChanged = { dragging ->
                                        isDraggingIcon = dragging
                                        onDraggingChanged(dragging)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Minimal Page Indicator Pill — tap to open Pinch-to-Overview Page Manager
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenPageManager)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("home_page_indicator_pill")
            ) {
                repeat(totalPages) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White.copy(alpha = 0.94f)
                                else Color.White.copy(alpha = 0.36f)
                            )
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = "Quản lý trang",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp)
                )
            }

            // Floating Liquid Glass 2.0 Dock & Ultra-Slim Search / Kira AI Pill
            if (pagerState.currentPage != 0) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 10.dp)
                ) {
                    if (dockApps.isNotEmpty()) {
                        val dockShape = RoundedCornerShape(30.dp)
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(shape = dockShape, baseAlpha = glassOpacity)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("home_floating_dock")
                        ) {
                            dockApps.forEach { app ->
                                val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                                val locked = appCustomizations[app.packageName]?.lockedWithPin == true
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onOpenAppMenu(app)
                                            }
                                        )
                                        .testTag("dock_app_${app.packageName}")
                                ) {
                                    KiraAppIconGraphic(
                                        app = app,
                                        iconPackManager = iconPackManager,
                                        iconPackPkg = iconPackPkg,
                                        monochrome = monochromeIcons,
                                        iconShape = iconShape,
                                        size = 48.dp,
                                        badgeCount = badge,
                                        isLocked = locked
                                    )
                                }
                            }
                        }
                    }

                    val searchPillShape = RoundedCornerShape(50)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .liquidGlass(shape = searchPillShape, baseAlpha = (glassOpacity + 0.04f).coerceAtMost(0.68f))
                            .padding(start = 14.dp, end = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenSpotlight)
                                .padding(vertical = 8.dp)
                                .testTag("home_search_pill")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Tìm kiếm",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tìm kiếm hoặc hỏi Kira AI…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                        }

                        IconButton(
                            onClick = onOpenSpotlight,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("home_open_ai_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Kira AI",
                                tint = Color(0xFFA5F3FC),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenGameSpace,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("home_open_gamespace_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = "Không gian trò chơi",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenStudio,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("home_open_studio_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Tùy biến Kira",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Editorial Minimalist At-a-Glance Clock directly over wallpaper with optical shadow.
 */
@Composable
private fun AtAGlanceEditorialHeader(
    telemetry: DeviceTelemetry,
    onClickClock: () -> Unit
) {
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(0f, 2f),
        blurRadius = 10f
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClickClock)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("home_clock_header")
    ) {
        Text(
            text = telemetry.timeText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                shadow = textShadow
            ),
            color = Color.White
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = telemetry.dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    shadow = textShadow
                ),
                color = Color.White.copy(alpha = 0.92f)
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.28f),
                modifier = Modifier.border(0.75.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    if (telemetry.charging) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Đang sạc",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}
