package com.vetro.os.island

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat

class VetroNotificationService : NotificationListenerService() {

    companion object {
        fun isEnabled(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
            }.getOrDefault(false)
        }
    }

    private val ignoredPackages = setOf("com.android.systemui", "android", "com.miui.securitycenter")
    private var sessionManager: MediaSessionManager? = null
    private var activeMediaKey: String? = null
    private var activeController: MediaController? = null
    private var activeNotification: Notification? = null
    private var activePackage: String = ""

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        pickBestController(controllers.orEmpty())
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMedia()
            // Re-evaluate in case another session started playing
            queryActiveSessions()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMedia()
        }

        override fun onSessionDestroyed() {
            clearMediaCallback()
            queryActiveSessions()
        }
    }


    private fun refreshUnreadCounts() {
        runCatching {
            val map = mutableMapOf<String, Int>()
            activeNotifications?.forEach { sbn ->
                if (sbn == null || sbn.packageName == packageName || sbn.packageName in ignoredPackages) return@forEach
                val n = sbn.notification ?: return@forEach
                if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@forEach
                if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0) return@forEach
                map[sbn.packageName] = (map[sbn.packageName] ?: 0) + 1
            }
            IslandBridge.setUnreadCounts(map)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val sm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            sessionManager = sm
            val component = ComponentName(this, VetroNotificationService::class.java)
            sm?.addOnActiveSessionsChangedListener(sessionsListener, component)
            pickBestController(sm?.getActiveSessions(component).orEmpty())
        }
        // Scan already-posted notifications (e.g. if music was playing before VetroOS connected)
        runCatching {
            activeNotifications?.forEach { sbn ->
                if (sbn != null) handleMediaFromNotification(sbn)
            }
            refreshUnreadCounts()
        }
    }

    override fun onListenerDisconnected() {
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        clearMediaCallback()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        if (handleMediaFromNotification(sbn)) {
            return
        }

        if (sbn.packageName in ignoredPackages) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
        val hasProgress = max > 0 && progress in 0..max
        val icon = loadAppIconBitmap(this, sbn.packageName)
        val appName = getAppLabel(this, sbn.packageName)
        val actions = extractActions(n)

        refreshUnreadCounts()
        IslandBridge.postNotification(
            title = title.ifEmpty { appName },
            text = text,
            packageName = sbn.packageName,
            icon = icon,
            progress = if (hasProgress) progress else -1,
            maxProgress = if (hasProgress) max else 100,
            contentIntent = n.contentIntent,
            actions = actions
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val removedTitle = sbn.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        IslandBridge.removeNotification(sbn.packageName, removedTitle)
        refreshUnreadCounts()
        if (sbn.key == activeMediaKey || sbn.packageName == activePackage) {
            queryActiveSessions()
        }
    }

    override fun onDestroy() {
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        clearMediaCallback()
        super.onDestroy()
    }

    private fun handleMediaFromNotification(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification ?: return false
        val extras = n.extras ?: return false
        val token = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        } ?: return false
        attachMediaSession(sbn.key, sbn.packageName, n, token)
        return true
    }

    private fun queryActiveSessions() {
        runCatching {
            val component = ComponentName(this, VetroNotificationService::class.java)
            val list = sessionManager?.getActiveSessions(component).orEmpty()
            pickBestController(list)
        }
    }

    private fun pickBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            if (activeController == null) IslandBridge.setMedia(null)
            return
        }
        // Prefer any session that is actively playing, then buffering, then one with metadata
        val best = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_BUFFERING }
            ?: controllers.firstOrNull { !it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() }
            ?: controllers.firstOrNull()
            ?: return

        val matchedNotification = runCatching {
            activeNotifications?.firstOrNull { it.packageName == best.packageName }?.notification
        }.getOrNull()

        attachController(
            key = "session_${best.packageName}",
            pkg = best.packageName,
            notification = matchedNotification,
            controller = best
        )
    }

    private fun attachMediaSession(key: String, pkg: String, notification: Notification, token: MediaSession.Token) {
        if (activeMediaKey != key || activeController?.sessionToken != token) {
            val controller = runCatching { MediaController(this, token) }.getOrNull() ?: return
            attachController(key, pkg, notification, controller)
        } else {
            activeNotification = notification
            pushCurrentMedia()
        }
    }

    private fun attachController(key: String, pkg: String, notification: Notification?, controller: MediaController) {
        val current = activeController
        val isNewPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        val isCurrentPlaying = current?.playbackState?.state == PlaybackState.STATE_PLAYING
        // Don't let a paused session overwrite an actively playing one
        if (current != null && current.sessionToken != controller.sessionToken && isCurrentPlaying && !isNewPlaying) {
            return
        }
        if (current?.sessionToken != controller.sessionToken) {
            clearMediaCallback()
            activeMediaKey = key
            activePackage = pkg
            activeController = controller.also {
                runCatching { it.registerCallback(mediaCallback) }
            }
        }
        activeNotification = notification ?: activeNotification
        pushCurrentMedia()
    }

    private fun clearMediaCallback() {
        runCatching { activeController?.unregisterCallback(mediaCallback) }
        activeController = null
        activeNotification = null
        activeMediaKey = null
        activePackage = ""
    }

    private fun pushCurrentMedia() {
        val controller = activeController ?: return
        val key = activeMediaKey ?: "session_${controller.packageName}"
        val pkg = activePackage.ifEmpty { controller.packageName }
        val notification = activeNotification
        val metadata = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() }
            ?: getAppLabel(this, pkg)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: notification?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }
            ?: getAppLabel(this, pkg)

        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: runCatching {
                notification?.getLargeIcon()?.loadDrawable(this)?.let { drawableToBitmap(it) }
            }.getOrNull()
            ?: loadAppIconBitmap(this, pkg)

        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val rawPos = state?.position?.coerceAtLeast(0L) ?: 0L
        val lastUpdate = state?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val speed = if (isPlaying) (state?.playbackSpeed?.takeIf { it > 0f } ?: 1f) else 0f

        IslandBridge.setMedia(
            IslandMedia(
                id = key,
                packageName = pkg,
                title = title,
                artist = artist,
                albumArt = art,
                isPlaying = isPlaying,
                durationMs = durationMs,
                positionMs = rawPos,
                lastPositionUpdateMs = lastUpdate,
                playbackSpeed = speed,
                contentIntent = notification?.contentIntent,
                onPlayPause = {
                    val cur = controller.playbackState?.state
                    if (cur == PlaybackState.STATE_PLAYING) controller.transportControls.pause()
                    else controller.transportControls.play()
                },
                onNext = { controller.transportControls.skipToNext() },
                onPrevious = { controller.transportControls.skipToPrevious() },
                onSeekTo = { targetMs -> controller.transportControls.seekTo(targetMs) }
            )
        )
    }

    private fun extractActions(n: Notification): List<IslandAction> {
        val raw = n.actions ?: return emptyList()
        return raw.take(2).mapNotNull { act ->
            val label = act.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) null else IslandAction(label = label, intent = act.actionIntent)
        }
    }

    private fun getAppLabel(context: Context, pkg: String): String {
        return try {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg
        }
    }

    private fun loadAppIconBitmap(context: Context, pkg: String): Bitmap? {
        return try {
            drawableToBitmap(context.packageManager.getApplicationIcon(pkg))
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }
}
