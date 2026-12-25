package com.vetro.os.island

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.controlcenter.dispatchRealMediaKey
import com.vetro.os.design.AppleIos27GlassTokens
import com.vetro.os.design.VetroPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class IslandAction(
    val label: String,
    val intent: PendingIntent?
)

data class IslandNotification(
    val id: Long,
    val title: String,
    val text: String,
    val packageName: String,
    val timeLabel: String,
    val icon: Bitmap? = null,
    val progress: Int = -1,
    val maxProgress: Int = 100,
    val contentIntent: PendingIntent? = null,
    val actions: List<IslandAction> = emptyList()
)

data class IslandMedia(
    val id: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val albumArt: Bitmap? = null,
    val isPlaying: Boolean = true,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val lastPositionUpdateMs: Long = SystemClock.elapsedRealtime(),
    val playbackSpeed: Float = 1f,
    val contentIntent: PendingIntent? = null,
    val onPlayPause: (() -> Unit)? = null,
    val onNext: (() -> Unit)? = null,
    val onPrevious: (() -> Unit)? = null,
    val onSeekTo: ((Long) -> Unit)? = null
)

object IslandBridge {
    private val _latestNotification = MutableStateFlow<IslandNotification?>(null)
    val latestNotification: StateFlow<IslandNotification?> = _latestNotification

    private val _activeMedia = MutableStateFlow<IslandMedia?>(null)
    val activeMedia: StateFlow<IslandMedia?> = _activeMedia

    private val _inbox = MutableStateFlow<List<IslandNotification>>(emptyList())
    val inbox: StateFlow<List<IslandNotification>> = _inbox

    private val _unreadCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val unreadCounts: StateFlow<Map<String, Int>> = _unreadCounts

    fun setUnreadCounts(counts: Map<String, Int>) {
        _unreadCounts.value = counts
    }

    fun setMedia(media: IslandMedia?) {
        _activeMedia.value = media
    }

    fun postNotification(
        title: String,
        text: String,
        packageName: String,
        icon: Bitmap? = null,
        progress: Int = -1,
        maxProgress: Int = 100,
        contentIntent: PendingIntent? = null,
        actions: List<IslandAction> = emptyList()
    ) {
        val item = IslandNotification(
            id = System.currentTimeMillis(),
            title = title,
            text = text,
            packageName = packageName,
            timeLabel = "now",
            icon = icon,
            progress = progress,
            maxProgress = maxProgress,
            contentIntent = contentIntent,
            actions = actions
        )
        _latestNotification.value = item
        _inbox.value = (listOf(item) + _inbox.value).take(20)
    }

    fun clearBanner() {
        _latestNotification.value = null
    }

    fun removeNotification(packageName: String, title: String? = null) {
        _inbox.value = _inbox.value.filterNot { it.packageName == packageName && (title == null || it.title == title) }
        if (_latestNotification.value?.packageName == packageName && (title == null || _latestNotification.value?.title == title)) {
            _latestNotification.value = null
        }
    }

    fun removeFromInbox(id: Long) {
        _inbox.value = _inbox.value.filterNot { it.id == id }
    }

    fun clearAll() {
        _inbox.value = emptyList()
        _latestNotification.value = null
    }
}

enum class IslandMode { IDLE, MEDIA, TIMER, NOTIFICATION, CHARGING }

