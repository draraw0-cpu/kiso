package com.example.data

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.example.model.WallpaperContrastState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Real Android WallpaperManager integration for Kira OS Launcher 6.0:
 * 1. Live WallpaperColors luminance & accent observation (API 27+) to automatically
 *    switch Home clock/labels between luminous white and crisp graphite ink.
 * 2. Smooth system Wallpaper Parallax synced to HorizontalPager scroll fractions.
 */
object WallpaperIntelligence {

    fun observeWallpaperContrast(context: Context): Flow<WallpaperContrastState> = callbackFlow {
        val appContext = context.applicationContext
        val wm = runCatching { WallpaperManager.getInstance(appContext) }.getOrNull()

        fun extractState(colors: WallpaperColors?): WallpaperContrastState {
            if (colors == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
                return WallpaperContrastState()
            }
            val supportsDarkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
            } else {
                // Estimate perceptual luminance of primary color for API 27–30
                val c = colors.primaryColor
                val luminance = 0.2126f * c.red() + 0.7152f * c.green() + 0.0722f * c.blue()
                luminance > 0.72f
            }
            val primaryArgb = colors.primaryColor.toArgb()
            val secondaryArgb = colors.secondaryColor?.toArgb() ?: primaryArgb
            return WallpaperContrastState(
                supportsDarkText = supportsDarkText,
                primaryColorArgb = primaryArgb,
                secondaryColorArgb = secondaryArgb
            )
        }

        if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            val initial = runCatching {
                extractState(wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
            }.getOrDefault(WallpaperContrastState())
            trySend(initial)

            val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                    trySend(extractState(colors))
                }
            }
            val handler = Handler(Looper.getMainLooper())
            runCatching { wm.addOnColorsChangedListener(listener, handler) }

            awaitClose {
                runCatching { wm.removeOnColorsChangedListener(listener) }
            }
        } else {
            trySend(WallpaperContrastState())
            awaitClose {}
        }
    }

    /**
     * Drives real Android static & Live Wallpaper horizontal parallax smoothly as the user swipes Home pages.
     */
    fun applyWallpaperParallax(
        context: Context,
        windowToken: IBinder?,
        totalPages: Int,
        continuousPagePosition: Float
    ) {
        if (windowToken == null || totalPages <= 1) return
        runCatching {
            val wm = WallpaperManager.getInstance(context.applicationContext)
            val maxIndex = (totalPages - 1).coerceAtLeast(1)
            val step = 1f / maxIndex.toFloat()
            val xOffset = (continuousPagePosition / maxIndex.toFloat()).coerceIn(0f, 1f)
            wm.setWallpaperOffsetSteps(step, 1f)
            wm.setWallpaperOffsets(windowToken, xOffset, 0.5f)
        }
    }
}
