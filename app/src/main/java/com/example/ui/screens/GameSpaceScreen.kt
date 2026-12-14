package com.example.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.ThermalLevel
import com.example.ui.components.KiraAppIconGraphic

private val OledBlack = Color(0xFF06070A)
private val OledCard = Color(0xFF11141C)
private val OledBorder = Color(0xFF232836)
private val ProCrimson = Color(0xFFFF2E54)
private val ProEmerald = Color(0xFF00E5A0)
private val ProAmber = Color(0xFFFFB020)

/**
 * Monochrome OLED / Nothing-ROG inspired Pro Game Space.
 * 100% real hardware telemetry (PowerManager thermal, Battery °C, ActivityManager RAM, Display Hz, TCP Ping).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSpaceScreen(
    games: List<InstalledAppInfo>,
    allApps: List<InstalledAppInfo>,
    pinnedGamePackages: List<String>,
    globalProfile: GameProfile,
    perGameProfiles: Map<String, GameProfile>,
    autoDndOnGame: Boolean,
    telemetry: DeviceTelemetry,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onLaunchGame: (InstalledAppInfo) -> Unit,
    onSetGlobalProfile: (GameProfile) -> Unit,
    onSetPerGameProfile: (String, GameProfile) -> Unit,
    onTogglePinnedGame: (String) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onOpenDndSettings: () -> Unit,
    onMeasurePing: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        onMeasurePing()
    }

    var showAddGamesSheet by remember { mutableStateOf(false) }

    val thermalColor = when (telemetry.thermalLevel) {
        ThermalLevel.COOL -> ProEmerald
        ThermalLevel.WARM -> ProAmber
        ThermalLevel.HOT, ThermalLevel.THROTTLING -> ProCrimson
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("game_space_screen")
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            item(key = "gs_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(OledCard)
                                .border(1.dp, OledBorder, CircleShape)
                                .testTag("gamespace_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "GAME SPACE PRO",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.6.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "${games.size} trò chơi • Cảm biến thời gian thực",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ProCrimson.copy(alpha = 0.16f),
                        modifier = Modifier
                            .border(1.dp, ProCrimson.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .clickable { showAddGamesSheet = true }
                            .testTag("gamespace_add_game_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = ProCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Thêm",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Real Hardware Telemetry Grid (2x2)
            item(key = "gs_telemetry") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OledTelemetryCard(
                            icon = Icons.Rounded.Thermostat,
                            label = "NHIỆT ĐỘ",
                            value = "${telemetry.batteryTempC.toInt()}°C",
                            sublabel = telemetry.thermalLevel.label,
                            accent = thermalColor,
                            modifier = Modifier.weight(1f)
                        )
                        OledTelemetryCard(
                            icon = Icons.Rounded.Memory,
                            label = "RAM TRỐNG",
                            value = "${telemetry.ramAvailableGb} GB",
                            sublabel = "Đã dùng ${telemetry.ramUsedPercent}%",
                            accent = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OledTelemetryCard(
                            icon = Icons.Rounded.Speed,
                            label = "MÀN HÌNH",
                            value = "${telemetry.refreshRateHz} Hz",
                            sublabel = "Pin ${telemetry.batteryPercent}%",
                            accent = ProEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        OledTelemetryCard(
                            icon = Icons.Rounded.NetworkPing,
                            label = "ĐỘ TRỄ MẠNG",
                            value = if (telemetry.networkPingMs > 0) "${telemetry.networkPingMs} ms" else "Đo ngay",
                            sublabel = "Chạm để đo lại",
                            accent = if (telemetry.networkPingMs in 1..60) ProEmerald else ProAmber,
                            onClick = onMeasurePing,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Global Performance Profile Selector + Auto DND
            item(key = "gs_profile") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = OledCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OledBorder, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "CHẾ ĐỘ MẶC ĐỊNH",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.2.sp
                            ),
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GameProfile.entries.forEach { profile ->
                                val selected = profile == globalProfile
                                val accent = when (profile) {
                                    GameProfile.PRO_GAMER -> ProCrimson
                                    GameProfile.BALANCED -> Color(0xFF38BDF8)
                                    GameProfile.BATTERY_SAVER -> ProEmerald
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) accent.copy(alpha = 0.2f) else OledBlack,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) accent else OledBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetGlobalProfile(profile) }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = profile.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = if (selected) accent else Color(0xFF94A3B8)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenDndSettings() }
                            ) {
                                Icon(
                                    Icons.Rounded.DoNotDisturbOn,
                                    contentDescription = null,
                                    tint = ProCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Tự động Không làm phiền (Pro)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Chạm vào đây để cấp quyền DND hệ thống",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                            Switch(
                                checked = autoDndOnGame,
                                onCheckedChange = onToggleAutoDnd,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ProCrimson
                                )
                            )
                        }
                    }
                }
            }

            // Games Carousel Section
            item(key = "gs_library_title") {
                Text(
                    text = "THƯ VIỆN TRÒ CHƠI",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (games.isEmpty()) {
                item(key = "gs_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = OledCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OledBorder, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { showAddGamesSheet = true }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = ProCrimson,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Chưa phát hiện trò chơi nào",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Chạm để chọn thủ công các trò chơi từ máy của bạn",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            } else {
                item(key = "gs_carousel") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(games, key = { it.packageName }) { game ->
                            val activeProfile = perGameProfiles[game.packageName] ?: globalProfile
                            OledGameCard(
                                game = game,
                                profile = activeProfile,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochromeIcons = monochromeIcons,
                                iconShape = iconShape,
                                onCycleProfile = {
                                    val next = when (activeProfile) {
                                        GameProfile.BALANCED -> GameProfile.PRO_GAMER
                                        GameProfile.PRO_GAMER -> GameProfile.BATTERY_SAVER
                                        GameProfile.BATTERY_SAVER -> GameProfile.BALANCED
                                    }
                                    onSetPerGameProfile(game.packageName, next)
                                },
                                onPlay = { onLaunchGame(game) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddGamesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddGamesSheet = false },
            containerColor = OledCard,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Chọn trò chơi hiển thị",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                val pinnedSet = remember(pinnedGamePackages) { pinnedGamePackages.toHashSet() }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    items(allApps, key = { it.packageName }) { app ->
                        val isAdded = app.packageName in pinnedSet || app.isDetectedGame
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(OledBlack)
                                .clickable { onTogglePinnedGame(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            KiraAppIconGraphic(
                                app = app,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochrome = monochromeIcons,
                                iconShape = iconShape,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdded) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = ProEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OledTelemetryCard(
    icon: ImageVector,
    label: String,
    value: String,
    sublabel: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = OledCard,
        modifier = modifier
            .border(1.dp, OledBorder, shape)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFF94A3B8)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OledGameCard(
    game: InstalledAppInfo,
    profile: GameProfile,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onCycleProfile: () -> Unit,
    onPlay: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .width(230.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1E2B), OledCard)
                )
            )
            .border(1.dp, OledBorder, shape)
            .padding(18.dp)
            .testTag("game_card_${game.packageName}")
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                KiraAppIconGraphic(
                    app = game,
                    iconPackManager = iconPackManager,
                    iconPackPkg = iconPackPkg,
                    monochrome = monochromeIcons,
                    iconShape = iconShape,
                    size = 56.dp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OledBlack,
                    modifier = Modifier
                        .border(1.dp, OledBorder, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCycleProfile)
                ) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ProEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = game.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.description,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProCrimson,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("play_game_${game.packageName}")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Chơi ngay", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
