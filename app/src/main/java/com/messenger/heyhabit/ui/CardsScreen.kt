package com.messenger.heyhabit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.messenger.heyhabit.HabitUiState
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.HomeMode
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.HabitWithEntries
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.entryOn
import com.messenger.heyhabit.data.progress
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val CardX = 60
private const val CardY = 50
private const val CardWidth = 1100
private const val CardHeight = 1800
private const val SwipeLabelFadeStart = 0.12f

@Composable
internal fun CardsScreen(state: HabitUiState, model: HabitViewModel, scale: ReferenceScale) {
    val record = state.deck.firstOrNull()
    var cardInMotion by remember(state.today, record?.habit?.id) { mutableStateOf(false) }
    val ready = record != null && !state.busy && !cardInMotion
    val focus = LocalFocusManager.current
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            Box(Modifier.size(scale.dp(ReferenceWidth), scale.dp(ReferenceHeight))) {
                if (record != null) key(state.today) {
                    SwipeDeck(
                        state.deck.take(2), state.today, state.session.drafts[record.habit.id].orEmpty(),
                        model.media, state.busy, scale,
                        onNoteChange = { model.setNote(record.habit.id, state.today, it) },
                        onAnimation = { cardInMotion = it },
                        onRecord = { answer, onResult ->
                            focus.clearFocus()
                            model.record(record.habit.id, state.today, answer, onResult)
                        }
                    )
                }
                AnimatedVisibility(
                    visible = record != null,
                    modifier = scale.frame(0, 2260, ReferenceWidth, 120),
                    enter = fadeIn(tween(190)) + slideInVertically(tween(210)) { it / 4 },
                    exit = fadeOut(tween(170)) + slideOutVertically(tween(195)) { it / 3 }
                ) {
                    DeckControls(
                        state, scale, ready,
                        onUndo = {
                            focus.clearFocus()
                            model.undo()
                        },
                        onSkip = {
                            focus.clearFocus()
                            record?.let { model.defer(it.habit.id, state.today) }
                        }
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = record == null,
            modifier = Modifier.wrapContentSize(Alignment.TopStart).then(scale.frame(80, 400, 1060, 1980)),
            enter = fadeIn(tween(220, delayMillis = 65)) + slideInVertically(tween(240, delayMillis = 65)) { it / 45 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 55 }
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    val remaining = state.pending.size
                    if (state.records.isNotEmpty()) {
                        Text(
                            if (remaining > 0) pluralStringResource(R.plurals.deferred_count, remaining, remaining)
                            else stringResource(R.string.all_checked),
                            color = palette.headline, fontSize = 22.sp, textAlign = TextAlign.Center
                        )
                    }
                    if (remaining > 0) {
                        SilverButton(stringResource(R.string.revisit_deferred), model::revisitDeferred)
                    }
                    SilverButton(stringResource(R.string.go_to_widgets), { model.selectMode(HomeMode.WIDGETS) })
                    if (state.session.lastEntry != null) {
                        SilverButton(
                            stringResource(R.string.undo_check_in), model::undo,
                            enabled = !state.busy, icon = Glyph.UNDO
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckControls(state: HabitUiState, scale: ReferenceScale, ready: Boolean, onUndo: () -> Unit, onSkip: () -> Unit) {
    val undoLabel = stringResource(R.string.undo_check_in)
    val canUndo = ready && state.session.lastEntry != null
    Box(Modifier.fillMaxSize()) {
        Box(
            scale.frame(220, 0, 120, 120).referenceGlass(scale, CircleShape)
                .semantics { contentDescription = undoLabel }
                .actionButton(enabled = canUndo, onClick = onUndo),
            contentAlignment = Alignment.Center
        ) {
            GlyphIcon(
                Glyph.UNDO, Modifier.size(scale.dp(77)),
                palette.glyph.copy(alpha = if (canUndo) 1f else 0.55f)
            )
        }
        Box(
            scale.frame(360, 0, 500, 120).referenceGlass(scale, CircleShape)
                .actionButton(enabled = ready, onClick = onSkip),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.skip), color = palette.glyph, fontSize = scale.sp(52), maxLines = 1)
        }
        Box(scale.frame(868, 0, 255, 120), contentAlignment = Alignment.CenterStart) {
            Text(
                stringResource(R.string.checked_progress, state.due.size - state.pending.size, state.due.size),
                color = palette.headline, fontSize = scale.sp(50), maxLines = 1
            )
        }
    }
}

@Composable
private fun SwipeDeck(
    cards: List<HabitWithEntries>,
    today: LocalDate,
    note: String,
    media: LocalMedia,
    busy: Boolean,
    scale: ReferenceScale,
    onNoteChange: (String) -> Unit,
    onAnimation: (Boolean) -> Unit,
    onRecord: (Boolean, (Boolean) -> Unit) -> Unit
) {
    val frontId = cards.first().habit.id
    val scope = rememberCoroutineScope()
    val feedback = LocalHapticFeedback.current
    var offset by remember(frontId) { mutableFloatStateOf(0f) }
    var animating by remember(frontId) { mutableStateOf(false) }
    val latestBusy by rememberUpdatedState(busy)
    val widthPx = with(LocalDensity.current) { scale.dp(CardWidth).roundToPx().coerceAtLeast(1).toFloat() }
    val swipeThreshold = (widthPx * 0.21f).coerceAtLeast(1f)
    val swipeProgress = { (offset / swipeThreshold).coerceIn(-1f, 1f) }
    fun resetMotion() {
        offset = 0f
        animating = false
        onAnimation(false)
    }

    fun animateCard(answer: Boolean?, fromSwipe: Boolean) {
        if (animating || latestBusy) return
        if (fromSwipe && answer != null) feedback.performHapticFeedback(HapticFeedbackType.Confirm)
        animating = true
        onAnimation(true)
        scope.launch {
            val target = when (answer) {
                true -> widthPx * 1.45f
                false -> -widthPx * 1.45f
                null -> 0f
            }
            try {
                animate(offset, target, animationSpec = tween(165)) { value, _ -> offset = value }
            } finally {
                // Leave the answered card offscreen until Room advances the deck.
                if (answer == null) resetMotion()
                else onRecord(answer) { saved -> if (!saved) resetMotion() }
            }
        }
    }

    val dragState = rememberDraggableState { offset += it }
    Box(
        scale.frame(0, 350, 1220, 1895)
            // Measure swipes on the stationary container while only the card layer moves.
            .draggable(
                state = dragState, orientation = Orientation.Horizontal, enabled = !animating && !busy,
                onDragStopped = {
                    animateCard(if (abs(offset) >= swipeThreshold) offset > 0 else null, fromSwipe = true)
                }
            )
    ) {
        for (card in cards.asReversed()) key(card.habit.id) {
            val isFront = card.habit.id == frontId
            val surface = if (isFront) Modifier.matchParentSize()
            else Modifier.matchParentSize().blurUnderSwipingCard(scale) { offset }
                .clearAndSetSemantics { hideFromAccessibility() }
            Box(surface) {
                CheckInCard(
                    card, today, if (isFront) note else "", media, !isFront || animating || busy, scale,
                    onNoteChange = onNoteChange,
                    onRecord = { animateCard(it, fromSwipe = false) },
                    swipeProgress = swipeProgress.takeIf { isFront },
                    modifier = scale.frame(CardX, CardY, CardWidth, CardHeight).graphicsLayer {
                        translationX = if (isFront) offset else 0f
                        rotationZ = if (isFront) swipeRotation(offset, widthPx) else 0f
                        val covered = if (isFront) 0f else 1f - (abs(offset) / (widthPx * 0.55f)).coerceIn(0f, 1f)
                        scaleX = 1f - 0.04f * covered
                        scaleY = scaleX
                        translationY = scale.dp(65).toPx() * covered
                    }
                )
            }
        }
    }
}

private fun swipeRotation(offset: Float, width: Float): Float =
    (offset / width).coerceIn(-1f, 1f) * 19f

@Composable
private fun Modifier.blurUnderSwipingCard(scale: ReferenceScale, swipeOffset: () -> Float): Modifier {
    val layer = rememberGraphicsLayer()
    return drawWithCache {
        val width = scale.dp(CardWidth).roundToPx().coerceAtLeast(1).toFloat()
        val height = scale.dp(CardHeight).roundToPx().coerceAtLeast(1).toFloat()
        val left = scale.dp(CardX).roundToPx().toFloat()
        val top = scale.dp(CardY).roundToPx().toFloat()
        val outline = Path().apply {
            addOutline(ReferenceCardShape.createOutline(Size(width, height), layoutDirection, this@drawWithCache))
            translate(Offset(left, top))
        }
        val mask = Path()
        val transform = Matrix()
        val radius = scale.dp(30).toPx()
        val blur = BlurEffect(radius, radius, TileMode.Decal)
        onDrawWithContent {
            if (!blur.isSupported()) {
                drawContent()
                return@onDrawWithContent
            }
            val offset = swipeOffset()
            transform.resetToPivotedTransform(
                pivotX = left + width / 2f, pivotY = top + height / 2f,
                translationX = offset, rotationZ = swipeRotation(offset, width)
            )
            mask.rewind()
            mask.addPath(outline)
            mask.transform(transform)
            layer.record { this@onDrawWithContent.drawContent() }
            layer.renderEffect = blur
            clipPath(mask, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
            clipPath(mask) { drawLayer(layer) }
        }
    }
}

@Composable
private fun CheckInCard(
    record: HabitWithEntries,
    today: LocalDate,
    note: String,
    media: LocalMedia,
    busy: Boolean,
    scale: ReferenceScale,
    onNoteChange: (String) -> Unit,
    onRecord: (Boolean) -> Unit,
    swipeProgress: (() -> Float)?,
    modifier: Modifier
) {
    val habit = record.habit
    val accent = Color(habit.color)
    val progress = remember(record) { record.progress() }
    Box(modifier.referenceGlass(scale, ReferenceCardShape, palette.cardGlass, inset = 34, elevation = 21)) {
        HabitCover(habit, media, scale.frame(100, 100, 900, 900), shape = scale.corners(100)) {
            Box(scale.frame(0, 620, 900, 280).background(HabitCoverShade))
            ReferenceWeekStrip(record, today, scale, scale.frame(25, 725, 850, 150))
            if (swipeProgress != null) {
                for (answer in listOf(false, true)) {
                    Box(
                        scale.frame(if (answer) 38 else 672, 38, 190, 96)
                            .graphicsLayer {
                                val progress = swipeProgress()
                                val travel = if (answer) progress else -progress
                                val fade = (travel - SwipeLabelFadeStart) / (1f - SwipeLabelFadeStart)
                                alpha = FastOutSlowInEasing.transform(fade.coerceIn(0f, 1f))
                            }
                            .referenceGlass(scale, CircleShape)
                            .clearAndSetSemantics { hideFromAccessibility() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(answerLabel(answer)), color = palette.ink, fontSize = scale.sp(43))
                    }
                }
            }
        }
        Row(
            scale.frame(130, 1026, 840, 122),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(scale.dp(20))
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scale.dp(18))
            ) {
                Text(
                    habit.name, Modifier.weight(1f, fill = false),
                    color = palette.titleInk, fontSize = scale.sp(64), lineHeight = scale.sp(70),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                HabitIconImage(habit.icon, Modifier.size(scale.dp(85)), palette.glyph)
            }
            Text(
                goalProgressLabel(progress),
                color = palette.titleInk, fontSize = scale.sp(43), maxLines = 1
            )
        }
        ReferenceTextField(
            note, { onNoteChange(it.take(1000)) }, stringResource(R.string.add_note),
            scale, scale.frame(100, 1160, 900, 230),
            enabled = !busy,
            label = stringResource(R.string.note)
        )
        for (answer in listOf(false, true)) {
            ReferenceMark(
                answer, scale,
                scale.frame(if (answer) 745 else 95, 1455, 260, 260).graphicsLayer {
                    val progress = swipeProgress?.invoke() ?: 0f
                    val emphasis = if (answer) progress else -progress
                    val sizeMultiplier = 1f + emphasis * 0.12f
                    scaleX = sizeMultiplier
                    scaleY = sizeMultiplier
                },
                enabled = !busy, label = stringResource(answerLabel(answer)), onClick = { onRecord(answer) }
            )
        }
        progress.goalFraction?.let { fraction ->
            ProgressRing(fraction, accent, scale.frame(420, 1455, 260, 260), strokeFraction = 0.20f)
        }
    }
}

@Composable
internal fun ReferenceWeekStrip(
    record: HabitWithEntries,
    today: LocalDate,
    scale: ReferenceScale,
    modifier: Modifier,
    compact: Boolean = false
) {
    val surface = if (compact) modifier else modifier.referenceGlass(scale, scale.corners(75))
    Row(
        surface, horizontalArrangement = Arrangement.spacedBy(scale.dp(if (compact) 15 else 19), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 6 downTo 0) {
            val date = today.minusDays(index.toLong())
            val answer = record.entryOn(date)?.answer
            val label = stringResource(R.string.answer_on_date, localizedDate(date), stringResource(answerLabel(answer)))
            val side = if (compact) (if (index == 0) 59 else 48) else (if (index == 0) 100 else 76)
            val radius = if (compact) (if (index == 0) 18 else 14) else (if (index == 0) 31 else 23)
            val shade = when {
                answer == null -> palette.tintSurface(Color(0xff888888), 0.40f).copy(alpha = 0.4f)
                !answer && !compact -> palette.shadow.copy(alpha = 0.4f)
                else -> palette.tintSurface(Color.White, 0.27f).copy(alpha = if (answer) 0.84f else 0.80f)
            }
            Box(
                Modifier.size(scale.dp(side))
                    .referenceGlass(
                        scale, scale.corners(radius), Brush.verticalGradient(listOf(shade, shade)),
                        stroke = if (compact) 1 else if (index == 0) 6 else 4,
                        elevation = if (index == 0) 7 else 0
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                if (answer != null) {
                    GlyphIcon(
                        if (answer) Glyph.CHECK else Glyph.CROSS, Modifier.size(scale.dp(side) * 0.62f),
                        if (!answer && !compact) palette.border else palette.glyph
                    )
                }
            }
        }
    }
}
