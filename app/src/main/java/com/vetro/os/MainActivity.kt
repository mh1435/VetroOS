package com.vetro.os

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.bluetooth.BluetoothManager
import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vetro.os.apps.CalculatorApp
import com.vetro.os.apps.NotesApp
import com.vetro.os.apps.TimerApp
import com.vetro.os.controlcenter.ControlCenterOverlay
import com.vetro.os.drop.VetroDropOverlay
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
import com.vetro.os.yume.YumeScreen
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.CompositionLocalProvider
import com.vetro.os.design.PressScale
import android.provider.Settings as SystemSettings
import com.vetro.os.launcher.discoverIconPacks
import com.vetro.os.launcher.loadDeviceApps
import com.vetro.os.lockscreen.LockScreen
import com.vetro.os.settings.SettingsScreen
import com.vetro.os.settings.VetroPrefs
import com.vetro.os.workspace.MultitaskWorkspace
import com.vetro.os.workspace.NotificationsWorkspace
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val homeResetCounter = androidx.compose.runtime.mutableIntStateOf(0)
    private val sysSyncTick = androidx.compose.runtime.mutableIntStateOf(0)
    private val pendingShareUri = androidx.compose.runtime.mutableStateOf<android.net.Uri?>(null)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        // Request highest supported display refresh rate (90Hz / 120Hz)
        runCatching {
            val disp = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val maxMode = disp?.supportedModes?.maxByOrNull { it.refreshRate }
            if (maxMode != null) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = maxMode.modeId
                window.attributes = attrs
            }
        }
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.BLUETOOTH_CONNECT), 701)
        }
        applyTransparentSystemBars()
        handleShareIntent(intent)
        setContent {
            VetroOSRoot(this, homeResetCounter.intValue, sysSyncTick.intValue, pendingShareUri.value) { pendingShareUri.value = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_SEND) {
            handleShareIntent(intent)
        } else {
            homeResetCounter.intValue += 1
        }
    }

    override fun onResume() {
        super.onResume()
        applyTransparentSystemBars()
        sysSyncTick.intValue += 1
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val uri = if (android.os.Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
            } else {
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (uri != null) pendingShareUri.value = uri
        }
    }

    private fun applyTransparentSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            show(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        }
    }
}

