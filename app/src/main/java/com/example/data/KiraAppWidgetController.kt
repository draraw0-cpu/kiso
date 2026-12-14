package com.example.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Immutable
data class AvailableSystemWidget(
    val provider: ComponentName,
    val widgetLabel: String,
    val appLabel: String,
    val packageName: String,
    val minHeightDp: Int,
    val icon: ImageBitmap?,
    val providerInfo: AppWidgetProviderInfo
)

/**
 * Real Android AppWidgetHost controller allowing users to pin native widgets from any installed app
 * (Spotify, Google Calendar, Weather, Clock, Notes, etc.) onto Kira Launcher.
 */
class KiraAppWidgetController(context: Context) {

    private val appContext = context.applicationContext
    private val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val appWidgetHost: AppWidgetHost = AppWidgetHost(appContext, HOST_ID)

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(widgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
    }

    fun tryBindWidget(widgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(widgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun getProviderInfo(widgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull()
    }

    fun createHostView(activityContext: Context, widgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(widgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(activityContext, widgetId, info)?.apply {
                setAppWidget(widgetId, info)
            }
        }.getOrNull()
    }

    fun updateWidgetSizeOptions(widgetId: Int, widthDp: Int, heightDp: Int) {
        val options = android.os.Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp.coerceAtLeast(120))
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp.coerceAtLeast(120))
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp.coerceAtLeast(72))
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp.coerceAtLeast(72))
        }
        runCatching { appWidgetManager.updateAppWidgetOptions(widgetId, options) }
    }

    suspend fun loadAvailableWidgets(): List<AvailableSystemWidget> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        providers.mapNotNull { info ->
            val provider = info.provider ?: return@mapNotNull null
            val pkg = provider.packageName
            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrNull()?.trim().orEmpty()
            val appLabel = runCatching {
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai).toString().trim()
            }.getOrDefault(pkg)
            val icon = runCatching {
                val drawable = info.loadIcon(appContext, 160) ?: pm.getApplicationIcon(pkg)
                drawable.toThumbBitmap(72)
            }.getOrNull()
            val minHeightDp = (info.minHeight / appContext.resources.displayMetrics.density)
                .roundToInt()
                .coerceIn(72, 260)

            AvailableSystemWidget(
                provider = provider,
                widgetLabel = widgetLabel.ifEmpty { appLabel },
                appLabel = appLabel,
                packageName = pkg,
                minHeightDp = minHeightDp,
                icon = icon,
                providerInfo = info
            )
        }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.widgetLabel.lowercase() }))
    }

    private fun Drawable.toThumbBitmap(maxPx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            val src = bitmap
            if (src.width <= maxPx && src.height <= maxPx) return src.asImageBitmap()
            val scale = minOf(maxPx.toFloat() / src.width, maxPx.toFloat() / src.height)
            return Bitmap.createScaledBitmap(
                src,
                (src.width * scale).roundToInt().coerceAtLeast(1),
                (src.height * scale).roundToInt().coerceAtLeast(1),
                true
            ).asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(maxPx, maxPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, maxPx, maxPx)
        draw(canvas)
        return bmp.asImageBitmap()
    }

    companion object {
        private const val HOST_ID = 1042
    }
}
