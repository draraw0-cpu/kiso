package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import kotlin.math.sin

@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = wallpaperId to customWallpaperUri,
            animationSpec = tween(420),
            label = "wallpaper_crossfade"
        ) { (wpId, customUri) ->
            when {
                wpId == "custom" && customUri.isNotBlank() -> {
                    AsyncImage(
                        model = customUri,
                        contentDescription = "Hình nền tùy chọn",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "sakura" -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_sakura_1797170369673),
                        contentDescription = "Hình nền Sakura Dream",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "cyber" -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_cyber_1797170370116),
                        contentDescription = "Hình nền Cyber Neon Tokyo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "matcha" -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_matcha_1797170370462),
                        contentDescription = "Hình nền Matcha Mochi Cozy",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                wpId == "starlight_aurora" -> StarlightAuroraCanvas()
                wpId == "sunset_shrine" -> SunsetShrineCanvas()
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

@Composable
private fun StarlightAuroraCanvas() {
    val transition = rememberInfiniteTransition(label = "starlight")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "star_phase"
    )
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
            val twinkle = 0.45f + 0.55f * ((sin(phase + idx * 0.9f) + 1f) / 2f)
            val center = Offset(size.width * nx, size.height * ny)
            drawCircle(
                color = Color(0xFFFFF4D2).copy(alpha = twinkle),
                radius = (2.2f + (idx % 3) * 1.4f) * density,
                center = center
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
