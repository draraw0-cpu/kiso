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
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SyneFontFamily
import com.example.ui.theme.atelierSpecFor
import com.example.ui.theme.atelierSurface

/**
 * Kira OS 8.0 — Clean Flagship Welcome & Google Sign-In Gate.
 * Zero pretentious buzzwords or marketing bullet cards: full-bleed curated artwork,
 * restrained OS typography, live 4-mode preview switcher, and crisp Google Sign-In.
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
        animationSpec = tween(300),
        label = "auth_top_ink"
    )
    val topSubInk by animateColorAsState(
        targetValue = if (isLightTop) Color(0xFF1A1815).copy(alpha = 0.66f) else Color(0xFFFAF8F4).copy(alpha = 0.74f),
        animationSpec = tween(300),
        label = "auth_top_sub_ink"
    )

    val headlineFont = when (selectedSkin) {
        KiraVisualSkin.CYBER_MONO -> SpaceGroteskFontFamily
        KiraVisualSkin.NIAGARA_FLOW -> SyneFontFamily
        else -> CormorantGaramondFontFamily
    }
    val subtitleLine = when (selectedSkin) {
        KiraVisualSkin.CYBER_MONO -> "Gọn gàng, chính xác và có độ nảy trong từng thao tác."
        KiraVisualSkin.LIQUID_GLASS -> "Màn hình chính trong trẻo với chiều sâu ánh sáng tự nhiên."
        KiraVisualSkin.MATERIAL_PURE -> "Sáng dịu, nhẹ nhàng và thoáng đãng suốt cả ngày."
        KiraVisualSkin.NIAGARA_FLOW -> "Đen sâu tối giản, mọi ứng dụng quen thuộc ngay tầm ngón cái."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(spec.canvasBg)
            .testTag("auth_screen")
    ) {
        // 1. Full-bleed crossfading curated wallpaper
        Crossfade(
            targetState = selectedSkin,
            animationSpec = tween(420),
            label = "auth_art_crossfade"
        ) { skin ->
            Image(
                painter = painterResource(curatedArtDrawableForSkin(skin)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Subtle readability feathering preserving full center artwork clarity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to (if (isLightTop) Color(0xFFFFFCF6).copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.24f)),
                        0.26f to Color.Transparent,
                        0.60f to Color.Transparent,
                        1.0f to (if (spec.isLightPalette) Color(0xFFF3EDE1).copy(alpha = 0.92f) else Color(0xFF06080C).copy(alpha = 0.88f))
                    )
                )
        )

        // 3. Clean Flagship Welcome Layout
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedSkin,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                label = "auth_headline_morph"
            ) { skin ->
                val isSerif = skin == KiraVisualSkin.LIQUID_GLASS || skin == KiraVisualSkin.MATERIAL_PURE
                Column {
                    Text(
                        text = "Kira.",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = headlineFont,
                            fontSize = if (isSerif) 74.sp else 58.sp,
                            lineHeight = if (isSerif) 70.sp else 60.sp,
                            fontWeight = if (isSerif) FontWeight.Light else FontWeight.SemiBold,
                            letterSpacing = (-2.0).sp
                        ),
                        color = topInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = subtitleLine,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DmSansFontFamily,
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = topSubInk,
                        modifier = Modifier.widthIn(max = 300.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Compact 4-Mode Preview Switcher
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .atelierSurface(
                        spec = spec,
                        cornerRadiusDp = spec.cardRadiusDp,
                        glassOpacity = 0.44f,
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
                        text = "Chọn phong cách hiển thị",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = spec.inkSecondary
                    )
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = spec.accent
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val orderedSkins = listOf(
                        KiraVisualSkin.CYBER_MONO,
                        KiraVisualSkin.LIQUID_GLASS,
                        KiraVisualSkin.MATERIAL_PURE,
                        KiraVisualSkin.NIAGARA_FLOW
                    )
                    orderedSkins.forEach { skin ->
                        val itemSpec = atelierSpecFor(skin)
                        val selected = skin == selectedSkin
                        val chipShape = RoundedCornerShape(spec.pillRadiusDp.coerceAtMost(16).dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(chipShape)
                                .background(
                                    if (selected) spec.inkPrimary.copy(alpha = 0.14f)
                                    else spec.inkPrimary.copy(alpha = 0.04f)
                                )
                                .border(
                                    width = if (selected) 1.2.dp else 0.75.dp,
                                    color = if (selected) spec.accent else spec.hairline,
                                    shape = chipShape
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSkin(skin)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("auth_atelier_${skin.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(itemSpec.canvasBg)
                                    .border(1.2.dp, itemSpec.accent, CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(itemSpec.accent)
                                )
                            }
                            Text(
                                text = itemSpec.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DmSansFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) spec.inkPrimary else spec.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Google Sign-In CTA
            val btnBg = if (spec.isLightPalette) Color(0xFF1F1C18) else Color(0xFFFAF7F2)
            val btnFg = if (spec.isLightPalette) Color(0xFFFFFCF7) else Color(0xFF101216)

            Button(
                onClick = onGoogleSignIn,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(spec.pillRadiusDp.coerceAtMost(28).dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnFg,
                    disabledContainerColor = btnBg.copy(alpha = 0.5f),
                    disabledContentColor = btnFg.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        strokeWidth = 2.2.dp,
                        color = btnFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Đang đăng nhập…",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmSansFontFamily),
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Tiếp tục với Google",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DmSansFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = DmSansFontFamily),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Đồng bộ bố cục, ghi chú và giao diện trên tài khoản Google của bạn.",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.5.sp
                ),
                color = if (spec.isLightPalette) Color(0xFF5C5347) else Color(0xFFD6CEC2).copy(alpha = 0.68f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
