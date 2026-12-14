package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.ui.components.AppIconTile
import kotlinx.coroutines.launch

@Composable
fun AppDrawerOverlay(
    config: LauncherConfig,
    visibleApps: List<InstalledAppInfo>,
    recentApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onPinToHome: (String) -> Unit,
    onToggleDock: (String) -> Unit,
    onAddToGameSpace: (String) -> Unit,
    onHideInVault: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var scrubbedLetter by remember { mutableStateOf<Char?>(null) }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val categoryCounts = remember(visibleApps) {
        AppCategory.entries.associateWith { cat ->
            if (cat == AppCategory.ALL) visibleApps.size
            else visibleApps.count { it.category == cat }
        }
    }

    val filteredApps by remember(visibleApps, searchQuery, selectedCategory) {
        derivedStateOf {
            visibleApps.filter { app ->
                val catOk = selectedCategory == AppCategory.ALL || app.category == selectedCategory
                val queryOk = searchQuery.isBlank() ||
                    app.label.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true)
                catOk && queryOk
            }
        }
    }

    val alphabet = remember(filteredApps) {
        filteredApps.map { it.label.firstOrNull()?.uppercaseChar() ?: '#' }
            .distinct()
            .sorted()
            .take(24)
    }

    val iconShape = remember(config.iconShape) { config.resolvedIconShape() }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = modifier
            .fillMaxSize()
            .testTag("app_drawer_overlay")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Sleek swipe-down grab handle pill
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var dragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onDragEnd = {
                                    if (dragY > 80f) onDismiss()
                                    dragY = 0f
                                }
                            ) { _, delta -> dragY += delta }
                        }
                        .padding(top = 8.dp, bottom = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 42.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                    )
                }

                // Header + Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Tìm trong ${visibleApps.size} ứng dụng…") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_search_input")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onOpenGameSpace, modifier = Modifier.testTag("drawer_gamespace_btn")) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = "Không gian Trò chơi", tint = MaterialTheme.colorScheme.tertiary)
                    }
                    IconButton(onClick = onOpenVault, modifier = Modifier.testTag("drawer_vault_btn")) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Mở Két riêng tư", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onOpenCustomizer, modifier = Modifier.testTag("drawer_settings_btn")) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Cài đặt", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("drawer_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng ngăn kéo")
                    }
                }

                // Compact Recent Apps Strip
                if (recentApps.isNotEmpty() && searchQuery.isBlank() && selectedCategory == AppCategory.ALL) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mở gần đây",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentApps, key = { "recent_${it.packageName}" }) { app ->
                                    AppIconTile(
                                        app = app,
                                        iconShape = iconShape,
                                        iconSize = 44.dp,
                                        showLabel = true,
                                        onLightWallpaperLabelShadow = false,
                                        onClick = {
                                            onLaunchApp(app.packageName)
                                            onDismiss()
                                        },
                                        onLongClick = { selectedApp = app },
                                        modifier = Modifier.width(64.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Auto-Categorized Material 3 Filter Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    items(AppCategory.entries) { category ->
                        val count = categoryCounts[category] ?: 0
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text("${category.displayName} ($count)") },
                            modifier = Modifier.testTag("drawer_cat_${category.name}")
                        )
                    }
                }

                // App Grid + Interactive Drag-to-Scrub A-Z Index Rail
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Không tìm thấy ứng dụng phù hợp",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(config.gridColumns.coerceIn(4, 5)),
                            contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = iconShape,
                                    iconSize = 52.dp,
                                    showLabel = true,
                                    onLightWallpaperLabelShadow = false,
                                    onClick = {
                                        onLaunchApp(app.packageName)
                                        onDismiss()
                                    },
                                    onLongClick = { selectedApp = app }
                                )
                            }
                        }
                    }

                    // Smooth Thumb-Scrub A-Z Index Rail
                    if (alphabet.size > 3) {
                        var railHeightPx by remember { mutableIntStateOf(1) }
                        fun jumpToY(yPx: Float) {
                            val ratio = (yPx / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                            val letterIdx = (ratio * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                            val letter = alphabet[letterIdx]
                            if (scrubbedLetter != letter) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                scrubbedLetter = letter
                                val appIdx = filteredApps.indexOfFirst {
                                    (it.label.firstOrNull()?.uppercaseChar() ?: '#') == letter
                                }
                                if (appIdx >= 0) {
                                    scope.launch { gridState.scrollToItem(appIdx) }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(end = 6.dp, top = 8.dp, bottom = 16.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.80f))
                                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                                .pointerInput(alphabet, filteredApps) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset -> jumpToY(offset.y) },
                                        onDragEnd = { scrubbedLetter = null },
                                        onDragCancel = { scrubbedLetter = null }
                                    ) { change, _ ->
                                        change.consume()
                                        jumpToY(change.position.y)
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            alphabet.forEach { letter ->
                                val isActive = scrubbedLetter == letter
                                Text(
                                    text = letter.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable {
                                            val idx = filteredApps.indexOfFirst {
                                                (it.label.firstOrNull()?.uppercaseChar() ?: '#') == letter
                                            }
                                            if (idx >= 0) {
                                                scope.launch { gridState.scrollToItem(idx) }
                                            }
                                        }
                                        .padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bold Floating Letter Preview Bubble while dragging A-Z rail
            scrubbedLetter?.let { letter ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = letter.toString(),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DrawerActionItem(Icons.Rounded.Home, "Ghim ra màn hình chính") {
                        onPinToHome(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(
                        Icons.Rounded.PushPin,
                        if (app.packageName in config.dockPackages) "Gỡ khỏi thanh Dock" else "Thêm vào thanh Dock nổi"
                    ) {
                        onToggleDock(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(Icons.Rounded.SportsEsports, "Thêm vào Không gian Trò chơi") {
                        onAddToGameSpace(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(Icons.Rounded.Lock, "Ẩn vào Két riêng tư") {
                        onHideInVault(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(Icons.Rounded.Info, "Thông tin ứng dụng") {
                        onOpenAppInfo(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(
                        icon = Icons.Rounded.DeleteForever,
                        label = "Gỡ cài đặt ứng dụng",
                        tint = MaterialTheme.colorScheme.error
                    ) {
                        onUninstallApp(app.packageName)
                        selectedApp = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun DrawerActionItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
