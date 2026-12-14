package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
import com.example.model.InstalledAppInfo
import com.example.model.NoteAccentTag
import com.example.model.QuickNote
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GlassWidgetCard(
    glassAlpha: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = glassAlpha.coerceIn(0.35f, 0.94f))
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
    Surface(
        shape = shape,
        color = surfaceColor,
        tonalElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.1.dp, borderColor, shape)
            .clip(shape)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
    ) {
        content()
    }
}

@Composable
fun AnimeClockWidget(
    telemetry: DeviceTelemetry,
    glassAlpha: Float,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = when (telemetry.hourOfDay) {
        in 5..11 -> "Ohayō • Chào buổi sáng"
        in 12..17 -> "Konnichiwa • Buổi chiều năng động"
        in 18..21 -> "Konbanwa • Buổi tối thư giãn"
        else -> "Oyasumi • Đêm an lành"
    }

    GlassWidgetCard(
        glassAlpha = glassAlpha,
        onClick = onClockClick,
        modifier = modifier.testTag("widget_clock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = telemetry.timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = "Ngày trong tuần",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = telemetry.jpDayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = telemetry.dateText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${telemetry.batteryPercent}% • ${telemetry.batteryTempC.roundToInt()}°C • ${telemetry.refreshRateHz}Hz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SpotlightBarWidget(
    glassAlpha: Float,
    onOpenSpotlight: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (glassAlpha + 0.08f).coerceAtMost(0.95f)),
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenSpotlight)
            .testTag("widget_spotlight_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Tìm kiếm Spotlight",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Tìm app, tính toán, đổi đơn vị…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenGameSpace,
                modifier = Modifier.testTag("spotlight_quick_gamespace")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = "Mở Không gian Trò chơi",
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
            IconButton(
                onClick = onOpenPresets,
                modifier = Modifier.testTag("spotlight_quick_presets")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Mở Studio Preset",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onOpenVault,
                modifier = Modifier.testTag("spotlight_quick_vault")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Mở Két riêng tư",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun GameSpaceMiniWidget(
    games: List<InstalledAppInfo>,
    profile: GameProfile,
    telemetry: DeviceTelemetry,
    glassAlpha: Float,
    onOpenGameSpace: () -> Unit,
    onLaunchGame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassWidgetCard(
        glassAlpha = glassAlpha,
        onClick = onOpenGameSpace,
        modifier = modifier.testTag("widget_gamespace")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = "Không gian Trò chơi",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Không gian Trò chơi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${profile.displayName} • RAM ${telemetry.ramUsedPercent}% • ${telemetry.batteryTempC.roundToInt()}°C • ${telemetry.refreshRateHz}Hz",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = profile.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (games.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Chưa phát hiện game nào • Chạm để thêm game yêu thích",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onOpenGameSpace,
                        modifier = Modifier.testTag("widget_gamespace_open_btn")
                    ) {
                        Text("Mở HUD", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    games.take(3).forEach { game ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onLaunchGame(game.packageName) }
                                .testTag("widget_game_launch_${game.packageName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    if (game.icon != null) {
                                        Image(
                                            bitmap = game.icon,
                                            contentDescription = game.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = game.label.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = game.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatterySystemWidget(
    telemetry: DeviceTelemetry,
    glassAlpha: Float,
    onOpenPresets: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val secondaryColor = MaterialTheme.colorScheme.secondary

    GlassWidgetCard(glassAlpha = glassAlpha, modifier = modifier.testTag("widget_battery")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp)) {
                    Canvas(modifier = Modifier.size(52.dp)) {
                        val stroke = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                            startAngle = -90f,
                            sweepAngle = 360f * (telemetry.batteryPercent / 100f),
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (telemetry.charging) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Đang sạc",
                                tint = primaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (telemetry.charging) "Đang nạp năng lượng" else "Năng lượng hệ thống",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "RAM ${telemetry.ramUsedPercent}% • ${telemetry.batteryTempC.roundToInt()}°C • ${telemetry.refreshRateHz}Hz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = onOpenPresets,
                    modifier = Modifier.testTag("battery_widget_presets_btn")
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Preset Studio")
                }
                FilledTonalIconButton(
                    onClick = onOpenCustomizer,
                    modifier = Modifier.testTag("battery_widget_customizer_btn")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Tùy biến")
                }
                FilledTonalIconButton(
                    onClick = onOpenVault,
                    modifier = Modifier.testTag("battery_widget_vault_btn")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Két riêng tư")
                }
            }
        }
    }
}

@Composable
fun AnimeMusicWidget(
    glassAlpha: Float,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse only on user tap instead of continuous 120fps idle animation
    var beatStep by remember { mutableIntStateOf(0) }
    val phase by animateFloatAsState(
        targetValue = beatStep * 1.15f,
        animationSpec = tween(320),
        label = "eq_tap_phase"
    )
    val barPrimary = MaterialTheme.colorScheme.primary
    val barSecondary = MaterialTheme.colorScheme.secondary

    GlassWidgetCard(glassAlpha = glassAlpha, modifier = modifier.testTag("widget_music")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Điều khiển nhạc",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Kira Audio Deck",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .width(84.dp)
                            .height(14.dp)
                    ) {
                        val bars = 10
                        val barW = size.width / (bars * 1.6f)
                        for (i in 0 until bars) {
                            val amp = 0.28f + 0.72f * abs(sin(phase + i * 0.75f))
                            val barH = size.height * amp
                            drawRoundRect(
                                color = if (i % 2 == 0) barPrimary else barSecondary,
                                topLeft = Offset(i * barW * 1.6f, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        beatStep++
                        onPrevious()
                    },
                    modifier = Modifier.testTag("music_prev_btn")
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Bài trước")
                }
                FilledTonalIconButton(
                    onClick = {
                        beatStep++
                        onPlayPause()
                    },
                    modifier = Modifier.testTag("music_play_pause_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Phát hoặc tạm dừng")
                }
                IconButton(
                    onClick = {
                        beatStep++
                        onNext()
                    },
                    modifier = Modifier.testTag("music_next_btn")
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Bài tiếp theo")
                }
            }
        }
    }
}

@Composable
fun KiraNotesWidget(
    notes: List<QuickNote>,
    glassAlpha: Float,
    onAddNote: (String, NoteAccentTag) -> Unit,
    onToggleNote: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    GlassWidgetCard(glassAlpha = glassAlpha, modifier = modifier.testTag("widget_notes")) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ghi chú Kira (${notes.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                FilledTonalIconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("notes_add_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Thêm ghi chú nhanh",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (notes.isEmpty()) {
                Text(
                    text = "Chưa có ghi chú nào — chạm + để thêm việc cần nhớ đồng bộ đám mây",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                notes.take(4).forEach { note ->
                    val badgeColor = when (note.resolvedAccent()) {
                        NoteAccentTag.SAKURA -> MaterialTheme.colorScheme.primary
                        NoteAccentTag.SORA -> MaterialTheme.colorScheme.secondary
                        NoteAccentTag.GOLD -> MaterialTheme.colorScheme.tertiary
                        NoteAccentTag.MATCHA -> Color(0xFF4D8B55)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleNote(note.id, !note.completed) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (note.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Đánh dấu hoàn thành",
                            tint = badgeColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (note.completed) TextDecoration.LineThrough else null
                            ),
                            color = if (note.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteNote(note.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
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

    if (showAddDialog) {
        var noteText by remember { mutableStateOf("") }
        var selectedTag by remember { mutableStateOf(NoteAccentTag.SAKURA) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Thêm ghi chú nhanh") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 160) noteText = it },
                        label = { Text("Nội dung cần nhớ") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_content_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NoteAccentTag.entries.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            onAddNote(noteText.trim(), selectedTag)
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_add_note_btn")
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Hủy") }
            }
        )
    }
}
