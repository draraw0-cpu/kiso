package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.ActiveNotificationItem
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.AppShortcutItem
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierTranslucentOverlayScrim

/**
 * Kira OS 6.0 Floating App Action Menu:
 * - Real Android App Shortcuts (LauncherApps.getShortcuts + startShortcut)
 * - Interactive Notifications (tap to open PendingIntent, tap X to dismiss via cancelNotification)
 * - Inline Per-App Customizer (custom label, hide label, PIN App Lock, Per-Icon Swipe-Up Gesture)
 */
@Composable
fun OsAppActionMenu(
    app: InstalledAppInfo?,
    customization: AppCustomization,
    notificationPreview: String?,
    activeNotifications: List<ActiveNotificationItem> = emptyList(),
    shortcuts: List<AppShortcutItem> = emptyList(),
    hasShortcutPermission: Boolean = true,
    allApps: List<InstalledAppInfo> = emptyList(),
    isPinnedHome: Boolean,
    isInDock: Boolean,
    isPinnedGame: Boolean,
    folders: List<AppFolder>,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    onOpenNotification: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onLaunchShortcut: (AppShortcutItem) -> Unit = {},
    onOpenDefaultLauncherSettings: () -> Unit = {},
    onTogglePinHome: (InstalledAppInfo) -> Unit,
    onToggleDock: (InstalledAppInfo) -> Unit,
    onAddToFolder: (AppFolder, InstalledAppInfo) -> Unit,
    onToggleGame: (InstalledAppInfo) -> Unit,
    onSaveCustomization: (
        packageName: String,
        customLabel: String,
        hideLabel: Boolean,
        lockedWithPin: Boolean,
        swipeUpTarget: String
    ) -> Unit,
    onHideApp: (InstalledAppInfo) -> Unit,
    onOpenInfo: (InstalledAppInfo) -> Unit,
    onUninstall: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    if (app != null) {
        BackHandler { onDismiss() }
    }

    AnimatedVisibility(
        visible = app != null,
        enter = fadeIn() + scaleIn(
            initialScale = 0.90f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium)
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        val targetApp = app ?: return@AnimatedVisibility
        val cardShape = RoundedCornerShape(28.dp)
        var editingApp by remember(targetApp.packageName) { mutableStateOf(false) }
        var draftLabel by remember(targetApp.packageName, customization.customLabel) {
            mutableStateOf(customization.customLabel.ifBlank { targetApp.label })
        }
        var draftHideLabel by remember(targetApp.packageName, customization.hideLabel) {
            mutableStateOf(customization.hideLabel)
        }
        var draftLocked by remember(targetApp.packageName, customization.lockedWithPin) {
            mutableStateOf(customization.lockedWithPin)
        }
        var draftSwipeUp by remember(targetApp.packageName, customization.swipeUpTarget) {
            mutableStateOf(customization.swipeUpTarget)
        }

        val atelier = LocalKiraAtelier.current
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(atelierTranslucentOverlayScrim(atelier))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp)
                .testTag("os_app_action_menu")
        ) {
            Surface(
                shape = cardShape,
                color = atelier.surfacePrimary.copy(alpha = 0.94f),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 350.dp)
                    .heightIn(max = 610.dp)
                    .fillMaxWidth()
                    .border(0.9.dp, atelier.hairlineStrong, cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                if (editingApp) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Tùy chỉnh ứng dụng",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = draftLabel,
                            onValueChange = { draftLabel = it.take(28) },
                            label = { Text("Tên hiển thị riêng") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("per_app_label_input")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ẩn tên dưới biểu tượng", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = draftHideLabel, onCheckedChange = { draftHideLabel = it })
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Khóa bằng mã PIN", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Yêu cầu nhập PIN trước khi mở",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = draftLocked, onCheckedChange = { draftLocked = it })
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Per-Icon Swipe-Up Gesture Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SwipeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Vuốt lên trên Icon để mở nhanh",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        val currentTargetName = remember(draftSwipeUp, allApps) {
                            when {
                                draftSwipeUp.isBlank() -> "Không gắn cử chỉ"
                                draftSwipeUp == "CMD:spotlight" -> "Spotlight AI 2.0"
                                draftSwipeUp == "CMD:gamespace" -> "Game Space Pro 3.0"
                                draftSwipeUp == "CMD:studio" -> "Kira Studio"
                                draftSwipeUp.startsWith("APP:") -> {
                                    val pkg = draftSwipeUp.removePrefix("APP:")
                                    allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                }
                                else -> draftSwipeUp
                            }
                        }
                        Text(
                            text = "Đang chọn: $currentTargetName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = draftSwipeUp.isBlank(),
                                onClick = { draftSwipeUp = "" },
                                label = { Text("Tắt") }
                            )
                            FilterChip(
                                selected = draftSwipeUp == "CMD:spotlight",
                                onClick = { draftSwipeUp = "CMD:spotlight" },
                                label = { Text("Spotlight AI") }
                            )
                            FilterChip(
                                selected = draftSwipeUp == "CMD:gamespace",
                                onClick = { draftSwipeUp = "CMD:gamespace" },
                                label = { Text("Game Space") }
                            )
                            FilterChip(
                                selected = draftSwipeUp == "CMD:studio",
                                onClick = { draftSwipeUp = "CMD:studio" },
                                label = { Text("Kira Studio") }
                            )
                        }

                        val candidateApps = remember(allApps, targetApp.packageName) {
                            allApps.filter { it.packageName != targetApp.packageName }.take(18)
                        }
                        if (candidateApps.isNotEmpty()) {
                            Text(
                                text = "Hoặc mở ứng dụng khác:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                candidateApps.forEach { other ->
                                    val token = "APP:${other.packageName}"
                                    FilterChip(
                                        selected = draftSwipeUp == token,
                                        onClick = { draftSwipeUp = token },
                                        label = {
                                            Text(
                                                other.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { editingApp = false }) { Text("Quay lại") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onSaveCustomization(
                                        targetApp.packageName,
                                        draftLabel,
                                        draftHideLabel,
                                        draftLocked,
                                        draftSwipeUp
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("per_app_save_btn")
                            ) {
                                Text("Lưu")
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        // Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            KiraAppIconGraphic(
                                app = targetApp,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochrome = monochrome,
                                iconShape = iconShape,
                                size = 40.dp,
                                isLocked = customization.lockedWithPin
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = targetApp.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${targetApp.category.displayName}${if (customization.launchCount > 0) " • Đã mở ${customization.launchCount} lần" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Interactive Real Notifications (Tap to open PendingIntent, X to dismiss)
                        if (activeNotifications.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                activeNotifications.take(3).forEach { notif ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOpenNotification(notif.key)
                                                onDismiss()
                                            }
                                            .testTag("interactive_notif_item")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = notif.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (notif.text.isNotBlank()) {
                                                    Text(
                                                        text = notif.text,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDismissNotification(notif.key) },
                                                modifier = Modifier.size(32.dp).testTag("dismiss_notif_btn")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Xóa thông báo",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!notificationPreview.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = notificationPreview,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Real Android App Shortcuts (LauncherApps.getShortcuts)
                        if (shortcuts.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Text(
                                text = "Lối tắt ứng dụng",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 4.dp)
                            )
                            shortcuts.take(4).forEach { shortcut ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLaunchShortcut(shortcut)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 18.dp, vertical = 9.dp)
                                        .testTag("app_shortcut_item")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                    ) {
                                        if (shortcut.icon != null) {
                                            Image(
                                                bitmap = shortcut.icon,
                                                contentDescription = shortcut.shortLabel,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.Bolt,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = shortcut.shortLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else if (!hasShortcutPermission) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .clickable {
                                        onOpenDefaultLauncherSettings()
                                        onDismiss()
                                    }
                                    .testTag("enable_shortcuts_default_home_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Đặt Kira làm Launcher mặc định để mở Lối tắt ứng dụng",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        MenuActionRow(
                            icon = Icons.Outlined.Edit,
                            label = if (customization.swipeUpTarget.isNotBlank()) {
                                "Tùy chỉnh, Khóa PIN & Vuốt lên"
                            } else {
                                "Tùy chỉnh tên, Vuốt lên & PIN"
                            },
                            onClick = { editingApp = true }
                        )
                        MenuActionRow(
                            icon = Icons.Outlined.PushPin,
                            label = if (isPinnedHome) "Gỡ khỏi Màn hình chính" else "Ghim ra Màn hình chính",
                            onClick = { onTogglePinHome(targetApp); onDismiss() }
                        )
                        MenuActionRow(
                            icon = Icons.Rounded.Dock,
                            label = if (isInDock) "Gỡ khỏi Thanh Dock" else "Ghim vào Thanh Dock",
                            onClick = { onToggleDock(targetApp); onDismiss() }
                        )
                        if (folders.isNotEmpty()) {
                            val targetFolder = folders.first()
                            MenuActionRow(
                                icon = Icons.Rounded.FolderOpen,
                                label = "Thêm vào \"${targetFolder.name}\"",
                                onClick = { onAddToFolder(targetFolder, targetApp); onDismiss() }
                            )
                        }
                        MenuActionRow(
                            icon = Icons.Rounded.SportsEsports,
                            label = if (isPinnedGame) "Gỡ khỏi Game Space" else "Ghim vào Game Space",
                            onClick = { onToggleGame(targetApp); onDismiss() }
                        )
                        MenuActionRow(
                            icon = Icons.Outlined.VisibilityOff,
                            label = "Ẩn ứng dụng",
                            onClick = { onHideApp(targetApp); onDismiss() }
                        )
                        MenuActionRow(
                            icon = Icons.Outlined.Info,
                            label = "Thông tin ứng dụng",
                            onClick = { onOpenInfo(targetApp); onDismiss() }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Spacer(modifier = Modifier.height(2.dp))

                        MenuActionRow(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Gỡ cài đặt",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { onUninstall(targetApp); onDismiss() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
