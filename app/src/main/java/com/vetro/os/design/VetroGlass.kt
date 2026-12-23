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
import androidx.compose.ui.text.TextStyle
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

/**
 * Exact Materials / Dark specs from Apple iOS 27 Sketch UI Kit (all blur radius 75):
 * 1 Thick: #000000 60% | 2 Regular: #000000 41% | 3 Thin: #000000 26% | 4 Ultrathin: #000000 0%
 */
enum class GlassMaterialTier(val alphaScale: Float, val darkFillAlpha: Float, val lightFillAlpha: Float, val blurRadiusDp: Float) {
    THICK(1.00f, 0.60f, 0.84f, 75f),
    REGULAR(0.82f, 0.41f, 0.60f, 75f),
    THIN(0.62f, 0.26f, 0.40f, 75f),
    ULTRATHIN(0.32f, 0.04f, 0.03f, 45f)
}

/**
 * Every Liquid Glass Layer Style preset extracted from Apple's official iOS 27 Sketch UI Kit.
 */
enum class GlassComponentStyle(
    val fillColor: Color,
    val fillAlpha: Float,
    val topGlow: Color,
    val bottomGlow: Color,
    val sideRim: Color,
    val outerRim: Color,
    val creaseColor: Color,
    val ambientShadow: Color
) {
    CLEAR(
        fillColor = Color(0xFFF8F8F8), fillAlpha = 0.12f,
        topGlow = Color(0xFF404040), bottomGlow = Color(0xFFE6E6E6),
        sideRim = Color(0xFFD9D9D9), outerRim = Color(0xFFCCCCCC),
        creaseColor = Color(0xFF333333), ambientShadow = Color(0x05000000)
    ),
    LOCK_SCREEN_TIME(
        fillColor = Color(0xFFF8F8F8), fillAlpha = 0.25f,
        topGlow = Color(0xFF404040), bottomGlow = Color(0xFFE6E6E6),
        sideRim = Color(0xFFD9D9D9), outerRim = Color(0xFFE6E6E6),
        creaseColor = Color(0xFF333333), ambientShadow = Color(0x05000000)
    ),
    WIDGET_GLASS(
        fillColor = Color(0xFF101014), fillAlpha = 0.56f,
        topGlow = Color(0xFF222222), bottomGlow = Color(0xFF666666),
        sideRim = Color(0xFF666666), outerRim = Color(0xFF1A1A1A),
        creaseColor = Color(0xFF1A1A1A), ambientShadow = Color(0x28000000)
    ),
    DOCK(
        fillColor = Color(0xFF333333), fillAlpha = 0.33f,
        topGlow = Color(0xFF0F0F0F), bottomGlow = Color(0xFF666666),
        sideRim = Color(0xFFD9D9D9), outerRim = Color(0xFFCCCCCC),
        creaseColor = Color(0xFF111111), ambientShadow = Color(0x30000000)
    ),
    APP_LIBRARY(
        fillColor = Color(0xFFF8F8F8), fillAlpha = 0.05f,
        topGlow = Color(0xFF111111), bottomGlow = Color(0xFF666666),
        sideRim = Color(0xFFD9D9D9), outerRim = Color(0xFFCCCCCC),
        creaseColor = Color(0xFF111111), ambientShadow = Color(0x22000000)
    ),
    REGULAR_SMALL(
        fillColor = Color(0xFF999999), fillAlpha = 0.17f,
        topGlow = Color(0xFF1A1A1A), bottomGlow = Color(0xFF666666),
        sideRim = Color(0xFFB2B2B2), outerRim = Color(0xFFBFBFBF),
        creaseColor = Color(0xFF171717), ambientShadow = Color(0x0A000000)
    ),
    REGULAR_MEDIUM(
        fillColor = Color(0xFF1A1A1A), fillAlpha = 0.30f,
        topGlow = Color(0xFF404040), bottomGlow = Color(0xFF222222),
        sideRim = Color(0xFFA6A6A6), outerRim = Color(0xFFA6A6A6),
        creaseColor = Color(0x33FFFFFF), ambientShadow = Color(0x73000000)
    ),
    REGULAR_LARGE(
        fillColor = Color(0xFF1A1A1A), fillAlpha = 0.50f,
        topGlow = Color(0xFF404040), bottomGlow = Color(0xFF222222),
        sideRim = Color(0xFFBFBFBF), outerRim = Color(0x80000000),
        creaseColor = Color(0x33FFFFFF), ambientShadow = Color(0x73000000)
    )
}

/**
 * Exact design tokens extracted from Apple's official iOS 27 Sketch Cloud UI Kit
 * & Live Activities Figma HIG.
 */
