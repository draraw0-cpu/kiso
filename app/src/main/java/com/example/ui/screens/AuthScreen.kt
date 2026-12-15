package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KiraVisualSkin
import com.example.ui.components.curatedArtDrawableForSkin
import com.example.ui.theme.CormorantGaramondFontFamily
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.atelierSpecFor
import com.example.ui.theme.atelierSurface

/**
 * Kira Atelier 7.0 — Museum-Grade Editorial Poster Auth Gate.
 * Zero generic dark-navy gradients or 4-bullet SaaS cards.
 * Full-bleed curated artwork + sculptural typography + live interactive 4-Soul Atelier switcher.
 */
@Composable
fun AuthScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onGoogleSignIn: () -> Unit,
    selectedSkin: KiraVisualSkin = KiraVisualSkin.LIQUID_GLASS,
    onSelectSkin: (KiraVisualSkin) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val spec = remember(selectedSkin) { atelierSpecFor(selectedSkin) }
    val isLightTop = selectedSkin == KiraVisualSkin.MATERIAL_PURE || selectedSkin == KiraVisualSkin.CYBER_MONO

    val topInk by animateColorAsState(
        targetValue = if (isLightTop) Color(0xFF1A1815) else Color(0xFFFAF8F4),
        animationSpec = tween(320),
        label = "auth_top_ink"
    )
    val topSubInk by animateColorAsState(
        targetValue = if (isLightTop) Color(0xFF1A1815).copy(alpha = 0.62f) else Color(0xFFFAF8F4).copy(alpha = 0.70f),
        animationSpec = tween(320),
        label = "auth_top_sub_ink"
    )
    val hairlineColor by animateColorAsState(
        targetValue = if (isLightTop) Color(0xFF1A1815).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.20f),
        animationSpec = tween(320),
        label = "auth_hairline"
    )

    val headlineFont = when (selectedSkin) {
        KiraVisualSkin.CYBER_MONO -> SpaceGroteskFontFamily
        KiraVisualSkin.NIAGARA_FLOW -> SyneFontFamily
        else -> CormorantGaramondFontFamily
    }
    val poeticLine = when (selectedSkin) {
        KiraVisualSkin.CYBER_MONO -> "Cơ khí tinh xảo. Từng cú chạm có trọng lượng."
        KiraVisualSkin.LIQUID_GLASS -> "Chữ điêu khắc. Ánh sáng và chiều sâu tạp chí."
        KiraVisualSkin.MATERIAL_PURE -> "Giấy Washi ấm áp. Tĩnh tại giữa nhịp sống."
        KiraVisualSkin.NIAGARA_FLOW -> "Đường nét tối giản. Không gian thuần khiết."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(spec.canvasBg)
            .testTag("auth_screen")
    ) {
        // 1. Full-bleed crossfading curated gallery artwork
        Crossfade(
            targetState = selectedSkin,
            animationSpec = tween(480),
            label = "auth_art_crossfade"
        ) { skin ->
            Image(
                painter = painterResource(curatedArtDrawableForSkin(skin)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Refined bottom readability veil ONLY on lower 34% — preserves artwork center stage!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to (if (isLightTop) Color(0xFFFFFCF6).copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.28f)),
                        0.28f to Color.Transparent,
                        0.60f to Color.Transparent,
                        1.0f to (if (spec.isLightPalette) Color(0xFFF3EDE1).copy(alpha = 0.94f) else Color(0xFF07080B).copy(alpha = 0.90f))
                    )
                )
        )

        // 3. Architectural Poster Layout
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 26.dp, vertical = 18.dp)
        ) {
            // Top Editorial Masthead Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(if (selectedSkin == KiraVisualSkin.MATERIAL_PURE) RoundedCornerShape(1.5.dp) else CircleShape)
                            .background(spec.accent)
                    )
                    Text(
                        text = "KIRA ATELIER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            letterSpacing = 2.4.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = topInk
                    )
                }
                Text(
                    text = spec.editionStamp,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = topSubInk
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.75.dp, color = hairlineColor)
            Spacer(modifier = Modifier.height(28.dp))

            // Asymmetric Sculptural Poster Headline
            AnimatedContent(
                targetState = selectedSkin,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                label = "auth_headline_morph"
            ) { skin ->
                val isSerif = skin == KiraVisualSkin.LIQUID_GLASS || skin == KiraVisualSkin.MATERIAL_PURE
                Column {
                    Text(
                        text = if (skin == KiraVisualSkin.CYBER_MONO) "KIRA 07" else "Kira.",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = headlineFont,
                            fontSize = if (isSerif) 78.sp else 58.sp,
                            lineHeight = if (isSerif) 74.sp else 60.sp,
                            fontWeight = if (isSerif) FontWeight.Light else FontWeight.SemiBold,
                            letterSpacing = if (skin == KiraVisualSkin.CYBER_MONO) (-1.5).sp else (-2.4).sp
                        ),
                        color = topInk
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = poeticLine,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DmSansFontFamily,
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = topSubInk,
                        modifier = Modifier.widthIn(max = 290.dp)
                    )
                }
            }

            // Generous Gallery Negative Space so the artwork breathes
            Spacer(modifier = Modifier.weight(1f))

            // Interactive 4-Soul Atelier Swatch Selector (Live Preview before Sign-In!)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .atelierSurface(
                        spec = spec,
                        cornerRadiusDp = spec.cardRadiusDp,
                        glassOpacity = 0.42f,
                        elevated = true
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "CHỌN PHONG CÁCH CHẾ TÁC",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.5.sp
                        ),
                        color = spec.inkMuted
                    )
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = spec.inkPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val orderedModes = listOf(
                        KiraVisualSkin.CYBER_MONO,
                        KiraVisualSkin.LIQUID_GLASS,
                        KiraVisualSkin.MATERIAL_PURE,
                        KiraVisualSkin.NIAGARA_FLOW
                    )
                    orderedModes.forEach { mode ->
                        val modeSpec = atelierSpecFor(mode)
                        val active = mode == selectedSkin
                        val shortName = when (mode) {
                            KiraVisualSkin.CYBER_MONO -> "Industrial"
                            KiraVisualSkin.LIQUID_GLASS -> "Editorial"
                            KiraVisualSkin.MATERIAL_PURE -> "Warm Zen"
                            KiraVisualSkin.NIAGARA_FLOW -> "Monolith"
                        }
                        val swatchBg = when (mode) {
                            KiraVisualSkin.CYBER_MONO -> Color(0xFF1A1B1E)
                            KiraVisualSkin.LIQUID_GLASS -> Color(0xFF202B40)
                            KiraVisualSkin.MATERIAL_PURE -> Color(0xFFF3EBDD)
                            KiraVisualSkin.NIAGARA_FLOW -> Color(0xFF0A0B0D)
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) spec.inkPrimary.copy(alpha = 0.10f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (active) 1.1.dp else 0.75.dp,
                                    color = if (active) spec.accent else spec.hairline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSkin(mode)
                                }
                                .padding(vertical = 9.dp, horizontal = 4.dp)
                                .testTag("auth_atelier_${mode.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(swatchBg)
                                    .border(1.dp, modeSpec.accent.copy(alpha = if (active) 1f else 0.55f), CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(modeSpec.accent)
                                )
                            }
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DmSansFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (active) spec.inkPrimary else spec.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFEF4444),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // High-Contrast Architectural Sign-In Action Bar
            val buttonBg = when (selectedSkin) {
                KiraVisualSkin.CYBER_MONO -> Color(0xFFFF4D1A)
                KiraVisualSkin.MATERIAL_PURE -> Color(0xFF1F1C18)
                else -> Color(0xFFFAF8F4)
            }
            val buttonInk = when (selectedSkin) {
                KiraVisualSkin.CYBER_MONO -> Color.White
                KiraVisualSkin.MATERIAL_PURE -> Color(0xFFFFFCF7)
                else -> Color(0xFF0A0B0E)
            }
            val buttonShape = RoundedCornerShape(
                when (selectedSkin) {
                    KiraVisualSkin.CYBER_MONO -> 14.dp
                    KiraVisualSkin.NIAGARA_FLOW -> 10.dp
                    else -> 50.dp
                }
            )

            Button(
                onClick = onGoogleSignIn,
                enabled = !isSigningIn,
                shape = buttonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonBg,
                    contentColor = buttonInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = buttonInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Đang kết nối Google…",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DmSansFontFamily),
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Tiếp tục với Google",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DmSansFontFamily,
                            letterSpacing = 0.2.sp
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Đồng bộ an toàn bố cục & cài đặt qua tài khoản Google",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.sp
                ),
                color = spec.inkMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
