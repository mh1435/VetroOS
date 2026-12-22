package com.vetro.os.controlcenter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette

fun applyWindowBrightness(activity: Activity?, level: Float) {
    val win = activity?.window ?: return
    val lp = win.attributes
    lp.screenBrightness = level.coerceIn(0.05f, 1f)
    win.attributes = lp
}

fun applyMediaVolume(context: Context, level: Float) {
    try {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, (level.coerceIn(0f, 1f) * max).toInt(), 0)
    } catch (_: Exception) {
    }
}

fun toggleRealTorch(context: Context, enable: Boolean) {
    try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull() ?: return
        cm.setTorchMode(id, enable)
    } catch (_: Exception) {
    }
}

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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC2070A13))
            .clickable { onDismiss() }
            .padding(horizontal = 18.dp, vertical = 54.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {},
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Control Center", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x3AFFFFFF))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassSurface(modifier = Modifier.weight(1f).height(164.dp), shape = RoundedCornerShape(30.dp), tintColor = Color(0x36FFFFFF)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ToggleCircle(Icons.Rounded.AirplanemodeActive, airplaneEnabled, VetroPalette.IosOrange) {
                                onToggleAirplane()
                                runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) }
                            }
                            ToggleCircle(Icons.Rounded.CellTower, cellularEnabled, VetroPalette.IosGreen) {
                                onToggleCellular()
                                runCatching { context.startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ToggleCircle(Icons.Rounded.Wifi, wifiEnabled, VetroPalette.IosBlue) {
                                onToggleWifi()
                                runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                            }
                            ToggleCircle(Icons.Rounded.Bluetooth, bluetoothEnabled, VetroPalette.IosBlue) {
                                onToggleBluetooth()
                                runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                            }
                        }
                    }
                }

                GlassSurface(modifier = Modifier.weight(1f).height(164.dp), shape = RoundedCornerShape(30.dp), tintColor = Color(0x36FFFFFF)) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("NOW PLAYING", color = VetroPalette.LabelSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text(trackTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FFFFFF))
                                .clickable { onTogglePlay() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        SquareTile(Icons.Rounded.ScreenRotation, rotationLocked, VetroPalette.IosRed, Modifier.weight(1f), onToggleRotation)
                        SquareTile(Icons.Rounded.Cast, false, VetroPalette.IosBlue, Modifier.weight(1f)) {
                            runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS)) }
                        }
                    }
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth().height(74.dp).clickable { onToggleFocus() },
                        shape = RoundedCornerShape(26.dp),
                        tintColor = if (focusEnabled) Color(0xE0FFFFFF) else Color(0x36FFFFFF)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (focusEnabled) VetroPalette.IosPurple else Color(0x33FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.DarkMode, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = if (focusEnabled) "Do Not Disturb" else "Focus",
                                color = if (focusEnabled) Color.Black else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).height(164.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    VerticalGlassSlider(value = brightness, icon = Icons.Rounded.BrightnessHigh, onValueChange = onBrightnessChange, modifier = Modifier.weight(1f))
                    VerticalGlassSlider(value = volume, icon = Icons.Rounded.VolumeUp, onValueChange = onVolumeChange, modifier = Modifier.weight(1f))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SquareTile(Icons.Rounded.FlashlightOn, torchEnabled, VetroPalette.IosBlue, Modifier.weight(1f)) {
                    onToggleTorch()
                    toggleRealTorch(context, !torchEnabled)
                }
                SquareTile(Icons.Rounded.Timer, false, VetroPalette.IosOrange, Modifier.weight(1f), onOpenTimer)
                SquareTile(Icons.Rounded.Calculate, false, VetroPalette.IosOrange, Modifier.weight(1f), onOpenCalculator)
                SquareTile(Icons.Rounded.CameraAlt, false, VetroPalette.IosTeal, Modifier.weight(1f)) {
                    runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA")) }
                }
            }
        }
    }
}

@Composable
private fun ToggleCircle(icon: ImageVector, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color(0x36FFFFFF))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun SquareTile(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassSurface(
        modifier = modifier.height(74.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        tintColor = if (active) Color(0xE8FFFFFF) else Color(0x36FFFFFF)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (active) activeColor else Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun VerticalGlassSlider(
    value: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    val delta = -dragAmount / size.height.toFloat()
                    onValueChange((value + delta).coerceIn(0f, 1f))
                }
            },
        shape = RoundedCornerShape(28.dp),
        tintColor = Color(0x36FFFFFF)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(value.coerceIn(0.08f, 1f))
                    .background(Color(0xEAFFFFFF))
            )
            Icon(
                icon,
                null,
                tint = if (value > 0.25f) Color(0xFF1C1C1E) else Color.White,
                modifier = Modifier.padding(bottom = 18.dp).size(24.dp)
            )
        }
    }
}
