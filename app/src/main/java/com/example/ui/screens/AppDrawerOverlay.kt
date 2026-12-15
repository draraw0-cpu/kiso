package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.data.SpotlightEngine
import com.example.model.AppCategory
import com.example.model.AppCustomization
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.components.KiraOsAppTile
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSurface
import com.example.ui.theme.atelierTranslucentOverlayScrim
import kotlinx.coroutines.launch

private val DrawerCategories = listOf(
    AppCategory.ALL,
    AppCategory.GAMES,
    AppCategory.SOCIAL,
    AppCategory.ENTERTAINMENT,
    AppCategory.PRODUCTIVITY,
    AppCategory.UTILITIES
)

/**
 * Kira OS 8.0 — Translucent Optical App Drawer with true 1:1 Nested-Scroll Pull-to-Dismiss.
 * - Lets live Android 12+ GPU RenderEffect backdrop blur shine through naturally
 * - Pulling down when at grid top drags the drawer closed 1:1 with finger velocity
 * - Sleek custom OS search capsule + unified 4-mode material tokens + A-Z fast scrubber
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    apps: List<InstalledAppInfo>,
    suggestedApps: List<InstalledAppInfo>,
    appCustomizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    showBadges: Boolean,
    searchQuery: String,
    selectedCategory: AppCategory,
    gridColumns: Int,
    iconShape: IconShapeStyle,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onPullDismissDelta: (Float) -> Unit = {},
    onPullDismissEnd: (Float) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    val filteredApps = remember(apps, searchQuery, selectedCategory) {
        val byCat = if (selectedCategory == AppCategory.ALL) apps else apps.filter { it.category == selectedCategory }
        val q = searchQuery.trim()
        if (q.isEmpty()) byCat
        else {
            val normQ = SpotlightEngine.normalizeText(q)
            byCat.filter {
                SpotlightEngine.normalizeText(it.label).contains(normQ) ||
                    it.packageName.contains(normQ, ignoreCase = true)
            }
        }
    }

    val showSuggestionsRow = searchQuery.isBlank() && selectedCategory == AppCategory.ALL && suggestedApps.isNotEmpty()
    val headerOffset = if (showSuggestionsRow) 1 else 0

    val letterIndexMap = remember(filteredApps, headerOffset) {
        val map = LinkedHashMap<String, Int>()
        filteredApps.forEachIndexed { index, app ->
            val ch = SpotlightEngine.normalizeText(app.label).firstOrNull()?.uppercaseChar()
            val key = if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
            map.putIfAbsent(key, index + headerOffset)
        }
        map
    }
    val letters = remember(letterIndexMap) { letterIndexMap.keys.toList() }
    var scrubbingLetter by remember { mutableStateOf<String?>(null) }
    var scrubberHeightPx by remember { mutableFloatStateOf(1f) }
    var pullingDown by remember { mutableStateOf(false) }

    // 1:1 NestedScrollConnection: dragging down at scroll top smoothly pulls drawer closed with finger
    val pullDismissConnection = remember(gridState, onPullDismissDelta, onPullDismissEnd) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && pullingDown && available.y < 0f) {
                    onPullDismissDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !gridState.canScrollBackward) {
                    pullingDown = true
                    onPullDismissDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullingDown) {
                    pullingDown = false
                    onPullDismissEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullingDown) {
                    pullingDown = false
                    onPullDismissEnd(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val overlayBg = atelierTranslucentOverlayScrim(atelier)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(overlayBg)
            .nestedScroll(pullDismissConnection)
            .testTag("app_drawer_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Direct-manipulation drag handle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var lastVel = 0f
                            detectVerticalDragGestures(
                                onDragEnd = { onPullDismissEnd(lastVel) },
                                onDragCancel = { onPullDismissEnd(0f) },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    lastVel = dragAmount * 30f
                                    onPullDismissDelta(dragAmount)
                                }
                            )
                        }
                        .clickable(onClick = onDismiss)
                        .padding(top = 12.dp, bottom = 10.dp)
                        .testTag("drawer_close_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(atelier.inkPrimary.copy(alpha = 0.28f))
                    )
                }

                // Sleek OS-native translucent search capsule (replaces bulky M3 OutlinedTextField)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .height(48.dp)
                        .atelierSurface(
                            spec = atelier,
                            cornerRadiusDp = atelier.pillRadiusDp,
                            glassOpacity = 0.34f
                        )
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = atelier.inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Tìm trong ${apps.size} ứng dụng",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DmSansFontFamily),
                                color = atelier.inkMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DmSansFontFamily,
                                color = atelier.inkPrimary
                            ),
                            cursorBrush = SolidColor(atelier.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Xóa từ khóa",
                                tint = atelier.inkSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Clean single-row category pills
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DrawerCategories, key = { it.name }) { cat ->
                        val selected = cat == selectedCategory
                        val pillShape = RoundedCornerShape(atelier.pillRadiusDp.dp)
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(
                                    if (selected) atelier.inkPrimary
                                    else atelier.inkPrimary.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (selected) atelier.inkPrimary else atelier.hairline,
                                    shape = pillShape
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectCategory(cat)
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("drawer_cat_${cat.name}")
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) atelier.canvasBg else atelier.inkSecondary
                            )
                        }
                    }
                }

                // Smooth 120Hz App Grid with Smart Suggestions Header
                val cols = gridColumns.coerceIn(4, 5)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(start = 16.dp, end = 34.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showSuggestionsRow) {
                            item(
                                key = "smart_suggestions_header",
                                span = { GridItemSpan(cols) }
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .atelierSurface(
                                            spec = atelier,
                                            cornerRadiusDp = atelier.cardRadiusDp.coerceAtMost(24),
                                            glassOpacity = 0.28f
                                        )
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                        .testTag("drawer_smart_suggestions")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = atelier.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Gợi ý cho bạn",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = atelier.inkSecondary
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        suggestedApps.take(cols).forEach { app ->
                                            val custom = appCustomizations[app.packageName]
                                            val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                                            Box(
                                                contentAlignment = Alignment.TopCenter,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .combinedClickable(
                                                        onClick = { onLaunchApp(app) },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            onOpenAppMenu(app)
                                                        }
                                                    )
                                                    .testTag("drawer_suggested_${app.packageName}")
                                            ) {
                                                KiraOsAppTile(
                                                    app = app,
                                                    iconPackManager = iconPackManager,
                                                    iconPackPkg = iconPackPkg,
                                                    monochrome = monochromeIcons,
                                                    iconShape = iconShape,
                                                    iconSize = 50.dp,
                                                    showLabel = custom?.hideLabel != true,
                                                    onWallpaper = false,
                                                    badgeCount = badge,
                                                    isLocked = custom?.lockedWithPin == true
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = filteredApps,
                            key = { it.packageName },
                            contentType = { "drawer_app" }
                        ) { app ->
                            val custom = appCustomizations[app.packageName]
                            val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenAppMenu(app)
                                        }
                                    )
                                    .testTag("drawer_app_${app.packageName}")
                            ) {
                                KiraOsAppTile(
                                    app = app,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = iconPackPkg,
                                    monochrome = monochromeIcons,
                                    iconShape = iconShape,
                                    iconSize = 54.dp,
                                    showLabel = custom?.hideLabel != true,
                                    onWallpaper = false,
                                    badgeCount = badge,
                                    isLocked = custom?.lockedWithPin == true
                                )
                            }
                        }
                    }

                    // Tactile A-Z Fast Scrubber
                    if (letters.size >= 4) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight(0.82f)
                                .padding(end = 4.dp)
                                .width(22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (scrubbingLetter != null) atelier.surfaceElevated.copy(alpha = 0.85f)
                                    else Color.Transparent
                                )
                                .onSizeChanged { scrubberHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(letters) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset ->
                                            val idx = ((offset.y / scrubberHeightPx) * letters.size)
                                                .toInt()
                                                .coerceIn(0, letters.lastIndex)
                                            val letter = letters[idx]
                                            scrubbingLetter = letter
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            letterIndexMap[letter]?.let { targetIdx ->
                                                scope.launch { gridState.scrollToItem(targetIdx) }
                                            }
                                        },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            val idx = ((change.position.y / scrubberHeightPx) * letters.size)
                                                .toInt()
                                                .coerceIn(0, letters.lastIndex)
                                            val letter = letters[idx]
                                            if (letter != scrubbingLetter) {
                                                scrubbingLetter = letter
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                letterIndexMap[letter]?.let { targetIdx ->
                                                    scope.launch { gridState.scrollToItem(targetIdx) }
                                                }
                                            }
                                        },
                                        onDragEnd = { scrubbingLetter = null },
                                        onDragCancel = { scrubbingLetter = null }
                                    )
                                }
                                .testTag("drawer_az_scrubber")
                        ) {
                            letters.forEach { letter ->
                                val active = letter == scrubbingLetter
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (active) 11.5.sp else 9.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) atelier.accent else atelier.inkMuted
                                )
                            }
                        }
                    }

                    // Floating letter bubble while scrubbing
                    scrubbingLetter?.let { active ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp)
                                .atelierSurface(
                                    spec = atelier,
                                    cornerRadiusDp = 34,
                                    glassOpacity = 0.72f,
                                    elevated = true
                                )
                        ) {
                            Text(
                                text = active,
                                style = MaterialTheme.typography.headlineLarge,
                                color = atelier.accent
                            )
                        }
                    }
                }
            }
        }
    }
}
