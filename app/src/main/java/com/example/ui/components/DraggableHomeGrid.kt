package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.shapeForIconStyle
import kotlin.math.hypot

enum class TopDropAction {
    UNPIN,
    APP_INFO,
    UNINSTALL
}

/**
 * Shared state holder connecting the Hero Home grid with the full-screen floating drag overlay
 * and the top drop-action bar (Unpin / App Info / Uninstall).
 */
class HomeDragController {
    var draggedApp by mutableStateOf<InstalledAppInfo?>(null)
    var pointerRootOffset by mutableStateOf(Offset.Zero)
    var totalDragDistance by mutableStateOf(0f)
    var mergeTargetPkg by mutableStateOf<String?>(null)
    var hoveredDropAction by mutableStateOf<TopDropAction?>(null)

    val topActionBounds = mutableStateMapOf<TopDropAction, Rect>()
    val isDragging: Boolean get() = draggedApp != null

    fun reset() {
        draggedApp = null
        pointerRootOffset = Offset.Zero
        totalDragDistance = 0f
        mergeTargetPkg = null
        hoveredDropAction = null
    }
}

/**
 * True native-feel Direct Drag-and-Drop Home Grid:
 * - Long-press any icon -> haptic lift into floating GPU overlay.
 * - Drag across cells -> live instant reorder with micro-haptics.
 * - Hover directly over another icon's center -> glowing Folder Merge halo; release to create folder!
 * - Drag to top bar -> Unpin / App Info / Uninstall directly.
 * - Long-press & release without moving -> opens quick contextual app sheet.
 */
