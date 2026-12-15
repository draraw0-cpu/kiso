package com.example.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppShortcutItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Genuine Android LauncherApps Shortcut Host integration (API 25+).
 * Safely checks hasShortcutHostPermission() (granted automatically when Kira is Default Launcher),
 * fetches real Static & Dynamic app shortcuts + icons, and launches them natively via startShortcut().
 */
class AppShortcutManager(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps: LauncherApps? =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    fun hasShortcutPermission(): Boolean {
        val la = launcherApps ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                la.hasShortcutHostPermission()
            } else false
        }.getOrDefault(false)
    }

    suspend fun loadShortcutsForPackage(packageName: String): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        val la = launcherApps ?: return@withContext emptyList()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        if (!hasShortcutPermission()) return@withContext emptyList()

        runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
            }
            val raw: List<ShortcutInfo> = la.getShortcuts(query, Process.myUserHandle()).orEmpty()
            val densityDpi = appContext.resources.displayMetrics.densityDpi
            raw.sortedBy { it.rank }
                .take(4)
                .mapNotNull { info ->
                    val label = (info.shortLabel ?: info.longLabel)?.toString()?.trim().orEmpty()
                    if (label.isEmpty()) return@mapNotNull null
                    val iconBmp = runCatching {
                        val drawable = la.getShortcutIconDrawable(info, densityDpi) ?: return@runCatching null
                        drawableToBitmap(drawable, 72)
                    }.getOrNull()
                    AppShortcutItem(
                        id = info.id,
                        packageName = info.`package`,
                        shortLabel = label,
                        icon = iconBmp
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(packageName: String, shortcutId: String, sourceRect: Rect? = null): Boolean {
        val la = launcherApps ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        if (!hasShortcutPermission()) return false
        return runCatching {
            la.startShortcut(packageName, shortcutId, sourceRect, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable, sizePx: Int): ImageBitmap? {
        return runCatching {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }
}
