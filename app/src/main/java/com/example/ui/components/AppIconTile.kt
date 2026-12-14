package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.theme.shapeForIconStyle

/**
 * Ultra-lightweight, flagship-crafted App Icon Tile.
 * Uses progressive LruCache KiraAppIconImage + clean native text shadow (no heavy label box)
 * so 120Hz scrolling and dragging stay locked within the 8.3ms frame budget.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledAppInfo,
    iconShape: IconShapeStyle,
    iconSize: Dp,
    showLabel: Boolean,
    onLightWallpaperLabelShadow: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    enableClicks: Boolean = true
) {
    val shape = remember(iconShape) { shapeForIconStyle(iconShape) }
    val labelShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.65f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    val baseModifier = modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(RoundedCornerShape(16.dp))
        .let {
            if (enableClicks) {
                it.combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
            } else {
                it
            }
        }
        .padding(horizontal = 3.dp, vertical = 4.dp)
        .testTag("app_icon_${app.packageName}")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = baseModifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
        ) {
            KiraAppIconImage(
                app = app,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    shadow = if (onLightWallpaperLabelShadow) labelShadow else null
                ),
                color = if (onLightWallpaperLabelShadow) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
