package com.vetro.os.workspace

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.IosIconSquircle
import com.vetro.os.design.VetroIconPack
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.island.IslandNotification
import com.vetro.os.launcher.DeviceAppInfo
import com.vetro.os.launcher.launchDeviceApp
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MultitaskWorkspace(deviceApps: List<DeviceAppInfo>, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val cards = deviceApps.take(15)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("App Switcher", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Swipe between apps • tap any card to jump in", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
            }
            GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.CLEAR, modifier = Modifier.iosBounceClick(onBack)) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(15.dp))
                    Text("Home", color = VetroPalette.IosBlue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        if (false) Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text("App Switcher", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("Swipe between apps • tap any card to jump in", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
        }

        if (cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text("No external apps detected yet.", color = VetroPalette.LabelSecondary, fontSize = 14.sp)
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { cards.size })
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 42.dp),
                pageSpacing = 14.dp,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { page ->
                val app = cards[page]
                val spec = VetroIconPack.resolve(app.label, app.packageName)
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val cardScale = 1f - abs(pageOffset) * 0.12f
                val cardAlpha = 1f - abs(pageOffset) * 0.35f

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header chip matching iOS App Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(IosIconSquircle).background(Color(0xFF1C1C1E)).border(0.8.dp, Color(0x38FFFFFF), IosIconSquircle),
                                contentAlignment = Alignment.Center
                            ) {
                                if (spec != null) Icon(spec.icon, null, tint = spec.backgroundColor, modifier = Modifier.size(18.dp))
                                else if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(app.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.OpenInNew, null, tint = VetroPalette.LabelSecondary, modifier = Modifier.size(17.dp))
                    }

                    // Full-height Liquid Glass card preview
                    GlassSurface(
                        shape = RoundedCornerShape(36.dp),
                        style = GlassComponentStyle.REGULAR_MEDIUM,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .iosBounceClick { launchDeviceApp(context, app.packageName, hostView) }
                    ) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(
                                modifier = Modifier.size(84.dp).clip(IosIconSquircle).background(Color(0xFF2C2C2E)).border(1.dp, Color(0x30FFFFFF), IosIconSquircle),
                                contentAlignment = Alignment.Center
                            ) {
                                if (spec != null) Icon(spec.icon, null, tint = spec.backgroundColor, modifier = Modifier.size(46.dp))
                                else if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(42.dp))
                            }
                            Text(app.label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x28FFFFFF))
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text("Tap to open", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsWorkspace(items: List<IslandNotification>, onRemove: (Long) -> Unit, onClearAll: () -> Unit, onBack: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 20.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.CLEAR, modifier = Modifier.iosBounceClick(onBack)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = VetroPalette.IosBlue, modifier = Modifier.padding(7.dp).size(16.dp))
                }
                Text("Notifications", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            if (items.isNotEmpty()) {
                GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL, modifier = Modifier.iosBounceClick { onClearAll() }) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Clear", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(24.dp), style = GlassComponentStyle.REGULAR_LARGE) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(VetroPalette.IosBlue), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Priority Summary", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (items.isEmpty()) "You're all caught up." else "${items.size} active alert(s) synced with Dynamic Island.",
                        color = VetroPalette.LabelSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id }) { item ->
                GlassSurface(shape = RoundedCornerShape(22.dp), darkBase = true, style = GlassComponentStyle.REGULAR_MEDIUM) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.size(34.dp).clip(IosIconSquircle).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Notifications, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.text, color = VetroPalette.LabelSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(
                            Icons.Rounded.Close,
                            null,
                            tint = Color(0x88FFFFFF),
                            modifier = Modifier.size(20.dp).clickable { onRemove(item.id) }
                        )
                    }
                }
            }
        }
    }
}
