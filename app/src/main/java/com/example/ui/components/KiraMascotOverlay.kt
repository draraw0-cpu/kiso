package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DeviceTelemetry
import com.example.model.MascotMoodStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun KiraMascotOverlay(
    posX: Float,
    posY: Float,
    moodStyle: MascotMoodStyle,
    telemetry: DeviceTelemetry,
    onPositionCommitted: (Float, Float) -> Unit,
    onOpenPresets: () -> Unit,
    onHideMascot: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val avatarSizePx = with(density) { 74.dp.toPx() }
        val maxW = (constraints.maxWidth - avatarSizePx).coerceAtLeast(1f)
        val maxH = (constraints.maxHeight - avatarSizePx).coerceAtLeast(1f)

        var offsetX by remember(posX, maxW) { mutableFloatStateOf((posX * maxW).coerceIn(0f, maxW)) }
        var offsetY by remember(posY, maxH) { mutableFloatStateOf((posY * maxH).coerceIn(0f, maxH)) }
        var showBubble by remember { mutableStateOf(false) }
        var tapCount by remember { mutableIntStateOf(0) }
        var bounceTrigger by remember { mutableStateOf(false) }

        LaunchedEffect(bounceTrigger) {
            if (bounceTrigger) {
                delay(240)
                bounceTrigger = false
            }
        }

        val infinite = rememberInfiniteTransition(label = "kira_bob")
        val bobDp by infinite.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                tween(1700, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "bob_offset"
        )
        val tapScale by animateFloatAsState(
            targetValue = if (bounceTrigger) 1.18f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "kira_tap_scale"
        )

        val message = remember(tapCount, moodStyle, telemetry.hourOfDay, telemetry.batteryPercent, telemetry.charging) {
            mascotDialogue(tapCount, moodStyle, telemetry)
        }

        val placeBubbleLeft = offsetX > maxW * 0.45f

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), (offsetY + bobDp * density.density).roundToInt()) }
                .pointerInput(maxW, maxH) {
                    detectDragGestures(
                        onDragEnd = {
                            onPositionCommitted(
                                (offsetX / maxW).coerceIn(0.05f, 0.92f),
                                (offsetY / maxH).coerceIn(0.08f, 0.78f)
                            )
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(0f, maxW)
                        offsetY = (offsetY + dragAmount.y).coerceIn(0f, maxH)
                    }
                }
        ) {
            Column(
                horizontalAlignment = if (placeBubbleLeft) Alignment.End else Alignment.Start
            ) {
                AnimatedVisibility(
                    visible = showBubble,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        tonalElevation = 8.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .widthIn(max = 225.dp)
                            .border(
                                1.2.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = " Kira-chan",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                TextButton(onClick = {
                                    showBubble = false
                                    onOpenPresets()
                                }) {
                                    Text("Đổi Preset", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = {
                                    showBubble = false
                                    onHideMascot()
                                }) {
                                    Text("Tạm ẩn", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(74.dp)
                        .scale(tapScale)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(3.dp)
                        .clip(CircleShape)
                        .clickable {
                            tapCount++
                            bounceTrigger = true
                            showBubble = !showBubble
                        }
                        .testTag("kira_mascot_avatar")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mascot_kira_1797170370998),
                        contentDescription = "Nhân vật Mascot Kira-chan tương tác",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private fun mascotDialogue(
    tapCount: Int,
    moodStyle: MascotMoodStyle,
    telemetry: DeviceTelemetry
): String {
    if (telemetry.charging) {
        return "Đang sạc đầy năng lượng (${telemetry.batteryPercent}%) ⚡ Kira cũng thấy hào hứng lây nè!"
    }
    if (telemetry.batteryPercent <= 20) {
        return "Pin còn ${telemetry.batteryPercent}% thôi đó, cắm sạc sớm kẻo mình buồn ngủ nha 🔋"
    }
    val pool = when (moodStyle) {
        MascotMoodStyle.CHEERFUL -> listOf(
            "Kira-kira~! Hôm nay màn hình của bạn lấp lánh quá luôn ✨",
            "Vuốt xuống để gọi Spotlight tính toán cực nhanh nhé!",
            "Thử 1 chạm đổi sang Preset Cyber Neon hoặc Matcha xem sao 🌸",
            "Bạn có thể kéo mình đi bất kỳ góc nào trên màn hình đó!"
        )
        MascotMoodStyle.COZY -> listOf(
            "Uống một ngụm trà ấm rồi thư giãn chút nhé 🍵",
            "Mọi thứ thật êm dịu hôm nay, ghi chú lại việc nhỏ vào Widget nha.",
            "Chạm nhẹ nút nhạc để chill cùng giai điệu yêu thích 🎵"
        )
        MascotMoodStyle.CYBER -> listOf(
            "Hệ thống Kira OS đang đạt 100% phong độ! Pin ${telemetry.batteryPercent}% ⚡",
            "Spotlight đã sẵn sàng — tìm app hay tính toán đều siêu tốc.",
            "Muốn giấu app bí mật? Két riêng tư bảo vệ bằng mã PIN luôn sẵn sàng 🔒"
        )
        MascotMoodStyle.ZEN -> listOf(
            "Giữ màn hình gọn gàng, tâm trí sẽ nhẹ nhàng hơn 🌿",
            "Chạm đúp vùng trống nếu muốn mở nhanh lối tắt bạn đã cài nhé.",
            "Chúc bạn một ngày thật bình yên và hiệu quả ✨"
        )
    }
    return pool[tapCount % pool.size]
}
