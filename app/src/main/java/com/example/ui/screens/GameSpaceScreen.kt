package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
import com.example.model.InstalledAppInfo
import com.example.model.LauncherConfig
import com.example.model.ThermalLevel
import com.example.ui.components.KiraAppIconImage
import kotlin.math.roundToInt

/**
 * Kira Pro Game Space 3.0:
 * Deep OLED HUD with real Android SDK hardware telemetry (PowerManager thermal status,
 * BatteryManager °C, ActivityManager RAM, Display Hz, live TCP Ping), Auto-DND focus toggle,
 * and Per-Game custom performance profiles — 100% no-root and Play Policy safe.
 */
@Composable
fun GameSpaceScreen(
    config: LauncherConfig,
    telemetry: DeviceTelemetry,
    gameApps: List<InstalledAppInfo>,
    allVisibleApps: List<InstalledAppInfo>,
    perGameProfiles: Map<String, GameProfile>,
    autoDndOnGame: Boolean,
    boostInProgress: Boolean,
    onSelectGlobalProfile: (GameProfile) -> Unit,
    onSelectPerGameProfile: (String, GameProfile) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onRefreshPing: () -> Unit,
    onBoostMemory: () -> Unit,
    onLaunchGame: (String) -> Unit,
    onAddGame: (String) -> Unit,
    onRemoveGame: (String) -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val activeProfile = config.resolvedGameProfile()
    val manualGameSet = remember(config.gamePackages) { config.gamePackages.toSet() }
    var showAddGameDialog by remember { mutableStateOf(false) }

    val hudBg = Brush.verticalGradient(
        listOf(
            Color(0xFF070810),
            Color(0xFF100E22),
            Color(0xFF080A14)
        )
    )
    val accentRed = Color(0xFFFF3864)
    val accentCyan = Color(0xFF2CEAA3)
    val accentGold = Color(0xFFFFC857)
    val accentBlue = Color(0xFF60A5FA)

    val thermalColor = when (telemetry.thermalLevel) {
        ThermalLevel.COOL -> accentCyan
        ThermalLevel.WARM -> accentGold
        ThermalLevel.HOT -> Color(0xFFFF7A45)
        ThermalLevel.THROTTLING -> accentRed
    }

    val pingText = if (telemetry.networkPingMs > 0) "${telemetry.networkPingMs}ms" else "--"
    val pingColor = when {
        telemetry.networkPingMs <= 0 -> Color(0xFFA7ACC8)
        telemetry.networkPingMs <= 45 -> accentCyan
        telemetry.networkPingMs <= 95 -> accentGold
        else -> accentRed
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(hudBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("gamespace_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top HUD Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(accentRed, Color(0xFF8B5CF6)))
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = "Không gian Trò chơi",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Kira Game Space Pro",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${gameApps.size} trò chơi • ${telemetry.thermalLevel.label} • ${telemetry.refreshRateHz}Hz",
                                style = MaterialTheme.typography.labelMedium,
                                color = thermalColor
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .testTag("gamespace_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng Không gian Trò chơi",
                            tint = Color.White
                        )
                    }
                }
            }

            // Real-Time Hardware Telemetry Dashboard (RAM / Thermal / Hz / Live Ping)
            item(key = "telemetry_hud") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF141626),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.2.dp,
                            Brush.horizontalGradient(listOf(accentRed.copy(alpha = 0.55f), accentCyan.copy(alpha = 0.55f))),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HudMetricGauge(
                                label = "RAM",
                                valueText = "${telemetry.ramUsedPercent}%",
                                subText = "Trống ${telemetry.ramAvailableGb}GB",
                                progress = telemetry.ramUsedPercent / 100f,
                                accentColor = if (telemetry.ramUsedPercent > 82) accentRed else accentCyan,
                                icon = Icons.Rounded.Memory
                            )
                            HudMetricGauge(
                                label = "Nhiệt",
                                valueText = "${telemetry.batteryTempC.roundToInt()}°C",
                                subText = telemetry.thermalLevel.label,
                                progress = ((telemetry.batteryTempC - 20f) / 35f).coerceIn(0.1f, 1f),
                                accentColor = thermalColor,
                                icon = Icons.Rounded.Thermostat
                            )
                            HudMetricGauge(
                                label = "Màn hình",
                                valueText = "${telemetry.refreshRateHz}Hz",
                                subText = "Pin ${telemetry.batteryPercent}%",
                                progress = (telemetry.batteryPercent / 100f).coerceIn(0.05f, 1f),
                                accentColor = accentBlue,
                                icon = if (telemetry.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Speed
                            )
                        }

                        // Live Network Ping & Focus Strip
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1D2036),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onRefreshPing)
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("gamespace_ping_refresh")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NetworkPing,
                                        contentDescription = "Độ trễ mạng",
                                        tint = pingColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Ping: $pingText",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = pingColor
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Đo lại Ping",
                                        tint = Color(0xFFA7ACC8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Tự bật DND",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = autoDndOnGame,
                                        onCheckedChange = onToggleAutoDnd,
                                        modifier = Modifier.testTag("gamespace_auto_dnd_switch")
                                    )
                                }
                            }
                        }

                        // 1-Tap RAM Boost & System Quick Settings
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onBoostMemory,
                                enabled = !boostInProgress,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("gamespace_boost_btn")
                            ) {
                                if (boostInProgress) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Đang tối ưu…", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tối ưu RAM & Đo Ping", fontWeight = FontWeight.Bold)
                                }
                            }

                            FilledTonalIconButton(
                                onClick = onOpenDndSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("gamespace_dnd_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoNotDisturbOn,
                                    contentDescription = "Cài đặt Không làm phiền"
                                )
                            }

                            FilledTonalIconButton(
                                onClick = onOpenDisplaySettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("gamespace_display_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Tần số quét & Màn hình"
                                )
                            }
                        }
                    }
                }
            }

            // Global Default Performance Profiles
            item(key = "profiles") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Chế độ mặc định khi vào game",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameProfile.entries.forEach { profile ->
                            val selected = profile == activeProfile
                            val cardAccent = profileAccent(profile, accentRed, accentCyan, accentGold)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) cardAccent.copy(alpha = 0.22f) else Color(0xFF141626),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) cardAccent else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectGlobalProfile(profile) }
                                    .testTag("game_profile_${profile.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = cardAccent.copy(alpha = 0.24f)
                                    ) {
                                        Text(
                                            text = profile.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = cardAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = profile.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB6BAD6),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Game Library Header
            item(key = "library_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Thư viện Trò chơi (${gameApps.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Chạm huy hiệu chế độ để chỉnh hồ sơ riêng từng game",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7ACC8)
                        )
                    }
                    FilledTonalButton(
                        onClick = { showAddGameDialog = true },
                        modifier = Modifier.testTag("gamespace_add_game_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Thêm")
                    }
                }
            }

            if (gameApps.isEmpty()) {
                item(key = "empty_games") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF141626),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Chưa tìm thấy trò chơi nào",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Kira tự nhận diện trò chơi trên máy, hoặc bạn có thể thêm thủ công bất kỳ game nào.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB6BAD6)
                            )
                            OutlinedButton(
                                onClick = { showAddGameDialog = true },
                                modifier = Modifier.testTag("gamespace_empty_add_btn")
                            ) {
                                Text("Chọn trò chơi từ danh sách ứng dụng", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                items(gameApps, key = { it.packageName }) { game ->
                    val isPinnedManually = game.packageName in manualGameSet
                    val gameProfile = perGameProfiles[game.packageName] ?: activeProfile
                    val gameAccent = profileAccent(gameProfile, accentRed, accentCyan, accentGold)

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF141626),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, gameAccent.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onLaunchGame(game.packageName) }
                            .testTag("gamespace_card_${game.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF23263E))
                                    .border(1.dp, gameAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            ) {
                                KiraAppIconImage(
                                    app = game,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = gameAccent.copy(alpha = 0.20f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            val entries = GameProfile.entries
                                            val next = entries[(entries.indexOf(gameProfile) + 1) % entries.size]
                                            onSelectPerGameProfile(game.packageName, next)
                                        }
                                        .testTag("gamespace_per_profile_${game.packageName}")
                                ) {
                                    Text(
                                        text = "${gameProfile.displayName} • ${gameProfile.badge} ↻",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = gameAccent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (isPinnedManually) {
                                IconButton(
                                    onClick = { onRemoveGame(game.packageName) },
                                    modifier = Modifier.testTag("gamespace_remove_${game.packageName}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Bỏ ghim game",
                                        tint = Color(0xFFB6BAD6)
                                    )
                                }
                            }

                            Button(
                                onClick = { onLaunchGame(game.packageName) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentCyan,
                                    contentColor = Color(0xFF071A14)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("gamespace_play_${game.packageName}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Chơi", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGameDialog) {
        val candidateApps = remember(allVisibleApps, gameApps) {
            val currentSet = gameApps.map { it.packageName }.toSet()
            allVisibleApps.filterNot { it.packageName in currentSet }
        }
        AlertDialog(
            onDismissRequest = { showAddGameDialog = false },
            title = { Text("Thêm trò chơi vào Game Space") },
            text = {
                if (candidateApps.isEmpty()) {
                    Text("Tất cả ứng dụng trên máy đã có trong Game Space.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(candidateApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddGame(app.packageName)
                                        showAddGameDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    KiraAppIconImage(
                                        app = app,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = false,
                                    onCheckedChange = {
                                        onAddGame(app.packageName)
                                        showAddGameDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddGameDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }
}

private fun profileAccent(
    profile: GameProfile,
    red: Color,
    cyan: Color,
    gold: Color
): Color = when (profile) {
    GameProfile.PRO_GAMER -> red
    GameProfile.BALANCED -> cyan
    GameProfile.BATTERY_SAVER -> gold
}

@Composable
private fun HudMetricGauge(
    label: String,
    valueText: String,
    subText: String,
    progress: Float,
    accentColor: Color,
    icon: ImageVector
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * progress.coerceIn(0.05f, 1f),
                    useCenter = false,
                    style = stroke
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
        Text(
            text = subText,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFA7ACC8)
        )
    }
}
