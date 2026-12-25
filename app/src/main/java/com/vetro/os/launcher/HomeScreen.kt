package com.vetro.os.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import com.vetro.os.design.GlisseSurface
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.DeleteOutline
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.IconGlassStyle
import com.vetro.os.design.IosIconSquircle
import com.vetro.os.design.LocalLiquidGlass
import com.vetro.os.design.VetroIconPack
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.design.iosScrollEdgeEffect
import com.vetro.os.design.liquidGlass
import com.vetro.os.settings.VetroPrefs
import com.vetro.os.yume.YumeClient
import com.vetro.os.yume.YumeMsg
import com.vetro.os.yume.YumePrefs
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

enum class AppSortMode(val label: String) {
    AZ("A–Z"),
    ZA("Z–A"),
    LATEST("Latest")
}

enum class VetroAppRoute {
    HOME, MULTITASK, NOTIFICATIONS, SETTINGS, CALCULATOR, TIMER, NOTES, CONTROL_CENTER, LOCK_SCREEN, YUME
}

data class VetroAppItem(
    val name: String,
    val icon: ImageVector,
    val bgColor: Color,
    val category: String,
    val route: VetroAppRoute
)

val coreVetroApps = listOf(
    VetroAppItem("Yume", Icons.Rounded.AutoAwesome, Color(0xFFAF52DE), "Productivity", VetroAppRoute.YUME),
    VetroAppItem("Vetro Settings", Icons.Rounded.AutoAwesome, Color(0xFF0091FF), "System", VetroAppRoute.SETTINGS),
    VetroAppItem("Control", Icons.Rounded.Tune, Color(0xFF007AFF), "System", VetroAppRoute.CONTROL_CENTER),
    VetroAppItem("Lock", Icons.Rounded.Lock, Color(0xFF5856D6), "System", VetroAppRoute.LOCK_SCREEN),
    VetroAppItem("Calculator", Icons.Rounded.Calculate, Color(0xFFFF9500), "Utilities", VetroAppRoute.CALCULATOR),
    VetroAppItem("Timer", Icons.Rounded.Timer, Color(0xFFFF9500), "Utilities", VetroAppRoute.TIMER),
    VetroAppItem("Notes", Icons.Rounded.Notes, Color(0xFFFFCC00), "Productivity", VetroAppRoute.NOTES)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    onOpenRoute: (VetroAppRoute) -> Unit,
    onOpenControlCenter: () -> Unit,
    onSpotlightOpenChange: (Boolean) -> Unit = {},
    currentTime: String,
    currentDate: String,
    batteryPercent: Int = 100,
    homeResetSignal: Int = 0,
    unreadCounts: Map<String, Int> = emptyMap(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var jiggleMode by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(runCatching { AppSortMode.valueOf(VetroPrefs.loadSortMode(context)) }.getOrDefault(AppSortMode.AZ)) }
    var hiddenPackages by remember { mutableStateOf(VetroPrefs.loadHiddenPackages(context)) }
    val visibleSortedApps = remember(deviceApps, sortMode, hiddenPackages) {
        val filtered = deviceApps.filterNot { it.packageName in hiddenPackages }
        when (sortMode) {
            AppSortMode.AZ -> filtered.sortedBy { it.label.lowercase() }
            AppSortMode.ZA -> filtered.sortedByDescending { it.label.lowercase() }
            AppSortMode.LATEST -> filtered.sortedByDescending { it.installTimeMs }
        }
    }
    val page0Capacity = (16 - coreVetroApps.size).coerceAtLeast(0)
    val extraPages = remember(visibleSortedApps, page0Capacity) {
        val rest = visibleSortedApps.drop(page0Capacity)
        if (rest.isEmpty()) emptyList() else rest.chunked(20)
    }
    val totalPages = 1 + extraPages.size
    val pagerState = rememberPagerState(pageCount = { totalPages })
    var showSpotlight by remember { mutableStateOf(false) }
    var spotlightQuery by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf(false) }
    var customDockPkgs by remember { mutableStateOf(VetroPrefs.loadDockPackages(context)) }
    var editingDockSlot by remember { mutableStateOf<Int?>(null) }
    val dockApps = remember(deviceApps, customDockPkgs) {
        val pinned = customDockPkgs.mapNotNull { pkg -> deviceApps.firstOrNull { it.packageName == pkg } }.toMutableList()
        if (pinned.size < 4) {
            val groups = listOf(
                listOf("dialer", "phone", "telecom"),
                listOf("messages", "messaging", "mms", "sms"),
                listOf("chrome", "browser", "safari", "firefox"),
                listOf("camera")
            )
            for (kws in groups) {
                if (pinned.size >= 4) break
                val match = deviceApps.firstOrNull { app ->
                    val l = app.label.lowercase()
                    val p = app.packageName.lowercase()
                    app !in pinned && !l.contains("remote") && kws.any { kw -> l == kw || l.contains(kw) || p.contains(".$kw") }
                }
                if (match != null) pinned.add(match)
            }
            deviceApps.filter { it !in pinned && !it.label.lowercase().contains("remote") }.take(4 - pinned.size).forEach { pinned.add(it) }
        }
        pinned.take(4)
    }

    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(sortMode) { VetroPrefs.saveSortMode(context, sortMode.name) }
    LaunchedEffect(hiddenPackages) { VetroPrefs.saveHiddenPackages(context, hiddenPackages) }
    LaunchedEffect(showSpotlight) { onSpotlightOpenChange(showSpotlight) }
    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) {
            showSpotlight = false
            spotlightQuery = ""
            jiggleMode = false
            if (pagerState.currentPage != 0) pagerState.animateScrollToPage(0)
        }
    }
    val entranceScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(1),
        label = "homeEntranceScale"
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(80),
        label = "homeEntranceAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = entranceScale
                scaleY = entranceScale
                alpha = entranceAlpha
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount > 24f) {
                        if (change.position.x > size.width * 0.58f) onOpenControlCenter()
                        else showSpotlight = true
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                if (page == 0) {
                    HomePrimaryPage(
                        coreApps = coreVetroApps,
                        deviceApps = visibleSortedApps.take(page0Capacity),
                        useCustomIconPack = useCustomIconPack,
                        unreadCounts = unreadCounts,
                        jiggleMode = jiggleMode,
                        sortMode = sortMode,
                        onCycleSort = {
                            sortMode = when (sortMode) {
                                AppSortMode.AZ -> AppSortMode.ZA
                                AppSortMode.ZA -> AppSortMode.LATEST
                                AppSortMode.LATEST -> AppSortMode.AZ
                            }
                        },
                        currentTime = currentTime,
                        currentDate = currentDate,
                        batteryPercent = batteryPercent,
                        onCoreClick = { app ->
                            if (!jiggleMode) {
                                if (app.route == VetroAppRoute.CONTROL_CENTER) onOpenControlCenter()
                                else onOpenRoute(app.route)
                            }
                        },
                        onDeviceAppClick = { app -> if (!jiggleMode) launchDeviceApp(context, app.packageName, hostView) },
                        onHideApp = { pkg -> hiddenPackages = hiddenPackages + pkg },
                        onToggleJiggle = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); jiggleMode = !jiggleMode }
                    )
                } else {
                    val pageApps = extraPages.getOrElse(page - 1) { emptyList() }
                    ClassicHomeAppsPage(
                        deviceApps = pageApps,
                        useCustomIconPack = useCustomIconPack,
                        unreadCounts = unreadCounts,
                        jiggleMode = jiggleMode,
                        onDeviceAppClick = { app -> if (!jiggleMode) launchDeviceApp(context, app.packageName, hostView) },
                        onHideApp = { pkg -> hiddenPackages = hiddenPackages + pkg },
                        onToggleJiggle = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); jiggleMode = !jiggleMode }
                    )
                }
                }
            }

            if (jiggleMode) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .liquidGlass(RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL)
                        .iosBounceClick { jiggleMode = false }
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text("Done", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Morphing page indicator dots + compact Search capsule
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .liquidGlass(RoundedCornerShape(999.dp), style = GlassComponentStyle.CLEAR)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                repeat(totalPages) { index ->
                    val active = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 18.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium),
                        label = "dot$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = if (active) 0.95f else 0.38f))
                            .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .liquidGlass(RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL)
                    .iosBounceClick { showSpotlight = true }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(13.dp))
                Text("Search", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            // Sleek compact iOS 27 Liquid Glass App Dock (NO text labels, smart app matching)

            GlassSurface(
                shape = RoundedCornerShape(28.dp),
                style = GlassComponentStyle.DOCK,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEachIndexed { slotIdx, app ->
                        RealAppSquircle(
                            app = app,
                            useCustomIconPack = useCustomIconPack,
                            jiggle = jiggleMode,
                            showLabel = false,
                            badgeCount = unreadCounts[app.packageName] ?: 0,
                            iconSizeDp = 50,
                            onClick = { launchDeviceApp(context, app.packageName, hostView) },
                            onLongClick = { editingDockSlot = slotIdx }
                        )
                    }
                    AppSquircle(
                        label = "Yume",
                        icon = Icons.Rounded.AutoAwesome,
                        bgColor = Color(0xFF9B5DE5),
                        iconTint = Color.White,
                        jiggle = jiggleMode,
                        onClick = { onOpenRoute(VetroAppRoute.YUME) },
                        onLongClick = { jiggleMode = true },
                        showLabel = false,
                        iconSizeDp = 50
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSpotlight,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.95f, animationSpec = spring(dampingRatio = 0.72f)) + slideInVertically { -it / 6 },
            exit = fadeOut(tween(140)) + slideOutVertically { -it / 6 }
        ) {
            SpotlightOverlay(
                query = spotlightQuery,
                onQueryChange = { spotlightQuery = it },
                coreApps = coreVetroApps,
                deviceApps = deviceApps,
                useCustomIconPack = useCustomIconPack,
                onSelectCore = {
                    showSpotlight = false; spotlightQuery = ""
                    if (it.route == VetroAppRoute.CONTROL_CENTER) onOpenControlCenter() else onOpenRoute(it.route)
                },
                onSelectDevice = {
                    showSpotlight = false; spotlightQuery = ""
                    launchDeviceApp(context, it.packageName, hostView)
                },
                onClose = { showSpotlight = false; spotlightQuery = "" }
            )
        }

        val activeSlot = editingDockSlot
        if (activeSlot != null) {
            AlertDialog(
                onDismissRequest = { editingDockSlot = null },
                containerColor = Color(0xFF1A1B22),
                title = { Text("Pin App to Dock Slot ${activeSlot + 1}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                text = {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(visibleSortedApps, key = { "dp_${it.packageName}" }) { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val updated = dockApps.map { it.packageName }.toMutableList()
                                        while (updated.size <= activeSlot) updated.add(candidate.packageName)
                                        updated[activeSlot] = candidate.packageName
                                        customDockPkgs = updated
                                        VetroPrefs.saveDockPackages(context, updated)
                                        editingDockSlot = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(candidate.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { editingDockSlot = null }) {
                        Text("Close", color = VetroPalette.IosBlue)
                    }
                }
            )
        }
    }
}