@Composable
fun DraggableHomeAppGrid(
    apps: List<InstalledAppInfo>,
    columns: Int,
    iconShape: IconShapeStyle,
    iconSize: Dp,
    showLabels: Boolean,
    dragController: HomeDragController,
    onLaunchApp: (String) -> Unit,
    onQuickMenuApp: (InstalledAppInfo) -> Unit,
    onReorderCommitted: (List<String>) -> Unit,
    onMergeIntoFolder: (sourcePkg: String, targetPkg: String) -> Unit,
    onDropAction: (TopDropAction, InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var workingApps by remember { mutableStateOf(apps) }

    // Keep working list synced when not actively dragging
    LaunchedEffect(apps, dragController.isDragging) {
        if (!dragController.isDragging) {
            workingApps = apps
        }
    }

    val cellBounds = remember { mutableStateMapOf<String, Rect>() }
    var mergeHoldCounter by remember { mutableIntStateOf(0) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("draggable_home_grid")
    ) {
        workingApps.chunked(columns.coerceIn(4, 5)).forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowApps.forEach { app ->
                    val isBeingDragged = dragController.draggedApp?.packageName == app.packageName
                    val isMergeTarget = dragController.mergeTargetPkg == app.packageName
                    val targetScale by animateFloatAsState(
                        targetValue = when {
                            isMergeTarget -> 1.12f
                            isBeingDragged -> 0.88f
                            else -> 1f
                        },
                        label = "cell_drag_scale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                cellBounds[app.packageName] = coords.boundsInRoot()
                            }
                            .graphicsLayer {
                                scaleX = targetScale
                                scaleY = targetScale
                                alpha = if (isBeingDragged) 0.22f else 1f
                            }
                            .let { mod ->
                                if (isMergeTarget) {
                                    mod
                                        .clip(RoundedCornerShape(20.dp))
                                        .border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                                } else mod
                            }
                            .pointerInput(app.packageName) {
                                detectTapGestures(
                                    onTap = { onLaunchApp(app.packageName) }
                                )
                            }
                            .pointerInput(app.packageName) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { localOffset ->
                                        val rect = cellBounds[app.packageName]
                                        val rootPos = if (rect != null) {
                                            Offset(rect.left + localOffset.x, rect.top + localOffset.y)
                                        } else localOffset
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragController.draggedApp = app
                                        dragController.pointerRootOffset = rootPos
                                        dragController.totalDragDistance = 0f
                                        dragController.mergeTargetPkg = null
                                        dragController.hoveredDropAction = null
                                        mergeHoldCounter = 0
                                    },
                                    onDragCancel = {
                                        dragController.reset()
                                    },
                                    onDragEnd = {
                                        val dragged = dragController.draggedApp
                                        val hoveredAction = dragController.hoveredDropAction
                                        val mergePkg = dragController.mergeTargetPkg
                                        val movedDist = dragController.totalDragDistance
                                        dragController.reset()

                                        if (dragged != null) {
                                            when {
                                                hoveredAction != null -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onDropAction(hoveredAction, dragged)
                                                }
                                                mergePkg != null && mergePkg != dragged.packageName -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onMergeIntoFolder(dragged.packageName, mergePkg)
                                                }
                                                movedDist < 22f -> {
                                                    // Long-press without drag -> show quick app menu!
                                                    onQuickMenuApp(dragged)
                                                }
                                                else -> {
                                                    val newOrder = workingApps.map { it.packageName }
                                                    if (newOrder != apps.map { it.packageName }) {
                                                        onReorderCommitted(newOrder)
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val nextPos = dragController.pointerRootOffset + dragAmount
                                        dragController.pointerRootOffset = nextPos
                                        dragController.totalDragDistance += hypot(dragAmount.x, dragAmount.y)

                                        // 1. Check Top Drop Action Bar hit
                                        val hitAction = dragController.topActionBounds.entries
                                            .firstOrNull { (_, r) -> r.inflate(22f).contains(nextPos) }
                                            ?.key
                                        if (hitAction != dragController.hoveredDropAction) {
                                            if (hitAction != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            dragController.hoveredDropAction = hitAction
                                        }
                                        if (hitAction != null) {
                                            dragController.mergeTargetPkg = null
                                            return@detectDragGesturesAfterLongPress
                                        }

                                        // 2. Check grid cells for Folder Merge (center core) vs Live Reorder (outer cell)
                                        val draggedPkg = dragController.draggedApp?.packageName ?: return@detectDragGesturesAfterLongPress
                                        val hitEntry = cellBounds.entries.firstOrNull { (pkg, rect) ->
                                            pkg != draggedPkg && rect.contains(nextPos)
                                        }

                                        if (hitEntry != null) {
                                            val (targetPkg, rect) = hitEntry
                                            val centerDist = hypot(
                                                nextPos.x - rect.center.x,
                                                nextPos.y - rect.center.y
                                            )
                                            val mergeRadius = minOf(rect.width, rect.height) * 0.30f

                                            if (centerDist <= mergeRadius) {
                                                mergeHoldCounter++
                                                if (mergeHoldCounter >= 3) {
                                                    if (dragController.mergeTargetPkg != targetPkg) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        dragController.mergeTargetPkg = targetPkg
                                                    }
                                                }
                                            } else {
                                                mergeHoldCounter = 0
                                                dragController.mergeTargetPkg = null
                                                val fromIdx = workingApps.indexOfFirst { it.packageName == draggedPkg }
                                                val toIdx = workingApps.indexOfFirst { it.packageName == targetPkg }
                                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                                    val mutable = workingApps.toMutableList()
                                                    val moved = mutable.removeAt(fromIdx)
                                                    mutable.add(toIdx, moved)
                                                    workingApps = mutable
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        } else {
                                            mergeHoldCounter = 0
                                            dragController.mergeTargetPkg = null
                                        }
                                    }
                                )
                            }
                    ) {
                        AppIconTile(
                            app = app,
                            iconShape = iconShape,
                            iconSize = iconSize,
                            showLabel = showLabels,
                            onClick = {},
                            onLongClick = {},
                            enableClicks = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                repeat((columns.coerceIn(4, 5) - rowApps.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Full-screen overlay rendering the top Drop-Action Bar (Unpin / App Info / Uninstall)
 * and the GPU-accelerated floating dragged icon + Folder Merge badge.
 */
@Composable
fun HomeDragFloatingOverlay(
    dragController: HomeDragController,
    iconShape: IconShapeStyle,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val draggedApp = dragController.draggedApp
    val shape = remember(iconShape) { shapeForIconStyle(iconShape) }

    Box(modifier = modifier.fillMaxSize()) {
        // Top Drop-Zone Action Bar
        AnimatedVisibility(
            visible = draggedApp != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 16.dp, end = 16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xE8131624),
                    tonalElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                        .testTag("drag_top_drop_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DropTargetPill(
                            action = TopDropAction.UNPIN,
                            icon = Icons.Rounded.RemoveCircleOutline,
                            label = "Gỡ ghim",
                            activeColor = MaterialTheme.colorScheme.secondary,
                            dragController = dragController,
                            modifier = Modifier.weight(1f)
                        )
                        DropTargetPill(
                            action = TopDropAction.APP_INFO,
                            icon = Icons.Rounded.Info,
                            label = "Thông tin",
                            activeColor = MaterialTheme.colorScheme.primary,
                            dragController = dragController,
                            modifier = Modifier.weight(1f)
                        )
                        DropTargetPill(
                            action = TopDropAction.UNINSTALL,
                            icon = Icons.Rounded.DeleteForever,
                            label = "Gỡ cài đặt",
                            activeColor = MaterialTheme.colorScheme.error,
                            dragController = dragController,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (dragController.mergeTargetPkg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Thả tay để gộp thành Thư mục",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        // Floating GPU-Positioned Icon Following Finger at 120Hz
        if (draggedApp != null) {
            val pos = dragController.pointerRootOffset
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .graphicsLayer {
                        val half = (iconSize.toPx() * 1.15f) / 2f
                        translationX = pos.x - half
                        translationY = pos.y - half - 28f
                        scaleX = 1.15f
                        scaleY = 1.15f
                        shadowElevation = 24f
                    }
                    .size(iconSize)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(2.dp, Color.White.copy(alpha = 0.72f), shape)
            ) {
                KiraAppIconImage(
                    app = draggedApp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun DropTargetPill(
    action: TopDropAction,
    icon: ImageVector,
    label: String,
    activeColor: Color,
    dragController: HomeDragController,
    modifier: Modifier = Modifier
) {
    val isHovered = dragController.hoveredDropAction == action
    val scale by animateFloatAsState(if (isHovered) 1.07f else 1f, label = "drop_pill_scale")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .onGloballyPositioned { coords ->
                dragController.topActionBounds[action] = coords.boundsInRoot()
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(if (isHovered) activeColor.copy(alpha = 0.28f) else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isHovered) activeColor else Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isHovered) FontWeight.Bold else FontWeight.Medium,
            color = if (isHovered) activeColor else Color.White.copy(alpha = 0.90f),
            maxLines = 1
        )
    }
}
