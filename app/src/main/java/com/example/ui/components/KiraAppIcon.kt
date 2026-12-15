package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.IconPackManager
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.LocalWallpaperContrast
import com.example.ui.theme.shapeForIconStyle

/**
 * Frame-0 Icon Renderer backed by synchronous O(1) LruCache lookup.
 * Supports real OS Notification Badges and subtle PIN-Lock indicators.
 */
@Composable
fun KiraAppIconGraphic(
    app: InstalledAppInfo,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    size: Dp,
    badgeCount: Int = 0,
    isLocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tintArgb = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()
    val bgArgb = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val shape = remember(iconShape) { shapeForIconStyle(iconShape) }

    val cachedNow = iconPackManager.getCachedIcon(
        packageName = app.packageName,
        iconPackPkg = iconPackPkg,
        monochrome = monochrome,
        tintArgb = tintArgb,
        bgArgb = bgArgb
    )

    var asyncBitmap by remember(app.packageName, iconPackPkg, monochrome, tintArgb, bgArgb) {
        mutableStateOf<ImageBitmap?>(cachedNow)
    }

    if (cachedNow == null && asyncBitmap == null) {
        val version by iconPackManager.cacheVersion.collectAsStateWithLifecycle()
        LaunchedEffect(app.packageName, iconPackPkg, monochrome, tintArgb, bgArgb, version) {
            asyncBitmap = iconPackManager.loadIcon(
                packageName = app.packageName,
                activityName = app.activityName,
                iconPackPkg = iconPackPkg,
                monochrome = monochrome,
                tintArgb = tintArgb,
                bgArgb = bgArgb
            )
        }
    }

    val bitmap = cachedNow ?: asyncBitmap

    val atelier = com.example.ui.theme.LocalKiraAtelier.current
    val frameBorderColor = when (atelier.skin) {
        com.example.model.KiraVisualSkin.CYBER_MONO -> Color.White.copy(alpha = 0.22f)
        com.example.model.KiraVisualSkin.LIQUID_GLASS -> Color(0xFFFFF8EE).copy(alpha = 0.24f)
        com.example.model.KiraVisualSkin.MATERIAL_PURE -> Color(0xFF2B241C).copy(alpha = 0.14f)
        com.example.model.KiraVisualSkin.NIAGARA_FLOW -> Color.Transparent
    }

    Box(modifier = modifier.size(size)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    if (bitmap == null) atelier.surfaceElevated
                    else Color.Transparent
                )
                .then(
                    if (frameBorderColor != Color.Transparent) {
                        Modifier.border(0.75.dp, frameBorderColor, shape)
                    } else Modifier
                )
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = atelier.inkSecondary
                )
            }
        }

        // Crisp Atelier Notification Badge
        if (badgeCount > 0) {
            NotificationBadgePill(
                count = badgeCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
            )
        }

        // Subtle App Lock indicator in bottom-right corner
        if (isLocked) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(atelier.canvasBg)
                    .border(1.dp, atelier.hairlineStrong, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Đã khóa PIN",
                    tint = atelier.inkPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
fun NotificationBadgePill(
    count: Int,
    modifier: Modifier = Modifier
) {
    val atelier = com.example.ui.theme.LocalKiraAtelier.current
    val label = if (count > 99) "99+" else count.toString()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .clip(CircleShape)
            .background(atelier.accent)
            .border(1.2.dp, atelier.canvasBg, CircleShape)
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 11.sp
            ),
            color = atelier.onAccent,
            maxLines = 1
        )
    }
}

@Composable
fun KiraOsAppTile(
    app: InstalledAppInfo,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochrome: Boolean,
    iconShape: IconShapeStyle,
    iconSize: Dp,
    showLabel: Boolean,
    onWallpaper: Boolean = true,
    badgeCount: Int = 0,
    isLocked: Boolean = false,
    pressed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val atelier = com.example.ui.theme.LocalKiraAtelier.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "icon_press_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 2.dp, vertical = 4.dp)
    ) {
        KiraAppIconGraphic(
            app = app,
            iconPackManager = iconPackManager,
            iconPackPkg = iconPackPkg,
            monochrome = monochrome,
            iconShape = iconShape,
            size = iconSize,
            badgeCount = badgeCount,
            isLocked = isLocked
        )
        if (showLabel) {
            val supportsDarkInk = onWallpaper && (atelier.isLightPalette || LocalWallpaperContrast.current.supportsDarkText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.ui.theme.DmSansFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = when {
                        !onWallpaper -> null
                        supportsDarkInk -> Shadow(
                            color = Color(0xFFFFFCF7).copy(alpha = 0.55f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                        else -> Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 5f
                        )
                    }
                ),
                color = when {
                    !onWallpaper -> atelier.inkPrimary
                    supportsDarkInk -> Color(0xFF1F1C18)
                    else -> Color(0xFFFAF8F4)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
