package com.example.data

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.ActiveMediaState
import com.example.model.ActiveNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Kira OS Launcher 6.0 Reactive System Bridge:
 * - Real unread notification counts + interactive notification items (tap to open PendingIntent, swipe/tap to dismiss)
 * - Real active MediaSession metadata, duration/position scrubber & seekTo() transport control
 */
object LiveSystemBridge {

    private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

    private val _latestPreviews = MutableStateFlow<Map<String, String>>(emptyMap())
    val latestPreviews: StateFlow<Map<String, String>> = _latestPreviews.asStateFlow()

    private val _notificationsByPackage = MutableStateFlow<Map<String, List<ActiveNotificationItem>>>(emptyMap())
    val notificationsByPackage: StateFlow<Map<String, List<ActiveNotificationItem>>> = _notificationsByPackage.asStateFlow()

    private val _activeMedia = MutableStateFlow<ActiveMediaState?>(null)
    val activeMedia: StateFlow<ActiveMediaState?> = _activeMedia.asStateFlow()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    @Volatile
    private var activeMediaController: MediaController? = null

    @Volatile
    private var serviceRef: WeakReference<KiraNotificationListenerService>? = null

    private val pendingIntentsByKey = ConcurrentHashMap<String, PendingIntent>()

    fun isNotificationAccessEnabled(context: Context): Boolean {
        return runCatching {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            enabled.contains(context.packageName)
        }.getOrDefault(false)
    }

    fun openNotificationAccessSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    internal fun attachService(service: KiraNotificationListenerService?) {
        serviceRef = service?.let { WeakReference(it) }
    }

    internal fun setConnected(connected: Boolean) {
        _listenerConnected.value = connected
        if (!connected) {
            _badgeCounts.value = emptyMap()
            _latestPreviews.value = emptyMap()
            _notificationsByPackage.value = emptyMap()
            pendingIntentsByKey.clear()
            _activeMedia.value = null
            activeMediaController = null
        }
    }

    internal fun updateNotifications(
        counts: Map<String, Int>,
        previews: Map<String, String>,
        itemsByPackage: Map<String, List<ActiveNotificationItem>>,
        intentsByKey: Map<String, PendingIntent>
    ) {
        pendingIntentsByKey.clear()
        pendingIntentsByKey.putAll(intentsByKey)
        _badgeCounts.value = counts
        _latestPreviews.value = previews
        _notificationsByPackage.value = itemsByPackage
    }

    internal fun updateMediaSession(controller: MediaController?, state: ActiveMediaState?) {
        activeMediaController = controller
        _activeMedia.value = state
    }

    fun openNotification(key: String): Boolean {
        val pi = pendingIntentsByKey[key] ?: return false
        return runCatching {
            pi.send()
            true
        }.getOrDefault(false)
    }

    fun dismissNotification(key: String): Boolean {
        val svc = serviceRef?.get() ?: return false
        return runCatching {
            svc.cancelNotification(key)
            true
        }.getOrDefault(false)
    }

    fun toggleMediaPlayPause() {
        val controller = activeMediaController ?: return
        runCatching {
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) controller.transportControls.pause()
            else controller.transportControls.play()
        }
    }

    fun skipMediaNext() {
        runCatching { activeMediaController?.transportControls?.skipToNext() }
    }

    fun skipMediaPrevious() {
        runCatching { activeMediaController?.transportControls?.skipToPrevious() }
    }

    fun seekMediaTo(positionMs: Long) {
        val controller = activeMediaController ?: return
        val safePos = positionMs.coerceAtLeast(0L)
        runCatching {
            controller.transportControls.seekTo(safePos)
            _activeMedia.value = _activeMedia.value?.copy(
                positionMs = safePos,
                lastUpdateElapsedMs = SystemClock.elapsedRealtime()
            )
        }
    }
}

/**
 * Play-Policy-compliant opt-in Android NotificationListenerService.
 * Only becomes active if the user explicitly enables Notification Access in Android Settings.
 */
class KiraNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var trackedController: MediaController? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitCurrentMedia(trackedController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrentMedia(trackedController)
        }

        override fun onSessionDestroyed() {
            refreshMediaControllers()
        }
    }

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestController(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveSystemBridge.attachService(this)
        LiveSystemBridge.setConnected(true)
        refreshNotifications()
        setupMediaObserver()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        teardownMediaObserver()
        LiveSystemBridge.attachService(null)
        LiveSystemBridge.setConnected(false)
    }

    override fun onDestroy() {
        teardownMediaObserver()
        LiveSystemBridge.attachService(null)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        runCatching {
            val active = activeNotifications ?: emptyArray()
            val counts = HashMap<String, Int>()
            val previews = HashMap<String, String>()
            val itemsMap = HashMap<String, MutableList<ActiveNotificationItem>>()
            val intentsMap = HashMap<String, PendingIntent>()

            val sorted = active.sortedByDescending { it.postTime }
            for (sbn in sorted) {
                val pkg = sbn.packageName ?: continue
                if (pkg == packageName) continue
                val n = sbn.notification ?: continue
                val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0
                val isGroupSummary = (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                if (isOngoing || isGroupSummary) continue

                counts[pkg] = (counts[pkg] ?: 0) + 1
                val extras = n.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                val snippet = when {
                    title.isNotEmpty() && text.isNotEmpty() -> "$title: $text"
                    text.isNotEmpty() -> text
                    title.isNotEmpty() -> title
                    else -> ""
                }
                if (snippet.isNotEmpty() && !previews.containsKey(pkg)) {
                    previews[pkg] = snippet.take(90)
                }

                val list = itemsMap.getOrPut(pkg) { mutableListOf() }
                if (list.size < 4 && (title.isNotEmpty() || text.isNotEmpty())) {
                    val key = sbn.key ?: "${pkg}_${sbn.id}_${sbn.postTime}"
                    list.add(
                        ActiveNotificationItem(
                            key = key,
                            packageName = pkg,
                            title = title.ifEmpty { "Thông báo mới" },
                            text = text.ifEmpty { title },
                            timestampMs = sbn.postTime,
                            isClearable = sbn.isClearable
                        )
                    )
                    n.contentIntent?.let { intentsMap[key] = it }
                }
            }
            LiveSystemBridge.updateNotifications(counts, previews, itemsMap, intentsMap)
        }
    }

    private fun setupMediaObserver() {
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            mediaSessionManager = mgr
            val cn = ComponentName(this, KiraNotificationListenerService::class.java)
            mgr.addOnActiveSessionsChangedListener(activeSessionsListener, cn)
            val existing = mgr.getActiveSessions(cn)
            bindBestController(existing)
        }
    }

    private fun refreshMediaControllers() {
        runCatching {
            val mgr = mediaSessionManager ?: return
            val cn = ComponentName(this, KiraNotificationListenerService::class.java)
            bindBestController(mgr.getActiveSessions(cn))
        }
    }

    private fun teardownMediaObserver() {
        runCatching { trackedController?.unregisterCallback(mediaCallback) }
        trackedController = null
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener) }
        mediaSessionManager = null
    }

    private fun bindBestController(controllers: List<MediaController>) {
        runCatching { trackedController?.unregisterCallback(mediaCallback) }
        val chosen = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        }

        trackedController = chosen
        if (chosen != null) {
            runCatching { chosen.registerCallback(mediaCallback) }
            emitCurrentMedia(chosen)
        } else {
            LiveSystemBridge.updateMediaSession(null, null)
        }
    }

    private fun emitCurrentMedia(controller: MediaController?) {
        if (controller == null) {
            LiveSystemBridge.updateMediaSession(null, null)
            return
        }
        val playback = controller.playbackState
        val stateCode = playback?.state ?: PlaybackState.STATE_NONE
        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            LiveSystemBridge.updateMediaSession(null, null)
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty()
        if (title.isEmpty()) {
            LiveSystemBridge.updateMediaSession(null, null)
            return
        }
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val posMs = playback?.position?.coerceAtLeast(0L) ?: 0L
        val speed = playback?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val updatedAt = playback?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()

        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val safeArt = rawArt?.let { toSafeSquareThumb(it, 96) }

        LiveSystemBridge.updateMediaSession(
            controller = controller,
            state = ActiveMediaState(
                title = title,
                artist = artist.ifEmpty { controller.packageName.substringAfterLast('.') },
                packageName = controller.packageName,
                isPlaying = stateCode == PlaybackState.STATE_PLAYING,
                albumArt = safeArt,
                durationMs = durationMs,
                positionMs = posMs,
                playbackSpeed = speed,
                lastUpdateElapsedMs = updatedAt
            )
        )
    }

    private fun toSafeSquareThumb(src: Bitmap, sizePx: Int): ImageBitmap? {
        return runCatching {
            if (src.isRecycled) return null
            val software = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
                src.copy(Bitmap.Config.ARGB_8888, false)
            } else src
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(software, null, android.graphics.Rect(0, 0, sizePx, sizePx), paint)
            if (software !== src) software.recycle()
            out.asImageBitmap()
        }.getOrNull()
    }
}