@Composable
private fun HomePrimaryPage(
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    unreadCounts: Map<String, Int> = emptyMap(),
    jiggleMode: Boolean,
    sortMode: AppSortMode,
    onCycleSort: () -> Unit,
    currentTime: String,
    currentDate: String,
    batteryPercent: Int,
    onCoreClick: (VetroAppItem) -> Unit,
    onDeviceAppClick: (DeviceAppInfo) -> Unit,
    onHideApp: (String) -> Unit,
    onToggleJiggle: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassSurface(modifier = Modifier.fillMaxWidth().height(98.dp), shape = RoundedCornerShape(26.dp), style = GlassComponentStyle.WIDGET_GLASS) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(currentDate.uppercase(), color = VetroPalette.IosRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(currentTime, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
                    Text("VetroOS 32.0 • Glisse Liquid Glass", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.CLEAR) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val batTint = when {
                                    batteryPercent >= 60 -> VetroPalette.IosGreen
                                    batteryPercent >= 25 -> VetroPalette.IosOrange
                                    else -> VetroPalette.IosRed
                                }
                                Icon(Icons.Rounded.BatteryStd, null, tint = batTint, modifier = Modifier.size(13.dp))
                                Text("$batteryPercent%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("HOME", color = VetroPalette.LabelSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                    }
                    // Quick One UI / HyperOS-style Sort pill in Liquid Glass
                    GlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        style = GlassComponentStyle.CLEAR,
                        modifier = Modifier.iosBounceClick(onCycleSort)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SortByAlpha, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text(sortMode.label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            items(coreApps, key = { "core_${it.name}" }) { app ->
                AppSquircle(app.name, app.icon, app.bgColor, Color.White, jiggleMode, { onCoreClick(app) }, onToggleJiggle)
            }
            items(deviceApps, key = { it.packageName }) { app ->
                RealAppSquircle(
                    app = app,
                    useCustomIconPack = useCustomIconPack,
                    jiggle = jiggleMode,
                    onClick = { onDeviceAppClick(app) },
                    onLongClick = onToggleJiggle,
                    onHide = { onHideApp(app.packageName) },
                    badgeCount = unreadCounts[app.packageName] ?: 0
                )
            }
        }
    }
}

@Composable
private fun ClassicHomeAppsPage(
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    unreadCounts: Map<String, Int> = emptyMap(),
    jiggleMode: Boolean,
    onDeviceAppClick: (DeviceAppInfo) -> Unit,
    onHideApp: (String) -> Unit,
    onToggleJiggle: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        deviceApps.chunked(4).forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowApps.forEach { app ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        RealAppSquircle(
                            app = app,
                            useCustomIconPack = useCustomIconPack,
                            jiggle = jiggleMode,
                            onClick = { onDeviceAppClick(app) },
                            onLongClick = onToggleJiggle,
                            onHide = { onHideApp(app.packageName) },
                            badgeCount = unreadCounts[app.packageName] ?: 0
                        )
                    }
                }
                repeat((4 - rowApps.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppSquircle(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    jiggle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    showLabel: Boolean = true,
    iconSizeDp: Int = 58
) {
    val cfg = LocalLiquidGlass.current
    // PERF FIX: Only run jiggle animation when jiggle mode is actually active!
    val angle = if (jiggle) {
        val transition = rememberInfiniteTransition(label = "jiggle")
        val a by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rot")
        a
    } else 0f

    val iconMod = when (cfg.iconStyle) {
        IconGlassStyle.DARK -> Modifier.size(iconSizeDp.dp).liquidGlass(IosIconSquircle, darkBase = true, elevation = 4.dp, style = GlassComponentStyle.REGULAR_SMALL)
        IconGlassStyle.CLEAR -> Modifier.size(iconSizeDp.dp).liquidGlass(IosIconSquircle, darkBase = false, style = GlassComponentStyle.CLEAR)
        IconGlassStyle.TINTED -> Modifier.size(iconSizeDp.dp).liquidGlass(IosIconSquircle, darkBase = true, style = GlassComponentStyle.REGULAR_SMALL)
        IconGlassStyle.CLASSIC -> Modifier.size(iconSizeDp.dp).clip(IosIconSquircle).background(bgColor)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .then(if (showLabel) Modifier.fillMaxWidth() else Modifier)
            .graphicsLayer { rotationZ = angle }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(modifier = iconMod, contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = when (cfg.iconStyle) { IconGlassStyle.DARK -> bgColor; IconGlassStyle.TINTED -> VetroPalette.IosTeal; else -> iconTint }, modifier = Modifier.size((iconSizeDp / 2).dp))
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().height(16.dp),
                style = TextStyle(shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1.5f), blurRadius = 4f))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RealAppSquircle(
    app: DeviceAppInfo,
    useCustomIconPack: Boolean,
    jiggle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHide: (() -> Unit)? = null,
    showLabel: Boolean = true,
    iconSizeDp: Int = 58,
    badgeCount: Int = 0
) {
    val context = LocalContext.current
    val cfg = LocalLiquidGlass.current
    var showMenu by remember { mutableStateOf(false) }

    val packSpec = if (!useCustomIconPack) remember(app.packageName, app.label) { VetroIconPack.resolve(app.label, app.packageName) } else null
    if (!useCustomIconPack && packSpec != null && cfg.iconPackPackage == null) {
        AppSquircle(app.label, packSpec.icon, packSpec.backgroundColor, packSpec.tint, jiggle, onClick, { showMenu = true }, showLabel, iconSizeDp)
        return
    }

    // PERF FIX: Zero idle infinite animations during normal 120Hz scrolling!
    val angle = if (jiggle) {
        val transition = rememberInfiniteTransition(label = "jiggleReal")
        val a by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rotReal")
        a
    } else 0f

    val colorFilter = remember(cfg.iconStyle) {
        when (cfg.iconStyle) {
            IconGlassStyle.CLEAR -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.2f) })
            IconGlassStyle.TINTED -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            else -> null
        }
    }

    Box(modifier = if (showLabel) Modifier.fillMaxWidth() else Modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = (if (showLabel) Modifier.fillMaxWidth() else Modifier)
                .graphicsLayer { rotationZ = angle }
                .combinedClickable(onClick = { if (jiggle && onHide != null) onHide() else onClick() }, onLongClick = { showMenu = true })
        ) {
            Box(modifier = Modifier.size(iconSizeDp.dp).clip(IosIconSquircle), contentAlignment = Alignment.Center) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (cfg.iconStyle == IconGlassStyle.CLEAR) 0.78f else 1f }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Apps, app.label, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(app.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, style = TextStyle(shadow = Shadow(color = Color(0xAA000000), offset = Offset(0f, 1.5f), blurRadius = 4f)))
            }
        }

        // Red iOS notification badge when unread notifications exist
        if (badgeCount > 0 && !(jiggle && onHide != null)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (showLabel) 4.dp else 0.dp)
                    .size(if (badgeCount > 9) 22.dp else 19.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B30))
                    .border(1.2.dp, Color(0x88000000), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99" else badgeCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Jiggle mode minus badge to hide/remove app from Home in 1 tap
        if (jiggle && onHide != null) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE5E5EA))
                    .clickable { onHide() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Remove, null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }

        // One UI / HyperOS / iOS-style Quick Actions Menu on long-press
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("App Info") },
                leadingIcon = { Icon(Icons.Rounded.Info, null) },
                onClick = {
                    showMenu = false
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")))
                    }
                }
            )
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text("Hide from Home") },
                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                    onClick = { showMenu = false; onHide() }
                )
            }
            DropdownMenuItem(
                text = { Text("Uninstall") },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = VetroPalette.IosRed) },
                onClick = {
                    showMenu = false
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")))
                    }
                }
            )
            DropdownMenuItem(
                text = { Text("Edit Home Screen") },
                leadingIcon = { Icon(Icons.Rounded.Apps, null) },
                onClick = { showMenu = false; onLongClick() }
            )
        }
    }
}

