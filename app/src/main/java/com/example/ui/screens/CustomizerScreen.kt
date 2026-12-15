package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.automirrored.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HomeLayoutMode
import com.example.data.IconPackManager
import com.example.data.InstalledIconPack
import com.example.model.BuiltInPreset
import com.example.model.BuiltInPresets
import com.example.model.CloudLayoutBackup
import com.example.model.DarkModeOption
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraVisualSkin
import com.example.model.LauncherConfig
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.ui.components.CuratedWallpaperCatalog
import com.example.ui.components.KiraAppIconGraphic
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.liquidGlass
import com.example.ui.theme.atelierSurface
import com.example.ui.theme.shapeForIconStyle
import kotlin.math.roundToInt

/**
 * Kira Studio 5.0 — Grouped Flagship OS Settings & Visual Customizer.
 * Includes live Liquid Glass 2.0 preview & opacity tuning, Notification Access & Live Media controls,
 * Quick Edge Handle toggle, Multi-Touch Gesture mapping, Page Manager shortcut, Icon Packs & PIN Vault.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizerScreen(
    config: LauncherConfig,
    visualSkin: KiraVisualSkin,
    layoutMode: HomeLayoutMode,
    allApps: List<InstalledAppInfo>,
    previewApps: List<InstalledAppInfo>,
    iconPacks: List<InstalledIconPack>,
    selectedIconPackPkg: String,
    monochromeIcons: Boolean,
    glassOpacity: Float,
    notificationAccessEnabled: Boolean,
    showNotificationBadges: Boolean,
    showLiveMediaCapsule: Boolean,
    showHomeSearchPill: Boolean,
    showQuickEdgeHandle: Boolean,
    twoFingerUpAction: GestureAction,
    iconPackManager: IconPackManager,
    userDisplayName: String,
    userEmail: String,
    onSelectVisualSkin: (KiraVisualSkin) -> Unit,
    onApplyPreset: (BuiltInPreset) -> Unit,
    onSetLayoutMode: (HomeLayoutMode) -> Unit,
    onSetDarkMode: (DarkModeOption) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetIconShape: (IconShapeStyle) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetShowLabels: (Boolean) -> Unit,
    onSetGlassOpacity: (Float) -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onSetShowNotificationBadges: (Boolean) -> Unit,
    onSetShowLiveMediaCapsule: (Boolean) -> Unit,
    onSetShowHomeSearchPill: (Boolean) -> Unit,
    onSetShowQuickEdgeHandle: (Boolean) -> Unit,
    onSetTwoFingerUpAction: (GestureAction) -> Unit,
    onOpenPageManager: () -> Unit,
    onResetHomeLayout: () -> Unit,
    onSelectWallpaper: (String) -> Unit = {},
    onUseSystemWallpaper: () -> Unit,
    onOpenSystemWallpaperPicker: () -> Unit,
    onPickPhotoWallpaper: () -> Unit,
    onSelectIconPack: (String) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onSetMonochromeIcons: (Boolean) -> Unit,
    onSetDoubleTapAction: (GestureAction) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSetPin: (String) -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    cloudBackups: List<CloudLayoutBackup> = emptyList(),
    onSaveCloudBackup: (String) -> Unit = {},
    onRestoreCloudBackup: (CloudLayoutBackup) -> Unit = {},
    onDeleteCloudBackup: (String) -> Unit = {},
    onTriggerAiOrganize: () -> Unit = {},
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            backProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    var showIconPackSheet by remember { mutableStateOf(false) }
    var showHiddenAppsSheet by remember { mutableStateOf(false) }
    var hiddenUnlocked by remember { mutableStateOf(!config.hasVaultPin()) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var backupNameInput by remember { mutableStateOf("") }

    val selectedPackLabel = remember(iconPacks, selectedIconPackPkg) {
        if (selectedIconPackPkg.isBlank()) "Biểu tượng gốc"
        else iconPacks.firstOrNull { it.packageName == selectedIconPackPkg }?.label ?: selectedIconPackPkg
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backProgress
                val s = 1f - p * 0.10f
                scaleX = s
                scaleY = s
                translationX = p * 84f
                alpha = 1f - p * 0.30f
            }
            .testTag("customizer_screen")
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Header
            item(key = "studio_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .testTag("studio_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Cài đặt màn hình chính",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Phong cách ${visualSkin.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Interactive Mini Atelier Home Preview
            item(key = "studio_preview") {
                val atelier = com.example.ui.theme.LocalKiraAtelier.current
                val previewShape = RoundedCornerShape(atelier.cardRadiusDp.dp)
                val darkInk = com.example.ui.theme.effectiveSupportsDarkWallpaperInk(
                    wallpaperId = config.wallpaperId,
                    skin = visualSkin,
                    systemContrast = com.example.ui.theme.LocalWallpaperContrast.current
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .clip(previewShape)
                        .background(atelier.canvasBg)
                        .border(0.85.dp, atelier.hairlineStrong, previewShape)
                ) {
                    WallpaperBackdrop(
                        wallpaperId = config.wallpaperId,
                        customWallpaperUri = config.customWallpaperUri
                    )
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "09:41",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Light,
                                color = if (darkInk) Color(0xFF1A1714) else Color(0xFFFAF8F4)
                            )
                            Surface(
                                shape = RoundedCornerShape(atelier.pillRadiusDp.dp),
                                color = atelier.surfacePrimary.copy(alpha = 0.84f)
                            ) {
                                Text(
                                    text = "${atelier.editionStamp} · ${config.gridColumns} cột",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = atelier.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier
                                .fillMaxWidth()
                                .atelierSurface(
                                    spec = atelier,
                                    cornerRadiusDp = atelier.dockRadiusDp - 6,
                                    glassOpacity = glassOpacity
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            previewApps.take(config.gridColumns.coerceIn(4, 5)).forEach { app ->
                                KiraAppIconGraphic(
                                    app = app,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = selectedIconPackPkg,
                                    monochrome = monochromeIcons,
                                    iconShape = config.resolvedIconShape(),
                                    size = (40.dp * config.iconScale.toFloat().coerceIn(0.85f, 1.15f))
                                )
                            }
                        }
                    }
                }
            }

            // Section 0: 4 Core Visual Modes
            item(key = "studio_visual_skins") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioSectionLabel("PHONG CÁCH HIỂN THỊ")
                    val orderedSkins = listOf(
                        KiraVisualSkin.CYBER_MONO,
                        KiraVisualSkin.LIQUID_GLASS,
                        KiraVisualSkin.MATERIAL_PURE,
                        KiraVisualSkin.NIAGARA_FLOW
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(orderedSkins, key = { it.name }) { skin ->
                            val modeSpec = com.example.ui.theme.atelierSpecFor(skin)
                            val active = visualSkin == skin
                            val shape = RoundedCornerShape(modeSpec.cardRadiusDp.dp)
                            Surface(
                                shape = shape,
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .width(176.dp)
                                    .border(
                                        width = if (active) 1.4.dp else 0.75.dp,
                                        color = if (active) modeSpec.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = shape
                                    )
                                    .clip(shape)
                                    .clickable { onSelectVisualSkin(skin) }
                                    .testTag("studio_skin_${skin.name}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(modeSpec.accent)
                                        )
                                        Text(
                                            text = modeSpec.editionStamp,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = modeSpec.accent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = skin.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = skin.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Curated OS Presets
            item(key = "studio_presets") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioSectionLabel("PHONG CÁCH 1 CHẠM")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BuiltInPresets.all, key = { it.id }) { preset ->
                            val active = config.activePresetId == preset.id
                            val shape = RoundedCornerShape(20.dp)
                            Surface(
                                shape = shape,
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .width(156.dp)
                                    .border(
                                        width = if (active) 1.5.dp else 0.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = shape
                                    )
                                    .clip(shape)
                                    .clickable { onApplyPreset(preset) }
                                    .testTag("studio_preset_${preset.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = preset.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = preset.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Live Notifications, Media Capsule & Quick Edge Handle (NEW v5.0)
            item(key = "studio_live_os") {
                StudioGroupCard(title = "THÔNG BÁO, MEDIA & THANH CẠNH") {
                    StudioNavRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Quyền đọc Thông báo & Media",
                        subtitle = if (notificationAccessEnabled) {
                            "Đã bật — hiển thị số thông báo & trình phát nhạc thật"
                        } else {
                            "Chưa bật — chạm để cấp quyền trong Cài đặt Android"
                        },
                        onClick = onOpenNotificationAccessSettings,
                        testTag = "studio_notification_access_row"
                    )
                    StudioDivider()
                    StudioToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Huy hiệu thông báo chưa đọc",
                        subtitle = "Hiện chấm đỏ số lượng tin chưa đọc trên icon & thư mục",
                        checked = showNotificationBadges,
                        onCheckedChange = onSetShowNotificationBadges
                    )
                    StudioDivider()
                    StudioToggleRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "Viên thuốc Điều khiển Nhạc",
                        subtitle = "Tự hiện dưới đồng hồ khi Spotify / YouTube / Nhạc đang phát",
                        checked = showLiveMediaCapsule,
                        onCheckedChange = onSetShowLiveMediaCapsule
                    )
                    StudioDivider()
                    StudioToggleRow(
                        icon = Icons.AutoMirrored.Rounded.ViewSidebar,
                        title = "Thanh cạnh nhanh (Quick Edge)",
                        subtitle = "Tay cầm gọn cạnh phải mở nhanh app gần đây & Kira AI",
                        checked = showQuickEdgeHandle,
                        onCheckedChange = onSetShowQuickEdgeHandle
                    )
                }
            }

            // Section 3: Home Layout, Liquid Glass & Grid
            item(key = "studio_layout") {
                StudioGroupCard(title = "BỐ CỤC & LIQUID GLASS 2.0") {
                    // Segmented Layout Mode Switch
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        HomeLayoutMode.entries.forEach { mode ->
                            val selected = mode == layoutMode
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSetLayoutMode(mode) }
                                    .testTag("layout_mode_${mode.name}")
                            ) {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    StudioDivider()

                    StudioNavRow(
                        icon = Icons.Rounded.GridView,
                        title = "Quản lý trang màn hình chính",
                        subtitle = "Chụm 2 ngón tay hoặc nhấn giữ hình nền để sửa bố cục",
                        onClick = {
                            onBack()
                            onOpenPageManager()
                        },
                        testTag = "studio_page_manager_row"
                    )

                    StudioDivider()

                    StudioToggleRow(
                        icon = Icons.Rounded.Search,
                        title = "Thanh Tìm kiếm / Kira AI trên Home",
                        subtitle = "Tắt để màn hình chính tối giản hoàn toàn (vuốt xuống vẫn mở AI)",
                        checked = showHomeSearchPill,
                        onCheckedChange = onSetShowHomeSearchPill
                    )

                    StudioDivider()

                    StudioNavRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Kira AI Tự động Sắp xếp Màn hình chính",
                        subtitle = "Gom nhóm ứng dụng thật thành thư mục & tối ưu Dock trong 1 chạm",
                        onClick = {
                            onBack()
                            onTriggerAiOrganize()
                        },
                        testTag = "studio_ai_organize_row"
                    )

                    StudioDivider()

                    StudioNavRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = "Khôi phục lưới tự do chuẩn",
                        subtitle = "Sắp xếp lại Đồng hồ trên cùng, khoảng thở giữa & app dưới cùng",
                        onClick = onResetHomeLayout,
                        testTag = "studio_reset_grid_row"
                    )

                    StudioDivider()

                    // Liquid Glass 2.0 Opacity Slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("Độ đậm kính Liquid Glass", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                "${(glassOpacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = glassOpacity.coerceIn(0.16f, 0.65f),
                            onValueChange = onSetGlassOpacity,
                            valueRange = 0.16f..0.65f,
                            modifier = Modifier.testTag("studio_glass_opacity_slider")
                        )
                    }

                    StudioDivider()

                    // Grid Columns 4 / 5
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text("Số cột lưới", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4, 5).forEach { cols ->
                                val selected = config.gridColumns == cols
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSetGridColumns(cols) }
                                ) {
                                    Text(
                                        text = "$cols cột",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    StudioDivider()

                    // Icon Scale Slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kích thước biểu tượng", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                "${(config.iconScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = config.iconScale.toFloat().coerceIn(0.85f, 1.18f),
                            onValueChange = onSetIconScale,
                            valueRange = 0.85f..1.18f
                        )
                    }

                    StudioDivider()

                    StudioToggleRow(
                        icon = Icons.Rounded.Visibility,
                        title = "Hiện tên ứng dụng",
                        subtitle = "Tắt để tối giản hóa màn hình chính",
                        checked = config.showLabels,
                        onCheckedChange = onSetShowLabels
                    )
                }
            }

            // Section 4: Icons, Icon Packs & Shape
            item(key = "studio_icons") {
                StudioGroupCard(title = "BIỂU TƯỢNG & GÓI ICON PACK") {
                    StudioNavRow(
                        icon = Icons.Rounded.Apps,
                        title = "Gói Icon Pack (Play Store)",
                        subtitle = selectedPackLabel,
                        onClick = {
                            onRefreshIconPacks()
                            showIconPackSheet = true
                        },
                        testTag = "studio_icon_pack_row"
                    )
                    StudioDivider()
                    StudioToggleRow(
                        icon = Icons.Rounded.ColorLens,
                        title = "Biểu tượng Đơn sắc Material You",
                        subtitle = "Tự động đồng bộ màu theo chủ đề hệ thống",
                        checked = monochromeIcons,
                        onCheckedChange = onSetMonochromeIcons
                    )
                    StudioDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Hình dáng biểu tượng", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                IconShapeStyle.SQUIRCLE,
                                IconShapeStyle.CIRCLE,
                                IconShapeStyle.ROUNDED_SQUARE,
                                IconShapeStyle.TEARDROP
                            ).forEach { shapeStyle ->
                                val selected = config.resolvedIconShape() == shapeStyle
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
                                        )
                                        .clickable { onSetIconShape(shapeStyle) }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(shapeForIconStyle(shapeStyle))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = shapeStyle.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Wallpaper & Color
            item(key = "studio_wallpaper") {
                val atelier = com.example.ui.theme.LocalKiraAtelier.current
                StudioGroupCard(title = "HÌNH NỀN & MÀU SẮC") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Bộ sưu tập tuyển chọn",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${CuratedWallpaperCatalog.size} tác phẩm",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(CuratedWallpaperCatalog, key = { it.id }) { wp ->
                                val selected = config.wallpaperId == wp.id
                                Box(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(136.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 2.2.dp else 0.75.dp,
                                            color = if (selected) atelier.accent else atelier.hairline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectWallpaper(wp.id) }
                                        .testTag("studio_wp_${wp.id}")
                                ) {
                                    Image(
                                        painter = painterResource(wp.drawableRes),
                                        contentDescription = wp.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.55f to Color.Transparent,
                                                    1.0f to Color.Black.copy(alpha = 0.72f)
                                                )
                                            )
                                    )
                                    if (selected) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(atelier.accent)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Đang dùng",
                                                tint = atelier.onAccent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = wp.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 7.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Dùng hình nền gốc hệ thống",
                        subtitle = if (config.wallpaperId == "system") "Đang bật — hỗ trợ hình nền động" else "Khôi phục hình nền gốc của máy",
                        onClick = onUseSystemWallpaper
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.Image,
                        title = "Chọn ảnh từ Thư viện",
                        subtitle = "Android Photo Picker an toàn, không cần quyền lưu trữ",
                        onClick = onPickPhotoWallpaper
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = "Mở bộ chọn hình nền Android",
                        subtitle = "Đổi trực tiếp hình nền tĩnh hoặc Live Wallpaper hệ thống",
                        onClick = onOpenSystemWallpaperPicker
                    )
                    StudioDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Chế độ nền", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DarkModeOption.entries.forEach { opt ->
                                val sel = config.resolvedDarkMode() == opt
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSetDarkMode(opt) }
                                ) {
                                    Text(
                                        text = when (opt) {
                                            DarkModeOption.SYSTEM -> "Máy"
                                            DarkModeOption.LIGHT -> "Sáng"
                                            DarkModeOption.DARK -> "Tối"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    StudioDivider()
                    StudioToggleRow(
                        icon = Icons.Rounded.ColorLens,
                        title = "Màu động Material You",
                        subtitle = "Trích xuất bảng màu trực tiếp từ hình nền Android 12+",
                        checked = config.useDynamicColor,
                        onCheckedChange = onSetDynamicColor
                    )
                }
            }

            // Section 5.5: Firestore Cloud Layout Backup & Restore (Kira 6.5 Ultimate)
            item(key = "studio_cloud_backups") {
                StudioGroupCard(title = "SAO LƯU & KHÔI PHỤC ĐÁM MÂY (FIRESTORE)") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Chụp toàn bộ Skin, Dock & lưới tự do lên tài khoản Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = backupNameInput,
                                onValueChange = { backupNameInput = it.take(48) },
                                placeholder = { Text("VD: Setup Tối giản 2026") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_backup_name_input")
                            )
                            Button(
                                onClick = {
                                    val label = backupNameInput.trim().ifBlank { "Bản chụp ${visualSkin.displayName}" }
                                    onSaveCloudBackup(label)
                                    backupNameInput = ""
                                },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("studio_save_backup_btn")
                            ) {
                                Text("Lưu")
                            }
                        }
                    }

                    if (cloudBackups.isEmpty()) {
                        StudioDivider()
                        Text(
                            text = "Chưa có bản sao lưu nào trên Đám mây. Chạm \"Lưu\" để tạo bản chụp đầu tiên!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        cloudBackups.take(8).forEach { backup ->
                            StudioDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("studio_backup_item_${backup.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = backup.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${backup.resolvedSkin().displayName} • ${backup.gridColumns} cột • ${backup.slotCount} mục",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRestoreCloudBackup(backup) },
                                    modifier = Modifier.testTag("studio_restore_backup_${backup.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restore,
                                        contentDescription = "Khôi phục bản sao lưu",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCloudBackup(backup.id) },
                                    modifier = Modifier.testTag("studio_delete_backup_${backup.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Xóa bản sao lưu",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 6: Privacy, Multi-Touch Gestures & System
            item(key = "studio_system") {
                StudioGroupCard(title = "CỬ CHỈ ĐA ĐIỂM, RIÊNG TƯ & ĐÁM MÂY") {
                    StudioNavRow(
                        icon = Icons.Rounded.Lock,
                        title = "Ứng dụng ẩn & Mã PIN khóa app",
                        subtitle = "${config.hiddenPackages.size} ứng dụng đang ẩn • Dùng chung cho Khóa từng app",
                        onClick = {
                            hiddenUnlocked = !config.hasVaultPin()
                            pinInput = ""
                            pinError = null
                            showHiddenAppsSheet = true
                        }
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Cử chỉ chạm đúp màn hình chính",
                        subtitle = config.resolvedDoubleTap().displayName,
                        onClick = {
                            val next = when (config.resolvedDoubleTap()) {
                                GestureAction.OPEN_SPOTLIGHT -> GestureAction.OPEN_GAMESPACE
                                GestureAction.OPEN_GAMESPACE -> GestureAction.OPEN_DRAWER
                                else -> GestureAction.OPEN_SPOTLIGHT
                            }
                            onSetDoubleTapAction(next)
                        }
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.SwipeUp,
                        title = "Cử chỉ vuốt lên 2 ngón tay",
                        subtitle = twoFingerUpAction.displayName,
                        onClick = {
                            val next = when (twoFingerUpAction) {
                                GestureAction.OPEN_GAMESPACE -> GestureAction.OPEN_PRESETS
                                GestureAction.OPEN_PRESETS -> GestureAction.OPEN_SPOTLIGHT
                                GestureAction.OPEN_SPOTLIGHT -> GestureAction.OPEN_DRAWER
                                else -> GestureAction.OPEN_GAMESPACE
                            }
                            onSetTwoFingerUpAction(next)
                        },
                        testTag = "studio_two_finger_gesture_row"
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.Rounded.Home,
                        title = "Đặt Kira làm Launcher mặc định",
                        subtitle = "Mở cài đặt Màn hình chính của Android",
                        onClick = onOpenDefaultLauncherSettings,
                        testTag = "studio_default_home_row"
                    )
                    StudioDivider()
                    StudioNavRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = if (userDisplayName.isNotBlank()) userDisplayName else "Tài khoản Google",
                        subtitle = if (userEmail.isNotBlank()) "$userEmail • Chạm để đăng xuất" else "Đang đồng bộ đám mây",
                        onClick = onSignOut
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }

    // Play Store Icon Pack Picker Sheet
    if (showIconPackSheet) {
        ModalBottomSheet(
            onDismissRequest = { showIconPackSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Chọn gói Icon Pack", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onRefreshIconPacks) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Quét lại")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                IconPackRowItem(
                    label = "Biểu tượng gốc hệ thống",
                    selected = selectedIconPackPkg.isBlank(),
                    onClick = {
                        onSelectIconPack("")
                        showIconPackSheet = false
                    }
                )

                if (iconPacks.isEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Chưa tìm thấy gói Icon Pack từ Play Store trên máy (hỗ trợ chuẩn Nova / ADW / Lawnchair).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        items(iconPacks, key = { it.packageName }) { pack ->
                            IconPackRowItem(
                                label = pack.label,
                                selected = selectedIconPackPkg == pack.packageName,
                                onClick = {
                                    onSelectIconPack(pack.packageName)
                                    showIconPackSheet = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // PIN-Protected Hidden Apps Sheet
    if (showHiddenAppsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHiddenAppsSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Ứng dụng ẩn & Mã PIN", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))

                if (!hiddenUnlocked) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(6); pinError = null },
                        label = { Text("Nhập mã PIN để mở khóa") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                        supportingText = pinError?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (onVerifyPin(pinInput)) {
                                hiddenUnlocked = true
                            } else {
                                pinError = "Mã PIN không đúng"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mở khóa")
                    }
                } else {
                    if (!config.hasVaultPin()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                                placeholder = { Text("Đặt PIN (4–6 số)…") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = pinInput.length >= 4,
                                onClick = {
                                    onSetPin(pinInput)
                                    pinInput = ""
                                }
                            ) {
                                Text("Lưu PIN")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    val hiddenSet = remember(config.hiddenPackages) { config.hiddenPackages.toHashSet() }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        items(allApps, key = { it.packageName }) { app ->
                            val isHidden = app.packageName in hiddenSet
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleHiddenApp(app.packageName) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                KiraAppIconGraphic(
                                    app = app,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = selectedIconPackPkg,
                                    monochrome = monochromeIcons,
                                    iconShape = config.resolvedIconShape(),
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = if (isHidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
private fun StudioSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun StudioGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionLabel(title)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun StudioDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun StudioNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StudioToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun IconPackRowItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}
