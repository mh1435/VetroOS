package com.vetro.os.controlcenter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.island.IslandMedia
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick

fun applyWindowBrightness(activity: Activity?, level: Float) {
    val win = activity?.window ?: return
    val lp = win.attributes
    lp.screenBrightness = level.coerceIn(0.05f, 1f)
    win.attributes = lp
}

fun applyMediaVolume(context: Context, level: Float) {
    runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (level.coerceIn(0f, 1f) * max).toInt(), 0)
    }
}

private fun openConnectivityPanel(context: Context) {
    val action = if (android.os.Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

fun dispatchRealMediaKey(context: Context, keyCode: Int) {
    runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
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
    var expandedMedia by remember { mutableStateOf(false) }
    var mediaProgress by remember { mutableFloatStateOf(0.28f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x8806080E))
            .clickable { if (expandedMedia) expandedMedia = false else onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Top + and Power icons matching reference screenshot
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

        // Right-edge vertical micro-icon strip matching iOS 26/27 Control Center
        Column(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Rounded.Favorite,
                null,
                tint = if (!expandedMedia) Color.White else Color(0x55FFFFFF),
                modifier = Modifier.size(16.dp).clickable { expandedMedia = false }
            )
            Icon(
                Icons.Rounded.MusicNote,
                null,
                tint = if (expandedMedia) Color.White else Color(0x55FFFFFF),
                modifier = Modifier.size(17.dp).clickable { expandedMedia = true }
            )
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0x44FFFFFF)))
            Icon(Icons.Rounded.CellTower, null, tint = Color(0x55FFFFFF), modifier = Modifier.size(16.dp))
        }

        AnimatedContent(
            targetState = expandedMedia,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.70f))) togetherWith
                    (fadeOut(tween(150)) + scaleOut(targetScale = 0.92f))
            },
            label = "ccMediaExpand",
            modifier = Modifier.align(Alignment.Center).padding(end = 26.dp)
        ) { showMedia ->
            if (showMedia) {
                // Full-screen floating Media Player card (matching 1000300674.jpg)
                GlassSurface(
                    shape = RoundedCornerShape(38.dp),
                    style = GlassComponentStyle.REGULAR_LARGE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Box(modifier = Modifier.padding(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF2C2C2E)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = activeMedia?.albumArt
                            if (bmp != null) {
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color(0x66FFFFFF), modifier = Modifier.size(72.dp))
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(if (isPlaying) trackTitle else "Not Playing", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                Text(if (isPlaying) artist else "Tap Play", color = Color(0xB3EBEBF5), fontSize = 13.sp, maxLines = 1)
                            }
                            Icon(Icons.Rounded.Cast, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(22.dp))
                        }

                        Slider(
                            value = if (activeMedia != null && activeMedia.durationMs > 0L) (activeMedia.positionMs.toFloat() / activeMedia.durationMs).coerceIn(0f, 1f) else mediaProgress,
                            onValueChange = { f -> if (activeMedia != null && activeMedia.durationMs > 0L) activeMedia.onSeekTo?.invoke((f * activeMedia.durationMs).toLong()) else mediaProgress = f },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0x40FFFFFF)
                            )
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SkipPrevious, null, tint = Color(0xEEFFFFFF), modifier = Modifier.size(38.dp).iosBounceClick { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(52.dp).iosBounceClick { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); onTogglePlay() }
                            )
                            Icon(Icons.Rounded.SkipNext, null, tint = Color(0xEEFFFFFF), modifier = Modifier.size(38.dp).iosBounceClick { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) })
                        }

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = Color(0x88FFFFFF), modifier = Modifier.size(18.dp))
                            Slider(
                                value = volume,
                                onValueChange = onVolumeChange,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color(0x40FFFFFF)
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x33FFFFFF))
                                .iosBounceClick { expandedMedia = false }
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Cast, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("AirPlay • Back", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    }
                }
            } else {
                // Exact iOS 26/27 Control Center Grid (matching 1000300713.jpg)
                Column(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = false) {},
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Row 1: Connectivity Cluster + Now Playing Card
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(162.dp)
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color(0xA61A1A1E))
                                .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(32.dp))
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    CcCircle(
                                        Icons.Rounded.AirplanemodeActive, airplaneEnabled, Color.White, VetroPalette.IosOrange,
                                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleAirplane() },
                                        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) } }
                                    )
                                    CcCircle(
                                        Icons.Rounded.WifiTethering, false, Color.White, VetroPalette.IosGreen,
                                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); openConnectivityPanel(context) },
                                        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); openConnectivityPanel(context) }
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    CcCircle(
                                        Icons.Rounded.Wifi, wifiEnabled, Color.White, VetroPalette.IosBlue,
                                        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleWifi() },
                                        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            MiniDot(Icons.Rounded.CellTower, cellularEnabled, VetroPalette.IosGreen, Color.White,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleCellular() },
                                                onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)) } }
                                            )
                                            MiniDot(Icons.Rounded.Bluetooth, bluetoothEnabled, Color.White, VetroPalette.IosBlue,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleBluetooth() },
                                                onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } }
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            MiniDot(Icons.Rounded.WifiTethering, false, VetroPalette.IosGreen, Color.White,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); openConnectivityPanel(context) },
                                                onLongClick = { openConnectivityPanel(context) }
                                            )
                                            MiniDot(Icons.Rounded.Public, false, VetroPalette.IosBlue, Color.White,
                                                onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } },
                                                onLongClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Now Playing card — tap to expand!
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(162.dp)
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color(0xA61A1A1E))
                                .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(32.dp))
                                .clickable { expandedMedia = true }
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x44FFFFFF)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.MusicNote, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(24.dp))
                                    }
                                    Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0x26FFFFFF)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Cast, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = if (isPlaying) trackTitle else "Not Playing",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SkipPrevious, null, tint = Color(0xAAFFFFFF), modifier = Modifier.size(24.dp))
                                    Icon(
                                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp).iosBounceClick { onTogglePlay() }
                                    )
                                    Icon(Icons.Rounded.SkipNext, null, tint = Color(0xAAFFFFFF), modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }

                    // Row 2: Rotation Lock + Mirroring + Focus + Tall Vertical Brightness & Volume Sliders
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                BigCircleToggle(
                                    icon = Icons.Rounded.ScreenRotation,
                                    active = rotationLocked,
                                    activeBg = Color.White,
                                    activeTint = VetroPalette.IosRed,
                                    modifier = Modifier.weight(1f),
                                    onClick = onToggleRotation
                                )
                                BigCircleToggle(
                                    icon = Icons.Rounded.Cast,
                                    active = false,
                                    activeBg = Color.White,
                                    activeTint = VetroPalette.IosBlue,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (focusEnabled) Color.White else Color(0xE0262629))
                                    .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(999.dp))
                                    .iosBounceClick { onToggleFocus() }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(if (focusEnabled) VetroPalette.IosPurple else Color(0x26FFFFFF)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.DarkMode, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = if (focusEnabled) "DND" else "Focus",
                                    color = if (focusEnabled) Color.Black else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(modifier = Modifier.weight(1f).height(160.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            VerticalPillSlider(brightness, Icons.Rounded.BrightnessHigh, VetroPalette.IosOrange, onBrightnessChange, Modifier.weight(1f))
                            VerticalPillSlider(volume, Icons.Rounded.VolumeUp, VetroPalette.IosBlue, onVolumeChange, Modifier.weight(1f))
                        }
                    }

                    // Row 3: Flashlight, Camera, Media, Timer
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        BigCircleToggle(Icons.Rounded.FlashlightOn, torchEnabled, VetroPalette.IosBlue, Color.White, Modifier.weight(1f)) {
                            onToggleTorch()
                        }
                        BigCircleToggle(Icons.Rounded.CameraAlt, false, Color.White, Color.Black, Modifier.weight(1f)) {
                            runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA")) }
                        }
                        BigCircleToggle(Icons.Rounded.GraphicEq, false, Color.White, Color.Black, Modifier.weight(1f)) {
                            expandedMedia = true
                        }
                        BigCircleToggle(Icons.Rounded.Timer, false, VetroPalette.IosRed, Color.White, Modifier.weight(1f)) {
                            onOpenTimer()
                        }
                    }

                    // Row 4: Battery / Low Power, Silent
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        BigCircleToggle(Icons.Rounded.BatteryStd, false, VetroPalette.IosYellow, Color.Black, Modifier.weight(1f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }
                        }
                        BigCircleToggle(Icons.Rounded.NotificationsOff, focusEnabled, VetroPalette.IosRed, Color.White, Modifier.weight(1f), onToggleFocus)
                        BigCircleToggle(Icons.Rounded.Calculate, false, VetroPalette.IosOrange, Color.White, Modifier.weight(1f)) {
                            onDismiss(); onOpenCalculator()
                        }
                        BigCircleToggle(Icons.Rounded.Settings, false, VetroPalette.IosBlue, Color.White, Modifier.weight(1f)) {
                            onDismiss(); onOpenSettings()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CcCircle(icon: ImageVector, active: Boolean, activeBg: Color, activeTint: Color, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    val bg by animateColorAsState(if (active) activeBg else Color(0x2CFFFFFF), tween(160), label = "ccBg")
    val tint by animateColorAsState(if (active) activeTint else Color.White, tween(160), label = "ccTint")
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, Color(if (active) 0x55FFFFFF else 0x33FFFFFF), CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiniDot(icon: ImageVector, active: Boolean, activeBg: Color, activeTint: Color, onClick: () -> Unit, onLongClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (active) activeBg else Color(0x2EFFFFFF))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) activeTint else Color.White, modifier = Modifier.size(14.dp))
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
            .height(72.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x66FFFFFF), Color(0x18FFFFFF), Color(0x44FFFFFF))
                ),
                shape = CircleShape
            )
            .iosBounceClick(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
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
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0x661C1C22))
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x66FFFFFF), Color(0x18FFFFFF), Color(0x44FFFFFF))
                ),
                shape = RoundedCornerShape(32.dp)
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
            modifier = Modifier.padding(bottom = 18.dp).size(24.dp)
        )
    }
}

fun toggleRealTorch(context: Context, enabled: Boolean) {
    runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val camId = cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: cm.cameraIdList.firstOrNull() ?: return
        cm.setTorchMode(camId, enabled)
    }
}
