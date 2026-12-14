package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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

@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = wallpaperId to customWallpaperUri,
            animationSpec = tween(260),
            label = "wallpaper_crossfade"
        ) { (wpId, customUri) ->
            when {
                wpId == "custom" && customUri.isNotBlank() -> {
                    val req = remember(customUri) {
                        ImageRequest.Builder(context)
                            .data(customUri)
                            .size(Size(1080, 1920))
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = "Hình nền tùy chọn",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "sakura" || wpId == "cyber" || wpId == "matcha" -> {
                    val resId = when (wpId) {
                        "sakura" -> R.drawable.img_wallpaper_sakura_1797170369673
                        "cyber" -> R.drawable.img_wallpaper_cyber_1797170370116
                        else -> R.drawable.img_wallpaper_matcha_1797170370462
                    }
                    val req = remember(resId) {
                        ImageRequest.Builder(context)
                            .data(resId)
                            .size(Size(1080, 1920))
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        contentDescription = "Hình nền $wpId",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "starlight_aurora" -> StarlightAuroraCanvas()
                wpId == "sunset_shrine" -> SunsetShrineCanvas()
                wpId == "ocean_sora" -> OceanSoraCanvas()
                else -> MaterialYouMeshCanvas()
            }
        }

        // Subtle readability scrim at very top & bottom edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.24f),
                            0.18f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.30f)
                        )
                    )
                )
        )
    }
}

/**
 * Lightweight downscaled wallpaper preview for Preset Studio cards so scrolling stays 120fps.
 */
@Composable
fun WallpaperThumbnail(
    wallpaperId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize()) {
        when (wallpaperId) {
            "sakura", "cyber", "matcha" -> {
                val resId = when (wallpaperId) {
                    "sakura" -> R.drawable.img_wallpaper_sakura_1797170369673
                    "cyber" -> R.drawable.img_wallpaper_cyber_1797170370116
                    else -> R.drawable.img_wallpaper_matcha_1797170370462
                }
                val req = remember(resId) {
                    ImageRequest.Builder(context)
                        .data(resId)
                        .size(Size(480, 220))
                        .crossfade(true)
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
        val starCoords = listOf(
            0.12f to 0.14f, 0.28f to 0.20f, 0.45f to 0.11f, 0.72f to 0.16f,
            0.86f to 0.25f, 0.18f to 0.42f, 0.64f to 0.36f, 0.82f to 0.48f,
            0.34f to 0.60f, 0.55f to 0.72f, 0.14f to 0.76f, 0.88f to 0.78f
        )
        starCoords.forEachIndexed { idx, (nx, ny) ->
            val alpha = 0.55f + (idx % 4) * 0.11f
            drawCircle(
                color = Color(0xFFFFF4D2).copy(alpha = alpha),
                radius = (2.0f + (idx % 3) * 1.2f) * density,
                center = Offset(size.width * nx, size.height * ny)
            )
        }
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
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x557C4DFF), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.75f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.20f, size.height * 0.75f)
        )
    }
}

@Composable
private fun MaterialYouMeshCanvas() {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.background

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = surface)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.20f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.18f, size.height * 0.20f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.48f),
                radius = size.width * 0.82f
            ),
            radius = size.width * 0.82f,
            center = Offset(size.width * 0.85f, size.height * 0.48f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(size.width * 0.35f, size.height * 0.85f),
                radius = size.width * 0.75f
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.35f, size.height * 0.85f)
        )
    }
}
