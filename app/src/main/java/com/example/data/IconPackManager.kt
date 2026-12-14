package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class InstalledIconPack(
    val packageName: String,
    val label: String
)

/**
 * Memory-safe, crash-proof Icon Engine for Kira Launcher 4.0.
 * - Always renders into dedicated software ARGB_8888 Bitmaps (never exposes Hardware or OS-shared Bitmaps).
 * - Never calls Kotlin .use{} on XmlResourceParser (safe on all Android API 24-36 devices).
 * - Supports 2-tier pre-warming (Home/Dock instant pre-warm + background Drawer batch pre-warm)
 *   so icons render synchronously on Frame 0 with zero gray letter flashing.
 */
class IconPackManager(context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    private val appFilterCache = ConcurrentHashMap<String, Map<String, String>>()
    private val packResourcesCache = ConcurrentHashMap<String, Resources>()

    // 48MB memory-bounded LRU cache of decoded software ARGB_8888 ImageBitmaps
    private val maxCacheKb = ((Runtime.getRuntime().maxMemory() / 1024L).toInt() / 6)
        .coerceIn(16 * 1024, 56 * 1024)

    private val iconCache = object : LruCache<String, ImageBitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(4)
        }
    }

    private val _cacheVersion = MutableStateFlow(0)
    val cacheVersion: StateFlow<Int> = _cacheVersion.asStateFlow()

    private val iconPx: Int = (60f * appContext.resources.displayMetrics.density)
        .toInt()
        .coerceIn(96, 168)

    fun buildKey(
        packageName: String,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int
    ): String {
        return if (monochrome) {
            "$packageName|$iconPackPkg|M|$tintArgb|$bgArgb"
        } else {
            "$packageName|$iconPackPkg|C"
        }
    }

    /**
     * Synchronous O(1) cache lookup safe to call directly during Composition for Frame-0 rendering.
     */
    fun getCachedIcon(
        packageName: String,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int
    ): ImageBitmap? {
        val key = buildKey(packageName, iconPackPkg, monochrome, tintArgb, bgArgb)
        return iconCache.get(key)
    }

    suspend fun discoverIconPacks(): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK"
        )
        val seen = LinkedHashMap<String, InstalledIconPack>()
        for (action in actions) {
            val intent = Intent(action)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == appContext.packageName || seen.containsKey(pkg)) continue
                val label = runCatching { ri.loadLabel(pm).toString().trim() }
                    .getOrDefault(pkg)
                    .ifBlank { pkg }
                seen[pkg] = InstalledIconPack(packageName = pkg, label = label)
            }
        }
        seen.values.sortedBy { it.label.lowercase() }
    }

    /**
     * Tier-1 pre-warm: synchronously decodes Home + Dock priority icons so Frame 1 shows 100% crisp icons.
     */
    suspend fun prewarmPriority(
        apps: List<InstalledAppInfo>,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int
    ) = withContext(Dispatchers.IO) {
        if (apps.isEmpty()) return@withContext
        if (iconPackPkg.isNotBlank()) {
            loadAppFilterMap(iconPackPkg)
        }
        var decodedAny = false
        for (app in apps) {
            val key = buildKey(app.packageName, iconPackPkg, monochrome, tintArgb, bgArgb)
            if (iconCache.get(key) == null) {
                decodeAndCache(app.packageName, app.activityName, iconPackPkg, monochrome, tintArgb, bgArgb, key)
                decodedAny = true
            }
        }
        if (decodedAny) {
            _cacheVersion.value = _cacheVersion.value + 1
        }
    }

    /**
     * Tier-2 pre-warm: quietly decodes remaining Drawer icons in small batches in background
     * so opening the App Drawer displays 100% crisp icons immediately with zero flicker.
     */
    suspend fun prewarmAllInBackground(
        apps: List<InstalledAppInfo>,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int
    ) = withContext(Dispatchers.IO) {
        if (apps.isEmpty()) return@withContext
        if (iconPackPkg.isNotBlank()) {
            loadAppFilterMap(iconPackPkg)
        }
        var batchCount = 0
        for (app in apps) {
            val key = buildKey(app.packageName, iconPackPkg, monochrome, tintArgb, bgArgb)
            if (iconCache.get(key) != null) continue
            decodeAndCache(app.packageName, app.activityName, iconPackPkg, monochrome, tintArgb, bgArgb, key)
            batchCount++
            if (batchCount >= 16) {
                batchCount = 0
                _cacheVersion.value = _cacheVersion.value + 1
                yield()
            }
        }
        if (batchCount > 0) {
            _cacheVersion.value = _cacheVersion.value + 1
        }
    }

    suspend fun loadIcon(
        packageName: String,
        activityName: String,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int
    ): ImageBitmap? {
        val key = buildKey(packageName, iconPackPkg, monochrome, tintArgb, bgArgb)
        iconCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val decoded = decodeAndCache(
                packageName = packageName,
                activityName = activityName,
                iconPackPkg = iconPackPkg,
                monochrome = monochrome,
                tintArgb = tintArgb,
                bgArgb = bgArgb,
                cacheKey = key
            )
            if (decoded != null) {
                _cacheVersion.value = _cacheVersion.value + 1
            }
            decoded
        }
    }

    private fun decodeAndCache(
        packageName: String,
        activityName: String,
        iconPackPkg: String,
        monochrome: Boolean,
        tintArgb: Int,
        bgArgb: Int,
        cacheKey: String
    ): ImageBitmap? {
        val packDrawable = if (iconPackPkg.isNotBlank()) {
            resolveFromIconPack(iconPackPkg, packageName, activityName)
        } else null

        val rawDrawable = packDrawable ?: runCatching {
            if (activityName.isNotBlank()) {
                val cn = android.content.ComponentName(packageName, activityName)
                pm.getActivityIcon(cn)
            } else {
                pm.getApplicationIcon(packageName)
            }
        }.getOrElse {
            runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
        } ?: return null

        val bmp = runCatching {
            if (monochrome) {
                renderMonochromeArgb(rawDrawable, iconPx, tintArgb, bgArgb)
            } else {
                renderSafeArgb(rawDrawable, iconPx)
            }
        }.getOrNull() ?: return null

        val imageBitmap = bmp.asImageBitmap()
        iconCache.put(cacheKey, imageBitmap)
        return imageBitmap
    }

    /**
     * Always allocates a fresh software ARGB_8888 bitmap so we NEVER touch HARDWARE bitmaps
     * or OS-shared recycled bitmaps.
     */
    private fun renderSafeArgb(drawable: Drawable, sizePx: Int): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (drawable is BitmapDrawable) {
            val src = drawable.bitmap
            if (src != null && !src.isRecycled) {
                val softwareSrc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
                    runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
                } else {
                    src
                }
                if (softwareSrc != null) {
                    val dstRect = android.graphics.Rect(0, 0, sizePx, sizePx)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(softwareSrc, null, dstRect, paint)
                    if (softwareSrc !== src) softwareSrc.recycle()
                    return out
                }
            }
        }
        val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable
        copy.setBounds(0, 0, sizePx, sizePx)
        copy.draw(canvas)
        return out
    }

    private fun renderMonochromeArgb(
        drawable: Drawable,
        sizePx: Int,
        tintArgb: Int,
        bgArgb: Int
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(bgArgb)

        // Android 13+ native AdaptiveIconDrawable monochrome layer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome?.constantState?.newDrawable()?.mutate()
            if (mono != null) {
                val inset = (sizePx * 0.14f).toInt()
                mono.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                mono.colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
                mono.draw(canvas)
                return out
            }
        }

        // Clean monochrome fallback for standard icons
        val pad = (sizePx * 0.16f).toInt()
        val innerSize = (sizePx - pad * 2).coerceAtLeast(16)
        val base = renderSafeArgb(drawable, innerSize)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val desat = ColorMatrix().apply { setSaturation(0f) }
            colorFilter = ColorMatrixColorFilter(desat)
            alpha = 235
        }
        canvas.drawBitmap(base, pad.toFloat(), pad.toFloat(), paint)
        // Subtle tint wash so icons harmonize smoothly with Material You palette
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintArgb
            alpha = 46
        }
        canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), washPaint)
        base.recycle()
        return out
    }

    private fun resolveFromIconPack(
        packPkg: String,
        targetPkg: String,
        targetActivity: String
    ): Drawable? {
        val map = loadAppFilterMap(packPkg)
        if (map.isEmpty()) return null

        val componentKey = if (targetActivity.isNotBlank()) {
            "ComponentInfo{$targetPkg/$targetActivity}"
        } else ""

        val drawableName = (if (componentKey.isNotEmpty()) map[componentKey] else null)
            ?: map["pkg:$targetPkg"]
            ?: return null

        val res = getPackResources(packPkg) ?: return null
        val resId = res.getIdentifier(drawableName, "drawable", packPkg)
        if (resId == 0) return null
        return runCatching { res.getDrawable(resId, null) }.getOrNull()
    }

    private fun getPackResources(packPkg: String): Resources? {
        return packResourcesCache[packPkg] ?: runCatching {
            pm.getResourcesForApplication(packPkg)
        }.getOrNull()?.also { packResourcesCache[packPkg] = it }
    }

    private fun loadAppFilterMap(packPkg: String): Map<String, String> {
        appFilterCache[packPkg]?.let { return it }
        val map = HashMap<String, String>(256)
        val res = getPackResources(packPkg) ?: return emptyMap()
        val xmlId = res.getIdentifier("appfilter", "xml", packPkg)
        if (xmlId != 0) {
            var parser: XmlResourceParser? = null
            try {
                parser = res.getXml(xmlId)
                parseAppFilter(parser, map)
            } catch (_: Throwable) {
                // Ignore malformed icon pack XML safely
            } finally {
                runCatching { parser?.close() }
            }
        }
        appFilterCache[packPkg] = map
        return map
    }

    private fun parseAppFilter(parser: XmlPullParser, out: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component").orEmpty()
                val drawable = parser.getAttributeValue(null, "drawable").orEmpty()
                if (component.isNotBlank() && drawable.isNotBlank()) {
                    out[component] = drawable
                    val start = component.indexOf('{')
                    val slash = component.indexOf('/')
                    if (start >= 0 && slash > start + 1) {
                        val pkg = component.substring(start + 1, slash)
                        out.putIfAbsent("pkg:$pkg", drawable)
                    }
                }
            }
            event = parser.next()
        }
    }

    fun clearCache() {
        iconCache.evictAll()
        _cacheVersion.value = _cacheVersion.value + 1
    }
}
