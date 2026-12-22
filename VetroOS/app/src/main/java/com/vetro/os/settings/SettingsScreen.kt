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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.vetro.os.design.IconGlassStyle
import com.vetro.os.design.IosIconSquircle
import com.vetro.os.design.LiquidGlassConfig
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.VetroWallpapers
import com.vetro.os.design.iosBounceClick

@Composable
fun SettingsScreen(
    glassConfig: LiquidGlassConfig,
    onUpdateGlass: (LiquidGlassConfig) -> Unit,
    selectedWallpaperIndex: Int,
    onSelectWallpaper: (Int) -> Unit,
    standByEnabled: Boolean,
    onToggleStandBy: (Boolean) -> Unit,
    islandAlwaysOn: Boolean,
    onToggleIslandAlwaysOn: (Boolean) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 64.dp, bottom = 104.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Settings", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)

        GlassSurface(shape = RoundedCornerShape(26.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(VetroPalette.IosBlue, VetroPalette.IosPurple))), contentAlignment = Alignment.Center) {
                    Text("V", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("Vetro ID", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("VetroOS 4.0 • Liquid Glass Icon Pack", color = VetroPalette.LabelSecondary, fontSize = 13.sp)
                }
            }
        }

        Text("APPEARANCE — iOS 27 LIQUID GLASS", color = VetroPalette.LabelSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
        GlassSurface(shape = RoundedCornerShape(26.dp), darkBase = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ultraclear", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
                    Text("Liquid Glass", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Fully Tinted", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
                }
                Slider(
                    value = glassConfig.tintSlider,
                    onValueChange = { onUpdateGlass(glassConfig.copy(tintSlider = it)) },
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = VetroPalette.IosBlue, inactiveTrackColor = Color(0x40FFFFFF))
                )
                HorizontalDivider(color = Color(0x22FFFFFF))
                Text("App Icon Style", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconGlassStyle.entries.forEach { style ->
                        val active = glassConfig.iconStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) VetroPalette.IosBlue else Color(0x28FFFFFF))
                                .iosBounceClick { onUpdateGlass(glassConfig.copy(iconStyle = style)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(style.label, color = Color.White, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                HorizontalDivider(color = Color(0x22FFFFFF))
                SettingsToggleRow(Icons.Rounded.Layers, VetroPalette.IosBlue, "Reduce Transparency", glassConfig.reduceTransparency) {
                    onUpdateGlass(glassConfig.copy(reduceTransparency = it))
                }
                SettingsToggleRow(Icons.Rounded.Contrast, VetroPalette.IosOrange, "Increase Contrast", glassConfig.increaseContrast) {
                    onUpdateGlass(glassConfig.copy(increaseContrast = it))
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(24.dp), darkBase = true) {
            Column {
                SettingsRow(Icons.Rounded.Home, VetroPalette.IosBlue, "Default Home App", "Replace POCO") {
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

        GlassSurface(shape = RoundedCornerShape(24.dp), darkBase = true) {
            Column {
                SettingsToggleRow(Icons.Rounded.AutoAwesome, VetroPalette.IosPurple, "Always Show Dynamic Island", islandAlwaysOn, onToggleIslandAlwaysOn)
                HorizontalDivider(color = Color(0x20FFFFFF), modifier = Modifier.padding(start = 58.dp))
                SettingsToggleRow(Icons.Rounded.Nightlight, VetroPalette.IosOrange, "StandBy Night Clock", standByEnabled, onToggleStandBy)
            }
        }

        Text("WALLPAPER", color = VetroPalette.LabelSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VetroWallpapers.presets.forEachIndexed { index, (name, colors) ->
                Column(modifier = Modifier.weight(1f).iosBounceClick { onSelectWallpaper(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(colors)))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(name, color = if (selectedWallpaperIndex == index) VetroPalette.IosBlue else VetroPalette.LabelSecondary, fontSize = 11.sp, fontWeight = if (selectedWallpaperIndex == index) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        GlassSurface(shape = RoundedCornerShape(24.dp), darkBase = true) {
            SettingsRow(Icons.Rounded.Info, Color(0xFF8E8E93), "About VetroOS", "v4.0.0") {}
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, iconBg: Color, title: String, trailingText: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(IosIconSquircle).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 15.sp)
        }
        Text(trailingText, color = VetroPalette.LabelSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun SettingsToggleRow(icon: ImageVector, iconBg: Color, title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(IosIconSquircle).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 14.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VetroPalette.IosGreen))
    }
}