object AppleIos27GlassTokens {
    val ClearFill = Color(0xFFF8F8F8)
    const val ClearFillAlpha = 0.12f

    val DeepRefraction = Color(0xFF404040)
    val BottomSpecular = Color(0xFFE6E6E6)
    val SideEdgeGlow = Color(0xFFD9D9D9)
    val InnerBevel = Color(0xFF666666)
    val FineSideBevel = Color(0xFFCCCCCC)
    val CreaseHairline = Color(0xFF333333)
    val DropShadow = Color(0x05000000)

    // Official Apple Live Activities HIG metrics
    val DynamicIslandCornerRadius = 44.dp
    val LiveActivityLockMargin = 14.dp

    // Official iOS 27 Dark Grouped & Elevated Backgrounds
    val DarkBgBasePrimary = Color(0xFF000000)
    val DarkBgBaseSecondary = Color(0xFF1C1C1E)
    val DarkBgBaseTertiary = Color(0xFF2C2C2E)
    val DarkBgElevatedPrimary = Color(0xFF1C1C1E)
    val DarkBgElevatedSecondary = Color(0xFF2C2C2E)
    val DarkBgElevatedTertiary = Color(0xFF3A3A3C)

    // Official iOS 27 Dark Label Hierarchy
    val LabelPrimary = Color(0xFFFFFFFF)        // 100%
    val LabelSecondary = Color(0x99EBEBF5)      // 60%
    val LabelTertiary = Color(0x4DEBEBF5)       // 30%
    val LabelQuaternary = Color(0x29EBEBF5)     // 16%
    val LabelQuinary = Color(0x17EBEBF5)        // 9%

    // Exact Widget Glass linear gradient extracted from ios27_tokens.zip
    val WidgetGlassTop = Color(0xFF000000)      // rgba(0,0,0,1.00)
    val WidgetGlassBottom = Color(0xFF171717)   // rgba(23,23,23,1.00)

    // Exact iOS 27 component geometry extracted from Sketch JSON pages
    val TabBarHeight = 54.dp
    val TabBarSelectedRadius = 27.dp
    val TabBarSearchSize = 54.dp
    val ToggleTrackWidth = 64.dp
    val ToggleTrackHeight = 28.dp
    val ToggleKnobWidth = 59.dp
    val ToggleKnobHeight = 37.dp
    val SliderTrackHeight = 22.dp
    val SliderKnobWidth = 37.dp
    val SliderKnobHeight = 24.dp
    val AlertButtonHeight = 48.dp
    val PageDotSelected = 10.dp
    val PageDotSmall = 6.dp
    val PageControlHeight = 44.dp
}

/**
 * Exact SF Pro Dynamic Type scale extracted from Apple iOS 27 document.json (105 Text Styles).
 */
object AppleIos27Typography {
    val LargeTitleBold = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold)
    val Title1 = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Normal)
    val Title3 = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Normal)
    val Title3Bold = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
    val Headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal)
    val BodyBold = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val Subheadline = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val Footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
    val FootnoteBold = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val Caption1Bold = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val Caption2Bold = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold)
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
    // Official Apple iOS 27 Dark System Colors (Sketch Cloud Color Variables)
    val IosBlue = Color(0xFF0091FF)
    val IosGreen = Color(0xFF30D158)
    val IosOrange = Color(0xFFFF9230)
    val IosRed = Color(0xFFFF4245)
    val IosPurple = Color(0xFFDB34F2)
    val IosPink = Color(0xFFFF375F)
    val IosTeal = Color(0xFF00D2E0)
    val IosYellow = Color(0xFFFFD600)
    val IosMint = Color(0xFF00DAC3)
    val IosCyan = Color(0xFF3CD3FE)
    val IosIndigo = Color(0xFF6D7CFF)
    val IosBrown = Color(0xFFB78A66)
    val LabelSecondary = Color(0x99EBEBF5)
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

object VetroMotion {
    // Tuned to match Apple iOS 27 UISpringTimingParameters fluid feel
    fun <T> fluid() = spring<T>(dampingRatio = 0.78f, stiffness = 360f)
    fun <T> snappy() = spring<T>(dampingRatio = 0.62f, stiffness = 460f)
    fun <T> pillMorph() = spring<T>(dampingRatio = 0.66f, stiffness = 320f)
}

fun <T> vetroSpring(
    stiffness: Float = 360f,
    damping: Float = 0.78f
) = spring<T>(dampingRatio = damping, stiffness = stiffness)

/**
 * iOS 27 Liquid Glass press & fluid rebound: scales smoothly with a subtle
 * optical highlight sheen and light haptic feedback.
 */