@Composable
fun DynamicIsland(
    mode: IslandMode,
    expanded: Boolean,
    isPlaying: Boolean,
    trackTitle: String,
    artist: String,
    timerSecondsLeft: Int,
    batteryPercent: Int,
    notification: IslandNotification?,
    activeMedia: IslandMedia? = null,
    xOffsetDp: Float = 0f,
    yOffsetDp: Float = 0f,
    onToggleExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onDismissNotification: () -> Unit,
    onQuickAction: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val listenerEnabled = remember(expanded, activeMedia) { VetroNotificationService.isEnabled(context) }

    // Exact preview easing curve: cubic-bezier(0.22, 1.25, 0.36, 1) — 340ms elastic pop-expand
    val islandMorphEasing = remember { CubicBezierEasing(0.22f, 1.25f, 0.36f, 1f) }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    // Calibrated for Poco M7 Pro 5G (6.67" 1080x2400, ~392dp wide, 20:9, center punch-hole)
    val compactWidth = if (mode == IslandMode.IDLE) 132.dp else 214.dp
    val expandedWidth = (screenWidthDp - 24.dp).coerceIn(320.dp, 384.dp)
    val animatedWidth by animateDpAsState(
        targetValue = if (expanded) expandedWidth else compactWidth,
        animationSpec = tween(durationMillis = 190, easing = islandMorphEasing),
        label = "islandW"
    )
    val animatedCorner by animateDpAsState(
        targetValue = if (expanded) 32.dp else 24.dp,
        animationSpec = tween(durationMillis = 210, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "islandCorner"
    )
    val shape = RoundedCornerShape(animatedCorner)
    val effectiveArt = activeMedia?.albumArt ?: notification?.icon
    val effectivePlaying = activeMedia?.isPlaying ?: isPlaying
    val effectiveTitle = activeMedia?.title ?: trackTitle
    val effectiveArtist = activeMedia?.artist ?: artist
    val xPx = with(density) { xOffsetDp.dp.roundToPx() }
    val yPx = with(density) { yOffsetDp.dp.roundToPx() }

    // Live position ticker while music is playing
    var livePosMs by remember(activeMedia?.id, activeMedia?.positionMs, activeMedia?.isPlaying) {
        mutableLongStateOf(activeMedia?.positionMs ?: 0L)
    }
    LaunchedEffect(activeMedia?.id, activeMedia?.positionMs, activeMedia?.lastPositionUpdateMs, activeMedia?.isPlaying) {
        val m = activeMedia ?: return@LaunchedEffect
        while (true) {
            val elapsed = if (m.isPlaying) ((SystemClock.elapsedRealtime() - m.lastPositionUpdateMs) * m.playbackSpeed).toLong() else 0L
            livePosMs = (m.positionMs + elapsed).coerceAtLeast(0L).let {
                if (m.durationMs > 0L) it.coerceAtMost(m.durationMs) else it
            }
            if (!m.isPlaying) break
            delay(1000L)
        }
    }

    Box(
        modifier = modifier
            .offset { IntOffset(xPx, yPx) }
            .width(animatedWidth)
            .animateContentSize(animationSpec = tween(durationMillis = 190, easing = islandMorphEasing))
            .heightIn(min = 36.dp)
            .shadow(
                elevation = if (expanded) 18.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(shape)
            .background(Color(0xFF000000))
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (expanded) 0.28f else 0.22f),
                        AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.16f)
                    )
                ),
                shape = shape
            )
            .clickable { onToggleExpand() }
            .padding(
                horizontal = if (expanded) 18.dp else 12.dp,
                vertical = if (expanded) 16.dp else 7.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Pair(mode, expanded),
            transitionSpec = {
                (fadeIn(tween(150, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) + scaleIn(initialScale = 0.94f, animationSpec = tween(220, easing = islandMorphEasing))) togetherWith fadeOut(tween(80))
            },
            label = "islandMorph"
        ) { (activeMode, isExp) ->
            if (!isExp) {
                when (activeMode) {
                    IslandMode.IDLE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF141822)), contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(Color(0xFF2B4168)))
                        }
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF10131A)))
                    }
                    IslandMode.MEDIA -> Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (effectiveArt != null) {
                            Image(
                                bitmap = effectiveArt.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                            )
                        } else {
                            Box(modifier = Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF222226)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MusicNote, null, tint = VetroPalette.IosPink, modifier = Modifier.size(13.dp))
                            }
                        }
                        MiniWaveform(active = effectivePlaying)
                    }
                    IslandMode.TIMER -> Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Rounded.Timer, null, tint = VetroPalette.IosOrange, modifier = Modifier.size(15.dp))
                        Text(formatTimer(timerSecondsLeft), color = VetroPalette.IosOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IslandMode.CHARGING -> Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = VetroPalette.IosGreen, modifier = Modifier.size(15.dp))
                        Text("$batteryPercent%", color = VetroPalette.IosGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IslandMode.NOTIFICATION -> Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        if (notification?.icon != null) {
                            Image(
                                bitmap = notification.icon.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(18.dp).clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Rounded.Notifications, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(14.dp))
                        }
                        Text(notification?.title ?: "Alert", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header row: Artwork + Title/Artist + Waveform
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).clickable {
                                val pi = if (activeMode == IslandMode.MEDIA) activeMedia?.contentIntent else notification?.contentIntent
                                runCatching { pi?.send() }
                            }
                        ) {
                            if (effectiveArt != null && (activeMode == IslandMode.MEDIA || activeMode == IslandMode.NOTIFICATION)) {
                                Image(
                                    bitmap = effectiveArt.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when (activeMode) {
                                                IslandMode.TIMER -> VetroPalette.IosOrange
                                                IslandMode.CHARGING -> VetroPalette.IosGreen
                                                IslandMode.NOTIFICATION -> VetroPalette.IosBlue
                                                else -> Color(0xFF1E1F24)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (activeMode) {
                                            IslandMode.TIMER -> Icons.Rounded.Timer
                                            IslandMode.CHARGING -> Icons.Rounded.BatteryChargingFull
                                            IslandMode.NOTIFICATION -> Icons.Rounded.Notifications
                                            else -> Icons.Rounded.GraphicEq
                                        },
                                        contentDescription = null,
                                        tint = if (activeMode == IslandMode.MEDIA || activeMode == IslandMode.IDLE) VetroPalette.IosPink else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "Timer Running"
                                        IslandMode.CHARGING -> "Charging"
                                        IslandMode.NOTIFICATION -> notification?.title ?: "Notification"
                                        IslandMode.IDLE -> if (!listenerEnabled) "Enable Island Access" else "Dynamic Island"
                                        else -> effectiveTitle
                                    },
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "${formatTimer(timerSecondsLeft)} remaining"
                                        IslandMode.CHARGING -> "$batteryPercent%"
                                        IslandMode.NOTIFICATION -> notification?.text ?: "Tap Clear to dismiss"
                                        IslandMode.IDLE -> if (!listenerEnabled) "Tap below to allow live songs & alerts" else "No active media right now"
                                        else -> effectiveArtist
                                    },
                                    color = Color(0x99EBEBF5),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (activeMode == IslandMode.MEDIA) {
                            Spacer(modifier = Modifier.width(10.dp))
                            MiniWaveform(active = effectivePlaying)
                        }
                    }

                    // Download/transfer progress bar for notifications
                    if (activeMode == IslandMode.NOTIFICATION && notification != null && notification.progress >= 0 && notification.maxProgress > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (notification.progress.toFloat() / notification.maxProgress).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                            color = VetroPalette.IosBlue,
                            trackColor = Color(0x33FFFFFF)
                        )
                    }

                    // Real seek bar + mm:ss labels for active MediaSession
                    if (activeMode == IslandMode.MEDIA && activeMedia != null && activeMedia.durationMs > 0L) {
                        val frac = (livePosMs.toFloat() / activeMedia.durationMs).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(formatMs(livePosMs), color = Color(0x88EBEBF5), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                            Slider(
                                value = frac,
                                onValueChange = { f ->
                                    val target = (f * activeMedia.durationMs).toLong()
                                    livePosMs = target
                                    activeMedia.onSeekTo?.invoke(target)
                                },
                                modifier = Modifier.weight(1f).height(18.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color(0x33FFFFFF)
                                )
                            )
                            Text(formatMs(activeMedia.durationMs), color = Color(0x88EBEBF5), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when {
                        activeMode == IslandMode.NOTIFICATION -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                                notification?.actions?.forEach { action ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0x28FFFFFF))
                                            .clickable { runCatching { action.intent?.send() } }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(action.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x33FFFFFF))
                                        .clickable { onDismissNotification() }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Clear", color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }

                        activeMode == IslandMode.IDLE && !listenerEnabled -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(VetroPalette.IosBlue)
                                    .clickable {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Enable Notification Access", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        activeMode == IslandMode.IDLE && onQuickAction != null -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Control" to "control", "Settings" to "settings", "Lock" to "lock").forEach { (label, key) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0x24FFFFFF))
                                            .clickable { onQuickAction(key) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        activeMode == IslandMode.CHARGING -> {
                            LinearProgressIndicator(
                                progress = { (batteryPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                color = VetroPalette.IosGreen,
                                trackColor = Color(0x33FFFFFF)
                            )
                        }

                        activeMode == IslandMode.TIMER -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)).background(VetroPalette.IosOrange.copy(alpha = 0.24f)).padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Timer Active • ${formatTimer(timerSecondsLeft)}", color = VetroPalette.IosOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(onClick = {
                                    if (activeMedia?.onPrevious != null) activeMedia.onPrevious.invoke()
                                    else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                }) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                                IconButton(onClick = {
                                    if (activeMedia?.onPlayPause != null) activeMedia.onPlayPause.invoke()
                                    else {
                                        dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                        onTogglePlay()
                                    }
                                }) { Icon(if (effectivePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
                                IconButton(onClick = {
                                    if (activeMedia?.onNext != null) activeMedia.onNext.invoke()
                                    else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWaveform(active: Boolean) {
    if (!active) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(4) {
                Box(modifier = Modifier.width(2.5.dp).height(4.dp).clip(RoundedCornerShape(999.dp)).background(VetroPalette.IosPink.copy(alpha = 0.65f)))
            }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "wave")
    val bar1 by transition.animateFloat(0.28f, 0.95f, infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.95f, 0.30f, infiniteRepeatable(tween(270, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.35f, 1.00f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    val bar4 by transition.animateFloat(0.80f, 0.25f, infiniteRepeatable(tween(310, easing = LinearEasing), RepeatMode.Reverse), label = "b4")

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(bar1, bar2, bar3, bar4).forEach { fraction ->
            Box(modifier = Modifier.width(2.5.dp).height((14 * fraction).dp).clip(RoundedCornerShape(999.dp)).background(VetroPalette.IosPink))
        }
    }
}

fun formatTimer(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
