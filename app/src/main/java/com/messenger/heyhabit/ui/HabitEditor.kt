package com.messenger.heyhabit.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.Habit
import com.messenger.heyhabit.data.HabitDraft
import com.messenger.heyhabit.data.HabitIcon
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.habitColors

private enum class Picker { COLOR, ICON }

@Composable
internal fun HabitEditor(
    habit: Habit?,
    model: HabitViewModel,
    busy: Boolean,
    scale: ReferenceScale,
    referenceTop: Dp,
    onBack: () -> Unit
) {
    var name by rememberSaveable(habit?.id) { mutableStateOf(habit?.name.orEmpty()) }
    var icon by rememberSaveable(habit?.id) { mutableStateOf(habit?.icon ?: HabitIcon.GYM) }
    var color by rememberSaveable(habit?.id) { mutableIntStateOf(habit?.color ?: habitColors.first()) }
    var targetAnswer by rememberSaveable(habit?.id) { mutableStateOf(habit?.targetAnswer ?: true) }
    var selection by rememberSaveable(habit?.id) { mutableStateOf<String?>(null) }
    var removed by rememberSaveable(habit?.id) { mutableStateOf(false) }
    var picker by rememberSaveable(habit?.id) { mutableStateOf<Picker?>(null) }
    val photo = selection?.let(Uri::parse)
    val title = if (habit == null) R.string.new_habit else R.string.edit_habit
    val focus = LocalFocusManager.current
    val blurRadius by animateDpAsState(
        if (picker == null) 0.dp else scale.dp(45), tween(210), label = "Habit picker backdrop"
    )

    BackHandler(picker != null) { picker = null }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.matchParentSize().blur(blurRadius)
                .then(if (picker != null) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier)
                .imePadding().verticalScroll(rememberScrollState())
        ) {
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = referenceTop)
                    .size(scale.dp(ReferenceWidth), scale.dp(2475))
            ) {
                Box(
                    scale.frame(60, 470, 1100, 1800)
                        .referenceGlass(scale, ReferenceCardShape, palette.panelGlass, elevation = 24)
                )
                Box(scale.frame(215, 350, 790, 100), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(title), color = palette.headline, fontSize = scale.sp(44),
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                HabitPhoto(
                    model.media, habit?.photo?.takeUnless { removed }, photo, scale,
                    onPick = { selection = it.toString() },
                    onRemove = {
                        selection = null
                        removed = true
                    }
                )
                HabitNameField(name, { name = it.take(80) }, scale, enabled = !busy)
                EditorSelector(
                    stringResource(R.string.habit_color), 400, scale,
                    {
                        focus.clearFocus()
                        picker = Picker.COLOR
                    }
                ) {
                    Box(
                        Modifier.fillMaxSize().referenceGlass(
                            scale, scale.corners(40), Brush.verticalGradient(listOf(Color(color), Color(color))),
                            stroke = 3, inset = 19
                        )
                    )
                }
                EditorSelector(
                    stringResource(R.string.habit_icon), 660, scale,
                    {
                        focus.clearFocus()
                        picker = Picker.ICON
                    }
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .referenceGlass(scale, scale.corners(40), palette.controlGlass, stroke = 3, inset = 19),
                        contentAlignment = Alignment.Center
                    ) {
                        HabitIconImage(icon, Modifier.size(scale.dp(130)), palette.glyph)
                    }
                }
                Box(scale.frame(155, 1925, 900, 260).selectableGroup()) {
                    Box(scale.frame(280, 44, 340, 172), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.goal_answer), color = palette.glyph,
                            fontSize = scale.sp(34), lineHeight = scale.sp(43), textAlign = TextAlign.Center
                        )
                    }
                    for (answer in listOf(false, true)) {
                        ReferenceMark(
                            answer = answer,
                            scale = scale,
                            modifier = scale.frame(if (answer) 640 else 0, 0, 260, 260),
                            enabled = !busy,
                            selected = targetAnswer == answer,
                            label = stringResource(answerLabel(answer)),
                            onClick = { targetAnswer = answer }
                        )
                    }
                }
                val backLabel = stringResource(R.string.back)
                Box(
                    scale.frame(325, 2310, 150, 150)
                        .referenceGlass(scale, CircleShape, elevation = 18)
                        .semantics { contentDescription = backLabel }
                        .actionButton(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    GlyphIcon(Glyph.UNDO, Modifier.size(scale.dp(85)), palette.glyph)
                }
                val enabled = name.isNotBlank() && !busy
                Box(
                    scale.frame(495, 2325, 400, 120).referenceGlass(scale, CircleShape, elevation = 18)
                        .actionButton(enabled = enabled) {
                            focus.clearFocus()
                            model.saveHabit(
                                habit?.id, HabitDraft(name.trim(), icon, color, targetAnswer),
                                photo, removed, onBack
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(if (habit == null) R.string.create else R.string.save),
                        color = palette.glyph.copy(alpha = if (enabled) 1f else 0.55f),
                        fontSize = scale.sp(50)
                    )
                }
            }
        }
        AnimatedContent(
            picker, Modifier.matchParentSize(),
            transitionSpec = {
                (fadeIn(tween(190)) + scaleIn(tween(215), initialScale = 0.96f)) togetherWith
                    (fadeOut(tween(145)) + scaleOut(tween(150), targetScale = 0.98f))
            },
            label = "Habit picker"
        ) { target ->
            if (target == null) {
                Box(Modifier.fillMaxSize())
            } else {
                HabitPicker(target, color, icon, scale, referenceTop, { picker = null }, { color = it }, { icon = it })
            }
        }
    }
}

