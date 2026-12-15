package com.example.ui.components

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import com.example.model.KiraVisualSkin
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.LocalWallpaperContrast
import com.example.ui.theme.effectiveSupportsDarkWallpaperInk

@DrawableRes
fun curatedArtDrawableForSkin(skin: KiraVisualSkin): Int = when (skin) {
    KiraVisualSkin.CYBER_MONO -> R.drawable.img_atelier_industrial_1797343374040
    KiraVisualSkin.LIQUID_GLASS -> R.drawable.img_atelier_editorial_1797343373780
    KiraVisualSkin.MATERIAL_PURE -> R.drawable.img_atelier_zen_1797343373689
    KiraVisualSkin.NIAGARA_FLOW -> R.drawable.img_atelier_monolith_1797343374627
}

@DrawableRes
fun curatedArtDrawableForId(wallpaperId: String): Int? = when (wallpaperId) {
    "atelier_industrial" -> R.drawable.img_atelier_industrial_1797343374040
    "atelier_editorial" -> R.drawable.img_atelier_editorial_1797343373780
    "atelier_zen" -> R.drawable.img_atelier_zen_1797343373689
    "atelier_monolith" -> R.drawable.img_atelier_monolith_1797343374627
    "sakura" -> R.drawable.img_wallpaper_sakura_1797170369673
    "cyber" -> R.drawable.img_wallpaper_cyber_1797170370116
    "matcha" -> R.drawable.img_wallpaper_matcha_1797170370462
    else -> null
}

/**
 * Kira Atelier 7.0 Gallery Wallpaper Backdrop.
 * Smoothly crossfades between curated museum-grade 9:16 artworks, user Photo Picker images,
 * and native Android System Live Wallpaper — with delicate polarity-aware edge feathering.
 */
@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val systemContrast = LocalWallpaperContrast.current
    val effectiveId = if (wallpaperId.isBlank()) atelier.defaultWallpaperId else wallpaperId

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = Pair(effectiveId, customWallpaperUri),
            animationSpec = tween(durationMillis = 420),
            label = "atelier_wallpaper_crossfade"
        ) { (wpId, uri) ->
            val resId = curatedArtDrawableForId(wpId)
            when {
                wpId == "custom" && uri.isNotBlank() -> {
                    AsyncImage(
                        model = Uri.parse(uri),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                resId != null -> {
                    Image(
                        painter = painterResource(resId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    // "system" -> Transparent so Android's native windowShowWallpaper renders live wallpaper
                }
            }
        }

        // Ultra-delicate optical edge feathering — respects bright Warm Zen & Industrial studio walls
        val darkInk = effectiveSupportsDarkWallpaperInk(effectiveId, atelier.skin, systemContrast)
        val topScrimColor = if (darkInk) Color(0xFFFFFCF7) else Color(0xFF04060A)
        val topAlpha = if (darkInk) 0.08f else 0.22f
        val bottomAlpha = if (darkInk) 0.04f else 0.26f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to topScrimColor.copy(alpha = topAlpha),
                        0.20f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = bottomAlpha)
                    )
                )
        )
    }
}
