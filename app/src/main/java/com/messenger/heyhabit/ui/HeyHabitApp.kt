package com.messenger.heyhabit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.messenger.heyhabit.HabitUiState
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.HomeMode
import com.messenger.heyhabit.R
import com.messenger.heyhabit.ReminderAccess
import com.messenger.heyhabit.data.Appearance
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal enum class Tab { MENU, HOME, PROFILE }
private enum class Destination { TAB, DAILY_STATUS, CREATE_HABIT, HABIT, EDIT_HABIT, EDIT_PROFILE, SETTINGS, SUPPORT, RESOURCES }
private data class Screen(val destination: Destination, val tab: Tab)

@Composable
internal fun HeyHabitApp(
    model: HabitViewModel,
    reminderAccess: ReminderAccess,
    onEnableNotifications: () -> Unit,
    onAllowExactTime: () -> Unit,
    onLightBackground: (Boolean) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    HeyHabitTheme(state?.preferences?.appearance ?: Appearance.DARK, onLightBackground) {
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .background(palette.backdrop)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            val current = state
            if (current == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = palette.accent)
            } else {
                val density = LocalDensity.current
                val topInset = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
                val bottomInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
                val scale = ReferenceScale(
                    minOf(
                        minOf(maxWidth, 540.dp) / ReferenceWidth,
                        maxHeight / ReferenceHeight,
                        (maxHeight - topInset - bottomInset) / 2460,
                        (maxHeight - bottomInset) / 2640
                    ).coerceAtLeast(0.01.dp)
                )
                val firstTop = (topInset - scale.dp(180)).coerceAtLeast(0.dp)
                val lastTop = (maxHeight - bottomInset - scale.dp(2640)).coerceAtLeast(firstTop)
                val top = ((maxHeight - scale.dp(ReferenceHeight)) / 2).coerceIn(firstTop, lastTop)
                AppContent(current, model, scale, top) {
                    DailyReminderSection(
                        current.preferences.reminderMinute, reminderAccess, current.busy, model::setDailyReminder,
                        onEnableNotifications, onAllowExactTime
                    )
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    state: HabitUiState, model: HabitViewModel, scale: ReferenceScale, referenceTop: Dp,
    reminder: @Composable () -> Unit
) {
    val resources = LocalResources.current
    val openFailedMessage = stringResource(R.string.open_failed)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val onOpenFailed: () -> Unit = { scope.launch { snackbar.showSnackbar(openFailedMessage) } }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var destination by rememberSaveable { mutableStateOf(Destination.TAB) }
    var habitId by rememberSaveable { mutableLongStateOf(0L) }
    var widgetPage by rememberSaveable { mutableIntStateOf(0) }
    val record = state.records.firstOrNull { it.habit.id == habitId }
    val formOpen = destination == Destination.CREATE_HABIT || destination == Destination.EDIT_HABIT
    val statusOpen = destination == Destination.DAILY_STATUS
    val modalOpen = formOpen || statusOpen
    val base = when (destination) {
        Destination.CREATE_HABIT, Destination.DAILY_STATUS -> Destination.TAB
        Destination.EDIT_HABIT -> Destination.HABIT
        else -> destination
    }
    val blurRadius by animateDpAsState(
        if (modalOpen) scale.dp(44) else 0.dp, tween(220), label = "Modal backdrop"
    )
    val back = {
        destination = if (destination == Destination.EDIT_HABIT) Destination.HABIT else Destination.TAB
    }

    BackHandler(destination != Destination.TAB || tab != Tab.HOME) {
        if (destination != Destination.TAB) back() else tab = Tab.HOME
    }
    LaunchedEffect(model, resources) {
        model.messages.collectLatest { notice ->
            snackbar.showSnackbar(resources.getString(notice.message))
        }
    }
    LaunchedEffect(destination, record) {
        if (record == null && (base == Destination.HABIT)) destination = Destination.TAB
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = base == Destination.HABIT,
            modifier = Modifier.matchParentSize(),
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(165))
        ) {
            Box(Modifier.fillMaxSize().background(palette.detailBackdrop))
        }
        Box(
            Modifier.matchParentSize().blur(blurRadius)
                .then(if (modalOpen) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier)
        ) {
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = referenceTop)
                    .size(scale.dp(ReferenceWidth), scale.dp(ReferenceHeight))
            ) {
                AnimatedContent(
                    targetState = Screen(base, tab),
                    modifier = Modifier.matchParentSize(),
                    transitionSpec = { fadeIn(tween(190, delayMillis = 35)) togetherWith fadeOut(tween(165)) },
                    label = "Screen"
                ) { screen ->
                    if (screen.destination == Destination.TAB && screen.tab == Tab.HOME) {
                        HomeScreen(
                            state, model, scale, widgetPage, { widgetPage = it },
                            onAdd = { destination = Destination.CREATE_HABIT },
                            onOpen = {
                                habitId = it
                                destination = Destination.HABIT
                            },
                            onShowStatus = { destination = Destination.DAILY_STATUS }
                        )
                    } else if (screen.destination == Destination.HABIT) {
                        record?.let {
                            HabitDetails(
                                it, state.today, state.busy, model, scale, back,
                                onEdit = { destination = Destination.EDIT_HABIT },
                                onOpenFailed = onOpenFailed
                            )
                        }
                    } else {
                        val height = if (screen.destination == Destination.TAB) 2220 else 2440
                        Box(
                            Modifier.wrapContentSize(Alignment.TopStart)
                                .then(scale.frame(80, 180, 1060, height))
                                .imePadding()
                        ) {
                            when (screen.destination) {
                                Destination.TAB -> when (screen.tab) {
                                    Tab.HOME -> Unit
                                    Tab.MENU -> MenuScreen(
                                        onSettings = { destination = Destination.SETTINGS },
                                        onSupport = { destination = Destination.SUPPORT },
                                        onResources = { destination = Destination.RESOURCES },
                                        onOpenFailed = onOpenFailed
                                    )
                                    Tab.PROFILE -> ProfileScreen(
                                        state.preferences, model.media,
                                        onEdit = { destination = Destination.EDIT_PROFILE },
                                        onSettings = { destination = Destination.SETTINGS },
                                        reminder = reminder
                                    )
                                }
                                Destination.EDIT_PROFILE -> ProfileEditor(state.preferences, state.busy, model, scale, back)
                                Destination.SETTINGS -> SettingsScreen(
                                    state.preferences.appearance, state.busy, model::setAppearance, back
                                )
                                Destination.SUPPORT -> HelpScreen(false, back, onOpenFailed)
                                Destination.RESOURCES -> HelpScreen(true, back, onOpenFailed)
                                Destination.HABIT, Destination.DAILY_STATUS,
                                Destination.CREATE_HABIT, Destination.EDIT_HABIT -> Unit
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = base == Destination.TAB,
                    modifier = scale.frame(110, 2440, 1000, 200),
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140))
                ) {
                    BottomBar(tab, { tab = it }, scale, Modifier.fillMaxSize())
                }
            }
        }
        ModalOverlay(formOpen, onBackdropClick = {}) {
            HabitEditor(
                record?.habit?.takeIf { base == Destination.HABIT }, model, state.busy, scale, referenceTop, back
            )
        }
        ModalOverlay(statusOpen, onBackdropClick = back) {
            DailyStatusPanel(state.pending.size, state.milestones, scale, Modifier.align(Alignment.Center)) {
                model.selectMode(HomeMode.CARDS)
                back()
            }
        }
        SnackbarHost(
            snackbar,
            Modifier.align(Alignment.TopCenter)
                .offset(y = referenceTop + scale.dp(if (base == Destination.TAB) 2080 else 2390))
                .width(scale.dp(1000))
        )
    }
}

@Composable
internal fun BoxScope.ModalOverlay(
    visible: Boolean,
    onBackdropClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.matchParentSize(),
        enter = fadeIn(tween(210)) + scaleIn(tween(240), initialScale = 0.96f),
        exit = fadeOut(tween(160)) + scaleOut(tween(180), targetScale = 0.98f)
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.16f))
                    .clickable(interactionSource = null, indication = null, onClick = onBackdropClick)
                    .clearAndSetSemantics {}
            )
            content()
        }
    }
}
