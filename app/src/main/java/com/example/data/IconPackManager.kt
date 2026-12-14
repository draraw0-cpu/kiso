package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import kotlin.math.roundToInt

@Immutable
data class InstalledIconPack(
    val packageName: String,
    val label: String,
    val previewIcon: ImageBitmap? = null
)

/**
 * Real Android 3rd-party Icon Pack engine (ADW / Nova / Lawnchair appfilter.xml standard)
 * combined with an LruCache-backed progressive 120Hz icon loader and Android 13+
 * Material You Monochrome Themed Icon renderer.
 */
class IconPackManager(context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    // Memory-bounded LruCache (~20MB max) holding rasterized ImageBitmaps for zero-jank 120Hz grids
    private val bitmapCache: LruCache<String, ImageBitmap> = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheKb = (maxKb / 10).coerceIn(6 * 1024, 24 * 1024)
        object : LruCache<String, ImageBitmap>(cacheKb) {
            override fun sizeOf(key: String, value: ImageBitmap): Int {
                return ((value.width * value.height * 4) / 1024).coerceAtLeast(4)
            }
        }
    }

    private val packParseMutex = Mutex()

    @Volatile
    private var loadedPackPackage: String = ""

    @Volatile
    private var loadedPackResources: Resources? = null

    @Volatile
    private var componentToDrawableMap: Map<String, String> = emptyMap()

    @Volatile
    private var packageFallbackMap: Map<String, String> = emptyMap()

    private val themeActions = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK"
    )

    suspend fun discoverIconPacks(): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        val seen = LinkedHashMap<String, InstalledIconPack>()
        val myPkg = appContext.packageName
        for (action in themeActions) {
            val intent = Intent(action)
            val infos = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())

            for (info in infos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == myPkg || seen.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrDefault(pkg)
                    .ifEmpty { pkg }
                val preview = runCatching {
                    info.loadIcon(pm).toRasterBitmap(96).asImageBitmap()
                }.getOrNull()
                seen[pkg] = InstalledIconPack(
                    packageName = pkg,
                    label = label,
                    previewIcon = preview
                )
            }
        }
        seen.values.sortedBy { it.label.lowercase() }
    }

    fun clearCache() {
        bitmapCache.evictAll()
    }

    fun evictPackage(packageName: String) {
        val snapshot = bitmapCache.snapshot().keys.filter { it.startsWith("$packageName|") }
        snapshot.forEach { bitmapCache.remove(it) }
    }

    fun cacheKey(
        packageName: String,
        iconPackPackage: String,
        monochromeEnabled: Boolean,
        bgArgb: Int,
        fgArgb: Int
    ): String {
        return if (monochromeEnabled) {
            "$packageName|$iconPackPackage|mono|$bgArgb|$fgArgb"
        } else {
            "$packageName|$iconPackPackage|std"
        }
    }

    fun getCachedIcon(
        packageName: String,
        iconPackPackage: String,
        monochromeEnabled: Boolean,
        bgArgb: Int,
        fgArgb: Int
    ): ImageBitmap? {
        return bitmapCache.get(cacheKey(packageName, iconPackPackage, monochromeEnabled, bgArgb, fgArgb))
    }

    suspend fun loadIcon(
        app: InstalledAppInfo,
        iconPackPackage: String,
        monochromeEnabled: Boolean,
        bgArgb: Int,
        fgArgb: Int,
        sizePx: Int = 128
    ): ImageBitmap? {
        val key = cacheKey(app.packageName, iconPackPackage, monochromeEnabled, bgArgb, fgArgb)
        bitmapCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            bitmapCache.get(key)?.let { return@withContext it }

            if (iconPackPackage.isNotBlank()) {
                ensureIconPackLoaded(iconPackPackage)
            }

            val resolved: ImageBitmap? = runCatching {
                // 1. Try active 3rd-party Icon Pack first (when not overridden by monochrome)
                val packDrawable = if (iconPackPackage.isNotBlank() && !monochromeEnabled) {
                    loadDrawableFromPack(app.packageName, app.activityName)
                } else {
                    null
                }

                if (packDrawable != null) {
                    packDrawable.toRasterBitmap(sizePx).asImageBitmap()
                } else {
                    val baseDrawable = loadSystemDrawable(app.packageName, app.activityName)
                        ?: return@runCatching null

                    if (monochromeEnabled) {
                        renderMonochromeIcon(baseDrawable, sizePx, bgArgb, fgArgb).asImageBitmap()
                    } else {
                        baseDrawable.toRasterBitmap(sizePx).asImageBitmap()
                    }
                }
            }.getOrNull()

            if (resolved != null) {
                bitmapCache.put(key, resolved)
            }
            resolved
        }
    }

    private suspend fun ensureIconPackLoaded(packPkg: String) {
        if (loadedPackPackage == packPkg && loadedPackResources != null) return
        packParseMutex.withLock {
            if (loadedPackPackage == packPkg && loadedPackResources != null) return
            val resources = runCatching { pm.getResourcesForApplication(packPkg) }.getOrNull()
            if (resources == null) {
                loadedPackPackage = ""
                loadedPackResources = null
                componentToDrawableMap = emptyMap()
                packageFallbackMap = emptyMap()
                return
            }

            val compMap = HashMap<String, String>(512)
            val pkgMap = HashMap<String, String>(512)
            parseAppFilterXml(resources, packPkg, compMap, pkgMap)

            loadedPackPackage = packPkg
            loadedPackResources = resources
            componentToDrawableMap = compMap
            packageFallbackMap = pkgMap
        }
    }

    private fun parseAppFilterXml(
        res: Resources,
        packPkg: String,
        compMap: MutableMap<String, String>,
        pkgMap: MutableMap<String, String>
    ) {
        fun consumeParser(parser: XmlPullParser) {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        val start = component.indexOf('{')
                        val end = component.indexOf('}')
                        if (start != -1 && end > start + 1) {
                            val inside = component.substring(start + 1, end)
                            compMap[inside] = drawable
                            val slash = inside.indexOf('/')
                            if (slash > 0) {
                                val pkg = inside.substring(0, slash)
                                pkgMap.putIfAbsent(pkg, drawable)
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        // Standard location: res/xml/appfilter.xml
        val xmlResId = res.getIdentifier("appfilter", "xml", packPkg)
        if (xmlResId != 0) {
            runCatching {
                res.getXml(xmlResId).use { parser -> consumeParser(parser) }
            }
        }

        // Fallback location used by many Play Store icon packs: assets/appfilter.xml
        if (compMap.isEmpty()) {
            runCatching {
                res.assets.open("appfilter.xml").use { inputStream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(inputStream, "UTF-8")
                    consumeParser(parser)
                }
            }
        }
    }

    private fun loadDrawableFromPack(packageName: String, activityName: String): Drawable? {
        val res = loadedPackResources ?: return null
        val packPkg = loadedPackPackage
        if (packPkg.isBlank()) return null

        val drawableName = componentToDrawableMap["$packageName/$activityName"]
            ?: packageFallbackMap[packageName]
            ?: return null

        val resId = res.getIdentifier(drawableName, "drawable", packPkg)
            .takeIf { it != 0 }
            ?: res.getIdentifier(drawableName, "mipmap", packPkg)
                .takeIf { it != 0 }
            ?: return null

        return runCatching { res.getDrawable(resId, null) }.getOrNull()
    }

    private fun loadSystemDrawable(packageName: String, activityName: String): Drawable? {
        if (activityName.isNotBlank()) {
            val comp = ComponentName(packageName, activityName)
            runCatching { pm.getActivityIcon(comp) }.getOrNull()?.let { return it }
        }
        return runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
    }

    private fun renderMonochromeIcon(
        drawable: Drawable,
        sizePx: Int,
        bgArgb: Int,
        fgArgb: Int
    ): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(bgArgb)

        // Native Android 13+ AdaptiveIconDrawable monochrome layer!
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome?.mutate()
            if (mono != null) {
                val inset = (sizePx * 0.06f).roundToInt()
                mono.colorFilter = PorterDuffColorFilter(fgArgb, PorterDuff.Mode.SRC_IN)
                mono.setBounds(-inset, -inset, sizePx + inset, sizePx + inset)
                mono.draw(canvas)
                return output
            }
        }

        // Graceful Material You monochrome fallback for apps without a monochrome layer
        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            drawable.foreground?.toRasterBitmap(sizePx) ?: drawable.toRasterBitmap(sizePx)
        } else {
            drawable.toRasterBitmap(sizePx)
        }

        val pad = (sizePx * 0.14f).roundToInt()
        val destRect = android.graphics.Rect(pad, pad, sizePx - pad, sizePx - pad)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        paint.colorFilter = ColorMatrixColorFilter(grayMatrix)
        canvas.drawBitmap(source, null, destRect, paint)

        // Apply subtle themed tint over grayscale icon so all icons feel unified
        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(fgArgb, PorterDuff.Mode.SRC_ATOP)
            alpha = 115
        }
        canvas.drawBitmap(source, null, destRect, tintPaint)
        return output
    }

    private fun Drawable.toRasterBitmap(maxPx: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            val src = bitmap
            if (src.width <= maxPx && src.height <= maxPx) {
                return src
            }
            val scale = minOf(maxPx.toFloat() / src.width, maxPx.toFloat() / src.height)
            val w = (src.width * scale).roundToInt().coerceAtLeast(1)
            val h = (src.height * scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(src, w, h, true)
        }
        val rawW = if (intrinsicWidth > 0) intrinsicWidth else maxPx
        val rawH = if (intrinsicHeight > 0) intrinsicHeight else maxPx
        val scale = minOf(1f, minOf(maxPx.toFloat() / rawW, maxPx.toFloat() / rawH))
        val width = (rawW * scale).roundToInt().coerceIn(1, maxPx)
        val height = (rawH * scale).roundToInt().coerceIn(1, maxPx)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bmp
    }
}
