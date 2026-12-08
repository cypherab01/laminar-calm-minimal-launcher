package com.cypherab01.launcher.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Thin iOS-style scroll bar on the right edge, drawn only when the list is longer than its
 * viewport. Brighter while scrolling. Reads the list state in the draw phase only, so scrolling
 * redraws the bar without recomposing anything.
 */
fun Modifier.scrollIndicator(state: LazyListState, color: Color, reverse: Boolean = false): Modifier =
    drawWithContent {
        drawContent()
        val info = state.layoutInfo
        val visible = info.visibleItemsInfo
        if (visible.isEmpty()) return@drawWithContent
        val avg = visible.sumOf { it.size }.toFloat() / visible.size
        val content = avg * info.totalItemsCount
        val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
        if (content <= viewport + 1f) return@drawWithContent

        val inset = 14.dp.toPx()
        val track = size.height - inset * 2
        val width = 3.dp.toPx()
        val thumb = (viewport / content * track).coerceIn(24.dp.toPx(), track)
        val scrolled = state.firstVisibleItemIndex * avg + state.firstVisibleItemScrollOffset
        val fraction = (scrolled / (content - viewport)).coerceIn(0f, 1f)
        val top = inset + (if (reverse) 1f - fraction else fraction) * (track - thumb)
        drawRoundRect(
            color = color.copy(alpha = if (state.isScrollInProgress) 0.55f else 0.28f),
            topLeft = Offset(size.width - width - 5.dp.toPx(), top),
            size = Size(width, thumb),
            cornerRadius = CornerRadius(width / 2),
        )
    }

/**
 * Pixel-style soft edges: rows fade out towards the top/bottom edge, but only on a side where
 * there is more to scroll to. Masked in the list's own offscreen layer; the scroll state is read
 * in the draw phase only.
 */
fun Modifier.fadingEdges(state: LazyListState, length: Dp = 28.dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val edge = length.toPx().coerceAtMost(size.height / 3)
            // Visual top/bottom; a reverse-layout list's "backward" is at the bottom.
            val reversed = state.layoutInfo.reverseLayout
            val moreAbove = if (reversed) state.canScrollForward else state.canScrollBackward
            val moreBelow = if (reversed) state.canScrollBackward else state.canScrollForward
            if (moreAbove) {
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = edge),
                    size = Size(size.width, edge),
                    blendMode = BlendMode.DstIn,
                )
            }
            if (moreBelow) {
                drawRect(
                    Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent,
                        startY = size.height - edge, endY = size.height),
                    topLeft = Offset(0f, size.height - edge),
                    size = Size(size.width, edge),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
