package com.messenger.heyhabit

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.messenger.heyhabit.data.DailyEntry
import com.messenger.heyhabit.data.HabitDatabase
import com.messenger.heyhabit.data.HabitDraft
import com.messenger.heyhabit.data.HabitIcon
import com.messenger.heyhabit.data.HabitMilestonesMigration
import com.messenger.heyhabit.data.HabitStore
import com.messenger.heyhabit.data.Preferences
import com.messenger.heyhabit.data.WidgetPosition
import com.messenger.heyhabit.data.WidgetSize
import com.messenger.heyhabit.data.habitColors
import com.messenger.heyhabit.data.pendingOn
import com.messenger.heyhabit.data.progress
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitPersistenceTest {
    @Test
    fun entriesAndWidgetPositionsSurviveReopenAndPendingQueueResetsForNewDay() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "habit-test-${UUID.randomUUID()}.db"
        val today = LocalDate.of(2026, 11, 26)
        val day = today.toEpochDay()
        val draft = HabitDraft("Reading", HabitIcon.BOOK, habitColors.first(), true)
        var db = Room.databaseBuilder(context, HabitDatabase::class.java, databaseName).build()
        try {
            var store = HabitStore(db)
            store.save(null, draft, day, null, false)
            store.save(null, draft.copy(name = "Smoke", targetAnswer = false), day, null, false)
            val created = store.habits.first()
            val (reading, smoking) = created.map { it.habit }
            assertEquals(2, created.pendingOn(today).size)
            assertFalse(smoking.targetAnswer)
            val readingEntry = DailyEntry(reading.id, day, true, "Ten pages")
            val smokingEntry = DailyEntry(smoking.id, day, false)
            assertEquals(true, store.record(readingEntry)?.hasPending)
            assertNull(store.record(readingEntry.copy(answer = false)))
            val resized = checkNotNull(store.resize(reading.id, WidgetSize.TWO_FOUR))
            assertEquals(WidgetSize.TWO_FOUR, resized.size)
            val moved = WidgetPosition(1, 0, 0, WidgetSize.TWO_FOUR)
            assertTrue(store.move(reading.id, moved))

            db.close()
            db = Room.databaseBuilder(context, HabitDatabase::class.java, databaseName).build()
            store = HabitStore(db)
            val reopened = store.habits.first()
            assertEquals(readingEntry, reopened.first().entries.single())
            assertEquals(moved, reopened.first().habit.widget)
            assertEquals(listOf(smoking.id), reopened.pendingOn(today).map { it.habit.id })

            assertEquals(false, store.record(smokingEntry)?.hasPending)
            val completed = store.habits.first()
            assertTrue(completed.pendingOn(today).isEmpty())
            assertEquals(
                HomeMode.WIDGETS,
                HabitUiState(completed, Preferences(), DailySession(today), busy = false).mode
            )
            val tomorrow = HabitUiState(completed, Preferences(), DailySession(today.plusDays(1)), busy = false)
            assertEquals(HomeMode.CARDS, tomorrow.mode)
            assertEquals(2, tomorrow.deck.size)
            assertEquals(1, completed.last().progress().days)
            assertFalse(store.undo(smokingEntry.copy(answer = true)))
            assertTrue(store.undo(smokingEntry))
            assertEquals(listOf(smoking.id), store.habits.first().pendingOn(today).map { it.habit.id })
        } finally {
            db.close()
            context.deleteDatabase(databaseName)
        }
        Unit
    }

    @Test
    fun legacyDaysCountTowardTheNewGoalsAndEachMilestoneIsSavedOnce() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "habit-v1-test-${UUID.randomUUID()}.db"
        val day = LocalDate.of(2026, 1, 1).toEpochDay()
        context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null).use { legacy ->
            legacy.execSQL(
                """CREATE TABLE habits (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL,
                    question TEXT NOT NULL, icon TEXT NOT NULL, color INTEGER NOT NULL, photo TEXT,
                    targetAnswer INTEGER NOT NULL, targetDays INTEGER NOT NULL, createdOn INTEGER NOT NULL,
                    widget_page INTEGER NOT NULL, widget_row INTEGER NOT NULL, widget_column INTEGER NOT NULL,
                    widget_size TEXT NOT NULL
                )"""
            )
            legacy.execSQL(
                """CREATE TABLE daily_entries (
                    habitId INTEGER NOT NULL, day INTEGER NOT NULL, answer INTEGER NOT NULL, note TEXT NOT NULL,
                    PRIMARY KEY (habitId, day),
                    FOREIGN KEY (habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )"""
            )
            legacy.execSQL(
                """INSERT INTO habits VALUES (9, 'Smoke', 'Smoke today?', 'NO_SMOKING', 0, NULL,
                    0, 100, ?, 0, 0, 0, 'ONE_TWO')""",
                arrayOf(day)
            )
            repeat(6) { index ->
                legacy.execSQL("INSERT INTO daily_entries VALUES (9, ?, 0, 'Saved note')", arrayOf(day + index))
            }
            legacy.version = 1
        }

        fun open() = Room.databaseBuilder(context, HabitDatabase::class.java, databaseName)
            .addMigrations(HabitMilestonesMigration).build()

        var db = open()
        try {
            var store = HabitStore(db)
            val migrated = store.habits.first().single()
            assertEquals(6, migrated.progress().days)
            assertEquals(7, migrated.progress().goalDays)
            assertEquals("Saved note", migrated.entries.first().note)
            assertTrue(store.milestones.first().isEmpty())

            val seventhDay = DailyEntry(9, day + 6, false)
            assertEquals(7, store.record(seventhDay)?.milestone?.milestone?.days)
            assertEquals(14, store.habits.first().single().progress().goalDays)
            assertTrue(store.undo(seventhDay))

            db.close()
            db = open()
            store = HabitStore(db)
            val repeated = checkNotNull(store.record(seventhDay))
            assertNull(repeated.milestone)
            assertEquals(listOf(7), store.milestones.first().map { it.milestone.days })

            for (offset in 7..12) {
                assertNull(store.editEntry(9, day + offset, false, ""))
            }
            assertNull(store.editEntry(9, day + 13, true, ""))
            assertEquals(14, store.editEntry(9, day + 13, false, "")?.milestone?.days)
            assertEquals(30, store.habits.first().single().progress().goalDays)
            assertNull(store.editEntry(9, day + 13, false, "New note"))
            assertEquals(setOf(7, 14), store.milestones.first().map { it.milestone.days }.toSet())
        } finally {
            db.close()
            context.deleteDatabase(databaseName)
        }
        Unit
    }
}
