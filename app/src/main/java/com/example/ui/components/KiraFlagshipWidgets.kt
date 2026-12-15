package com.example.ui.components

import android.os.SystemClock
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalKiraSkin
import com.example.ui.theme.LocalWallpaperContrast
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

private val NothingCrimson = Color(0xFFFF2E54)
private val NothingOled = Color(0xFF0A0C10)

/**
 * Renders any of Kira OS Launcher 6.0's 5 Built-in Flagship Widgets directly on the Free-Cell Home Grid,
 * adapting typography, surface material, border geometry, and wallpaper luminance contrast to the active Skin.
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
    cornerRadiusDp: Int = 26
): Modifier {
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    return when (skin) {
        KiraVisualSkin.LIQUID_GLASS -> this.liquidGlass(shape = shape, baseAlpha = (glassOpacity + 0.06f).coerceAtMost(0.68f))
        KiraVisualSkin.MATERIAL_PURE -> this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
        KiraVisualSkin.CYBER_MONO -> this
            .clip(shape)
            .background(NothingOled.copy(alpha = 0.92f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
        KiraVisualSkin.NIAGARA_FLOW -> this.liquidGlass(shape = shape, baseAlpha = (glassOpacity * 0.9f).coerceAtLeast(0.22f))
    }
}

@Composable
internal fun skinPrimaryInk(skin: KiraVisualSkin, onBareWallpaper: Boolean = false): Color {
    val contrast = LocalWallpaperContrast.current
    return when {
        onBareWallpaper && contrast.supportsDarkText -> Color(0xFF0F172A)
        onBareWallpaper -> Color.White
        skin == KiraVisualSkin.MATERIAL_PURE -> MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }
}

@Composable
internal fun skinSecondaryInk(skin: KiraVisualSkin, onBareWallpaper: Boolean = false): Color {
    return skinPrimaryInk(skin, onBareWallpaper).copy(alpha = 0.72f)
}

/**
 * 1. Flagship Clock Hero Widget (4x2) — genuinely transforms architecture per Skin!
 */
@Composable
private fun ClockHeroFlagshipWidget(
    telemetry: DeviceTelemetry,
    glassOpacity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val contrast = LocalWallpaperContrast.current
    val bareInk = skinPrimaryInk(skin, onBareWallpaper = true)
    val shadow = if (contrast.supportsDarkText) {
        Shadow(Color.White.copy(alpha = 0.55f), Offset(0f, 1f), 6f)
    } else {
        Shadow(Color.Black.copy(alpha = 0.52f), Offset(0f, 2f), 12f)
    }

    when (skin) {
        KiraVisualSkin.CYBER_MONO -> {
            // Nothing OS OLED Dot-Matrix Technical Clock Card
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .skinWidgetSurface(skin, glassOpacity, cornerRadiusDp = 28)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("widget_clock_cyber")
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NothingCrimson))
                            Text(
                                text = "KIRA // OS 6.0",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    letterSpacing = 1.6.sp
                                ),
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Text(
                            text = "${telemetry.batteryPercent}% • ${telemetry.batteryTempC.toInt()}°C",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (telemetry.charging) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.72f)
                        )
                    }

                    Text(
                        text = telemetry.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 2.sp
                        ),
                        color = Color.White
                    )

                    Text(
                        text = telemetry.dateText.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            letterSpacing = 1.4.sp
                        ),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        KiraVisualSkin.MATERIAL_PURE -> {
            // Pixel At-a-Glance Airy Editorial Clock directly on Wallpaper (auto-contrast!)
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("widget_clock_pixel")
            ) {
                Text(
                    text = telemetry.dateText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        shadow = shadow
                    ),
                    color = bareInk
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = telemetry.timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        fontWeight = FontWeight.Normal,
                        shadow = shadow
                    ),
                    color = bareInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (telemetry.charging) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = "Pin ${telemetry.batteryPercent}% • ${telemetry.refreshRateHz}Hz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        else -> {
            // Liquid Glass (HyperOS / iOS 26) Sculptural Outfit Editorial Clock
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("widget_clock_glass")
            ) {
                Text(
                    text = telemetry.timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 68.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2.4).sp,
                        shadow = shadow
                    ),
                    color = bareInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = telemetry.dateText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            shadow = shadow
                        ),
                        color = bareInk.copy(alpha = 0.92f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .liquidGlass(RoundedCornerShape(50), baseAlpha = glassOpacity)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (telemetry.charging) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Battery & Device Hardware Ring Widget (2x2) — crisp vector arcs for real Battery %, Temp °C & RAM %.
 */
@Composable
private fun BatteryDeviceRingWidget(
    telemetry: DeviceTelemetry,
    glassOpacity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)
    val ringColor = when {
        telemetry.charging -> Color(0xFF34D399)
        skin == KiraVisualSkin.CYBER_MONO -> NothingCrimson
        else -> MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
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
                modifier = Modifier.size(84.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = ink.copy(alpha = 0.14f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (telemetry.batteryPercent / 100f).coerceIn(0.02f, 1f) * 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ink
                    )
                    Text(
                        text = "${telemetry.batteryTempC.toInt()}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = subInk
                    )
                }
            }

            Text(
                text = "RAM ${telemetry.ramUsedPercent}% • ${telemetry.refreshRateHz}Hz",
                style = MaterialTheme.typography.labelSmall,
                color = subInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3. Live Media Home Widget (4x1) — real MediaSession album art, playback controls & live scrubber.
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
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)

    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var isScrubbing by remember(media?.title) { mutableStateOf(false) }
    var scrubFraction by remember(media?.title) { mutableFloatStateOf(0f) }

    LaunchedEffect(media?.isPlaying, media?.positionMs, media?.durationMs, media?.lastUpdateElapsedMs) {
        nowElapsed = SystemClock.elapsedRealtime()
        while (media != null && media.isPlaying && media.durationMs > 0L) {
            delay(1_000L)
            nowElapsed = SystemClock.elapsedRealtime()
        }
    }

    val durationMs = media?.durationMs ?: 0L
    val liveFraction = if (media != null && durationMs > 0L) {
        (media.estimatedPositionMs(nowElapsed).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderVal = if (isScrubbing) scrubFraction else liveFraction

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .clickable(enabled = media == null, onClick = onOpenAccessSettings)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("widget_live_media")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (skin == KiraVisualSkin.CYBER_MONO) NothingCrimson.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    )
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
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !media?.packageName.isNullOrBlank()) {
                        media?.packageName?.let(onOpenMediaApp)
                    }
            ) {
                Text(
                    text = media?.title ?: "Chưa có nhạc đang phát",
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media?.artist ?: "Phát Spotify / YouTube hoặc chạm cấp quyền",
                    style = MaterialTheme.typography.labelSmall,
                    color = subInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Bài trước", tint = ink, modifier = Modifier.size(19.dp))
            }
            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = if (media?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Phát / Tạm dừng",
                    tint = ink,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Bài tiếp", tint = ink, modifier = Modifier.size(19.dp))
            }
        }

        if (media != null && durationMs > 0L) {
            Slider(
                value = sliderVal,
                onValueChange = { v ->
                    isScrubbing = true
                    scrubFraction = v
                },
                onValueChangeFinished = {
                    val target = (scrubFraction * durationMs).toLong()
                    isScrubbing = false
                    onSeekTo(target)
                },
                colors = SliderDefaults.colors(
                    thumbColor = if (skin == KiraVisualSkin.CYBER_MONO) NothingCrimson else ink,
                    activeTrackColor = if (skin == KiraVisualSkin.CYBER_MONO) NothingCrimson else ink,
                    inactiveTrackColor = ink.copy(alpha = 0.18f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .testTag("widget_live_media_scrubber")
            )
        }
    }
}

