package com.vetro.os.settings

import android.content.Intent
import android.provider.Settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.GlisseSegmentedControl
import com.vetro.os.design.GlisseSlider
import com.vetro.os.design.GlisseSwitch
import com.vetro.os.design.IconGlassStyle
import com.vetro.os.design.IosIconSquircle
import com.vetro.os.design.LiquidGlassConfig
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.VetroWallpapers
import com.vetro.os.design.iosBounceClick
import com.vetro.os.launcher.InstalledIconPack
import com.vetro.os.island.IslandBridge
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AccessibilityNew

@Composable
fun SettingsScreen(
    glassConfig: LiquidGlassConfig,
    onUpdateGlass: (LiquidGlassConfig) -> Unit,
    selectedWallpaperIndex: Int,
    onSelectWallpaper: (Int) -> Unit,
    installedIconPacks: List<InstalledIconPack>,
    selectedIconPackPkg: String?,
    onSelectIconPack: (String?) -> Unit,
    standByEnabled: Boolean,
    onToggleStandBy: (Boolean) -> Unit,
    islandAlwaysOn: Boolean,
    onToggleIslandAlwaysOn: (Boolean) -> Unit,
    islandXOffsetDp: Float = 0f,
    onIslandXOffsetChange: (Float) -> Unit = {},
    islandYOffsetDp: Float = 0f,
    onIslandYOffsetChange: (Float) -> Unit = {},
    brightness: Float = 0.8f,
    onBrightnessChange: (Float) -> Unit = {},
    volume: Float = 0.6f,
    onVolumeChange: (Float) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var activePanel by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xB806070B))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 18.dp, bottom = 28.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassSurface(
                shape = RoundedCornerShape(999.dp),
                style = GlassComponentStyle.CLEAR,
                modifier = Modifier.iosBounceClick { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.ArrowBackIosNew, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(14.dp))
                    Text("Home", color = VetroPalette.IosBlue, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            Text("Vetro Settings", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)

            // Account card matching reference 1000300702.jpg
            OledCard {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFF0A2A4A)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Vetro ID", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text("iCloud, Liquid Glass & More", color = Color(0x99EBEBF5), fontSize = 13.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x66FFFFFF))
                }
            }

            // Software Update badge card
            OledCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("VetroOS 19.0 • Daily Driver", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(VetroPalette.IosRed), contentAlignment = Alignment.Center) {
                            Text("1", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x66FFFFFF))
                    }
                }
            }

            // Connectivity inset group matching reference 1000300702.jpg
            OledCard {
                Column {
                    OledNavRow(Icons.Rounded.AirplanemodeActive, VetroPalette.IosOrange, "Airplane Mode", "") {
                        activePanel = "Airplane Mode"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Wifi, VetroPalette.IosBlue, "Wi-Fi", "") {
                        activePanel = "Wi-Fi"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Bluetooth, VetroPalette.IosBlue, "Bluetooth", "") {
                        activePanel = "Bluetooth"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.CellTower, VetroPalette.IosGreen, "Cellular", "") {
                        activePanel = "Mobile Data"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.WifiTethering, VetroPalette.IosGreen, "Personal Hotspot", "") {
                        activePanel = "Connectivity"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.BatteryStd, VetroPalette.IosGreen, "Battery", "") {
                        activePanel = "Battery"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Public, VetroPalette.IosBlue, "VPN", "") {
                        activePanel = "VPN"
                    }
                }
            }

            // Launcher Setup group
            OledCard {
                Column {
                    OledNavRow(Icons.Rounded.Home, VetroPalette.IosBlue, "Default Home App", "VetroOS") {
                        activePanel = "Default Launcher"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.NotificationsActive, VetroPalette.IosRed, "Dynamic Island Access", "Enable") {
                        activePanel = "Notifications"
                    }
                    RowDivider()
                    OledToggleRow(Icons.Rounded.AutoAwesome, VetroPalette.IosPurple, "Always Show Dynamic Island", islandAlwaysOn, onToggleIslandAlwaysOn)
                    RowDivider()
                    OledToggleRow(Icons.Rounded.Nightlight, VetroPalette.IosOrange, "StandBy Night Clock", standByEnabled, onToggleStandBy)
                    RowDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text("Camera Cutout X Offset: ${islandXOffsetDp.toInt()} dp", color = Color(0xCCFFFFFF), fontSize = 13.sp)
                        Slider(
                            value = islandXOffsetDp,
                            onValueChange = onIslandXOffsetChange,
                            valueRange = -40f..40f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = VetroPalette.IosBlue, inactiveTrackColor = Color(0x33FFFFFF))
                        )
                        Text("Camera Cutout Y Offset: ${islandYOffsetDp.toInt()} dp", color = Color(0xCCFFFFFF), fontSize = 13.sp)
                        Slider(
                            value = islandYOffsetDp,
                            onValueChange = onIslandYOffsetChange,
                            valueRange = -20f..30f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = VetroPalette.IosBlue, inactiveTrackColor = Color(0x33FFFFFF))
                        )
                    }
                }
            }

            // Display, Sound & Personalization (in-app controls)
            OledCard {
                Column {
                    OledNavRow(Icons.Rounded.Brightness6, VetroPalette.IosBlue, "Display & Brightness", "") {
                        activePanel = "Display & Brightness"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.VolumeUp, VetroPalette.IosPink, "Sounds & Haptics", "") {
                        activePanel = "Sounds & Haptics"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Image, VetroPalette.IosTeal, "Wallpaper", "") {
                        activePanel = "Wallpaper"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.AccessibilityNew, VetroPalette.IosBlue, "Accessibility", "") {
                        activePanel = "Accessibility"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.NotificationsActive, VetroPalette.IosOrange, "Test Dynamic Island", "Tap") {
                        IslandBridge.postNotification("Dynamic Island", "Live animation test • no blur bug!", "com.vetro.os")
                    }
                }
            }

            // System & General (capability-aware in-app panels)
            OledCard {
                Column {
                    OledNavRow(Icons.Rounded.Apps, VetroPalette.IosIndigo, "Apps & Permissions", "") {
                        activePanel = "Apps & Permissions"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Storage, VetroPalette.IosGreen, "Storage", "") {
                        activePanel = "Storage"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Schedule, VetroPalette.IosOrange, "Date & Time", "") {
                        activePanel = "Date & Time"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Language, VetroPalette.IosBlue, "Language & Region", "") {
                        activePanel = "Language & Region"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Code, VetroPalette.IosPurple, "Developer Options", "") {
                        activePanel = "Developer Options"
                    }
                    RowDivider()
                    OledNavRow(Icons.Rounded.Info, VetroPalette.IosBlue, "About Phone", "") {
                        activePanel = "About Phone"
                    }
                }
            }

            // Icon Pack Loader
            OledCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ICON PACK (appfilter.xml)", color = Color(0x99EBEBF5), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                    IconPackRow("Real Full-Bleed App Icons", "Installed icons in dark squircles", selectedIconPackPkg == null) { onSelectIconPack(null) }
                    IconPackRow("Built-in Flat iOS Colors", "Solid colors (no gradients)", selectedIconPackPkg == "__VETRO_FLAT__") { onSelectIconPack("__VETRO_FLAT__") }
                    installedIconPacks.forEach { pack ->
                        IconPackRow(pack.label, pack.packageName, selectedIconPackPkg == pack.packageName) { onSelectIconPack(pack.packageName) }
                    }
                    if (installedIconPacks.isEmpty()) {
                        Text(
                            "Install any Android icon pack (Arcticons, Lawnicons, or iOS pack APK) and it appears here automatically.",
                            color = Color(0x88EBEBF5),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Liquid Glass Controls
            OledCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Ultraclear", color = Color(0x99EBEBF5), fontSize = 12.sp)
                        Text("Liquid Glass", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Frosted", color = Color(0x99EBEBF5), fontSize = 12.sp)
                    }
                    GlisseSlider(
                        value = glassConfig.tintSlider,
                        onValueChange = { onUpdateGlass(glassConfig.copy(tintSlider = it)) }
                    )
                    GlisseSegmentedControl(
                        options = IconGlassStyle.entries.map { it.label },
                        selectedIndex = IconGlassStyle.entries.indexOf(glassConfig.iconStyle).coerceAtLeast(0),
                        onSelect = { idx -> onUpdateGlass(glassConfig.copy(iconStyle = IconGlassStyle.entries[idx])) }
                    )
                    OledToggleRow(Icons.Rounded.Layers, VetroPalette.IosBlue, "Reduce Transparency", glassConfig.reduceTransparency) {
                        onUpdateGlass(glassConfig.copy(reduceTransparency = it))
                    }
                    OledToggleRow(Icons.Rounded.Contrast, VetroPalette.IosOrange, "Increase Contrast", glassConfig.increaseContrast) {
                        onUpdateGlass(glassConfig.copy(increaseContrast = it))
                    }
                }
            }

            // Solid Wallpapers (No Gradients)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VetroWallpapers.presets.forEachIndexed { index, (name, color) ->
                    val active = selectedWallpaperIndex == index
                    Column(modifier = Modifier.weight(1f).iosBounceClick { onSelectWallpaper(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (index == 0) Color(0xFF2C2C2E) else color)
                                .border(if (active) 2.dp else 1.dp, if (active) VetroPalette.IosBlue else Color(0x33FFFFFF), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (index == 0) Text("Live", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(name, color = if (active) VetroPalette.IosBlue else Color(0x99EBEBF5), fontSize = 11.sp)
                    }
                }
            }

            OledCard {
                OledNavRow(Icons.Rounded.Info, Color(0xFF8E8E93), "About VetroOS", "v19.0.0") {}
            }
        }


    activePanel?.let { panel ->
        AlertDialog(
            onDismissRequest = { activePanel = null },
            title = { Text(panel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (panel) {
                        "Display & Brightness" -> {
                            Text("Adjust the VetroOS display brightness.")
                            GlisseSlider(value = brightness.coerceIn(0f, 1f), onValueChange = onBrightnessChange)
                            Text("${(brightness * 100).toInt()}%", color = VetroPalette.IosBlue)
                            Text("Wallpaper and Liquid Glass appearance are available directly on this Settings screen.", fontSize = 12.sp)
                        }
                        "Sounds & Haptics" -> {
                            Text("Adjust media volume.")
                            GlisseSlider(value = volume.coerceIn(0f, 1f), onValueChange = onVolumeChange)
                            Text("${(volume * 100).toInt()}%", color = VetroPalette.IosBlue)
                            Text("Ringer and notification volumes remain controlled by Android's protected audio policy.", fontSize = 12.sp)
                        }
                        "Accessibility" -> {
                            Text("VetroOS accessibility appearance options")
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Reduce transparency", modifier = Modifier.weight(1f))
                                GlisseSwitch(checked = glassConfig.reduceTransparency, onCheckedChange = { onUpdateGlass(glassConfig.copy(reduceTransparency = it)) })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Increase contrast", modifier = Modifier.weight(1f))
                                GlisseSwitch(checked = glassConfig.increaseContrast, onCheckedChange = { onUpdateGlass(glassConfig.copy(increaseContrast = it)) })
                            }
                        }
                        "Wallpaper" -> Text("Choose a wallpaper from the Wallpaper section on this Settings screen.")
                        "Default Launcher" -> {
                            Text("Choose VetroOS as the default Home app in Android.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }) { Text("Choose default launcher") }
                        }
                        "Notifications" -> {
                            Text("Android requires explicit notification-listener access before VetroOS can display other apps' notifications and media sessions.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }) { Text("Grant notification access") }
                        }
                        "Wi-Fi", "Mobile Data", "Connectivity" -> {
                            Text("Android blocks apps from silently toggling Wi-Fi and mobile radios. This opens the compact connectivity panel rather than a full settings page.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(if (android.os.Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)) } }) { Text("Open connectivity panel") }
                        }
                        "Bluetooth" -> {
                            Text("Bluetooth changes are protected by Android. Use its compact Bluetooth panel.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(if (android.os.Build.VERSION.SDK_INT >= 29) Settings.ACTION_BLUETOOTH_SETTINGS else Settings.ACTION_BLUETOOTH_SETTINGS)) } }) { Text("Open Bluetooth panel") }
                        }
                        "Airplane Mode" -> {
                            Text("Android restricts third-party apps from changing airplane mode directly.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)) } }) { Text("Manage airplane mode") }
                        }
                        "VPN" -> {
                            Text("VPN connections are managed by Android and the installed VPN provider.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS)) } }) { Text("Manage VPN") }
                        }
                        "Battery" -> {
                            Text("Battery level and charging state are read automatically. Android controls Battery Saver.")
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) } }) { Text("Battery Saver settings") }
                        }
                        "Apps & Permissions" -> Text("App permissions are managed per application by Android. Use Android's app permission manager for protected permission grants.")
                        "Storage" -> Text("VetroOS does not request broad file access. App storage usage and system cleanup remain managed by Android.")
                        "Date & Time", "Language & Region", "Developer Options", "About Phone" -> Text("This device-level setting is protected by Android and cannot be changed safely from a third-party launcher. No external settings screen was opened.")
                        else -> Text("This option is not available as an in-app control on this Android version.")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activePanel = null }) { Text("Done") } }
        )
    }

        
}
}


@Composable
private fun OledCard(content: @Composable () -> Unit) {
    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        style = GlassComponentStyle.REGULAR_MEDIUM,
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = Color(0x26FFFFFF), modifier = Modifier.padding(start = 58.dp))
}

@Composable
private fun OledNavRow(icon: ImageVector, iconBg: Color, title: String, trailingText: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().iosBounceClick { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(IosIconSquircle).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 16.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (trailingText.isNotEmpty()) Text(trailingText, color = Color(0x88EBEBF5), fontSize = 15.sp)
            Icon(Icons.Rounded.ChevronRight, null, tint = Color(0x55FFFFFF), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun OledToggleRow(icon: ImageVector, iconBg: Color, title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).clip(IosIconSquircle).background(iconBg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 16.sp)
        }
        GlisseSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun IconPackRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x28007AFF) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(modifier = Modifier.size(30.dp).clip(IosIconSquircle).background(if (selected) VetroPalette.IosBlue else Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Palette, null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color(0x88EBEBF5), fontSize = 11.sp, maxLines = 1)
            }
        }
        if (selected) Text("Active", color = VetroPalette.IosBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }


}
