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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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

enum class GlassMaterialTier(val alphaScale: Float, val darkFillAlpha: Float, val lightFillAlpha: Float) {
    THICK(1.00f, 0.78f, 0.74f),
    REGULAR(0.84f, 0.56f, 0.52f),
    THIN(0.64f, 0.34f, 0.32f),
    ULTRATHIN(0.42f, 0.18f, 0.16f)
}

/**
 * Exact design tokens extracted from Apple's official iOS 27 Sketch Cloud UI Kit:
 * Layer Style: "Liquid Glass / Clear" (fill #F8F8F8 @ 12% Luminosity + 13 layered
 * Plus lighter / Plus darker refraction & specular shadows).
 */
object AppleIos27GlassTokens {
    val ClearFill = Color(0xFFF8F8F8)
    const val ClearFillAlpha = 0.12f

    // Layered shadow & rim tones from "Liquid Glass / Clear"
    val DeepRefraction = Color(0xFF404040)      // Y: ±40, Blur: 20, Spread: -40
    val BottomSpecular = Color(0xFFE6E6E6)      // Y: 40, Blur: 30, Spread: -40
    val SideEdgeGlow = Color(0xFFD9D9D9)        // X: ±20, Blur: 20, Spread: -30 & 0.5 rim
    val InnerBevel = Color(0xFF666666)          // Y: ±4, Blur: 0.5, Spread: -4
    val FineSideBevel = Color(0xFFCCCCCC)       // X: ±1.25, Blur: 0, Spread: -0.75
    val CreaseHairline = Color(0xFF333333)      // Y: ±1, Blur: 0, Spread: 0
    val DropShadow = Color(0x05000000)          // #000000 @ 2%, Y: 8, Blur: 15

    // Official Apple Live Activities HIG metrics
    val DynamicIslandCornerRadius = 44.dp       // HIG spec (template uses 48pt)
    val LiveActivityLockMargin = 14.dp          // HIG spec (template uses 18pt)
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
    elevation: Dp = 8.dp,
    material: GlassMaterialTier = GlassMaterialTier.REGULAR
): Modifier {
    val cfg = LocalLiquidGlass.current
    val alpha = if (cfg.reduceTransparency) 0.92f else (cfg.effectiveAlpha * material.alphaScale).coerceIn(0.10f, 0.92f)
    val rim = cfg.rimAlpha
    val baseColor = if (darkBase) Color(0xFF14161A) else Color(0xFFF8F8F8)

    val specTop = (alpha + 0.10f).coerceAtMost(0.92f)
    val specBot = (alpha - 0.08f).coerceAtLeast(0.06f)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = AppleIos27GlassTokens.DropShadow,
            spotColor = Color(0x38000000)
        )
        .clip(shape)
        // Base optical material tier
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    baseColor.copy(alpha = specTop),
                    baseColor.copy(alpha = alpha),
                    baseColor.copy(alpha = specBot)
                )
            )
        )
        // Apple iOS 27 "Liquid Glass / Clear" fill (#F8F8F8 @ 12% Luminosity sheen)
        .background(AppleIos27GlassTokens.ClearFill.copy(alpha = if (cfg.reduceTransparency) 0.04f else AppleIos27GlassTokens.ClearFillAlpha))
        // Multi-layer Plus lighter / Plus darker refraction bands & specular bevels
        .drawWithContent {
            drawContent()
            val h = size.height
            val w = size.width
            // Top & bottom deep refraction (#404040 Y:±40) + bottom specular (#E6E6E6)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AppleIos27GlassTokens.DeepRefraction.copy(alpha = 0.22f * rim),
                        Color.Transparent,
                        Color.Transparent,
                        AppleIos27GlassTokens.BottomSpecular.copy(alpha = 0.14f * rim)
                    ),
                    startY = 0f,
                    endY = h
                ),
                blendMode = BlendMode.Plus
            )
            // Horizontal side edge glow (#D9D9D9 X:±20)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = 0.12f * rim),
                        Color.Transparent,
                        Color.Transparent,
                        AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = 0.12f * rim)
                    ),
                    startX = 0f,
                    endX = w
                ),
                blendMode = BlendMode.Plus
            )
            // Fine top/bottom crease hairlines (#333333 Y:±1)
            drawLine(
                color = AppleIos27GlassTokens.CreaseHairline.copy(alpha = 0.30f),
                start = Offset(0f, 1f),
                end = Offset(w, 1f),
                strokeWidth = 1f
            )
        }
        // Crisp outer rim (#D9D9D9 0.5dp+) & fine side bevel (#CCCCCC)
        .border(
            width = if (cfg.increaseContrast) 1.35.dp else 0.9.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = rim),
                    AppleIos27GlassTokens.FineSideBevel.copy(alpha = rim * 0.32f),
                    AppleIos27GlassTokens.InnerBevel.copy(alpha = rim * 0.20f),
                    AppleIos27GlassTokens.BottomSpecular.copy(alpha = rim * 0.65f)
                )
            ),
            shape = shape
        )
}

/**
 * iOS 27 ScrollEdgeEffect (.soft / .hard) helper for toolbars, tab bars & sheet headers.
 */
fun Modifier.iosScrollEdgeEffect(
    topEdge: Boolean = false,
    soft: Boolean = true,
    tint: Color = Color(0xFF0A0B0E)
): Modifier = drawWithContent {
    drawContent()
    val bandHeight = if (soft) size.height * 0.28f else 2.dp.toPx()
    if (topEdge) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (soft) listOf(tint.copy(alpha = 0.42f), Color.Transparent)
                else listOf(Color(0x55FFFFFF), Color(0x55FFFFFF)),
                startY = 0f,
                endY = bandHeight
            )
        )
    } else {
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (soft) listOf(Color.Transparent, tint.copy(alpha = 0.46f))
                else listOf(Color(0x44FFFFFF), Color(0x44FFFFFF)),
                startY = size.height - bandHeight,
                endY = size.height
            )
        )
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    darkBase: Boolean = true,
    material: GlassMaterialTier = GlassMaterialTier.REGULAR,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.liquidGlass(shape = shape, darkBase = darkBase, material = material), content = content)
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
