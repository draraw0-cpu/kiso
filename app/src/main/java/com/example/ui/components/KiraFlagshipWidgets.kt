package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.model.ActiveMediaState
import com.example.model.AppCustomization
import com.example.model.BuiltInWidgetType
import com.example.model.CountdownEvent
import com.example.model.DeviceTelemetry
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.QuickNote
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.LocalKiraSkin
import com.example.ui.theme.LocalWallpaperContrast
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.atelierSurface
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kira Atelier 7.0 — Bespoke Physical, Horological & Editorial Home Widgets.
 * Every widget morphs its material finish, typography, and instrument geometry across all 4 Atelier Modes.
 */
@Composable
fun KiraBuiltInWidgetCard(
    type: BuiltInWidgetType,
    telemetry: DeviceTelemetry,
    activeMedia: ActiveMediaState?,
    quickNotes: List<QuickNote>,
    recentGames: List<InstalledAppInfo>,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onOpenStudio: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaSeek: (Long) -> Unit = {},
    onOpenMediaApp: (String) -> Unit = {},
    onToggleQuickNote: (QuickNote) -> Unit,
    onLaunchGame: (InstalledAppInfo) -> Unit,
    installedApps: List<InstalledAppInfo> = emptyList(),
    appCustomizations: Map<String, AppCustomization> = emptyMap(),
    countdownEvents: List<CountdownEvent> = emptyList(),
    onAddCountdownClick: () -> Unit = {},
    worldClockPresetIndex: Int = 0,
    onCycleWorldClock: () -> Unit = {},
    isFlashlightOn: Boolean = false,
    isWifiConnected: Boolean = false,
    networkLabel: String = "Wi-Fi",
    isDarkTheme: Boolean = false,
    onToggleFlashlight: () -> Unit = {},
    onOpenInternetPanel: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    onLaunchApp: (InstalledAppInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (type) {
        BuiltInWidgetType.CLOCK_HERO -> ClockHeroFlagshipWidget(
            telemetry = telemetry,
            glassOpacity = glassOpacity,
            onClick = onOpenStudio,
            modifier = modifier
        )
        BuiltInWidgetType.BATTERY_RING -> BatteryDeviceRingWidget(
            telemetry = telemetry,
            glassOpacity = glassOpacity,
            onClick = onOpenGameSpace,
            modifier = modifier
        )
        BuiltInWidgetType.LIVE_MEDIA -> LiveMediaHomeWidget(
            media = activeMedia,
            glassOpacity = glassOpacity,
            onPrev = onMediaPrev,
            onPlayPause = onMediaPlayPause,
            onNext = onMediaNext,
            onSeekTo = onMediaSeek,
            onOpenMediaApp = onOpenMediaApp,
            onOpenAccessSettings = onOpenNotificationSettings,
            modifier = modifier
        )
        BuiltInWidgetType.QUICK_NOTES -> QuickNotesHomeWidget(
            notes = quickNotes,
            glassOpacity = glassOpacity,
            onToggleNote = onToggleQuickNote,
            modifier = modifier
        )
        BuiltInWidgetType.GAME_STRIP -> GameQuickStripWidget(
            games = recentGames,
            telemetry = telemetry,
            glassOpacity = glassOpacity,
            iconPackManager = iconPackManager,
            iconPackPkg = iconPackPkg,
            monochromeIcons = monochromeIcons,
            iconShape = iconShape,
            onLaunchGame = onLaunchGame,
            onOpenGameSpace = onOpenGameSpace,
            modifier = modifier
        )
        BuiltInWidgetType.CALENDAR_COUNTDOWN -> CalendarCountdownHomeWidget(
            events = countdownEvents,
            glassOpacity = glassOpacity,
            onAddEventClick = onAddCountdownClick,
            modifier = modifier
        )
        BuiltInWidgetType.WORLD_CLOCK_FOCUS -> WorldClockFocusHomeWidget(
            presetIndex = worldClockPresetIndex,
            installedApps = installedApps,
            appCustomizations = appCustomizations,
            glassOpacity = glassOpacity,
            onCycleCity = onCycleWorldClock,
            onLaunchApp = onLaunchApp,
            modifier = modifier
        )
        BuiltInWidgetType.QUICK_TOGGLES -> QuickTogglesHomeWidget(
            isFlashlightOn = isFlashlightOn,
            isWifiConnected = isWifiConnected,
            networkLabel = networkLabel,
            isDarkTheme = isDarkTheme,
            glassOpacity = glassOpacity,
            onToggleFlashlight = onToggleFlashlight,
            onOpenInternetPanel = onOpenInternetPanel,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onToggleDarkMode = onToggleDarkMode,
            modifier = modifier
        )
    }
}

@Composable
internal fun Modifier.skinWidgetSurface(
    skin: KiraVisualSkin,
    glassOpacity: Float,
    cornerRadiusDp: Int = LocalKiraAtelier.current.cardRadiusDp
): Modifier {
    val atelier = LocalKiraAtelier.current
    return this.atelierSurface(
        spec = atelier,
        cornerRadiusDp = cornerRadiusDp,
        glassOpacity = glassOpacity
    )
}

@Composable
internal fun skinPrimaryInk(skin: KiraVisualSkin, onBareWallpaper: Boolean = false): Color {
    val atelier = LocalKiraAtelier.current
    val contrast = LocalWallpaperContrast.current
    return when {
        onBareWallpaper && (atelier.isLightPalette || contrast.supportsDarkText) -> Color(0xFF1A1714)
        onBareWallpaper -> Color(0xFFFAF8F4)
        else -> atelier.inkPrimary
    }
}

@Composable
internal fun skinSecondaryInk(skin: KiraVisualSkin, onBareWallpaper: Boolean = false): Color {
    val atelier = LocalKiraAtelier.current
    val contrast = LocalWallpaperContrast.current
    return when {
        onBareWallpaper && (atelier.isLightPalette || contrast.supportsDarkText) -> Color(0xFF1A1714).copy(alpha = 0.64f)
        onBareWallpaper -> Color(0xFFFAF8F4).copy(alpha = 0.72f)
        else -> atelier.inkSecondary
    }
}

/**
 * 1. Atelier Centerpiece Clock (4×2 / 4×1) — 4 completely distinct sculptural architectures.
 */
@Composable
private fun ClockHeroFlagshipWidget(
    telemetry: DeviceTelemetry,
    glassOpacity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val atelier = LocalKiraAtelier.current
    val contrast = LocalWallpaperContrast.current
    val bareInk = skinPrimaryInk(skin, onBareWallpaper = true)
    val bareSubInk = skinSecondaryInk(skin, onBareWallpaper = true)

    var secondsNow by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.SECOND)) }
    var minutesNow by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var hoursNow by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR)) }

    LaunchedEffect(skin) {
        if (skin == KiraVisualSkin.CYBER_MONO || skin == KiraVisualSkin.NIAGARA_FLOW) {
            while (true) {
                val cal = Calendar.getInstance()
                secondsNow = cal.get(Calendar.SECOND)
                minutesNow = cal.get(Calendar.MINUTE)
                hoursNow = cal.get(Calendar.HOUR)
                delay(1_000L)
            }
        }
    }

    val softShadow = if (atelier.isLightPalette || contrast.supportsDarkText) {
        Shadow(Color(0xFFFFFCF7).copy(alpha = 0.45f), Offset(0f, 1f), 4f)
    } else {
        Shadow(Color.Black.copy(alpha = 0.42f), Offset(0f, 2f), 14f)
    }

    when (skin) {
        KiraVisualSkin.CYBER_MONO -> {
            // TACTILE INDUSTRIAL — Braun / Teenage Engineering Machined Chronograph Deck
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = modifier
                    .fillMaxSize()
                    .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("widget_clock_cyber")
            ) {
                // Live Mechanical Analog Watch Face (Canvas)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(atelier.surfaceRecessed)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .padding(6.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f

                        // 60 crisp machined dial ticks
                        for (i in 0 until 60) {
                            val angle = (i * 6.0 - 90.0) * PI / 180.0
                            val isHour = i % 5 == 0
                            val tickLen = if (isHour) radius * 0.15f else radius * 0.07f
                            val start = Offset(
                                center.x + ((radius - tickLen) * cos(angle)).toFloat(),
                                center.y + ((radius - tickLen) * sin(angle)).toFloat()
                            )
                            val end = Offset(
                                center.x + (radius * cos(angle)).toFloat(),
                                center.y + (radius * sin(angle)).toFloat()
                            )
                            drawLine(
                                color = if (isHour) Color(0xFFF3F1EB).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                                start = start,
                                end = end,
                                strokeWidth = if (isHour) 1.8.dp.toPx() else 0.9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Hour hand
                        val hourAngle = ((hoursNow + minutesNow / 60.0) * 30.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = Color(0xFFF3F1EB),
                            start = center,
                            end = Offset(
                                center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
                                center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
                            ),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Minute hand
                        val minAngle = ((minutesNow + secondsNow / 60.0) * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = Color(0xFFD6D3C9),
                            start = center,
                            end = Offset(
                                center.x + (radius * 0.70f * cos(minAngle)).toFloat(),
                                center.y + (radius * 0.70f * sin(minAngle)).toFloat()
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Live Signal-Orange Second Hand (Braun signature!)
                        val secAngle = (secondsNow * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = atelier.accent,
                            start = Offset(
                                center.x - (radius * 0.16f * cos(secAngle)).toFloat(),
                                center.y - (radius * 0.16f * sin(secAngle)).toFloat()
                            ),
                            end = Offset(
                                center.x + (radius * 0.78f * cos(secAngle)).toFloat(),
                                center.y + (radius * 0.78f * sin(secAngle)).toFloat()
                            ),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Machined center pivot pin
                        drawCircle(color = atelier.accent, radius = 3.2.dp.toPx(), center = center)
                        drawCircle(color = Color(0xFF141517), radius = 1.2.dp.toPx(), center = center)
                    }
                }

                // Precision Digital Instrument Readout
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = telemetry.dateText.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.1.sp,
                                fontSize = 10.sp
                            ),
                            color = atelier.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (telemetry.charging) atelier.accentSecondary else atelier.accent)
                        )
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = telemetry.timeText,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 44.sp,
                                lineHeight = 46.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-1.5).sp
                            ),
                            color = atelier.inkPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format("%02d", secondsNow),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp
                            ),
                            color = atelier.accent,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }

                    HorizontalDivider(thickness = 0.75.dp, color = atelier.hairline)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PIN ${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp
                            ),
                            color = atelier.inkPrimary
                        )
                        Text(
                            text = "${telemetry.batteryTempC.toInt()}°C · ${telemetry.refreshRateHz}Hz",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.5.sp
                            ),
                            color = atelier.inkMuted
                        )
                    }
                }
            }
        }

        KiraVisualSkin.MATERIAL_PURE -> {
            // WARM ZEN CERAMIC — Kyoto Washi Clock + Traditional Vermilion Hanko Stamp (no heavy box!)
            val kanjiDay = telemetry.jpDayLabel.take(1).ifBlank { "日" }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("widget_clock_pixel")
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = telemetry.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = CormorantGaramondFontFamily,
                            fontSize = 78.sp,
                            lineHeight = 76.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2.6).sp,
                            shadow = softShadow
                        ),
                        color = bareInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = telemetry.dateText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp
                            ),
                            color = bareSubInk
                        )
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(atelier.accent)
                        )
                        Text(
                            text = "Pin ${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = bareSubInk
                        )
                    }
                }

                // Traditional Kyoto Vermilion Hanko Square Seal
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .rotate(-3f)
                        .size(44.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(atelier.accent.copy(alpha = 0.10f))
                        .border(1.4.dp, atelier.accent, RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = kanjiDay,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = CormorantGaramondFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = atelier.accent
                    )
                }
            }
        }

        KiraVisualSkin.NIAGARA_FLOW -> {
            // PURE MONOLITH — Swiss Architectural Split Clock
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("widget_clock_monolith")
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = telemetry.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = SyneFontFamily,
                            fontSize = 64.sp,
                            lineHeight = 64.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-2.2).sp,
                            shadow = softShadow
                        ),
                        color = bareInk
                    )
                    Text(
                        text = ":${String.format("%02d", secondsNow)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp
                        ),
                        color = bareSubInk,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(thickness = 0.75.dp, color = bareInk.copy(alpha = 0.22f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = telemetry.dateText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.4.sp
                        ),
                        color = bareSubInk
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.0.sp
                        ),
                        color = bareInk
                    )
                }
            }
        }

        else -> {
            // EDITORIAL DEPTH — Monumental 82sp Magazine Serif Sculpture Floating on Twilight Silk
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("widget_clock_glass")
            ) {
                Text(
                    text = telemetry.timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = CormorantGaramondFontFamily,
                        fontSize = 84.sp,
                        lineHeight = 80.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-3.0).sp,
                        shadow = softShadow
                    ),
                    color = bareInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = telemetry.dateText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.4.sp,
                            shadow = softShadow
                        ),
                        color = bareSubInk
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(atelier.accent)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (telemetry.charging) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = atelier.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                shadow = softShadow
                            ),
                            color = atelier.accent
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Horological Precision Battery & Thermal Instrument (2×2)
 */
