package com.messenger.heyhabit

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.messenger.heyhabit.data.Appearance
import com.messenger.heyhabit.data.AvatarCrop
import com.messenger.heyhabit.data.DailyEntry
import com.messenger.heyhabit.data.HabitDatabase
import com.messenger.heyhabit.data.HabitDraft
import com.messenger.heyhabit.data.HabitStore
import com.messenger.heyhabit.data.HabitWithEntries
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.MilestoneNotice
import com.messenger.heyhabit.data.PreferenceStore
import com.messenger.heyhabit.data.Preferences
import com.messenger.heyhabit.data.WidgetPosition
import com.messenger.heyhabit.data.WidgetSize
import com.messenger.heyhabit.data.pendingOn
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeMode { WIDGETS, CARDS }

data class DailySession(
    val day: LocalDate = LocalDate.now(),
    val mode: HomeMode? = null,
    val deferred: Set<Long> = emptySet(),
    val drafts: Map<Long, String> = emptyMap(),
    val lastEntry: DailyEntry? = null,
    val returnTo: Long? = null
)

data class HabitUiState(
    val records: List<HabitWithEntries>,
    val preferences: Preferences,
    val session: DailySession,
    val busy: Boolean,
    val milestones: List<MilestoneNotice> = emptyList()
) {
    val today: LocalDate get() = session.day
    val due = records.filter { it.habit.createdOn <= today.toEpochDay() }
    val pending = due.pendingOn(today)
    val deck = pending
        .filter { it.habit.id !in session.deferred }
        .sortedByDescending { it.habit.id == session.returnTo }
    val mode = session.mode ?: if (pending.isEmpty()) HomeMode.WIDGETS else HomeMode.CARDS
}

data class Notice(@param:StringRes val message: Int)

class HabitViewModel(application: Application) : AndroidViewModel(application) {
    private val store = HabitStore(HabitDatabase.get(application))
    private val preferences = PreferenceStore(application)
    private val session = MutableStateFlow(DailySession())
    private val busy = MutableStateFlow(false)
    private val notices = MutableSharedFlow<Notice>(extraBufferCapacity = 1)
    private val milestonesReached = Channel<MilestoneNotice>(Channel.BUFFERED)

