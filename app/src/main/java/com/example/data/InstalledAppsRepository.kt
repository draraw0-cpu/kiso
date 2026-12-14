package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppCategory
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

class InstalledAppsRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val knownGameKeywords = listOf(
        "genshin", "honkai", "mihoyo", "hoyoverse", "garena", "mobile.legends",
        "pubg", "freefire", "roblox", "minecraft", "riotgames", "supercell",
        "arknights", "bluearchive", "kurogame", "wuthering", "zenless",
        "brawlstars", "clash", "unity", "epicgames", "ea.gp", "gameloft",
        "activision", "callofduty", "valorant", "wildrift", "arenaofvalor",
        "lienquan", "zingplay", "vnggames", "nexon", "netmarble", "bandainamco",
        "konami", "squareenix", "capcom", "sega", "nintendo", "zynga", "kiloo",
        "subwaysurf", "candycrush", "amongus", "stumble", "chess", "game"
    )

    fun observeInstalledApps(): Flow<List<InstalledAppInfo>> = callbackFlow {
        suspend fun emitLoaded() {
            val apps = loadInstalledApps()
            trySend(apps)
        }

        launch(Dispatchers.IO) { emitLoaded() }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val removedPkg = intent?.data?.schemeSpecificPart
                if (intent?.action == Intent.ACTION_PACKAGE_REMOVED && removedPkg != null) {
                    iconCache.remove(removedPkg)
                }
                launch(Dispatchers.IO) { emitLoaded() }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(receiver, filter)
        }

        awaitClose {
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val myPkg = appContext.packageName
        val seen = HashSet<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == myPkg || !seen.add(pkg)) return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            val appInfo = info.activityInfo.applicationInfo
            val isGame = detectIsGame(pkg, label, appInfo)
            val category = if (isGame) AppCategory.GAMES else classifyApp(pkg, label, appInfo)
            val icon = iconCache[pkg] ?: run {
                val bmp = runCatching { info.loadIcon(pm).toDownscaledImageBitmap(96) }.getOrNull()
                if (bmp != null) iconCache[pkg] = bmp
                bmp
            }
            InstalledAppInfo(
                packageName = pkg,
                label = label,
                category = category,
                isDetectedGame = isGame,
                icon = icon
            )
        }.sortedBy { it.label.lowercase() }
    }

    private fun detectIsGame(pkg: String, label: String, appInfo: ApplicationInfo?): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            if (appInfo.category == ApplicationInfo.CATEGORY_GAME) return true
        }
        @Suppress("DEPRECATION")
        if (appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return true
        }
        val lower = "$pkg $label".lowercase()
        if (lower.contains("play games") || lower.contains("play.games") || lower.contains("gamecenter")) {
            return false
        }
        return knownGameKeywords.any { lower.contains(it) }
    }

    private fun classifyApp(pkg: String, label: String, appInfo: ApplicationInfo?): AppCategory {
        val lower = "$pkg $label".lowercase()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.UTILITIES
            }
        }
        return when {
            listOf("dialer", "phone", "messaging", "mms", "contacts", "chat", "messenger", "zalo", "telegram", "discord", "facebook", "instagram", "threads", "whatsapp", "line").any { lower.contains(it) } -> AppCategory.SOCIAL
            listOf("youtube", "music", "spotify", "netflix", "anime", "manga", "tiktok", "gallery", "photos", "camera", "video", "media").any { lower.contains(it) } -> AppCategory.ENTERTAINMENT
            listOf("docs", "drive", "mail", "gmail", "calendar", "notes", "keep", "office", "notion", "chrome", "browser", "web").any { lower.contains(it) } -> AppCategory.PRODUCTIVITY
            listOf("settings", "system", "android.vending", "play store", "files", "documentsui").any { lower.contains(it) } -> AppCategory.SYSTEM
            else -> AppCategory.UTILITIES
        }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun openHomeLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun openClockApp() {
        val alarmIntent = Intent("android.intent.action.SHOW_ALARMS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(alarmIntent); true }.getOrDefault(false)) return
        val fallback = Intent(Settings.ACTION_DATE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(fallback) }
    }

    fun openWebSearch(query: String) {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun openWifiSettings() {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        val ok = runCatching {
            appContext.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching {
                appContext.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openBluetoothSettings() {
        runCatching {
            appContext.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openDisplaySettings() {
        runCatching {
            appContext.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openDndSettings() {
        val ok = runCatching {
            appContext.startActivity(Intent("android.settings.ZEN_MODE_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching {
                appContext.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openCameraApp() {
        runCatching {
            appContext.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun toggleFlashlight(enable: Boolean): Boolean {
        val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        return runCatching {
            val backFlashId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cameraManager.setTorchMode(backFlashId, enable)
            true
        }.getOrDefault(false)
    }

    fun getMediaVolumeFraction(): Float {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setMediaVolumeFraction(fraction: Float) {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun sendMediaKey(keyCode: Int) {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    fun triggerMemoryTrim() {
        runCatching {
            System.gc()
        }
    }

    private fun Drawable.toDownscaledImageBitmap(maxPx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            val src = bitmap
            if (src.width <= maxPx && src.height <= maxPx) {
                return src.asImageBitmap()
            }
            val scale = minOf(maxPx.toFloat() / src.width, maxPx.toFloat() / src.height)
            val w = (src.width * scale).roundToInt().coerceAtLeast(1)
            val h = (src.height * scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(src, w, h, true).asImageBitmap()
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
        return bmp.asImageBitmap()
    }
}
