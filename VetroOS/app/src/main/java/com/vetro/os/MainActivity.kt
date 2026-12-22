package com.vetro.os

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.apps.CalculatorApp
import com.vetro.os.apps.NotesApp
import com.vetro.os.apps.TimerApp
import com.vetro.os.controlcenter.ControlCenterOverlay
import com.vetro.os.controlcenter.applyMediaVolume
import com.vetro.os.controlcenter.applyWindowBrightness
import com.vetro.os.design.LiquidGlassConfig
import com.vetro.os.design.LiquidGlassTabBar
import com.vetro.os.design.LiquidTabItem
import com.vetro.os.design.ProvideLiquidGlass
import com.vetro.os.design.VetroWallpapers
import com.vetro.os.island.DynamicIsland
import com.vetro.os.island.IslandBridge
import com.vetro.os.island.IslandMode
import com.vetro.os.launcher.HomeScreen
import com.vetro.os.launcher.VetroAppRoute
import com.vetro.os.launcher.loadDeviceApps
import com.vetro.os.lockscreen.LockScreen
import com.vetro.os.settings.SettingsScreen
import com.vetro.os.workspace.MultitaskWorkspace
import com.vetro.os.workspace.NotificationsWorkspace
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VetroOSRoot(this)
        }
    }
}

