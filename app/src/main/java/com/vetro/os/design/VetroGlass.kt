package com.vetro.os.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

class ContinuousSquircleShape(private val exponent: Double = 4.4) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val a = size.width / 2f
        val b = size.height / 2f
        val cx = a
        val cy = b
        val steps = 40
        val invExp = 2.0 / exponent
        for (i in 0..steps) {
            val theta = (2.0 * Math.PI * i) / steps
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (a * sign(ct) * abs(ct).pow(invExp)).toFloat()
            val y = cy + (b * sign(st) * abs(st).pow(invExp)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val IosIconSquircle: Shape = ContinuousSquircleShape(4.4)

enum class IconGlassStyle(val label: String) {
    DARK("Dark"),
    CLASSIC("Classic"),
    CLEAR("Clear"),
    TINTED("Tinted")
}

data class LiquidGlassConfig(
    val tintSlider: Float = 0.38f,
    val reduceTransparency: Boolean = false,
    val increaseContrast: Boolean = false,
    val iconStyle: IconGlassStyle = IconGlassStyle.DARK,
    val iconPackPackage: String? = null
) {
    val effectiveAlpha: Float
        get() = if (reduceTransparency) 0.92f else (0.18f + tintSlider * 0.54f).coerceIn(0.14f, 0.92f)

    val rimAlpha: Float
        get() = if (increaseContrast) 0.90f else (0.34f + (1f - tintSlider) * 0.34f).coerceIn(0.28f, 0.88f)
}

val LocalLiquidGlass = compositionLocalOf { LiquidGlassConfig() }

object VetroPalette {
    val IosBlue = Color(0xFF007AFF)
    val IosGreen = Color(0xFF34C759)
    val IosOrange = Color(0xFFFF9500)
    val IosRed = Color(0xFFFF3B30)
    val IosPurple = Color(0xFFAF52DE)
    val IosPink = Color(0xFFFF2D55)
    val IosTeal = Color(0xFF5AC8FA)
    val IosYellow = Color(0xFFFFCC00)
    val LabelSecondary = Color(0xCBEBEBF5)
}

/**
 * Wallpaper presets: default uses the phone's REAL live wallpaper (Color.Transparent).
 * Additional options are clean SOLID non-gradient colors only.
 */
object VetroWallpapers {
    val presets: List<Pair<String, Color>> = listOf(
        "Live" to Color.Transparent,
        "OLED" to Color(0xFF000000),
        "Graphite" to Color(0xFF1C1C1E),
        "Charcoal" to Color(0xFF2C2C2E)
    )
}

fun <T> vetroSpring(
    stiffness: Float = Spring.StiffnessMediumLow,
    damping: Float = 0.68f
) = spring<T>(dampingRatio = damping, stiffness = stiffness)

fun Modifier.iosBounceClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1.0f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "iosBounce"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

@Composable
fun ProvideLiquidGlass(config: LiquidGlassConfig, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLiquidGlass provides config, content = content)
}

@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(28.dp),
    darkBase: Boolean = true,
    elevation: Dp = 10.dp
): Modifier {
    val cfg = LocalLiquidGlass.current
    val alpha = cfg.effectiveAlpha
    val rim = cfg.rimAlpha
    val baseColor = if (darkBase) Color(0xFF14161A) else Color(0xFFF2F2F7)

    return this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = Color(0x55000000))
        .clip(shape)
        .background(baseColor.copy(alpha = alpha))
        .border(
            width = if (cfg.increaseContrast) 1.3.dp else 0.85.dp,
            color = Color.White.copy(alpha = rim),
            shape = shape
        )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    darkBase: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.liquidGlass(shape = shape, darkBase = darkBase), content = content)
}

data class LiquidTabItem(val label: String, val icon: ImageVector)

/**
 * Real finger-draggable Liquid Glass capsule bar with velocity-based droplet stretch & spring snap.
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<LiquidTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = LocalLiquidGlass.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }
    var tapGliding by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex) {
        tapGliding = true
        delay(220)
        tapGliding = false
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(64.dp),
        shape = RoundedCornerShape(999.dp),
        darkBase = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val tabCount = tabs.size
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val tabWidthDp = maxWidth / tabCount
            val tabWidthPx = totalWidthPx / tabCount
            val targetPx = (selectedIndex * tabWidthPx).coerceIn(0f, (tabCount - 1) * tabWidthPx)

            val animatedPx by animateFloatAsState(
                targetValue = if (isDragging) dragOffsetPx else targetPx,
                animationSpec = if (isDragging) spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.85f)
                else spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
                label = "glassLensPx"
            )

            val stretching = isDragging || tapGliding
            val lensScaleX by animateFloatAsState(
                targetValue = if (isDragging) (1.14f + dragVelocityStretch).coerceAtMost(1.30f) else if (tapGliding) 1.24f else 1.0f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                label = "lensStretchX"
            )
            val lensScaleY by animateFloatAsState(
                targetValue = if (stretching) 0.88f else 1.02f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                label = "lensStretchY"
            )
            val lensElevation by animateDpAsState(
                targetValue = if (stretching) 14.dp else 6.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "lensElev"
            )

            // Active draggable & gliding glass lens
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedPx.roundToInt(), 0) }
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                    }
                    .shadow(lensElevation, RoundedCornerShape(999.dp), ambientColor = Color(0x55FFFFFF))
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = (0.24f + cfg.tintSlider * 0.14f).coerceIn(0.20f, 0.45f)))
                    .border(
                        width = if (stretching) 1.4.dp else 1.0.dp,
                        color = Color.White.copy(alpha = if (stretching) 0.88f else 0.55f),
                        shape = RoundedCornerShape(999.dp)
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabCount, tabWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                dragOffsetPx = (startOffset.x - tabWidthPx / 2f)
                                    .coerceIn(0f, (tabCount - 1) * tabWidthPx)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetPx = (dragOffsetPx + dragAmount)
                                    .coerceIn(0f, (tabCount - 1) * tabWidthPx)
                                dragVelocityStretch = (abs(dragAmount) / 140f).coerceIn(0f, 0.16f)
                                val hovered = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabCount - 1)
                                if (hovered != selectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(hovered)
                                }
                            },
                            onDragEnd = {
                                val snapped = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabCount - 1)
                                onSelect(snapped)
                                isDragging = false
                                dragVelocityStretch = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragVelocityStretch = 0f
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, item ->
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val isSelected = index == selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 1.18f else if (isSelected) 1.08f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                        label = "tabScale$index"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clickable(interactionSource = interaction, indication = null) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) Color.White else Color(0xA6EBEBF5),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = item.label,
                            color = if (isSelected) Color.White else Color(0xA6EBEBF5),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
