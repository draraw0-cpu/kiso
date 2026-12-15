package com.example.ui.screens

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private val QuickAiPrompts = listOf(
    "Đổi sang Skin Cyber Mono",
    "Thêm widget Pin ra Home",
    "Tìm app để chỉnh sửa ảnh",
    "Mở Game Space"
)

/**
 * Spotlight 5.0 + Kira Intelligence AI Overlay (Swipe Down / Search Pill).
 * Combines instant diacritic-insensitive Vietnamese app search, Math, Unit Conversion,
 * OS Commands, and live streaming Firebase AI Logic (Gemini) Q&A with 1-tap OS actions.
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = modifier
            .fillMaxSize()
            .testTag("spotlight_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.ime)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Spotlight & Kira AI Input Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { next ->
                        onQueryChange(next)
                        if (next.isBlank() && aiState !is KiraAiUiState.Idle) {
                            onClearAi()
                        }
                    },
                    placeholder = { Text("Tìm ứng dụng, phép tính hoặc hỏi Kira AI…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (query.isNotBlank()) {
                                IconButton(
                                    onClick = { onAskAi(query) },
                                    modifier = Modifier.testTag("spotlight_ask_ai_icon_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Hỏi Kira AI",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    onQueryChange("")
                                    onClearAi()
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("spotlight_input")
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .testTag("spotlight_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng tìm kiếm")
                }
            }

            // Quick AI Prompt Chips when query is empty & AI idle
            if (query.isBlank() && aiState is KiraAiUiState.Idle) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(QuickAiPrompts) { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onQueryChange(suggestion)
                                    onAskAi(suggestion)
                                }
                                .testTag("spotlight_ai_chip_${suggestion.hashCode()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Horizontal Row of Matched Apps for 1-Tap Launch
            if (appMatches.isNotEmpty()) {
                Text(
                    text = "Ứng dụng",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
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
                                iconSize = 50.dp,
                                showLabel = true,
                                onWallpaper = false,
                                badgeCount = badge,
                                isLocked = locked
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Streaming Kira AI Card + Math, Unit Conversion, Commands & Web Search
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Live Kira AI Streaming Response Card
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
                            title = "Hỏi Kira AI: \"${query.trim()}\"",
                            subtitle = "Trả lời nhanh & điều khiển launcher bằng tiếng Việt",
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
                                subtitle = "Đổi đơn vị: ${item.query}",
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
                                title = "Tìm \"${item.query}\" trên Google",
                                subtitle = "Mở trình duyệt web",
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
    val shape = RoundedCornerShape(24.dp)
    val borderBrush = Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
        )
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.25.dp, borderBrush, shape)
            .testTag("spotlight_ai_response_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Kira Intelligence 2.0",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissCard,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Ẩn trả lời AI",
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
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Kira AI đang suy nghĩ…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is KiraAiUiState.Streaming -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is KiraAiUiState.Success -> {
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    state.suggestedAction?.let { action ->
                        Button(
                            onClick = { onRunCommand(action.commandId) },
                            shape = RoundedCornerShape(14.dp),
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
                            style = MaterialTheme.typography.bodySmall,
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
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else Color.Transparent,
                shape = shape
            )
            .clip(shape)
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (highlighted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