    val media = LocalMedia(application)
    val messages = notices.asSharedFlow()
    val reachedMilestones = milestonesReached.receiveAsFlow()
    val state = combine(store.habits, preferences.settings, session, busy, store.milestones, ::HabitUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun refreshDate() {
        val today = LocalDate.now()
        session.update { if (it.day == today) it else DailySession(day = today) }
    }

    fun selectMode(mode: HomeMode) = session.update { it.copy(mode = mode) }

    fun defer(id: Long, day: LocalDate) {
        refreshDate()
        session.update {
            if (it.day == day) it.copy(deferred = it.deferred + id) else it
        }
    }

    fun revisitDeferred() = session.update { it.copy(deferred = emptySet(), mode = HomeMode.CARDS) }

    fun setNote(id: Long, day: LocalDate, note: String) {
        session.update {
            if (it.day == day) it.copy(drafts = it.drafts + (id to note)) else it
        }
    }

    fun record(id: Long, day: LocalDate, answer: Boolean, onResult: (Boolean) -> Unit) =
        change(onBusy = { onResult(false) }) {
            var saved = false
            try {
                refreshDate()
                val current = session.value
                if (current.day != day) return@change
                val entry = DailyEntry(id, day.toEpochDay(), answer, current.drafts[id].orEmpty().trim())
                // Keep the open deck selected before Room publishes the last mark.
                session.update {
                    if (it.day == day && it.mode == null) it.copy(mode = HomeMode.CARDS) else it
                }
                val result = store.record(entry) ?: return@change
                saved = true
                session.update {
                    if (it.day != day) it else it.copy(
                        lastEntry = entry,
                        drafts = it.drafts - id,
                        returnTo = null
                    )
                }
                announceMilestone(result.milestone)
            } finally {
                onResult(saved)
            }
        }

    fun undo() = change {
        refreshDate()
        val entry = session.value.lastEntry ?: return@change
        val removed = store.undo(entry)
        session.update {
            if (it.lastEntry != entry) it
            else if (!removed) it.copy(lastEntry = null)
            else it.copy(
                mode = HomeMode.CARDS,
                lastEntry = null,
                returnTo = entry.habitId,
                deferred = it.deferred - entry.habitId,
                drafts = it.drafts + (entry.habitId to entry.note)
            )
        }
    }

    fun saveHabit(
        id: Long?,
        draft: HabitDraft,
        photo: Uri?,
        removePhoto: Boolean,
        onSaved: () -> Unit
    ) = change {
        refreshDate()
        withPhoto(photo) { savedPhoto ->
            store.save(
                id = id,
                draft = draft,
                day = session.value.day.toEpochDay(),
                photo = savedPhoto,
                removePhoto = removePhoto
            )
        }
        onSaved()
    }

    fun editEntry(id: Long, day: LocalDate, answer: Boolean?, note: String, onSaved: () -> Unit = {}) = change {
        refreshDate()
        if (day > session.value.day) return@change
        val milestone = store.editEntry(id, day.toEpochDay(), answer, note)
        session.update {
            val last = it.lastEntry
            if (last?.habitId == id && last.day == day.toEpochDay()) it.copy(lastEntry = null) else it
        }
        announceMilestone(milestone)
        onSaved()
    }

    private fun announceMilestone(notice: MilestoneNotice?) {
        if (notice == null) return
        notices.tryEmit(Notice(R.string.milestone_reached))
        milestonesReached.trySend(notice)
    }

    fun deleteHabit(id: Long, onDeleted: () -> Unit) = change {
        media.remove(store.delete(id))
        session.update {
            it.copy(
                deferred = it.deferred - id,
                drafts = it.drafts - id,
                lastEntry = it.lastEntry?.takeUnless { entry -> entry.habitId == id },
                returnTo = it.returnTo?.takeUnless { previousId -> previousId == id }
            )
        }
        onDeleted()
    }

    fun resize(id: Long, size: WidgetSize, onResized: (WidgetPosition) -> Unit) = change {
        store.resize(id, size)?.let(onResized)
    }

    fun move(id: Long, position: WidgetPosition, onMoved: () -> Unit) = change {
        if (store.move(id, position)) onMoved()
        else notices.tryEmit(Notice(R.string.widget_space_unavailable))
    }

    fun placeWidget(id: Long, from: WidgetPosition, position: WidgetPosition, onResult: (Boolean) -> Unit) =
        change(onBusy = { onResult(false) }) {
            var placed = false
            try {
                placed = store.placeWidget(id, from, position)
                if (!placed) notices.tryEmit(Notice(R.string.widget_space_unavailable))
            } finally {
                onResult(placed)
            }
        }

    fun setAppearance(value: Appearance) = change { preferences.setAppearance(value) }

    fun setDailyReminder(minute: Int?, onSaved: () -> Unit) = change {
        DailyReminderAlarm.setTime(getApplication(), minute)
        onSaved()
    }

    fun saveProfile(name: String, photo: Uri?, removePhoto: Boolean, crop: AvatarCrop, onSaved: () -> Unit) = change {
        withPhoto(photo) { savedPhoto -> preferences.saveProfile(name, savedPhoto, removePhoto, crop) }
        onSaved()
    }

    private suspend fun withPhoto(pickedPhoto: Uri?, save: suspend (String?) -> String?) {
        val newPhoto = pickedPhoto?.let { media.save(it) }
        val replaced = try {
            save(newPhoto)
        } catch (failure: Exception) {
            media.remove(newPhoto)
            throw failure
        }
        media.remove(replaced)
    }

    private fun change(onBusy: () -> Unit = {}, action: suspend () -> Unit) {
        if (!busy.compareAndSet(expect = false, update = true)) {
            onBusy()
            return
        }
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e("HeyHabit", "Could not apply the requested change", failure)
                notices.tryEmit(Notice(R.string.save_failed))
            } finally {
                busy.value = false
            }
        }
    }
}
