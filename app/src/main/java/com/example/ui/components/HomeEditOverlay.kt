package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BuiltInWidgetType
import com.example.model.KiraVisualSkin

/**
 * Kira OS Launcher 6.0 — Long-Press Empty Wallpaper Edit Bar & Built-In Flagship Widget Gallery.
 * Replaces cluttered permanent home screen buttons with a native HyperOS/iOS-grade bottom editor bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeEditOverlay(
    currentSkin: KiraVisualSkin,
    glassOpacity: Float,
    onSelectSkin: (KiraVisualSkin) -> Unit,
    onAddBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onAddAndroidSystemWidget: () -> Unit,
    onResetDefaultLayout: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenStudio: () -> Unit,
    onTriggerAiOrganize: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    var showWidgetGallery by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .liquidGlass(RoundedCornerShape(30.dp), baseAlpha = (glassOpacity + 0.24f).coerceAtMost(0.80f))
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("home_edit_bar")
    ) {
        // Header + Done button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "Chỉnh sửa Màn hình chính",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "Nhấn giữ kéo ô bất kỳ • Đổi Skin tức thì",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .testTag("home_edit_done_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Xong",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Xong",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Instant 4-Skin Flagship Switcher Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(KiraVisualSkin.entries, key = { it.name }) { skin ->
                val selected = skin == currentSkin
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) Color.White
                            else Color.White.copy(alpha = 0.14f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onSelectSkin(skin) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("edit_skin_${skin.name}")
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = skin.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFF0F172A) else Color.White
                    )
                }
            }
        }

        // 5 Clean OS Action Buttons (48dp+ height)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EditActionTile(
                icon = Icons.Rounded.Widgets,
                label = "Widget",
                onClick = { showWidgetGallery = true },
                testTag = "home_edit_widgets_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.AutoAwesome,
                label = "AI Xếp",
                onClick = {
                    onDismiss()
                    onTriggerAiOrganize()
                },
                testTag = "home_edit_ai_organize_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.Wallpaper,
                label = "Hình nền",
                onClick = {
                    onDismiss()
                    onOpenWallpaperPicker()
                },
                testTag = "home_edit_wallpaper_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.GridView,
                label = "Trang",
                onClick = {
                    onDismiss()
                    onOpenPageManager()
                },
                testTag = "home_edit_pages_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.Tune,
                label = "Cài đặt",
                onClick = {
                    onDismiss()
                    onOpenStudio()
                },
                testTag = "home_edit_studio_btn",
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Built-In Flagship Widget Gallery + System Widgets Bottom Sheet
    if (showWidgetGallery) {
        ModalBottomSheet(
            onDismissRequest = { showWidgetGallery = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Kho Widget Kira 6.5",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Chạm để thêm trực tiếp lên lưới tự do (tự thích ứng theo Skin ${currentSkin.displayName}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(BuiltInWidgetType.entries, key = { it.name }) { widgetType ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    onAddBuiltInWidget(widgetType)
                                    showWidgetGallery = false
                                }
                                .testTag("gallery_add_${widgetType.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Icon(
                                        imageVector = iconForBuiltInWidget(widgetType),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = widgetType.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "${widgetType.defaultColSpan}×${widgetType.defaultRowSpan}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = widgetType.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Thêm Widget",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "gallery_system_actions") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    showWidgetGallery = false
                                    onDismiss()
                                    onAddAndroidSystemWidget()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gallery_add_system_widget_btn")
                            ) {
                                Text("Widget Hệ thống", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onResetDefaultLayout()
                                    showWidgetGallery = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gallery_reset_grid_btn")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lưới chuẩn", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun iconForBuiltInWidget(type: BuiltInWidgetType): ImageVector = when (type) {
    BuiltInWidgetType.CLOCK_HERO -> Icons.Rounded.Schedule
    BuiltInWidgetType.BATTERY_RING -> Icons.Rounded.BatteryChargingFull
    BuiltInWidgetType.LIVE_MEDIA -> Icons.Rounded.MusicNote
    BuiltInWidgetType.QUICK_NOTES -> Icons.Rounded.EditNote
    BuiltInWidgetType.GAME_STRIP -> Icons.Rounded.SportsEsports
    BuiltInWidgetType.CALENDAR_COUNTDOWN -> Icons.Rounded.CalendarMonth
    BuiltInWidgetType.WORLD_CLOCK_FOCUS -> Icons.Rounded.Public
    BuiltInWidgetType.QUICK_TOGGLES -> Icons.Rounded.FlashOn
}
