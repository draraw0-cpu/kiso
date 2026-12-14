package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.model.IconShapeStyle
import kotlin.math.cos
import kotlin.math.sin

private val CachedSquircleShape: Shape = RoundedCornerShape(30)
private val CachedRoundedSquareShape: Shape = RoundedCornerShape(14.dp)
private val CachedTeardropShape: Shape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 16
)
private val CachedFlowerShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseRadius = minOf(cx, cy) * 0.88f
    val amplitude = minOf(cx, cy) * 0.12f
    val petals = 8
    val steps = 48
    for (i in 0..steps) {
        val theta = (2.0 * Math.PI * i) / steps
        val r = baseRadius + amplitude * cos(petals * theta).toFloat()
        val x = cx + r * cos(theta).toFloat()
        val y = cy + r * sin(theta).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun shapeForIconStyle(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.SQUIRCLE -> CachedSquircleShape
    IconShapeStyle.ROUNDED_SQUARE -> CachedRoundedSquareShape
    IconShapeStyle.TEARDROP -> CachedTeardropShape
    IconShapeStyle.FLOWER -> CachedFlowerShape
}
