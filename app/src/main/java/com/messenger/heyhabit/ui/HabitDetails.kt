package com.messenger.heyhabit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.Habit
import com.messenger.heyhabit.data.HabitProgress
import com.messenger.heyhabit.data.HabitWithEntries
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.entryOn
import com.messenger.heyhabit.data.progress
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor

private const val MenuX = 500
private const val MenuY = 180
private const val MenuWidth = 500
private const val MenuHeight = 494
private const val MenuCorner = 100
private val DetailMuted = Color(0xff656565)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HabitDetails(
    record: HabitWithEntries,
    today: LocalDate,
    busy: Boolean,
    model: HabitViewModel,
    scale: ReferenceScale,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenFailed: () -> Unit
) {
    val habit = record.habit
    val context = LocalContext.current
    val inviteTitle = stringResource(R.string.invite)
    val inviteText = stringResource(R.string.invite_habit_text, habit.name)
    val progress = remember(record) { record.progress() }
    val todayNumber = today.toEpochDay()
    val days = remember(record, todayNumber) {
        val saved = record.entries.map { it.day }.filter { it != todayNumber }.sortedDescending()
        if (habit.createdOn <= todayNumber) listOf(todayNumber) + saved else saved
    }
    var menuOpen by rememberSaveable(habit.id) { mutableStateOf(false) }
    val menuTransition = updateTransition(menuOpen, label = "Habit menu")
    val menuOpacity by menuTransition.animateFloat(transitionSpec = { tween(165) }, label = "Habit menu opacity") {
        if (it) 1f else 0f
    }
    var confirmDelete by rememberSaveable(habit.id) { mutableStateOf(false) }
    var editingDay by rememberSaveable(habit.id) { mutableStateOf<Long?>(null) }
    var draft by rememberSaveable(habit.id) { mutableStateOf("") }
    var revealedDay by remember(habit.id) { mutableStateOf<Long?>(null) }
    var deletingDay by rememberSaveable(habit.id) { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    val dragging by listState.interactionSource.collectIsDraggedAsState()
    val focus = LocalFocusManager.current
    fun closeNote() {
        editingDay = null
        focus.clearFocus()
    }
    fun finishNote() {
        val day = editingDay?.let(LocalDate::ofEpochDay) ?: return
        val entry = record.entryOn(day)
        if (entry == null || entry.note == draft.trim()) {
            closeNote()
        } else if (!busy) {
            model.editEntry(habit.id, day, entry.answer, draft, ::closeNote)
        }
    }
    fun dismissRow() {
        revealedDay = null
        finishNote()
    }
    val dismissCurrentRow by rememberUpdatedState(::dismissRow)
    LaunchedEffect(dragging) {
        if (dragging) dismissRow()
    }
    LaunchedEffect(editingDay) {
        val day = editingDay ?: return@LaunchedEffect
        val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == day }
        // Lazy list offsets are relative to the content padding below the header.
        if (row != null && row.offset < 0) listState.animateScrollToItem(row.index)
    }
    val keyboardVisible = WindowInsets.isImeVisible
    var keyboardOpened by remember(editingDay) { mutableStateOf(false) }
    LaunchedEffect(editingDay, keyboardVisible) {
        if (editingDay != null) {
            if (keyboardVisible) keyboardOpened = true
            else if (keyboardOpened) finishNote()
        }
    }
    val deleteBlur by animateDpAsState(
        if (deletingDay == null) 0.dp else scale.dp(30), tween(210), label = "Entry deletion backdrop"
    )
    BackHandler(menuOpen || editingDay != null || deletingDay != null || revealedDay != null) {
        when {
            deletingDay != null -> deletingDay = null
            menuOpen -> menuOpen = false
            else -> dismissRow()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().blur(deleteBlur).blurBehindHabitMenu(scale) { menuOpacity }) {
            LazyColumn(
                Modifier.fillMaxSize().historyScrollEffects(scale, listState).imePadding()
                    .pointerInput(Unit) { detectTapGestures { dismissCurrentRow() } },
                state = listState,
                contentPadding = PaddingValues(top = scale.dp(390), bottom = scale.dp(110)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(scale.dp(20)),
                userScrollEnabled = !menuOpen && deletingDay == null
            ) {
                item { HabitDetailCard(record, today, model.media, scale) }
                item { HabitDetailProgress(habit, progress, record.entries.size, scale) }
                items(days, key = { it }) { number ->
                    val day = LocalDate.ofEpochDay(number)
                    val entry = record.entryOn(day)
                    HabitHistoryRow(
                        day, entry, scale,
                        enabled = !busy && !menuOpen && deletingDay == null && day <= today &&
                            (editingDay == null || editingDay == number),
                        revealed = revealedDay == number,
                        onRevealChange = { open ->
                            if (open) revealedDay = number
                            else if (revealedDay == number) revealedDay = null
                        },
                        editing = editingDay == number,
                        draft = if (editingDay == number) draft else "",
                        onEditNote = {
                            if (editingDay == null && entry != null) {
                                revealedDay = null
                                draft = entry.note
                                editingDay = number
                            }
                        },
                        onNoteChange = { draft = it },
                        onSaveNote = { if (editingDay == number) finishNote() },
                        onAnswer = { answer ->
                            revealedDay = null
                            model.editEntry(habit.id, day, answer, entry?.note.orEmpty())
                        },
                        onDelete = {
                            revealedDay = null
                            deletingDay = number
                        }
                    )
                }
            }
            // Keep obscured rows from intercepting taps on the title.
            Box(scale.frame(0, 0, ReferenceWidth, 330).pointerInput(Unit) {
                detectTapGestures { dismissCurrentRow() }
            })
            HabitDetailTitle(habit, scale)
        }
        val menuVisible = menuTransition.currentState || menuTransition.targetState
        if (menuVisible) {
            Box(
                Modifier.matchParentSize().pointerInput(Unit) {
                    detectTapGestures { menuOpen = false }
                }
            )
            HabitActionMenu(
                menuOpen, scale, opacity = { menuOpacity }, onDismiss = { menuOpen = false },
                onEdit = onEdit,
                onInvite = { context.sharePlainText(inviteTitle, inviteText, onOpenFailed) },
                onDelete = { confirmDelete = true }
            )
        }
        DetailButton(Glyph.UNDO, stringResource(R.string.back), scale, scale.frame(60, 180, 150, 150)) {
            when {
                menuVisible -> menuOpen = false
                editingDay != null || revealedDay != null -> dismissRow()
                else -> onBack()
            }
        }
        DetailButton(
            if (menuOpen) Glyph.CROSS else Glyph.MORE,
            stringResource(if (menuOpen) R.string.close else R.string.habit_menu),
            scale, scale.frame(1010, 180, 150, 150)
        ) {
            dismissRow()
            menuOpen = !menuOpen
        }
        ModalOverlay(deletingDay != null, onBackdropClick = { deletingDay = null }) {
            EntryDeleteConfirmation(
                scale, Modifier.align(Alignment.Center), enabled = !busy,
                onCancel = { deletingDay = null },
                onDelete = {
                    deletingDay?.let {
                        model.editEntry(habit.id, LocalDate.ofEpochDay(it), null, "") { deletingDay = null }
                    }
                }
            )
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_habit)) },
            text = { Text(stringResource(R.string.delete_habit_message, habit.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        model.deleteHabit(habit.id, onBack)
                    },
                    enabled = !busy
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun HabitDetailTitle(habit: Habit, scale: ReferenceScale) {
    Row(
        scale.frame(230, 180, 760, 150),
        horizontalArrangement = Arrangement.spacedBy(scale.dp(24), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            habit.name, Modifier.weight(1f, fill = false),
            color = palette.headline, fontSize = scale.sp(64), lineHeight = scale.sp(67),
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        HabitIconImage(habit.icon, Modifier.size(scale.dp(85)), palette.glyph)
    }
}

@Composable
private fun HabitDetailCard(record: HabitWithEntries, today: LocalDate, media: LocalMedia, scale: ReferenceScale) {
    Box(
        Modifier.size(scale.dp(1100))
            .referenceGlass(scale, ReferenceDetailCardShape, palette.cardGlass, elevation = 24)
    ) {
        HabitCover(record.habit, media, scale.frame(100, 100, 900, 900), shape = scale.corners(100)) {
            Box(scale.frame(0, 620, 900, 280).background(HabitCoverShade))
            ReferenceWeekStrip(record, today, scale, scale.frame(25, 725, 850, 150))
        }
    }
}

@Composable
private fun HabitDetailProgress(habit: Habit, progress: HabitProgress, attempts: Int, scale: ReferenceScale) {
    val goal = progress.goalDays
    val count = if (goal == null) progress.days.toString() else stringResource(R.string.progress_fraction, progress.days, goal)
    val unit = pluralStringResource(R.plurals.progress_day_unit, goal ?: progress.days)
    val unitColor = palette.subduedInk(DetailMuted)
    Box(
        Modifier.size(scale.dp(1100), scale.dp(295))
            .referenceGlass(scale, CircleShape, palette.cardGlass, elevation = 22)
    ) {
        progress.goalFraction?.let { fraction ->
            ProgressRing(fraction, Color(habit.color), scale.frame(47, 33, 226, 226), strokeFraction = 0.21f)
        }
        val countFrame = if (goal == null) scale.frame(99, 81, 507, 132) else scale.frame(319, 81, 307, 132)
        Box(countFrame, contentAlignment = Alignment.CenterStart) {
            Text(
                buildAnnotatedString {
                    append(count)
                    withStyle(SpanStyle(color = unitColor, fontSize = scale.sp(36))) {
                        append(' ')
                        append(unit)
                    }
                },
                color = palette.titleInk, fontSize = scale.sp(48), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            scale.frame(607, 65, 383, 166),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            DetailStatistic(stringResource(R.string.attempts), attempts, scale)
            DetailStatistic(stringResource(R.string.best_streak), progress.bestStreak, scale)
        }
    }
}

@Composable
private fun DetailStatistic(label: String, value: Int, scale: ReferenceScale) {
    Row(horizontalArrangement = Arrangement.spacedBy(scale.dp(13))) {
        Text(label, Modifier.alignByBaseline(), color = palette.subduedInk(DetailMuted), fontSize = scale.sp(36), maxLines = 1)
        Text(value.toString(), Modifier.alignByBaseline(), color = palette.titleInk, fontSize = scale.sp(48), maxLines = 1)
    }
}

@Composable
private fun DetailButton(
    icon: Glyph,
    label: String,
    scale: ReferenceScale,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier.referenceGlass(scale, CircleShape, palette.panelGlass)
            .actionButton(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        GlyphIcon(icon, Modifier.size(scale.dp(if (icon == Glyph.UNDO) 84 else 75)), palette.glyph)
    }
}

@Composable
private fun HabitActionMenu(
    expanded: Boolean,
    scale: ReferenceScale,
    opacity: () -> Float,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onInvite: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        scale.frame(MenuX, MenuY, MenuWidth, MenuHeight).graphicsLayer {
            alpha = opacity()
            scaleX = menuScale(alpha)
            scaleY = scaleX
            transformOrigin = TransformOrigin(1f, 0f)
        }.referenceGlass(scale, scale.corners(MenuCorner), palette.menuGlass)
    ) {
        val actions = listOf(R.string.edit to onEdit, R.string.invite to onInvite, R.string.delete to onDelete)
        actions.forEachIndexed { index, (label, action) ->
            Box(
                scale.frame(0, 22 + index * 150, MenuWidth, 150)
                    .actionButton(enabled = expanded) {
                        onDismiss()
                        action()
                    }
                    .padding(horizontal = scale.dp(30)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(label), color = palette.glyph, fontSize = scale.sp(48),
                    lineHeight = scale.sp(58), textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        for (y in listOf(171, 321)) {
            Box(scale.frame(100, y, 300, 1).background(palette.glyph.copy(alpha = 0.5f)))
        }
    }
}

@Composable
private fun Modifier.blurBehindHabitMenu(scale: ReferenceScale, opacity: () -> Float): Modifier {
    val layer = rememberGraphicsLayer()
    return drawWithCache {
        val left = scale.dp(MenuX).toPx()
        val top = scale.dp(MenuY).toPx()
        val width = scale.dp(MenuWidth).toPx()
        val height = scale.dp(MenuHeight).toPx()
        val corner = scale.dp(MenuCorner).toPx()
        val radius = scale.dp(18).toPx()
        val settledBlur = BlurEffect(radius, radius, TileMode.Decal)
        val margin = radius * 3f
        val sampleX = floor(left - margin)
        val sampleY = floor(top - margin)
        val sampleSize = IntSize(
            (ceil(left + width + margin) - sampleX).toInt(),
            (ceil(top + height + margin) - sampleY).toInt()
        )
        val mask = Path()
        onDrawWithContent {
            val fraction = opacity()
            if (fraction == 0f || !settledBlur.isSupported()) {
                drawContent()
                return@onDrawWithContent
            }
            val factor = menuScale(fraction)
            val right = left + width
            val rect = Rect(right - width * factor, top, right, top + height * factor)
            mask.rewind()
            mask.addRoundRect(RoundRect(rect, CornerRadius(corner * factor)))

            // Record the panel's backdrop and enough surrounding pixels for the blur kernel.
            layer.record(size = sampleSize) {
                translate(-sampleX, -sampleY) { this@onDrawWithContent.drawContent() }
            }
            val currentRadius = radius * fraction
            layer.renderEffect = if (fraction == 1f) settledBlur
            else BlurEffect(currentRadius, currentRadius, TileMode.Decal)
            clipPath(mask, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
            clipPath(mask) { translate(sampleX, sampleY) { drawLayer(layer) } }
        }
    }
}

private fun menuScale(opacity: Float): Float = 0.96f + 0.04f * opacity
