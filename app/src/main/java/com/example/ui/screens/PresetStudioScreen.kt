package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.LauncherConfig
import com.example.model.ThemeStyle
import com.example.model.UserPreset
import com.example.model.safeEnumValueOf
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.colorSchemeForStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetStudioScreen(
    config: LauncherConfig,
    userPresets: List<UserPreset>,
    onApplyBuiltIn: (BuiltInPreset) -> Unit,
    onApplyUserPreset: (UserPreset) -> Unit,
    onSaveCustomPreset: (String, String) -> Unit,
    onDeleteUserPreset: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    var showSaveDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("preset_studio_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Studio Preset 1 Chạm", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Đổi toàn bộ giao diện, hình nền, icon & widget tức thì",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("preset_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showSaveDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Lưu Setup hiện tại") },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("save_custom_preset_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (userPresets.isNotEmpty()) {
                item("user_header") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Preset Đám Mây Của Bạn (${userPresets.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                items(userPresets, key = { it.id }) { preset ->
                    val active = config.activePresetId == preset.id
                    val previewTheme = colorSchemeForStyle(
                        safeEnumValueOf(preset.themeStyle, ThemeStyle.SAKURA),
                        preset.darkMode == "DARK"
                    )
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.large
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            ) {
                                WallpaperBackdrop(wallpaperId = preset.wallpaperId, customWallpaperUri = "")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                if (preset.tagline.isNotBlank()) {
                                    Text(
                                        preset.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    ColorDot(previewTheme.primary)
                                    ColorDot(previewTheme.secondary)
                                    ColorDot(previewTheme.tertiary)
                                    Text(
                                        " • ${preset.gridColumns}×${preset.gridRows}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteUserPreset(preset.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa preset")
                            }
                            FilledTonalButton(onClick = { onApplyUserPreset(preset) }) {
                                Text(if (active) "Đang dùng" else "Áp dụng")
                            }
                        }
                    }
                }
            }

            item("builtin_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bộ Sưu Tập Preset Độc Quyền (6 Styles)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items(BuiltInPresets.all, key = { it.id }) { preset ->
                BuiltInPresetCard(
                    preset = preset,
                    isActive = config.activePresetId == preset.id,
                    onApply = { onApplyBuiltIn(preset) }
                )
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        var tagline by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Lưu Preset Lên Đám Mây") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 48) name = it },
                        label = { Text("Tên Preset (vd: Anime Chill Đêm)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_preset_name_input")
                    )
                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { if (it.length <= 100) tagline = it },
                        label = { Text("Mô tả ngắn (tùy chọn)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveCustomPreset(name.trim(), tagline.trim())
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_preset_btn")
                ) {
                    Text("Lưu đám mây")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun BuiltInPresetCard(
    preset: BuiltInPreset,
    isActive: Boolean,
    onApply: () -> Unit
) {
    val previewColors = colorSchemeForStyle(preset.themeStyle, preset.darkMode.name == "DARK")
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActive) 2.2.dp else 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
            .testTag("preset_card_${preset.id}")
    ) {
        Column {
            // Visual Banner Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                WallpaperBackdrop(wallpaperId = preset.wallpaperId, customWallpaperUri = "")

                // Mini Mock Clock & Swatch Preview overlay
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = previewColors.surfaceContainerHigh.copy(alpha = 0.90f)
                    ) {
                        Text(
                            text = preset.badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = previewColors.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = previewColors.surfaceContainer.copy(alpha = 0.88f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ColorDot(previewColors.primary)
                            ColorDot(previewColors.secondary)
                            ColorDot(previewColors.tertiary)
                        }
                    }
                }
            }

            // Preset Details & 1-Tap Apply Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = preset.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${preset.gridColumns}×${preset.gridRows} • ${preset.iconShape.displayName} • ${preset.enabledWidgets.size} Widget",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                if (isActive) {
                    FilledTonalButton(onClick = onApply, modifier = Modifier.testTag("apply_preset_${preset.id}")) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đang dùng")
                    }
                } else {
                    Button(onClick = onApply, modifier = Modifier.testTag("apply_preset_${preset.id}")) {
                        Text("Áp dụng")
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
    )
}
