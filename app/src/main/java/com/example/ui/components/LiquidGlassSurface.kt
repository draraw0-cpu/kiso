package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Refined Optical Refraction Glass modifier (used as luminous fallback across overlays).
 * Replaces muddy dark-black glass with warm-specular multi-layer optical refraction.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    baseAlpha: Float = 0.34f,
    tint: Color = Color(0xFF131B2B),
    borderWidth: Dp = 0.85.dp
): Modifier {
    val safeAlpha = baseAlpha.coerceIn(0.18f, 0.78f)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0.0f to tint.copy(alpha = (safeAlpha * 0.90f).coerceIn(0.14f, 0.74f)),
                1.0f to tint.copy(alpha = (safeAlpha * 1.12f).coerceIn(0.22f, 0.84f))
            )
        )
        .background(
            Brush.verticalGradient(
                0.0f to Color(0xFFFFF8EE).copy(alpha = 0.16f),
                0.38f to Color(0xFFFFF8EE).copy(alpha = 0.03f),
                1.0f to Color.Transparent
            )
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFFFFF8EE).copy(alpha = 0.40f),
                    Color(0xFFFFF8EE).copy(alpha = 0.09f),
                    Color(0xFFE6C79C).copy(alpha = 0.22f)
                )
            ),
            shape = shape
        )
}
