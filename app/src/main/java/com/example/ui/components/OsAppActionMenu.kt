package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.AppCustomization
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo

/**
 * Liquid Glass 2.0 Floating App Context Menu with:
 * - Live Notification Preview banner (when unread notifications exist)
 * - Inline Per-App Customizer (custom label, hide label, PIN App Lock)
 */
@Composable
fun OsAppActionMenu(
    app: InstalledAppInfo?,
    customization: AppCustomization,
    notificationPreview: String?,
    isPinnedHome: Boolean,
    isInDock: Boolean,
    isPinnedGame: Boolean,
    folders: List<AppFolder>,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    onTogglePinHome: (InstalledAppInfo) -> Unit,
    onToggleDock: (InstalledAppInfo) -> Unit,
    onAddToFolder: (AppFolder, InstalledAppInfo) -> Unit,
    onToggleGame: (InstalledAppInfo) -> Unit,
    onSaveCustomization: (packageName: String, customLabel: String, hideLabel: Boolean, lockedWithPin: Boolean) -> Unit,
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

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 28.dp)
                .testTag("os_app_action_menu")
        ) {
            Surface(
                shape = cardShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.18f), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                if (editingApp) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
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
                                        draftLocked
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
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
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

                        // Real Notification Preview Pill (if present)
                        if (!notificationPreview.isNullOrBlank()) {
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        MenuActionRow(
                            icon = Icons.Outlined.Edit,
                            label = "Tùy chỉnh tên & Khóa PIN",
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
