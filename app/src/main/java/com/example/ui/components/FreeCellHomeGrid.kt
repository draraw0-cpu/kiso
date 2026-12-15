package com.example.ui.components

import android.graphics.Rect
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.IconPackManager
import com.example.model.ActiveMediaState
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.BuiltInWidgetType
import com.example.model.CountdownEvent
import com.example.model.DeviceTelemetry
import com.example.model.FreeCellGridEngine
import com.example.model.HomeGridSlot
import com.example.model.HomeSlotKind
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.QuickNote
import com.example.model.safeEnumValueOf
import com.example.ui.theme.LocalKiraSkin
import com.example.ui.theme.LocalWallpaperContrast
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class FreeDropZone { NONE, REMOVE, INFO, UNINSTALL }

/**
 * Kira OS Launcher 6.0 — True Free-Cell Coordinate Grid (4×6 or 5×6).
 * Every App, Folder, and Built-in Flagship Widget sits at exact (col, row, colSpan, rowSpan) coordinates,
 * allowing open wallpaper breathing space, live drag-and-drop snapping, folder merging,
 * and genuine OS ActivityOptions.makeClipRevealAnimation from each icon's exact screen bounds.
 */
@Composable
fun FreeCellHomeGrid(
    pageIndex: Int,
    slots: List<HomeGridSlot>,
    appMap: Map<String, InstalledAppInfo>,
    folderMap: Map<String, AppFolder>,
    appCustomizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    showBadges: Boolean,
    telemetry: DeviceTelemetry,
    activeMedia: ActiveMediaState?,
    quickNotes: List<QuickNote>,
    recentGames: List<InstalledAppInfo>,
    glassOpacity: Float,
    columns: Int,
    iconSize: Dp,
    iconShape: IconShapeStyle,
    showLabels: Boolean,
    isEditMode: Boolean,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    onLaunchApp: (InstalledAppInfo, View?, Rect?) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onMoveSlot: (slotId: String, targetCol: Int, targetRow: Int, gridCols: Int) -> Unit,
    onResizeSlot: (slotId: String, gridCols: Int) -> Unit = { _, _ -> },
    onMoveSlotToPage: (slotId: String, targetPage: Int, gridCols: Int) -> Unit = { _, _, _ -> },
    onRemoveSlot: (slotId: String) -> Unit,
    onMergeIntoFolder: (sourcePkg: String, targetPkg: String) -> Unit,
    onAddAppToExistingFolder: (AppFolder, String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaSeek: (Long) -> Unit = {},
    onOpenMediaApp: (String) -> Unit = {},
    onToggleQuickNote: (QuickNote) -> Unit,
    installedApps: List<InstalledAppInfo> = emptyList(),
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
    onTriggerSwipeUp: (String) -> Unit = {},
    onLongPressEmpty: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridRows = 6
    val safeCols = columns.coerceIn(4, 5)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rootView = LocalView.current
    val contrast = LocalWallpaperContrast.current
    val skin = LocalKiraSkin.current

    val pageSlots = remember(slots, pageIndex) {
        slots.filter { it.page == pageIndex }
    }

    var draggingSlotId by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var activeDropZone by remember { mutableStateOf(FreeDropZone.NONE) }
    var hoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var edgeHoverDirection by remember { mutableIntStateOf(0) }

    val draggingSlot = remember(draggingSlotId, pageSlots) {
        draggingSlotId?.let { id -> pageSlots.firstOrNull { it.id == id } }
    }

    // Cross-page edge-hold drag transfer (~450ms hold near left/right edge shifts slot to adjacent page)
    LaunchedEffect(draggingSlotId, edgeHoverDirection, pageIndex, safeCols) {
        val activeId = draggingSlotId ?: return@LaunchedEffect
        val dir = edgeHoverDirection
        if (dir == 0) return@LaunchedEffect
        val targetPage = (pageIndex + dir).coerceIn(FreeCellGridEngine.MIN_PAGE, FreeCellGridEngine.MAX_PAGE)
        if (targetPage == pageIndex) return@LaunchedEffect
        delay(450L)
        if (draggingSlotId == activeId && edgeHoverDirection == dir) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            draggingSlotId = null
            dragDelta = Offset.Zero
            activeDropZone = FreeDropZone.NONE
            hoverCell = null
            edgeHoverDirection = 0
            onDraggingChanged(false)
            onMoveSlotToPage(activeId, targetPage, safeCols)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isEditMode) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapEmpty() },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEmpty()
                    }
                )
            }
            .testTag("free_cell_grid_page_$pageIndex")
    ) {
        val cellWidthDp = maxWidth / safeCols
        val cellHeightDp = maxHeight / gridRows
        val cellWidthPx = with(density) { cellWidthDp.toPx() }.coerceAtLeast(1f)
        val cellHeightPx = with(density) { cellHeightDp.toPx() }.coerceAtLeast(1f)

        // Subtle architectural grid dots while in Edit Mode or while dragging a slot
        if (isEditMode || draggingSlot != null) {
            val dotColor = if (contrast.supportsDarkText) {
                Color(0xFF0F172A).copy(alpha = 0.24f)
            } else {
                Color.White.copy(alpha = 0.26f)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (r in 0..gridRows) {
                    for (c in 0..safeCols) {
                        val x = (c * size.width / safeCols).coerceIn(3f, size.width - 3f)
                        val y = (r * size.height / gridRows).coerceIn(3f, size.height - 3f)
                        drawCircle(color = dotColor, radius = 2.2.dp.toPx(), center = Offset(x, y))
                    }
                }
            }
        }

        // Translucent snap-target ghost outline showing exact landing cell(s) during drag
        if (draggingSlot != null && hoverCell != null && activeDropZone == FreeDropZone.NONE) {
            val (hc, hr) = hoverCell!!
            val spanW = cellWidthDp * draggingSlot.colSpan.coerceAtMost(safeCols)
            val spanH = cellHeightDp * draggingSlot.rowSpan.coerceAtMost(gridRows)
            val targetX by animateDpAsState(targetValue = cellWidthDp * hc, label = "snap_x")
            val targetY by animateDpAsState(targetValue = cellHeightDp * hr, label = "snap_y")

            val mergeCandidate = remember(hc, hr, pageSlots, draggingSlot) {
                if (draggingSlot.kind != HomeSlotKind.APP) null
                else pageSlots.firstOrNull {
                    it.id != draggingSlot.id &&
                        (it.kind == HomeSlotKind.APP || it.kind == HomeSlotKind.FOLDER) &&
                        it.col == hc && it.row == hr
                }
            }

            val outlineColor = if (mergeCandidate != null) {
                Color(0xFF38BDF8)
            } else if (contrast.supportsDarkText) {
                Color(0xFF0F172A).copy(alpha = 0.45f)
            } else {
                Color.White.copy(alpha = 0.55f)
            }

            Box(
                modifier = Modifier
                    .offset(x = targetX, y = targetY)
                    .width(spanW)
                    .height(spanH)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(outlineColor.copy(alpha = if (mergeCandidate != null) 0.22f else 0.12f))
                    .border(
                        width = if (mergeCandidate != null) 2.dp else 1.2.dp,
                        color = outlineColor,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .zIndex(2f)
            )
        }

        // Top OS Drop Action Bar while dragging an item
        AnimatedVisibility(
            visible = draggingSlot != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .zIndex(40f)
        ) {
            val isDraggingApp = draggingSlot?.kind == HomeSlotKind.APP
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .liquidGlass(RoundedCornerShape(50), baseAlpha = 0.62f)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("free_grid_drop_bar")
            ) {
                FreeDropZoneChip(
                    icon = Icons.Rounded.DeleteSweep,
                    label = "Gỡ",
                    highlighted = activeDropZone == FreeDropZone.REMOVE,
                    accent = Color(0xFFFBBF24)
                )
                if (isDraggingApp) {
                    FreeDropZoneChip(
                        icon = Icons.Rounded.Info,
                        label = "Thông tin",
                        highlighted = activeDropZone == FreeDropZone.INFO,
                        accent = Color(0xFF60A5FA)
                    )
                    FreeDropZoneChip(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Gỡ cài đặt",
                        highlighted = activeDropZone == FreeDropZone.UNINSTALL,
                        accent = Color(0xFFF87171)
                    )
                }
            }
        }

        // Visual edge-hold glow bars when dragging near left/right edge for cross-page move
        if (draggingSlot != null && edgeHoverDirection != 0) {
            Box(
                modifier = Modifier
                    .align(if (edgeHoverDirection < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .width(8.dp)
                    .height(140.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF38BDF8).copy(alpha = 0.78f))
                    .zIndex(35f)
            )
        }

        // Render every Free-Cell Slot at its exact (col, row, colSpan, rowSpan)
        pageSlots.forEach { slot ->
            key(slot.id) {
                val safeColSpan = slot.colSpan.coerceIn(1, safeCols)
                val safeRowSpan = slot.rowSpan.coerceIn(1, gridRows)
                val safeCol = slot.col.coerceIn(0, (safeCols - safeColSpan).coerceAtLeast(0))
                val safeRow = slot.row.coerceIn(0, (gridRows - safeRowSpan).coerceAtLeast(0))

                val isDragging = draggingSlotId == slot.id
                val animX by animateDpAsState(
                    targetValue = cellWidthDp * safeCol,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    label = "slot_x_${slot.id}"
                )
                val animY by animateDpAsState(
                    targetValue = cellHeightDp * safeRow,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    label = "slot_y_${slot.id}"
                )
                val liftScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "slot_scale_${slot.id}"
                )

                var slotWindowRect by remember { mutableStateOf<Rect?>(null) }
                var pressed by remember { mutableStateOf(false) }

                val slotModifier = Modifier
                    .offset(x = animX, y = animY)
                    .then(
                        if (isDragging) {
                            Modifier.offset {
                                IntOffset(dragDelta.x.roundToInt(), dragDelta.y.roundToInt())
                            }
                        } else Modifier
                    )
                    .width(cellWidthDp * safeColSpan)
                    .height(cellHeightDp * safeRowSpan)
                    .zIndex(if (isDragging) 30f else 5f)
                    .graphicsLayer {
                        scaleX = liftScale
                        scaleY = liftScale
                        alpha = if (isDragging) 0.94f else 1f
                    }
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInWindow()
                        slotWindowRect = Rect(
                            b.left.roundToInt(),
                            b.top.roundToInt(),
                            b.right.roundToInt(),
                            b.bottom.roundToInt()
                        )
                    }
                    .pointerInput(slot.id, safeCol, safeRow, safeCols, cellWidthPx, cellHeightPx) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingSlotId = slot.id
                                dragDelta = Offset.Zero
                                activeDropZone = FreeDropZone.NONE
                                edgeHoverDirection = 0
                                hoverCell = safeCol to safeRow
                                onDraggingChanged(true)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDelta += dragAmount
                                val originX = safeCol * cellWidthPx
                                val originY = safeRow * cellHeightPx
                                val currentTopY = originY + dragDelta.y
                                val centerX = originX + (safeColSpan * cellWidthPx * 0.5f) + dragDelta.x
                                val gridWidthPx = safeCols * cellWidthPx
                                val edgeMarginPx = with(density) { 32.dp.toPx() }

                                if (currentTopY < -cellHeightPx * 0.18f || (safeRow == 0 && dragDelta.y < -cellHeightPx * 0.35f)) {
                                    edgeHoverDirection = 0
                                    activeDropZone = if (slot.kind == HomeSlotKind.APP) {
                                        when {
                                            centerX < gridWidthPx * 0.34f -> FreeDropZone.REMOVE
                                            centerX < gridWidthPx * 0.67f -> FreeDropZone.INFO
                                            else -> FreeDropZone.UNINSTALL
                                        }
                                    } else {
                                        FreeDropZone.REMOVE
                                    }
                                    hoverCell = null
                                } else {
                                    activeDropZone = FreeDropZone.NONE
                                    edgeHoverDirection = when {
                                        centerX < edgeMarginPx && pageIndex > FreeCellGridEngine.MIN_PAGE -> -1
                                        centerX > (gridWidthPx - edgeMarginPx) && pageIndex < FreeCellGridEngine.MAX_PAGE -> 1
                                        else -> 0
                                    }
                                    val nextCol = ((originX + dragDelta.x) / cellWidthPx)
                                        .roundToInt()
                                        .coerceIn(0, (safeCols - safeColSpan).coerceAtLeast(0))
                                    val nextRow = ((originY + dragDelta.y) / cellHeightPx)
                                        .roundToInt()
                                        .coerceIn(0, (gridRows - safeRowSpan).coerceAtLeast(0))
                                    hoverCell = nextCol to nextRow
                                }
                            },
                            onDragEnd = {
                                val dist = hypot(dragDelta.x, dragDelta.y)
                                val zone = activeDropZone
                                val landing = hoverCell

                                draggingSlotId = null
                                dragDelta = Offset.Zero
                                activeDropZone = FreeDropZone.NONE
                                edgeHoverDirection = 0
                                hoverCell = null
                                onDraggingChanged(false)

                                if (dist < 18f) {
                                    // Pure long-press without drag -> App Context Menu or Home Edit Bar
                                    when (slot.kind) {
                                        HomeSlotKind.APP -> appMap[slot.refId]?.let(onOpenAppMenu)
                                        HomeSlotKind.FOLDER, HomeSlotKind.WIDGET -> onLongPressEmpty()
                                    }
                                    return@detectDragGesturesAfterLongPress
                                }

                                if (zone != FreeDropZone.NONE) {
                                    when (zone) {
                                        FreeDropZone.REMOVE -> onRemoveSlot(slot.id)
                                        FreeDropZone.INFO -> if (slot.kind == HomeSlotKind.APP) onAppInfo(slot.refId)
                                        FreeDropZone.UNINSTALL -> if (slot.kind == HomeSlotKind.APP) onUninstallApp(slot.refId)
                                        FreeDropZone.NONE -> Unit
                                    }
                                    return@detectDragGesturesAfterLongPress
                                }

                                if (landing != null) {
                                    val (tc, tr) = landing
                                    if (slot.kind == HomeSlotKind.APP) {
                                        val occupant = pageSlots.firstOrNull {
                                            it.id != slot.id && it.col == tc && it.row == tr
                                        }
                                        when (occupant?.kind) {
                                            HomeSlotKind.APP -> {
                                                onMergeIntoFolder(slot.refId, occupant.refId)
                                                return@detectDragGesturesAfterLongPress
                                            }
                                            HomeSlotKind.FOLDER -> {
                                                val folder = folderMap[occupant.refId]
                                                if (folder != null) {
                                                    onAddAppToExistingFolder(folder, slot.refId)
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                    onMoveSlot(slot.id, tc, tr, safeCols)
                                }
                            },
                            onDragCancel = {
                                draggingSlotId = null
                                dragDelta = Offset.Zero
                                activeDropZone = FreeDropZone.NONE
                                edgeHoverDirection = 0
                                hoverCell = null
                                onDraggingChanged(false)
                            }
                        )
                    }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = slotModifier
                ) {
                    when (slot.kind) {
                        HomeSlotKind.WIDGET -> {
                            val widgetType = safeEnumValueOf(slot.refId, BuiltInWidgetType.CLOCK_HERO)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                            ) {
                                KiraBuiltInWidgetCard(
                                    type = widgetType,
                                    telemetry = telemetry,
                                    activeMedia = activeMedia,
                                    quickNotes = quickNotes,
                                    recentGames = recentGames,
                                    glassOpacity = glassOpacity,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = iconPackPkg,
                                    monochromeIcons = monochrome,
                                    iconShape = iconShape,
                                    onOpenStudio = onOpenStudio,
                                    onOpenGameSpace = onOpenGameSpace,
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                    onMediaPrev = onMediaPrev,
                                    onMediaPlayPause = onMediaPlayPause,
                                    onMediaNext = onMediaNext,
                                    onMediaSeek = onMediaSeek,
                                    onOpenMediaApp = onOpenMediaApp,
                                    onToggleQuickNote = onToggleQuickNote,
                                    onLaunchGame = { game -> onLaunchApp(game, rootView, slotWindowRect) },
                                    installedApps = installedApps,
                                    appCustomizations = appCustomizations,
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
                                    onLaunchApp = { app -> onLaunchApp(app, rootView, slotWindowRect) }
                                )
                            }
                        }

                        HomeSlotKind.APP -> {
                            val app = appMap[slot.refId]
                            if (app != null) {
                                val custom = appCustomizations[app.packageName]
                                val showThisLabel = showLabels && custom?.hideLabel != true
                                val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                                val locked = custom?.lockedWithPin == true
                                val swipeTarget = custom?.swipeUpTarget.orEmpty()

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .then(
                                            if (swipeTarget.isNotBlank() && !isEditMode) {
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
                                        .pointerInput(app.packageName) {
                                            detectTapGestures(
                                                onPress = {
                                                    pressed = true
                                                    tryAwaitRelease()
                                                    pressed = false
                                                },
                                                onTap = {
                                                    onLaunchApp(app, rootView, slotWindowRect)
                                                }
                                            )
                                        }
                                        .testTag("home_slot_app_${app.packageName}")
                                ) {
                                    KiraOsAppTile(
                                        app = app,
                                        iconPackManager = iconPackManager,
                                        iconPackPkg = iconPackPkg,
                                        monochrome = monochrome,
                                        iconShape = iconShape,
                                        iconSize = iconSize,
                                        showLabel = showThisLabel,
                                        onWallpaper = true,
                                        badgeCount = badge,
                                        isLocked = locked,
                                        pressed = pressed
                                    )
                                    if (swipeTarget.isNotBlank() && !isEditMode) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 2.dp)
                                                .width(14.dp)
                                                .height(2.5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (contrast.supportsDarkText) Color(0xFF0F172A).copy(alpha = 0.45f)
                                                    else Color.White.copy(alpha = 0.60f)
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        HomeSlotKind.FOLDER -> {
                            val folder = folderMap[slot.refId]
                            if (folder != null) {
                                val folderBadge = if (showBadges) {
                                    folder.packages.sumOf { badgeCounts[it] ?: 0 }
                                } else 0

                                FreeCellFolderTile(
                                    folder = folder,
                                    allAppMap = appMap,
                                    iconSize = iconSize,
                                    iconShape = iconShape,
                                    showLabel = showLabels,
                                    badgeCount = folderBadge,
                                    glassOpacity = glassOpacity,
                                    skin = skin,
                                    supportsDarkText = contrast.supportsDarkText,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = iconPackPkg,
                                    monochrome = monochrome,
                                    onClick = { onOpenFolder(folder) }
                                )
                            }
                        }
                    }

                    // Crisp Edit Mode controls: Remove (TopEnd), Widget Resize (TopStart), Cross-Page Move (BottomEnd)
                    if (isEditMode && !isDragging) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 4.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0F172A).copy(alpha = 0.86f))
                                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                .clickable { onRemoveSlot(slot.id) }
                                .testTag("edit_remove_${slot.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Gỡ khỏi màn hình chính",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (slot.kind == HomeSlotKind.WIDGET) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 2.dp, start = 4.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onResizeSlot(slot.id, safeCols)
                                    }
                                    .testTag("edit_resize_${slot.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AspectRatio,
                                    contentDescription = "Đổi kích thước Widget",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        val nextPage = if (pageIndex < FreeCellGridEngine.MAX_PAGE) pageIndex + 1 else pageIndex - 1
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = 2.dp, end = 4.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0F172A).copy(alpha = 0.86f))
                                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.8f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onMoveSlotToPage(slot.id, nextPage, safeCols)
                                }
                                .testTag("edit_move_page_${slot.id}")
                        ) {
                            Icon(
                                imageVector = if (nextPage > pageIndex) Icons.AutoMirrored.Rounded.ArrowForward else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Chuyển sang Trang $nextPage",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeDropZoneChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (highlighted) accent.copy(alpha = 0.34f) else Color.Transparent)
            .border(
                width = if (highlighted) 1.dp else 0.dp,
                color = if (highlighted) accent else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) accent else Color.White,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) accent else Color.White
        )
    }
}

