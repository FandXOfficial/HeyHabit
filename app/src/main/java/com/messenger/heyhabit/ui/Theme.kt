package com.messenger.heyhabit.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.Appearance

@Immutable
internal class Palette(
    val background: Color,
    val tileTint: Color,
    val headline: Color,
    val muted: Color,
    val ink: Color = Color(0xff242429),
    val secondaryInk: Color = Color(0xff545459),
    val selection: Color = Color(0xff3d6c49),
    val accent: Color = Color(0xff7be58b),
    val lightBackground: Boolean = false,
    private val reference: Boolean = false
) {
    val titleInk = if (reference) Color.Black else ink
    val glyph = subduedInk(Color(0xff505050))
    val placeholder = subduedInk(Color(0xff777777))
    val profileIndicator = if (reference) Color(0xff38c67d) else selection
    val border = tintSurface(Color.White, 0.12f)
    val shadow = if (reference) Color.Black else ink
    val pickerScrim = Color.Black.copy(alpha = if (reference) 0.32f else 0.56f)
    val pickerTitle = tintSurface(Color.White, 0.08f)
    val progressTrack = tintSurface(Color(0xffd3d3d6), 0.48f)
    val cell = mixTint(Color.White.copy(alpha = 0.10f), 0.28f)
    val cellOutline = if (reference) mixTint(Color.White.copy(alpha = 0.13f), 0.28f)
        else tileTint.copy(alpha = if (lightBackground) 0.7f else 0.25f)

    val glass = surface(Color.White.copy(alpha = 0.8f), Color.White, 0.48f, 0.22f)
    val toolbarGlass = surface(Color.White.copy(alpha = 0.7f), Color.White, 0.54f, 0.28f)
    val panelGlass = surface(
        Color.White.copy(alpha = 0.75f), Color(0xfff8f8f8).copy(alpha = 0.84f), 0.42f, 0.18f
    )
    val controlGlass = surface(Color(0xfffdfdfd), Color(0xfff1f3f2), 0.12f, 0.30f)
    val selectionGlass = if (reference) controlGlass
        else surface(Color.White, Color(0xfffafaf9), 0.10f, 0.40f)
    val toolbarSelectionGlass = if (reference) toolbarGlass else selectionGlass
    val silver = surface(Color(0xffd0d0d2), Color(0xfffafaf9), 0.56f, 0.25f)
    val frost = surface(Color(0xfffdfdfd), Color(0xffe6e6e8), 0.18f, 0.40f)
    val menuGlass = surface(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.93f), 0.38f, 0.18f)

    // Keep the original dark widget, card, and menu finishes from the reference layout.
    val widgetGlass = if (reference) Brush.verticalGradient(
        listOf(mixTint(Color.White.copy(alpha = 0.8f), 0.20f), mixTint(Color.White, 0.12f))
    ) else glass
    val cardGlass = if (reference) Brush.verticalGradient(
        listOf(
            mixTint(Color.White.copy(alpha = 0.75f), 0.20f),
            mixTint(Color(0xfff8f8f8).copy(alpha = 0.84f), 0.12f)
        )
    ) else panelGlass
    val menuTile = if (reference) Brush.verticalGradient(
        listOf(mixTint(Color(0xffd0d0d2), 0.20f), mixTint(Color(0xfffafaf9), 0.12f))
    ) else silver

    val backdrop = backdrop(if (reference) 2200 else 1890, 0.5f)
    val detailBackdrop = backdrop(if (reference) 2030 else 1770, if (lightBackground) 0.5f else 1f)
    val artworkTint = if (reference) null
        else ColorFilter.tint(lerp(Color.White, tileTint, 0.55f), BlendMode.Modulate)
    val accentArtworkTint = if (reference) null else accentArtworkTint()

    private val brightScheme = lightColorScheme(
        primary = selection,
        onPrimary = Color.White,
        secondaryContainer = mixTint(Color.White, 0.44f),
        onSecondaryContainer = ink,
        surface = mixTint(Color.White, 0.12f),
        onSurface = ink,
        onSurfaceVariant = secondaryInk,
        surfaceContainer = mixTint(Color.White, 0.24f),
        surfaceContainerHigh = mixTint(Color.White, 0.32f),
        surfaceContainerHighest = mixTint(Color.White, 0.42f),
        outline = secondaryInk,
        outlineVariant = mixTint(Color.White, 0.78f),
        inverseSurface = ink,
        inverseOnSurface = mixTint(Color.White, 0.12f),
        inversePrimary = tileTint
    )
    val editorScheme = if (reference) lightColorScheme(primary = selection, onSurface = ink) else brightScheme
    val scheme = if (reference) darkColorScheme(
        primary = accent,
        onPrimary = ink,
        surface = Color(0xff29282e),
        onSurface = headline,
        onSurfaceVariant = muted
    ) else brightScheme

    fun subduedInk(referenceColor: Color): Color = if (reference) referenceColor else secondaryInk

    fun tintSurface(color: Color, amount: Float): Color = if (reference) color else mixTint(color, amount)

    private fun mixTint(color: Color, amount: Float): Color =
        lerp(color, tileTint.copy(alpha = color.alpha), amount)

    private fun surface(top: Color, bottom: Color, topTint: Float, bottomTint: Float): Brush =
        Brush.verticalGradient(listOf(tintSurface(top, topTint), tintSurface(bottom, bottomTint)))

    private fun backdrop(shadeStart: Int, shadeOpacity: Float): Brush {
        val start = shadeStart.toFloat() / ReferenceHeight
        val bottom = Color.Black.copy(alpha = shadeOpacity).compositeOver(background)
        return if (reference) {
            Brush.verticalGradient(0f to background, start to background, 1f to bottom)
        } else {
            val middle = start + (1f - start) * 0.52f
            val middleColor = Color.Black.copy(alpha = shadeOpacity * 0.33f).compositeOver(background)
            Brush.verticalGradient(0f to background, start to background, middle to middleColor, 1f to bottom)
        }
    }

    // Map the brightness of the home and bell artwork to the palette, retaining the original shading.
    private fun accentArtworkTint(): ColorFilter {
        val highlight = lerp(selection, tileTint, 0.54f)
        val colors = ColorMatrix()
        val brightness = floatArrayOf(0.213f, 0.715f, 0.072f)
        val low = floatArrayOf(selection.red, selection.green, selection.blue)
        val high = floatArrayOf(highlight.red, highlight.green, highlight.blue)
        for (row in 0..2) {
            for (column in brightness.indices) {
                colors[row, column] = brightness[column] * (high[row] - low[row])
            }
            colors[row, 4] = low[row] * 255f
        }
        return ColorFilter.colorMatrix(colors)
    }
}

