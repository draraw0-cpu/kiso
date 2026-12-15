package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInWidgetType
import com.example.model.KiraVisualSkin
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSpecFor
import com.example.ui.theme.atelierSurface

/**
 * Kira OS 8.0 — Long-Press Home Edit Bar, 12-Wallpaper Curated Gallery & Widget Picker.
 * Authentic Vietnamese OS copywriting with seamless 4-mode material adaptation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeEditOverlay(
    currentSkin: KiraVisualSkin,
    currentWallpaperId: String = "",
    glassOpacity: Float,
    onSelectSkin: (KiraVisualSkin) -> Unit,
    onSelectWallpaper: (String) -> Unit = {},
    onPickCustomWallpaper: () -> Unit = {},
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

    val atelier = LocalKiraAtelier.current
    val haptic = LocalHapticFeedback.current
    var showWidgetGallery by remember { mutableStateOf(false) }
    var showWallpaperGallery by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .atelierSurface(
                spec = atelier,
                cornerRadiusDp = atelier.dockRadiusDp,
                glassOpacity = (glassOpacity + 0.22f).coerceAtMost(0.84f),
                elevated = true
            )
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag("home_edit_bar")
    ) {
        // Header + Done pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "Tùy chỉnh màn hình chính",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = DmSansFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = atelier.inkPrimary
                )
                Text(
                    text = "Nhấn giữ biểu tượng để di chuyển hoặc gom thư mục",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkMuted
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(atelier.pillRadiusDp.dp))
                    .background(atelier.accent)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("home_edit_done_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Xong",
                        tint = atelier.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Xong",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = atelier.onAccent
                    )
                }
            }
        }

        // Instant 4-Mode Switcher
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            val ordered = listOf(
                KiraVisualSkin.CYBER_MONO,
                KiraVisualSkin.LIQUID_GLASS,
                KiraVisualSkin.MATERIAL_PURE,
                KiraVisualSkin.NIAGARA_FLOW
            )
            items(ordered, key = { it.name }) { skin ->
                val modeSpec = atelierSpecFor(skin)
                val selected = skin == currentSkin
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(atelier.pillRadiusDp.dp))
                        .background(
                            if (selected) atelier.inkPrimary
                            else atelier.inkPrimary.copy(alpha = 0.07f)
                        )
                        .border(
                            width = 0.85.dp,
                            color = if (selected) atelier.inkPrimary else atelier.hairline,
                            shape = RoundedCornerShape(atelier.pillRadiusDp.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectSkin(skin)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("edit_skin_${skin.name}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(modeSpec.accent)
                    )
                    Text(
                        text = skin.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) atelier.canvasBg else atelier.inkPrimary
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.75.dp, color = atelier.hairline)

        // 5 Core OS Action Keys
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EditActionTile(
                icon = Icons.Rounded.Wallpaper,
                label = "Hình nền",
                onClick = { showWallpaperGallery = true },
                testTag = "home_edit_wallpaper_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.Widgets,
                label = "Tiện ích",
                onClick = { showWidgetGallery = true },
                testTag = "home_edit_widgets_btn",
                modifier = Modifier.weight(1f)
            )
            EditActionTile(
                icon = Icons.Rounded.AutoAwesome,
                label = "AI xếp",
                onClick = {
                    onDismiss()
                    onTriggerAiOrganize()
                },
                testTag = "home_edit_ai_organize_btn",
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

    // 12-Artwork Curated Wallpaper Gallery Sheet
    if (showWallpaperGallery) {
        ModalBottomSheet(
            onDismissRequest = { showWallpaperGallery = false },
            containerColor = atelier.surfacePrimary,
            contentColor = atelier.inkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text(
                    text = "Kho hình nền tuyển chọn",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DmSansFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = atelier.inkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "12 tác phẩm tự động cân chỉnh màu chữ và thanh trạng thái.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Quick actions: Photo Picker & Live System Wallpaper
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(atelier.surfaceElevated)
                            .border(0.85.dp, atelier.hairline, RoundedCornerShape(14.dp))
                            .clickable {
                                showWallpaperGallery = false
                                onPickCustomWallpaper()
                            }
                            .padding(vertical = 11.dp, horizontal = 10.dp)
                            .testTag("wallpaper_gallery_pick_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = atelier.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ảnh trong máy",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                            fontWeight = FontWeight.Medium,
                            color = atelier.inkPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (currentWallpaperId == "system") atelier.accent.copy(alpha = 0.16f)
                                else atelier.surfaceElevated
                            )
                            .border(
                                0.85.dp,
                                if (currentWallpaperId == "system") atelier.accent else atelier.hairline,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelectWallpaper("system")
                                onOpenWallpaperPicker()
                                showWallpaperGallery = false
                            }
                            .padding(vertical = 11.dp, horizontal = 10.dp)
                            .testTag("wallpaper_gallery_system_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = atelier.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nền hệ thống",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                            fontWeight = FontWeight.Medium,
                            color = atelier.inkPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    items(CuratedWallpaperCatalog, key = { it.id }) { item ->
                        val isSelected = currentWallpaperId == item.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.62f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (isSelected) 2.2.dp else 0.75.dp,
                                    color = if (isSelected) atelier.accent else atelier.hairline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectWallpaper(item.id)
                                }
                                .testTag("wallpaper_thumb_${item.id}")
                        ) {
                            Image(
                                painter = painterResource(item.drawableRes),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.55f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                            )
                            if (isSelected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(atelier.accent)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Đang chọn",
                                        tint = atelier.onAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = DmSansFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.collection,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = DmSansFontFamily,
                                        fontSize = 9.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Built-in Widget Gallery Sheet
    if (showWidgetGallery) {
        ModalBottomSheet(
            onDismissRequest = { showWidgetGallery = false },
            containerColor = atelier.surfacePrimary,
            contentColor = atelier.inkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text(
                    text = "Thư viện tiện ích",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DmSansFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = atelier.inkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Chạm để đặt ra trang hiện tại, có thể kéo đổi vị trí và kích thước bất kỳ lúc nào.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkMuted
                )

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    items(BuiltInWidgetType.entries, key = { it.name }) { widgetType ->
                        val icon = when (widgetType) {
                            BuiltInWidgetType.CLOCK_HERO -> Icons.Rounded.Schedule
                            BuiltInWidgetType.BATTERY_RING -> Icons.Rounded.BatteryChargingFull
                            BuiltInWidgetType.LIVE_MEDIA -> Icons.Rounded.MusicNote
                            BuiltInWidgetType.QUICK_NOTES -> Icons.Rounded.EditNote
                            BuiltInWidgetType.GAME_STRIP -> Icons.Rounded.SportsEsports
                            BuiltInWidgetType.CALENDAR_COUNTDOWN -> Icons.Rounded.CalendarMonth
                            BuiltInWidgetType.WORLD_CLOCK_FOCUS -> Icons.Rounded.Public
                            BuiltInWidgetType.QUICK_TOGGLES -> Icons.Rounded.FlashOn
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(atelier.cardRadiusDp.coerceAtMost(20).dp))
                                .background(atelier.surfaceElevated)
                                .border(0.85.dp, atelier.hairline, RoundedCornerShape(atelier.cardRadiusDp.coerceAtMost(20).dp))
                                .clickable {
                                    onAddBuiltInWidget(widgetType)
                                    showWidgetGallery = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("add_builtin_widget_${widgetType.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(atelier.accent.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = atelier.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = widgetType.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = atelier.inkPrimary
                                    )
                                    Text(
                                        text = "${widgetType.defaultColSpan}×${widgetType.defaultRowSpan}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = atelier.inkMuted
                                    )
                                }
                                Text(
                                    text = widgetType.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                                    color = atelier.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(atelier.accent)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Thêm tiện ích",
                                    tint = atelier.onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            showWidgetGallery = false
                            onDismiss()
                            onAddAndroidSystemWidget()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_system_widget_btn")
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tiện ích hệ thống", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            showWidgetGallery = false
                            onResetDefaultLayout()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_reset_layout_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đặt lại bố cục", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val atelier = LocalKiraAtelier.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(atelier.inkPrimary.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = atelier.inkPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = DmSansFontFamily,
                fontSize = 11.sp
            ),
            fontWeight = FontWeight.Medium,
            color = atelier.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
