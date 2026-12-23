package com.messenger.heyhabit.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.AvatarCrop
import com.messenger.heyhabit.data.Habit
import com.messenger.heyhabit.data.HabitProgress
import com.messenger.heyhabit.data.LocalMedia
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal val PanelShape = RoundedCornerShape(34.dp)
internal val CardShape = RoundedCornerShape(24.dp)
internal val HabitCoverShade = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))

internal val InvolveText = TextStyle(
    fontFamily = FontFamily(Font(R.font.involve_medium, FontWeight.Medium)),
    fontWeight = FontWeight.Medium
)

internal val InvolveTypography = Typography().run {
    copy(
        displayLarge = displayLarge.merge(InvolveText),
        displayMedium = displayMedium.merge(InvolveText),
        displaySmall = displaySmall.merge(InvolveText),
        headlineLarge = headlineLarge.merge(InvolveText),
        headlineMedium = headlineMedium.merge(InvolveText),
        headlineSmall = headlineSmall.merge(InvolveText),
        titleLarge = titleLarge.merge(InvolveText),
        titleMedium = titleMedium.merge(InvolveText),
        titleSmall = titleSmall.merge(InvolveText),
        bodyLarge = bodyLarge.merge(InvolveText),
        bodyMedium = bodyMedium.merge(InvolveText),
        bodySmall = bodySmall.merge(InvolveText),
        labelLarge = labelLarge.merge(InvolveText),
        labelMedium = labelMedium.merge(InvolveText),
        labelSmall = labelSmall.merge(InvolveText)
    )
}

@Composable
internal fun Modifier.silver(shape: Shape = CircleShape, raised: Boolean = false, fill: Brush = palette.silver): Modifier {
    val elevation = if (raised) 7.dp else 0.dp
    val shadowColor = palette.shadow
    return shadow(elevation, shape, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .background(fill)
        .border(1.dp, palette.border.copy(alpha = 0.9f), shape)
}

internal fun Modifier.actionButton(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit
): Modifier = clickable(enabled = enabled, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)

internal fun Modifier.actionChoice(
    selected: Boolean,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
    onClick: () -> Unit
): Modifier = selectable(selected, enabled = enabled, role = role, onClick = onClick)

@Composable
internal fun SilverButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Glyph? = null
) {
    Row(
        modifier = modifier
            .silver(raised = enabled)
            .actionButton(enabled = enabled, onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = 19.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) GlyphIcon(icon, Modifier.size(21.dp))
        Text(
            label, color = if (enabled) palette.ink else palette.secondaryInk.copy(alpha = 0.6f),
            fontSize = 16.sp, textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun SilverIconButton(
    icon: Glyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier
            .size(48.dp)
            .silver(raised = enabled)
            .semantics { contentDescription = label }
            .actionButton(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val tint = if (enabled) palette.secondaryInk else palette.tintSurface(Color(0xffa4a4a7), 0.46f)
        GlyphIcon(icon, Modifier.size(23.dp), tint)
    }
}

@Composable
internal fun ReferenceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    scale: ReferenceScale,
    modifier: Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    label: String = placeholder
) {
    val focus = LocalFocusManager.current
    val textStyle = InvolveText.copy(
        color = palette.ink, fontSize = scale.sp(35), lineHeight = scale.sp(43), textAlign = TextAlign.Center
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.referenceGlass(scale, scale.corners(50), palette.controlGlass, stroke = 3, inset = 23)
            .semantics { contentDescription = label },
        enabled = enabled,
        singleLine = singleLine,
        textStyle = textStyle,
        cursorBrush = SolidColor(palette.glyph),
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        decorationBox = { input ->
            Box(
                Modifier.fillMaxSize().padding(horizontal = scale.dp(30), vertical = scale.dp(22)),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) Text(placeholder, color = palette.placeholder, style = textStyle)
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { input() }
            }
        }
    )
}

@Composable
internal fun ScreenHeading(
    title: String,
    onBack: () -> Unit
) {
    Row(
        Modifier.padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SilverIconButton(Glyph.BACK, stringResource(R.string.back), onBack)
        Text(
            title, Modifier.weight(1f), color = palette.headline, fontSize = 24.sp,
            fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun goalProgressLabel(progress: HabitProgress, compact: Boolean = false): String {
    val goal = progress.goalDays
    return if (goal != null) {
        if (compact) stringResource(R.string.checked_progress, progress.days, goal)
        else pluralStringResource(R.plurals.goal_progress, goal, progress.days, goal)
    } else {
        if (compact) stringResource(R.string.habit_day_count_compact, progress.days)
        else pluralStringResource(R.plurals.habit_day_count, progress.days, progress.days)
    }
}

@Composable
internal fun ProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeFraction: Float = 0.145f
) {
    val displayedProgress by animateFloatAsState(
        progress.coerceIn(0f, 1f), tween(260), label = "Habit progress"
    )
    val trackColor = palette.progressTrack
    Canvas(modifier) {
        val stroke = size.minDimension * strokeFraction
        val diameter = (size.minDimension - stroke).coerceAtLeast(0f)
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val bounds = Size(diameter, diameter)
        drawArc(trackColor, 0f, 360f, false, topLeft, bounds, style = Stroke(stroke))
        if (displayedProgress > 0) {
            drawArc(
                Brush.verticalGradient(listOf(color, color.copy(alpha = 0.68f))),
                -90f, displayedProgress * 360f, false, topLeft, bounds,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@StringRes
internal fun answerLabel(answer: Boolean?): Int = when (answer) {
    true -> R.string.answer_yes
    false -> R.string.answer_no
    null -> R.string.today_unanswered
}

internal fun localizedDate(date: LocalDate): String {
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(Locale.forLanguageTag("ru-RU"))
        .format(date)
}

@Composable
internal fun LocalPhoto(
    media: LocalMedia,
    file: String?,
    modifier: Modifier = Modifier,
    uri: Uri? = null,
    maxSide: Int = 960,
    crop: AvatarCrop? = null,
    fallback: @Composable () -> Unit
) {
    val picture by produceState<ImageBitmap?>(null, media, file, uri, maxSide, crop) {
        value = null
        value = media.load(file, uri, maxSide, crop)?.asImageBitmap()
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val current = picture
        if (current != null) {
            Image(current, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            fallback()
        }
    }
}

@Composable
internal fun HabitCover(
    habit: Habit,
    media: LocalMedia,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    shape: Shape = CardShape,
    overlay: @Composable () -> Unit = {}
) {
    val accent = Color(habit.color)
    Box(modifier.clip(shape)) {
        LocalPhoto(media, habit.photo, Modifier.fillMaxSize(), maxSide = if (small) 480 else 960) {
            val background = if (small) SolidColor(accent)
            else Brush.linearGradient(listOf(accent.copy(alpha = 0.78f), accent, palette.ink))
            val iconTint = if (small && accent.luminance() > 0.22f) palette.ink else Color.White.copy(alpha = 0.92f)
            Box(
                Modifier.fillMaxSize().background(background),
                contentAlignment = Alignment.Center
            ) {
                HabitIconImage(
                    habit.icon,
                    Modifier.size(if (small) 36.dp else 82.dp),
                    iconTint
                )
            }
        }
        overlay()
    }
}
