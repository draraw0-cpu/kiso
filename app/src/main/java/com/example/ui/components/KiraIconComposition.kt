package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.example.data.IconPackManager
import com.example.model.InstalledAppInfo

@Immutable
data class KiraIconEnv(
    val iconPackManager: IconPackManager? = null,
    val selectedIconPack: String = "",
    val monochromeEnabled: Boolean = false
)

val LocalKiraIconEnv = compositionLocalOf { KiraIconEnv() }

/**
 * Progressive, LruCache-backed App Icon renderer:
 * - Reads synchronous RAM cache on Frame 0 (zero flash / zero recomposition jitter).
 * - Decodes off the main thread on Dispatchers.IO when missing.
 * - Seamlessly renders installed Play Store Icon Packs or Android 13+ Material You Monochrome icons.
 */
@Composable
fun KiraAppIconImage(
    app: InstalledAppInfo,
    modifier: Modifier = Modifier
) {
    val env = LocalKiraIconEnv.current
    val bgArgb = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val fgArgb = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()

    val manager = env.iconPackManager
    val pack = env.selectedIconPack
    val mono = env.monochromeEnabled

    val initialBitmap: ImageBitmap? = remember(app.packageName, pack, mono, bgArgb, fgArgb, manager) {
        app.icon ?: manager?.getCachedIcon(app.packageName, pack, mono, bgArgb, fgArgb)
    }

    var bitmap by remember(app.packageName, pack, mono, bgArgb, fgArgb, manager) {
        mutableStateOf(initialBitmap)
    }

    LaunchedEffect(app.packageName, app.activityName, pack, mono, bgArgb, fgArgb, manager) {
        if (bitmap == null && manager != null) {
            bitmap = manager.loadIcon(
                app = app,
                iconPackPackage = pack,
                monochromeEnabled = mono,
                bgArgb = bgArgb,
                fgArgb = fgArgb
            )
        }
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
