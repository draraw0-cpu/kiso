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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSurface
import com.example.ui.theme.atelierTranslucentOverlayScrim

/**
 * Authentic iOS / HyperOS Frosted Glass Folder Popup.
 * Smooth spring scale-in over dimmed backdrop, inline title editing, app removal, and quick add — zero AlertDialogs!
 */
@Composable
fun OsGlassFolderPopup(
    folder: AppFolder?,
    allApps: List<InstalledAppInfo>,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onRemoveAppFromFolder: (AppFolder, String) -> Unit,
    onAddAppToFolder: (AppFolder, String) -> Unit,
    onRenameFolder: (AppFolder, String) -> Unit,
    onDeleteFolder: (AppFolder) -> Unit,
    onDismiss: () -> Unit
) {
    if (folder != null) {
        BackHandler { onDismiss() }
    }

    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn() + scaleIn(
            initialScale = 0.86f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.90f)
    ) {
        val currentFolder = folder ?: return@AnimatedVisibility
        val appMap = remember(allApps) { allApps.associateBy { it.packageName } }
        val folderApps = remember(currentFolder.packages, appMap) {
            currentFolder.packages.mapNotNull { appMap[it] }
        }
        var editingTitle by remember(currentFolder.id) { mutableStateOf(false) }
        var draftTitle by remember(currentFolder.id, currentFolder.name) { mutableStateOf(currentFolder.name) }
        var editAppsMode by remember(currentFolder.id) { mutableStateOf(false) }
        var addingAppsMode by remember(currentFolder.id) { mutableStateOf(false) }

        val candidateApps = remember(allApps, currentFolder.packages, addingAppsMode) {
            if (!addingAppsMode) emptyList()
            else {
                val existing = currentFolder.packages.toHashSet()
                allApps.filterNot { it.packageName in existing }
            }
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
                .padding(horizontal = 24.dp, vertical = 48.dp)
                .testTag("os_glass_folder_popup")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // Floating editable folder title above the frosted glass card (iOS/HyperOS signature)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 18.dp)
                ) {
                    if (editingTitle) {
                        BasicTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it.take(28) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                color = atelier.inkPrimary,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(atelier.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                onRenameFolder(currentFolder, draftTitle)
                                editingTitle = false
                            }),
                            modifier = Modifier
                                .widthIn(min = 120.dp, max = 240.dp)
                                .background(atelier.inkPrimary.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("folder_rename_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                onRenameFolder(currentFolder, draftTitle)
                                editingTitle = false
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(atelier.accent)
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Lưu tên thư mục",
                                tint = atelier.onAccent
                            )
                        }
                    } else {
                        Text(
                            text = currentFolder.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = atelier.inkPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { editingTitle = true }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("folder_title_text")
                        )
                    }
                }

                // Unified Atelier Frosted Glass Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .atelierSurface(
                            spec = atelier,
                            cornerRadiusDp = atelier.cardRadiusDp.coerceAtLeast(22),
                            glassOpacity = 0.56f,
                            elevated = true
                        )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        if (addingAppsMode) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                Text(
                                    text = "Thêm vào ${currentFolder.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { addingAppsMode = false }
                                ) {
                                    Text(
                                        text = "Xong",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 340.dp)
                            ) {
                                items(candidateApps, key = { it.packageName }) { candidate ->
                                    Box(
                                        contentAlignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onAddAppToFolder(currentFolder, candidate.packageName) }
                                    ) {
                                        KiraOsAppTile(
                                            app = candidate,
                                            iconPackManager = iconPackManager,
                                            iconPackPkg = iconPackPkg,
                                            monochrome = monochrome,
                                            iconShape = iconShape,
                                            iconSize = 48.dp,
                                            showLabel = true,
                                            onWallpaper = false
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 320.dp)
                            ) {
                                items(folderApps, key = { it.packageName }) { app ->
                                    Box(contentAlignment = Alignment.TopCenter) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    if (editAppsMode) {
                                                        onRemoveAppFromFolder(currentFolder, app.packageName)
                                                    } else {
                                                        onDismiss()
                                                        onLaunchApp(app)
                                                    }
                                                }
                                                .padding(4.dp)
                                        ) {
                                            KiraOsAppTile(
                                                app = app,
                                                iconPackManager = iconPackManager,
                                                iconPackPkg = iconPackPkg,
                                                monochrome = monochrome,
                                                iconShape = iconShape,
                                                iconSize = 54.dp,
                                                showLabel = true,
                                                onWallpaper = false
                                            )
                                        }
                                        if (editAppsMode) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.error)
                                                    .clickable { onRemoveAppFromFolder(currentFolder, app.packageName) }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Remove,
                                                    contentDescription = "Gỡ khỏi thư mục",
                                                    tint = MaterialTheme.colorScheme.onError,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Sleek bottom pill action strip inside the glass folder
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                                    .padding(vertical = 4.dp)
                            ) {
                                FolderPillAction(
                                    icon = Icons.Rounded.Add,
                                    label = "Thêm",
                                    onClick = { addingAppsMode = true }
                                )
                                FolderPillAction(
                                    icon = if (editAppsMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    label = if (editAppsMode) "Xong" else "Sửa",
                                    onClick = { editAppsMode = !editAppsMode }
                                )
                                FolderPillAction(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = "Xóa",
                                    tint = MaterialTheme.colorScheme.error,
                                    onClick = {
                                        onDeleteFolder(currentFolder)
                                        onDismiss()
                                    }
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
private fun FolderPillAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
