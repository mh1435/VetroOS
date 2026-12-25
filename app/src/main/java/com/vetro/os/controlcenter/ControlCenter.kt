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
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.GlisseButton
import com.vetro.os.design.GlisseButtonSize
import com.vetro.os.design.GlisseButtonVariant
import com.vetro.os.design.GlisseSlider
import com.vetro.os.design.GlisseSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.island.IslandMedia
import kotlinx.coroutines.launch
import kotlin.math.abs

fun applyWindowBrightness(activity: Activity?, level: Float) {
    val win = activity?.window ?: return
    val clamped = level.coerceIn(0.05f, 1f)
    val lp = win.attributes
    lp.screenBrightness = clamped
    win.attributes = lp
    // Also persist to real system brightness when WRITE_SETTINGS is granted
    runCatching {
        if (Settings.System.canWrite(activity)) {
            Settings.System.putInt(
                activity.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (clamped * 255f).toInt().coerceIn(5, 255)
            )
        }
    }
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
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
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
        // Fallback if DND policy blocks SILENT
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
            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
    val batteryPct: Int = 100,
    val isCharging: Boolean = false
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
    val charging = runCatching { bm?.isCharging == true }.getOrDefault(false)

    return LiveSystemStatus(wifiOn, btOn, cellOn, powerSave, airplane, ringer, pct.coerceIn(0, 100), charging)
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    var sysStatus by remember { mutableStateOf(readLiveSystemStatus(context)) }
    var mediaProgress by remember { mutableFloatStateOf(0.28f) }
    var ringerMode by remember { mutableIntStateOf(sysStatus.ringerMode) }

    LaunchedEffect(Unit) {
        sysStatus = readLiveSystemStatus(context)
        ringerMode = sysStatus.ringerMode
    }

    var hotspotLocal by remember { mutableStateOf(false) }
    var vpnLocal by remember { mutableStateOf(false) }
    var powerSaveLocal by remember { mutableStateOf(sysStatus.powerSaverOn) }
    val effectiveWifi = wifiEnabled
    val effectiveBt = bluetoothEnabled
    val effectiveCell = cellularEnabled
    val effectiveAirplane = airplaneEnabled
    val effectivePowerSave = powerSaveLocal
    LaunchedEffect(sysStatus) {
        if (sysStatus.powerSaverOn) powerSaveLocal = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD405070C))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Top Glisse glass controls (+ Settings, Page label, Close)
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassSurface(
                shape = CircleShape,
                style = GlassComponentStyle.CLEAR,
                modifier = Modifier.size(40.dp).iosBounceClick { onDismiss(); onOpenSettings() }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Text(
                text = when (pagerState.currentPage) {
                    0 -> "Controls"
                    1 -> "Now Playing"
                    2 -> "Quick Tools"
                    else -> "Connectivity"
                },
                color = Color(0xCCFFFFFF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            GlassSurface(
                shape = CircleShape,
                style = GlassComponentStyle.CLEAR,
                modifier = Modifier.size(40.dp).iosBounceClick { onDismiss() }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        // ALL 4 right-edge micro-icons — tap OR scroll/scrub vertically to flip pages with Apple-style pop-out & shift-left!
        var railHeightPx by remember { mutableFloatStateOf(1f) }
        var railScrubbing by remember { mutableStateOf(false) }
        var railActiveIdx by remember { mutableIntStateOf(pagerState.currentPage) }
        LaunchedEffect(pagerState.currentPage, railScrubbing) {
            if (!railScrubbing) railActiveIdx = pagerState.currentPage
        }
        val railIcons = remember {
            listOf(
                Icons.Rounded.Favorite,
                Icons.Rounded.MusicNote,
                Icons.Rounded.Apps,
                Icons.Rounded.CellTower
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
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
                                scope.launch { pagerState.animateScrollToPage(target) }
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
                                scope.launch { pagerState.animateScrollToPage(target) }
                            }
                        }
                    )
                }
                .padding(vertical = 8.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            railIcons.forEachIndexed { idx, icon ->
                val activeIdx = if (railScrubbing) railActiveIdx else pagerState.currentPage
                val dist = abs(activeIdx - idx)
                val selected = dist == 0
                val targetScale = when {
                    railScrubbing && selected -> 1.38f
                    railScrubbing && dist == 1 -> 1.10f
                    selected -> 1.22f
                    else -> 0.92f
                }
                val targetOffsetX = when {
                    railScrubbing && selected -> (-14).dp
                    railScrubbing && dist == 1 -> (-5).dp
                    selected -> (-3).dp
                    else -> 0.dp
                }
                val tint by animateColorAsState(
                    targetValue = when {
                        selected -> Color.White
                        railScrubbing && dist == 1 -> Color(0xBBFFFFFF)
                        else -> Color(0x52FFFFFF)
                    },
                    animationSpec = tween(140),
                    label = "ccRailTint$idx"
                )
                val scale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 520f),
                    label = "ccRailScale$idx"
                )
                val offsetX by animateDpAsState(
                    targetValue = targetOffsetX,
                    animationSpec = spring(dampingRatio = 0.60f, stiffness = 520f),
                    label = "ccRailOffsetX$idx"
                )
                Box(
                    modifier = Modifier
                        .offset(x = offsetX)
                        .size(30.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(CircleShape)
                        .background(
                            if (selected) Color(if (railScrubbing) 0x55FFFFFF else 0x38FFFFFF)
                            else Color.Transparent
                        )
                        .border(
                            width = if (selected && railScrubbing) 0.9.dp else 0.dp,
                            color = if (selected && railScrubbing) Color(0x99FFFFFF) else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable {
                            railActiveIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Real Apple-style VerticalPager across ALL 4 pages
        VerticalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 56.dp, bottom = 14.dp, start = 4.dp, end = 48.dp),
            pageSpacing = 18.dp
        ) { page ->
            val offset = abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
            val pageScale = 1f - (0.07f * offset)
            val pageAlpha = 1f - (0.38f * offset)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = pageScale
                        scaleY = pageScale
                        alpha = pageAlpha
                    }
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.TopCenter
            ) {
                when (page) {
                    // ---------- PAGE 0: Main Controls ----------
                    0 -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(136.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlisseSurface(
                                shape = RoundedCornerShape(28.dp),
                                frost = 0.45f,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(11.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        CcCircle(
                                            Icons.Rounded.AirplanemodeActive, effectiveAirplane, VetroPalette.IosOrange, Color.White,
                                            onClick = { onToggleAirplane() },
                                            onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                        )
                                        CcCircle(
                                            Icons.Rounded.WifiTethering, hotspotLocal, VetroPalette.IosGreen, Color.White,
                                            onClick = { hotspotLocal = !hotspotLocal },
                                            onLongClick = { openConnectivityPanel(context) }
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        CcCircle(
                                            Icons.Rounded.Wifi, effectiveWifi, VetroPalette.IosBlue, Color.White,
                                            onClick = { onToggleWifi() },
                                            onLongClick = { openConnectivityPanel(context) }
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                MiniDot(
                                                    Icons.Rounded.CellTower, effectiveCell, VetroPalette.IosGreen, Color.White,
                                                    onClick = { onToggleCellular() },
                                                    onLongClick = { openConnectivityPanel(context) }
                                                )
                                                MiniDot(
                                                    Icons.Rounded.Bluetooth, effectiveBt, VetroPalette.IosBlue, Color.White,
                                                    onClick = { onToggleBluetooth() },
                                                    onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                MiniDot(
                                                    Icons.Rounded.Public, vpnLocal, VetroPalette.IosBlue, Color.White,
                                                    onClick = { vpnLocal = !vpnLocal },
                                                    onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                                )
                                                MiniDot(
                                                    Icons.Rounded.BatteryStd, effectivePowerSave, VetroPalette.IosYellow, Color.Black,
                                                    onClick = { powerSaveLocal = !powerSaveLocal },
                                                    onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            GlisseSurface(
                                shape = RoundedCornerShape(32.dp),
                                frost = 0.45f,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .iosBounceClick { scope.launch { pagerState.animateScrollToPage(1) } }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x44FFFFFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val art = activeMedia?.albumArt
                                            if (art != null) Image(art.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            else Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                        Icon(Icons.Rounded.Cast, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(18.dp))
                                    }
                                    Column {
                                        Text(
                                            if (activeMedia != null || isPlaying) trackTitle else "Not Playing",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (activeMedia != null || isPlaying) artist else "Tap to expand",
                                            color = Color(0xB3EBEBF5),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(20.dp).clickable {
                                            if (activeMedia?.onPrevious != null) activeMedia.onPrevious.invoke()
                                            else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                        })
                                        Icon(if (activeMedia?.isPlaying ?: isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable {
                                            if (activeMedia?.onPlayPause != null) activeMedia.onPlayPause.invoke()
                                            else { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); onTogglePlay() }
                                        })
                                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(20.dp).clickable {
                                            if (activeMedia?.onNext != null) activeMedia.onNext.invoke()
                                            else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                        })
                                    }
                                }
                            }
                        }

                        // Row 2: Rotation/Cast/Focus + Brightness & Volume real pill sliders
                        Row(modifier = Modifier.fillMaxWidth().height(138.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    BigCircleToggle(Icons.Rounded.ScreenRotation, rotationLocked, Color.White, VetroPalette.IosRed, Modifier.weight(1f).fillMaxHeight()) {
                                        toggleRealAutoRotate(context, rotationLocked)
                                        onToggleRotation()
                                    }
                                    BigCircleToggle(Icons.Rounded.Cast, false, VetroPalette.IosBlue, Color.White, Modifier.weight(1f).fillMaxHeight()) {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }
                                }
                                GlisseSurface(
                                    shape = RoundedCornerShape(999.dp),
                                    frost = 0.45f,
                                    modifier = Modifier.fillMaxWidth().weight(1f).iosBounceClick {
                                        ringerMode = cycleRealRingerMode(context)
                                        onToggleFocus()
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(if (focusEnabled || ringerMode != AudioManager.RINGER_MODE_NORMAL) VetroPalette.IosIndigo else Color(0x33FFFFFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.DarkMode, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            when (ringerMode) {
                                                AudioManager.RINGER_MODE_SILENT -> "Silent"
                                                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                                                else -> if (focusEnabled) "Focus On" else "Sound"
                                            },
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                VerticalPillSlider(
                                    value = brightness,
                                    icon = Icons.Rounded.BrightnessHigh,
                                    activeIconColor = VetroPalette.IosOrange,
                                    onValueChange = onBrightnessChange,
                                    modifier = Modifier.weight(1f)
                                )
                                VerticalPillSlider(
                                    value = volume,
                                    icon = Icons.Rounded.VolumeUp,
                                    activeIconColor = VetroPalette.IosBlue,
                                    onValueChange = onVolumeChange,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Row 3: Torch / Camera / Media / Timer
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BigCircleToggle(Icons.Rounded.FlashlightOn, torchEnabled, Color.White, VetroPalette.IosBlue, Modifier.weight(1f)) {
                                onToggleTorch()
                                toggleRealTorch(context, !torchEnabled)
                            }
                            BigCircleToggle(Icons.Rounded.QrCodeScanner, false, Color.White, Color.Black, Modifier.weight(1f)) {
                                runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                            BigCircleToggle(Icons.Rounded.GraphicEq, false, VetroPalette.IosPink, Color.White, Modifier.weight(1f)) {
                                scope.launch { pagerState.animateScrollToPage(1) }
                            }
                            BigCircleToggle(Icons.Rounded.Timer, false, VetroPalette.IosOrange, Color.White, Modifier.weight(1f)) {
                                onDismiss(); onOpenTimer()
                            }
                        }

                        // Row 4: Battery Saver / Ringer / Calculator / Settings
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BigCircleToggle(Icons.Rounded.BatteryStd, effectivePowerSave, VetroPalette.IosYellow, Color.Black, Modifier.weight(1f)) {
                                powerSaveLocal = !powerSaveLocal
                            }
                            BigCircleToggle(
                                if (ringerMode == AudioManager.RINGER_MODE_NORMAL) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                ringerMode != AudioManager.RINGER_MODE_NORMAL,
                                VetroPalette.IosRed,
                                Color.White,
                                Modifier.weight(1f)
                            ) {
                                ringerMode = cycleRealRingerMode(context)
                            }
                            BigCircleToggle(Icons.Rounded.Calculate, false, VetroPalette.IosOrange, Color.White, Modifier.weight(1f)) {
                                onDismiss(); onOpenCalculator()
                            }
                            BigCircleToggle(Icons.Rounded.Settings, false, VetroPalette.IosBlue, Color.White, Modifier.weight(1f)) {
                                onDismiss(); onOpenSettings()
                            }
                        }
                    }

                    // ---------- PAGE 1: Full Glisse Media Player ----------
                    1 -> GlisseSurface(
                        shape = RoundedCornerShape(36.dp),
                        frost = 0.56f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1F2026)),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = activeMedia?.albumArt
                                if (bmp != null) Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.MusicNote, null, tint = Color(0x66FFFFFF), modifier = Modifier.size(68.dp))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (activeMedia != null || isPlaying) trackTitle else "Not Playing",
                                        color = Color.White,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (activeMedia != null || isPlaying) artist else "Start music in any app",
                                        color = VetroPalette.LabelSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Rounded.Cast, null, tint = Color.White, modifier = Modifier.size(22.dp).clickable { openVolumePanel(context) })
                            }
                            GlisseSlider(
                                value = if (activeMedia != null && activeMedia.durationMs > 0L) (activeMedia.positionMs.toFloat() / activeMedia.durationMs.toFloat()).coerceIn(0f, 1f) else mediaProgress,
                                onValueChange = { f ->
                                    mediaProgress = f
                                    if (activeMedia != null && activeMedia.durationMs > 0L) {
                                        activeMedia.onSeekTo?.invoke((f * activeMedia.durationMs).toLong())
                                    }
                                },
                                accentColor = Color.White
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(34.dp).iosBounceClick {
                                    if (activeMedia?.onPrevious != null) activeMedia.onPrevious.invoke()
                                    else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                })
                                Box(
                                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0x33FFFFFF)).iosBounceClick {
                                        if (activeMedia?.onPlayPause != null) activeMedia.onPlayPause.invoke()
                                        else { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); onTogglePlay() }
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(if (activeMedia?.isPlaying ?: isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(34.dp).iosBounceClick {
                                    if (activeMedia?.onNext != null) activeMedia.onNext.invoke()
                                    else dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                                })
                            }
                            GlisseButton(
                                text = "Volume Output",
                                onClick = { openVolumePanel(context) },
                                variant = GlisseButtonVariant.GLASS,
                                size = GlisseButtonSize.MD,
                                tint = Color.White
                            )
                        }
                    }

                    // ---------- PAGE 2: Quick Tools & Utilities ----------
                    2 -> Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Quick Tools", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.FlashlightOn, "Torch", if (torchEnabled) "On" else "Off", torchEnabled, VetroPalette.IosYellow, Modifier.weight(1f)) {
                                onToggleTorch(); toggleRealTorch(context, !torchEnabled)
                            }
                            QuickToolCard(Icons.Rounded.CameraAlt, "Camera", "Launch", false, VetroPalette.IosBlue, Modifier.weight(1f)) {
                                runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.Calculate, "Calculator", "Open", false, VetroPalette.IosOrange, Modifier.weight(1f)) {
                                onDismiss(); onOpenCalculator()
                            }
                            QuickToolCard(Icons.Rounded.Timer, "Timer", "Open", false, VetroPalette.IosOrange, Modifier.weight(1f)) {
                                onDismiss(); onOpenTimer()
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.VolumeUp, "Volume UI", "Panel", false, VetroPalette.IosTeal, Modifier.weight(1f)) {
                                openVolumePanel(context)
                            }
                            QuickToolCard(Icons.Rounded.Settings, "Vetro", "Settings", false, VetroPalette.IosBlue, Modifier.weight(1f)) {
                                onDismiss(); onOpenSettings()
                            }
                        }
                    }

                    // ---------- PAGE 3: Live Connectivity & System Status ----------
                    else -> Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Connectivity", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            GlisseButton("Refresh", {
                                sysStatus = readLiveSystemStatus(context)
                                ringerMode = sysStatus.ringerMode
                            }, variant = GlisseButtonVariant.GLASS, size = GlisseButtonSize.SM, tint = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.Wifi, "Wi-Fi", if (effectiveWifi) "On" else "Off", effectiveWifi, VetroPalette.IosBlue, Modifier.weight(1f)) {
                                openConnectivityPanel(context)
                            }
                            QuickToolCard(Icons.Rounded.Bluetooth, "Bluetooth", if (effectiveBt) "On" else "Off", effectiveBt, VetroPalette.IosBlue, Modifier.weight(1f)) {
                                runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.CellTower, "Cellular", if (effectiveCell) "Active" else "Standby", effectiveCell, VetroPalette.IosGreen, Modifier.weight(1f)) {
                                openConnectivityPanel(context)
                            }
                            QuickToolCard(Icons.Rounded.AirplanemodeActive, "Airplane", if (effectiveAirplane) "On" else "Off", effectiveAirplane, VetroPalette.IosOrange, Modifier.weight(1f)) {
                                runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolCard(Icons.Rounded.BatteryStd, "Battery", "${sysStatus.batteryPct}%${if (sysStatus.isCharging) " ⚡" else ""}", sysStatus.isCharging, VetroPalette.IosGreen, Modifier.weight(1f)) {
                                runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                            QuickToolCard(
                                if (ringerMode == AudioManager.RINGER_MODE_NORMAL) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                "Sound",
                                when (ringerMode) {
                                    AudioManager.RINGER_MODE_SILENT -> "Silent"
                                    AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                                    else -> "Ring"
                                },
                                ringerMode != AudioManager.RINGER_MODE_NORMAL,
                                VetroPalette.IosRed,
                                Modifier.weight(1f)
                            ) {
                                ringerMode = cycleRealRingerMode(context)
                            }
                        }
                        Text(
                            "Android 10+ requires the compact Internet panel for Wi-Fi/Cellular toggles. Volume, Ringer, Auto-Rotate, and Torch work directly.",
                            color = Color(0x88EBEBF5),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlisseSurface(
        shape = RoundedCornerShape(24.dp),
        frost = if (active) 0.70f else 0.42f,
        modifier = modifier.height(92.dp).iosBounceClick(onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(if (active) accent else Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, color = VetroPalette.LabelSecondary, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcCircle(icon: ImageVector, active: Boolean, activeBg: Color, activeTint: Color, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    val bg by animateColorAsState(if (active) activeBg else Color(0x2EFFFFFF), tween(160), label = "ccBg")
    val tint by animateColorAsState(if (active) activeTint else Color.White, tween(160), label = "ccTint")
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, Color(if (active) 0x66FFFFFF else 0x33FFFFFF), CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(23.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiniDot(icon: ImageVector, active: Boolean, activeBg: Color, activeTint: Color, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(if (active) activeBg else Color(0x2EFFFFFF))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) activeTint else Color.White, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun BigCircleToggle(
    icon: ImageVector,
    active: Boolean,
    activeBg: Color,
    activeTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (active) activeBg else Color(0x66222226), tween(170), label = "bigBg")
    val tint by animateColorAsState(if (active) activeTint else Color.White, tween(170), label = "bigTint")
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(colors = listOf(Color(0x66FFFFFF), Color(0x18FFFFFF), Color(0x44FFFFFF))),
                shape = CircleShape
            )
            .iosBounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun VerticalPillSlider(
    value: Float,
    icon: ImageVector,
    activeIconColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val smoothValue by animateFloatAsState(
        targetValue = value.coerceIn(0.06f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 750f),
        label = "pillSliderFill"
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0x661C1C22))
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(colors = listOf(Color(0x66FFFFFF), Color(0x18FFFFFF), Color(0x44FFFFFF))),
                shape = RoundedCornerShape(30.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                    latestOnChange(next)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    val next = (latestValue - dragAmount / size.height.toFloat()).coerceIn(0f, 1f)
                    latestOnChange(next)
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(smoothValue)
                .background(Color(0xEBFFFFFF))
        )
        Icon(
            icon,
            null,
            tint = if (smoothValue > 0.22f) activeIconColor else Color.White,
            modifier = Modifier.padding(bottom = 16.dp).size(22.dp)
        )
    }
}
