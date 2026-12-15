package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.DarkModeOption
import com.example.model.KiraVisualSkin
import com.example.model.ThemeStyle
import com.example.model.WallpaperContrastState

val LocalKiraSkin = staticCompositionLocalOf { KiraVisualSkin.LIQUID_GLASS }
val LocalWallpaperContrast = staticCompositionLocalOf { WallpaperContrastState() }

val KiraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun KiraLauncherTheme(
    themeStyle: ThemeStyle = ThemeStyle.SAKURA,
    visualSkin: KiraVisualSkin = KiraVisualSkin.LIQUID_GLASS,
    wallpaperContrast: WallpaperContrastState = WallpaperContrastState(),
    darkModeOption: DarkModeOption = DarkModeOption.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val atelierSpec = remember(visualSkin) { atelierSpecFor(visualSkin) }
    val context = LocalContext.current

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && themeStyle == ThemeStyle.MATERIAL_YOU -> {
            if (atelierSpec.isLightPalette && darkModeOption != DarkModeOption.DARK) {
                dynamicLightColorScheme(context)
            } else {
                dynamicDarkColorScheme(context)
            }
        }
        else -> atelierColorSchemeFor(visualSkin)
    }

    val skinTypography = remember(visualSkin) { typographyForSkin(visualSkin) }
    val atelierShapes = remember(atelierSpec) {
        Shapes(
            extraSmall = RoundedCornerShape((atelierSpec.cardRadiusDp - 10).coerceAtLeast(6).dp),
            small = RoundedCornerShape((atelierSpec.cardRadiusDp - 6).coerceAtLeast(10).dp),
            medium = RoundedCornerShape(atelierSpec.cardRadiusDp.dp),
            large = RoundedCornerShape(atelierSpec.dockRadiusDp.dp),
            extraLarge = RoundedCornerShape((atelierSpec.dockRadiusDp + 6).dp),
        )
    }

    CompositionLocalProvider(
        LocalKiraSkin provides visualSkin,
        LocalKiraAtelier provides atelierSpec,
        LocalWallpaperContrast provides wallpaperContrast
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = skinTypography,
            shapes = atelierShapes,
            content = content
        )
    }
}