@Composable
private fun SpotlightOverlay(
    query: String,
    onQueryChange: (String) -> Unit,
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    onSelectCore: (VetroAppItem) -> Unit,
    onSelectDevice: (DeviceAppInfo) -> Unit,
    onClose: () -> Unit
) {
    val coreHits = remember(query, coreApps) {
        if (query.isBlank()) coreApps else coreApps.filter { it.name.contains(query, true) || it.category.contains(query, true) }
    }
    val devHits = remember(query, deviceApps) {
        if (query.isBlank()) deviceApps.take(24) else deviceApps.filter { it.label.contains(query, true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF206070B))
            .clickable { onClose() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().clickable(enabled = false) {},
            verticalArrangement = Arrangement.Bottom
        ) {
            if (query.isNotBlank() || coreHits.isNotEmpty() || devHits.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(coreApps, key = { "qa_${it.name}" }) { app ->
                            GlassSurface(
                                shape = RoundedCornerShape(999.dp),
                                style = GlassComponentStyle.CLEAR,
                                modifier = Modifier.iosBounceClick { onSelectCore(app) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(app.icon, null, tint = app.bgColor, modifier = Modifier.size(14.dp))
                                    Text(app.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    if (query.isNotBlank()) {
                        val spotCtx = LocalContext.current
                        val spotScope = rememberCoroutineScope()
                        var yumeReply by remember(query) { mutableStateOf<String?>(null) }
                        var yumeBusy by remember(query) { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xCC14161E))
                                .border(0.8.dp, Color(0x38FFFFFF), RoundedCornerShape(18.dp))
                                .clickable(enabled = !yumeBusy) {
                                    yumeBusy = true
                                    spotScope.launch {
                                        yumeReply = runCatching {
                                            YumeClient.chat(
                                                serverUrl = YumePrefs.serverUrl(spotCtx),
                                                apiKey = YumePrefs.apiKey(spotCtx),
                                                history = listOf(YumeMsg("user", query)),
                                                provider = YumePrefs.provider(spotCtx)
                                            )
                                        }.getOrElse { "Yume server is waking up — tap Yume app to retry." }
                                        yumeBusy = false
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFBF5AF2), modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (yumeBusy) "Yume AI is thinking…" else "Ask Yume AI: \"$query\"",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (yumeReply != null) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = yumeReply!!,
                                        color = Color(0xDDFFFFFF),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Applications", color = Color(0x99EBEBF5), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${coreHits.size + devHits.size} found", color = Color(0x77EBEBF5), fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xE813151B))
                            .border(0.9.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(coreHits, key = { "sc_${it.name}" }) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectCore(app) }.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(36.dp).clip(IosIconSquircle).background(Color(0xFF23252E)), contentAlignment = Alignment.Center) {
                                        Icon(app.icon, null, tint = app.bgColor, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(app.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            items(devHits, key = { "sd_${it.packageName}" }) { app ->
                                val spec = if (!useCustomIconPack) VetroIconPack.resolve(app.label, app.packageName) else null
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectDevice(app) }.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(IosIconSquircle).background(Color(0xFF23252E)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (spec != null) Icon(spec.icon, null, tint = spec.backgroundColor, modifier = Modifier.size(20.dp))
                                        else if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(app.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-docked Search Bar matching 1000300686 / 1000300689 / 1000300692
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search", color = Color(0x99EBEBF5)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White) },
                trailingIcon = {
                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.clickable {
                        if (query.isNotEmpty()) onQueryChange("") else onClose()
                    })
                },
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF1C1C1E),
                    unfocusedContainerColor = Color(0xFF1C1C1E),
                    focusedBorderColor = Color(0x55FFFFFF),
                    unfocusedBorderColor = Color(0x2EFFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}
