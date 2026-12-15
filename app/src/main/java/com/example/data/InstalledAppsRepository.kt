package com.example.data

import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.model.AppCategory
import com.example.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Crash-proof repository for discovering and launching Android apps using standard LAUNCHER queries.
 * Isolates every package read with runCatching so a single corrupted APK never crashes the launcher.
 */
class InstalledAppsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val seen = HashSet<String>(resolved.size)
        val result = ArrayList<InstalledAppInfo>(resolved.size)

        for (ri in resolved) {
            runCatching {
                val ai = ri.activityInfo ?: return@runCatching
                val pkg = ai.packageName ?: return@runCatching
                if (pkg == appContext.packageName || !seen.add(pkg)) return@runCatching

                val label = runCatching { ri.loadLabel(pm).toString().trim() }
                    .getOrDefault("")
                    .ifEmpty { pkg.substringAfterLast('.') }

                val appInfo = ai.applicationInfo
                val category = classifyApp(pkg, label, appInfo)
                val isGame = category == AppCategory.GAMES

                result.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        activityName = ai.name.orEmpty(),
                        label = label,
                        category = category,
                        isDetectedGame = isGame,
                        icon = null
                    )
                )
            }
        }

        result.sortedBy { it.label.lowercase() }
    }

    fun observeInstalledApps(): Flow<List<InstalledAppInfo>> = callbackFlow {
        val initial = loadInstalledApps()
        trySend(initial)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                launch {
                    trySend(loadInstalledApps())
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(receiver, filter)
            }
        }

        awaitClose {
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    fun launchApp(
        packageName: String,
        activityName: String = "",
        sourceView: android.view.View? = null,
        sourceRect: android.graphics.Rect? = null
    ): Boolean {
        return runCatching {
            val launchIntent = if (activityName.isNotBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            } else {
                pm.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            } ?: pm.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            } ?: return false

            val options = runCatching {
                if (sourceView != null && sourceRect != null && sourceRect.width() > 0 && sourceRect.height() > 0) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        ActivityOptions.makeClipRevealAnimation(
                            sourceView,
                            sourceRect.left,
                            sourceRect.top,
                            sourceRect.width(),
                            sourceRect.height()
                        ).toBundle()
                    } else {
                        ActivityOptions.makeScaleUpAnimation(
                            sourceView,
                            sourceRect.left,
                            sourceRect.top,
                            sourceRect.width(),
                            sourceRect.height()
                        ).toBundle()
                    }
                } else {
                    null
                }
            }.getOrNull()

            if (options != null) {
                appContext.startActivity(launchIntent, options)
            } else {
                appContext.startActivity(launchIntent)
            }
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    fun openDefaultLauncherSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    fun openSystemWallpaperPicker() {
        runCatching {
            val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(Intent.createChooser(intent, "Chọn hình nền hệ thống").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun openWebSearch(query: String) {
        runCatching {
            val encoded = Uri.encode(query)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    private fun classifyApp(pkg: String, label: String, info: ApplicationInfo?): AppCategory {
        val lowerPkg = pkg.lowercase()
        val lowerLabel = label.lowercase()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info != null) {
            when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.ENTERTAINMENT
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            }
        }
        @Suppress("DEPRECATION")
        if (info != null && (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return AppCategory.GAMES
        }

        val gameHints = listOf(
            "game", "garena", "mihoyo", "hoyoverse", "genshin", "honkai", "pubg", "mobile.legends",
            "supercell", "riot", "roblox", "minecraft", "ea.gp", "gameloft", "konami", "bandai",
            "netease", "tencent.ig", "krafton", "activision", "zynga", "vng", "lienquan", "freefire",
            "arena", "chess", "brawl", "clash", "subway", "candy"
        )
        if (gameHints.any { lowerPkg.contains(it) || lowerLabel.contains(it) }) {
            return AppCategory.GAMES
        }

        val socialHints = listOf(
            "zalo", "facebook", "messenger", "whatsapp", "telegram", "instagram", "threads",
            "discord", "twitter", "x.android", "snapchat", "viber", "line", "wechat", "dialer",
            "contacts", "messaging", "mms", "sms", "phone"
        )
        if (socialHints.any { lowerPkg.contains(it) }) return AppCategory.SOCIAL

        val mediaHints = listOf(
            "youtube", "tiktok", "spotify", "netflix", "music", "video", "camera", "gallery",
            "photos", "twitch", "soundcloud", "zing", "nhaccuatui", "manga", "anime", "crunchyroll"
        )
        if (mediaHints.any { lowerPkg.contains(it) }) return AppCategory.ENTERTAINMENT

        val prodHints = listOf(
            "gmail", "mail", "calendar", "docs", "sheets", "drive", "notion", "keep", "notes",
            "office", "word", "excel", "slack", "teams", "zoom", "meet", "chrome", "browser",
            "firefox", "edge", "brave", "translate"
        )
        if (prodHints.any { lowerPkg.contains(it) }) return AppCategory.PRODUCTIVITY

        if (info != null && (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) {
            return AppCategory.SYSTEM
        }

        return AppCategory.UTILITIES
    }
}
