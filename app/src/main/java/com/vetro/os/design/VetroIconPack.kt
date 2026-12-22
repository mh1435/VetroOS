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
    val backgroundColor: Color,
    val tint: Color = Color.White
)

/**
 * Clean SOLID flat color iOS icon fallback pack (zero gradients).
 * Users can also load ANY third-party Android icon pack (appfilter.xml) from Settings.
 */
object VetroIconPack {
    fun resolve(label: String, packageName: String): VetroIconStyleSpec? {
        val key = "$label $packageName".lowercase()
        return when {
            "whatsapp" in key -> VetroIconStyleSpec(Icons.Rounded.ChatBubble, Color(0xFF25D366))
            "telegram" in key -> VetroIconStyleSpec(Icons.Rounded.Send, Color(0xFF229ED9))
            "discord" in key -> VetroIconStyleSpec(Icons.Rounded.Forum, Color(0xFF5865F2))
            "instagram" in key -> VetroIconStyleSpec(Icons.Rounded.Photo, Color(0xFFE1306C))
            "youtube" in key -> VetroIconStyleSpec(Icons.Rounded.PlayArrow, Color(0xFFFF0000))
            "tiktok" in key || "musically" in key -> VetroIconStyleSpec(Icons.Rounded.VideoLibrary, Color(0xFF111114))
            "spotify" in key -> VetroIconStyleSpec(Icons.Rounded.MusicNote, Color(0xFF1DB954))
            "music" in key -> VetroIconStyleSpec(Icons.Rounded.MusicNote, Color(0xFFFA2D48))
            "chrome" in key || "browser" in key || "safari" in key -> VetroIconStyleSpec(Icons.Rounded.Explore, Color(0xFF007AFF))
            "play store" in key || "vending" in key -> VetroIconStyleSpec(Icons.Rounded.Shop, Color(0xFF0A84FF))
            "camera" in key -> VetroIconStyleSpec(Icons.Rounded.CameraAlt, Color(0xFF3A3A3C))
            "gallery" in key || "photos" in key -> VetroIconStyleSpec(Icons.Rounded.Photo, Color(0xFFFFFFFF), tint = Color(0xFF007AFF))
            "phone" in key || "dialer" in key -> VetroIconStyleSpec(Icons.Rounded.Phone, Color(0xFF34C759))
            "message" in key || "sms" in key -> VetroIconStyleSpec(Icons.Rounded.ChatBubble, Color(0xFF34C759))
            "calendar" in key -> VetroIconStyleSpec(Icons.Rounded.CalendarMonth, Color(0xFFFFFFFF), tint = Color(0xFFFF3B30))
            "clock" in key || "alarm" in key -> VetroIconStyleSpec(Icons.Rounded.Schedule, Color(0xFF1C1C1E))
            "calculator" in key -> VetroIconStyleSpec(Icons.Rounded.Calculate, Color(0xFFFF9500))
            "note" in key -> VetroIconStyleSpec(Icons.Rounded.Notes, Color(0xFFFFCC00))
            "maps" in key -> VetroIconStyleSpec(Icons.Rounded.Map, Color(0xFF30D158))
            "zarchiver" in key || "files" in key || "file manager" in key -> VetroIconStyleSpec(Icons.Rounded.Folder, Color(0xFF007AFF))
            "termux" in key -> VetroIconStyleSpec(Icons.Rounded.Terminal, Color(0xFF161618))
            "github" in key -> VetroIconStyleSpec(Icons.Rounded.Code, Color(0xFF1F2328))
            "magisk" in key -> VetroIconStyleSpec(Icons.Rounded.Security, Color(0xFF00AF9B))
            "settings" in key -> VetroIconStyleSpec(Icons.Rounded.Settings, Color(0xFF8E8E93))
            "google" in key -> VetroIconStyleSpec(Icons.Rounded.Public, Color(0xFF4285F4))
            else -> null
        }
    }
}
