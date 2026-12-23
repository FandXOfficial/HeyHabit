package com.messenger.heyhabit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal const val ReferenceWidth = 1220
internal const val ReferenceHeight = 2700

@Immutable
internal data class ReferenceScale(val unit: Dp) {
    fun dp(value: Int): Dp = unit * value
    fun sp(value: Int) = dp(value).value.sp
    fun corners(radius: Int) = RoundedCornerShape(dp(radius))

    fun frame(x: Int, y: Int, width: Int, height: Int): Modifier =
        Modifier.offset(dp(x), dp(y)).size(dp(width), dp(height))
}

// Outer contour from Frame 598. Its cubic curves retain the Figma corner smoothing.
private const val CardOutline =
    "M60 640C60 555.992 60 513.988 76.349 481.901C90.73 453.677 113.677 430.73 141.901 416.349" +
        "C173.988 400 215.992 400 300 400H920C1004.01 400 1046.01 400 1078.1 416.349" +
        "C1106.32 430.73 1129.27 453.677 1143.65 481.901C1160 513.988 1160 555.992 1160 640V1960" +
        "C1160 2044.01 1160 2086.01 1143.65 2118.1C1129.27 2146.32 1106.32 2169.27 1078.1 2183.65" +
        "C1046.01 2200 1004.01 2200 920 2200H300C215.992 2200 173.988 2200 141.901 2183.65" +
        "C113.677 2169.27 90.73 2146.32 76.349 2118.1C60 2086.01 60 2044.01 60 1960V640Z"

// The open card outline from Frame 362.
private const val DetailCardOutline =
    "M60 630C60 545.992 60 503.988 76.349 471.901C90.73 443.677 113.677 420.73 141.901 406.349" +
        "C173.988 390 215.992 390 300 390H920C1004.01 390 1046.01 390 1078.1 406.349" +
        "C1106.32 420.73 1129.27 443.677 1143.65 471.901C1160 503.988 1160 545.992 1160 630V1250" +
        "C1160 1334.01 1160 1376.01 1143.65 1408.1C1129.27 1436.32 1106.32 1459.27 1078.1 1473.65" +
        "C1046.01 1490 1004.01 1490 920 1490H300C215.992 1490 173.988 1490 141.901 1473.65" +
        "C113.677 1459.27 90.73 1436.32 76.349 1408.1C60 1376.01 60 1334.01 60 1250V630Z"

internal val ReferenceCardShape = referenceCardShape(CardOutline, top = 400f, height = 1800f)
internal val ReferenceDetailCardShape = referenceCardShape(DetailCardOutline, top = 390f, height = 1100f)

private fun referenceCardShape(path: String, top: Float, height: Float): Shape {
    val parser = PathParser().parsePathString(path)
    return GenericShape { size, _ ->
        val contour = parser.toPath()
        contour.translate(Offset(-60f, -top))
        contour.transform(Matrix().apply { scale(size.width / 1100f, size.height / height) })
        addPath(contour)
    }
}

@Composable
internal fun Modifier.referenceGlass(
    scale: ReferenceScale,
    shape: Shape,
    fill: Brush = palette.glass,
    stroke: Int = 2,
    inset: Int = 0,
    elevation: Int = 0
): Modifier {
    val colors = palette
    val raised = if (elevation > 0) dropShadow(
        shape,
        Shadow(radius = scale.dp(elevation), color = colors.shadow.copy(alpha = 0.22f), offset = DpOffset(0.dp, scale.dp(9)))
    ) else this
    val surface = raised.clip(shape).background(fill)
    val shaded = if (inset > 0) surface.innerShadow(
        shape,
        Shadow(radius = scale.dp(inset), color = colors.shadow.copy(alpha = 0.26f), offset = DpOffset(0.dp, scale.dp(5)))
    ) else surface
    return shaded.border(scale.dp(stroke), colors.border, shape)
}