@Composable
private fun BatteryDeviceRingWidget(
    telemetry: DeviceTelemetry,
    glassOpacity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val atelier = LocalKiraAtelier.current
    val pctFraction = (telemetry.batteryPercent / 100f).coerceIn(0.02f, 1f)
    val activeAccent = if (telemetry.charging) atelier.accentSecondary else atelier.accent

    Box(
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("widget_battery_ring")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 4.dp.toPx()

                    if (skin == KiraVisualSkin.CYBER_MONO) {
                        // Precision 48-tick horological needle gauge
                        for (i in 0 until 48) {
                            val angleDeg = 135.0 + (i / 47.0) * 270.0
                            val rad = angleDeg * PI / 180.0
                            val isMajor = i % 6 == 0
                            val filled = (i / 47f) <= pctFraction
                            val len = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                            drawLine(
                                color = when {
                                    filled && isMajor -> activeAccent
                                    filled -> atelier.inkPrimary.copy(alpha = 0.85f)
                                    else -> atelier.inkPrimary.copy(alpha = 0.16f)
                                },
                                start = Offset(center.x + ((radius - len) * cos(rad)).toFloat(), center.y + ((radius - len) * sin(rad)).toFloat()),
                                end = Offset(center.x + (radius * cos(rad)).toFloat(), center.y + (radius * sin(rad)).toFloat()),
                                strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        // Precision indicator needle
                        val needleRad = (135.0 + pctFraction * 270.0) * PI / 180.0
                        drawLine(
                            color = activeAccent,
                            start = center,
                            end = Offset(
                                center.x + ((radius - 10.dp.toPx()) * cos(needleRad)).toFloat(),
                                center.y + ((radius - 10.dp.toPx()) * sin(needleRad)).toFloat()
                            ),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = activeAccent, radius = 3.dp.toPx(), center = center)
                    } else {
                        // Delicate sculptural 3.5dp arc + 12 subtle compass markers
                        val stroke = 3.5.dp.toPx()
                        val pad = stroke / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                        drawArc(
                            color = atelier.inkPrimary.copy(alpha = 0.12f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeAccent,
                            startAngle = -90f,
                            sweepAngle = pctFraction * 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = if (skin == KiraVisualSkin.CYBER_MONO) 28.dp else 0.dp)
                ) {
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (skin == KiraVisualSkin.LIQUID_GLASS || skin == KiraVisualSkin.MATERIAL_PURE) {
                                CormorantGaramondFontFamily
                            } else JetBrainsMonoFontFamily,
                            fontSize = if (skin == KiraVisualSkin.CYBER_MONO) 16.sp else 26.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = atelier.inkPrimary
                    )
                    if (skin != KiraVisualSkin.CYBER_MONO) {
                        Text(
                            text = "${telemetry.batteryTempC.toInt()}°C",
                            style = MaterialTheme.typography.labelSmall,
                            color = atelier.inkMuted
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${telemetry.batteryTempC.toInt()}°C",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = atelier.inkSecondary
                )
                Text("·", color = atelier.inkMuted)
                Text(
                    text = "RAM ${telemetry.ramUsedPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = atelier.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3. Spinning Vinyl Turntable Media Widget (4×1) — custom tactile progress rail, zero stock Slider.
 */
@Composable
private fun LiveMediaHomeWidget(
    media: ActiveMediaState?,
    glassOpacity: Float,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenMediaApp: (String) -> Unit,
    onOpenAccessSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(media?.isPlaying, media?.positionMs, media?.durationMs, media?.lastUpdateElapsedMs) {
        nowElapsed = SystemClock.elapsedRealtime()
        while (media != null && media.isPlaying && media.durationMs > 0L) {
            delay(1_000L)
            nowElapsed = SystemClock.elapsedRealtime()
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val vinylAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_rotation"
    )

    val durationMs = media?.durationMs ?: 0L
    val liveFraction = if (media != null && durationMs > 0L) {
        (media.estimatedPositionMs(nowElapsed).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .clickable(enabled = media == null, onClick = onOpenAccessSettings)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("widget_live_media")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Spinning Circular Vinyl Disc / Album Sleeve
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .graphicsLayer {
                        rotationZ = if (media?.isPlaying == true) vinylAngle else 0f
                    }
                    .clip(CircleShape)
                    .background(atelier.surfaceRecessed)
                    .border(1.dp, atelier.hairlineStrong, CircleShape)
                    .clickable(enabled = !media?.packageName.isNullOrBlank()) {
                        media?.packageName?.let(onOpenMediaApp)
                    }
            ) {
                if (media?.albumArt != null) {
                    Image(
                        bitmap = media.albumArt,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = atelier.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                // Delicate vinyl center spindle hole
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(atelier.surfacePrimary)
                        .border(1.dp, atelier.accent.copy(alpha = 0.7f), CircleShape)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !media?.packageName.isNullOrBlank()) {
                        media?.packageName?.let(onOpenMediaApp)
                    }
            ) {
                Text(
                    text = media?.title ?: "Đang tĩnh lặng",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media?.artist ?: "Phát nhạc hoặc chạm để cấp quyền",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Bài trước", tint = atelier.inkSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (media?.isPlaying == true) atelier.accent else atelier.inkPrimary.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = if (media?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Phát / Tạm dừng",
                    tint = if (media?.isPlaying == true) atelier.onAccent else atelier.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Bài tiếp", tint = atelier.inkSecondary, modifier = Modifier.size(18.dp))
            }
        }

        if (media != null && durationMs > 0L) {
            Spacer(modifier = Modifier.height(6.dp))
            // Minimal Architectural Hairline Progress Scrubber
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekTo((frac * durationMs).toLong())
                        }
                    }
                    .testTag("widget_live_media_scrubber")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height / 2f
                    drawRoundRect(
                        color = atelier.inkPrimary.copy(alpha = 0.14f),
                        topLeft = Offset(0f, y - 1.dp.toPx()),
                        size = Size(size.width, 2.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                    val activeW = (size.width * liveFraction).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = atelier.accent,
                        topLeft = Offset(0f, y - 1.2.dp.toPx()),
                        size = Size(activeW, 2.4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }
    }
}

/**
 * 4. Editorial Memo / Washi Quick Notes Widget (4×2)
 */
@Composable
private fun QuickNotesHomeWidget(
    notes: List<QuickNote>,
    glassOpacity: Float,
    onToggleNote: (QuickNote) -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("widget_quick_notes")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Ghi chú",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) {
                        CormorantGaramondFontFamily
                    } else DmSansFontFamily,
                    fontSize = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) 18.sp else 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = atelier.inkPrimary
            )
            Text(
                text = "${notes.count { !it.completed }} đang mở",
                style = MaterialTheme.typography.labelSmall,
                color = atelier.inkMuted
            )
        }

        HorizontalDivider(thickness = 0.75.dp, color = atelier.hairline)

        if (notes.isEmpty()) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Vuốt sang Kệ bên trái để thêm ghi chú đồng bộ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = atelier.inkMuted
                )
            }
        } else {
            notes.take(3).forEach { note ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleNote(note) }
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (note.completed) atelier.accent else Color.Transparent)
                            .border(
                                width = 1.2.dp,
                                color = if (note.completed) atelier.accent else atelier.inkMuted,
                                shape = CircleShape
                            )
                    ) {
                        if (note.completed) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(atelier.onAccent)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DmSansFontFamily,
                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (note.completed) atelier.inkMuted else atelier.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 5. Minimalist Game Performance Strip (4×1)
 */
@Composable
private fun GameQuickStripWidget(
    games: List<InstalledAppInfo>,
    telemetry: DeviceTelemetry,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onLaunchGame: (InstalledAppInfo) -> Unit,
    onOpenGameSpace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .clickable(onClick = onOpenGameSpace)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("widget_game_strip")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(atelier.accent)
                )
                Text(
                    text = "Game Space",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkPrimary
                )
            }
            Text(
                text = "${telemetry.batteryTempC.toInt()}°C · ${telemetry.refreshRateHz}Hz",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = atelier.inkMuted
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            games.take(3).forEach { game ->
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onLaunchGame(game) }
                ) {
                    KiraAppIconGraphic(
                        app = game,
                        iconPackManager = iconPackManager,
                        iconPackPkg = iconPackPkg,
                        monochrome = monochromeIcons,
                        iconShape = iconShape,
                        size = 38.dp
                    )
                }
            }
        }
    }
}
