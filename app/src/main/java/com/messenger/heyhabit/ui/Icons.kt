package com.messenger.heyhabit.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.HabitIcon

internal enum class Glyph {
    PERSON, CHECK, CROSS, PLUS, UNDO, BACK, MORE, NEXT, PREVIOUS, TRASH
}

@Composable
internal fun GlyphIcon(icon: Glyph, modifier: Modifier, tint: Color = palette.secondaryInk) {
    Canvas(modifier) {
        normalized {
            when (icon) {
                Glyph.PERSON -> {
                    drawCircle(tint, 4.2f, Offset(12f, 6.6f))
                    tile(tint, 2.5f, 13f, 19f, 9.5f, 4.8f)
                }
                Glyph.CHECK -> path(tint, 3.8f) {
                    moveTo(4.5f, 12.5f)
                    lineTo(9.6f, 17.4f)
                    lineTo(19.9f, 6.6f)
                }
                Glyph.CROSS -> {
                    stroke(tint, 6f, 6f, 18f, 18f, 3.6f)
                    stroke(tint, 18f, 6f, 6f, 18f, 3.6f)
                }
                Glyph.PLUS -> {
                    stroke(tint, 4f, 12f, 20f, 12f, 2.6f)
                    stroke(tint, 12f, 4f, 12f, 20f, 2.6f)
                }
                Glyph.TRASH -> {
                    stroke(tint, 3.5f, 6f, 20.5f, 6f, 2.2f)
                    stroke(tint, 9.5f, 3f, 14.5f, 3f, 2.2f)
                    path(tint, 2.2f) {
                        moveTo(5.5f, 6f)
                        lineTo(6.3f, 18.5f)
                        quadraticTo(6.5f, 21f, 9f, 21f)
                        lineTo(15f, 21f)
                        quadraticTo(17.5f, 21f, 17.7f, 18.5f)
                        lineTo(18.5f, 6f)
                    }
                    stroke(tint, 10f, 10f, 10f, 17f, 1.8f)
                    stroke(tint, 14f, 10f, 14f, 17f, 1.8f)
                }
                Glyph.UNDO -> path(tint, 2.9f) {
                    moveTo(8f, 5f)
                    lineTo(3f, 10f)
                    lineTo(8f, 14.5f)
                    moveTo(3f, 10f)
                    lineTo(15f, 10f)
                    cubicTo(22f, 10f, 22f, 20f, 15f, 20f)
                    lineTo(7f, 20f)
                }
                Glyph.BACK -> path(tint, 2.7f) {
                    moveTo(11f, 5f)
                    lineTo(4f, 12f)
                    lineTo(11f, 19f)
                    moveTo(4f, 12f)
                    lineTo(20f, 12f)
                }
                Glyph.MORE -> for (x in listOf(5f, 12f, 19f)) {
                    drawCircle(tint, 1.8f, Offset(x, 12f))
                }
                Glyph.NEXT -> path(tint, 2.7f) {
                    moveTo(9f, 5f)
                    lineTo(16f, 12f)
                    lineTo(9f, 19f)
                }
                Glyph.PREVIOUS -> path(tint, 2.7f) {
                    moveTo(15f, 5f)
                    lineTo(8f, 12f)
                    lineTo(15f, 19f)
                }
            }
        }
    }
}

