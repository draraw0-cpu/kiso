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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.data.SpotlightEngine
import com.example.model.AppCategory
import com.example.model.AppCustomization
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.components.KiraOsAppTile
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
 * 120Hz Zero-Flicker OS App Drawer (Kira 5.0):
 * - Smart Contextual Suggestions row ("Gợi ý lúc này") based on time-of-day, frequency & recency
 * - Live notification unread badges & PIN lock indicators
 * - Category filter pills + instant diacritic-insensitive search + tactile A-Z fast scrubber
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = modifier
            .fillMaxSize()
            .testTag("app_drawer_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Drag handle & close cue
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDismiss)
                        .padding(top = 10.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                }

                // Clean search bar row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Tìm trong ${apps.size} ứng dụng…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa từ khóa")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_search_input")
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .testTag("drawer_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Đóng ngăn ứng dụng"
                        )
                    }
                }

                // Compact single-row category pills
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DrawerCategories, key = { it.name }) { cat ->
                        val selected = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectCategory(cat) }
                                .testTag("drawer_cat_${cat.name}")
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Smooth 120Hz App Grid with Smart Contextual Suggestions Header
                val cols = gridColumns.coerceIn(4, 5)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(start = 14.dp, end = 34.dp, top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showSuggestionsRow) {
                            item(
                                key = "smart_suggestions_header",
                                span = { GridItemSpan(cols) }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            RoundedCornerShape(22.dp)
                                        )
                                        .testTag("drawer_smart_suggestions")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Gợi ý lúc này",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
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
                                                        iconSize = 48.dp,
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
                                    iconSize = 52.dp,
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
                                .fillMaxHeight(0.84f)
                                .padding(end = 4.dp)
                                .width(24.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (scrubbingLetter != null) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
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
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Floating letter bubble while scrubbing
                    scrubbingLetter?.let { active ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = active,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
