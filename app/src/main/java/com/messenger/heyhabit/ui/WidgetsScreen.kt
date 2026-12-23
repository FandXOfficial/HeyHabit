package com.messenger.heyhabit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.messenger.heyhabit.HabitUiState
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.HabitWithEntries
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.WidgetLayout
import com.messenger.heyhabit.data.WidgetPosition
import com.messenger.heyhabit.data.WidgetSize
import com.messenger.heyhabit.data.entryOn
import com.messenger.heyhabit.data.progress
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class WidgetPlacement(val id: Long, val source: WidgetPosition, val target: WidgetPosition)
private data class WidgetDrop(val drag: WidgetDrag, val page: Int, val target: WidgetPosition?)
private data class WidgetResize(val id: Long, val source: WidgetPosition, val bounds: Rect, val target: WidgetPosition? = null)

private const val WidgetResizeMillis = 280
private const val WidgetPageSlideMillis = 320
private const val WidgetShadowRadius = 13
private const val WidgetPageSpacing = WidgetGridX + WidgetShadowRadius

private data class AnimatedWidgetFrame(
    val settledPosition: WidgetPosition,
    val bounds: State<Rect>,
    val radius: State<Float>
)

@Composable
private fun animateWidgetFrame(position: WidgetPosition): AnimatedWidgetFrame {
    val frame = updateTransition(position, label = "Widget frame")
    val bounds = frame.animateRect(transitionSpec = { tween(WidgetResizeMillis) }, label = "Widget bounds") {
        it.widgetBounds()
    }
    val radius = frame.animateFloat(transitionSpec = { tween(WidgetResizeMillis) }, label = "Widget corners") {
        it.size.widgetRadius.toFloat()
    }
    return AnimatedWidgetFrame(frame.currentState, bounds, radius)
}

@Composable
private fun Modifier.widgetFrame(bounds: Rect, radius: Float, scale: ReferenceScale, origin: Offset = Offset.Zero): Modifier {
    return offset(scale.unit * (bounds.left - origin.x), scale.unit * (bounds.top - origin.y))
        .size(scale.unit * bounds.width, scale.unit * bounds.height)
        .referenceGlass(
            scale, RoundedCornerShape(scale.unit * radius), palette.widgetGlass,
            elevation = WidgetShadowRadius
        )
}

