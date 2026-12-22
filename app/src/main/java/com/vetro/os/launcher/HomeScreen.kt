package com.vetro.os.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.vetroGlass

enum class VetroAppRoute {
    HOME, SETTINGS, CALCULATOR, TIMER, NOTES, CONTROL_CENTER, LOCK_SCREEN
}

data class VetroAppItem(
    val name: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val category: String,
    val route: VetroAppRoute
)

val coreVetroApps = listOf(
    VetroAppItem("Settings", Icons.Rounded.Settings, listOf(Color(0xFF8E8E93), Color(0xFF56565B)), "System", VetroAppRoute.SETTINGS),
    VetroAppItem("Control", Icons.Rounded.Tune, listOf(Color(0xFF0A84FF), Color(0xFF0055D4)), "System", VetroAppRoute.CONTROL_CENTER),
    VetroAppItem("Lock Screen", Icons.Rounded.Lock, listOf(Color(0xFF5E5CE6), Color(0xFF3634A3)), "System", VetroAppRoute.LOCK_SCREEN),
    VetroAppItem("Calculator", Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)), "Utilities", VetroAppRoute.CALCULATOR),
    VetroAppItem("Timer", Icons.Rounded.Timer, listOf(Color(0xFF2C2C2E), Color(0xFF141416)), "Utilities", VetroAppRoute.TIMER),
    VetroAppItem("Notes", Icons.Rounded.Notes, listOf(Color(0xFFFFD60A), Color(0xFFE0A800)), "Productivity", VetroAppRoute.NOTES)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    deviceApps: List<DeviceAppInfo>,
    onOpenRoute: (VetroAppRoute) -> Unit,
    onOpenControlCenter: () -> Unit,
    currentTime: String,
    currentDate: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 2 })
    var jiggleMode by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var spotlightQuery by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount > 28f) {
                        val x = change.position.x
                        if (x > size.width * 0.62f) {
                            onOpenControlCenter()
                        } else {
                            showSpotlight = true
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 60.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (page == 0) {
                    HomePrimaryPage(
                        coreApps = coreVetroApps,
                        deviceApps = deviceApps.take(10),
                        jiggleMode = jiggleMode,
                        currentTime = currentTime,
                        currentDate = currentDate,
                        onCoreClick = { app ->
                            if (!jiggleMode) {
                                if (app.route == VetroAppRoute.CONTROL_CENTER) onOpenControlCenter()
                                else onOpenRoute(app.route)
                            }
                        },
                        onDeviceAppClick = { app ->
                            if (!jiggleMode) launchDeviceApp(context, app.packageName)
                        },
                        onToggleJiggle = { jiggleMode = !jiggleMode }
                    )
                } else {
                    AppLibraryPage(
                        coreApps = coreVetroApps,
                        deviceApps = deviceApps,
                        onCoreClick = { onOpenRoute(it.route) },
                        onDeviceAppClick = { launchDeviceApp(context, it.packageName) }
                    )
                }
            }

            if (jiggleMode) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(VetroPalette.GlassLightTint)
                        .clickable { jiggleMode = false }
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text("Done", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .vetroGlass(RoundedCornerShape(999.dp), Color(0x36FFFFFF), rimAlpha = 0.45f)
                    .clickable { showSpotlight = true }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(13.dp))
                Text(
                    text = if (pagerState.currentPage == 0) "Search" else "All Apps",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Frosted iOS Liquid Glass Dock
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(32.dp),
                tintColor = Color(0x3AFFFFFF),
                rimAlpha = 0.65f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockIcon(Icons.Rounded.Phone, listOf(Color(0xFF34C759), Color(0xFF248A3D))) {
                        deviceApps.firstOrNull { it.label.contains("Phone", true) || it.label.contains("Dialer", true) }
                            ?.let { launchDeviceApp(context, it.packageName) }
                            ?: onOpenRoute(VetroAppRoute.SETTINGS)
                    }
                    DockIcon(Icons.Rounded.ChatBubble, listOf(Color(0xFF30D158), Color(0xFF0A84FF))) {
                        onOpenRoute(VetroAppRoute.NOTES)
                    }
                    DockIcon(Icons.Rounded.Explore, listOf(Color(0xFF64D2FF), Color(0xFF0A84FF))) {
                        deviceApps.firstOrNull { it.label.contains("Chrome", true) || it.label.contains("Browser", true) }
                            ?.let { launchDeviceApp(context, it.packageName) }
                            ?: onOpenControlCenter()
                    }
                    DockIcon(Icons.Rounded.Settings, listOf(Color(0xFF8E8E93), Color(0xFF48484A))) {
                        onOpenRoute(VetroAppRoute.SETTINGS)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(width = 128.dp, height = 4.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xBBFFFFFF))
            )
        }

        AnimatedVisibility(
            visible = showSpotlight,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 }
        ) {
            SpotlightOverlay(
                query = spotlightQuery,
                onQueryChange = { spotlightQuery = it },
                coreApps = coreVetroApps,
                deviceApps = deviceApps,
                onSelectCore = {
                    showSpotlight = false
                    spotlightQuery = ""
                    if (it.route == VetroAppRoute.CONTROL_CENTER) onOpenControlCenter()
                    else onOpenRoute(it.route)
                },
                onSelectDevice = {
                    showSpotlight = false
                    spotlightQuery = ""
                    launchDeviceApp(context, it.packageName)
                },
                onClose = {
                    showSpotlight = false
                    spotlightQuery = ""
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePrimaryPage(
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    jiggleMode: Boolean,
    currentTime: String,
    currentDate: String,
    onCoreClick: (VetroAppItem) -> Unit,
    onDeviceAppClick: (DeviceAppInfo) -> Unit,
    onToggleJiggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Glass Widgets Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassSurface(modifier = Modifier.weight(1f).height(108.dp), shape = RoundedCornerShape(26.dp), tintColor = Color(0x36FFFFFF)) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WbSunny, null, tint = VetroPalette.IosYellow, modifier = Modifier.size(18.dp))
                        Text("Weather", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
                    }
                    Column {
                        Text("22°", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light)
                        Text("Clear • Glass Sky", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                    }
                }
            }

            GlassSurface(modifier = Modifier.weight(1f).height(108.dp), shape = RoundedCornerShape(26.dp), tintColor = Color(0x30141A28)) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(currentDate.uppercase(), color = VetroPalette.IosRed, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Column {
                        Text(currentTime, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                        Text("VetroOS 2.0", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                    }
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
                AppSquircle(
                    label = app.name,
                    icon = app.icon,
                    gradient = app.gradient,
                    jiggle = jiggleMode,
                    onClick = { onCoreClick(app) },
                    onLongClick = onToggleJiggle
                )
            }
            items(deviceApps) { app ->
                RealAppSquircle(
                    app = app,
                    jiggle = jiggleMode,
                    onClick = { onDeviceAppClick(app) },
                    onLongClick = onToggleJiggle
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppSquircle(
    label: String,
    icon: ImageVector,
    gradient: List<Color>,
    jiggle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "jiggle")
    val angle by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rot")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = if (jiggle) angle else 0f }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(29.dp))
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RealAppSquircle(
    app: DeviceAppInfo,
    jiggle: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "jiggleReal")
    val angle by transition.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(120, easing = LinearEasing), RepeatMode.Reverse), label = "rotReal")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = if (jiggle) angle else 0f }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Apps, app.label, tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DockIcon(icon: ImageVector, gradient: List<Color>, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(gradient))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(27.dp))
    }
}

