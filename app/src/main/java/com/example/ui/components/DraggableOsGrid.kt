package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.IconPackManager
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import kotlin.math.hypot

sealed interface OsGridEntry {
    val stableKey: String
    data class FolderEntry(val folder: AppFolder) : OsGridEntry {
        override val stableKey: String = "folder_${folder.id}"
    }
    data class AppEntry(val app: InstalledAppInfo) : OsGridEntry {
        override val stableKey: String = "app_${app.packageName}"
    }
}

private enum class DropBarZone { NONE, UNPIN, INFO, UNINSTALL }

/**
 * Container-Local Drag-and-Drop & Folder-Merge OS Grid upgraded for Kira 5.0:
 * - Real notification badges on both individual icons and aggregated 2x2 Liquid Glass folders
 * - Respects per-app hideLabel & PIN-lock badges
 */
@Composable
fun DraggableOsGrid(
    folders: List<AppFolder>,
    apps: List<InstalledAppInfo>,
    allAppMap: Map<String, InstalledAppInfo>,
    appCustomizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    showBadges: Boolean,
    glassOpacity: Float,
    columns: Int,
    iconSize: Dp,
    iconShape: IconShapeStyle,
    showLabels: Boolean,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onReorderApps: (List<String>) -> Unit,
    onMergeIntoFolder: (sourcePkg: String, targetPkg: String) -> Unit,
    onAddAppToExistingFolder: (AppFolder, String) -> Unit,
    onUnpinApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onDraggingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 14.dp.toPx() }
    val mergeRadiusPx = with(density) { 28.dp.toPx() }

    val entries = remember(folders, apps) {
        buildList {
            folders.forEach { add(OsGridEntry.FolderEntry(it)) }
            apps.forEach { add(OsGridEntry.AppEntry(it)) }
        }
    }

    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotRects = remember { mutableStateMapOf<String, Rect>() }
    val zoneRects = remember { mutableStateMapOf<DropBarZone, Rect>() }

    var draggingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var dragFingerPos by remember { mutableStateOf(Offset.Zero) }
    var dragDistanceMoved by remember { mutableFloatStateOf(0f) }
    var hoverMergeKey by remember { mutableStateOf<String?>(null) }
    var hoverReorderIndex by remember { mutableIntStateOf(-1) }
    var activeZone by remember { mutableStateOf(DropBarZone.NONE) }

    val isDragging = draggingApp != null && dragDistanceMoved >= dragThresholdPx

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { containerCoords = it }
            .testTag("draggable_os_grid")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(
                visible = isDragging,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.zIndex(20f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    DropTargetPill(
                        icon = Icons.Outlined.RemoveCircleOutline,
                        label = "Gỡ ghim",
                        highlighted = activeZone == DropBarZone.UNPIN,
                        highlightColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                containerCoords?.takeIf { it.isAttached && coords.isAttached }?.let { root ->
                                    zoneRects[DropBarZone.UNPIN] = root.localBoundingBoxOf(coords, clipBounds = false)
                                }
                            }
                    )
                    DropTargetPill(
                        icon = Icons.Outlined.Info,
                        label = "Thông tin",
                        highlighted = activeZone == DropBarZone.INFO,
                        highlightColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                containerCoords?.takeIf { it.isAttached && coords.isAttached }?.let { root ->
                                    zoneRects[DropBarZone.INFO] = root.localBoundingBoxOf(coords, clipBounds = false)
                                }
                            }
                    )
                    DropTargetPill(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Gỡ cài đặt",
                        highlighted = activeZone == DropBarZone.UNINSTALL,
                        highlightColor = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                containerCoords?.takeIf { it.isAttached && coords.isAttached }?.let { root ->
                                    zoneRects[DropBarZone.UNINSTALL] = root.localBoundingBoxOf(coords, clipBounds = false)
                                }
                            }
                    )
                }
            }

            val rows = remember(entries, columns) { entries.chunked(columns.coerceAtLeast(4)) }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rows.forEach { rowEntries ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (colIdx in 0 until columns) {
                            val entry = rowEntries.getOrNull(colIdx)
                            if (entry == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                when (entry) {
                                    is OsGridEntry.FolderEntry -> {
                                        val isMergeTarget = hoverMergeKey == entry.stableKey
                                        val folderBadgeCount = if (showBadges) {
                                            entry.folder.packages.sumOf { badgeCounts[it] ?: 0 }
                                        } else 0
                                        OsFolderGridTile(
                                            folder = entry.folder,
                                            allAppMap = allAppMap,
                                            badgeCount = folderBadgeCount,
                                            glassOpacity = glassOpacity,
                                            iconPackManager = iconPackManager,
                                            iconPackPkg = iconPackPkg,
                                            monochrome = monochrome,
                                            iconShape = iconShape,
                                            iconSize = iconSize,
                                            showLabel = showLabels,
                                            highlighted = isMergeTarget,
                                            onClick = { onOpenFolder(entry.folder) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .onGloballyPositioned { coords ->
                                                    containerCoords?.takeIf { it.isAttached && coords.isAttached }?.let { root ->
                                                        slotRects[entry.stableKey] = root.localBoundingBoxOf(coords, clipBounds = false)
                                                    }
                                                }
                                        )
                                    }

                                    is OsGridEntry.AppEntry -> {
                                        val app = entry.app
                                        val custom = appCustomizations[app.packageName]
                                        val effectiveShowLabel = showLabels && (custom?.hideLabel != true)
                                        val appBadge = if (showBadges) (badgeCounts[app.packageName] ?: 0) else 0
                                        val isLocked = custom?.lockedWithPin == true

                                        val isBeingDragged = isDragging && draggingApp?.packageName == app.packageName
                                        val isMergeTarget = hoverMergeKey == entry.stableKey
                                        val appIndex = apps.indexOfFirst { it.packageName == app.packageName }
                                        val isReorderSlot = isDragging && hoverReorderIndex == appIndex && !isMergeTarget && !isBeingDragged

                                        Box(
                                            contentAlignment = Alignment.TopCenter,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    when {
                                                        isMergeTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                                        isReorderSlot -> Color.White.copy(alpha = 0.14f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (isMergeTarget) 1.5.dp else 0.dp,
                                                    color = if (isMergeTarget) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .onGloballyPositioned { coords ->
                                                    containerCoords?.takeIf { it.isAttached && coords.isAttached }?.let { root ->
                                                        slotRects[entry.stableKey] = root.localBoundingBoxOf(coords, clipBounds = false)
                                                    }
                                                }
                                                .clickable(enabled = !isDragging) { onLaunchApp(app) }
                                                .pointerInput(app.packageName, apps.size, folders.size) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { localOffset ->
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val startRect = slotRects[entry.stableKey]
                                                            draggingApp = app
                                                            dragDistanceMoved = 0f
                                                            dragFingerPos = if (startRect != null) {
                                                                Offset(startRect.left + localOffset.x, startRect.top + localOffset.y)
                                                            } else localOffset
                                                            hoverMergeKey = null
                                                            hoverReorderIndex = -1
                                                            activeZone = DropBarZone.NONE
                                                            onDraggingChanged(true)
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragFingerPos += dragAmount
                                                            dragDistanceMoved += hypot(dragAmount.x, dragAmount.y)

                                                            if (dragDistanceMoved >= dragThresholdPx) {
                                                                val hitZone = zoneRects.entries.firstOrNull { (_, r) ->
                                                                    r.inflate(16f).contains(dragFingerPos)
                                                                }?.key ?: DropBarZone.NONE
                                                                activeZone = hitZone

                                                                if (hitZone != DropBarZone.NONE) {
                                                                    hoverMergeKey = null
                                                                    hoverReorderIndex = -1
                                                                } else {
                                                                    var foundMerge: String? = null
                                                                    var foundReorder = -1
                                                                    for (other in entries) {
                                                                        if (other.stableKey == entry.stableKey) continue
                                                                        val r = slotRects[other.stableKey] ?: continue
                                                                        if (r.contains(dragFingerPos)) {
                                                                            val distToCenter = hypot(
                                                                                dragFingerPos.x - r.center.x,
                                                                                dragFingerPos.y - r.center.y
                                                                            )
                                                                            if (other is OsGridEntry.FolderEntry || distToCenter <= mergeRadiusPx) {
                                                                                foundMerge = other.stableKey
                                                                            } else if (other is OsGridEntry.AppEntry) {
                                                                                foundReorder = apps.indexOfFirst { it.packageName == other.app.packageName }
                                                                            }
                                                                            break
                                                                        }
                                                                    }
                                                                    hoverMergeKey = foundMerge
                                                                    hoverReorderIndex = foundReorder
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            val dragged = draggingApp
                                                            val moved = dragDistanceMoved
                                                            val targetMerge = hoverMergeKey
                                                            val targetIdx = hoverReorderIndex
                                                            val dropZone = activeZone

                                                            draggingApp = null
                                                            dragDistanceMoved = 0f
                                                            hoverMergeKey = null
                                                            hoverReorderIndex = -1
                                                            activeZone = DropBarZone.NONE
                                                            onDraggingChanged(false)

                                                            if (dragged != null) {
                                                                if (moved < dragThresholdPx) {
                                                                    onOpenAppMenu(dragged)
                                                                } else {
                                                                    when (dropZone) {
                                                                        DropBarZone.UNPIN -> onUnpinApp(dragged.packageName)
                                                                        DropBarZone.INFO -> onAppInfo(dragged.packageName)
                                                                        DropBarZone.UNINSTALL -> onUninstallApp(dragged.packageName)
                                                                        DropBarZone.NONE -> {
                                                                            if (targetMerge != null) {
                                                                                val matchedEntry = entries.firstOrNull { it.stableKey == targetMerge }
                                                                                when (matchedEntry) {
                                                                                    is OsGridEntry.FolderEntry -> {
                                                                                        onAddAppToExistingFolder(matchedEntry.folder, dragged.packageName)
                                                                                    }
                                                                                    is OsGridEntry.AppEntry -> {
                                                                                        onMergeIntoFolder(dragged.packageName, matchedEntry.app.packageName)
                                                                                    }
                                                                                    null -> Unit
                                                                                }
                                                                            } else if (targetIdx >= 0) {
                                                                                val currentList = apps.map { it.packageName }.toMutableList()
                                                                                val fromIdx = currentList.indexOf(dragged.packageName)
                                                                                if (fromIdx >= 0 && targetIdx in currentList.indices && fromIdx != targetIdx) {
                                                                                    val item = currentList.removeAt(fromIdx)
                                                                                    currentList.add(targetIdx, item)
                                                                                    onReorderApps(currentList)
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            draggingApp = null
                                                            dragDistanceMoved = 0f
                                                            hoverMergeKey = null
                                                            hoverReorderIndex = -1
                                                            activeZone = DropBarZone.NONE
                                                            onDraggingChanged(false)
                                                        }
                                                    )
                                                }
                                                .graphicsLayer {
                                                    alpha = if (isBeingDragged) 0.18f else 1f
                                                }
                                                .testTag("home_app_tile_${app.packageName}")
                                        ) {
                                            KiraOsAppTile(
                                                app = app,
                                                iconPackManager = iconPackManager,
                                                iconPackPkg = iconPackPkg,
                                                monochrome = monochrome,
                                                iconShape = iconShape,
                                                iconSize = iconSize,
                                                showLabel = effectiveShowLabel,
                                                onWallpaper = true,
                                                badgeCount = appBadge,
                                                isLocked = isLocked
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val floating = draggingApp
        if (isDragging && floating != null) {
            val halfIconPx = with(density) { (iconSize / 2f).toPx() }
            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .graphicsLayer {
                        translationX = dragFingerPos.x - halfIconPx
                        translationY = dragFingerPos.y - halfIconPx - 36f
                        scaleX = 1.14f
                        scaleY = 1.14f
                        shadowElevation = 18f
                    }
            ) {
                KiraAppIconGraphic(
                    app = floating,
                    iconPackManager = iconPackManager,
                    iconPackPkg = iconPackPkg,
                    monochrome = monochrome,
                    iconShape = iconShape,
                    size = iconSize
                )
            }
        }
    }
}

@Composable
private fun OsFolderGridTile(
    folder: AppFolder,
    allAppMap: Map<String, InstalledAppInfo>,
    badgeCount: Int,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    iconSize: Dp,
    showLabel: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewApps = remember(folder.packages, allAppMap) {
        folder.packages.mapNotNull { allAppMap[it] }.take(4)
    }
    val folderShape = RoundedCornerShape(28)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag("home_folder_tile_${folder.id}")
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (highlighted) {
                            Modifier
                                .clip(folderShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.42f))
                                .border(1.6.dp, MaterialTheme.colorScheme.primary, folderShape)
                        } else {
                            Modifier.liquidGlass(shape = folderShape, baseAlpha = (glassOpacity * 0.85f).coerceIn(0.20f, 0.55f), tint = Color.White)
                        }
                    )
                    .padding(6.dp)
            ) {
                val miniSize = (iconSize - 18.dp) / 2f
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        previewApps.getOrNull(0)?.let { app ->
                            KiraAppIconGraphic(app, iconPackManager, iconPackPkg, monochrome, iconShape, miniSize)
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                        previewApps.getOrNull(1)?.let { app ->
                            KiraAppIconGraphic(app, iconPackManager, iconPackPkg, monochrome, iconShape, miniSize)
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        previewApps.getOrNull(2)?.let { app ->
                            KiraAppIconGraphic(app, iconPackManager, iconPackPkg, monochrome, iconShape, miniSize)
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                        previewApps.getOrNull(3)?.let { app ->
                            KiraAppIconGraphic(app, iconPackManager, iconPackPkg, monochrome, iconShape, miniSize)
                        } ?: Spacer(modifier = Modifier.size(miniSize))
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
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.72f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f
                    )
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DropTargetPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    Surface(
        shape = pillShape,
        color = if (highlighted) highlightColor else Color.Black.copy(alpha = 0.56f),
        modifier = modifier
            .height(42.dp)
            .border(
                width = 1.dp,
                color = if (highlighted) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                shape = pillShape
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.onSurface else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) MaterialTheme.colorScheme.onSurface else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
