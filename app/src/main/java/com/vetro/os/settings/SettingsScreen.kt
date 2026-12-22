package com.vetro.os.settings

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.VetroWallpapers

@Composable
fun SettingsScreen(
    selectedWallpaperIndex: Int,
    onSelectWallpaper: (Int) -> Unit,
    standByEnabled: Boolean,
    onToggleStandBy: (Boolean) -> Unit,
    islandAlwaysOn: Boolean,
    onToggleIslandAlwaysOn: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A0E19))
            .verticalScroll(rememberScrollState())
            .padding(top = 60.dp, bottom = 32.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.clickable { onBack() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(18.dp))
            Text("Home", color = VetroPalette.IosBlue, fontSize = 16.sp)
        }

        Text("Settings", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)

        GlassSurface(shape = RoundedCornerShape(22.dp), tintColor = Color(0x28FFFFFF)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(VetroPalette.IosBlue, VetroPalette.IosPurple))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("V", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("Vetro ID", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("VetroOS 2.0 • iOS Experience Edition", color = VetroPalette.LabelSecondary, fontSize = 13.sp)
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(22.dp), tintColor = Color(0x24FFFFFF)) {
            Column {
                SettingsRow(Icons.Rounded.Home, VetroPalette.IosBlue, "Default Home App", "Set VetroOS") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                }
                HorizontalDivider(color = Color(0x20FFFFFF), modifier = Modifier.padding(start = 58.dp))
                SettingsRow(Icons.Rounded.NotificationsActive, VetroPalette.IosRed, "Dynamic Island Access", "Enable") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                }
                HorizontalDivider(color = Color(0x20FFFFFF), modifier = Modifier.padding(start = 58.dp))
                SettingsRow(Icons.Rounded.Wifi, VetroPalette.IosBlue, "Wi-Fi", "Open") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                }
                HorizontalDivider(color = Color(0x20FFFFFF), modifier = Modifier.padding(start = 58.dp))
                SettingsRow(Icons.Rounded.Bluetooth, VetroPalette.IosBlue, "Bluetooth", "Open") {
                    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(22.dp), tintColor = Color(0x24FFFFFF)) {
            Column {
                SettingsToggleRow(Icons.Rounded.AutoAwesome, VetroPalette.IosPurple, "Always Show Dynamic Island", islandAlwaysOn, onToggleIslandAlwaysOn)
                HorizontalDivider(color = Color(0x20FFFFFF), modifier = Modifier.padding(start = 58.dp))
                SettingsToggleRow(Icons.Rounded.Nightlight, VetroPalette.IosOrange, "StandBy Night Clock", standByEnabled, onToggleStandBy)
            }
        }

        Text("Wallpaper", color = VetroPalette.LabelSecondary, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VetroWallpapers.presets.forEachIndexed { index, (name, colors) ->
                Column(modifier = Modifier.weight(1f).clickable { onSelectWallpaper(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(colors)))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = name.split(" ").first(),
                        color = if (selectedWallpaperIndex == index) VetroPalette.IosBlue else VetroPalette.LabelSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selectedWallpaperIndex == index) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(22.dp), tintColor = Color(0x24FFFFFF)) {
            SettingsRow(Icons.Rounded.Info, Color(0xFF8E8E93), "About VetroOS", "v2.0.0") {}
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, iconBg: Color, title: String, trailingText: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 16.sp)
        }
        Text(trailingText, color = VetroPalette.LabelSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun SettingsToggleRow(icon: ImageVector, iconBg: Color, title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VetroPalette.IosGreen)
        )
    }
}
