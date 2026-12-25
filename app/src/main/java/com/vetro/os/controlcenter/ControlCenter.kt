package com.vetro.os.controlcenter

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlisseSlider
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.island.IslandMedia
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

fun applyWindowBrightness(activity: Activity?, level: Float) {
    val win = activity?.window ?: return
    val clamped = level.coerceIn(0.05f, 1f)
    val lp = win.attributes
    if (Settings.System.canWrite(activity)) {
        runCatching {
            Settings.System.putInt(
                activity.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                activity.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (clamped * 255f).toInt().coerceIn(5, 255)
            )
        }
        // Clear per-window override so real phone brightness persists after leaving VetroOS
        lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    } else {
        lp.screenBrightness = clamped
    }
    win.attributes = lp
}

fun readSystemBrightness(context: Context): Float {
    return runCatching {
        val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        (raw / 255f).coerceIn(0.05f, 1f)
    }.getOrDefault(0.7f)
}

fun readSystemMediaVolume(context: Context): Float {
    return runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        (am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max).coerceIn(0f, 1f)
    }.getOrDefault(0.5f)
}

fun applyMediaVolume(context: Context, level: Float) {
    runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (level * max).toInt().coerceIn(0, max), 0)
    }
}

fun dispatchRealMediaKey(context: Context, keyCode: Int) {
    runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}

fun toggleRealTorch(context: Context, enabled: Boolean) {
    runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: cm.cameraIdList.firstOrNull() ?: return
        cm.setTorchMode(camId, enabled)
    }
}

fun cycleRealRingerMode(context: Context): Int {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return AudioManager.RINGER_MODE_NORMAL
    val next = when (am.ringerMode) {
        AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
        AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
        else -> AudioManager.RINGER_MODE_NORMAL
    }
    return runCatching {
        am.ringerMode = next
        am.ringerMode
    }.getOrElse {
        runCatching {
            val alt = if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_NORMAL
            am.ringerMode = alt
            am.ringerMode
        }.getOrDefault(am.ringerMode)
    }
}

fun toggleRealAutoRotate(context: Context, currentLocked: Boolean): Boolean {
    return runCatching {
        if (Settings.System.canWrite(context)) {
            val enableAutoRotate = currentLocked
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enableAutoRotate) 1 else 0
            )
            !enableAutoRotate
        } else {
            !currentLocked
        }
    }.getOrDefault(!currentLocked)
}

private fun openConnectivityPanel(context: Context) {
    runCatching {
        val intent = if (Build.VERSION.SDK_INT >= 29) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun openVolumePanel(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            context.startActivity(Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }
    }
}

private data class LiveSystemStatus(
    val wifiOn: Boolean = false,
    val btOn: Boolean = false,
    val cellularConnected: Boolean = false,
    val powerSaverOn: Boolean = false,
    val airplaneOn: Boolean = false,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val batteryPct: Int = 100
)

private fun readLiveSystemStatus(context: Context): LiveSystemStatus {
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    val wifiOn = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)
    val btOn = runCatching {
        @Suppress("DEPRECATION")
        BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
    }.getOrDefault(false)
    val cellOn = runCatching {
        val net = cm?.activeNetwork ?: return@runCatching false
        cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    }.getOrDefault(false)
    val powerSave = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)
    val airplane = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }.getOrDefault(false)
    val ringer = runCatching { am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    val pct = runCatching { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100 }.getOrDefault(100)

    return LiveSystemStatus(wifiOn, btOn, cellOn, powerSave, airplane, ringer, pct.coerceIn(0, 100))
}

