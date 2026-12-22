package com.vetro.os.lockscreen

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette

@Composable
fun LockScreen(
    currentTime: String,
    currentDate: String,
    batteryPercent: Int,
    standByEnabled: Boolean,
    onUnlock: () -> Unit
) {
    var nightStandBy by remember { mutableStateOf(false) }

    if (nightStandBy && standByEnabled) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black).clickable { nightStandBy = false },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(currentTime, color = Color(0xFFFF3B30), fontSize = 96.sp, fontWeight = FontWeight.Bold)
                Text("$currentDate • $batteryPercent%", color = Color(0x99FF3B30), fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(24.dp))
                Text("Tap to exit StandBy", color = Color(0x66FFFFFF), fontSize = 12.sp)
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 86.dp, bottom = 36.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(currentDate, color = Color(0xE6FFFFFF), fontSize = 19.sp, fontWeight = FontWeight.Medium)
            Text(currentTime, color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassSurface(shape = RoundedCornerShape(999.dp), tintColor = Color(0x34FFFFFF)) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WbSunny, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("22°", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                GlassSurface(shape = RoundedCornerShape(999.dp), tintColor = Color(0x34FFFFFF)) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.BatteryStd, null, tint = VetroPalette.IosGreen, modifier = Modifier.size(16.dp))
                        Text("$batteryPercent%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0x45000000)).clickable { nightStandBy = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (standByEnabled) Icons.Rounded.Nightlight else Icons.Rounded.FlashlightOn, null, tint = Color.White)
                }

                GlassSurface(shape = RoundedCornerShape(999.dp), tintColor = Color(0x45FFFFFF), modifier = Modifier.clickable { onUnlock() }) {
                    Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LockOpen, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Unlock", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0x45000000)).clickable { onUnlock() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CameraAlt, null, tint = Color.White)
                }
            }
            Box(modifier = Modifier.size(width = 134.dp, height = 5.dp).clip(RoundedCornerShape(999.dp)).background(Color.White))
        }
    }
}
