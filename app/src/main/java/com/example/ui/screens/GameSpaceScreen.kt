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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.model.AppCustomization
import com.example.model.DeviceTelemetry
import com.example.model.GameProfile
import com.example.model.GamingAiAdvice
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.TelemetrySample
import com.example.model.ThermalLevel
import com.example.model.UiState
import com.example.ui.components.KiraAppIconGraphic

private val OledBlack = Color(0xFF06070A)
private val OledCard = Color(0xFF11141C)
private val OledBorder = Color(0xFF232836)
private val ProCrimson = Color(0xFFFF2E54)
private val ProEmerald = Color(0xFF00E5A0)
private val ProAmber = Color(0xFFFFB020)
private val ProCyan = Color(0xFF38BDF8)

/**
 * Game Space Pro 2.0 (Kira 5.0):
 * - 100% real hardware telemetry + live 2-second Canvas line graph (Temp °C + RAM %)
 * - Real Firebase AI Logic (Gemini) Thermal & Performance Advisor with 1-tap profile apply
 * - Play session counter & recency-sorted OLED Game Carousel
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSpaceScreen(
    games: List<InstalledAppInfo>,
    allApps: List<InstalledAppInfo>,
    appCustomizations: Map<String, AppCustomization>,
    pinnedGamePackages: List<String>,
    globalProfile: GameProfile,
    perGameProfiles: Map<String, GameProfile>,
    autoDndOnGame: Boolean,
    telemetry: DeviceTelemetry,
    telemetryHistory: List<TelemetrySample>,
    gamingAiState: UiState<GamingAiAdvice>?,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onSamplingActiveChanged: (Boolean) -> Unit,
    onAnalyzeWithAi: () -> Unit,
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

    DisposableEffect(Unit) {
        onSamplingActiveChanged(true)
        onDispose { onSamplingActiveChanged(false) }
    }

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
                                text = "GAME SPACE PRO 2.0",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "${games.size} trò chơi • Cảm biến & AI thời gian thực",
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
                            accent = ProCyan,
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

            // Live Real-Time Hardware Canvas Chart (Temp °C & RAM %)
            item(key = "gs_live_chart") {
                OledTelemetryHistoryChart(
                    samples = telemetryHistory,
                    currentTempC = telemetry.batteryTempC,
                    currentRamPercent = telemetry.ramUsedPercent
                )
            }

            // Real Gemini AI Thermal & Performance Advisor Card
            item(key = "gs_ai_advisor") {
                OledGamingAiAdvisorCard(
                    state = gamingAiState,
                    onAnalyze = onAnalyzeWithAi,
                    onApplyProfile = onSetGlobalProfile
                )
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
                                    GameProfile.BALANCED -> ProCyan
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
                    text = "THƯ VIỆN TRÒ CHƠI (GẦN ĐÂY NHẤT)",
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
                            val launchCount = appCustomizations[game.packageName]?.launchCount ?: 0
                            OledGameCard(
                                game = game,
                                profile = activeProfile,
                                launchCount = launchCount,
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
private fun OledTelemetryHistoryChart(
    samples: List<TelemetrySample>,
    currentTempC: Float,
    currentRamPercent: Int
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = OledCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OledBorder, RoundedCornerShape(22.dp))
            .testTag("gamespace_telemetry_chart")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "BIỂU ĐỒ CẢM BIẾN THỰC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp
                    ),
                    color = Color(0xFF94A3B8)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "● ${currentTempC.toInt()}°C",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = ProCrimson
                    )
                    Text(
                        text = "● RAM $currentRamPercent%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = ProCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                val w = size.width
                val h = size.height
                // Subtle horizontal reference grid lines
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                val pts = if (samples.size >= 2) samples else listOf(
                    TelemetrySample(0L, currentTempC, currentRamPercent),
                    TelemetrySample(1L, currentTempC, currentRamPercent)
                )
                val stepX = w / (pts.size - 1).coerceAtLeast(1)

                val ramPath = Path()
                val tempPath = Path()
                pts.forEachIndexed { idx, s ->
                    val x = idx * stepX
                    val ramNorm = (s.ramUsedPercent / 100f).coerceIn(0.05f, 0.98f)
                    val ramY = h * (1f - ramNorm)
                    val tempNorm = ((s.tempC - 20f) / 35f).coerceIn(0.05f, 0.98f)
                    val tempY = h * (1f - tempNorm)
                    if (idx == 0) {
                        ramPath.moveTo(x, ramY)
                        tempPath.moveTo(x, tempY)
                    } else {
                        ramPath.lineTo(x, ramY)
                        tempPath.lineTo(x, tempY)
                    }
                }

                drawPath(
                    path = ramPath,
                    color = ProCyan,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = tempPath,
                    color = ProCrimson,
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Composable
private fun OledGamingAiAdvisorCard(
    state: UiState<GamingAiAdvice>?,
    onAnalyze: () -> Unit,
    onApplyProfile: (GameProfile) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = OledCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(ProCyan.copy(alpha = 0.6f), ProCrimson.copy(alpha = 0.55f))),
                shape = shape
            )
            .testTag("gamespace_ai_advisor_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ProCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CỐ VẤN AI HIỆU NĂNG",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ProCyan
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ProCyan.copy(alpha = 0.16f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = state !is UiState.Loading, onClick = onAnalyze)
                        .testTag("gamespace_ai_analyze_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (state == null) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = ProCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (state == null) "Phân tích ngay" else "Phân tích lại",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            when (state) {
                null -> {
                    Text(
                        text = "Kira AI sẽ đọc nhiệt độ pin, mức RAM và độ trễ mạng hiện tại để đề xuất chế độ chơi game tối ưu cho thiết bị của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                is UiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = ProCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Đang phân tích cảm biến với Kira AI…",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                is UiState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ProCrimson, modifier = Modifier.size(18.dp))
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5)
                        )
                    }
                }
                is UiState.Success -> {
                    val advice = state.data
                    val recommendedEnum = runCatching { GameProfile.valueOf(advice.recommendedProfile) }
                        .getOrDefault(GameProfile.BALANCED)
                    Text(
                        text = advice.headline,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    advice.tips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Button(
                        onClick = { onApplyProfile(recommendedEnum) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProCyan.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .border(1.dp, ProCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .testTag("gamespace_ai_apply_profile_btn")
                    ) {
                        Text("Áp dụng chế độ ${recommendedEnum.displayName}")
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
    launchCount: Int,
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
            .width(234.dp)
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
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    if (launchCount > 0) {
                        Text(
                            text = "$launchCount lượt chơi",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color(0xFF94A3B8)
                        )
                    }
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
