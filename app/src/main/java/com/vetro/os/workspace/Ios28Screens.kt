package com.vetro.os.workspace

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.IosIconSquircle
import com.vetro.os.design.VetroIconPack
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.design.liquidGlass
import com.vetro.os.island.IslandNotification
import com.vetro.os.launcher.DeviceAppInfo
import com.vetro.os.launcher.launchDeviceApp

@Composable
fun MultitaskWorkspace(deviceApps: List<DeviceAppInfo>) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().padding(top = 64.dp, bottom = 96.dp, start = 18.dp, end = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Multitask", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("iOS 28 floating window deck • tap any card to jump", color = VetroPalette.LabelSecondary, fontSize = 12.sp)

        if (deviceApps.isEmpty()) {
            GlassSurface(shape = RoundedCornerShape(28.dp), darkBase = true) {
                Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text("No external apps detected yet.", color = VetroPalette.LabelSecondary, fontSize = 14.sp)
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.weight(1f)) {
                items(deviceApps.take(12)) { app ->
                    val spec = VetroIconPack.resolve(app.label, app.packageName)
                    GlassSurface(shape = RoundedCornerShape(28.dp), darkBase = true, modifier = Modifier.height(176.dp).iosBounceClick { launchDeviceApp(context, app.packageName) }) {
                        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = if (spec != null) Modifier.size(36.dp).clip(IosIconSquircle).background(Brush.linearGradient(spec.gradient))
                                    else Modifier.size(36.dp).liquidGlass(IosIconSquircle),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (spec != null) Icon(spec.icon, null, tint = spec.tint, modifier = Modifier.size(20.dp))
                                    else if (app.icon != null) Image(app.icon, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.Apps, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Icon(Icons.Rounded.OpenInNew, null, tint = VetroPalette.LabelSecondary, modifier = Modifier.size(16.dp))
                            }
                            Column {
                                Text(app.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Window ready", color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x160A84FF)))))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsWorkspace(items: List<IslandNotification>, onRemove: (Long) -> Unit, onClearAll: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(top = 64.dp, bottom = 96.dp, start = 18.dp, end = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Notifications", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            if (items.isNotEmpty()) {
                GlassSurface(shape = RoundedCornerShape(999.dp), modifier = Modifier.iosBounceClick { onClearAll() }) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.DeleteSweep, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Clear", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(26.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(VetroPalette.IosPurple, VetroPalette.IosBlue))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("Priority Summary", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (items.isEmpty()) "You're all caught up." else "${items.size} active alerts grouped in Liquid Glass.", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(items, key = { it.id }) { note ->
                GlassSurface(shape = RoundedCornerShape(24.dp), darkBase = true) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(38.dp).clip(IosIconSquircle).background(Color(0x330A84FF)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Notifications, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(note.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(note.timeLabel, color = VetroPalette.LabelSecondary, fontSize = 11.sp)
                            }
                            Text(note.text, color = VetroPalette.LabelSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Rounded.Close, null, tint = VetroPalette.LabelSecondary, modifier = Modifier.size(18.dp).clickable { onRemove(note.id) })
                    }
                }
            }
        }
    }
}
