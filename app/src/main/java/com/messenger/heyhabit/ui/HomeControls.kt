package com.messenger.heyhabit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import com.messenger.heyhabit.HabitUiState
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.HomeMode
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.MilestoneNotice
import kotlin.math.abs

@Composable
internal fun HomeScreen(
    state: HabitUiState,
    model: HabitViewModel,
    scale: ReferenceScale,
    widgetPage: Int,
    onWidgetPageChanged: (Int) -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onShowStatus: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.mode,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { fadeIn(tween(190, delayMillis = 35)) togetherWith fadeOut(tween(140)) },
            label = "Habit view"
        ) { mode ->
            when (mode) {
                HomeMode.WIDGETS -> WidgetsScreen(
                    state, model, scale, widgetPage, onWidgetPageChanged, onAdd, onOpen
                )
                HomeMode.CARDS -> CardsScreen(state, model, scale)
            }
        }
        val heading = if (state.mode == HomeMode.CARDS) R.string.today_habits else R.string.your_habits
        AnimatedContent(
            targetState = heading,
            modifier = scale.frame(400, 180, 570, 150),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                (fadeIn(tween(200, delayMillis = 45)) + slideInVertically(tween(220, delayMillis = 45)) { it / 6 }) togetherWith
                    (fadeOut(tween(135)) + slideOutVertically(tween(160)) { -it / 6 })
            },
            label = "Habit view heading"
        ) { title ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(title),
                    modifier = if (title == heading) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() },
                    color = palette.muted, fontSize = scale.sp(44), lineHeight = scale.sp(51),
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
        ModeSwitch(state.mode, model::selectMode, scale)
        val status = stringResource(R.string.notifications)
        Box(
            scale.frame(990, 180, 150, 150)
                .referenceGlass(scale, scale.corners(50), palette.toolbarGlass, stroke = 1, elevation = 20)
                .semantics { contentDescription = status }
                .actionButton(onClick = onShowStatus),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painterResource(R.drawable.reference_bell), null, Modifier.size(scale.dp(100)),
                colorFilter = palette.accentArtworkTint
            )
        }
    }
}

