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
 * Liquid Glass 2.0 optical surface modifier.
 * Combines a luminous top-to-bottom glass sheen, translucent dark depth layer,
 * and diagonal specular hairline rim border — smooth at 120Hz across all Android versions.
 */
fun Modifier.liquidGlass(
    shape: Shape,
    baseAlpha: Float = 0.34f,
    tint: Color = Color.Black,
    borderWidth: Dp = 1.dp
): Modifier {
    val safeAlpha = baseAlpha.coerceIn(0.14f, 0.78f)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0.0f to tint.copy(alpha = (safeAlpha * 0.85f).coerceIn(0.10f, 0.72f)),
                1.0f to tint.copy(alpha = (safeAlpha * 1.15f).coerceIn(0.18f, 0.84f))
            )
        )
        .background(
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.14f),
                0.45f to Color.White.copy(alpha = 0.03f),
                1.0f to Color.Transparent
            )
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.24f)
                )
            ),
            shape = shape
        )
}
