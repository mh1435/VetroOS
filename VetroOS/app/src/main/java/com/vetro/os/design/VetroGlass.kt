package com.vetro.os.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * True continuous-curvature Apple iOS Squircle (superellipse |x|^n + |y|^n = 1).
 */
class ContinuousSquircleShape(private val exponent: Double = 4.2) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val a = size.width / 2f
        val b = size.height / 2f
        val cx = a
        val cy = b
        val steps = 64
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
    CLASSIC("Classic"),
    CLEAR("Clear"),
    TINTED("Tinted")
}

data class LiquidGlassConfig(
    /** iOS 27 Liquid Glass Slider: 0f = ultraclear, 0.5f = default, 1f = fully tinted */
    val tintSlider: Float = 0.40f,
    val reduceTransparency: Boolean = false,
    val increaseContrast: Boolean = false,
    val iconStyle: IconGlassStyle = IconGlassStyle.CLASSIC
) {
    val effectiveAlpha: Float
        get() = if (reduceTransparency) 0.90f else (0.12f + tintSlider * 0.56f).coerceIn(0.10f, 0.90f)

    val rimAlpha: Float
        get() = if (increaseContrast) 0.94f else (0.44f + (1f - tintSlider) * 0.36f).coerceIn(0.36f, 0.92f)
}

val LocalLiquidGlass = compositionLocalOf { LiquidGlassConfig() }

object VetroPalette {
    val IosBlue = Color(0xFF0A84FF)
    val IosGreen = Color(0xFF30D158)
    val IosOrange = Color(0xFFFF9F0A)
    val IosRed = Color(0xFFFF453A)
    val IosPurple = Color(0xFFBF5AF2)
    val IosPink = Color(0xFFFF375F)
    val IosTeal = Color(0xFF64D2FF)
    val IosYellow = Color(0xFFFFD60A)
    val LabelSecondary = Color(0xC2EBEBF5)
}

object VetroWallpapers {
    val presets: List<Pair<String, List<Color>>> = listOf(
        "iOS 27" to listOf(Color(0xFF07112B), Color(0xFF144B9E), Color(0xFF6F2E94), Color(0xFF070C1A)),
        "Liquid" to listOf(Color(0xFF062133), Color(0xFF0E7490), Color(0xFF1D4ED8), Color(0xFF050F1E)),
        "Rose" to listOf(Color(0xFF280B24), Color(0xFFA02A66), Color(0xFF3D246C), Color(0xFF0D0816)),
        "Titanium" to listOf(Color(0xFF12151E), Color(0xFF343E54), Color(0xFF1A202C), Color(0xFF07090E))
    )
}

fun <T> vetroSpring(
    stiffness: Float = Spring.StiffnessMediumLow,
    damping: Float = 0.70f
) = spring<T>(dampingRatio = damping, stiffness = stiffness)

/**
 * Smooth iOS press-squish bounce animation for icons, tiles & buttons.
 */
fun Modifier.iosBounceClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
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
    darkBase: Boolean = false,
    elevation: Dp = 12.dp
): Modifier {
    val cfg = LocalLiquidGlass.current
    val alpha = cfg.effectiveAlpha
    val rim = cfg.rimAlpha
    val baseColor = if (darkBase) Color(0xFF121826) else Color(0xFFFFFFFF)
    val topAlpha = (alpha + if (darkBase) 0.14f else 0.18f).coerceAtMost(0.95f)
    val midAlpha = alpha.coerceIn(0.08f, 0.90f)
    val botAlpha = (alpha - 0.08f).coerceAtLeast(0.06f)

    return this
        .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = Color(0x4A000000))
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = topAlpha),
                    baseColor.copy(alpha = midAlpha),
                    baseColor.copy(alpha = botAlpha)
                )
            )
        )
        .border(
            width = if (cfg.increaseContrast) 1.35.dp else 0.95.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rim),
                    Color.White.copy(alpha = rim * 0.28f),
                    Color.White.copy(alpha = rim * 0.12f),
                    Color.White.copy(alpha = rim * 0.48f)
                )
            ),
            shape = shape
        )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    darkBase: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.liquidGlass(shape = shape, darkBase = darkBase), content = content)
}

data class LiquidTabItem(val label: String, val icon: ImageVector)

/**
 * Signature iOS 26/27 Liquid Glass floating capsule bar with REAL gliding droplet stretch physics!
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<LiquidTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = LocalLiquidGlass.current
    var isGliding by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex) {
        isGliding = true
        delay(170)
        isGliding = false
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(68.dp),
        shape = RoundedCornerShape(999.dp),
        darkBase = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorX by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
                label = "liquidLensX"
            )
            val lensScaleX by animateFloatAsState(
                targetValue = if (isGliding) 1.24f else 1.0f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                label = "liquidLensStretchX"
            )
            val lensScaleY by animateFloatAsState(
                targetValue = if (isGliding) 0.88f else 1.03f,
                animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
                label = "liquidLensSquishY"
            )

            // Gliding Liquid Glass Lens Pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                    }
                    .shadow(10.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x66FFFFFF))
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.40f + cfg.tintSlider * 0.16f).coerceAtMost(0.62f)),
                                Color.White.copy(alpha = (0.18f + cfg.tintSlider * 0.12f).coerceAtMost(0.44f)),
                                Color.White.copy(alpha = 0.28f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.90f),
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.50f)
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
            )

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { index, item ->
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 1.18f else if (index == selectedIndex) 1.06f else 0.95f,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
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
                            .clickable(interactionSource = interaction, indication = null) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (index == selectedIndex) Color.White else Color(0xA6EBEBF5),
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = item.label,
                            color = if (index == selectedIndex) Color.White else Color(0xA6EBEBF5),
                            fontSize = 10.sp,
                            fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
