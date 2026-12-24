package com.vetro.os.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Native Jetpack Compose port of Glisse (https://glisse.kelvinzhang.ca)
 * Liquid Glass optical components: Glass, Button, Switch, Slider, SegmentedControl.
 * Designed for 120Hz Android hardware with zero BlendMode stalls.
 */
enum class GlisseButtonVariant { GLASS, FILLED }

enum class GlisseButtonSize(val heightDp: Dp, val horizontalPad: Dp, val fontSizeSp: Float) {
    SM(28.dp, 12.dp, 12f),
    MD(32.dp, 14.dp, 13f),
    LG(40.dp, 18.dp, 15f)
}

@Composable
fun GlisseSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    frost: Float? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cfg = LocalLiquidGlass.current
    val f = (frost ?: cfg.tintSlider).coerceIn(0f, 1f)
    val baseAlpha = if (cfg.reduceTransparency) 0.92f else (0.14f + f * 0.44f)
    val rimAlpha = if (cfg.increaseContrast) 0.88f else (0.44f + (1f - f) * 0.24f)

    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = shape, clip = false, ambientColor = Color(0x30000000), spotColor = Color(0x40000000))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = (baseAlpha * 0.34f).coerceAtMost(0.42f)),
                        Color(0xFF141519).copy(alpha = baseAlpha),
                        Color(0xFF0A0B0F).copy(alpha = (baseAlpha + 0.08f).coerceAtMost(0.92f))
                    )
                )
            )
            .border(
                width = if (cfg.increaseContrast) 1.25.dp else 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimAlpha),
                        Color.White.copy(alpha = rimAlpha * 0.22f),
                        Color.White.copy(alpha = rimAlpha * 0.14f),
                        Color.White.copy(alpha = rimAlpha * 0.62f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

@Composable
fun GlisseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlisseButtonVariant = GlisseButtonVariant.GLASS,
    size: GlisseButtonSize = GlisseButtonSize.MD,
    tint: Color = VetroPalette.IosBlue,
    loading: Boolean = false,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 700f),
        label = "glisseBtnScale"
    )
    val shape = RoundedCornerShape(999.dp)
    val bgBrush = if (variant == GlisseButtonVariant.FILLED) {
        Brush.verticalGradient(
            colors = listOf(tint.copy(alpha = 0.96f), tint.copy(alpha = 0.80f))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
        )
    }
    val rimColor = if (variant == GlisseButtonVariant.FILLED) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.48f)

    Box(
        modifier = modifier
            .height(size.heightDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .clip(shape)
            .background(bgBrush)
            .border(0.85.dp, rimColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = size.horizontalPad),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = if (variant == GlisseButtonVariant.FILLED) Color.White else tint,
                modifier = Modifier.size(size.heightDp * 0.48f)
            )
        } else {
            Text(
                text = text,
                color = if (variant == GlisseButtonVariant.FILLED) Color.White else tint,
                fontSize = size.fontSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Glisse Switch: thumb lifts into a translucent clear-glass lens while held or dragged.
 */
@Composable
fun GlisseSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = VetroPalette.IosGreen
) {
    val haptic = LocalHapticFeedback.current
    val latestChecked by rememberUpdatedState(checked)
    val latestOnChange by rememberUpdatedState(onCheckedChange)
    var held by remember { mutableStateOf(false) }

    val trackBg by animateColorAsState(
        targetValue = if (checked) accentColor else Color(0x44FFFFFF),
        animationSpec = tween(180),
        label = "glisseSwitchBg"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "glisseSwitchOffset"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (held) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "glisseSwitchLens"
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (held) 0.56f else 1f,
        animationSpec = tween(140),
        label = "glisseSwitchAlpha"
    )

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackBg)
            .border(0.8.dp, Color.White.copy(alpha = if (checked) 0.34f else 0.24f), RoundedCornerShape(999.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnChange(!latestChecked)
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { held = true },
                    onDragEnd = { held = false },
                    onDragCancel = { held = false },
                    onHorizontalDrag = { change, _ ->
                        val wantChecked = change.position.x > size.width / 2f
                        if (wantChecked != latestChecked) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnChange(wantChecked)
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(elevation = if (held) 8.dp else 3.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = thumbAlpha),
                            Color(0xFFE8ECF2).copy(alpha = (thumbAlpha * 0.92f).coerceAtLeast(0.32f))
                        )
                    )
                )
                .border(
                    width = if (held) 1.2.dp else 0.6.dp,
                    color = Color.White.copy(alpha = if (held) 0.90f else 0.45f),
                    shape = CircleShape
                )
        )
    }
}

/**
 * Glisse Slider: thumb lifts into a magnified clear-glass lens while held/dragged.
 */
@Composable
fun GlisseSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    accentColor: Color = VetroPalette.IosBlue
) {
    val latestOnChange by rememberUpdatedState(onValueChange)
    var held by remember { mutableStateOf(false) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val thumbScale by animateFloatAsState(
        targetValue = if (held) 1.32f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "glisseSliderLens"
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (held) 0.50f else 1f,
        animationSpec = tween(140),
        label = "glisseSliderAlpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(valueRange) {
                detectTapGestures(
                    onPress = { offset ->
                        held = true
                        val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + f * span)
                        tryAwaitRelease()
                        held = false
                    }
                )
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { held = true },
                    onDragEnd = { held = false },
                    onDragCancel = { held = false },
                    onHorizontalDrag = { change, _ ->
                        val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + f * span)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = maxWidth
        val thumbSize = 24.dp
        val maxOffset = (trackWidth - thumbSize).coerceAtLeast(0.dp)
        val xOffset = maxOffset * fraction

        // Track background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x38FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(accentColor)
            )
        }

        // Magnifying glass lens thumb
        Box(
            modifier = Modifier
                .offset(x = xOffset)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(elevation = if (held) 10.dp else 4.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = thumbAlpha),
                            Color(0xFFDCE4F0).copy(alpha = (thumbAlpha * 0.85f).coerceAtLeast(0.28f))
                        )
                    )
                )
                .border(
                    width = if (held) 1.3.dp else 0.7.dp,
                    color = Color.White.copy(alpha = if (held) 0.92f else 0.50f),
                    shape = CircleShape
                )
        )
    }
}

/**
 * Glisse Segmented Control: capsule glass track with sliding clear-glass indicator pill.
 */
@Composable
fun GlisseSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val safeIdx = selectedIndex.coerceIn(0, options.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0x28FFFFFF))
            .border(0.8.dp, Color(0x33FFFFFF), RoundedCornerShape(999.dp))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / options.size
        val pillOffset by animateDpAsState(
            targetValue = segWidth * safeIdx,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
            label = "glisseSegPill"
        )

        // Sliding clear-glass lens pill
        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(segWidth)
                .fillMaxHeight()
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(999.dp), clip = false)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x66FFFFFF), Color(0x36FFFFFF))
                    )
                )
                .border(0.8.dp, Color(0x78FFFFFF), RoundedCornerShape(999.dp))
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xBBEBEBF5),
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
