package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IconPackManager
import com.example.data.SpotlightEngine
import com.example.model.DeviceTelemetry
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.ui.components.KiraAppIconGraphic
import com.example.ui.theme.LocalWallpaperContrast

private val FlowAlphabet = listOf(
    "★", "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L",
    "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z"
)

/**
 * Niagara-Inspired 1-Hand Flow Home Page.
 * Keeps favorite apps right in the natural thumb arc, while gliding along the right-edge A-Z wave
 * filters all installed apps with instant haptic ticks and zero stutter.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KiraFlowOneHandPage(
    telemetry: DeviceTelemetry,
    favoriteApps: List<InstalledAppInfo>,
    allVisibleApps: List<InstalledAppInfo>,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenAppMenu: (InstalledAppInfo) -> Unit,
    onLongPressEmpty: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val supportsDarkText = LocalWallpaperContrast.current.supportsDarkText
    var activeLetter by remember { mutableStateOf("★") }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubberHeightPx by remember { mutableStateOf(1f) }

    val displayedApps = remember(activeLetter, favoriteApps, allVisibleApps) {
        if (activeLetter == "★") {
            favoriteApps.take(8)
        } else {
            allVisibleApps.filter { app ->
                val first = SpotlightEngine.normalizeText(app.label).firstOrNull()?.uppercaseChar()?.toString() ?: ""
                first == activeLetter
            }
        }
    }

    val atelier = com.example.ui.theme.LocalKiraAtelier.current
    val primaryInk = if (atelier.isLightPalette || supportsDarkText) Color(0xFF1A1714) else Color(0xFFFAF8F4)
    val subInk = primaryInk.copy(alpha = 0.62f)
    val textShadow = if (atelier.isLightPalette || supportsDarkText) {
        Shadow(
            color = Color(0xFFFFFCF7).copy(alpha = 0.45f),
            offset = Offset(0f, 1f),
            blurRadius = 4f
        )
    } else {
        Shadow(
            color = Color.Black.copy(alpha = 0.50f),
            offset = Offset(0f, 1.5f),
            blurRadius = 8f
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEmpty()
                    }
                )
            }
            .padding(start = 26.dp, end = 8.dp, top = 20.dp)
            .testTag("kira_flow_one_hand_page")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 36.dp)
        ) {
            Text(
                text = telemetry.timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = com.example.ui.theme.SyneFontFamily,
                    fontSize = 64.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-2.2).sp,
                    shadow = textShadow
                ),
                color = primaryInk
            )
            Spacer(modifier = Modifier.height(10.dp))
            androidx.compose.material3.HorizontalDivider(
                thickness = 0.75.dp,
                color = primaryInk.copy(alpha = 0.22f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = telemetry.dateText.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                        letterSpacing = 1.4.sp,
                        shadow = textShadow
                    ),
                    color = subInk
                )
                Text(
                    text = "${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                        letterSpacing = 1.0.sp,
                        shadow = textShadow
                    ),
                    color = primaryInk
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            if (activeLetter != "★") {
                Text(
                    text = activeLetter,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = com.example.ui.theme.SyneFontFamily,
                        shadow = textShadow
                    ),
                    color = atelier.accentSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(displayedApps, key = { it.packageName }) { app ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenAppMenu(app)
                                }
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        KiraAppIconGraphic(
                            app = app,
                            iconPackManager = iconPackManager,
                            iconPackPkg = iconPackPkg,
                            monochrome = monochromeIcons,
                            iconShape = iconShape,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                shadow = textShadow
                            ),
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right-edge tactile A-Z wave scrubber
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.82f)
                .width(28.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isScrubbing) Color.Black.copy(alpha = 0.36f) else Color.Transparent)
                .onSizeChanged { scrubberHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            val idx = ((offset.y / scrubberHeightPx) * FlowAlphabet.size)
                                .toInt()
                                .coerceIn(0, FlowAlphabet.lastIndex)
                            val letter = FlowAlphabet[idx]
                            if (letter != activeLetter) {
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val idx = ((change.position.y / scrubberHeightPx) * FlowAlphabet.size)
                                .toInt()
                                .coerceIn(0, FlowAlphabet.lastIndex)
                            val letter = FlowAlphabet[idx]
                            if (letter != activeLetter) {
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = { isScrubbing = false },
                        onDragCancel = { isScrubbing = false }
                    )
                }
                .testTag("flow_az_scrubber")
        ) {
            FlowAlphabet.forEach { letter ->
                val selected = letter == activeLetter
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (selected) 12.sp else 9.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        shadow = textShadow
                    ),
                    color = if (selected) primaryInk else primaryInk.copy(alpha = 0.62f)
                )
            }
        }

        // Floating glass letter preview while scrubbing
        if (isScrubbing) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeLetter,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
