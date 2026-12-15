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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInWidgetType
import com.example.model.KiraVisualSkin
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSpecFor
import com.example.ui.theme.atelierSurface

/**
 * Kira Atelier 7.0 — Long-Press Home Atelier Edit Console & Instrument Gallery.
 * Adapts surface material, ink polarity, and corner radii seamlessly to all 4 Atelier Modes.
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

    val atelier = LocalKiraAtelier.current
    val haptic = LocalHapticFeedback.current
    var showWidgetGallery by remember { mutableStateOf(false) }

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
                    text = "Kira Atelier",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = atelier.inkPrimary
                )
                Text(
                    text = "Chuyển chế độ tức thì · Kéo giữ để di chuyển",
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

        // Instant 4-Soul Atelier Mode Switcher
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

        // 5 Architectural Action Keys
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
                label = "Studio",
                onClick = {
                    onDismiss()
                    onOpenStudio()
                },
                testTag = "home_edit_studio_btn",
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Bespoke Instrument & Widget Gallery Sheet
    if (showWidgetGallery) {
        ModalBottomSheet(
            onDismissRequest = { showWidgetGallery = false },
            containerColor = atelier.surfacePrimary,
            contentColor = atelier.inkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Kho Vật thể Atelier 7.0",
                    style = MaterialTheme.typography.headlineSmall,
                    color = atelier.inkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Chạm để đặt lên lưới tự do — tự thích ứng theo ${currentSkin.displayName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = atelier.inkSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(BuiltInWidgetType.entries, key = { it.name }) { widgetType ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(atelier.cardRadiusDp.dp))
                                .background(atelier.surfaceElevated)
                                .border(0.85.dp, atelier.hairline, RoundedCornerShape(atelier.cardRadiusDp.dp))
                                .clickable {
                                    onAddBuiltInWidget(widgetType)
                                    showWidgetGallery = false
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("gallery_add_${widgetType.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape((atelier.cardRadiusDp - 8).coerceAtLeast(10).dp))
                                    .background(atelier.accent.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = iconForBuiltInWidget(widgetType),
                                    contentDescription = null,
                                    tint = atelier.accent,
                                    modifier = Modifier.size(20.dp)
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
                                        color = atelier.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${widgetType.defaultColSpan}×${widgetType.defaultRowSpan}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = atelier.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = widgetType.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = atelier.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(atelier.accent)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Thêm Widget",
                                    tint = atelier.onAccent,
                                    modifier = Modifier.size(17.dp)
                                )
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
    val atelier = LocalKiraAtelier.current
    val tileRadius = (atelier.cardRadiusDp - 6).coerceIn(10, 18).dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(tileRadius))
            .background(atelier.inkPrimary.copy(alpha = 0.06f))
            .border(0.75.dp, atelier.hairline, RoundedCornerShape(tileRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = atelier.inkPrimary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = DmSansFontFamily,
                fontSize = 10.5.sp
            ),
            color = atelier.inkSecondary,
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