@Composable
private fun AppLibraryPage(
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    onCoreClick: (VetroAppItem) -> Unit,
    onDeviceAppClick: (DeviceAppInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("App Library", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("${deviceApps.size + coreApps.size} installed apps", color = VetroPalette.LabelSecondary, fontSize = 12.sp)

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(coreApps) { app ->
                AppSquircle(app.name, app.icon, app.gradient, false, { onCoreClick(app) }, {})
            }
            items(deviceApps) { app ->
                RealAppSquircle(app, false, { onDeviceAppClick(app) }, {})
            }
        }
    }
}

@Composable
private fun SpotlightOverlay(
    query: String,
    onQueryChange: (String) -> Unit,
    coreApps: List<VetroAppItem>,
    deviceApps: List<DeviceAppInfo>,
    onSelectCore: (VetroAppItem) -> Unit,
    onSelectDevice: (DeviceAppInfo) -> Unit,
    onClose: () -> Unit
) {
    val coreHits = coreApps.filter { it.name.contains(query, true) || it.category.contains(query, true) }
    val devHits = deviceApps.filter { it.label.contains(query, true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8070B16))
            .clickable { onClose() }
            .padding(top = 74.dp, start = 20.dp, end = 20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search iOS tools & installed apps", color = VetroPalette.LabelSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White) },
                trailingIcon = { Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.clickable { onClose() }) },
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0x40FFFFFF),
                    unfocusedContainerColor = Color(0x30FFFFFF),
                    focusedBorderColor = Color(0x70FFFFFF),
                    unfocusedBorderColor = Color(0x40FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            GlassSurface(shape = RoundedCornerShape(26.dp), tintColor = Color(0x36FFFFFF)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    coreHits.take(4).forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectCore(app) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Brush.linearGradient(app.gradient)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(app.icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(app.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    devHits.take(5).forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectDevice(app) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0x33FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
}
