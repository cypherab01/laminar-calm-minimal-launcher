package com.cypherab01.launcher.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Spring tokens from DESIGN.md §8.1. Compose scales animations by the system animator duration
 * scale, so "Remove animations" makes these snap without extra checks.
 */
object Motion {
    val press: SpringSpec<Float> = spring(dampingRatio = 0.80f, stiffness = 1400f)
    val snappy: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 700f)
    val smooth: SpringSpec<Float> = spring(dampingRatio = 0.92f, stiffness = 380f)
    val gentle: SpringSpec<Float> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 200f)
    val bouncy: SpringSpec<Float> = spring(dampingRatio = 0.65f, stiffness = 500f)
}

/**
 * iOS-style tap target: shrinks to 0.94 and dims slightly while pressed, springs back on
 * release. No ripple. The scale is read inside graphicsLayer, so pressing doesn't recompose
 * the content.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val progress = animateFloatAsState(if (pressed) 1f else 0f, Motion.press, label = "press")
    val haptics = LocalHapticFeedback.current
    this
        .graphicsLayer {
            val p = progress.value
            scaleX = 1f - 0.06f * p
            scaleY = 1f - 0.06f * p
            alpha = 1f - 0.15f * p
        }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onLongClick = onLongClick?.let { long ->
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    long()
                }
            },
            onClick = onClick,
        )
}
