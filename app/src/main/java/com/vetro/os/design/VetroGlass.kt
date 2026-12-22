package com.vetro.os.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object VetroPalette {
    val IosBlue = Color(0xFF0A84FF)
    val IosGreen = Color(0xFF30D158)
    val IosOrange = Color(0xFFFF9F0A)
    val IosRed = Color(0xFFFF453A)
    val IosPurple = Color(0xFFBF5AF2)
    val IosPink = Color(0xFFFF375F)
    val IosTeal = Color(0xFF64D2FF)
    val IosYellow = Color(0xFFFFD60A)

    val GlassLightTint = Color(0x38FFFFFF)
    val LabelSecondary = Color(0xB8EBEBF5)
}

object VetroWallpapers {
    val presets: List<Pair<String, List<Color>>> = listOf(
        "iOS Aurora" to listOf(
            Color(0xFF0A1432),
            Color(0xFF1A4B9C),
            Color(0xFF6B2D8A),
            Color(0xFF090E1D)
        ),
        "Titanium" to listOf(
            Color(0xFF13161E),
            Color(0xFF323C50),
            Color(0xFF1B212D),
            Color(0xFF07090E)
        ),
        "Sunset Glass" to listOf(
            Color(0xFF280B24),
            Color(0xFF9C2E62),
            Color(0xFF3D246C),
            Color(0xFF0D0816)
        ),
        "Arctic Sky" to listOf(
            Color(0xFF062030),
            Color(0xFF0F728A),
            Color(0xFF1B4578),
            Color(0xFF061322)
        )
    )
}

fun <T> vetroSpring(
    stiffness: Float = Spring.StiffnessMediumLow,
    damping: Float = 0.76f
) = spring<T>(dampingRatio = damping, stiffness = stiffness)

fun Modifier.vetroGlass(
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color = VetroPalette.GlassLightTint,
    rimAlpha: Float = 0.58f,
    elevation: Dp = 10.dp
): Modifier = this
    .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = Color(0x44000000))
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                tintColor.copy(alpha = (tintColor.alpha + 0.16f).coerceAtMost(0.94f)),
                tintColor,
                tintColor.copy(alpha = (tintColor.alpha - 0.08f).coerceAtLeast(0.08f))
            )
        )
    )
    .border(
        width = 0.9.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = rimAlpha),
                Color.White.copy(alpha = rimAlpha * 0.25f),
                Color.White.copy(alpha = rimAlpha * 0.08f)
            )
        ),
        shape = shape
    )

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color = VetroPalette.GlassLightTint,
    rimAlpha: Float = 0.58f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.vetroGlass(shape = shape, tintColor = tintColor, rimAlpha = rimAlpha),
        content = content
    )
}
