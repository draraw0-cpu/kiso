package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveMediaState
import kotlinx.coroutines.delay

/**
 * Live Media Capsule 2.0:
 * - Appears cleanly under the Home header ONLY when real system MediaSession playback is active
 * - Real-time position ticker + interactive seek scrubber (transportControls.seekTo)
 * - Tapping album art launches the currently playing media application
 */
@Composable
fun LiveMediaCapsule(
    media: ActiveMediaState?,
    glassOpacity: Float,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit = {},
    onOpenMediaApp: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = media != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val current = media ?: return@AnimatedVisibility
        val capsuleShape = RoundedCornerShape(26.dp)

        var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
        var isScrubbing by remember(current.title) { mutableStateOf(false) }
        var scrubFraction by remember(current.title) { mutableFloatStateOf(0f) }

        LaunchedEffect(current.isPlaying, current.positionMs, current.durationMs, current.lastUpdateElapsedMs) {
            nowElapsed = SystemClock.elapsedRealtime()
            while (current.isPlaying && current.durationMs > 0L) {
                delay(1_000L)
                nowElapsed = SystemClock.elapsedRealtime()
            }
        }

        val estimatedPosMs = current.estimatedPositionMs(nowElapsed)
        val liveFraction = if (current.durationMs > 0L) {
            (estimatedPosMs.toFloat() / current.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val sliderValue = if (isScrubbing) scrubFraction else liveFraction
        val displayedPosMs = if (isScrubbing) (scrubFraction * current.durationMs).toLong() else estimatedPosMs

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = capsuleShape, baseAlpha = (glassOpacity + 0.10f).coerceAtMost(0.72f))
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = if (current.durationMs > 0L) 6.dp else 8.dp)
                .testTag("live_media_capsule")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        .clickable(enabled = current.packageName.isNotBlank()) {
                            onOpenMediaApp(current.packageName)
                        }
                        .testTag("media_album_art_btn")
                ) {
                    if (current.albumArt != null) {
                        Image(
                            bitmap = current.albumArt,
                            contentDescription = current.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = current.packageName.isNotBlank()) {
                            onOpenMediaApp(current.packageName)
                        }
                ) {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = current.artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.size(38.dp).testTag("media_prev_btn")
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Bài trước",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .testTag("media_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (current.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (current.isPlaying) "Tạm dừng" else "Phát tiếp",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(38.dp).testTag("media_next_btn")
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Bài tiếp theo",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (current.durationMs > 0L) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = formatMediaTime(displayedPosMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.74f)
                    )
                    Slider(
                        value = sliderValue,
                        onValueChange = { next ->
                            isScrubbing = true
                            scrubFraction = next
                        },
                        onValueChangeFinished = {
                            val targetMs = (scrubFraction * current.durationMs).toLong()
                            isScrubbing = false
                            onSeekTo(targetMs)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .testTag("media_capsule_scrubber")
                    )
                    Text(
                        text = formatMediaTime(current.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.74f)
                    )
                }
            }
        }
    }
}

internal fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
