package com.messenger.heyhabit.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.DailyEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private val HistoryDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)

@Composable
internal fun HabitHistoryRow(
    day: LocalDate,
    entry: DailyEntry?,
    scale: ReferenceScale,
    enabled: Boolean,
    revealed: Boolean,
    onRevealChange: (Boolean) -> Unit,
    editing: Boolean,
    draft: String,
    onEditNote: () -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveNote: () -> Unit,
    onAnswer: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val answer = entry?.answer
    val status = stringResource(answerLabel(answer))
    val changeAnswer = stringResource(R.string.edit_entry)
    val removeEntry = stringResource(R.string.clear_entry)
    val showDelete = stringResource(R.string.show_entry_delete)
    val feedback = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val openMenu = {
        onRevealChange(false)
        menuOpen = true
    }
    val closeMenu = { menuOpen = false }
    val scope = rememberCoroutineScope()
    val distance = with(LocalDensity.current) { scale.dp(180).toPx() }
    val swipe = remember(day, distance) {
        AnchoredDraggableState(revealed, DraggableAnchors {
            false at 0f
            true at -distance
        })
    }
    val showButton by remember(swipe) { derivedStateOf { swipe.requireOffset() < 0f } }
    LaunchedEffect(swipe.settledValue) {
        if (swipe.settledValue != revealed) {
            if (swipe.settledValue) feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onRevealChange(swipe.settledValue)
        }
    }
    LaunchedEffect(revealed) {
        if (!revealed && swipe.settledValue) swipe.animateTo(false, tween(180))
    }
    fun Modifier.entryActions(onClickLabel: String? = null, onTap: () -> Unit): Modifier {
        if (!enabled || editing) return this
        return combinedClickable(
            role = Role.Button, onClickLabel = onClickLabel,
            hapticFeedbackEnabled = false,
            onLongClickLabel = changeAnswer, onLongClick = openMenu,
            onClick = { if (revealed) onRevealChange(false) else onTap() }
        )
    }

    Box(
        Modifier.fillMaxWidth().anchoredDraggable(
            state = swipe,
            orientation = Orientation.Horizontal,
            enabled = enabled && entry != null && !editing && !menuOpen
        ),
        contentAlignment = Alignment.Center
    ) {
        // Share the travel between the row and the button so both stay inside the screen.
        if (showButton) {
            Box(
                Modifier.size(scale.dp(150)).graphicsLayer {
                    val progress = (-swipe.requireOffset() / distance).coerceIn(0f, 1f)
                    translationX = scale.dp(425).toPx() + distance * progress / 2f
                    alpha = progress
                    scaleX = 0.65f + progress * 0.35f
                    scaleY = scaleX
                }.referenceGlass(scale, CircleShape, palette.controlGlass, stroke = 3, elevation = 14)
                    .actionButton(enabled = enabled && revealed && entry != null, onClick = onDelete)
                    .semantics { contentDescription = removeEntry },
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(Glyph.TRASH, Modifier.size(scale.dp(78)), Color(0xffc34343))
            }
        }
        Row(
            Modifier.width(scale.dp(1000)).heightIn(min = scale.dp(200))
                .graphicsLayer { translationX = swipe.requireOffset() / 2f }
                .referenceGlass(scale, scale.corners(50), palette.cardGlass, elevation = 18)
                .padding(top = scale.dp(15), bottom = scale.dp(15), end = scale.dp(15)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Column(
                    Modifier.width(scale.dp(230))
                        .entryActions(changeAnswer, openMenu)
                        .semantics {
                            if (enabled && entry != null && !editing && !revealed) {
                                customActions = listOf(CustomAccessibilityAction(showDelete) {
                                    scope.launch { swipe.animateTo(true, tween(180)) }
                                    true
                                })
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(scale.dp(7))
                ) {
                    Text(
                        day.format(HistoryDateFormat), color = palette.subduedInk(Color(0xff656565)),
                        fontSize = scale.sp(32), lineHeight = scale.sp(39), maxLines = 1
                    )
                    Box(
                        Modifier.size(scale.dp(80))
                            .referenceGlass(scale, scale.corners(25), palette.controlGlass, stroke = 4, elevation = 10)
                            .semantics { contentDescription = status },
                        contentAlignment = Alignment.Center
                    ) {
                        if (answer != null) {
                            GlyphIcon(
                                if (answer) Glyph.CHECK else Glyph.CROSS, Modifier.size(scale.dp(50)), palette.glyph
                            )
                        }
                    }
                }
                EntryAnswerMenu(menuOpen && enabled, answer, scale, closeMenu) { value ->
                    closeMenu()
                    if (value != answer) onAnswer(value)
                }
            }

            val noteArea = Modifier.weight(1f).heightIn(min = scale.dp(170))
                .referenceGlass(scale, scale.corners(50), palette.controlGlass, stroke = 3, inset = 19)
            if (editing) {
                InlineEntryNote(draft, enabled, scale, noteArea, onNoteChange, onSaveNote)
            } else {
                val note = entry?.note.orEmpty()
                Box(
                    noteArea.entryActions(onTap = if (entry == null) openMenu else onEditNote)
                        .padding(horizontal = scale.dp(29), vertical = scale.dp(24)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        note.ifBlank { stringResource(if (entry == null) R.string.today_unanswered else R.string.add_note) },
                        color = if (note.isBlank()) palette.placeholder else palette.glyph,
                        fontSize = scale.sp(33), lineHeight = scale.sp(42), textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryAnswerMenu(
    open: Boolean,
    answer: Boolean?,
    scale: ReferenceScale,
    onDismiss: () -> Unit,
    onAnswer: (Boolean) -> Unit
) {
    val transition = updateTransition(open, label = "Entry answer menu")
    val opacity by transition.animateFloat(transitionSpec = { tween(160) }, label = "Answer menu opacity") {
        if (it) 1f else 0f
    }
    if (transition.currentState || transition.targetState) {
        Popup(
            alignment = Alignment.BottomStart, onDismissRequest = onDismiss,
            properties = PopupProperties(focusable = true)
        ) {
            Column(
                Modifier.width(scale.dp(345)).graphicsLayer {
                    alpha = opacity
                    scaleX = 0.96f + 0.04f * opacity
                    scaleY = scaleX
                }.referenceGlass(scale, scale.corners(62), palette.menuGlass, elevation = 12)
                    .padding(vertical = scale.dp(10)).selectableGroup(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (value in listOf(false, true)) {
                    if (value) {
                        Box(Modifier.width(scale.dp(220)).height(scale.dp(1)).background(palette.glyph.copy(alpha = 0.45f)))
                    }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 45.dp).actionChoice(
                            selected = answer == value, enabled = open,
                            onClick = { onAnswer(value) }
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlyphIcon(if (value) Glyph.CHECK else Glyph.CROSS, Modifier.size(18.dp), palette.glyph)
                        Text(stringResource(answerLabel(value)), color = palette.glyph, fontSize = scale.sp(44))
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineEntryNote(
    draft: String,
    enabled: Boolean,
    scale: ReferenceScale,
    modifier: Modifier,
    onChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(requester) { requester.requestFocus() }
    val style = InvolveText.copy(
        color = palette.ink, fontSize = scale.sp(33), lineHeight = scale.sp(42), textAlign = TextAlign.Center
    )
    val label = stringResource(R.string.note)
    BasicTextField(
        draft, { onChange(it.take(1000)) },
        modifier.focusRequester(requester).onFocusChanged {
            if (focused && !it.isFocused && enabled) onSave()
            focused = it.isFocused
        }.semantics { contentDescription = label },
        enabled = enabled, textStyle = style, cursorBrush = SolidColor(palette.glyph),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (enabled) onSave() }),
        decorationBox = { input ->
            Box(
                Modifier.fillMaxWidth().padding(horizontal = scale.dp(29), vertical = scale.dp(24)),
                contentAlignment = Alignment.Center
            ) {
                if (draft.isEmpty()) Text(stringResource(R.string.add_note), color = palette.placeholder, style = style)
                Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { input() }
            }
        }
    )
}

@Composable
internal fun EntryDeleteConfirmation(
    scale: ReferenceScale,
    modifier: Modifier,
    enabled: Boolean,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier.width(scale.dp(900)).referenceGlass(scale, scale.corners(100), palette.menuGlass, elevation = 24)
            .padding(horizontal = scale.dp(46), vertical = scale.dp(55)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.delete_entry_confirmation), color = palette.ink,
            fontSize = scale.sp(59), lineHeight = scale.sp(66), textAlign = TextAlign.Center
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SilverButton(stringResource(R.string.cancel), onCancel, Modifier.weight(1f), enabled = enabled)
            SilverButton(stringResource(R.string.delete), onDelete, Modifier.weight(1f), enabled = enabled)
        }
    }
}