@Composable
private fun FreeCellFolderTile(
    folder: AppFolder,
    allAppMap: Map<String, InstalledAppInfo>,
    iconSize: Dp,
    iconShape: IconShapeStyle,
    showLabel: Boolean,
    badgeCount: Int,
    glassOpacity: Float,
    skin: KiraVisualSkin,
    supportsDarkText: Boolean,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    onClick: () -> Unit
) {
    val previewApps = remember(folder.packages, allAppMap) {
        folder.packages.mapNotNull { allAppMap[it] }.take(4)
    }
    val tileShape = RoundedCornerShape(18.dp)
    val labelColor = if (supportsDarkText) Color(0xFF0F172A) else Color.White
    val labelShadow = if (supportsDarkText) {
        Shadow(Color.White.copy(alpha = 0.65f), Offset(0f, 1f), 4f)
    } else {
        Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 1.5f), 5f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag("home_slot_folder_${folder.id}")
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        when (skin) {
                            KiraVisualSkin.CYBER_MONO -> Modifier
                                .clip(tileShape)
                                .background(Color(0xFF0A0C10).copy(alpha = 0.90f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), tileShape)
                            KiraVisualSkin.MATERIAL_PURE -> Modifier
                                .clip(tileShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                            else -> Modifier.liquidGlass(tileShape, baseAlpha = (glassOpacity + 0.08f).coerceAtMost(0.68f))
                        }
                    )
                    .padding(6.dp)
            ) {
                val miniSize = (iconSize - 18.dp) / 2f
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 0..1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 0..1) {
                                val app = previewApps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    KiraAppIconGraphic(
                                        app = app,
                                        iconPackManager = iconPackManager,
                                        iconPackPkg = iconPackPkg,
                                        monochrome = monochrome,
                                        iconShape = iconShape,
                                        size = miniSize
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(miniSize))
                                }
                            }
                        }
                    }
                }
            }

            if (badgeCount > 0) {
                NotificationBadgePill(
                    count = badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = labelShadow
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
