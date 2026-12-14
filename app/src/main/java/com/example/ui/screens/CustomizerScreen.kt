package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HomeLayoutMode
import com.example.model.DarkModeOption
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.LauncherConfig
import com.example.model.MascotMoodStyle
import com.example.model.ThemeStyle
import com.example.model.WidgetType
import com.example.ui.GestureSlot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizerScreen(
    config: LauncherConfig,
    layoutMode: HomeLayoutMode,
    showDynamicIsland: Boolean,
    installedIconPacks: List<com.example.data.InstalledIconPack>,
    selectedIconPack: String,
    monochromeIcons: Boolean,
    userEmail: String?,
    onDismiss: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onLayoutModeChange: (HomeLayoutMode) -> Unit,
    onShowDynamicIslandChange: (Boolean) -> Unit,
    onSelectIconPack: (String) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onMonochromeIconsChange: (Boolean) -> Unit,
    onRequestAddSystemWidget: () -> Unit,
    onThemeStyleChange: (ThemeStyle) -> Unit,
    onDarkModeChange: (DarkModeOption) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onWallpaperChange: (String) -> Unit,
    onCustomWallpaperPicked: (String) -> Unit,
    onGridChange: (Int, Int) -> Unit,
    onIconShapeChange: (IconShapeStyle) -> Unit,
    onIconScaleChange: (Float) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onGlassAlphaChange: (Float) -> Unit,
    onToggleWidget: (String) -> Unit,
    onToggleMascot: (Boolean) -> Unit,
    onMascotMoodChange: (MascotMoodStyle) -> Unit,
    onGestureChange: (GestureSlot, GestureAction) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current

    // Zero-permission Android Photo Picker per Google Play policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onCustomWallpaperPicked(uri.toString())
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("customizer_screen"),
        topBar = {
            TopAppBar(
                title = { Text("Tùy biến Kira Launcher", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("customizer_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Default Home Launcher Banner
            item("default_home") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Đặt làm Launcher mặc định",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Biến Kira thành màn hình chính Android 14+ chỉ với 1 chạm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onOpenHomeSettings,
                            modifier = Modifier.testTag("set_default_home_btn")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thiết lập")
                        }
                    }
                }
            }

            // Layout Mode & Dynamic Island Section
            item("layout_mode_section") {
                SettingsCard(title = "Phong cách Màn hình chính & Dynamic Island") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HomeLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = layoutMode == mode,
                                onClick = { onLayoutModeChange(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("layout_mode_${mode.name}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = layoutMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SwitchRow(
                        title = "Kira Dynamic Island (Thanh trạng thái nổi)",
                        subtitle = "Hiển thị pin/°C/Hz & mở nhanh đèn pin, nhạc, Game Space",
                        checked = showDynamicIsland,
                        onCheckedChange = onShowDynamicIslandChange
                    )
                }
            }

            // Palette & Material You Section
            item("theme_section") {
                SettingsCard(title = "Bảng màu Anime & Material 3 You") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = config.resolvedThemeStyle() == style,
                                onClick = { onThemeStyleChange(style) },
                                label = { Text(style.displayName) },
                                modifier = Modifier.testTag("theme_chip_${style.name}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Chế độ Sáng / Tối", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkModeOption.entries.forEach { option ->
                            FilterChip(
                                selected = config.resolvedDarkMode() == option,
                                onClick = { onDarkModeChange(option) },
                                label = { Text(option.displayName) }
                            )
                        }
                    }
                    SwitchRow(
                        title = "Material You Dynamic Color",
                        subtitle = "Tự động lấy màu từ hình nền hệ thống Android 12–16",
                        checked = config.useDynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }

            // Wallpaper & Glass Section
            item("wallpaper_section") {
                SettingsCard(title = "Hình nền & Độ trong suốt Kính") {
                    val wallpapers = listOf(
                        "system" to "Hình nền gốc (Live)",
                        "sakura" to "Sakura Sky",
                        "cyber" to "Cyber Tokyo",
                        "matcha" to "Matcha Cozy",
                        "ocean_sora" to "Ocean Sora",
                        "starlight_aurora" to "Starlight",
                        "sunset_shrine" to "Sunset",
                        "material_mesh" to "Material Mesh"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallpapers.forEach { (id, name) ->
                            FilterChip(
                                selected = config.wallpaperId == id,
                                onClick = { onWallpaperChange(id) },
                                label = { Text(name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_custom_wallpaper_btn")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Chọn ảnh nền từ Thư viện (Photo Picker)")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    var localGlassAlpha by remember(config.glassBlurAlpha) {
                        mutableFloatStateOf(config.glassBlurAlpha.toFloat().coerceIn(0.25f, 0.95f))
                    }
                    Text(
                        text = "Độ đục nền kính Widget & Dock: ${(localGlassAlpha * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = localGlassAlpha,
                        onValueChange = { localGlassAlpha = it },
                        onValueChangeFinished = { onGlassAlphaChange(localGlassAlpha) },
                        valueRange = 0.25f..0.95f
                    )
                }
            }

            // Grid & Icon Style Section
            item("grid_section") {
                SettingsCard(title = "Lưới màn hình & Kiểu Biểu tượng") {
                    Text("Số cột lưới", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 5).forEach { cols ->
                            FilterChip(
                                selected = config.gridColumns == cols,
                                onClick = { onGridChange(cols, config.gridRows) },
                                label = { Text("$cols cột") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Hình dạng biểu tượng", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconShapeStyle.entries.forEach { shape ->
                            FilterChip(
                                selected = config.resolvedIconShape() == shape,
                                onClick = { onIconShapeChange(shape) },
                                label = { Text(shape.displayName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    var localIconScale by remember(config.iconScale) {
                        mutableFloatStateOf(config.iconScale.toFloat().coerceIn(0.8f, 1.3f))
                    }
                    Text(
                        text = "Kích thước icon: ${(localIconScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = localIconScale,
                        onValueChange = { localIconScale = it },
                        onValueChangeFinished = { onIconScaleChange(localIconScale) },
                        valueRange = 0.8f..1.3f
                    )
                    SwitchRow(
                        title = "Hiển thị tên ứng dụng trên màn hình chính",
                        subtitle = "Tắt để giao diện cực gọn gàng kiểu tối giản",
                        checked = config.showLabels,
                        onCheckedChange = onShowLabelsChange
                    )
                }
            }

            // Real 3rd-Party Android Icon Pack & Material You Monochrome Section
            item("icon_pack_section") {
                SettingsCard(title = "Gói Icon Pack thật & Icon Đơn Sắc Material You") {
                    SwitchRow(
                        title = "Icon đơn sắc theo chủ đề (Android 13+)",
                        subtitle = "Đồng bộ màu toàn bộ biểu tượng theo bảng màu & hình nền hiện tại",
                        checked = monochromeIcons,
                        onCheckedChange = onMonochromeIconsChange
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Gói Icon Pack đã cài (${installedIconPacks.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedButton(
                            onClick = onRefreshIconPacks,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("refresh_icon_packs_btn")
                        ) {
                            Text("Quét lại", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedIconPack.isBlank(),
                            onClick = { onSelectIconPack("") },
                            label = { Text("Mặc định hệ thống") },
                            modifier = Modifier.testTag("icon_pack_system")
                        )
                        installedIconPacks.forEach { pack ->
                            FilterChip(
                                selected = selectedIconPack == pack.packageName,
                                onClick = { onSelectIconPack(pack.packageName) },
                                label = { Text(pack.label) },
                                modifier = Modifier.testTag("icon_pack_${pack.packageName}")
                            )
                        }
                    }
                    if (installedIconPacks.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hỗ trợ các gói Icon Pack chuẩn Nova / Lawnchair / ADW từ Google Play (như Delta, Whicons, CandyCons, Pixel Icon Pack…). Cài đặt rồi nhấn Quét lại!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Built-in Anime Widgets + Real Android Widgets Section
            item("widgets_section") {
                SettingsCard(title = "Widget Android thật & Kệ tiện ích Kira") {
                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            onRequestAddSystemWidget()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customizer_add_android_widget_btn")
                    ) {
                        Text("+ Thêm Widget từ ứng dụng đã cài (Spotify, Lịch, Thời tiết…)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    WidgetType.entries.forEach { widget ->
                        SwitchRow(
                            title = widget.displayName,
                            subtitle = widget.description,
                            checked = widget.id in config.enabledWidgets,
                            onCheckedChange = { onToggleWidget(widget.id) }
                        )
                    }
                }
            }

            // Interactive Mascot Section
            item("mascot_section") {
                SettingsCard(title = "Nhân vật Mascot Kira-chan") {
                    SwitchRow(
                        title = "Hiện Kira-chan trên màn hình chính",
                        subtitle = "Chạm để trò chuyện, kéo thả để đặt vị trí yêu thích",
                        checked = config.mascotEnabled,
                        onCheckedChange = onToggleMascot
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Tính cách lời thoại", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MascotMoodStyle.entries.forEach { mood ->
                            FilterChip(
                                selected = config.resolvedMascotMood() == mood,
                                onClick = { onMascotMoodChange(mood) },
                                label = { Text(mood.displayName) }
                            )
                        }
                    }
                }
            }

            // Smart Gestures Section
            item("gestures_section") {
                SettingsCard(title = "Cử chỉ thông minh trên màn hình chính") {
                    GesturePickerRow("Vuốt lên", config.resolvedSwipeUp()) {
                        onGestureChange(GestureSlot.SWIPE_UP, it)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    GesturePickerRow("Vuốt xuống", config.resolvedSwipeDown()) {
                        onGestureChange(GestureSlot.SWIPE_DOWN, it)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    GesturePickerRow("Chạm đúp vùng trống", config.resolvedDoubleTap()) {
                        onGestureChange(GestureSlot.DOUBLE_TAP, it)
                    }
                }
            }

            // Account & Cloud Sync Section
            item("account_section") {
                SettingsCard(title = "Tài khoản & Đồng bộ Đám mây") {
                    Text(
                        text = userEmail ?: "Đã đăng nhập tài khoản Google",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Đăng xuất tài khoản Google")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GesturePickerRow(
    label: String,
    selected: GestureAction,
    onSelected: (GestureAction) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GestureAction.entries.forEach { action ->
                FilterChip(
                    selected = selected == action,
                    onClick = { onSelected(action) },
                    label = { Text(action.displayName, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
