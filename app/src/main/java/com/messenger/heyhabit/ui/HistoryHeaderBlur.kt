package com.messenger.heyhabit.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil

/** Blend progressively softer copies of the list behind the fixed controls. */
@Composable
internal fun Modifier.historyScrollEffects(scale: ReferenceScale, listState: LazyListState): Modifier {
    val source = rememberGraphicsLayer()
    val light = rememberGraphicsLayer()
    val strong = rememberGraphicsLayer()
    val background = palette.background
    val backdrop = palette.detailBackdrop
    return drawWithCache {
        val soft = HeaderSample(light, size.width, scale.dp(10).toPx(), scale.dp(325).toPx(), scale.dp(390).toPx())
        val diffuse = HeaderSample(strong, size.width, scale.dp(44).toPx(), scale.dp(265).toPx(), scale.dp(365).toPx())
        val tint = Brush.verticalGradient(
            0f to background, 0.3f to background, 0.7f to background.copy(alpha = 0.78f),
            0.84f to background.copy(alpha = 0.45f), 1f to background.copy(alpha = 0f),
            endY = scale.dp(360).toPx()
        )
        val bottom = Rect(0f, size.height - scale.dp(110).toPx(), size.width, size.height)
        val bottomMask = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black), startY = bottom.top, endY = bottom.bottom
        )
        val paint = Paint()
        onDrawWithContent {
            if (!listState.canScrollBackward) {
                drawContent()
            } else {
                // Record once. Only the narrow header samples need offscreen blur.
                source.record { this@onDrawWithContent.drawContent() }
                drawLayer(source)
                soft.draw(this, source, background)
                diffuse.draw(this, source, background)
                drawRect(tint)
            }
            // Fade partial rows into the current theme above the Android gesture bar.
            if (listState.canScrollForward) {
                drawContext.canvas.withSaveLayer(bottom, paint) {
                    clipRect(top = bottom.top) {
                        drawRect(backdrop)
                        drawRect(bottomMask, blendMode = BlendMode.DstIn)
                    }
                }
            }
        }
    }
}

private class HeaderSample(
    private val layer: GraphicsLayer,
    width: Float,
    radius: Float,
    start: Float,
    end: Float
) {
    private val mask = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = start, endY = end)
    private val bounds = Rect(0f, 0f, width, end)
    private val paint = Paint()
    private val factor: Float
    private val sampleSize: IntSize

    init {
        val reduction = (4f / radius).coerceIn(0.125f, 0.5f)
        val blur = BlurEffect(radius * reduction, radius * reduction, TileMode.Clamp)
        if (blur.isSupported()) {
            factor = reduction
            layer.renderEffect = blur
        } else {
            // Android 10 and 11 soften the same samples by downsampling and filtering.
            factor = (1.5f / radius).coerceIn(0.05f, 0.33f)
            layer.compositingStrategy = CompositingStrategy.Offscreen
        }
        // Include the area below the mask to keep the blur kernel away from the cutoff.
        sampleSize = IntSize(ceil(width * factor).toInt(), ceil((end + 3f * radius) * factor).toInt())
    }

    fun draw(scope: DrawScope, source: GraphicsLayer, background: Color) = with(scope) {
        layer.record(size = sampleSize) {
            drawRect(background)
            scale(factor, pivot = Offset.Zero) { drawLayer(source) }
        }
        drawContext.canvas.withSaveLayer(bounds, paint) {
            clipRect(bottom = bounds.bottom) {
                scale(1f / factor, pivot = Offset.Zero) { drawLayer(layer) }
                drawRect(mask, size = bounds.size, blendMode = BlendMode.DstIn)
            }
        }
    }
}
