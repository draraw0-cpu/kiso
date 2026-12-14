package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.NoteAccentTag

@Composable
fun FolderHomeTile(
    folder: AppFolder,
    appsByPkg: Map<String, InstalledAppInfo>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = folderAccentColor(folder.resolvedAccent())
    val previewApps = remember(folder.packages, appsByPkg) {
        folder.packages.mapNotNull { appsByPkg[it] }.take(4)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag("folder_tile_${folder.id}")
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
            modifier = Modifier
                .size(58.dp)
                .border(1.4.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
        ) {
            if (previewApps.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = folder.name,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val topRow = previewApps.take(2)
                    val bottomRow = previewApps.drop(2).take(2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        topRow.forEach { app -> MiniAppThumb(app, Modifier.weight(1f).fillMaxSize()) }
                        if (topRow.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        bottomRow.forEach { app -> MiniAppThumb(app, Modifier.weight(1f).fillMaxSize()) }
                        repeat(2 - bottomRow.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.36f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MiniAppThumb(app: InstalledAppInfo, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun FolderPopupDialog(
    folder: AppFolder,
    appsByPkg: Map<String, InstalledAppInfo>,
    iconShape: IconShapeStyle,
    onLaunchApp: (String) -> Unit,
    onEditFolder: () -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val folderApps = remember(folder.packages, appsByPkg) {
        folder.packages.mapNotNull { appsByPkg[it] }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = folderAccentColor(folder.resolvedAccent()),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = folder.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = onEditFolder, modifier = Modifier.testTag("folder_edit_btn")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Sửa thư mục")
                    }
                    IconButton(onClick = onDeleteFolder, modifier = Modifier.testTag("folder_delete_btn")) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Xóa thư mục",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            if (folderApps.isEmpty()) {
                Text(
                    text = "Thư mục đang trống. Chạm biểu tượng bút chì để thêm ứng dụng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    folderApps.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { app ->
                                AppIconTile(
                                    app = app,
                                    iconShape = iconShape,
                                    iconSize = 52.dp,
                                    showLabel = true,
                                    onLightWallpaperLabelShadow = false,
                                    onClick = {
                                        onDismiss()
                                        onLaunchApp(app.packageName)
                                    },
                                    onLongClick = { onEditFolder() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun FolderEditorDialog(
    initialFolder: AppFolder?,
    allVisibleApps: List<InstalledAppInfo>,
    onSave: (name: String, accent: NoteAccentTag, packages: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialFolder?.name.orEmpty()) }
    var accent by remember { mutableStateOf(initialFolder?.resolvedAccent() ?: NoteAccentTag.SAKURA) }
    val selectedPkgs = remember(initialFolder) {
        mutableStateListOf<String>().apply { addAll(initialFolder?.packages.orEmpty()) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialFolder == null) "Tạo thư mục ứng dụng" else "Chỉnh sửa thư mục") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    label = { Text("Tên thư mục (VD: Giải trí, Học tập)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteAccentTag.entries.forEach { tag ->
                        FilterChip(
                            selected = accent == tag,
                            onClick = { accent = tag },
                            label = { Text(tag.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(
                    text = "Chọn ứng dụng (${selectedPkgs.size}/24)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(allVisibleApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPkgs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedPkgs.remove(app.packageName)
                                    else if (selectedPkgs.size < 24) selectedPkgs.add(app.packageName)
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(app.label.take(1).uppercase())
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isNowChecked ->
                                    if (isNowChecked && selectedPkgs.size < 24 && app.packageName !in selectedPkgs) {
                                        selectedPkgs.add(app.packageName)
                                    } else if (!isNowChecked) {
                                        selectedPkgs.remove(app.packageName)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), accent, selectedPkgs.toList())
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("folder_save_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Lưu thư mục")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
private fun folderAccentColor(tag: NoteAccentTag): Color = when (tag) {
    NoteAccentTag.SAKURA -> MaterialTheme.colorScheme.primary
    NoteAccentTag.SORA -> MaterialTheme.colorScheme.secondary
    NoteAccentTag.GOLD -> MaterialTheme.colorScheme.tertiary
    NoteAccentTag.MATCHA -> Color(0xFF4D8B55)
}
