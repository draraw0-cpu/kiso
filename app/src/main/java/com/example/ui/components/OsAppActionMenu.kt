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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo

/**
 * Compact, sleek iOS / HyperOS Floating Frosted Glass App Context Menu.
 * Completely replaces raw Android AlertDialogs for everyday long-press interactions.
 */
@Composable
fun OsAppActionMenu(
    app: InstalledAppInfo?,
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
        val cardShape = RoundedCornerShape(26.dp)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 32.dp)
                .testTag("os_app_action_menu")
        ) {
            Surface(
                shape = cardShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                tonalElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // Header with app icon & title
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
                            size = 40.dp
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
                                text = targetApp.category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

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
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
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
