package com.vetro.os.island

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class VetroNotificationService : NotificationListenerService() {

    private val ignoredPackages = setOf("com.android.systemui", "android", "com.miui.securitycenter")
    private var activeMediaKey: String? = null
    private var activeController: MediaController? = null
    private var activeNotification: Notification? = null
    private var activePackage: String = ""

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMedia()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMedia()
        }

        override fun onSessionDestroyed() {
            clearMediaCallback()
            IslandBridge.setMedia(null)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return
        if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        // Real MediaSession detection (from MhIsland engine)
        val token = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
        }
        if (token != null) {
            attachMediaSession(sbn, n, token)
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
        if (sbn.key == activeMediaKey) {
            clearMediaCallback()
            IslandBridge.setMedia(null)
        }
    }

    override fun onDestroy() {
        clearMediaCallback()
        super.onDestroy()
    }

    private fun attachMediaSession(sbn: StatusBarNotification, notification: Notification, token: MediaSession.Token) {
        if (activeMediaKey != sbn.key || activeController?.sessionToken != token) {
            clearMediaCallback()
            activeMediaKey = sbn.key
            activePackage = sbn.packageName
            activeController = MediaController(this, token).also {
                it.registerCallback(mediaCallback)
            }
        }
        activeNotification = notification
        pushCurrentMedia()
    }

    private fun clearMediaCallback() {
        try {
            activeController?.unregisterCallback(mediaCallback)
        } catch (_: Exception) {
        }
        activeController = null
        activeNotification = null
        activeMediaKey = null
        activePackage = ""
    }

    private fun pushCurrentMedia() {
        val controller = activeController ?: return
        val key = activeMediaKey ?: return
        val notification = activeNotification ?: return
        val metadata = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: "Playing"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: getAppLabel(this, activePackage)
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: loadAppIconBitmap(this, activePackage)
        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = state?.position?.coerceAtLeast(0L) ?: 0L

        IslandBridge.setMedia(
            IslandMedia(
                id = key,
                packageName = activePackage,
                title = title,
                artist = artist,
                albumArt = art,
                isPlaying = isPlaying,
                durationMs = durationMs,
                positionMs = positionMs,
                contentIntent = notification.contentIntent,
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
