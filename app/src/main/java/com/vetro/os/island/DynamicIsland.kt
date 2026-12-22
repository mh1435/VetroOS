package com.vetro.os.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.AppleIos27GlassTokens
import com.vetro.os.controlcenter.dispatchRealMediaKey
import androidx.compose.ui.platform.LocalContext
import android.view.KeyEvent
import com.vetro.os.design.VetroPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class IslandNotification(
    val id: Long,
    val title: String,
    val text: String,
    val packageName: String,
    val timeLabel: String
)

object IslandBridge {
    private val _latestNotification = MutableStateFlow<IslandNotification?>(null)
    val latestNotification: StateFlow<IslandNotification?> = _latestNotification

    private val _inbox = MutableStateFlow<List<IslandNotification>>(
        listOf(
            IslandNotification(1L, "VetroOS 14.0", "Blur bug fixed, real media keys & 10+ real Android settings wired.", "com.vetro.os", "now")
        )
    )
    val inbox: StateFlow<List<IslandNotification>> = _inbox

    fun postNotification(title: String, text: String, packageName: String) {
        val item = IslandNotification(System.currentTimeMillis(), title, text, packageName, "now")
        _latestNotification.value = item
        _inbox.value = (listOf(item) + _inbox.value).take(20)
    }

    fun clearBanner() {
        _latestNotification.value = null
    }

    fun removeFromInbox(id: Long) {
        _inbox.value = _inbox.value.filterNot { it.id == id }
    }

    fun clearAll() {
        _inbox.value = emptyList()
        _latestNotification.value = null
    }
}

enum class IslandMode { IDLE, MEDIA, TIMER, NOTIFICATION, CHARGING }

@Composable
fun DynamicIsland(
    mode: IslandMode,
    expanded: Boolean,
    isPlaying: Boolean,
    trackTitle: String,
    artist: String,
    timerSecondsLeft: Int,
    batteryPercent: Int,
    notification: IslandNotification?,
    onToggleExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onDismissNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(if (expanded) AppleIos27GlassTokens.DynamicIslandCornerRadius else 999.dp)

    Box(
        modifier = modifier
            .animateContentSize(animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow))
            .clip(shape)
            .background(Color(0xFF0A0A0C))
            .border(width = 0.85.dp, color = AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = 0.34f), shape = shape)
            .clickable { onToggleExpand() }
            .padding(horizontal = if (expanded) AppleIos27GlassTokens.LiveActivityLockMargin else 12.dp, vertical = if (expanded) 12.dp else 6.dp)
    ) {
        AnimatedContent(
            targetState = Pair(mode, expanded),
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.90f, animationSpec = spring(dampingRatio = 0.65f))) togetherWith fadeOut(tween(120))
            },
            label = "islandMorph"
        ) { (activeMode, isExp) ->
            if (!isExp) {
                when (activeMode) {
                    IslandMode.IDLE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF1E222B)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF11151C)))
                    }
                    IslandMode.MEDIA -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.size(19.dp).clip(CircleShape).background(VetroPalette.IosPink), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                        MiniWaveform(active = isPlaying)
                    }
                    IslandMode.TIMER -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Timer, null, tint = VetroPalette.IosOrange, modifier = Modifier.size(15.dp))
                        Text(formatTimer(timerSecondsLeft), color = VetroPalette.IosOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IslandMode.CHARGING -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = VetroPalette.IosGreen, modifier = Modifier.size(15.dp))
                        Text("$batteryPercent%", color = VetroPalette.IosGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IslandMode.NOTIFICATION -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Notifications, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(14.dp))
                        Text(notification?.title ?: "Alert", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth(0.90f)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(
                                    when (activeMode) {
                                        IslandMode.TIMER -> VetroPalette.IosOrange
                                        IslandMode.CHARGING -> VetroPalette.IosGreen
                                        IslandMode.NOTIFICATION -> VetroPalette.IosBlue
                                        else -> VetroPalette.IosPink
                                    }
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (activeMode) {
                                        IslandMode.TIMER -> Icons.Rounded.Timer
                                        IslandMode.CHARGING -> Icons.Rounded.BatteryChargingFull
                                        IslandMode.NOTIFICATION -> Icons.Rounded.Notifications
                                        else -> Icons.Rounded.GraphicEq
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "Timer Running"
                                        IslandMode.CHARGING -> "Charging"
                                        IslandMode.NOTIFICATION -> notification?.title ?: "Notification"
                                        else -> trackTitle
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "${formatTimer(timerSecondsLeft)} remaining"
                                        IslandMode.CHARGING -> "$batteryPercent%"
                                        IslandMode.NOTIFICATION -> notification?.text ?: "Tap Clear to dismiss"
                                        else -> artist
                                    },
                                    color = VetroPalette.LabelSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (activeMode == IslandMode.MEDIA || activeMode == IslandMode.IDLE) {
                            MiniWaveform(active = isPlaying)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (activeMode == IslandMode.NOTIFICATION) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0x33FFFFFF)).clickable { onDismissNotification() }.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                Text("Clear", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            IconButton(onClick = { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White) }
                            IconButton(onClick = { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); onTogglePlay() }) { Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                            IconButton(onClick = { dispatchRealMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWaveform(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val bar1 by transition.animateFloat(0.32f, 1f, infiniteRepeatable(tween(400, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.95f, 0.28f, infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.40f, 0.92f, infiniteRepeatable(tween(470, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(modifier = Modifier.width(2.5.dp).height(if (active) (13 * fraction).dp else 4.dp).clip(RoundedCornerShape(999.dp)).background(VetroPalette.IosPink))
        }
    }
}

fun formatTimer(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)
