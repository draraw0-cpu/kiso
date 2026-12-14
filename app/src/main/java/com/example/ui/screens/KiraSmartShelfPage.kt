package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HostedWidgetSpec
import com.example.data.KiraAppWidgetController
import com.example.model.DeviceTelemetry
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.ui.components.AnimeMusicWidget
import com.example.ui.components.AppIconTile
import com.example.ui.components.BatterySystemWidget
import com.example.ui.components.GameSpaceMiniWidget
import com.example.ui.components.HostedSystemWidgetCard
import com.example.ui.components.KiraNotesWidget

/**
 * Page 0 (Swipe Right from Home): Kira Smart Shelf
 * Houses resizable REAL Android AppWidgets + Kira Game Space / Notes / Battery / Music widgets
 * so Hero Home (Page 1) remains ultra-clean and breathable.
 */
@Composable
fun KiraSmartShelfPage(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    gameApps: List<InstalledAppInfo>,
    recentApps: List<InstalledAppInfo>,
    quickNotes: List<QuickNote>,
    hostedWidgets: List<HostedWidgetSpec>,
    appWidgetController: KiraAppWidgetController,
    glassAlpha: Float,
    editMode: Boolean,
    onAddSystemWidget: () -> Unit,
    onCycleWidgetSize: (Int) -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenVault: () -> Unit,
    onLaunchGame: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onAddNote: (String, NoteAccentTag) -> Unit,
    onToggleNote: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("kira_smart_shelf"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("shelf_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Kệ Tiện Ích Kira",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Widget Android thật (Chỉnh cỡ) • Game Space • Ghi chú",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
                FilledTonalButton(
                    onClick = onAddSystemWidget,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("shelf_add_system_widget_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Widget", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // REAL Android System AppWidgets pinned by user with live height resizing
        items(hostedWidgets, key = { "sys_widget_${it.widgetId}" }) { spec ->
            HostedSystemWidgetCard(
                spec = spec,
                controller = appWidgetController,
                glassAlpha = glassAlpha,
                showControls = editMode,
                onCycleSize = { onCycleWidgetSize(spec.widgetId) },
                onRemove = { onRemoveSystemWidget(spec.widgetId) }
            )
        }

        if ("GAMESPACE" in config.enabledWidgets) {
            item("shelf_gamespace") {
                GameSpaceMiniWidget(
                    games = gameApps,
                    profile = config.resolvedGameProfile(),
                    telemetry = telemetry,
                    glassAlpha = glassAlpha,
                    onOpenGameSpace = onOpenGameSpace,
                    onLaunchGame = onLaunchGame
                )
            }
        }

        if ("NOTES" in config.enabledWidgets) {
            item("shelf_notes") {
                KiraNotesWidget(
                    notes = quickNotes,
                    glassAlpha = glassAlpha,
                    onAddNote = onAddNote,
                    onToggleNote = onToggleNote,
                    onDeleteNote = onDeleteNote
                )
            }
        }

        if ("BATTERY" in config.enabledWidgets) {
            item("shelf_battery") {
                BatterySystemWidget(
                    telemetry = telemetry,
                    glassAlpha = glassAlpha,
                    onOpenPresets = onOpenPresets,
                    onOpenCustomizer = onOpenCustomizer,
                    onOpenVault = onOpenVault
                )
            }
        }

        if ("MUSIC" in config.enabledWidgets) {
            item("shelf_music") {
                AnimeMusicWidget(
                    glassAlpha = glassAlpha,
                    onPrevious = onMediaPrev,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext
                )
            }
        }

        if (recentApps.isNotEmpty()) {
            item("shelf_recents") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), MaterialTheme.shapes.large)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Mở gần đây",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentApps, key = { "shelf_recent_${it.packageName}" }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = config.resolvedIconShape(),
                                    iconSize = 46.dp,
                                    showLabel = true,
                                    onLightWallpaperLabelShadow = false,
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = {},
                                    modifier = Modifier.width(66.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