@Composable
internal fun DailyStatusPanel(
    remaining: Int,
    milestones: List<MilestoneNotice>,
    scale: ReferenceScale,
    modifier: Modifier,
    onCards: () -> Unit
) {
    Column(
        modifier.width(scale.dp(if (milestones.isEmpty()) 538 else 820))
            .heightIn(min = scale.dp(if (remaining > 0) 278 else 155))
            .referenceGlass(scale, scale.corners(60), elevation = 18)
            .padding(horizontal = scale.dp(30), vertical = scale.dp(21)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (remaining == 0) stringResource(R.string.all_checked)
            else pluralStringResource(R.plurals.deferred_count, remaining, remaining),
            color = palette.glyph, fontSize = scale.sp(38), lineHeight = scale.sp(46),
            textAlign = TextAlign.Center
        )
        if (remaining > 0) {
            SilverButton(stringResource(R.string.cards), onCards, Modifier.padding(top = scale.dp(12)))
        }
        if (milestones.isNotEmpty()) {
            Text(
                stringResource(R.string.milestones_header),
                Modifier.fillMaxWidth().padding(top = scale.dp(28), bottom = scale.dp(12)),
                color = palette.ink, fontSize = scale.sp(39), textAlign = TextAlign.Center
            )
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = scale.dp(810)),
                verticalArrangement = Arrangement.spacedBy(scale.dp(12))
            ) {
                items(milestones, key = { "${it.milestone.habitId}-${it.milestone.days}" }) { notice ->
                    Row(
                        Modifier.fillMaxWidth().referenceGlass(scale, scale.corners(36), palette.controlGlass)
                            .padding(horizontal = scale.dp(22), vertical = scale.dp(21)),
                        horizontalArrangement = Arrangement.spacedBy(scale.dp(18)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            notice.habitName, Modifier.weight(1f), color = palette.ink, fontSize = scale.sp(36),
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        val days = notice.milestone.days
                        Text(
                            pluralStringResource(R.plurals.habit_day_count, days, days),
                            color = palette.glyph, fontSize = scale.sp(34), maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSwitch(mode: HomeMode, onSelect: (HomeMode) -> Unit, scale: ReferenceScale) {
    val selection by animateFloatAsState(
        if (mode == HomeMode.CARDS) 1f else 0f,
        tween(220), label = "Habit view selection"
    )
    Box(
        scale.frame(80, 180, 300, 150)
            .referenceGlass(scale, scale.corners(50), palette.toolbarGlass, stroke = 1, elevation = 20)
            .selectableGroup()
    ) {
        Box(
            Modifier.offset {
                IntOffset((scale.dp(10) + scale.dp(150) * selection).roundToPx(), scale.dp(10).roundToPx())
            }.size(scale.dp(130))
                .referenceGlass(scale, scale.corners(40), palette.toolbarSelectionGlass, stroke = 1)
        )
        Row(Modifier.matchParentSize()) {
            for (value in HomeMode.entries) {
                val active = mode == value
                val cards = value == HomeMode.CARDS
                val label = stringResource(if (cards) R.string.cards else R.string.widgets)
                val vector = if (cards) R.drawable.mode_cards_active else R.drawable.mode_widgets_active
                Box(
                    Modifier.weight(1f).fillMaxSize().semantics { contentDescription = label }
                        .actionChoice(active, role = Role.Tab) { onSelect(value) },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painterResource(vector), null, Modifier.size(scale.dp(100)).graphicsLayer {
                            val emphasis = if (cards) selection else 1f - selection
                            val iconScale = 0.8f + 0.2f * emphasis
                            scaleX = iconScale
                            scaleY = iconScale
                            alpha = 0.56f + 0.44f * emphasis
                        },
                        colorFilter = palette.artworkTint
                    )
                }
            }
        }
    }
}

private const val NavigationCenter = 500f
private const val IndicatorHalfWidth = 150f
private const val NavigationPressGrowth = 0.035f
private const val NavigationPressShift = 14f / 350f
// The fan spans 1102 px of its 1312 px canvas, centered 14 px below the midpoint.
private const val HomeLogoScale = 1312f / 1102f
private const val HomeLogoCenterOffset = 14f / 1102f

private val Tab.indicatorCenter: Float
    get() = when (this) {
        Tab.MENU -> 164f
        Tab.HOME -> NavigationCenter
        Tab.PROFILE -> 833f
    }

private fun Tab.emphasisAt(center: Float): Float {
    val progress = if (center <= NavigationCenter) {
        (center - Tab.MENU.indicatorCenter) / (NavigationCenter - Tab.MENU.indicatorCenter)
    } else {
        1f + (center - NavigationCenter) / (Tab.PROFILE.indicatorCenter - NavigationCenter)
    }
    val proximity = (1f - abs(progress - ordinal.toFloat())).coerceIn(0f, 1f)
    return proximity * proximity * (3f - 2f * proximity)
}

@Composable
internal fun BottomBar(active: Tab, onSelect: (Tab) -> Unit, scale: ReferenceScale, modifier: Modifier) {
    val indicator = remember { Animatable(active.indicatorCenter) }
    val selectTab by rememberUpdatedState(onSelect)
    var fingerPosition by remember { mutableStateOf<Float?>(null) }
    var releasedPosition by remember { mutableStateOf<Float?>(null) }
    val held by remember { derivedStateOf { fingerPosition != null } }
    val holdAmount by animateFloatAsState(
        if (held) 1f else 0f, tween(160), label = "Navigation press"
    )

    LaunchedEffect(active, held) {
        if (!held) {
            releasedPosition?.let {
                indicator.snapTo(it)
                releasedPosition = null
            }
            indicator.animateTo(active.indicatorCenter, tween(250))
        }
    }

    fun pointerAlignedPosition(): Float {
        val start = releasedPosition ?: indicator.value
        val finger = fingerPosition ?: return start
        return start + (finger - start) * holdAmount
    }

    fun centerOnBar(position: Float = pointerAlignedPosition()): Float {
        // Undo the parent's scale and translation so the indicator stays under the fingertip.
        val stretch = 1f + (NavigationPressGrowth + NavigationPressShift) * holdAmount
        val center = NavigationCenter + (position - NavigationCenter) / stretch
        return center.coerceIn(Tab.MENU.indicatorCenter, Tab.PROFILE.indicatorCenter)
    }

    // Keep pointer coordinates on a stationary parent while the visible bar scales and shifts.
    Box(modifier.pointerInput(scale.unit) {
        val unit = scale.unit.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            down.consume()
            fingerPosition = down.position.x / unit
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break

                    change.consume()
                    val position = change.position.x / unit
                    fingerPosition = position
                    if (!change.pressed) {
                        val centerAtRelease = centerOnBar(position)
                        selectTab(Tab.entries.minBy { abs(it.indicatorCenter - centerAtRelease) })
                        break
                    }
                }
            } finally {
                releasedPosition = pointerAlignedPosition()
                fingerPosition = null
            }
        }
    }) {
        Box(
            Modifier.matchParentSize().graphicsLayer {
                val growth = 1f + NavigationPressGrowth * holdAmount
                val deflection = centerOnBar() - NavigationCenter
                scaleX = growth
                scaleY = growth
                translationX = scale.unit.toPx() * NavigationPressShift * deflection * holdAmount
            }.referenceGlass(scale, scale.corners(100)).selectableGroup()
        ) {
            Box(
                Modifier.offset {
                    IntOffset(
                        (scale.unit * (centerOnBar() - IndicatorHalfWidth)).roundToPx(),
                        scale.dp(10).roundToPx()
                    )
                }.size(scale.dp(300), scale.dp(180))
                    .referenceGlass(scale, scale.corners(90), palette.selectionGlass, inset = 15)
            )
            Row(Modifier.matchParentSize()) {
                for (tab in Tab.entries) {
                    val (label, artwork) = when (tab) {
                        Tab.MENU -> R.string.menu to R.drawable.reference_menu
                        Tab.HOME -> R.string.home to R.drawable.heyhabit_logo
                        Tab.PROFILE -> R.string.profile to R.drawable.reference_profile
                    }
                    val title = stringResource(label)
                    val minIconSize = if (tab == Tab.HOME) 92 else 100
                    val maxIconSize = if (tab == Tab.HOME) 165 else 100
                    val iconSize = scale.dp(maxIconSize)
                    Box(
                        Modifier.weight(1f).fillMaxSize()
                            .semantics { contentDescription = title }
                            .selectable(tab == active, role = Role.Tab) { selectTab(tab) }
                    ) {
                        Image(
                            painterResource(artwork), null,
                            Modifier.align(Alignment.TopCenter).offset(y = scale.dp(79) - iconSize / 2)
                                .size(iconSize)
                                .graphicsLayer {
                                    val emphasis = tab.emphasisAt(centerOnBar())
                                    val side = minIconSize + (maxIconSize - minIconSize) * emphasis
                                    val offset = if (tab == Tab.HOME) side * HomeLogoCenterOffset else 0f
                                    translationY = scale.unit.toPx() * (21f * emphasis - offset)
                                    scaleX = side / maxIconSize * (if (tab == Tab.HOME) HomeLogoScale else 1f)
                                    scaleY = scaleX
                                },
                            colorFilter = if (tab == Tab.HOME) null else palette.artworkTint
                        )
                        Text(
                            title,
                            Modifier.align(Alignment.TopCenter).offset(y = scale.dp(132))
                                .graphicsLayer {
                                    val emphasis = tab.emphasisAt(centerOnBar())
                                    val side = minIconSize + (maxIconSize - minIconSize) * emphasis
                                    val iconBottom = 79f + 21f * emphasis + side / 2f
                                    translationY = scale.unit.toPx() * (iconBottom + 3f - 132f).coerceAtLeast(0f)
                                    val visibility = 1f - emphasis
                                    alpha = visibility * visibility
                                    scaleX = 0.94f + 0.06f * alpha
                                    scaleY = scaleX
                                }
                                .clearAndSetSemantics { hideFromAccessibility() },
                            color = palette.subduedInk(Color(0xff6e6e6f)),
                            fontSize = scale.sp(32), lineHeight = scale.sp(44),
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
