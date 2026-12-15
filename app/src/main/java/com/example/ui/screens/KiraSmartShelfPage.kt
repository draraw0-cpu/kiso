package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HostedWidgetSpec
import com.example.data.KiraAppWidgetController
import com.example.model.DeviceTelemetry
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import com.example.model.SmartShelfBriefing
import com.example.model.UiState
import com.example.ui.components.HostedSystemWidgetCard

/**
 * Clean Minus-One Smart Shelf (Swipe Right from Page 1).
 * Hosts real resizable Android AppWidgets (Nhỏ / Vừa / Lớn), synced Quick Notes, and quick OS shortcuts.
 */
@Composable
fun KiraSmartShelfPage(
    telemetry: DeviceTelemetry,
    hostedWidgets: List<HostedWidgetSpec>,
    widgetController: KiraAppWidgetController,
    quickNotes: List<QuickNote>,
    briefingState: UiState<SmartShelfBriefing>? = null,
    onRefreshBriefing: () -> Unit = {},
    onRunBriefingCommand: (String) -> Unit = {},
    onAddSystemWidget: () -> Unit,
    onCycleWidgetSize: (HostedWidgetSpec) -> Unit,
    onRemoveSystemWidget: (Int) -> Unit,
    onAddQuickNote: (String, NoteAccentTag) -> Unit,
    onToggleQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (QuickNote) -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSystemWallpaper: () -> Unit
) {
    var editWidgetsMode by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("kira_smart_shelf_page")
    ) {
        // Header
        item(key = "shelf_header") {
            val atelier = com.example.ui.theme.LocalKiraAtelier.current
            val headerInk = if (atelier.isLightPalette) Color(0xFF1F1C18) else Color(0xFFFAF8F4)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Kệ thông minh",
                        style = MaterialTheme.typography.headlineMedium,
                        color = headerInk,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${telemetry.dateText} • RAM trống ${telemetry.ramAvailableGb} GB",
                        style = MaterialTheme.typography.bodySmall,
                        color = headerInk.copy(alpha = 0.72f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hostedWidgets.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (editWidgetsMode) atelier.accent else atelier.surfacePrimary.copy(alpha = 0.78f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(0.85.dp, atelier.hairlineStrong, RoundedCornerShape(50))
                                .clickable { editWidgetsMode = !editWidgetsMode }
                                .testTag("shelf_toggle_edit_widgets")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Sửa cỡ widget",
                                    tint = if (editWidgetsMode) atelier.onAccent else atelier.inkPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (editWidgetsMode) "Xong" else "Sửa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (editWidgetsMode) atelier.onAccent else atelier.inkPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onAddSystemWidget)
                            .testTag("shelf_add_widget_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Thêm Widget",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Widget",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Row
        item(key = "shelf_quick_actions") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ShelfQuickTile(
                    icon = Icons.Rounded.SportsEsports,
                    label = "Game Pro",
                    onClick = onOpenGameSpace,
                    modifier = Modifier.weight(1f)
                )
                ShelfQuickTile(
                    icon = Icons.Rounded.Tune,
                    label = "Tùy biến",
                    onClick = onOpenStudio,
                    modifier = Modifier.weight(1f)
                )
                ShelfQuickTile(
                    icon = Icons.Rounded.Wallpaper,
                    label = "Hình nền",
                    onClick = onOpenSystemWallpaper,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Kira AI 2.0 Contextual Briefing Card
        item(key = "shelf_ai_briefing") {
            KiraAiBriefingCard(
                briefingState = briefingState,
                onRefresh = onRefreshBriefing,
                onRunCommand = onRunBriefingCommand
            )
        }

        // Hosted real Android Widgets
        if (hostedWidgets.isEmpty()) {
            item(key = "shelf_empty_widgets") {
                val shape = RoundedCornerShape(24.dp)
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                        .clip(shape)
                        .clickable(onClick = onAddSystemWidget)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gắn Widget Android thật",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Thêm Thời tiết, Lịch, Nhạc hay Đồng hồ và chỉnh cỡ Nhỏ/Vừa/Lớn",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(hostedWidgets, key = { "widget_${it.widgetId}" }) { spec ->
                HostedSystemWidgetCard(
                    spec = spec,
                    controller = widgetController,
                    showControls = editWidgetsMode,
                    onCycleSize = { onCycleWidgetSize(spec) },
                    onRemove = { onRemoveSystemWidget(spec.widgetId) }
                )
            }
        }

        // Cloud Quick Notes Card
        item(key = "shelf_notes_card") {
            val shape = RoundedCornerShape(26.dp)
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Ghi chú nhanh",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it.take(160) },
                            placeholder = { Text("Thêm việc cần nhớ…") },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (noteDraft.isNotBlank()) {
                                    onAddQuickNote(noteDraft, NoteAccentTag.SORA)
                                    noteDraft = ""
                                }
                            }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shelf_note_input")
                        )
                        IconButton(
                            onClick = {
                                if (noteDraft.isNotBlank()) {
                                    onAddQuickNote(noteDraft, NoteAccentTag.SORA)
                                    noteDraft = ""
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("shelf_note_add_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Lưu ghi chú",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    if (quickNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickNotes.take(6).forEach { note ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleQuickNote(note) }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (note.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (note.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (note.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onDeleteQuickNote(note) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Xóa ghi chú",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun ShelfQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KiraAiBriefingCard(
    briefingState: UiState<SmartShelfBriefing>?,
    onRefresh: () -> Unit,
    onRunCommand: (String) -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val borderBrush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.60f),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f)
        )
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, borderBrush, shape)
            .testTag("shelf_ai_briefing_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kira AI Briefing",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Tóm tắt ngữ cảnh theo pin, nhiệt độ & ghi chú",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (briefingState is UiState.Success || briefingState is UiState.Error) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(34.dp).testTag("shelf_briefing_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Làm mới tóm tắt AI",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            when (briefingState) {
                null -> {
                    FilledTonalButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shelf_briefing_generate_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tạo tóm tắt ngữ cảnh với Kira AI")
                    }
                }
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Kira AI đang tổng hợp trạng thái thiết bị…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is UiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = briefingState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is UiState.Success -> {
                    val data = briefingState.data
                    Text(
                        text = data.greeting,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = data.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (data.actionCommandId.isNotBlank() && data.actionLabel.isNotBlank()) {
                        Button(
                            onClick = { onRunCommand(data.actionCommandId) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("shelf_briefing_action_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(data.actionLabel)
                        }
                    }
                }
            }
        }
    }
}

