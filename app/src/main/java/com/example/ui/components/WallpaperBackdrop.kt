package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalWallpaperContrast

/**
 * Clean OS Wallpaper Backdrop.
 * - "system" (default): completely transparent so Android's real System / Live Wallpaper shines through natively,
 *   paired only with subtle top/bottom edge scrims for razor-sharp clock and label readability.
 * - "custom": renders user's chosen photo via zero-permission Android Photo Picker.
 * - Bundled art presets ("sakura", "cyber", "matcha"): crisp edge-to-edge art without murky overlays.
 */
@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            wallpaperId == "custom" && customWallpaperUri.isNotBlank() -> {
                AsyncImage(
                    model = Uri.parse(customWallpaperUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            wallpaperId == "sakura" -> {
                Image(
                    painter = painterResource(R.drawable.img_wallpaper_sakura_1797170369673),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            wallpaperId == "cyber" -> {
                Image(
                    painter = painterResource(R.drawable.img_wallpaper_cyber_1797170370116),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            wallpaperId == "matcha" -> {
                Image(
                    painter = painterResource(R.drawable.img_wallpaper_matcha_1797170370462),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                // "system" -> Transparent so windowShowWallpaper displays live/static OS wallpaper natively
            }
        }

        // Ultra-refined optical edge scrims — lighten automatically on bright wallpapers via WallpaperColors
        val supportsDarkText = wallpaperId == "system" && LocalWallpaperContrast.current.supportsDarkText
        val topAlpha = if (supportsDarkText) 0.06f else 0.24f
        val bottomAlpha = if (supportsDarkText) 0.08f else 0.30f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = topAlpha),
                        0.18f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = bottomAlpha)
                    )
                )
        )
    }
}
