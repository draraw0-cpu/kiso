package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.model.AppCustomization
import com.example.model.CountdownEvent
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class WorldCitySpec(
    val label: String,
    val zoneId: String
)

val KiraWorldClockCities = listOf(
    WorldCitySpec("Tokyo (TYO)", "Asia/Tokyo"),
    WorldCitySpec("New York (NYC)", "America/New_York"),
    WorldCitySpec("London (LON)", "Europe/London"),
    WorldCitySpec("Paris (PAR)", "Europe/Paris"),
    WorldCitySpec("Singapore (SIN)", "Asia/Singapore")
)

fun currentLocalEpochDay(): Long {
    val cal = Calendar.getInstance()
    val localMillis = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
    return localMillis / 86_400_000L
}

fun formatTimeInZone(zoneId: String, nowMs: Long = System.currentTimeMillis()): Pair<String, String> {
    val tz = TimeZone.getTimeZone(zoneId)
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = tz }
    val offsetHrs = tz.getOffset(nowMs) / 3_600_000
    val sign = if (offsetHrs >= 0) "+" else ""
    return timeFmt.format(Date(nowMs)) to "GMT$sign$offsetHrs"
}

/**
 * 6. Swiss Typographic Calendar & Countdown Widget (4×2)
 */
@Composable
fun CalendarCountdownHomeWidget(
    events: List<CountdownEvent>,
    glassOpacity: Float,
    onAddEventClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val todayEpoch = remember { currentLocalEpochDay() }
    val cal = remember { Calendar.getInstance() }
    val monthHeader = remember {
        SimpleDateFormat("MMMM yyyy", Locale("vi", "VN")).format(cal.time)
            .replaceFirstChar { it.uppercase() }
    }
    val weekDays = remember {
        val start = Calendar.getInstance().apply {
            val dow = get(Calendar.DAY_OF_WEEK)
            val diffToMon = if (dow == Calendar.SUNDAY) -6 else (Calendar.MONDAY - dow)
            add(Calendar.DAY_OF_MONTH, diffToMon)
        }
        val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val todayDom = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val todayMon = Calendar.getInstance().get(Calendar.MONTH)
        labels.mapIndexed { idx, lbl ->
            val d = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, idx) }
            Triple(
                lbl,
                d.get(Calendar.DAY_OF_MONTH),
                d.get(Calendar.DAY_OF_MONTH) == todayDom && d.get(Calendar.MONTH) == todayMon
            )
        }
    }

    val nextEvent = remember(events, todayEpoch) {
        events.sortedBy { it.targetEpochDay }.firstOrNull { it.targetEpochDay >= todayEpoch }
            ?: events.firstOrNull()
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("widget_calendar_countdown")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = monthHeader,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) {
                        CormorantGaramondFontFamily
                    } else DmSansFontFamily,
                    fontSize = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) 18.sp else 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = atelier.inkPrimary
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(atelier.inkPrimary.copy(alpha = 0.08f))
                    .border(0.75.dp, atelier.hairline, CircleShape)
                    .clickable(onClick = onAddEventClick)
                    .testTag("widget_calendar_add_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Thêm sự kiện", tint = atelier.inkPrimary, modifier = Modifier.size(16.dp))
            }
        }

        // Clean 7-Day Strip
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            weekDays.forEach { (label, dayNum, isToday) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isToday) atelier.accent else Color.Transparent)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (isToday) atelier.onAccent.copy(alpha = 0.85f) else atelier.inkMuted
                    )
                    Text(
                        text = dayNum.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isToday) atelier.onAccent else atelier.inkPrimary
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.75.dp, color = atelier.hairline)

        // Next Countdown Event
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onAddEventClick)
                .padding(vertical = 2.dp)
        ) {
            Text(
                text = nextEvent?.title ?: "Thêm sự kiện đếm ngược",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = if (nextEvent != null) atelier.inkPrimary else atelier.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (nextEvent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = nextEvent.statusBadge(todayEpoch),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = atelier.accent
                )
            }
        }
    }
}

/**
 * 7. Dual-Zone GMT World Clock & Focus Usage Widget (4×2)
 */