@Composable
fun VetroOSRoot(activity: Activity) {
    val context = LocalContext.current
    val deviceApps = remember { loadDeviceApps(context) }

    var glassConfig by remember { mutableStateOf(LiquidGlassConfig()) }
    var currentRoute by remember { mutableStateOf(VetroAppRoute.HOME) }
    var showControlCenter by remember { mutableStateOf(false) }
    var selectedWallpaperIndex by remember { mutableIntStateOf(0) }

    var wifiEnabled by remember { mutableStateOf(true) }
    var bluetoothEnabled by remember { mutableStateOf(true) }
    var airplaneEnabled by remember { mutableStateOf(false) }
    var cellularEnabled by remember { mutableStateOf(true) }
    var focusEnabled by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var rotationLocked by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0.8f) }
    var volume by remember { mutableFloatStateOf(0.6f) }
    var standByEnabled by remember { mutableStateOf(true) }
    var islandAlwaysOn by remember { mutableStateOf(true) }

    var isPlaying by remember { mutableStateOf(true) }
    var islandExpanded by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    val notification by IslandBridge.latestNotification.collectAsState()
    val inbox by IslandBridge.inbox.collectAsState()

    var currentTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var currentDate by remember { mutableStateOf(SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())) }
    var batteryPercent by remember { mutableIntStateOf(88) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            currentDate = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) batteryPercent = (level * 100f / scale).toInt()
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            delay(5000)
        }
    }

    LaunchedEffect(timerRunning, timerSecondsLeft) {
        if (timerRunning && timerSecondsLeft > 0) {
            delay(1000)
            timerSecondsLeft -= 1
            if (timerSecondsLeft == 0) timerRunning = false
        }
    }

    val islandMode = when {
        notification != null -> IslandMode.NOTIFICATION
        timerRunning && timerSecondsLeft > 0 -> IslandMode.TIMER
        isCharging -> IslandMode.CHARGING
        isPlaying -> IslandMode.MEDIA
        else -> IslandMode.IDLE
    }

    val navTabs = remember {
        listOf(
            LiquidTabItem("Home", Icons.Rounded.Home),
            LiquidTabItem("Multitask", Icons.Rounded.GridView),
            LiquidTabItem("Alerts", Icons.Rounded.Notifications),
            LiquidTabItem("Settings", Icons.Rounded.Settings)
        )
    }

    val navIndex = when (currentRoute) {
        VetroAppRoute.HOME -> 0
        VetroAppRoute.MULTITASK -> 1
        VetroAppRoute.NOTIFICATIONS -> 2
        VetroAppRoute.SETTINGS -> 3
        else -> -1
    }

    val wallpaperColors = VetroWallpapers.presets[selectedWallpaperIndex].second

    ProvideLiquidGlass(glassConfig) {
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(wallpaperColors))) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                        (fadeOut(tween(170)) + scaleOut(targetScale = 1.04f, animationSpec = tween(170)))
                },
                label = "routeTransition"
            ) { route ->
                when (route) {
                    VetroAppRoute.HOME -> HomeScreen(
                        deviceApps = deviceApps,
                        onOpenRoute = { currentRoute = it },
                        onOpenControlCenter = { showControlCenter = true },
                        currentTime = currentTime,
                        currentDate = currentDate
                    )
                    VetroAppRoute.MULTITASK -> MultitaskWorkspace(deviceApps = deviceApps)
                    VetroAppRoute.NOTIFICATIONS -> NotificationsWorkspace(
                        items = inbox,
                        onRemove = { IslandBridge.removeFromInbox(it) },
                        onClearAll = { IslandBridge.clearAll() }
                    )
                    VetroAppRoute.SETTINGS -> SettingsScreen(
                        glassConfig = glassConfig,
                        onUpdateGlass = { glassConfig = it },
                        selectedWallpaperIndex = selectedWallpaperIndex,
                        onSelectWallpaper = { selectedWallpaperIndex = it },
                        standByEnabled = standByEnabled,
                        onToggleStandBy = { standByEnabled = it },
                        islandAlwaysOn = islandAlwaysOn,
                        onToggleIslandAlwaysOn = { islandAlwaysOn = it }
                    )
                    VetroAppRoute.CALCULATOR -> CalculatorApp(onBack = { currentRoute = VetroAppRoute.HOME })
                    VetroAppRoute.TIMER -> TimerApp(
                        secondsLeft = timerSecondsLeft,
                        running = timerRunning,
                        onStart = { timerSecondsLeft = it; timerRunning = true },
                        onPause = { timerRunning = false },
                        onReset = { timerRunning = false; timerSecondsLeft = 0 },
                        onBack = { currentRoute = VetroAppRoute.HOME }
                    )
                    VetroAppRoute.NOTES -> NotesApp(onBack = { currentRoute = VetroAppRoute.HOME })
                    VetroAppRoute.LOCK_SCREEN -> LockScreen(
                        currentTime = currentTime,
                        currentDate = currentDate,
                        batteryPercent = batteryPercent,
                        standByEnabled = standByEnabled,
                        onUnlock = { currentRoute = VetroAppRoute.HOME }
                    )
                    VetroAppRoute.CONTROL_CENTER -> {
                        showControlCenter = true
                        currentRoute = VetroAppRoute.HOME
                    }
                }
            }

            if (navIndex >= 0 && !showControlCenter) {
                LiquidGlassTabBar(
                    tabs = navTabs,
                    selectedIndex = navIndex,
                    onSelect = { idx ->
                        currentRoute = when (idx) {
                            0 -> VetroAppRoute.HOME
                            1 -> VetroAppRoute.MULTITASK
                            2 -> VetroAppRoute.NOTIFICATIONS
                            else -> VetroAppRoute.SETTINGS
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                )
            }

            AnimatedVisibility(visible = showControlCenter, enter = fadeIn(tween(200)) + scaleIn(initialScale = 1.04f), exit = fadeOut(tween(160)) + scaleOut(targetScale = 1.04f)) {
                ControlCenterOverlay(
                    wifiEnabled = wifiEnabled,
                    bluetoothEnabled = bluetoothEnabled,
                    airplaneEnabled = airplaneEnabled,
                    cellularEnabled = cellularEnabled,
                    focusEnabled = focusEnabled,
                    torchEnabled = torchEnabled,
                    rotationLocked = rotationLocked,
                    brightness = brightness,
                    volume = volume,
                    isPlaying = isPlaying,
                    trackTitle = "Midnight Glass",
                    onToggleWifi = { wifiEnabled = !wifiEnabled },
                    onToggleBluetooth = { bluetoothEnabled = !bluetoothEnabled },
                    onToggleAirplane = { airplaneEnabled = !airplaneEnabled },
                    onToggleCellular = { cellularEnabled = !cellularEnabled },
                    onToggleFocus = { focusEnabled = !focusEnabled },
                    onToggleTorch = { torchEnabled = !torchEnabled },
                    onToggleRotation = { rotationLocked = !rotationLocked },
                    onBrightnessChange = { brightness = it; applyWindowBrightness(activity, it) },
                    onVolumeChange = { volume = it; applyMediaVolume(context, it) },
                    onTogglePlay = { isPlaying = !isPlaying },
                    onOpenTimer = { showControlCenter = false; currentRoute = VetroAppRoute.TIMER },
                    onOpenCalculator = { showControlCenter = false; currentRoute = VetroAppRoute.CALCULATOR },
                    onDismiss = { showControlCenter = false }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 20.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(currentTime, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                if (islandAlwaysOn || islandMode != IslandMode.IDLE) {
                    DynamicIsland(
                        mode = islandMode,
                        expanded = islandExpanded,
                        isPlaying = isPlaying,
                        trackTitle = "Midnight Glass",
                        artist = "Vetro Audio",
                        timerSecondsLeft = timerSecondsLeft,
                        batteryPercent = batteryPercent,
                        notification = notification,
                        onToggleExpand = { islandExpanded = !islandExpanded },
                        onTogglePlay = { isPlaying = !isPlaying },
                        onDismissNotification = { IslandBridge.clearBanner(); islandExpanded = false }
                    )
                }

                Row(
                    modifier = Modifier.clickable { showControlCenter = !showControlCenter },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Icon(Icons.Rounded.Wifi, null, tint = if (wifiEnabled) Color.White else Color(0x55FFFFFF), modifier = Modifier.size(16.dp))
                    Icon(Icons.Rounded.BatteryStd, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
