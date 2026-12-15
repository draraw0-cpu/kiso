package com.example.ui.components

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCustomization
import com.example.model.CountdownEvent
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalKiraSkin
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val KiraCrimson = Color(0xFFFF2E54)
private val KiraEmerald = Color(0xFF34D399)
private val KiraAmber = Color(0xFFFBBF24)

data class WorldClockCity(
    val cityName: String,
    val code: String,
    val timeZoneId: String
)

val KiraWorldClockCities = listOf(
    WorldClockCity("Tokyo", "TYO", "Asia/Tokyo"),
    WorldClockCity("Seoul", "SEL", "Asia/Seoul"),
    WorldClockCity("London", "LDN", "Europe/London"),
    WorldClockCity("New York", "NYC", "America/New_York"),
    WorldClockCity("Sydney", "SYD", "Australia/Sydney"),
    WorldClockCity("Hà Nội", "HAN", "Asia/Ho_Chi_Minh")
)

fun currentLocalEpochDay(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val offsetMs = cal.timeZone.getOffset(cal.timeInMillis)
    return (cal.timeInMillis + offsetMs) / 86_400_000L
}

fun formatTimeInZone(timeZoneId: String, nowMs: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
    return sdf.format(Date(nowMs))
}

/**
 * 6. Calendar & Event Countdown Widget (4x2 / 2x2 / 4x1) — live week strip + persistent user countdown events.
 */