@Composable
fun WorldClockFocusHomeWidget(
    presetIndex: Int,
    installedApps: List<InstalledAppInfo>,
    appCustomizations: Map<String, AppCustomization>,
    glassOpacity: Float,
    onCycleCity: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val city = KiraWorldClockCities[presetIndex.coerceIn(0, KiraWorldClockCities.lastIndex)]
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val (cityTime, cityGmt) = remember(city.zoneId, nowMs) { formatTimeInZone(city.zoneId, nowMs) }
    val topUsedApps = remember(installedApps, appCustomizations) {
        val map = installedApps.associateBy { it.packageName }
        appCustomizations.entries
            .filter { it.value.launchCount > 0 && map.containsKey(it.key) }
            .sortedByDescending { it.value.launchCount }
            .take(2)
            .mapNotNull { entry -> map[entry.key]?.let { it to entry.value.launchCount } }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .clickable(onClick = onCycleCity)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("widget_world_clock_focus")
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = atelier.accent, modifier = Modifier.size(13.dp))
                Text(
                    text = city.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = cityTime,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) {
                        CormorantGaramondFontFamily
                    } else JetBrainsMonoFontFamily,
                    fontSize = if (atelier.skin == KiraVisualSkin.LIQUID_GLASS || atelier.skin == KiraVisualSkin.MATERIAL_PURE) 38.sp else 30.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = atelier.inkPrimary
            )
            Text(
                text = "$cityGmt · Chạm đổi múi giờ",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = atelier.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        VerticalDivider(
            thickness = 0.75.dp,
            color = atelier.hairline,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        )

        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Text(
                text = "Dùng nhiều",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp
                ),
                color = atelier.inkMuted
            )

            if (topUsedApps.isEmpty()) {
                Text(
                    text = "Mở ứng dụng để thống kê tự động.",
                    style = MaterialTheme.typography.bodySmall,
                    color = atelier.inkMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topUsedApps.forEach { (app, count) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLaunchApp(app) }
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                                color = atelier.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$count lượt",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = atelier.accent
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

/**
 * 8. Tactile Mechanical Hardware Switchboard (4×1) — Physical Rocker Keys + Recessed LED Indicators.
 */
@Composable
fun QuickTogglesHomeWidget(
    isFlashlightOn: Boolean,
    isWifiConnected: Boolean,
    networkLabel: String,
    isDarkTheme: Boolean,
    glassOpacity: Float,
    onToggleFlashlight: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val haptic = LocalHapticFeedback.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxSize()
            .atelierSurface(atelier, cornerRadiusDp = atelier.cardRadiusDp, glassOpacity = glassOpacity)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("widget_quick_toggles")
    ) {
        TactileHardwareSwitchKey(
            icon = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            label = "Đèn pin",
            active = isFlashlightOn,
            ledColor = Color(0xFFF59E0B),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleFlashlight()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("quick_toggle_flashlight")
        )
        TactileHardwareSwitchKey(
            icon = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            label = networkLabel,
            active = isWifiConnected,
            ledColor = atelier.accentSecondary,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenInternetPanel()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("quick_toggle_wifi")
        )
        TactileHardwareSwitchKey(
            icon = Icons.Rounded.Bluetooth,
            label = "Bluetooth",
            active = false,
            ledColor = Color(0xFF38BDF8),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenBluetoothSettings()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("quick_toggle_bluetooth")
        )
        TactileHardwareSwitchKey(
            icon = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            label = if (isDarkTheme) "Tối" else "Sáng",
            active = isDarkTheme,
            ledColor = atelier.accent,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleDarkMode()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("quick_toggle_darkmode")
        )
    }
}

@Composable
private fun TactileHardwareSwitchKey(
    icon: ImageVector,
    label: String,
    active: Boolean,
    ledColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val keyRadius = (atelier.cardRadiusDp - 6).coerceIn(10, 18).dp
    val keyBg by animateColorAsState(
        targetValue = when {
            active && atelier.isLightPalette -> Color(0xFF1F1C18)
            active -> atelier.inkPrimary.copy(alpha = 0.13f)
            else -> atelier.surfaceRecessed.copy(alpha = if (atelier.isLightPalette) 0.55f else 0.60f)
        },
        animationSpec = tween(220),
        label = "tactile_key_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            active && atelier.isLightPalette -> Color(0xFFFFFCF7)
            active -> atelier.inkPrimary
            else -> atelier.inkSecondary
        },
        animationSpec = tween(220),
        label = "tactile_key_tint"
    )
    val thumbOffsetX by animateDpAsState(
        targetValue = if (active) 7.dp else (-7).dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tactile_switch_thumb"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(keyRadius))
            .background(keyBg)
            .border(
                width = 0.85.dp,
                color = if (active) ledColor.copy(alpha = 0.65f) else atelier.hairline,
                shape = RoundedCornerShape(keyRadius)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
    ) {
        // Recessed Mechanical Rocker Track + Spring-Sliding LED Thumb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(24.dp)
                .height(9.dp)
                .clip(CircleShape)
                .background(if (active) ledColor.copy(alpha = 0.22f) else atelier.inkPrimary.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (active) ledColor else atelier.inkMuted.copy(alpha = 0.65f))
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active && !atelier.isLightPalette) ledColor else contentTint,
            modifier = Modifier.size(18.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = DmSansFontFamily,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dialog for managing Countdown Events directly from the Calendar widget.
 */
@Composable
fun CountdownEventDialog(
    events: List<CountdownEvent>,
    onAddEvent: (title: String, targetEpochDay: Long) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var daysFromNow by remember { mutableIntStateOf(7) }
    val today = remember { currentLocalEpochDay() }
    val presets = listOf(1 to "Ngày mai", 3 to "+3 ngày", 7 to "+1 tuần", 30 to "+1 tháng")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sự kiện đếm ngược") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Tên sự kiện mới") },
                    placeholder = { Text("VD: Thi cuối kỳ, Du lịch Đà Lạt…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("countdown_title_input")
                )
                Text("Thời gian diễn ra", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEach { (days, lbl) ->
                        val selected = daysFromNow == days
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { daysFromNow = days }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (events.isNotEmpty()) {
                    HorizontalDivider()
                    events.take(4).forEach { ev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ev.statusBadge(today), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            TextButton(onClick = { onDeleteEvent(ev.id) }) {
                                Text("Xóa", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isNotEmpty()) {
                        onAddEvent(clean, today + daysFromNow.toLong())
                        title = ""
                    }
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("countdown_confirm_btn")
            ) {
                Text("Thêm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}