@Composable
private fun HabitNameField(
    value: String,
    onValueChange: (String) -> Unit,
    scale: ReferenceScale,
    enabled: Boolean
) {
    val focus = LocalFocusManager.current
    val label = stringResource(R.string.habit_name)
    val style = InvolveText.copy(
        color = palette.ink, fontSize = scale.sp(64), lineHeight = scale.sp(68), textAlign = TextAlign.Center
    )
    Box(scale.frame(190, 1510, 840, 93)) {
        BasicTextField(
            value, onValueChange,
            Modifier.matchParentSize().padding(bottom = scale.dp(3)).semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(palette.glyph),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            decorationBox = { input ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text(label, color = palette.glyph, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { input() }
                }
            }
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(scale.dp(2))
                .background(palette.glyph.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun HabitPhoto(
    media: LocalMedia,
    file: String?,
    source: Uri?,
    scale: ReferenceScale,
    onPick: (Uri) -> Unit,
    onRemove: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPick(uri)
    }
    val hasPhoto = file != null || source != null
    Box(
        scale.frame(160, 570, 900, 900).referenceGlass(
            scale, scale.corners(100), palette.controlGlass, stroke = 3, inset = 25
        )
    ) {
        if (hasPhoto) LocalPhoto(media, file, Modifier.matchParentSize(), uri = source) {}
        val photoButton = if (hasPhoto) scale.frame(55, 731, 625, 120) else scale.frame(100, 390, 700, 120)
        Box(
            photoButton.referenceGlass(scale, CircleShape, palette.controlGlass, elevation = 19)
                .actionButton {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                stringResource(if (hasPhoto) R.string.replace_photo else R.string.choose_photo),
                color = palette.placeholder, fontSize = scale.sp(50),
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (hasPhoto) {
            val label = stringResource(R.string.remove_photo)
            Box(
                scale.frame(725, 731, 120, 120).referenceGlass(scale, CircleShape, elevation = 20)
                    .semantics { contentDescription = label }
                    .actionButton(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(Glyph.CROSS, Modifier.size(scale.dp(60)), palette.glyph)
            }
        }
    }
}

@Composable
private fun EditorSelector(label: String, x: Int, scale: ReferenceScale, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(scale.frame(x - 25, 1658, 210, 69), contentAlignment = Alignment.Center) {
        Text(label, color = palette.glyph, fontSize = scale.sp(41))
    }
    Box(
        scale.frame(x, 1732, 160, 160).clip(scale.corners(40))
            .semantics { contentDescription = label }
            .actionButton(onClick = onClick)
    ) { content() }
}

@Composable
private fun HabitPicker(
    picker: Picker,
    color: Int,
    icon: HabitIcon,
    scale: ReferenceScale,
    referenceTop: Dp,
    onDismiss: () -> Unit,
    onColor: (Int) -> Unit,
    onIcon: (HabitIcon) -> Unit
) {
    val colors = picker == Picker.COLOR
    val colorLabels = listOf(
        R.string.color_red, R.string.color_orange, R.string.color_yellow, R.string.color_lime,
        R.string.color_green, R.string.color_turquoise, R.string.color_blue, R.string.color_deep_blue,
        R.string.color_purple, R.string.color_magenta, R.string.color_pink, R.string.color_gray
    )
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.matchParentSize().background(palette.pickerScrim)
                .clickable(interactionSource = null, indication = null, onClick = onDismiss)
                .clearAndSetSemantics {}
        )
        Box(
            Modifier.align(Alignment.TopCenter).offset(y = referenceTop)
                .size(scale.dp(ReferenceWidth), scale.dp(ReferenceHeight))
        ) {
            Box(scale.frame(130, 1131, 960, 125), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(if (colors) R.string.choose_habit_color else R.string.choose_habit_icon),
                    color = palette.pickerTitle, fontSize = scale.sp(64), textAlign = TextAlign.Center
                )
            }
            Box(scale.frame(215, 1307, 790, 580).selectableGroup()) {
                val options = if (colors) habitColors.size else HabitIcon.entries.size
                repeat(options) { index ->
                    val optionColor = habitColors[index]
                    val optionIcon = HabitIcon.entries[index]
                    val selected = if (colors) optionColor == color else optionIcon == icon
                    val label = stringResource(if (colors) colorLabels[index] else optionIcon.label())
                    val fill = if (colors) Brush.verticalGradient(listOf(Color(optionColor), Color(optionColor))) else palette.controlGlass
                    Box(
                        scale.frame((index % 4) * 210, (index / 4) * 210, 160, 160)
                            .referenceGlass(scale, scale.corners(40), fill, stroke = 3, inset = 18)
                            .semantics { contentDescription = label }
                            .actionChoice(selected) {
                                if (colors) onColor(optionColor) else onIcon(optionIcon)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!colors) HabitIconImage(optionIcon, Modifier.size(scale.dp(108)), palette.glyph)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReferenceMark(
    answer: Boolean,
    scale: ReferenceScale,
    modifier: Modifier,
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    selected: Boolean? = null
) {
    val iconScale by animateFloatAsState(
        if (selected == true) 1.13f else 1f, tween(170), label = "Check-in selection"
    )
    Box(
        modifier.referenceGlass(
            scale, CircleShape, palette.controlGlass, stroke = 4,
            elevation = if (selected == true) 0 else 21, inset = if (selected == true) 22 else 0
        ).semantics { contentDescription = label }.then(
            if (selected == null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            else Modifier.actionChoice(selected, enabled = enabled, onClick = onClick)
        ),
        contentAlignment = Alignment.Center
    ) {
        GlyphIcon(
            if (answer) Glyph.CHECK else Glyph.CROSS,
            Modifier.size(scale.dp(if (answer) 113 else 119)).graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
            palette.glyph
        )
    }
}

@Composable
internal fun EditorPage(
    title: String,
    onBack: () -> Unit,
    action: String,
    enabled: Boolean,
    onSave: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeading(title, onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MaterialTheme(colorScheme = palette.editorScheme) {
                Column(
                    Modifier.fillMaxWidth().silver(PanelShape).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content()
                }
            }
        }
        SilverButton(action, onSave, Modifier.padding(top = 12.dp), enabled = enabled)
    }
}
