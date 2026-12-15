package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.AppFolder
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierTranslucentOverlayScrim

/**
 * HyperOS / iOS Pinch-to-Overview Home Page Manager (Kira 5.0).
 * Allows inspecting all Home pages, jumping to any page in 1 tap, adding/removing extra pages,
 * or jumping straight into Wallpaper Picker / Kira Studio.
 */
@Composable
fun OsPageManagerOverlay(
    currentPage: Int,
    pinnedApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    gridColumns: Int,
    extraHomePages: Int,
    hostedWidgetCount: Int,
    quickNotesCount: Int,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onRemoveExtraPage: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val cols = gridColumns.coerceIn(4, 5)
    val page1Capacity = (cols * 3 - folders.size).coerceAtLeast(cols * 2)
    val page1Apps = pinnedApps.take(page1Capacity)
    val overflowPages = pinnedApps.drop(page1Capacity).let { rest ->
        if (rest.isEmpty()) emptyList() else rest.chunked(cols * 5)
    }
    val secondaryCount = maxOf(overflowPages.size, extraHomePages.coerceIn(0, 3))
    val totalPages = 2 + secondaryCount

    val atelier = LocalKiraAtelier.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(atelierTranslucentOverlayScrim(atelier))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("os_page_manager_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 18.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {
                Column {
                    Text(
                        text = "Quản lý trang",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = atelier.inkPrimary
                    )
                    Text(
                        text = "$totalPages trang • Chạm vào trang để chuyển nhanh",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlass(CircleShape, baseAlpha = glassOpacity)
                        .testTag("page_manager_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Horizontal Page Preview Cards Carousel
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(totalPages) { pageIdx ->
                    val isSelected = pageIdx == currentPage
                    val canDeleteThisPage = pageIdx >= 2 &&
                        (pageIdx - 2) >= overflowPages.size &&
                        extraHomePages > 0

                    PagePreviewCard(
                        pageIndex = pageIdx,
                        isSelected = isSelected,
                        canDelete = canDeleteThisPage,
                        title = when (pageIdx) {
                            0 -> "Kệ thông minh"
                            1 -> "Trang chính"
                            else -> "Trang $pageIdx"
                        },
                        subtitle = when (pageIdx) {
                            0 -> "$hostedWidgetCount widget • $quickNotesCount ghi chú"
                            1 -> "${page1Apps.size} ứng dụng • ${folders.size} thư mục"
                            else -> {
                                val count = overflowPages.getOrNull(pageIdx - 2)?.size ?: 0
                                if (count > 0) "$count ứng dụng" else "Trang trống"
                            }
                        },
                        previewApps = when (pageIdx) {
                            1 -> page1Apps.take(8)
                            else -> overflowPages.getOrNull(pageIdx - 2).orEmpty().take(8)
                        },
                        isShelfPage = pageIdx == 0,
                        glassOpacity = glassOpacity,
                        iconPackManager = iconPackManager,
                        iconPackPkg = iconPackPkg,
                        monochromeIcons = monochromeIcons,
                        iconShape = iconShape,
                        onSelect = {
                            onSelectPage(pageIdx)
                            onDismiss()
                        },
                        onDelete = onRemoveExtraPage
                    )
                }

                // Add New Page Card
                if (extraHomePages < 3) {
                    item(key = "add_page_card") {
                        val cardShape = RoundedCornerShape(30.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(188.dp)
                                .height(310.dp)
                                .liquidGlass(shape = cardShape, baseAlpha = (glassOpacity * 0.75f).coerceAtLeast(0.18f))
                                .clickable(onClick = onAddPage)
                                .testTag("page_manager_add_btn")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Thêm trang mới",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Thêm trang",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom Action Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                PageManagerFooterPill(
                    icon = Icons.Rounded.Wallpaper,
                    label = "Hình nền",
                    glassOpacity = glassOpacity,
                    onClick = {
                        onDismiss()
                        onOpenWallpaper()
                    },
                    modifier = Modifier.weight(1f)
                )
                PageManagerFooterPill(
                    icon = Icons.Rounded.Tune,
                    label = "Tùy biến",
                    glassOpacity = glassOpacity,
                    onClick = {
                        onDismiss()
                        onOpenStudio()
                    },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("page_manager_done_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Xong")
                }
            }
        }
    }
}

@Composable
private fun PagePreviewCard(
    pageIndex: Int,
    isSelected: Boolean,
    canDelete: Boolean,
    title: String,
    subtitle: String,
    previewApps: List<InstalledAppInfo>,
    isShelfPage: Boolean,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val cardShape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .width(214.dp)
            .height(326.dp)
            .liquidGlass(shape = cardShape, baseAlpha = (glassOpacity + 0.08f).coerceAtMost(0.68f))
            .then(
                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, cardShape)
                else Modifier
            )
            .clickable(onClick = onSelect)
            .padding(16.dp)
            .testTag("page_preview_card_$pageIndex")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isShelfPage) Icons.Rounded.Widgets else Icons.Rounded.Home,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("page_delete_btn_$pageIndex")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Xóa trang trống",
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Miniature Page Content Preview
            if (isShelfPage) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                    )
                }
            } else if (previewApps.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                ) {
                    Text(
                        text = "Trang trống",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    previewApps.chunked(4).forEach { rowApps ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowApps.forEach { app ->
                                KiraAppIconGraphic(
                                    app = app,
                                    iconPackManager = iconPackManager,
                                    iconPackPkg = iconPackPkg,
                                    monochrome = monochromeIcons,
                                    iconShape = iconShape,
                                    size = 36.dp
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun PageManagerFooterPill(
    icon: ImageVector,
    label: String,
    glassOpacity: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .liquidGlass(RoundedCornerShape(50), baseAlpha = glassOpacity)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White
        )
    }
}