@Composable
internal fun HabitIconImage(icon: HabitIcon, modifier: Modifier, tint: Color) {
    if (icon == HabitIcon.GYM) {
        Image(painterResource(R.drawable.reference_gym), null, modifier, colorFilter = ColorFilter.tint(tint))
        return
    }
    Canvas(modifier) {
        normalized {
            when (icon) {
                HabitIcon.CIRCLE -> drawCircle(tint, 7.5f, Offset(12f, 12f), style = Stroke(2.6f))
                HabitIcon.GYM -> Unit
                HabitIcon.BOOK -> path(tint, 1.8f) {
                    moveTo(12f, 6f)
                    quadraticTo(7f, 2f, 2.5f, 4f)
                    lineTo(2.5f, 18.5f)
                    quadraticTo(8f, 17f, 12f, 21f)
                    quadraticTo(16f, 17f, 21.5f, 18.5f)
                    lineTo(21.5f, 4f)
                    quadraticTo(17f, 2f, 12f, 6f)
                    lineTo(12f, 21f)
                }
                HabitIcon.WATER -> drawPath(
                    Path().apply {
                        moveTo(12f, 1.8f)
                        cubicTo(8.7f, 6.8f, 4.9f, 10.2f, 4.9f, 15.2f)
                        cubicTo(4.9f, 24.7f, 19.1f, 24.7f, 19.1f, 15.2f)
                        cubicTo(19.1f, 10.2f, 15.3f, 6.8f, 12f, 1.8f)
                        close()
                    },
                    tint
                )
                HabitIcon.MOON -> drawPath(
                    Path().apply {
                        moveTo(13.9f, 2.1f)
                        cubicTo(5.1f, 0.5f, 0.8f, 8.4f, 3.7f, 15.6f)
                        cubicTo(6.6f, 23.2f, 17.1f, 24.5f, 21.5f, 17.8f)
                        cubicTo(11.9f, 19.6f, 7.3f, 9.1f, 13.9f, 2.1f)
                        close()
                    },
                    tint
                )
                HabitIcon.WALK -> {
                    drawCircle(tint, 2.2f, Offset(13.5f, 3.8f))
                    path(tint, 2.4f) {
                        moveTo(5f, 12f)
                        lineTo(10f, 10f)
                        lineTo(12.5f, 8f)
                        lineTo(16f, 12f)
                        lineTo(20f, 12.5f)
                        moveTo(12.5f, 8f)
                        lineTo(10.5f, 14.5f)
                        lineTo(6f, 21.5f)
                        moveTo(10.5f, 14.5f)
                        lineTo(15.7f, 16.2f)
                        lineTo(16.8f, 21.5f)
                    }
                }
                HabitIcon.COFFEE -> path(tint, 2f) {
                    moveTo(4f, 7f)
                    lineTo(16.8f, 7f)
                    lineTo(16.8f, 13f)
                    cubicTo(16.8f, 20f, 4f, 20f, 4f, 13f)
                    close()
                    moveTo(16.8f, 8f)
                    cubicTo(23.8f, 6.5f, 23f, 14.5f, 16.8f, 14.5f)
                    moveTo(2f, 21f)
                    lineTo(21f, 21f)
                }
                HabitIcon.NO_SMOKING -> {
                    drawCircle(tint, 9.7f, Offset(12f, 12f), style = Stroke(1.8f))
                    tile(tint, 5.7f, 12f, 11.6f, 2.8f, 0.7f)
                    stroke(tint, 5f, 5f, 19f, 19f, 1.9f)
                }
                HabitIcon.SUN -> {
                    drawCircle(tint, 4.8f, Offset(12f, 12f))
                    repeat(8) { angle ->
                        rotate(angle * 45f, Offset(12f, 12f)) {
                            stroke(tint, 12f, 2f, 12f, 5f, 1.8f)
                        }
                    }
                }
                HabitIcon.FOOD -> {
                    drawCircle(tint, 6f, Offset(13.5f, 12f), style = Stroke(1.7f))
                    stroke(tint, 4f, 4.5f, 4f, 20f, 1.7f)
                    stroke(tint, 1.8f, 5f, 1.8f, 10f, 1.5f)
                    stroke(tint, 6.2f, 5f, 6.2f, 10f, 1.5f)
                    stroke(tint, 1.8f, 10f, 6.2f, 10f, 1.5f)
                }
                HabitIcon.HEART -> drawPath(
                    Path().apply {
                        moveTo(12f, 21f)
                        cubicTo(8f, 17.5f, 2.2f, 14f, 2.2f, 8.8f)
                        cubicTo(2.2f, 4f, 8f, 2.8f, 12f, 7.2f)
                        cubicTo(16f, 2.8f, 21.8f, 4f, 21.8f, 8.8f)
                        cubicTo(21.8f, 14f, 16f, 17.5f, 12f, 21f)
                        close()
                    },
                    tint
                )
                HabitIcon.MEDITATION -> {
                    drawCircle(tint, 2.4f, Offset(12f, 4.7f))
                    path(tint, 2.1f) {
                        moveTo(2.5f, 16.3f)
                        quadraticTo(7.5f, 14.5f, 9f, 10f)
                        quadraticTo(12f, 8f, 15f, 10f)
                        quadraticTo(16.5f, 14.5f, 21.5f, 16.3f)
                        moveTo(9f, 13f)
                        lineTo(8.5f, 16.3f)
                        quadraticTo(0f, 21f, 12f, 21f)
                        quadraticTo(24f, 21f, 15.5f, 16.3f)
                        lineTo(15f, 13f)
                    }
                }
            }
        }
    }
}

@StringRes
internal fun HabitIcon.label(): Int = when (this) {
    HabitIcon.CIRCLE -> R.string.icon_circle
    HabitIcon.GYM -> R.string.icon_gym
    HabitIcon.BOOK -> R.string.icon_book
    HabitIcon.WATER -> R.string.icon_water
    HabitIcon.MOON -> R.string.icon_moon
    HabitIcon.WALK -> R.string.icon_walk
    HabitIcon.COFFEE -> R.string.icon_coffee
    HabitIcon.NO_SMOKING -> R.string.icon_no_smoking
    HabitIcon.SUN -> R.string.icon_sun
    HabitIcon.FOOD -> R.string.icon_food
    HabitIcon.HEART -> R.string.icon_heart
    HabitIcon.MEDITATION -> R.string.icon_meditation
}

private inline fun DrawScope.normalized(block: DrawScope.() -> Unit) {
    val scale = size.minDimension / 24f
    val centerX = (size.width - 24f * scale) / 2f
    val centerY = (size.height - 24f * scale) / 2f
    withTransform({
        translate(centerX, centerY)
        scale(scale, scale, Offset.Zero)
    }, block)
}

private fun DrawScope.tile(color: Color, x: Float, y: Float, width: Float, height: Float, radius: Float) {
    drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(radius))
}

private fun DrawScope.stroke(color: Color, x: Float, y: Float, endX: Float, endY: Float, width: Float) {
    drawLine(color, Offset(x, y), Offset(endX, endY), width, StrokeCap.Round)
}

private fun DrawScope.path(color: Color, width: Float, draw: Path.() -> Unit) {
    drawPath(Path().apply(draw), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