/** Exact frosted glass card matching the reference screenshots */
@Composable
private fun CcGlassCard(
    shape: Shape,
    modifier: Modifier = Modifier,
    tintedColor: Color? = null,
    content: @Composable () -> Unit
) {
    val bgBrush = if (tintedColor != null) {
        Brush.verticalGradient(listOf(tintedColor.copy(alpha = 0.56f), tintedColor.copy(alpha = 0.36f)))
    } else {
        Brush.verticalGradient(listOf(Color(0x9E3E3F44), Color(0x882E2F34)))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x66FFFFFF), Color(0x1CFFFFFF), Color(0x40FFFFFF))
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun formatCcMs(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSec = ms / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlCenterOverlay(
    wifiEnabled: Boolean,
    bluetoothEnabled: Boolean,
    airplaneEnabled: Boolean,
    cellularEnabled: Boolean,
    focusEnabled: Boolean,
    torchEnabled: Boolean,
    rotationLocked: Boolean,
    brightness: Float,
    volume: Float,
    isPlaying: Boolean,
    trackTitle: String,
    artist: String = "Now Playing",
    activeMedia: IslandMedia? = null,
    onToggleWifi: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleAirplane: () -> Unit,
    onToggleCellular: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleTorch: () -> Unit,
    onToggleRotation: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenVetroDrop: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    var sysStatus by remember { mutableStateOf(readLiveSystemStatus(context)) }
    var ringerMode by remember { mutableIntStateOf(sysStatus.ringerMode) }
    var hotspotLocal by remember { mutableStateOf(false) }
    var airdropLocal by remember { mutableStateOf(false) }
    var vpnLocal by remember { mutableStateOf(false) }
    var screenRecLocal by remember { mutableStateOf(false) }

    var localWifi by remember { mutableStateOf(wifiEnabled) }
    var localBt by remember { mutableStateOf(bluetoothEnabled) }
    var localCell by remember { mutableStateOf(cellularEnabled) }
    var localAirplane by remember { mutableStateOf(airplaneEnabled) }
    LaunchedEffect(Unit) {
        val live = readLiveSystemStatus(context)
        sysStatus = live
        ringerMode = live.ringerMode
        localWifi = live.wifiOn || wifiEnabled
        localBt = live.btOn || bluetoothEnabled
        localCell = live.cellularConnected || cellularEnabled
        localAirplane = live.airplaneOn || airplaneEnabled
    }

    // Live playback position ticker for both Music cards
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

    val effectivePlaying = activeMedia?.isPlaying ?: isPlaying
    val effectiveTitle = activeMedia?.title?.takeIf { it.isNotBlank() } ?: if (isPlaying) trackTitle else "Stopped"
    val effectiveArtist = activeMedia?.artist?.takeIf { it.isNotBlank() } ?: ""
    val effectiveDuration = activeMedia?.durationMs ?: 0L
    val seekFraction = if (effectiveDuration > 0L) (livePosMs.toFloat() / effectiveDuration).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A0B0F))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Minimal top chrome matching reference screenshots: bare Power (left) and bare + (right)
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).iosBounceClick { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(23.dp))
            }
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).iosBounceClick { onDismiss(); onOpenSettings() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(25.dp))
            }
        }

        // Exact 3-icon scrubbable edge rail: Heart (Controls), Music Note (Now Playing), Antenna (Connectivity)
        var railHeightPx by remember { mutableFloatStateOf(1f) }
        var railScrubbing by remember { mutableStateOf(false) }
        var railActiveIdx by remember { mutableIntStateOf(pagerState.currentPage) }
        LaunchedEffect(pagerState.currentPage, railScrubbing) {
            if (!railScrubbing) railActiveIdx = pagerState.currentPage
        }
        val railIcons = remember {
            listOf(Icons.Rounded.Favorite, Icons.Rounded.MusicNote, Icons.Rounded.CellTower)
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .onSizeChanged { if (it.height > 0) railHeightPx = it.height.toFloat() }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            railScrubbing = true
                            val frac = (startOffset.y / railHeightPx).coerceIn(0f, 1f)
                            val target = (frac * (railIcons.size - 1)).roundToInt().coerceIn(0, railIcons.size - 1)
                            if (target != railActiveIdx) {
                                railActiveIdx = target
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { pagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }
                            }
                        },
                        onDragEnd = { railScrubbing = false },
                        onDragCancel = { railScrubbing = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.y / railHeightPx).coerceIn(0f, 1f)
                            val target = (frac * (railIcons.size - 1)).roundToInt().coerceIn(0, railIcons.size - 1)
                            if (target != railActiveIdx) {
                                railActiveIdx = target
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { pagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }
                            }
                        }
                    )
                }
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            railIcons.forEachIndexed { idx, icon ->
                val activeIdx = if (railScrubbing) railActiveIdx else pagerState.currentPage
                val dist = abs(activeIdx - idx)
                val selected = dist == 0
                val tint by animateColorAsState(
                    if (selected) Color.White else Color(0x5AFFFFFF),
                    tween(140),
                    label = "ccTint$idx"
                )
                val scale by animateFloatAsState(
                    when {
                        railScrubbing && selected -> 1.38f
                        railScrubbing && dist == 1 -> 1.12f
                        selected -> 1.20f
                        else -> 0.94f
                    },
                    tween(durationMillis = 190, easing = CubicBezierEasing(0.22f, 1.4f, 0.36f, 1f)),
                    label = "ccScale$idx"
                )
                val offsetX by animateDpAsState(
                    when {
                        railScrubbing && selected -> 12.dp
                        railScrubbing && dist == 1 -> 4.dp
                        selected -> 2.dp
                        else -> 0.dp
                    },
                    tween(durationMillis = 190, easing = CubicBezierEasing(0.22f, 1.4f, 0.36f, 1f)),
                    label = "ccOff$idx"
                )
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .size(26.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(CircleShape)
                        .clickable {
                            railActiveIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { pagerState.animateScrollToPage(idx, animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                }
            }
        }

        // 3-page VerticalPager matching the exact 3 reference screenshots
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 2,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp, bottom = 14.dp, start = 42.dp, end = 2.dp),
            pageSpacing = 20.dp
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.TopCenter
            ) {
                when (page) {
                    // ---------- PAGE 0: Exact match to 1000300669.jpg ----------
                    0 -> Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top wide horizontal Music Card (controls left, album art square right)
                        CcGlassCard(
                            shape = RoundedCornerShape(30.dp),
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x38FFFFFF))
                                                .iosBounceClick { openVolumePanel(context) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Sensors, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(effectiveTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (effectiveArtist.isNotBlank()) {
                                                Text(effectiveArtist, color = Color(0x99FFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.FastRewind, null,
                                            tint = Color(0xB8FFFFFF),
                                            modifier = Modifier.size(26.dp).clickable {
                                                if (activeMedia?.onPrevious != null) activeMedia.onPrevious.invoke()
                                                else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                            }
                                        )
                                        Icon(
                                            if (effectivePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp).clickable {
                                                if (activeMedia?.onPlayPause != null) activeMedia.onPlayPause.invoke()
                                                else {
                                                    dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                                    onTogglePlay()
                                                }
                                            }
                                        )
                                        Icon(
                                            Icons.Rounded.FastForward, null,
                                            tint = Color(0xB8FFFFFF),
                                            modifier = Modifier.size(26.dp).clickable {
                                                if (activeMedia?.onNext != null) activeMedia.onNext.invoke()
                                                else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                            }
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)).background(Color(0x38FFFFFF))
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth(seekFraction).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(Color.White)
                                            )
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(formatCcMs(livePosMs), color = Color(0x99FFFFFF), fontSize = 10.sp)
                                            Text(formatCcMs(effectiveDuration), color = Color(0x99FFFFFF), fontSize = 10.sp)
                                        }
                                    }
                                }

                                // Large rounded album art square on the right
                                Box(
                                    modifier = Modifier
                                        .size(116.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF4F5054))
                                        .clickable { scope.launch { pagerState.animateScrollToPage(1, animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (activeMedia?.albumArt != null) {
                                        Image(
                                            bitmap = activeMedia.albumArt.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, null, tint = Color(0x44FFFFFF), modifier = Modifier.size(34.dp))
                                    }
                                }
                            }
                        }

                        // Rows 1 & 2: Left (Record+Torch, Focus pill) | Right (Brightness + Volume tall sliders)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(148.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CcCircleButton(
                                        icon = Icons.Rounded.RadioButtonChecked,
                                        active = screenRecLocal,
                                        activeBg = Color.White,
                                        activeTint = VetroPalette.IosRed,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = { screenRecLocal = !screenRecLocal; runCatching { context.startActivity(Intent("android.media.action.VIDEO_CAMERA").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                    )
                                    CcCircleButton(
                                        icon = Icons.Rounded.FlashlightOn,
                                        active = torchEnabled,
                                        activeBg = Color.White,
                                        activeTint = Color.Black,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = {
                                            onToggleTorch()
                                            toggleRealTorch(context, !torchEnabled)
                                        }
                                    )
                                }
                                CcWidePill(
                                    icon = Icons.Rounded.DarkMode,
                                    title = when (ringerMode) {
                                        AudioManager.RINGER_MODE_SILENT -> "Silent"
                                        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                                        else -> if (focusEnabled) "Focus On" else "Focus"
                                    },
                                    subtitle = null,
                                    active = focusEnabled || ringerMode != AudioManager.RINGER_MODE_NORMAL,
                                    activeColor = VetroPalette.IosIndigo,
                                    showChevrons = true,
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    onClick = {
                                        ringerMode = cycleRealRingerMode(context)
                                        onToggleFocus()
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CcVerticalSlider(
                                    value = brightness,
                                    icon = Icons.Rounded.BrightnessHigh,
                                    activeIconColor = Color(0xFFFFC107),
                                    onValueChange = onBrightnessChange,
                                    modifier = Modifier.weight(1f)
                                )
                                CcVerticalSlider(
                                    value = volume,
                                    icon = Icons.Rounded.VolumeUp,
                                    activeIconColor = Color(0xFF4F5054),
                                    onValueChange = onVolumeChange,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Row 3: Orientation pill | Wi-Fi circle + Cellular circle
                        Row(
                            modifier = Modifier.fillMaxWidth().height(68.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CcWidePill(
                                icon = if (rotationLocked) Icons.Rounded.ScreenLockRotation else Icons.Rounded.ScreenRotation,
                                title = "Orientation",
                                subtitle = if (rotationLocked) "Locked" else "Unlocked",
                                active = rotationLocked,
                                activeColor = Color.White,
                                activeIconTint = VetroPalette.IosRed,
                                showChevrons = false,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = {
                                    toggleRealAutoRotate(context, rotationLocked)
                                    onToggleRotation()
                                }
                            )
                            Row(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CcCircleButton(
                                    icon = Icons.Rounded.Wifi,
                                    active = localWifi,
                                    activeBg = Color.White,
                                    activeTint = VetroPalette.IosBlue,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { localWifi = !localWifi },
                                    onLongClick = { openConnectivityPanel(context) }
                                )
                                CcCircleButton(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    active = localCell,
                                    activeBg = Color.White,
                                    activeTint = VetroPalette.IosGreen,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { localCell = !localCell },
                                    onLongClick = { openConnectivityPanel(context) }
                                )
                            }
                        }

                        // Row 4: Quick Tools / Translate pill | Calculator/Sparkle circle + Bluetooth circle
                        Row(
                            modifier = Modifier.fillMaxWidth().height(68.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CcWidePill(
                                icon = Icons.Rounded.Translate,
                                title = "Tools",
                                subtitle = "Calculator & Timer",
                                active = false,
                                activeColor = VetroPalette.IosBlue,
                                showChevrons = false,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = { onDismiss(); onOpenCalculator() },
                                onLongClick = { onDismiss(); onOpenTimer() }
                            )
                            Row(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CcCircleButton(
                                    icon = Icons.Rounded.AutoAwesome,
                                    active = false,
                                    activeBg = Color.White,
                                    activeTint = Color.Black,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { onDismiss(); onOpenSettings() }
                                )
                                CcCircleButton(
                                    icon = Icons.Rounded.Bluetooth,
                                    active = localBt,
                                    activeBg = Color.White,
                                    activeTint = VetroPalette.IosBlue,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { localBt = !localBt },
                                    onLongClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }
                                )
                            }
                        }
                    }

                    // ---------- PAGE 1: Exact match to 1000300674.jpg ----------
                    1 -> CcGlassCard(
                        shape = RoundedCornerShape(34.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFF56575B)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (activeMedia?.albumArt != null) {
                                    Image(
                                        bitmap = activeMedia.albumArt.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, null, tint = Color(0x44FFFFFF), modifier = Modifier.size(64.dp))
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(effectiveTitle, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (effectiveArtist.isNotBlank()) effectiveArtist else "......",
                                    color = Color(0x99FFFFFF),
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Slider(
                                    value = seekFraction,
                                    onValueChange = { f ->
                                        if (effectiveDuration > 0L) {
                                            val target = (f * effectiveDuration).toLong()
                                            livePosMs = target
                                            activeMedia?.onSeekTo?.invoke(target)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(20.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color(0x3DFFFFFF)
                                    )
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(formatCcMs(livePosMs), color = Color(0x99FFFFFF), fontSize = 11.sp)
                                    Text(formatCcMs(effectiveDuration), color = Color(0x99FFFFFF), fontSize = 11.sp)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.FastRewind, null,
                                    tint = Color(0xC8FFFFFF),
                                    modifier = Modifier.size(34.dp).clickable {
                                        if (activeMedia?.onPrevious != null) activeMedia.onPrevious.invoke()
                                        else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                    }
                                )
                                Icon(
                                    if (effectivePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp).clickable {
                                        if (activeMedia?.onPlayPause != null) activeMedia.onPlayPause.invoke()
                                        else {
                                            dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                            onTogglePlay()
                                        }
                                    }
                                )
                                Icon(
                                    Icons.Rounded.FastForward, null,
                                    tint = Color(0xC8FFFFFF),
                                    modifier = Modifier.size(34.dp).clickable {
                                        if (activeMedia?.onNext != null) activeMedia.onNext.invoke()
                                        else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeDown, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(18.dp))
                                GlisseSlider(value = volume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.VolumeUp, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(18.dp))
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x2EFFFFFF))
                                    .iosBounceClick { openVolumePanel(context) }
                                    .padding(horizontal = 20.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Sensors, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Text("AirPlay", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // ---------- PAGE 2: Exact match to 1000300677.jpg ----------
                    else -> Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CcConnectivityBanner(
                            icon = Icons.Rounded.AirplanemodeActive,
                            title = "Airplane Mode",
                            subtitle = if (localAirplane) "On" else "Off",
                            active = localAirplane,
                            activeColor = VetroPalette.IosOrange,
                            onClick = { localAirplane = !localAirplane },
                            onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CcConnectivitySquare(
                                icon = Icons.Rounded.Wifi,
                                title = "Wi-Fi",
                                subtitle = if (localWifi) "Connected" else "Off",
                                active = localWifi,
                                activeCircleBg = VetroPalette.IosBlue,
                                activeIconTint = Color.White,
                                showChevrons = true,
                                modifier = Modifier.weight(1f),
                                onClick = { localWifi = !localWifi },
                                onLongClick = { openConnectivityPanel(context) }
                            )
                            CcConnectivitySquare(
                                icon = Icons.Rounded.WifiTethering,
                                title = "AirDrop",
                                subtitle = if (airdropLocal) "Everyone" else "Receiving Off",
                                active = airdropLocal,
                                activeCircleBg = VetroPalette.IosBlue,
                                activeIconTint = Color.White,
                                showChevrons = true,
                                modifier = Modifier.weight(1f),
                                onClick = { airdropLocal = true; onOpenVetroDrop() }
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CcConnectivitySquare(
                                icon = Icons.Rounded.SignalCellularAlt,
                                title = "Cellular Data",
                                subtitle = if (localCell) "Active" else "Off",
                                active = localCell,
                                activeCircleBg = VetroPalette.IosGreen,
                                activeIconTint = Color.White,
                                showChevrons = false,
                                modifier = Modifier.weight(1f),
                                onClick = { localCell = !localCell },
                                onLongClick = { openConnectivityPanel(context) }
                            )
                            CcConnectivitySquare(
                                icon = Icons.Rounded.Bluetooth,
                                title = "Bluetooth",
                                subtitle = if (localBt) "On" else "Not Connected",
                                active = localBt,
                                activeCircleBg = Color.White,
                                activeIconTint = Color(0xFF1C1C1E),
                                showChevrons = true,
                                modifier = Modifier.weight(1f),
                                onClick = { localBt = !localBt },
                                onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                            )
                        }

                        CcConnectivityBanner(
                            icon = Icons.Rounded.WifiTethering,
                            title = "Personal Hotspot",
                            subtitle = if (hotspotLocal) "On" else "Off",
                            active = hotspotLocal,
                            activeColor = VetroPalette.IosGreen,
                            onClick = { hotspotLocal = !hotspotLocal },
                            onLongClick = { openConnectivityPanel(context) }
                        )

                        CcConnectivityBanner(
                            icon = Icons.Rounded.Public,
                            title = "VPN",
                            subtitle = if (vpnLocal) "Connected" else "Off",
                            active = vpnLocal,
                            activeColor = VetroPalette.IosBlue,
                            onClick = { vpnLocal = !vpnLocal },
                            onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcCircleButton(
    icon: ImageVector,
    active: Boolean,
    activeBg: Color,
    activeTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val bg by animateColorAsState(if (active) activeBg else Color(0x9E3E3F44), tween(150), label = "ccCircBg")
    val tint by animateColorAsState(if (active) activeTint else Color.White, tween(150), label = "ccCircTint")
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.9.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x1CFFFFFF), Color(0x40FFFFFF))), CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcWidePill(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    active: Boolean,
    activeColor: Color,
    activeIconTint: Color = Color.White,
    showChevrons: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    CcGlassCard(
        shape = RoundedCornerShape(999.dp),
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else Color(0x28FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (active) activeIconTint else Color.White, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, color = Color(0xAAFFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (showChevrons) {
                Icon(Icons.Rounded.UnfoldMore, null, tint = Color(0xAAFFFFFF), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcConnectivityBanner(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    CcGlassCard(
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth().height(72.dp).combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(if (active) activeColor else Color(0x2AFFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = Color(0xAAFFFFFF), fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcConnectivitySquare(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    activeCircleBg: Color,
    activeIconTint: Color,
    showChevrons: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    CcGlassCard(
        shape = RoundedCornerShape(28.dp),
        tintedColor = if (active) Color(0xFF42544D) else null,
        modifier = modifier.aspectRatio(1.12f).combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape).background(if (active) activeCircleBg else Color(0x2EFFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (active) activeIconTint else Color(0xCCFFFFFF), modifier = Modifier.size(24.dp))
            }
            Column {
                Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(subtitle, color = Color(0xBBFFFFFF), fontSize = 13.sp, maxLines = 1)
                    if (showChevrons) {
                        Icon(Icons.Rounded.UnfoldMore, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CcVerticalSlider(
    value: Float,
    icon: ImageVector,
    activeIconColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val fraction = value.coerceIn(0.05f, 1f)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(Color(0x9E3E3F44), Color(0x882E2F34))))
            .border(0.9.dp, Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x1CFFFFFF), Color(0x40FFFFFF))), RoundedCornerShape(30.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0.05f, 1f)
                    latestOnChange(next)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / size.height.coerceAtLeast(1)
                    latestOnChange((latestValue + delta).coerceIn(0.05f, 1f))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(fraction)
                .align(Alignment.BottomCenter)
                .background(Color.White)
        )
        Icon(
            icon,
            null,
            tint = if (fraction > 0.25f) activeIconColor else Color.White,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(24.dp)
        )
    }
}