private val night = Palette(
    Color(0xff706f79), Color(0xff38383d), Color.White, Color(0xfff1f0f3),
    reference = true
)

internal data class ThemeOption(val appearance: Appearance, @param:StringRes val label: Int, val colors: Palette)

internal val themeOptions = listOf(
    ThemeOption(Appearance.DARK, R.string.theme_dark, night),
    ThemeOption(
        Appearance.LIGHT, R.string.theme_light,
        Palette(
            Color(0xffeae6df), Color(0xffbfae9f), Color(0xff302822), Color(0xff51473f),
            ink = Color(0xff302822), secondaryInk = Color(0xff64554a),
            selection = Color(0xff734e36), accent = Color(0xff734e36), lightBackground = true
        )
    ),
    ThemeOption(
        Appearance.AMBER, R.string.theme_amber,
        Palette(
            Color(0xff573b32), Color(0xffcf9a76), Color(0xfffff6ec), Color(0xfff7dfca),
            ink = Color(0xff33221c), secondaryInk = Color(0xff624536),
            selection = Color(0xff864725), accent = Color(0xfff5c69c)
        )
    ),
    ThemeOption(
        Appearance.OCEAN, R.string.theme_ocean,
        Palette(
            Color(0xff395872), Color(0xff8fbbd1), Color(0xfff1fbff), Color(0xffd5ecf7),
            ink = Color(0xff182d3e), secondaryInk = Color(0xff38576c),
            selection = Color(0xff265772), accent = Color(0xffb9e7fa)
        )
    ),
    ThemeOption(
        Appearance.FOREST, R.string.theme_forest,
        Palette(
            Color(0xff385847), Color(0xff94b9a0), Color(0xfff1fbf3), Color(0xffd7ecdc),
            ink = Color(0xff1d3128), secondaryInk = Color(0xff3c5949),
            selection = Color(0xff315f46), accent = Color(0xffbce9c7)
        )
    ),
    ThemeOption(
        Appearance.PLUM, R.string.theme_plum,
        Palette(
            Color(0xff554160), Color(0xffbaa0c9), Color(0xfffdf6ff), Color(0xffeddcf5),
            ink = Color(0xff32233a), secondaryInk = Color(0xff574060),
            selection = Color(0xff644174), accent = Color(0xffebc8fb)
        )
    )
)

private val LocalPalette = staticCompositionLocalOf { night }
internal val palette: Palette @Composable get() = LocalPalette.current

@Composable
internal fun HeyHabitTheme(
    appearance: Appearance,
    onLightBackground: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val selected = if (appearance == Appearance.SYSTEM) {
        if (isSystemInDarkTheme()) Appearance.DARK else Appearance.LIGHT
    } else appearance
    val colors = themeOptions.first { it.appearance == selected }.colors
    SideEffect { onLightBackground(colors.lightBackground) }
    CompositionLocalProvider(
        LocalPalette provides colors,
        LocalRippleConfiguration provides null
    ) {
        MaterialTheme(colorScheme = colors.scheme, typography = InvolveTypography, content = content)
    }
}
