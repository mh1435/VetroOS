package com.vetro.os.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class VetroIconStyleSpec(
    val icon: ImageVector,
    val gradient: List<Color>,
    val tint: Color = Color.White
)

/**
 * Built-in iOS Icon Pack mapping popular Android apps to cohesive iOS squircle vectors & gradients.
 */
object VetroIconPack {
    fun resolve(label: String, packageName: String): VetroIconStyleSpec? {
        val key = "$label $packageName".lowercase()
        return when {
            "whatsapp" in key -> VetroIconStyleSpec(Icons.Rounded.ChatBubble, listOf(Color(0xFF4CE578), Color(0xFF1E9E45)))
            "telegram" in key -> VetroIconStyleSpec(Icons.Rounded.Send, listOf(Color(0xFF3FB8FF), Color(0xFF0A7EC2)))
            "discord" in key -> VetroIconStyleSpec(Icons.Rounded.Forum, listOf(Color(0xFF7289FF), Color(0xFF4E5BD6)))
            "instagram" in key -> VetroIconStyleSpec(Icons.Rounded.Photo, listOf(Color(0xFFFFA930), Color(0xFFE1306C), Color(0xFF833AB4)))
            "youtube" in key -> VetroIconStyleSpec(Icons.Rounded.PlayArrow, listOf(Color(0xFFFF453A), Color(0xFFD70015)))
            "tiktok" in key || "musically" in key -> VetroIconStyleSpec(Icons.Rounded.VideoLibrary, listOf(Color(0xFF23252C), Color(0xFF090A0D)))
            "spotify" in key || "music" in key -> VetroIconStyleSpec(Icons.Rounded.MusicNote, listOf(Color(0xFFFF375F), Color(0xFFD70040)))
            "chrome" in key || "browser" in key || "safari" in key -> VetroIconStyleSpec(Icons.Rounded.Explore, listOf(Color(0xFF5AD2FF), Color(0xFF0A84FF)))
            "play store" in key || "vending" in key -> VetroIconStyleSpec(Icons.Rounded.Shop, listOf(Color(0xFF3FA9FF), Color(0xFF0055D4)))
            "camera" in key -> VetroIconStyleSpec(Icons.Rounded.CameraAlt, listOf(Color(0xFF636366), Color(0xFF2C2C2E)))
            "gallery" in key || "photos" in key -> VetroIconStyleSpec(Icons.Rounded.Photo, listOf(Color(0xFFFF6B8B), Color(0xFFBF5AF2)))
            "phone" in key || "dialer" in key -> VetroIconStyleSpec(Icons.Rounded.Phone, listOf(Color(0xFF34C759), Color(0xFF1F8A3A)))
            "message" in key || "sms" in key -> VetroIconStyleSpec(Icons.Rounded.ChatBubble, listOf(Color(0xFF34C759), Color(0xFF0FA958)))
            "calendar" in key -> VetroIconStyleSpec(Icons.Rounded.CalendarMonth, listOf(Color(0xFFFFFFFF), Color(0xFFE5E5EA)), tint = Color(0xFFFF3B30))
            "clock" in key || "alarm" in key -> VetroIconStyleSpec(Icons.Rounded.Schedule, listOf(Color(0xFF2C2C2E), Color(0xFF0F0F12)))
            "calculator" in key -> VetroIconStyleSpec(Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)))
            "note" in key -> VetroIconStyleSpec(Icons.Rounded.Notes, listOf(Color(0xFFFFD60A), Color(0xFFE0A800)))
            "maps" in key -> VetroIconStyleSpec(Icons.Rounded.Map, listOf(Color(0xFF34C759), Color(0xFF0A84FF)))
            "zarchiver" in key || "files" in key || "file manager" in key -> VetroIconStyleSpec(Icons.Rounded.Folder, listOf(Color(0xFF5AC8FA), Color(0xFF0A84FF)))
            "termux" in key -> VetroIconStyleSpec(Icons.Rounded.Terminal, listOf(Color(0xFF2B2F3A), Color(0xFF0C0E13)))
            "github" in key -> VetroIconStyleSpec(Icons.Rounded.Code, listOf(Color(0xFF3A3D47), Color(0xFF111318)))
            "magisk" in key -> VetroIconStyleSpec(Icons.Rounded.Security, listOf(Color(0xFF32D79B), Color(0xFF007A6B)))
            "settings" in key -> VetroIconStyleSpec(Icons.Rounded.Settings, listOf(Color(0xFF8E8E93), Color(0xFF505056)))
            "google" in key -> VetroIconStyleSpec(Icons.Rounded.Public, listOf(Color(0xFF4285F4), Color(0xFF0A84FF)))
            else -> null
        }
    }
}