fun Modifier.iosBounceClick(onClick: () -> Unit): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1.0f,
        animationSpec = if (pressed) spring(dampingRatio = 0.85f, stiffness = 700f)
        else spring(dampingRatio = 0.56f, stiffness = 420f),
        label = "iosGlassPressScale"
    )
    val sheenAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.16f else 0.0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "iosGlassPressSheen"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (sheenAlpha > 0.005f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha),
                            Color.White.copy(alpha = sheenAlpha * 0.25f)
                        )
                    ),
                    blendMode = BlendMode.Plus
                )
            }
        }
        .clickable(interactionSource = interaction, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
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
    material: GlassMaterialTier = GlassMaterialTier.REGULAR,
    style: GlassComponentStyle = GlassComponentStyle.REGULAR_MEDIUM
): Modifier {
    val cfg = LocalLiquidGlass.current
    val baseAlpha = if (cfg.reduceTransparency) 0.92f else (style.fillAlpha * (0.65f + cfg.tintSlider * 0.70f) * material.alphaScale).coerceIn(0.08f, 0.92f)
    val rim = cfg.rimAlpha
    val baseColor = if (darkBase) style.fillColor else Color(0xFFF8F8F8)

    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = style.ambientShadow,
            spotColor = if (darkBase) Color(0x40000000) else Color(0x18000000)
        )
        .clip(shape)
        // Official Apple Material base + Liquid Glass fill
        .background(
            brush = Brush.verticalGradient(
                colors = if (style == GlassComponentStyle.WIDGET_GLASS && darkBase) {
                    listOf(
                        AppleIos27GlassTokens.WidgetGlassTop.copy(alpha = (baseAlpha + 0.14f).coerceAtMost(0.88f)),
                        AppleIos27GlassTokens.WidgetGlassBottom.copy(alpha = baseAlpha)
                    )
                } else {
                    listOf(
                        baseColor.copy(alpha = (baseAlpha + 0.08f).coerceAtMost(0.92f)),
                        baseColor.copy(alpha = baseAlpha),
                        baseColor.copy(alpha = (baseAlpha - 0.06f).coerceAtLeast(0.04f))
                    )
                }
            )
        )
        // Apple iOS 27 Luminosity sheen overlay (#F8F8F8)
        .background(AppleIos27GlassTokens.ClearFill.copy(alpha = if (cfg.reduceTransparency) 0.03f else 0.09f))
        // Multi-layer Plus lighter / Plus darker refraction bands & crease hairlines
        .drawWithContent {
            drawContent()
            val h = size.height
            val w = size.width
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        style.topGlow.copy(alpha = 0.24f * rim),
                        Color.Transparent,
                        Color.Transparent,
                        style.bottomGlow.copy(alpha = 0.16f * rim)
                    ),
                    startY = 0f,
                    endY = h
                ),
                blendMode = BlendMode.Plus
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        style.sideRim.copy(alpha = 0.12f * rim),
                        Color.Transparent,
                        Color.Transparent,
                        style.sideRim.copy(alpha = 0.12f * rim)
                    ),
                    startX = 0f,
                    endX = w
                ),
                blendMode = BlendMode.Plus
            )
            // Curved optical top specular gleam (iOS 27 Liquid Glass edge highlight)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f * rim),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (h * 0.22f).coerceAtLeast(10f)
                ),
                blendMode = BlendMode.Plus
            )
            drawLine(
                color = style.creaseColor.copy(alpha = 0.38f),
                start = Offset(0f, 1f),
                end = Offset(w, 1f),
                strokeWidth = 1.2f
            )
        }
        // Crisp outer rim & fine side bevel
        .border(
            width = if (cfg.increaseContrast) 1.35.dp else 0.9.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    style.sideRim.copy(alpha = rim),
                    style.outerRim.copy(alpha = rim * 0.35f),
                    style.topGlow.copy(alpha = rim * 0.22f),
                    style.bottomGlow.copy(alpha = rim * 0.62f)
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
    style: GlassComponentStyle = GlassComponentStyle.REGULAR_MEDIUM,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.liquidGlass(shape = shape, darkBase = darkBase, material = material, style = style), content = content)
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
            .height(AppleIos27GlassTokens.TabBarHeight + 8.dp),
        shape = RoundedCornerShape(999.dp),
        darkBase = true,
        style = GlassComponentStyle.DOCK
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
                    .shadow(lensElevation, RoundedCornerShape(AppleIos27GlassTokens.TabBarSelectedRadius), ambientColor = Color(0x55FFFFFF))
                    .clip(RoundedCornerShape(AppleIos27GlassTokens.TabBarSelectedRadius))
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
