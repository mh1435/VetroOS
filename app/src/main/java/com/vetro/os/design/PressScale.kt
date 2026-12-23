package com.vetro.os.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch

/** iOS-style squish on press for every default clickable. Draw-phase only, so no recomposition. */
object PressScale : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = 31

    private class PressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private val amount = Animatable(1f)

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect { event ->
                    val down = event is PressInteraction.Press
                    if (down || event is PressInteraction.Release || event is PressInteraction.Cancel) {
                        launch {
                            amount.animateTo(
                                if (down) 0.92f else 1f,
                                if (down) spring(stiffness = Spring.StiffnessMedium)
                                else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            scale(amount.value) { this@draw.drawContent() }
        }
    }
}
