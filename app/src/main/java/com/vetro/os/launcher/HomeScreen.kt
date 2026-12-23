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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import com.vetro.os.design.liquidGlass

enum class VetroAppRoute {
    HOME, MULTITASK, NOTIFICATIONS, SETTINGS, CALCULATOR, TIMER, NOTES, CONTROL_CENTER, LOCK_SCREEN
}

data class VetroAppItem(
    val name: String,
    val icon: ImageVector,
    val bgColor: Color,
    val category: String,
    val route: VetroAppRoute
)

val coreVetroApps = listOf(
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(pageCount = { 2 })
    var jiggleMode by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var spotlightQuery by remember { mutableStateOf("") }
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(showSpotlight) { onSpotlightOpenChange(showSpotlight) }
    val entranceScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "homeEntranceScale"
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(260),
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
                .padding(top = 48.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { page ->
                if (page == 0) {
                    HomePrimaryPage(
                        coreApps = coreVetroApps,
                        deviceApps = deviceApps.take(14),
                        useCustomIconPack = useCustomIconPack,
                        jiggleMode = jiggleMode,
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
                        onToggleJiggle = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); jiggleMode = !jiggleMode }
                    )
                } else {
                    AppLibraryPage(
                        coreApps = coreVetroApps,
                        deviceApps = deviceApps,
                        useCustomIconPack = useCustomIconPack,
                        onCoreClick = { onOpenRoute(it.route) },
                        onDeviceAppClick = { launchDeviceApp(context, it.packageName, hostView) }
                    )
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                repeat(2) { index ->
                    val active = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 22.dp else 7.dp,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                        label = "dot$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = if (active) 0.95f else 0.42f))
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
                Text(if (pagerState.currentPage == 0) "Search" else "App Library", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            // Real iOS 27 Liquid Glass App Dock (4 real apps, no tab bar buttons!)
            val dockApps = remember(deviceApps) {
                val preferredKeywords = listOf("phone", "dialer", "messages", "sms", "chrome", "browser", "camera")
                val picked = mutableListOf<DeviceAppInfo>()
                for (kw in preferredKeywords) {
                    val match = deviceApps.firstOrNull { app ->
                        app !in picked && (app.label.lowercase().contains(kw) || app.packageName.lowercase().contains(kw))
                    }
                    if (match != null) picked.add(match)
                    if (picked.size == 4) break
                }
                if (picked.size < 4) {
                    deviceApps.filter { it !in picked }.take(4 - picked.size).forEach { picked.add(it) }
                }
                picked
            }

            GlassSurface(
                shape = RoundedCornerShape(32.dp),
                style = GlassComponentStyle.DOCK,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        RealAppSquircle(
                            app = app,
                            useCustomIconPack = useCustomIconPack,
                            jiggle = jiggleMode,
                            onClick = { launchDeviceApp(context, app.packageName, hostView) },
                            onLongClick = { jiggleMode = true }
                        )
                    }
                    if (dockApps.isEmpty()) {
                        AppSquircle(
                            label = "Vetro",
                            icon = Icons.Rounded.AutoAwesome,
                            bgColor = Color(0xFF0091FF),
                            iconTint = Color.White,
                            jiggle = jiggleMode,
                            onClick = { onOpenRoute(VetroAppRoute.SETTINGS) },
                            onLongClick = { jiggleMode = true }
                        )
                    }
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
    }
}

@Composable
private fun HomePrimaryPage(
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    jiggleMode: Boolean,
    currentTime: String,
    currentDate: String,
    batteryPercent: Int,
    onCoreClick: (VetroAppItem) -> Unit,
    onDeviceAppClick: (DeviceAppInfo) -> Unit,
    onToggleJiggle: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassSurface(modifier = Modifier.fillMaxWidth().height(108.dp), shape = RoundedCornerShape(28.dp), style = GlassComponentStyle.WIDGET_GLASS) {
            Row(modifier = Modifier.fillMaxSize().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(currentDate.uppercase(), color = VetroPalette.IosRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(currentTime, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
                    Text("VetroOS 16.0 • 120Hz • $batteryPercent%", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Rounded.WbSunny, null, tint = VetroPalette.IosYellow, modifier = Modifier.size(26.dp))
                    Text("22°", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Light)
                    Text("Clear", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(coreApps) { app ->
                AppSquircle(app.name, app.icon, app.bgColor, Color.White, jiggleMode, { onCoreClick(app) }, onToggleJiggle)
            }
            items(deviceApps) { app ->
                RealAppSquircle(app, useCustomIconPack, jiggleMode, { onDeviceAppClick(app) }, onToggleJiggle)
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
    onLongClick: () -> Unit
) {
    val cfg = LocalLiquidGlass.current
    val transition = rememberInfiniteTransition(label = "jiggle")
    val angle by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rot")

    val iconMod = when (cfg.iconStyle) {
        IconGlassStyle.DARK -> Modifier.size(58.dp).clip(IosIconSquircle).background(Color(0xFF1B1B1E)).border(0.9.dp, Color(0x38FFFFFF), IosIconSquircle)
        IconGlassStyle.CLEAR -> Modifier.size(58.dp).liquidGlass(IosIconSquircle, darkBase = false, style = GlassComponentStyle.CLEAR)
        IconGlassStyle.TINTED -> Modifier.size(58.dp).liquidGlass(IosIconSquircle, darkBase = true, style = GlassComponentStyle.REGULAR_SMALL)
        IconGlassStyle.CLASSIC -> Modifier.size(58.dp).clip(IosIconSquircle).background(bgColor)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = if (jiggle) angle else 0f }
            .iosBounceClick(onClick)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(modifier = iconMod, contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = when (cfg.iconStyle) { IconGlassStyle.DARK -> bgColor; IconGlassStyle.TINTED -> VetroPalette.IosTeal; else -> iconTint }, modifier = Modifier.size(29.dp))
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RealAppSquircle(
    app: DeviceAppInfo,
    useCustomIconPack: Boolean,
    jiggle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val cfg = LocalLiquidGlass.current
    val packSpec = if (!useCustomIconPack) remember(app.packageName, app.label) { VetroIconPack.resolve(app.label, app.packageName) } else null
    if (!useCustomIconPack && packSpec != null && cfg.iconPackPackage == null) {
        AppSquircle(app.label, packSpec.icon, packSpec.backgroundColor, packSpec.tint, jiggle, onClick, onLongClick)
        return
    }

    val transition = rememberInfiniteTransition(label = "jiggleReal")
    val angle by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rotReal")
    val colorFilter = when (cfg.iconStyle) {
        IconGlassStyle.CLEAR -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.2f) })
        IconGlassStyle.TINTED -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        IconGlassStyle.DARK -> null
        IconGlassStyle.CLASSIC -> null
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = if (jiggle) angle else 0f }
            .iosBounceClick(onClick)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(modifier = Modifier.size(58.dp).clip(IosIconSquircle), contentAlignment = Alignment.Center) {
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
                    Icon(Icons.Rounded.Apps, app.label, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AppLibraryPage(
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    useCustomIconPack: Boolean,
    onCoreClick: (VetroAppItem) -> Unit,
    onDeviceAppClick: (DeviceAppInfo) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("App Library", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("${deviceApps.size + coreApps.size} apps • iOS Squircle", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
        LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(coreApps) { app -> AppSquircle(app.name, app.icon, app.bgColor, Color.White, false, { onCoreClick(app) }, {}) }
            items(deviceApps) { app -> RealAppSquircle(app, useCustomIconPack, false, { onDeviceAppClick(app) }, {}) }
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
    val coreHits = coreApps.filter { it.name.contains(query, true) || it.category.contains(query, true) }
    val devHits = deviceApps.filter { it.label.contains(query, true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8080A10))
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
                    Text("Applications", color = Color(0x99EBEBF5), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    GlassSurface(shape = RoundedCornerShape(22.dp), darkBase = true, style = GlassComponentStyle.APP_LIBRARY) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            coreHits.take(3).forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectCore(app) }.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(34.dp).clip(IosIconSquircle).background(Color(0xFF1C1C1E)), contentAlignment = Alignment.Center) {
                                        Icon(app.icon, null, tint = app.bgColor, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(app.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                            devHits.take(5).forEach { app ->
                                val spec = if (!useCustomIconPack) VetroIconPack.resolve(app.label, app.packageName) else null
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectDevice(app) }.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(IosIconSquircle).background(Color(0xFF1C1C1E)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (spec != null) Icon(spec.icon, null, tint = spec.backgroundColor, modifier = Modifier.size(19.dp))
                                        else if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(19.dp))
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