@Composable
internal fun WidgetsScreen(
    state: HabitUiState,
    model: HabitViewModel,
    scale: ReferenceScale,
    savedPage: Int,
    onPageChanged: (Int) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit
) {
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var movingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var requestedPage by rememberSaveable { mutableStateOf<Int?>(null) }
    var resizingId by remember { mutableStateOf<Long?>(null) }
    var resize by remember { mutableStateOf<WidgetResize?>(null) }
    var drag by remember { mutableStateOf<WidgetDrag?>(null) }
    var turningPage by remember { mutableStateOf<Int?>(null) }
    var drop by remember { mutableStateOf<WidgetDrop?>(null) }
    var placement by remember { mutableStateOf<WidgetPlacement?>(null) }
    val latestState by rememberUpdatedState(state)
    val feedback = LocalHapticFeedback.current
    val unitPx = with(LocalDensity.current) { scale.unit.toPx() }
    val moving = state.records.firstOrNull { it.habit.id == movingId }
    val pages = remember(state.records) { state.records.groupBy { it.habit.widget.page } }
    val lastPage = pages.keys.maxOrNull() ?: 0
    val lastAvailablePage = lastPage + if (moving != null || drag?.moving == true) 1 else 0
    val pageCount = maxOf(lastAvailablePage, turningPage ?: 0, drop?.page ?: 0, drop?.drag?.source?.page ?: 0) + 1
    val pager = rememberPagerState(initialPage = savedPage.coerceIn(0, pageCount - 1)) { pageCount }
    val scope = rememberCoroutineScope()
    val resized = pages[pager.settledPage]?.firstOrNull { it.habit.id == resizingId }
    val resizeTransition = updateTransition(resized?.habit?.id, label = "Widget resize mode")
    val outlineOpacity by resizeTransition.animateFloat(
        transitionSpec = { tween(if (targetState == null) WidgetResizeMillis else 160) },
        label = "Resize outline opacity"
    ) {
        if (it == null) 0f else 1f
    }
    val outlineId = resizeTransition.targetState ?: resizeTransition.currentState
    // The outlined tile lives above the pager until the exit animation finishes.
    val pagingEnabled = drag == null && drop == null && resize == null &&
        resizingId == null && outlineId == null
    val outlined = pages[pager.settledPage]?.firstOrNull { it.habit.id == outlineId }
    val outlinedResize = resize?.takeIf { it.id == outlineId }
    val releasedResize = resize?.takeIf { it.target != null }
    val resizeSettle = remember(releasedResize?.id, releasedResize?.bounds) {
        Animatable(releasedResize?.bounds ?: Rect.Zero, Rect.VectorConverter)
    }
    val resizePosition = outlinedResize?.let { it.target ?: it.source } ?: outlined?.habit?.widget
    val resizeBounds = when {
        outlinedResize == null -> resizePosition?.widgetBounds()
        outlinedResize.target == null -> outlinedResize.bounds
        else -> resizeSettle.value
    }
    val resizeRadius by key(outlineId) {
        animateFloatAsState(
            (resizePosition?.size?.widgetRadius ?: 75).toFloat(),
            tween(WidgetResizeMillis), label = "Resize corners"
        )
    }
    val latestResizeBounds by rememberUpdatedState(resizeBounds)
    val released = drop
    val visibleDrag = drag ?: released?.drag
    val dragged = state.records.firstOrNull { it.habit.id == visibleDrag?.id }
    val settleOffset = remember(released?.drag) {
        Animatable(released?.drag?.topLeft ?: Offset.Zero, Offset.VectorConverter)
    }
    val lift by animateFloatAsState(if (drag == null) 0f else 1f, tween(180), label = "Widget lift")
    val liftOpacity by animateFloatAsState(
        when {
            drag != null -> 0.94f
            released != null && released.target == null -> 0f
            else -> 1f
        },
        tween(220), label = "Dragged widget opacity"
    )
    val dropTarget = drag?.destination(turningPage ?: pager.settledPage)
    val nearEdge = drag?.pageDirection() ?: 0

    fun savePlacement(request: WidgetPlacement, onRejected: () -> Unit = {}) {
        placement = request
        model.placeWidget(request.id, request.source, request.target) { saved ->
            if (!saved) {
                placement = null
                onRejected()
            }
        }
    }

    BackHandler(moving != null || resizingId != null) {
        movingId = null
        resizingId = null
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            onPageChanged(page)
            if (latestState.records.none { it.habit.id == resizingId && it.habit.widget.page == page }) {
                resizingId = null
            }
        }
    }
    LaunchedEffect(requestedPage, pageCount, pagingEnabled) {
        val page = requestedPage
        if (pagingEnabled && page != null && page < pageCount) {
            pager.animateScrollToPage(page, animationSpec = tween(WidgetPageSlideMillis))
            requestedPage = null
        }
    }
    LaunchedEffect(nearEdge, pager.settledPage, pageCount, turningPage) {
        val next = pager.settledPage + nearEdge
        if (turningPage == null && nearEdge != 0 && next in 0 until pageCount) {
            delay(450)
            if (drag?.pageDirection() == nearEdge) turningPage = next
        }
    }
    // Once started, the page turn completes even if the pointer leaves the edge.
    LaunchedEffect(turningPage) {
        val next = turningPage ?: return@LaunchedEffect
        try {
            pager.animateScrollToPage(next, animationSpec = tween(WidgetPageSlideMillis))
        } finally {
            turningPage = null
        }
    }
    LaunchedEffect(placement, state.records) {
        val current = placement ?: return@LaunchedEffect
        // Keep the preview in place until the saved position reaches the Room observer.
        if (state.records.none { it.habit.id == current.id && it.habit.widget == current.source }) {
            placement = null
        }
    }
    LaunchedEffect(releasedResize) {
        val motion = releasedResize ?: return@LaunchedEffect
        val target = motion.target ?: return@LaunchedEffect
        resizeSettle.animateTo(target.widgetBounds(), tween(WidgetResizeMillis))
        snapshotFlow { placement?.id }.first { it != motion.id }
        if (resize == motion) resize = null
    }
    LaunchedEffect(released) {
        if (released == null) return@LaunchedEffect
        snapshotFlow { turningPage }.first { it == null }
        val target = released.target?.widgetBounds()?.topLeft ?: released.drag.topLeft
        settleOffset.animateTo(target, tween(220))
        snapshotFlow { placement?.id }.first { it != released.drag.id }
        val lastSavedPage = latestState.records.maxOfOrNull { it.habit.widget.page } ?: 0
        if (pager.settledPage > lastSavedPage) {
            pager.animateScrollToPage(lastSavedPage, animationSpec = tween(WidgetPageSlideMillis))
        }
        if (drop == released) drop = null
    }

    Box(
        Modifier.fillMaxSize().pointerInput(pager, unitPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (movingId != null || editingId != null || drop != null || placement != null || resize != null ||
                    latestState.busy || pager.isScrollInProgress
                ) {
                    return@awaitEachGesture
                }
                val page = pager.settledPage
                val press = down.position / unitPx
                val habits = latestState.records.filter { it.habit.widget.page == page }
                val selected = habits.firstOrNull { it.habit.id == resizingId }?.habit
                val selectionBounds = selected?.let { habit ->
                    latestResizeBounds ?: habit.widget.widgetBounds()
                }
                val edge = selectionBounds?.resizeEdgeAt(press)
                if (selected != null && edge != null) {
                    down.consume()
                    val source = selected.widget
                    val occupied = habits.filter { it.habit.id != selected.id }.map { it.habit.widget }
                    val range = WidgetResizeRange(source, edge, occupied)
                    var lastSize = source.size
                    fun snapWithFeedback(bounds: Rect): WidgetPosition {
                        val position = range.snap(bounds)
                        if (position.size != lastSize) {
                            lastSize = position.size
                            feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        return position
                    }
                    val gesture = WidgetResize(selected.id, source, source.widgetBounds())
                    resize = gesture
                    try {
                        val release = trackWidgetPointer(down.id) { pointer ->
                            val bounds = range.boundsAt(pointer / unitPx - press)
                            snapWithFeedback(bounds)
                            resize = gesture.copy(bounds = bounds)
                        }
                        val bounds = release?.let { range.boundsAt(it / unitPx - press) } ?: resize?.bounds ?: gesture.bounds
                        val position = if (release != null && resizingId == selected.id) snapWithFeedback(bounds) else source
                        val settled = gesture.copy(bounds = bounds, target = position)
                        resize = settled
                        if (position != source) {
                            savePlacement(WidgetPlacement(selected.id, source, position)) {
                                if (resize == settled) resize = settled.copy(target = source)
                            }
                        }
                    } finally {
                        if (resize?.target == null) resize = null
                    }
                    return@awaitEachGesture
                }
                if (selectionBounds?.contains(press) == true) return@awaitEachGesture
                resizingId = null

                val habit = habits.firstOrNull { it.habit.widget.widgetBounds().contains(press) }?.habit
                    ?: return@awaitEachGesture
                val longPress = viewConfiguration.longPressTimeoutMillis
                val dragDelay = longPress * 4 / 5
                val resizeDelay = (longPress * 2).coerceAtLeast(1_000L)
                val interrupted = withTimeoutOrNull(dragDelay) {
                    awaitWidgetPress(down, capture = false)
                    true
                }
                if (interrupted == true) return@awaitEachGesture

                val source = habit.widget
                val lifted = WidgetDrag(habit.id, source, press - source.widgetBounds().topLeft, press)
                drag = lifted
                feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                try {
                    var movement: PointerInputChange? = null
                    val beyondHold = withTimeoutOrNull(resizeDelay - dragDelay) {
                        movement = awaitWidgetPress(down, capture = true)
                        true
                    }
                    val firstMove = movement
                    if (beyondHold == null) {
                        drag = null
                        resizingId = habit.id
                        trackWidgetPointer(down.id) {}
                    } else {
                        val release = if (firstMove?.pressed == true) {
                            drag = lifted.copy(pointer = firstMove.position / unitPx, moving = true)
                            trackWidgetPointer(down.id) {
                                drag = lifted.copy(pointer = it / unitPx, moving = true)
                            }
                        } else firstMove?.position
                        val releasedDrag = drag ?: lifted
                        val finalDrag = release?.let { releasedDrag.copy(pointer = it / unitPx) } ?: releasedDrag
                         val pageAtRelease = turningPage ?: pager.settledPage
                         val position = release?.let { finalDrag.destination(pageAtRelease) }
                        val occupied = latestState.records.filter { it.habit.id != habit.id }.map { it.habit.widget }
                        val valid = position?.takeIf { WidgetLayout.fits(it, occupied) }
                         val original = source.takeIf { it.page == pageAtRelease }
                         drop = WidgetDrop(finalDrag, pageAtRelease, valid ?: original)
                        if (valid != null && valid != source) {
                            savePlacement(WidgetPlacement(habit.id, source, valid)) {
                                 drop = WidgetDrop(finalDrag, pageAtRelease, original)
                            }
                        }
                    }
                } finally {
                    drag = null
                }
            }
        }
    ) {
        HorizontalPager(
            pager, scale.frame(0, WidgetGridY, ReferenceWidth, WidgetGridHeight),
            contentPadding = PaddingValues(horizontal = scale.dp(WidgetGridX)),
            pageSpacing = scale.dp(WidgetPageSpacing),
            userScrollEnabled = pagingEnabled
        ) { page ->
            WidgetBoard(
                page = page,
                records = pages[page].orEmpty(),
                moving = moving,
                hiddenId = visibleDrag?.id ?: outlined?.habit?.id,
                resizePosition = resizePosition?.takeIf { it.page == page },
                resizeBounds = resizeBounds?.takeIf { resizePosition?.page == page },
                dropTarget = dropTarget?.takeIf { it.page == page },
                today = state.today,
                media = model.media,
                scale = scale,
                onOpen = onOpen,
                onEdit = {
                    feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    resizingId = null
                    editingId = it
                },
                onMove = { id, position ->
                    model.move(id, position) {
                        requestedPage = position.page
                        movingId = null
                    }
                }
            )
        }
        if (outlined != null && resizePosition != null && resizeBounds != null) {
            WidgetTile(
                outlined, state.today, outlined.entryOn(state.today)?.answer, model.media, scale,
                Modifier.widgetFrame(resizeBounds, resizeRadius, scale),
                widgetSize = resizePosition.size, viewport = resizeBounds
            )
            WidgetResizeOutline(
                resizeBounds, resizeRadius, scale, interactive = resized != null,
                opacity = outlineOpacity, modifier = Modifier.matchParentSize()
            )
        }
        if (dragged != null && visibleDrag != null) {
            val size = visibleDrag.source.size
            WidgetTile(
                dragged, state.today, dragged.entryOn(state.today)?.answer, model.media, scale,
                Modifier.offset {
                    val topLeft = (drag?.topLeft ?: settleOffset.value) * unitPx
                    IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt())
                }.size(scale.dp(size.widgetWidth), scale.dp(size.widgetHeight))
                    .graphicsLayer {
                        scaleX = 1f + 0.035f * lift
                        scaleY = scaleX
                        alpha = liftOpacity
                    }
                    .referenceGlass(
                        scale, scale.corners(size.widgetRadius), palette.widgetGlass,
                        elevation = (WidgetShadowRadius + (22 - WidgetShadowRadius) * lift).roundToInt()
                    ),
                widgetSize = size
            )
        }
        if (moving != null) {
            Box(
                scale.frame(80, 338, 1060, 78)
                    .referenceGlass(scale, scale.corners(39)).actionButton { movingId = null },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(scale.dp(24))
                ) {
                    Text(stringResource(R.string.choose_widget_slot), color = palette.glyph, fontSize = scale.sp(39))
                    GlyphIcon(Glyph.CROSS, Modifier.size(scale.dp(45)), palette.glyph)
                }
            }
        }
        if (pageCount > 1) {
            PageControls(
                pager, pageCount, scale, enabled = pagingEnabled,
                onSelect = { page -> scope.launch { pager.animateScrollToPage(page, animationSpec = tween(WidgetPageSlideMillis)) } }
            )
        }
        if (moving == null) {
            val addLabel = stringResource(R.string.new_habit)
            Row(
                scale.frame(410, 2260, 400, 120)
                    .referenceGlass(scale, CircleShape, elevation = 19)
                    .actionButton(onClickLabel = addLabel, onClick = onAdd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scale.dp(24), Alignment.CenterHorizontally)
            ) {
                GlyphIcon(Glyph.PLUS, Modifier.size(scale.dp(63)), palette.glyph)
                Text(
                    stringResource(R.string.add_habit), color = palette.glyph,
                    fontSize = scale.sp(48), maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val editing = state.records.firstOrNull { it.habit.id == editingId }
    if (editing != null) {
        val habit = editing.habit
        AlertDialog(
            onDismissRequest = { editingId = null },
            title = { Text(habit.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.widget_size))
                    WidgetSize.entries.chunked(3).forEach { sizes ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sizes.forEach { size ->
                                FilterChip(
                                    selected = habit.widget.size == size,
                                    onClick = {
                                        model.resize(habit.id, size) { position ->
                                            if (position.size != habit.widget.size) {
                                                feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                            requestedPage = position.page
                                            editingId = null
                                        }
                                    },
                                    enabled = !state.busy,
                                    label = {
                                        Text(stringResource(R.string.widget_dimensions, size.rows, size.columns))
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editingId = null
                    movingId = habit.id
                }) { Text(stringResource(R.string.move_widget)) }
            },
            dismissButton = {
                TextButton(onClick = { editingId = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun WidgetBoard(
    page: Int,
    records: List<HabitWithEntries>,
    moving: HabitWithEntries?,
    hiddenId: Long?,
    resizePosition: WidgetPosition?,
    resizeBounds: Rect?,
    dropTarget: WidgetPosition?,
    today: LocalDate,
    media: LocalMedia,
    scale: ReferenceScale,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onMove: (Long, WidgetPosition) -> Unit
) {
    val present = records.filter { it.habit.id != moving?.habit?.id && it.habit.id != hiddenId }
    val widgets = present.map { record ->
        record to key(record.habit.id) { animateWidgetFrame(record.habit.widget) }
    }
    val occupied = widgets.map { (_, frame) -> frame.settledPosition } + listOfNotNull(resizePosition)
    val cellShape = scale.corners(75)
    val gridOrigin = Offset(WidgetGridX.toFloat(), WidgetGridY.toFloat())
    Box(Modifier.fillMaxSize()) {
        for (row in 0 until WidgetLayout.ROWS) {
            for (column in 0 until WidgetLayout.COLUMNS) {
                val slot = WidgetPosition(page, row, column, WidgetSize.ONE_ONE)
                if (moving != null && !WidgetLayout.fits(slot, occupied)) continue
                val target = moving?.let { slot.copy(size = it.habit.widget.size) }
                val available = target != null && WidgetLayout.fits(target, occupied)
                val slotBounds = slot.widgetBounds()
                val cell = scale.frame(WidgetCellStep * column, WidgetCellStep * row, WidgetCellSize, WidgetCellSize)
                    .graphicsLayer {
                        // Keep the cell drawn while its exposed area shrinks or grows.
                        val uncovered = widgets.minOfOrNull { (_, frame) ->
                            slotBounds.uncoveredBy(frame.bounds.value)
                        } ?: 1f
                        val exposed = minOf(uncovered, resizeBounds?.let(slotBounds::uncoveredBy) ?: 1f)
                        alpha = exposed * exposed
                    }
                    .clip(cellShape)
                    .background(if (available) palette.accent.copy(alpha = 0.20f) else palette.cell)
                    .border(scale.dp(1), if (available) palette.accent else palette.cellOutline, cellShape)
                if (moving != null && target != null && available) {
                    val description = stringResource(R.string.widget_slot, page + 1, row + 1, column + 1)
                    Box(
                        cell.semantics { contentDescription = description }
                            .actionButton { onMove(moving.habit.id, target) },
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(Glyph.PLUS, Modifier.size(scale.dp(62)), palette.accent)
                    }
                } else {
                    Box(cell)
                }
            }
        }
        widgets.forEach { (record, frame) ->
            key(record.habit.id) {
                val habit = record.habit
                val answer = record.entryOn(today)?.answer
                val description = stringResource(R.string.widget_summary, habit.name, stringResource(answerLabel(answer)))
                val options = stringResource(R.string.widget_options)
                val bounds = frame.bounds.value
                WidgetTile(
                    record, today, answer, media, scale,
                    Modifier.widgetFrame(bounds, frame.radius.value, scale, gridOrigin)
                        .semantics {
                            contentDescription = description
                            if (moving == null) onLongClick(label = options) {
                                onEdit(habit.id)
                                true
                            }
                        }
                        .actionButton(enabled = moving == null) { onOpen(habit.id) },
                    viewport = bounds
                )
            }
        }
        if (dropTarget != null) {
            val available = WidgetLayout.fits(dropTarget, occupied)
            val color = if (available) palette.accent else Color(0xffed7777)
            val size = dropTarget.size
            val shape = scale.corners(size.widgetRadius)
            Box(
                scale.frame(
                    dropTarget.column * WidgetCellStep, dropTarget.row * WidgetCellStep,
                    size.widgetWidth, size.widgetHeight
                ).background(color.copy(alpha = 0.16f), shape).border(scale.dp(3), color, shape)
            )
        }
    }
}

private fun Rect.uncoveredBy(widget: Rect): Float {
    val overlap = intersect(widget)
    val covered = overlap.width.coerceAtLeast(0f) * overlap.height.coerceAtLeast(0f)
    return (1f - covered / (width * height)).coerceIn(0f, 1f)
}

@Composable
private fun PageControls(pager: PagerState, pages: Int, scale: ReferenceScale, enabled: Boolean, onSelect: (Int) -> Unit) {
    Row(
        scale.frame(170, 2085, 880, 139), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (pages <= 8) {
            repeat(pages) { index ->
                val label = stringResource(R.string.widget_page, index + 1)
                Box(
                    Modifier.size(scale.dp(42), scale.dp(110))
                        .semantics { contentDescription = label }
                        .actionButton(enabled = enabled) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(scale.dp(25))
                            .graphicsLayer {
                                alpha = 1f - 0.70f * abs(pager.getOffsetDistanceInPages(index)).coerceAtMost(1f)
                            }
                            .background(palette.headline, CircleShape)
                    )
                }
            }
        } else {
            val page = pager.currentPage
            SilverIconButton(
                Glyph.PREVIOUS,
                stringResource(R.string.widget_page, page),
                { onSelect(page - 1) },
                enabled = enabled && page > 0
            )
            Box(Modifier.size(scale.dp(180), scale.dp(120)), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.checked_progress, page + 1, pages), color = palette.headline)
            }
            SilverIconButton(
                Glyph.NEXT,
                stringResource(R.string.widget_page, page + 2),
                { onSelect(page + 1) },
                enabled = enabled && page + 1 < pages
            )
        }
    }
}

@Composable
private fun WidgetTile(
    record: HabitWithEntries,
    today: LocalDate,
    answer: Boolean?,
    media: LocalMedia,
    scale: ReferenceScale,
    modifier: Modifier,
    widgetSize: WidgetSize = record.habit.widget.size,
    viewport: Rect? = null
) {
    val habit = record.habit
    val progress = remember(record) { record.progress() }
    val accent = Color(habit.color)
    val goal = goalProgressLabel(progress, compact = true)
    val longGoal = goalProgressLabel(progress)
    val captionTop = if (progress.goalDays == null) 208 else 388
    Crossfade(widgetSize, modifier, animationSpec = tween(WidgetResizeMillis), label = "Widget content") { size ->
        val content = if (size == widgetSize) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }
        // Measure each template at its own size so text and images do not reflow during the resize.
        Box(
            content.fillMaxSize().wrapContentSize(Alignment.Center, unbounded = true)
                .size(scale.dp(size.widgetWidth), scale.dp(size.widgetHeight))
                .graphicsLayer {
                    val fit = viewport?.let {
                        minOf(1f, it.width / size.widgetWidth, it.height / size.widgetHeight)
                    } ?: 1f
                    scaleX = fit
                    scaleY = fit
                }
        ) {
            when (size) {
                WidgetSize.ONE_ONE -> {
                    HabitIconImage(habit.icon, scale.frame(60, 20, 100, 100), palette.glyph)
                    WidgetMark(answer, scale.frame(79, 123, 62, 62))
                }
                WidgetSize.TWO_ONE -> {
                    HabitIconImage(habit.icon, scale.frame(60, 58, 100, 100), accent)
                    val fontSize = if ((progress.goalDays ?: progress.days) >= 100) 39 else 51
                    TileText(goal, fontSize, scale, scale.frame(12, 208, 196, 74))
                    WidgetMark(answer, scale.frame(66, 350, 88, 88))
                }
                WidgetSize.ONE_TWO -> {
                    TileText(habit.name, 52, scale, scale.frame(22, 23, 315, 80))
                    TileText(goal, 50, scale, scale.frame(22, 104, 315, 80))
                    WidgetMark(answer, scale.frame(344, 64, 90, 90))
                }
                WidgetSize.TWO_TWO -> {
                    TileText(habit.name, 50, scale, scale.frame(30, 26, 440, 77))
                    progress.goalFraction?.let { fraction ->
                        ProgressRing(fraction, accent, scale.frame(130, 130, 240, 240), strokeFraction = 0.20f)
                    }
                    TileText(longGoal, 52, scale, scale.frame(24, captionTop, 452, 90))
                }
                WidgetSize.TWO_FOUR -> {
                    TileText(habit.name, 50, scale, scale.frame(25, 26, 440, 77))
                    progress.goalFraction?.let { fraction ->
                        ProgressRing(fraction, accent, scale.frame(125, 130, 240, 240), strokeFraction = 0.20f)
                    }
                    TileText(longGoal, 52, scale, scale.frame(22, captionTop, 446, 90))
                    HabitCover(habit, media, scale.frame(485, 25, 550, 450), small = true, shape = scale.corners(75)) {
                        if (habit.photo != null) {
                            Box(
                                scale.frame(0, 294, 550, 156).background(HabitCoverShade)
                            )
                        }
                        ReferenceWeekStrip(
                            record, today, scale, scale.frame(55, 337, 440, 59), compact = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileText(value: String, fontSize: Int, scale: ReferenceScale, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            value, color = palette.titleInk, fontSize = scale.sp(fontSize), lineHeight = scale.sp(fontSize + 8),
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WidgetMark(answer: Boolean?, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (answer == null) {
            Box(Modifier.fillMaxSize(0.53f).border(1.5.dp, palette.subduedInk(Color(0xff77767d)), CircleShape))
        } else {
            GlyphIcon(if (answer) Glyph.CHECK else Glyph.CROSS, Modifier.fillMaxSize(), palette.glyph)
        }
    }
}
