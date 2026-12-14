package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HomeLayoutMode
import com.example.model.DeviceTelemetry
import kotlin.math.roundToInt

/**
 * Compact, flagship Dynamic Kira Island pill.
 * Collapsed: sleek obsidian capsule showing live status (flashlight/charging/temp/Hz).
 * Expanded on tap: instant media controls, flashlight, Game Space, Layout toggle & Edge Panel.
 */
@Composable
fun KiraDynamicIsland(
    telemetry: DeviceTelemetry,
    flashlightOn: Boolean,
    layoutMode: HomeLayoutMode,
    onToggleFlashlight: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenEdgePanel: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val capsuleBg = Color(0xEE10121C)
    val accent = when {
        flashlightOn -> Color(0xFFFFD166)
        telemetry.charging -> Color(0xFF2CEAA3)
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(if (expanded) 26.dp else 50.dp),
        color = capsuleBg,
        modifier = modifier
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (expanded || flashlightOn) 0.55f else 0.24f),
                shape = RoundedCornerShape(if (expanded) 26.dp else 50.dp)
            )
            .clip(RoundedCornerShape(if (expanded) 26.dp else 50.dp))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .clickable { expanded = !expanded }
            .testTag("kira_dynamic_island")
    ) {
        if (!expanded) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                when {
                    flashlightOn -> {
                        Icon(
                            imageVector = Icons.Rounded.FlashlightOn,
                            contentDescription = "Đèn pin bật",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Đèn pin bật • Chạm để tắt",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    telemetry.charging -> {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Đang sạc",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Sạc ${telemetry.batteryPercent}% • ${telemetry.batteryTempC.roundToInt()}°C",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    else -> {
                        Text(
                            text = "${telemetry.batteryPercent}%  •  ${telemetry.batteryTempC.roundToInt()}°C  •  ${telemetry.refreshRateHz}Hz",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Kira Live Hub",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "RAM ${telemetry.ramUsedPercent}% • Pin ${telemetry.batteryPercent}% • ${telemetry.batteryTempC.roundToInt()}°C",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB3B8D0)
                        )
                    }

                    // Compact Media Deck
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onMediaPrev, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Bài trước", tint = Color.White)
                        }
                        IconButton(
                            onClick = onMediaPlayPause,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f))
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Phát hoặc tạm dừng", tint = accent)
                        }
                        IconButton(onClick = onMediaNext, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Bài tiếp", tint = Color.White)
                        }
                    }
                }

                // Quick Action Pills inside Island
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IslandQuickPill(
                        icon = if (flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        label = if (flashlightOn) "Tắt đèn" else "Đèn pin",
                        highlighted = flashlightOn,
                        onClick = onToggleFlashlight,
                        modifier = Modifier.weight(1f)
                    )
                    IslandQuickPill(
                        icon = Icons.Rounded.SportsEsports,
                        label = "Game Space",
                        highlighted = false,
                        onClick = {
                            expanded = false
                            onOpenGameSpace()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IslandQuickPill(
                        icon = if (layoutMode == HomeLayoutMode.CLASSIC_GRID) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        label = if (layoutMode == HomeLayoutMode.CLASSIC_GRID) "Flow 1 tay" else "Lưới Air",
                        highlighted = layoutMode == HomeLayoutMode.KIRA_FLOW,
                        onClick = {
                            onToggleLayoutMode()
                            expanded = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IslandQuickPill(
                        icon = Icons.Rounded.Tune,
                        label = "Bảng nhanh",
                        highlighted = false,
                        onClick = {
                            expanded = false
                            onOpenEdgePanel()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandQuickPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (highlighted) Color(0xFFFFD166).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f)
    val fg = if (highlighted) Color(0xFFFFD166) else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}