@Composable
fun VetroOSRoot(
    activity: Activity,
    homeResetSignal: Int = 0,
    sysSyncTick: Int = 0,
    incomingShareUri: android.net.Uri? = null,
    onShareConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val installedIconPacks = remember { discoverIconPacks(context) }
    var selectedIconPackPkg by remember { mutableStateOf<String?>(null) }

    val realPackPkg = selectedIconPackPkg?.takeIf { it != "__VETRO_FLAT__" }
    val useFlatBuiltIn = selectedIconPackPkg == "__VETRO_FLAT__"
    var deviceApps by remember { mutableStateOf<List<com.vetro.os.launcher.DeviceAppInfo>>(emptyList()) }
    LaunchedEffect(realPackPkg) {
        deviceApps = withContext(Dispatchers.IO) {
            loadDeviceApps(context, realPackPkg)
        }
    }

    var glassConfig by remember { mutableStateOf(VetroPrefs.loadGlassConfig(context)) }
    var currentRoute by remember { mutableStateOf(VetroAppRoute.HOME) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showVetroDrop by remember { mutableStateOf(false) }
    var dropInitialUri by remember { mutableStateOf<android.net.Uri?>(null) }
    LaunchedEffect(incomingShareUri) {
        if (incomingShareUri != null) {
            dropInitialUri = incomingShareUri
            showControlCenter = false
            showVetroDrop = true
            onShareConsumed()
        }
    }
    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) {
            showControlCenter = false
            showVetroDrop = false
            currentRoute = VetroAppRoute.HOME
        }
    }
    var spotlightOpen by remember { mutableStateOf(false) }
    var selectedWallpaperIndex by remember { mutableIntStateOf(VetroPrefs.loadWallpaperIndex(context)) }

    var wifiEnabled by remember { mutableStateOf(false) }
    var bluetoothEnabled by remember { mutableStateOf(false) }
    var airplaneEnabled by remember { mutableStateOf(false) }
    var cellularEnabled by remember { mutableStateOf(false) }
    var focusEnabled by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var rotationLocked by remember { mutableStateOf(false) }
    var brightness by remember {
        mutableFloatStateOf(com.vetro.os.controlcenter.readSystemBrightness(context))
    }
    var volume by remember {
        mutableFloatStateOf(com.vetro.os.controlcenter.readSystemMediaVolume(context))
    }
    LaunchedEffect(sysSyncTick, showControlCenter) {
        brightness = com.vetro.os.controlcenter.readSystemBrightness(context)
        volume = com.vetro.os.controlcenter.readSystemMediaVolume(context)
    }
    var standByEnabled by remember { mutableStateOf(VetroPrefs.loadStandBy(context)) }
    var islandAlwaysOn by remember { mutableStateOf(VetroPrefs.loadIslandAlwaysOn(context)) }
    var islandXOffsetDp by remember { mutableFloatStateOf(VetroPrefs.loadIslandX(context)) }
    var islandYOffsetDp by remember { mutableFloatStateOf(VetroPrefs.loadIslandY(context)) }

    var isPlaying by remember { mutableStateOf(false) }
    var islandExpanded by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    val notification by IslandBridge.latestNotification.collectAsState()
    val activeMedia by IslandBridge.activeMedia.collectAsState()
    val inbox by IslandBridge.inbox.collectAsState()
    val unreadCounts by IslandBridge.unreadCounts.collectAsState()

    var currentTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var currentDate by remember { mutableStateOf(SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())) }
    var batteryPercent by remember { mutableIntStateOf(88) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(glassConfig) { VetroPrefs.saveGlassConfig(context, glassConfig) }
    LaunchedEffect(selectedWallpaperIndex) { VetroPrefs.saveWallpaperIndex(context, selectedWallpaperIndex) }
    LaunchedEffect(standByEnabled) { VetroPrefs.saveStandBy(context, standByEnabled) }
    LaunchedEffect(islandAlwaysOn) { VetroPrefs.saveIslandAlwaysOn(context, islandAlwaysOn) }
    LaunchedEffect(islandXOffsetDp) { VetroPrefs.saveIslandX(context, islandXOffsetDp) }
    LaunchedEffect(islandYOffsetDp) { VetroPrefs.saveIslandY(context, islandYOffsetDp) }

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

    // Read real radio state instead of showing hard-coded tile values. Android 10+
    // intentionally blocks ordinary apps from silently toggling Wi-Fi/mobile radios.
    LaunchedEffect(Unit) {
        while (true) {
            wifiEnabled = runCatching {
                @Suppress("DEPRECATION")
                (context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as WifiManager).isWifiEnabled
            }.getOrDefault(false)
            bluetoothEnabled = runCatching {
                val manager = context.getSystemService(android.content.Context.BLUETOOTH_SERVICE) as BluetoothManager
                manager.adapter?.isEnabled == true
            }.getOrDefault(false)
            cellularEnabled = runCatching {
                val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                val network = cm.activeNetwork
                val caps = cm.getNetworkCapabilities(network)
                caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true
            }.getOrDefault(false)
            airplaneEnabled = runCatching {
                android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.AIRPLANE_MODE_ON, 0) == 1
            }.getOrDefault(false)
            focusEnabled = runCatching {
                val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                nm.isNotificationPolicyAccessGranted && nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }.getOrDefault(false)
            delay(2500)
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
        timerRunning && timerSecondsLeft > 0 -> IslandMode.TIMER
        activeMedia != null -> IslandMode.MEDIA
        isCharging -> IslandMode.CHARGING
        notification != null -> IslandMode.NOTIFICATION
        else -> IslandMode.IDLE
    }



    val bgColor = VetroWallpapers.presets.getOrElse(selectedWallpaperIndex) { VetroWallpapers.presets[0] }.second
    val backdropBlur by animateDpAsState(
        targetValue = if (showControlCenter || spotlightOpen) 12.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f),
        label = "realOpticalBlur"
    )
    val homeScale by animateFloatAsState(
        targetValue = if (showControlCenter) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.825f, stiffness = 480f),
        label = "ccScaleBehind"
    )

    BackHandler {
        when {
            showVetroDrop -> showVetroDrop = false
            showControlCenter -> showControlCenter = false
            else -> currentRoute = VetroAppRoute.HOME
        }
    }

    ProvideLiquidGlass(glassConfig.copy(iconPackPackage = realPackPkg)) {
        CompositionLocalProvider(LocalIndication provides PressScale) {
        Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = homeScale
                        scaleY = homeScale
                        alpha = if (backdropBlur > 0.5.dp) 0.6f else 1f
                    }
            ) {
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        (fadeIn(tween(110)) + scaleIn(tween(150), initialScale = 0.97f)) togetherWith fadeOut(tween(75))
                    },
                    label = "routeTransition"
                ) { route ->
                    when (route) {
                        VetroAppRoute.HOME -> HomeScreen(
                            deviceApps = deviceApps,
                            useCustomIconPack = !useFlatBuiltIn,
                            onOpenRoute = { currentRoute = it },
                            onOpenControlCenter = { showControlCenter = true },
                            onSpotlightOpenChange = { spotlightOpen = it },
                            currentTime = currentTime,
                            currentDate = currentDate,
                            batteryPercent = batteryPercent,
                            homeResetSignal = homeResetSignal,
                            unreadCounts = unreadCounts
                        )
                        VetroAppRoute.MULTITASK -> MultitaskWorkspace(deviceApps = deviceApps, onBack = { currentRoute = VetroAppRoute.HOME })
                        VetroAppRoute.YUME -> YumeScreen(onBack = { currentRoute = VetroAppRoute.HOME })
                        VetroAppRoute.NOTIFICATIONS -> NotificationsWorkspace(
                            items = inbox,
                            onRemove = { IslandBridge.removeFromInbox(it) },
                            onClearAll = { IslandBridge.clearAll() },
                            onBack = { currentRoute = VetroAppRoute.HOME }
                        )
                        VetroAppRoute.SETTINGS -> SettingsScreen(
                            glassConfig = glassConfig,
                            onUpdateGlass = { glassConfig = it },
                            selectedWallpaperIndex = selectedWallpaperIndex,
                            onSelectWallpaper = { selectedWallpaperIndex = it },
                            installedIconPacks = installedIconPacks,
                            selectedIconPackPkg = selectedIconPackPkg,
                            onSelectIconPack = { selectedIconPackPkg = it },
                            standByEnabled = standByEnabled,
                            onToggleStandBy = { standByEnabled = it },
                            islandAlwaysOn = islandAlwaysOn,
                            onToggleIslandAlwaysOn = { islandAlwaysOn = it },
                            islandXOffsetDp = islandXOffsetDp,
                            onIslandXOffsetChange = { islandXOffsetDp = it },
                            islandYOffsetDp = islandYOffsetDp,
                            onIslandYOffsetChange = { islandYOffsetDp = it },
                            brightness = brightness,
                            onBrightnessChange = { brightness = it; applyWindowBrightness(activity, it) },
                            volume = volume,
                            onVolumeChange = { volume = it; applyMediaVolume(context, it) },
                            onBack = { currentRoute = VetroAppRoute.HOME }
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
                            latestNotificationTitle = notification?.title,
                            latestNotificationText = notification?.text,
                            onUnlock = { currentRoute = VetroAppRoute.HOME }
                        )
                        VetroAppRoute.CONTROL_CENTER -> {
                            showControlCenter = true
                            currentRoute = VetroAppRoute.HOME
                        }
                    }
                }
            }



            AnimatedVisibility(
                visible = showControlCenter,
                enter = fadeIn(tween(150)) + slideInVertically(animationSpec = tween(190)) { -it / 7 } + scaleIn(initialScale = 1.03f, animationSpec = spring(dampingRatio = 0.825f, stiffness = 460f)),
                exit = fadeOut(tween(110)) + slideOutVertically(animationSpec = tween(130)) { -it / 7 } + scaleOut(targetScale = 1.02f)
            ) {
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
                    trackTitle = activeMedia?.title ?: notification?.title ?: "Not Playing",
                    artist = activeMedia?.artist ?: notification?.text ?: "Tap to control media",
                    activeMedia = activeMedia,
                    onToggleWifi = { openConnectivityPanel(context, "internet") },
                    onToggleBluetooth = { openConnectivityPanel(context, "bluetooth") },
                    onToggleAirplane = { openSystem(context, SystemSettings.ACTION_AIRPLANE_MODE_SETTINGS) },
                    onToggleCellular = { openConnectivityPanel(context, "internet") },
                    onToggleFocus = {
                        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        if (!nm.isNotificationPolicyAccessGranted) {
                            openSystem(context, SystemSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        } else {
                            val next = if (nm.currentInterruptionFilter == android.app.NotificationManager.INTERRUPTION_FILTER_ALL) android.app.NotificationManager.INTERRUPTION_FILTER_NONE else android.app.NotificationManager.INTERRUPTION_FILTER_ALL
                            runCatching { nm.setInterruptionFilter(next); focusEnabled = next != android.app.NotificationManager.INTERRUPTION_FILTER_ALL }
                        }
                    },
                    onToggleTorch = {
                        if (android.os.Build.VERSION.SDK_INT >= 23 && activity.checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            activity.requestPermissions(arrayOf(android.Manifest.permission.CAMERA), 702)
                        } else {
                        val next = !torchEnabled
                        val camera = context.getSystemService(android.content.Context.CAMERA_SERVICE) as CameraManager
                        val cameraId = camera.cameraIdList.firstOrNull { id ->
                            camera.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                        }
                        if (cameraId != null) runCatching { camera.setTorchMode(cameraId, next); torchEnabled = next }
                        }
                    },
                    onToggleRotation = {
                        rotationLocked = !rotationLocked
                        activity.requestedOrientation = if (rotationLocked) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    },
                    onBrightnessChange = { brightness = it; applyWindowBrightness(activity, it) },
                    onVolumeChange = { volume = it; applyMediaVolume(context, it) },
                    onTogglePlay = {
                        val media = activeMedia
                        if (media?.onPlayPause != null) media.onPlayPause.invoke()
                        else {
                            com.vetro.os.controlcenter.dispatchRealMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                            isPlaying = !isPlaying
                        }
                    },
                    onOpenTimer = { showControlCenter = false; currentRoute = VetroAppRoute.TIMER },
                    onOpenCalculator = { showControlCenter = false; currentRoute = VetroAppRoute.CALCULATOR },
                    onOpenSettings = { showControlCenter = false; currentRoute = VetroAppRoute.SETTINGS },
                    onOpenVetroDrop = { showControlCenter = false; showVetroDrop = true },
                    onDismiss = { showControlCenter = false }
                )
            }

            AnimatedVisibility(
                visible = showVetroDrop,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 1.03f, animationSpec = spring(dampingRatio = 0.825f, stiffness = 440f)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.98f)
            ) {
                VetroDropOverlay(initialUri = dropInitialUri, onDismiss = { showVetroDrop = false; dropInitialUri = null })
            }

            if (islandExpanded && !showControlCenter && !showVetroDrop) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { islandExpanded = false }
                )
            }

            // ONLY the Dynamic Island — zero duplicate clock, zero duplicate battery, zero duplicate signal/Wi-Fi!
            if (islandAlwaysOn || currentRoute == VetroAppRoute.LOCK_SCREEN || islandMode != IslandMode.IDLE) {
                DynamicIsland(
                    mode = islandMode,
                    expanded = islandExpanded,
                    isPlaying = isPlaying,
                    trackTitle = notification?.title ?: "Not Playing",
                    artist = notification?.text ?: "Tap to control media",
                    timerSecondsLeft = timerSecondsLeft,
                    batteryPercent = batteryPercent,
                    notification = notification,
                    activeMedia = activeMedia,
                    xOffsetDp = islandXOffsetDp,
                    yOffsetDp = islandYOffsetDp,
                    onToggleExpand = { islandExpanded = !islandExpanded },
                    onTogglePlay = {
                        val media = activeMedia
                        if (media?.onPlayPause != null) media.onPlayPause.invoke()
                        else {
                            com.vetro.os.controlcenter.dispatchRealMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                            isPlaying = !isPlaying
                        }
                    },
                    onDismissNotification = { IslandBridge.clearBanner(); islandExpanded = false },
                    onQuickAction = { action ->
                        islandExpanded = false
                        when (action) {
                            "control" -> showControlCenter = true
                            "settings" -> currentRoute = VetroAppRoute.SETTINGS
                            "lock" -> currentRoute = VetroAppRoute.LOCK_SCREEN
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                )
            }
        }
        }
    }
}

private fun openSystem(context: android.content.Context, action: String) {
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun openConnectivityPanel(context: android.content.Context, kind: String) {
    val action = when (kind) {
        "bluetooth" -> if (android.os.Build.VERSION.SDK_INT >= 29) android.provider.Settings.ACTION_BLUETOOTH_SETTINGS else SystemSettings.ACTION_BLUETOOTH_SETTINGS
        else -> if (android.os.Build.VERSION.SDK_INT >= 29) android.provider.Settings.Panel.ACTION_INTERNET_CONNECTIVITY else SystemSettings.ACTION_WIFI_SETTINGS
    }
    runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { openSystem(context, if (kind == "bluetooth") SystemSettings.ACTION_BLUETOOTH_SETTINGS else SystemSettings.ACTION_WIFI_SETTINGS) }
}
