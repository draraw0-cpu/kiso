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
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.model.KiraVisualSkin
import com.example.ui.theme.LocalKiraAtelier
import com.example.ui.theme.LocalWallpaperContrast
import com.example.ui.theme.effectiveSupportsDarkWallpaperInk

@Immutable
data class CuratedWallpaperItem(
    val id: String,
    val title: String,
    val collection: String,
    @DrawableRes val drawableRes: Int,
    val supportsDarkInk: Boolean
)

/**
 * Kira OS 8.0 — 12 Curated Flagship Artworks organized into 4 collections.
 */
val CuratedWallpaperCatalog: List<CuratedWallpaperItem> = listOf(
    CuratedWallpaperItem(
        id = "wp_amber_silk",
        title = "Lụa hổ phách",
        collection = "Ánh sáng & Kính",
        drawableRes = R.drawable.img_wp_amber_silk_1797347580664,
        supportsDarkInk = false
    ),
    CuratedWallpaperItem(
        id = "atelier_editorial",
        title = "Kính hoàng hôn",
        collection = "Ánh sáng & Kính",
        drawableRes = R.drawable.img_atelier_editorial_1797343373780,
        supportsDarkInk = false
    ),
    CuratedWallpaperItem(
        id = "wp_mist_peaks",
        title = "Sương sớm núi đá",
        collection = "Thiên nhiên",
        drawableRes = R.drawable.img_wp_mist_peaks_1797347582756,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "wp_warm_dunes",
        title = "Cát tĩnh nắng mai",
        collection = "Giấy ấm & Tĩnh tại",
        drawableRes = R.drawable.img_wp_warm_dunes_1797347582339,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "atelier_zen",
        title = "Giấy Kyoto",
        collection = "Giấy ấm & Tĩnh tại",
        drawableRes = R.drawable.img_atelier_zen_1797343373689,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "wp_sunlit_concrete",
        title = "Bê tông đón nắng",
        collection = "Kiến trúc & Cơ khí",
        drawableRes = R.drawable.img_wp_sunlit_concrete_1797347582895,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "atelier_industrial",
        title = "Khối đá điêu khắc",
        collection = "Kiến trúc & Cơ khí",
        drawableRes = R.drawable.img_atelier_industrial_1797343374040,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "wp_night_horizon",
        title = "Chân trời đêm",
        collection = "Thuần khiết OLED",
        drawableRes = R.drawable.img_wp_night_horizon_1797347582932,
        supportsDarkInk = false
    ),
    CuratedWallpaperItem(
        id = "atelier_monolith",
        title = "Khối đêm tối giản",
        collection = "Thuần khiết OLED",
        drawableRes = R.drawable.img_atelier_monolith_1797343374627,
        supportsDarkInk = false
    ),
    CuratedWallpaperItem(
        id = "matcha",
        title = "Sớm trà xanh",
        collection = "Thiên nhiên",
        drawableRes = R.drawable.img_wallpaper_matcha_1797170370462,
        supportsDarkInk = true
    ),
    CuratedWallpaperItem(
        id = "sakura",
        title = "Đêm anh đào",
        collection = "Ánh sáng & Kính",
        drawableRes = R.drawable.img_wallpaper_sakura_1797170369673,
        supportsDarkInk = false
    ),
    CuratedWallpaperItem(
        id = "cyber",
        title = "Phố đêm ánh sáng",
        collection = "Thuần khiết OLED",
        drawableRes = R.drawable.img_wallpaper_cyber_1797170370116,
        supportsDarkInk = false
    )
)

@DrawableRes
fun curatedArtDrawableForSkin(skin: KiraVisualSkin): Int = when (skin) {
    KiraVisualSkin.CYBER_MONO -> R.drawable.img_wp_sunlit_concrete_1797347582895
    KiraVisualSkin.LIQUID_GLASS -> R.drawable.img_wp_amber_silk_1797347580664
    KiraVisualSkin.MATERIAL_PURE -> R.drawable.img_wp_warm_dunes_1797347582339
    KiraVisualSkin.NIAGARA_FLOW -> R.drawable.img_wp_night_horizon_1797347582932
}

@DrawableRes
fun curatedArtDrawableForId(wallpaperId: String): Int? =
    CuratedWallpaperCatalog.firstOrNull { it.id == wallpaperId }?.drawableRes

/**
 * Kira OS 8.0 Depth-Reactive Wallpaper Backdrop.
 * - Crossfades across 12 curated artworks, user Photo Picker images, and live system wallpaper
 * - Zooms smoothly (1.0x -> 1.09x) in lockstep with 1:1 gesture depth (Drawer / Spotlight / Folder / Shelf)
 * - Polarity-aware feathering preserves natural readability without washing out the artwork
 */
@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    depthFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val atelier = LocalKiraAtelier.current
    val systemContrast = LocalWallpaperContrast.current
    val effectiveId = if (wallpaperId.isBlank()) atelier.defaultWallpaperId else wallpaperId
    val clampedDepth = depthFraction.coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = Pair(effectiveId, customWallpaperUri),
            animationSpec = tween(durationMillis = 380),
            label = "os_wallpaper_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val zoom = 1f + clampedDepth * 0.085f
                    scaleX = zoom
                    scaleY = zoom
                }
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

        // Ultra-subtle optical edge feathering & progressive depth dimming
        val darkInk = effectiveSupportsDarkWallpaperInk(effectiveId, atelier.skin, systemContrast)
        val topScrimColor = if (darkInk) Color(0xFFFFFCF7) else Color(0xFF04060A)
        val topAlpha = if (darkInk) 0.06f else 0.20f
        val bottomAlpha = if (darkInk) 0.05f else 0.28f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to topScrimColor.copy(alpha = topAlpha),
                        0.18f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = bottomAlpha)
                    )
                )
        )

        if (clampedDepth > 0.01f) {
            val dimColor = if (atelier.isLightPalette) Color(0xFFF6F1E8) else Color(0xFF05070B)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dimColor.copy(alpha = clampedDepth * if (atelier.isLightPalette) 0.22f else 0.26f))
            )
        }
    }
}
