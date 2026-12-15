package com.example.ui.screens

import android.graphics.Rect
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HomeLayoutMode
import com.example.data.HostedWidgetSpec
import com.example.data.IconPackManager
import com.example.data.KiraAppWidgetController
import com.example.data.WallpaperIntelligence
import com.example.model.ActiveMediaState
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.BuiltInWidgetType
import com.example.model.CountdownEvent
import com.example.model.DeviceTelemetry
import com.example.model.HomeGridSlot
import com.example.model.HomeSlotKind
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SmartShelfBriefing
import com.example.model.UiState
import com.example.ui.components.FreeCellHomeGrid
import com.example.ui.components.KiraAppIconGraphic
import com.example.ui.components.LiveMediaCapsule
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalKiraSkin
import com.example.ui.theme.LocalWallpaperContrast
import kotlin.math.roundToInt

/**
 * Kira OS Launcher 6.0 — Zero-Clutter Flagship Home Workspace.
 * - Real Android Wallpaper Parallax synchronized to HorizontalPager scroll fractions
 * - Page 0: Smart Shelf (Real Android System AppWidgets & Cloud Quick Notes)
 * - Page 1..N: True 4×6 / 5×6 Free-Cell Grid with 5 Skin-Adaptive Flagship Widgets
 * - Bottom: Skin-Adapted Floating Dock (Clip-Reveal bounds) + Minimal optional 1-line Search/AI pill
 * - Long-Press empty wallpaper smoothly zooms out the canvas to 0.90× and reveals the OS Home Edit Bar
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWorkspaceScreen(
    config: LauncherConfig,
    layoutMode: HomeLayoutMode,
    visibleApps: List<InstalledAppInfo>,
    recentGames: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    homeGridSlots: List<HomeGridSlot>,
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
    showHomeSearchPill: Boolean,
    isEditMode: Boolean,
    glassOpacity: Float,
    extraHomePages: Int,
    requestedPageIndex: Int?,
    onRequestedPageHandled: () -> Unit,
    onCurrentPageChanged: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaSeek: (Long) -> Unit = {},
    onOpenMediaApp: (String) -> Unit = {},
    onLaunchApp: (InstalledAppInfo, View?, Rect?) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onMoveGridSlot: (String, Int, Int, Int) -> Unit,
    onResizeGridSlot: (String, Int) -> Unit = { _, _ -> },
    onMoveGridSlotToPage: (String, Int, Int) -> Boolean = { _, _, _ -> false },
    onRemoveGridSlot: (String) -> Unit,
    onMergeIntoFolder: (String, String) -> Unit,
    onAddAppToFolder: (AppFolder, String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onTriggerSwipeUp: (String) -> Unit = {},
    countdownEvents: List<CountdownEvent> = emptyList(),
    onAddCountdownClick: () -> Unit = {},
    worldClockPresetIndex: Int = 0,
    onCycleWorldClock: () -> Unit = {},
    isFlashlightOn: Boolean = false,
    isWifiConnected: Boolean = false,
    networkLabel: String = "Wi-Fi",
    isDarkTheme: Boolean = false,
    onToggleFlashlight: () -> Unit = {},
    onOpenInternetPanel: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    onOpenSpotlight: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenPageManager: () -> Unit,
    onEnterEditMode: () -> Unit,
    onDoubleTapHome: () -> Unit,
    onAddSystemWidget: () -> Unit,
    onCycleWidgetSize: (HostedWidgetSpec) -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onAddQuickNote: (String, NoteAccentTag) -> Unit,
    onToggleQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (QuickNote) -> Unit,
    onOpenSystemWallpaper: () -> Unit,
    shelfBriefingState: UiState<SmartShelfBriefing>? = null,
    onRefreshShelfBriefing: () -> Unit = {},
    onRunBriefingCommand: (String) -> Unit = {},
    onDraggingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val skin = LocalKiraSkin.current
    val contrast = LocalWallpaperContrast.current
    val scope = rememberCoroutineScope()

    val appMap = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
    val folderMap = remember(folders) { folders.associateBy { it.id } }
    val dockApps = remember(config.dockPackages, appMap) {
        config.dockPackages.mapNotNull { appMap[it] }.take(5)
    }
    val pinnedApps = remember(config.pinnedHomePackages, appMap) {
        config.pinnedHomePackages.mapNotNull { appMap[it] }
    }

    val columns = config.gridColumns.coerceIn(4, 5)
    val iconShape = config.resolvedIconShape()
    val iconSize = (54.dp * config.iconScale.toFloat().coerceIn(0.85f, 1.18f))

    val highestSlotPage = remember(homeGridSlots) {
        homeGridSlots.maxOfOrNull { it.page } ?: 1
    }
    val isNiagaraMode = skin == KiraVisualSkin.NIAGARA_FLOW || layoutMode == HomeLayoutMode.KIRA_FLOW
    val secondaryPageCount = maxOf((highestSlotPage - 1).coerceAtLeast(0), extraHomePages.coerceIn(0, 3))
    val totalPages = if (isNiagaraMode) 2 else (2 + secondaryPageCount)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    var isDraggingIcon by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        onCurrentPageChanged(pagerState.currentPage)
    }

    // Drive real Android system Wallpaper Parallax smoothly on every page swipe frame
    LaunchedEffect(pagerState.currentPage, pagerState.currentPageOffsetFraction, totalPages) {
        val continuousPos = pagerState.currentPage.toFloat() + pagerState.currentPageOffsetFraction
        WallpaperIntelligence.applyWallpaperParallax(
            context = context,
            windowToken = rootView.windowToken,
            totalPages = totalPages,
            continuousPagePosition = continuousPos
        )
    }

    LaunchedEffect(requestedPageIndex, totalPages) {
        val target = requestedPageIndex ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        pagerState.animateScrollToPage(clamped)
        onRequestedPageHandled()
    }

    val editScale by animateFloatAsState(
        targetValue = if (isEditMode) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "home_edit_scale"
    )
    val editTranslateY by animateFloatAsState(
        targetValue = if (isEditMode) -54f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "home_edit_translate_y"
    )

    val hasLiveMediaWidgetOnCurrentPage = remember(homeGridSlots, pagerState.currentPage) {
        homeGridSlots.any {
            it.page == pagerState.currentPage &&
                it.kind == HomeSlotKind.WIDGET &&
                it.refId == BuiltInWidgetType.LIVE_MEDIA.name
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("home_workspace_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = editScale
                    scaleY = editScale
                    translationY = editTranslateY
                }
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isDraggingIcon,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (isEditMode) {
                            Modifier
                                .padding(horizontal = 10.dp)
                                .clip(RoundedCornerShape(30.dp))
                                .border(
                                    1.2.dp,
                                    Color.White.copy(alpha = 0.36f),
                                    RoundedCornerShape(30.dp)
                                )
                        } else Modifier
                    )
            ) { page ->
                when {
                    page == 0 -> {
                        KiraSmartShelfPage(
                            telemetry = telemetry,
                            hostedWidgets = hostedWidgets,
                            widgetController = widgetController,
                            quickNotes = quickNotes,
                            briefingState = shelfBriefingState,
                            onRefreshBriefing = onRefreshShelfBriefing,
                            onRunBriefingCommand = onRunBriefingCommand,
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

                    isNiagaraMode -> {
                        KiraFlowOneHandPage(
                            telemetry = telemetry,
                            favoriteApps = pinnedApps.ifEmpty { dockApps },
                            allVisibleApps = visibleApps,
                            iconPackManager = iconPackManager,
                            iconPackPkg = iconPackPkg,
                            monochromeIcons = monochromeIcons,
                            iconShape = iconShape,
                            onLaunchApp = { app -> onLaunchApp(app, rootView, null) },
                            onOpenAppMenu = onOpenAppMenu,
                            onLongPressEmpty = onEnterEditMode
                        )
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            // Subtle floating Live Media Capsule ONLY when music is actually playing & no LIVE_MEDIA widget is already on page
                            if (page == 1 && showLiveMediaCapsule && activeMedia != null && !hasLiveMediaWidgetOnCurrentPage) {
                                LiveMediaCapsule(
                                    media = activeMedia,
                                    glassOpacity = glassOpacity,
                                    onPrevious = onMediaPrev,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    onSeekTo = onMediaSeek,
                                    onOpenMediaApp = onOpenMediaApp,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            FreeCellHomeGrid(
                                pageIndex = page,
                                slots = homeGridSlots,
                                appMap = appMap,
                                folderMap = folderMap,
                                appCustomizations = appCustomizations,
                                badgeCounts = badgeCounts,
                                showBadges = showBadges,
                                telemetry = telemetry,
                                activeMedia = activeMedia,
                                quickNotes = quickNotes,
                                recentGames = recentGames,
                                glassOpacity = glassOpacity,
                                columns = columns,
                                iconSize = iconSize,
                                iconShape = iconShape,
                                showLabels = config.showLabels,
                                isEditMode = isEditMode,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochrome = monochromeIcons,
                                onLaunchApp = onLaunchApp,
                                onOpenAppMenu = onOpenAppMenu,
                                onOpenFolder = onOpenFolder,
                                onMoveSlot = onMoveGridSlot,
                                onResizeSlot = onResizeGridSlot,
                                onMoveSlotToPage = { slotId, targetPage, cols ->
                                    val moved = onMoveGridSlotToPage(slotId, targetPage, cols)
                                    if (moved) {
                                        scope.launch {
                                            pagerState.animateScrollToPage(targetPage.coerceIn(1, totalPages))
                                        }
                                    }
                                },
                                onRemoveSlot = onRemoveGridSlot,
                                onMergeIntoFolder = onMergeIntoFolder,
                                onAddAppToExistingFolder = onAddAppToFolder,
                                onAppInfo = onAppInfo,
                                onUninstallApp = onUninstallApp,
                                onOpenStudio = onOpenStudio,
                                onOpenGameSpace = onOpenGameSpace,
                                onOpenNotificationSettings = onOpenNotificationSettings,
                                onMediaPrev = onMediaPrev,
                                onMediaPlayPause = onMediaPlayPause,
                                onMediaNext = onMediaNext,
                                onMediaSeek = onMediaSeek,
                                onOpenMediaApp = onOpenMediaApp,
                                onToggleQuickNote = onToggleQuickNote,
                                installedApps = visibleApps,
                                countdownEvents = countdownEvents,
                                onAddCountdownClick = onAddCountdownClick,
                                worldClockPresetIndex = worldClockPresetIndex,
                                onCycleWorldClock = onCycleWorldClock,
                                isFlashlightOn = isFlashlightOn,
                                isWifiConnected = isWifiConnected,
                                networkLabel = networkLabel,
                                isDarkTheme = isDarkTheme,
                                onToggleFlashlight = onToggleFlashlight,
                                onOpenInternetPanel = onOpenInternetPanel,
                                onOpenBluetoothSettings = onOpenBluetoothSettings,
                                onToggleDarkMode = onToggleDarkMode,
                                onTriggerSwipeUp = onTriggerSwipeUp,
                                onLongPressEmpty = onEnterEditMode,
                                onDoubleTapEmpty = onDoubleTapHome,
                                onDraggingChanged = { dragging ->
                                    isDraggingIcon = dragging
                                    onDraggingChanged(dragging)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Minimal Page Indicator Dots (auto-contrast; tap opens Page Manager)
            val dotActiveColor = if (contrast.supportsDarkText) {
                Color(0xFF0F172A).copy(alpha = 0.88f)
            } else {
                Color.White.copy(alpha = 0.94f)
            }
            val dotInactiveColor = if (contrast.supportsDarkText) {
                Color(0xFF0F172A).copy(alpha = 0.28f)
            } else {
                Color.White.copy(alpha = 0.36f)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenPageManager)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_page_indicator_pill")
            ) {
                repeat(totalPages) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(if (selected) dotActiveColor else dotInactiveColor)
                    )
                }
            }

            // Zero-Clutter Bottom Area: Skin-Adapted Floating Dock + Optional Minimal 1-Line Search/AI Pill
            AnimatedVisibility(
                visible = pagerState.currentPage != 0 && !isEditMode,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 10.dp)
                ) {
                    if (dockApps.isNotEmpty() && !isNiagaraMode) {
                        val dockShape = RoundedCornerShape(30.dp)
                        val dockSurfaceModifier = when (skin) {
                            KiraVisualSkin.MATERIAL_PURE -> Modifier
                                .clip(dockShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), dockShape)
                            KiraVisualSkin.CYBER_MONO -> Modifier
                                .clip(dockShape)
                                .background(Color(0xFF0A0C10).copy(alpha = 0.92f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), dockShape)
                            else -> Modifier.liquidGlass(shape = dockShape, baseAlpha = glassOpacity)
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(dockSurfaceModifier)
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("home_floating_dock")
                        ) {
                            dockApps.forEach { app ->
                                val custom = appCustomizations[app.packageName]
                                val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                                val locked = custom?.lockedWithPin == true
                                val swipeTarget = custom?.swipeUpTarget.orEmpty()
                                var dockRect by remember { mutableStateOf<Rect?>(null) }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .onGloballyPositioned { coords ->
                                            val b = coords.boundsInWindow()
                                            dockRect = Rect(
                                                b.left.roundToInt(),
                                                b.top.roundToInt(),
                                                b.right.roundToInt(),
                                                b.bottom.roundToInt()
                                            )
                                        }
                                        .then(
                                            if (swipeTarget.isNotBlank()) {
                                                Modifier.pointerInput(app.packageName, swipeTarget) {
                                                    var totalDy = 0f
                                                    var triggered = false
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            totalDy = 0f
                                                            triggered = false
                                                        },
                                                        onVerticalDrag = { change, dragAmount ->
                                                            totalDy += dragAmount
                                                            if (!triggered && totalDy < -44f) {
                                                                triggered = true
                                                                change.consume()
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                onTriggerSwipeUp(swipeTarget)
                                                            }
                                                        }
                                                    )
                                                }
                                            } else Modifier
                                        )
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app, rootView, dockRect) },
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
                                    if (swipeTarget.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 1.dp)
                                                .width(12.dp)
                                                .height(2.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.65f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showHomeSearchPill) {
                        val searchShape = RoundedCornerShape(50)
                        val pillModifier = when (skin) {
                            KiraVisualSkin.MATERIAL_PURE -> Modifier
                                .clip(searchShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), searchShape)
                            KiraVisualSkin.CYBER_MONO -> Modifier
                                .clip(searchShape)
                                .background(Color(0xFF0A0C10).copy(alpha = 0.92f))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), searchShape)
                            else -> Modifier.liquidGlass(shape = searchShape, baseAlpha = (glassOpacity + 0.04f).coerceAtMost(0.68f))
                        }
                        val pillInk = if (skin == KiraVisualSkin.MATERIAL_PURE) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            Color.White
                        }
                        val sparkColor = when (skin) {
                            KiraVisualSkin.CYBER_MONO -> Color(0xFFFF2E54)
                            KiraVisualSkin.MATERIAL_PURE -> MaterialTheme.colorScheme.primary
                            else -> Color(0xFFA5F3FC)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .then(pillModifier)
                                .clickable(onClick = onOpenSpotlight)
                                .padding(horizontal = 16.dp)
                                .testTag("home_search_pill")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Tìm kiếm",
                                tint = pillInk.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Tìm kiếm hoặc hỏi Kira AI…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = pillInk.copy(alpha = 0.72f),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Kira AI",
                                tint = sparkColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
