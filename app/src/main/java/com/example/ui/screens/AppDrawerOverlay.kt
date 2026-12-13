package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppCategory
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.ui.components.AppIconTile
import kotlinx.coroutines.launch

@Composable
fun AppDrawerOverlay(
    config: LauncherConfig,
    visibleApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onPinToHome: (String) -> Unit,
    onToggleDock: (String) -> Unit,
    onHideInVault: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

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
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = modifier
            .fillMaxSize()
            .testTag("app_drawer_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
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
                Spacer(modifier = Modifier.width(6.dp))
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

            // Auto-Categorized Material 3 Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(AppCategory.entries) { category ->
                    val count = if (category == AppCategory.ALL) visibleApps.size
                    else visibleApps.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = {
                            Text("${category.displayName} ($count)")
                        },
                        modifier = Modifier.testTag("drawer_cat_${category.name}")
                    )
                }
            }

            // App Grid + A-Z Fast Index Rail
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            AppIconTile(
                                app = app,
                                iconShape = config.resolvedIconShape(),
                                iconSize = 54.dp,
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

                // Compact A-Z Quick Jump Sidebar
                if (alphabet.size > 3) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 6.dp, top = 8.dp, bottom = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.75f))
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        alphabet.take(22).forEach { letter ->
                            Text(
                                text = letter.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val idx = filteredApps.indexOfFirst {
                                            (it.label.firstOrNull()?.uppercaseChar() ?: '#') == letter
                                        }
                                        if (idx >= 0) {
                                            scope.launch { gridState.animateScrollToItem(idx) }
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    DrawerActionItem(Icons.Rounded.Lock, "Ẩn vào Két riêng tư") {
                        onHideInVault(app.packageName)
                        selectedApp = null
                    }
                    DrawerActionItem(Icons.Rounded.Info, "Thông tin ứng dụng") {
                        onOpenAppInfo(app.packageName)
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
