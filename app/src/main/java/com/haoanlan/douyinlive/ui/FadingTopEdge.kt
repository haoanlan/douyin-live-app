package com.haoanlan.douyinlive.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

/**
 * 滚动到顶部时内容被裁切会显得生硬；这里用 DstIn 渐变遮罩把顶边的内容本身淡出。
 * 只在还能向上滚动时生效，静止在顶部时不遮挡第一项。
 */
fun Modifier.fadingTopEdge(scrollState: LazyListState, height: Dp): Modifier =
    fadingTopEdge(height) { scrollState.canScrollBackward }

fun Modifier.fadingTopEdge(scrollState: ScrollState, height: Dp): Modifier =
    fadingTopEdge(height) { scrollState.value > 0 }

private fun Modifier.fadingTopEdge(height: Dp, enabled: () -> Boolean): Modifier =
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            if (enabled()) {
                val h = height.toPx()
                if (h > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startY = 0f,
                            endY = h,
                        ),
                        size = Size(size.width, h),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
