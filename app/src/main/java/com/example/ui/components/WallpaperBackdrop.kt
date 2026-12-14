package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R

/**
 * Supports real Android System / Live Wallpaper ("system") with ZERO overdraw,
 * plus memory-cached Coil downscaled wallpapers and ultra-fast vector gradients.
 */
@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        when {
            wallpaperId == "system" -> {
                // Transparent center lets Android's native / Live Wallpaper shine straight through at 0% GPU cost!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.22f),
                                    0.22f to Color.Transparent,
                                    0.78f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.28f)
                                )
                            )
                        )
                )
            }
            wallpaperId == "custom" && customWallpaperUri.isNotBlank() -> {
                val req = remember(customWallpaperUri) {
                    ImageRequest.Builder(context)
                        .data(customWallpaperUri)
                        .size(Size(1080, 1920))
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = "Hình nền tùy chọn",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                EdgeReadabilityScrim()
            }
            wallpaperId == "sakura" || wallpaperId == "cyber" || wallpaperId == "matcha" -> {
                val resId = when (wallpaperId) {
                    "sakura" -> R.drawable.img_wallpaper_sakura_1797170369673
                    "cyber" -> R.drawable.img_wallpaper_cyber_1797170370116
                    else -> R.drawable.img_wallpaper_matcha_1797170370462
                }
                val req = remember(resId) {
                    ImageRequest.Builder(context)
                        .data(resId)
                        .size(Size(900, 1600))
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = "Hình nền $wallpaperId",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                EdgeReadabilityScrim()
            }
            wallpaperId == "starlight_aurora" -> {
                StarlightAuroraCanvas()
                EdgeReadabilityScrim()
            }
            wallpaperId == "sunset_shrine" -> {
                SunsetShrineCanvas()
                EdgeReadabilityScrim()
            }
            wallpaperId == "ocean_sora" -> {
                OceanSoraCanvas()
                EdgeReadabilityScrim()
            }
            else -> {
                MaterialYouMeshCanvas()
            }
        }
    }
}

@Composable
private fun EdgeReadabilityScrim() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.20f),
                        0.16f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.26f)
                    )
                )
            )
    )
}

@Composable
fun WallpaperThumbnail(
    wallpaperId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        when (wallpaperId) {
            "system" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF1E293B),
                                    Color(0xFF334155),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                )
            }
            "sakura", "cyber", "matcha" -> {
                val resId = when (wallpaperId) {
                    "sakura" -> R.drawable.img_wallpaper_sakura_1797170369673
                    "cyber" -> R.drawable.img_wallpaper_cyber_1797170370116
                    else -> R.drawable.img_wallpaper_matcha_1797170370462
                }
                val req = remember(resId) {
                    ImageRequest.Builder(context)
                        .data(resId)
                        .size(Size(420, 200))
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = "Xem trước $wallpaperId",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            "starlight_aurora" -> StarlightAuroraCanvas()
            "sunset_shrine" -> SunsetShrineCanvas()
            "ocean_sora" -> OceanSoraCanvas()
            else -> MaterialYouMeshCanvas()
        }
    }
}

@Composable
private fun StarlightAuroraCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF120C2B),
                    Color(0xFF24184E),
                    Color(0xFF422770),
                    Color(0xFF1D1338)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FF85C8), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.28f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.25f, size.height * 0.28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x5573D2FF), Color.Transparent),
                center = Offset(size.width * 0.80f, size.height * 0.56f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.80f, size.height * 0.56f)
        )
    }
}

@Composable
private fun SunsetShrineCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2A142D),
                    Color(0xFF6B2440),
                    Color(0xFFC84E3B),
                    Color(0xFFF39C48),
                    Color(0xFF2E141D)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x99FFE094), Color(0x33FF7E5F), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.62f),
                radius = size.width * 0.65f
            ),
            radius = size.width * 0.65f,
            center = Offset(size.width * 0.5f, size.height * 0.62f)
        )
    }
}

@Composable
private fun OceanSoraCanvas() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF073B66),
                    Color(0xFF0E74B2),
                    Color(0xFF38BDF8),
                    Color(0xFF8BE9FD),
                    Color(0xFF0C2A47)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88E0F7FF), Color(0x3338BDF8), Color.Transparent),
                center = Offset(size.width * 0.75f, size.height * 0.22f),
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = Offset(size.width * 0.75f, size.height * 0.22f)
        )
    }
}

@Composable
private fun MaterialYouMeshCanvas() {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.background

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = surface)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.22f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.20f, size.height * 0.22f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.52f),
                radius = size.width * 0.82f
            ),
            radius = size.width * 0.82f,
            center = Offset(size.width * 0.85f, size.height * 0.52f)
        )
    }
}