@Composable
fun CalendarCountdownHomeWidget(
    events: List<CountdownEvent>,
    glassOpacity: Float,
    onAddEventClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)
    val accent = if (skin == KiraVisualSkin.CYBER_MONO) KiraCrimson else MaterialTheme.colorScheme.primary

    val todayEpochDay = remember { currentLocalEpochDay() }
    val weekDays = remember {
        val cal = Calendar.getInstance()
        val todayDayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_MONTH, mondayOffset)
        val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        labels.mapIndexed { idx, lbl ->
            val dom = cal.get(Calendar.DAY_OF_MONTH)
            val isToday = dom == todayDayOfMonth
            cal.add(Calendar.DAY_OF_MONTH, 1)
            Triple(lbl, dom, isToday)
        }
    }

    val upcoming = remember(events, todayEpochDay) {
        events.sortedBy { it.daysRemaining(todayEpochDay) }
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .clickable(onClick = onAddEventClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("widget_calendar_countdown")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = if (skin == KiraVisualSkin.CYBER_MONO) "LỊCH // ĐẾM NGƯỢC" else "Lịch & Đếm ngược",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .clickable(onClick = onAddEventClick)
                    .testTag("widget_calendar_add_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Thêm sự kiện đếm ngược", tint = accent, modifier = Modifier.size(16.dp))
            }
        }

        // Compact 7-day week strip
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            weekDays.forEach { (dow, dom, isToday) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isToday) accent else Color.Transparent)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = dow,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (isToday) Color.White else subInk
                    )
                    Text(
                        text = dom.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isToday) Color.White else ink
                    )
                }
            }
        }

        // Next Countdown Event pill or add hint
        val nextEvent = upcoming.firstOrNull { it.daysRemaining(todayEpochDay) >= 0L } ?: upcoming.firstOrNull()
        if (nextEvent == null) {
            Text(
                text = "Chạm + để thêm lịch thi, sinh nhật hoặc deadline đếm ngược",
                style = MaterialTheme.typography.labelSmall,
                color = subInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ink.copy(alpha = 0.09f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = nextEvent.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = nextEvent.statusBadge(todayEpochDay),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (skin == KiraVisualSkin.MATERIAL_PURE) accent else Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * 7. World Clock & App Usage Summary Widget (4x2 / 2x2 / 4x1) — real multi-timezone clocks + top launched apps.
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
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val subInk = skinSecondaryInk(skin)
    val accent = if (skin == KiraVisualSkin.CYBER_MONO) KiraCrimson else MaterialTheme.colorScheme.primary

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val safeIdx = presetIndex.coerceAtLeast(0) % KiraWorldClockCities.size
    val cityA = KiraWorldClockCities[safeIdx]
    val cityB = KiraWorldClockCities[(safeIdx + 2) % KiraWorldClockCities.size]

    val topApps = remember(installedApps, appCustomizations) {
        installedApps
            .map { app -> app to (appCustomizations[app.packageName]?.launchCount ?: 0) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
    }
    val totalLaunches = remember(appCustomizations) {
        appCustomizations.values.sumOf { it.launchCount }
    }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .clickable(onClick = onCycleCity)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("widget_world_clock_focus")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    text = if (skin == KiraVisualSkin.CYBER_MONO) "GIỜ QUỐC TẾ // FOCUS" else "Giờ Thế giới",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ink
                )
            }
            Text(
                text = "Chạm đổi múi giờ",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = subInk
            )
        }

        // Two live world cities side-by-side
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(cityA, cityB).forEach { city ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${city.cityName} (${city.code})",
                        style = MaterialTheme.typography.labelSmall,
                        color = subInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimeInZone(city.timeZoneId, nowMs),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if (skin == KiraVisualSkin.CYBER_MONO) JetBrainsMonoFontFamily else OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ink
                    )
                }
            }
        }

        // Real Launcher Usage summary strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (topApps.isEmpty()) {
                Text(
                    text = "Thống kê mở app sẽ tự cập nhật khi bạn dùng Launcher",
                    style = MaterialTheme.typography.labelSmall,
                    color = subInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "Top: " + topApps.joinToString(" • ") { "${it.first.label} (${it.second})" },
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLaunchApp(topApps.first().first) }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${totalLaunches} lượt",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * 8. Hardware Quick Toggles Bar Widget (4x1) — real Flashlight, Wi-Fi/Internet panel, Bluetooth & Dark Mode.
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
    val skin = LocalKiraSkin.current
    val ink = skinPrimaryInk(skin)
    val accent = if (skin == KiraVisualSkin.CYBER_MONO) KiraCrimson else MaterialTheme.colorScheme.primary

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxSize()
            .skinWidgetSurface(skin, glassOpacity)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("widget_quick_toggles")
    ) {
        QuickToggleButton(
            icon = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            label = if (isFlashlightOn) "Đèn: Bật" else "Đèn pin",
            active = isFlashlightOn,
            activeColor = KiraAmber,
            ink = ink,
            onClick = onToggleFlashlight,
            testTag = "quick_toggle_flashlight",
            modifier = Modifier.weight(1f)
        )
        QuickToggleButton(
            icon = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            label = networkLabel,
            active = isWifiConnected,
            activeColor = KiraEmerald,
            ink = ink,
            onClick = onOpenInternetPanel,
            testTag = "quick_toggle_wifi",
            modifier = Modifier.weight(1f)
        )
        QuickToggleButton(
            icon = Icons.Rounded.Bluetooth,
            label = "Bluetooth",
            active = false,
            activeColor = accent,
            ink = ink,
            onClick = onOpenBluetoothSettings,
            testTag = "quick_toggle_bluetooth",
            modifier = Modifier.weight(1f)
        )
        QuickToggleButton(
            icon = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            label = if (isDarkTheme) "Tối" else "Sáng",
            active = isDarkTheme,
            activeColor = accent,
            ink = ink,
            onClick = onToggleDarkMode,
            testTag = "quick_toggle_darkmode",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    ink: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeColor.copy(alpha = 0.24f) else ink.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                color = if (active) activeColor.copy(alpha = 0.65f) else ink.copy(alpha = 0.10f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else ink,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (active) ink else ink.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dialog for managing persistent user Countdown Events directly from the Calendar Countdown Widget.
 */
@Composable
fun CountdownEventDialog(
    events: List<CountdownEvent>,
    onAddEvent: (title: String, targetEpochDay: Long) -> Unit,
    onDeleteEvent: (id: String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { currentLocalEpochDay() }
    var title by remember { mutableStateOf("") }
    var selectedOffsetDays by remember { mutableIntStateOf(7) }
    val presets = listOf(1 to "+1 ngày", 3 to "+3 ngày", 7 to "+7 ngày", 14 to "+14 ngày", 30 to "+30 ngày")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sự kiện Đếm ngược", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Tên sự kiện (VD: Thi cuối kỳ, Sinh nhật)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("countdown_title_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.take(3).forEach { (days, lbl) ->
                        FilterChip(
                            selected = selectedOffsetDays == days,
                            onClick = { selectedOffsetDays = days },
                            label = { Text(lbl, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.drop(3).forEach { (days, lbl) ->
                        FilterChip(
                            selected = selectedOffsetDays == days,
                            onClick = { selectedOffsetDays = days },
                            label = { Text(lbl, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (events.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Danh sách hiện có:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    events.take(4).forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    item.statusBadge(today),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteEvent(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa sự kiện", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAddEvent(title, today + selectedOffsetDays.toLong())
                        title = ""
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("countdown_save_btn")
            ) {
                Text("Lưu sự kiện")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}
