package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.IconPackManager
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo

/**
 * Ultra-minimal optional Right-Edge Quick Handle + Liquid Glass Edge Bar
 * showing top 5 recent apps + Spotlight AI, Game Space Pro, and Studio shortcuts.
 */
@Composable
fun QuickEdgeHandleOverlay(
    enabled: Boolean,
    expanded: Boolean,
    recentApps: List<InstalledAppInfo>,
    glassOpacity: Float,
    iconPackManager: IconPackManager,
    iconPackPkg: String,
    monochromeIcons: Boolean,
    iconShape: IconShapeStyle,
    onToggleExpanded: (Boolean) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenSpotlight: () -> Unit,
    onOpenGameSpace: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    if (expanded) {
        BackHandler { onToggleExpanded(false) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle right-edge translucent handle pill when collapsed
        if (!expanded) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(width = 24.dp, height = 88.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onToggleExpanded(true) }
                    )
                    .padding(end = 3.dp)
                    .testTag("quick_edge_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.42f))
                )
            }
        }

        // Scrim to dismiss when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onToggleExpanded(false) }
                    )
            )
        }

        // Compact Liquid Glass Edge Rail
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
        ) {
            val railShape = RoundedCornerShape(30.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .liquidGlass(shape = railShape, baseAlpha = (glassOpacity + 0.14f).coerceAtMost(0.75f))
                    .padding(horizontal = 10.dp, vertical = 14.dp)
                    .testTag("quick_edge_rail")
            ) {
                recentApps.take(5).forEach { app ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onToggleExpanded(false)
                                onLaunchApp(app)
                            }
                    ) {
                        KiraAppIconGraphic(
                            app = app,
                            iconPackManager = iconPackManager,
                            iconPackPkg = iconPackPkg,
                            monochrome = monochromeIcons,
                            iconShape = iconShape,
                            size = 42.dp
                        )
                    }
                }

                if (recentApps.isNotEmpty()) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.width(30.dp)
                    )
                }

                IconButton(
                    onClick = { onToggleExpanded(false); onOpenSpotlight() },
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Kira AI", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onToggleExpanded(false); onOpenGameSpace() },
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = "Game Space", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onToggleExpanded(false); onOpenStudio() },
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Tùy biến", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
