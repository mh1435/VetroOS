package com.vetro.os.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.vetroSpring
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class IslandNotification(
    val title: String,
    val text: String,
    val packageName: String
)

object IslandBridge {
    private val _latestNotification = MutableStateFlow<IslandNotification?>(null)
    val latestNotification: StateFlow<IslandNotification?> = _latestNotification

    fun postNotification(title: String, text: String, packageName: String) {
        _latestNotification.value = IslandNotification(title, text, packageName)
    }

    fun clearNotification() {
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
    val shape = RoundedCornerShape(if (expanded) 34.dp else 999.dp)

    Box(
        modifier = modifier
            .animateContentSize(animationSpec = vetroSpring(damping = 0.72f))
            .clip(shape)
            .background(Color.Black)
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0x55FFFFFF), Color(0x14FFFFFF))
                ),
                shape = shape
            )
            .clickable { onToggleExpand() }
            .padding(
                horizontal = if (expanded) 18.dp else 14.dp,
                vertical = if (expanded) 14.dp else 8.dp
            )
    ) {
        AnimatedContent(
            targetState = Pair(mode, expanded),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "islandContent"
        ) { (activeMode, isExp) ->
            if (!isExp) {
                when (activeMode) {
                    IslandMode.IDLE -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF191F2E))
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0E1320))
                        )
                    }

                    IslandMode.MEDIA -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(VetroPalette.IosPurple, VetroPalette.IosPink)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.width(34.dp))
                        MiniWaveform(active = isPlaying)
                    }

                    IslandMode.TIMER -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = VetroPalette.IosOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(24.dp))
                        Text(
                            text = formatTimer(timerSecondsLeft),
                            color = VetroPalette.IosOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IslandMode.CHARGING -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = VetroPalette.IosGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(20.dp))
                        Text(
                            text = "$batteryPercent%",
                            color = VetroPalette.IosGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IslandMode.NOTIFICATION -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Notifications, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(16.dp))
                        Text(
                            text = notification?.title ?: "New Alert",
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth(0.92f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            when (activeMode) {
                                                IslandMode.TIMER -> listOf(VetroPalette.IosOrange, VetroPalette.IosRed)
                                                IslandMode.CHARGING -> listOf(VetroPalette.IosGreen, VetroPalette.IosTeal)
                                                else -> listOf(VetroPalette.IosPurple, VetroPalette.IosBlue)
                                            }
                                        )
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
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "Timer Running"
                                        IslandMode.CHARGING -> "Fast Charging"
                                        IslandMode.NOTIFICATION -> notification?.title ?: "Notification"
                                        else -> trackTitle
                                    },
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (activeMode) {
                                        IslandMode.TIMER -> "${formatTimer(timerSecondsLeft)} remaining"
                                        IslandMode.CHARGING -> "$batteryPercent% • Optimized"
                                        IslandMode.NOTIFICATION -> notification?.text ?: "Tap to dismiss"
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

                    Spacer(modifier = Modifier.height(10.dp))

                    if (activeMode == IslandMode.NOTIFICATION) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x33FFFFFF))
                                    .clickable { onDismissNotification() }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Clear", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(onClick = {}) { Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White) }
                            IconButton(onClick = onTogglePlay) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            IconButton(onClick = {}) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White) }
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
    val bar1 by transition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.9f, 0.3f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (active) (16 * fraction).dp else 5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(VetroPalette.IosPink)
            )
        }
    }
}

fun formatTimer(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)
