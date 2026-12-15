package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    val isDark = when {
        visualSkin == KiraVisualSkin.CYBER_MONO -> true
        darkModeOption == DarkModeOption.SYSTEM -> isSystemInDarkTheme()
        darkModeOption == DarkModeOption.LIGHT -> false
        else -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        visualSkin == KiraVisualSkin.CYBER_MONO -> GamingMechaDarkScheme
        (useDynamicColor || visualSkin == KiraVisualSkin.MATERIAL_PURE || themeStyle == ThemeStyle.MATERIAL_YOU) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeForStyle(themeStyle, isDark)
    }

    val skinTypography = typographyForSkin(visualSkin)

    CompositionLocalProvider(
        LocalKiraSkin provides visualSkin,
        LocalWallpaperContrast provides wallpaperContrast
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = skinTypography,
            shapes = KiraShapes,
            content = content
        )
    }
}
