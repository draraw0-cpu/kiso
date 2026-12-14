package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.components.KiraAppIconImage
import com.example.ui.theme.shapeForIconStyle

/**
 * Niagara-inspired One-Handed Ergonomic Mode ("Kira Flow"):
 * Clean favorite list on the left + tactile drag-to-scrub A-Z wave rail on the right edge!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KiraFlowOneHandPage(
    telemetry: DeviceTelemetry,
    favoriteApps: List<InstalledAppInfo>,
    allVisibleApps: List<InstalledAppInfo>,
    folders: List<AppFolder>,
    iconShape: IconShapeStyle,
    onClockClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onOpenSpotlight: () -> Unit,
    onToggleEditMode: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var scrubbingLetter by remember { mutableStateOf<Char?>(null) }

    val alphabet = remember(allVisibleApps) {
        allVisibleApps.map { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.distinct().sorted().take(24)
    }
    val displayedApps = remember(activeLetter, favoriteApps, allVisibleApps) {
        if (activeLetter == null) favoriteApps
        else allVisibleApps.filter { (it.label.firstOrNull()?.uppercaseChar() ?: '#') == activeLetter }
    }
    val shape = remember(iconShape) { shapeForIconStyle(iconShape) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onToggleEditMode() }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                FramelessEditorialClock(
                    telemetry = telemetry,
                    onClockClick = onClockClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (activeLetter != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = activeLetter.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(onClick = { activeLetter = null }) {
                            Text("Về Yêu thích", color = Color.White)
                        }
                    }
                } else if (folders.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        items(folders, key = { it.id }) { folder ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xAA141624),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenFolder(folder) }
                            ) {
                                Text(
                                    text = "${folder.name} (${folder.packages.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(displayedApps, key = { it.packageName }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0x550D101B))
                                .combinedClickable(
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = { onLongPressApp(app) }
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                KiraAppIconImage(
                                    app = app,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    item("flow_spotlight_pill") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x99121524),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSpotlight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tìm kiếm tất cả ứng dụng…", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }

            // Right-edge 1-Hand Drag-to-Scrub A-Z Wave Rail
            if (alphabet.isNotEmpty()) {
                var railHeightPx by remember { mutableIntStateOf(1) }
                fun scrubAt(yPx: Float) {
                    val ratio = (yPx / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                    val idx = (ratio * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                    val ch = alphabet[idx]
                    if (activeLetter != ch) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeLetter = ch
                        scrubbingLetter = ch
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x6E0E101A))
                        .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(alphabet) {
                            detectVerticalDragGestures(
                                onDragStart = { offset -> scrubAt(offset.y) },
                                onDragEnd = { scrubbingLetter = null },
                                onDragCancel = { scrubbingLetter = null }
                            ) { change, _ ->
                                change.consume()
                                scrubAt(change.position.y)
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "★",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeLetter == null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .clickable { activeLetter = null }
                            .padding(2.dp)
                    )
                    alphabet.forEach { letter ->
                        val isSelected = activeLetter == letter
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.80f),
                            modifier = Modifier
                                .clickable { activeLetter = if (isSelected) null else letter }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        // Tactile Letter Preview Bubble while dragging wave rail
        scrubbingLetter?.let { ch ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = ch.toString(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
