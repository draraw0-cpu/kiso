package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.AppCustomization
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.KiraAiUiState
import com.example.model.SpotlightResult
import com.example.ui.components.KiraOsAppTile
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.atelierSurface
import com.example.ui.theme.atelierTranslucentOverlayScrim

private val QuickAiPrompts = listOf(
    "Chuyển sang giao diện Cơ khí",
    "Sắp xếp lại màn hình chính",
    "Thêm tiện ích Pin ra màn hình",
    "Mở Không gian trò chơi"
)

/**
 * Kira OS 8.0 — Translucent Spotlight + Kira AI Overlay with 1:1 Swipe-Up Dismiss.
 * Unified with LocalKiraAtelier material surfaces and crisp Vietnamese OS microcopy.
 */
@Composable
fun SpotlightOverlay(
    query: String,
    results: List<SpotlightResult>,
    aiState: KiraAiUiState,
    isActive: Boolean,
    appCustomizations: Map<String, AppCustomization>,
    badgeCounts: Map<String, Int>,
    showBadges: Boolean,
    iconShape: IconShapeStyle,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    onQueryChange: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onClearAi: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onRunCommand: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onPullDismissDelta: (Float) -> Unit = {},
    onPullDismissEnd: (Float) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isActive) {
        if (isActive) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val appMatches = remember(results) {
        results.filterIsInstance<SpotlightResult.AppMatch>().map { it.app }
    }
    val nonAppResults = remember(results) {
        results.filterNot { it is SpotlightResult.AppMatch }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(atelierTranslucentOverlayScrim(atelier))
            .testTag("spotlight_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.ime)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Sleek OS Spotlight Capsule
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .atelierSurface(
                            spec = atelier,
                            cornerRadiusDp = atelier.pillRadiusDp,
                            glassOpacity = 0.42f,
                            elevated = true
                        )
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = atelier.inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Tìm nhanh, tính toán hoặc hỏi Kira",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DmSansFontFamily),
                                color = atelier.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { next ->
                                onQueryChange(next)
                                if (next.isBlank() && aiState !is KiraAiUiState.Idle) {
                                    onClearAi()
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DmSansFontFamily,
                                color = atelier.inkPrimary
                            ),
                            cursorBrush = SolidColor(atelier.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = {
                                val firstApp = appMatches.firstOrNull()
                                if (firstApp != null && !query.contains(" ")) {
                                    onDismiss()
                                    onLaunchApp(firstApp)
                                } else if (query.isNotBlank()) {
                                    onAskAi(query)
                                }
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("spotlight_input")
                        )
                    }
                    if (query.isNotBlank()) {
                        IconButton(
                            onClick = { onAskAi(query) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("spotlight_ask_ai_icon_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Hỏi Kira AI",
                                tint = atelier.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onQueryChange("")
                                onClearAi()
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Xóa",
                                tint = atelier.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .atelierSurface(
                            spec = atelier,
                            cornerRadiusDp = 24,
                            glassOpacity = 0.36f
                        )
                        .clickable(onClick = onDismiss)
                        .testTag("spotlight_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng tìm kiếm",
                        tint = atelier.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Natural Vietnamese AI quick prompts when idle
            if (query.isBlank() && aiState is KiraAiUiState.Idle) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(QuickAiPrompts) { suggestion ->
                        val chipShape = RoundedCornerShape(atelier.pillRadiusDp.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(chipShape)
                                .background(atelier.surfaceElevated.copy(alpha = 0.72f))
                                .border(0.75.dp, atelier.hairline, chipShape)
                                .clickable {
                                    onQueryChange(suggestion)
                                    onAskAi(suggestion)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                .testTag("spotlight_ai_chip_${suggestion.hashCode()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = atelier.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                                color = atelier.inkPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Row of Matched Apps for 1-Tap Launch
            if (appMatches.isNotEmpty()) {
                Text(
                    text = "Ứng dụng",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmSansFontFamily),
                    fontWeight = FontWeight.Medium,
                    color = atelier.inkSecondary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    items(appMatches, key = { it.packageName }) { app ->
                        val badge = if (showBadges) badgeCounts[app.packageName] ?: 0 else 0
                        val locked = appCustomizations[app.packageName]?.lockedWithPin == true
                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    onDismiss()
                                    onLaunchApp(app)
                                }
                                .testTag("spotlight_app_${app.packageName}")
                        ) {
                            KiraOsAppTile(
                                app = app,
                                iconPackManager = iconPackManager,
                                iconPackPkg = iconPackPkg,
                                monochrome = monochromeIcons,
                                iconShape = iconShape,
                                iconSize = 52.dp,
                                showLabel = true,
                                onWallpaper = false,
                                badgeCount = badge,
                                isLocked = locked
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Streaming Kira AI Card + Math, Unit Conversion, Commands & Web Search
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (aiState !is KiraAiUiState.Idle) {
                    item(key = "kira_ai_card") {
                        KiraAiResponseCard(
                            state = aiState,
                            onRunCommand = { cmd ->
                                onDismiss()
                                onRunCommand(cmd)
                            },
                            onRetry = { if (query.isNotBlank()) onAskAi(query) },
                            onDismissCard = onClearAi
                        )
                    }
                } else if (query.trim().length >= 2) {
                    item(key = "kira_ai_trigger") {
                        SpotlightCardRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Hỏi Kira: \"${query.trim()}\"",
                            subtitle = "Trả lời nhanh hoặc thực hiện lệnh ngay",
                            highlighted = true,
                            onClick = { onAskAi(query) },
                            testTag = "spotlight_ask_ai_row"
                        )
                    }
                }

                items(nonAppResults) { item ->
                    when (item) {
                        is SpotlightResult.MathAnswer -> {
                            SpotlightCardRow(
                                icon = Icons.Rounded.Calculate,
                                title = "= ${item.result}",
                                subtitle = item.expression,
                                highlighted = true,
                                onClick = {}
                            )
                        }
                        is SpotlightResult.UnitConversion -> {
                            SpotlightCardRow(
                                icon = Icons.Rounded.Straighten,
                                title = item.converted,
                                subtitle = "Đổi đơn vị · ${item.query}",
                                highlighted = true,
                                onClick = {}
                            )
                        }
                        is SpotlightResult.QuickCommand -> {
                            SpotlightCardRow(
                                icon = Icons.Rounded.Terminal,
                                title = item.title,
                                subtitle = item.subtitle,
                                highlighted = false,
                                onClick = {
                                    onDismiss()
                                    onRunCommand(item.id)
                                }
                            )
                        }
                        is SpotlightResult.WebSearch -> {
                            SpotlightCardRow(
                                icon = Icons.Rounded.Public,
                                title = "Tìm \"${item.query}\" trên web",
                                subtitle = "Mở bằng trình duyệt",
                                highlighted = false,
                                onClick = {
                                    onDismiss()
                                    onWebSearch(item.query)
                                }
                            )
                        }
                        is SpotlightResult.AppMatch -> Unit
                    }
                }
            }

            // Bottom 1:1 swipe-up dismiss handle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var lastVel = 0f
                        detectVerticalDragGestures(
                            onDragEnd = { onPullDismissEnd(lastVel) },
                            onDragCancel = { onPullDismissEnd(0f) },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                lastVel = dragAmount * 30f
                                onPullDismissDelta(dragAmount)
                            }
                        )
                    }
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(atelier.inkPrimary.copy(alpha = 0.28f))
                )
            }
        }
    }
}

@Composable
private fun KiraAiResponseCard(
    state: KiraAiUiState,
    onRunCommand: (String) -> Unit,
    onRetry: () -> Unit,
    onDismissCard: () -> Unit
) {
    val atelier = LocalKiraAtelier.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .atelierSurface(
                spec = atelier,
                cornerRadiusDp = atelier.cardRadiusDp.coerceAtMost(24),
                glassOpacity = 0.46f,
                elevated = true
            )
            .padding(16.dp)
            .testTag("spotlight_ai_response_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(atelier.accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = atelier.accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kira AI",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = atelier.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismissCard,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Ẩn trả lời",
                    tint = atelier.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        when (state) {
            is KiraAiUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = atelier.accent
                    )
                    Text(
                        text = "Đang tìm câu trả lời…",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DmSansFontFamily),
                        color = atelier.inkSecondary
                    )
                }
            }
            is KiraAiUiState.Streaming -> {
                Text(
                    text = state.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkPrimary
                )
            }
            is KiraAiUiState.Success -> {
                Text(
                    text = state.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = DmSansFontFamily),
                    color = atelier.inkPrimary
                )
                state.suggestedAction?.let { action ->
                    Button(
                        onClick = { onRunCommand(action.commandId) },
                        shape = RoundedCornerShape(atelier.pillRadiusDp.coerceAtMost(16).dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = atelier.accent,
                            contentColor = atelier.onAccent
                        ),
                        modifier = Modifier.testTag("spotlight_ai_action_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(action.label)
                    }
                }
            }
            is KiraAiUiState.Error -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                FilledTonalButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("spotlight_ai_retry_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Thử lại")
                }
            }
            is KiraAiUiState.Idle -> Unit
        }
    }
}

@Composable
private fun SpotlightCardRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String = ""
) {
    val atelier = LocalKiraAtelier.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .atelierSurface(
                spec = atelier,
                cornerRadiusDp = atelier.cardRadiusDp.coerceAtMost(20),
                glassOpacity = if (highlighted) 0.48f else 0.32f,
                elevated = highlighted
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (highlighted) atelier.accent
                    else atelier.inkPrimary.copy(alpha = 0.08f)
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) atelier.onAccent else atelier.accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                fontWeight = FontWeight.SemiBold,
                color = atelier.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                color = atelier.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