/**
 * 4. Cloud Quick Notes Home Widget (4x2) — interactive checklist directly on the Home Screen!
 */
@Composable
private fun QuickNotesHomeWidget(
    notes: List<QuickNote>,
    glassOpacity: Float,
    onToggleNote: (QuickNote) -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("widget_quick_notes")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (skin == KiraVisualSkin.CYBER_MONO) "GHI CHÚ // ĐÁM MÂY" else "Ghi chú nhanh",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ink
            )
            Text(
                text = "${notes.count { !it.completed }} việc",
                style = MaterialTheme.typography.labelSmall,
                color = subInk
            )
        }

        if (notes.isEmpty()) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Vuốt sang Kệ thông minh bên trái để thêm ghi chú đồng bộ Google.",
                    style = MaterialTheme.typography.bodySmall,
                    color = subInk
                )
            }
        } else {
            notes.take(3).forEach { note ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleNote(note) }
                        .padding(vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = if (note.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (note.completed) Color(0xFF34D399) else subInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (note.completed) subInk else ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * 5. Game Quick Strip Widget (4x1) — 3 recent games + real thermal readout + 1-tap Game Space.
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
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .clickable(onClick = onOpenGameSpace)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("widget_game_strip")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NothingCrimson.copy(alpha = 0.20f))
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = NothingCrimson, modifier = Modifier.size(20.dp))
            }
            Column {
                Text("Game Space", style = MaterialTheme.typography.labelLarge, color = ink)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = NothingCrimson, modifier = Modifier.size(12.dp))
                    Text("${telemetry.batteryTempC.toInt()}°C • ${telemetry.refreshRateHz}Hz", style = MaterialTheme.typography.labelSmall, color = subInk)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            games.take(3).forEach { game ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onLaunchGame(game) }
                ) {
                    KiraAppIconGraphic(
                        app = game,
                        iconPackManager = iconPackManager,
                        iconPackPkg = iconPackPkg,
                        monochrome = monochromeIcons,
                        iconShape = iconShape,
                        size = 40.dp
                    )
                }
            }
        }
    }
}
