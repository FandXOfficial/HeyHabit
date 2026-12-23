package com.messenger.heyhabit.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Transaction
    @Query("SELECT * FROM habits ORDER BY id")
    fun observeHabits(): Flow<List<HabitWithEntries>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun findHabit(id: Long): Habit?

    @Query("SELECT * FROM habits ORDER BY id")
    suspend fun habits(): List<Habit>

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntry(entry: DailyEntry): Long

    @Upsert
    suspend fun saveEntry(entry: DailyEntry)

    @Query("SELECT * FROM daily_entries WHERE habitId = :habitId AND day = :day")
    suspend fun findEntry(habitId: Long, day: Long): DailyEntry?

    @Query("DELETE FROM daily_entries WHERE habitId = :habitId AND day = :day")
    suspend fun deleteEntry(habitId: Long, day: Long)

    @Query("SELECT COUNT(*) FROM daily_entries WHERE habitId = :habitId AND answer = :answer")
    suspend fun countGoalDays(habitId: Long, answer: Boolean): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMilestone(milestone: HabitMilestone): Long

    @Query(
        """SELECT habit_milestones.*, habits.name AS habitName
           FROM habit_milestones JOIN habits ON habits.id = habit_milestones.habitId
           ORDER BY reachedAt DESC, habitId DESC, days DESC"""
    )
    fun observeMilestones(): Flow<List<MilestoneNotice>>

    @Query(
        """SELECT EXISTS (
            SELECT 1 FROM habits
            WHERE createdOn <= :day AND NOT EXISTS (
                SELECT 1 FROM daily_entries WHERE habitId = habits.id AND daily_entries.day = :day
            )
        )"""
    )
    suspend fun hasPending(day: Long): Boolean
}

internal val HabitMilestonesMigration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE habit_milestones (
                habitId INTEGER NOT NULL,
                days INTEGER NOT NULL,
                reachedAt INTEGER NOT NULL,
                PRIMARY KEY (habitId, days),
                FOREIGN KEY (habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )"""
        )
    }
}

@Database(entities = [Habit::class, DailyEntry::class, HabitMilestone::class], version = 2)
abstract class HabitDatabase : RoomDatabase() {
    abstract fun habits(): HabitDao

    companion object {
        @Volatile private var instance: HabitDatabase? = null

        fun get(context: Context): HabitDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HabitDatabase::class.java,
                "heyhabit.db"
            ).addMigrations(HabitMilestonesMigration).build().also { instance = it }
        }
    }
}

class HabitStore(private val database: HabitDatabase) {
    private val dao = database.habits()
    val habits = dao.observeHabits()
    val milestones = dao.observeMilestones()

    suspend fun save(
        id: Long?,
        draft: HabitDraft,
        day: Long,
        photo: String?,
        removePhoto: Boolean
    ): String? = database.withTransaction {
        val current = id?.let { checkNotNull(dao.findHabit(it)) }
        val widget = current?.widget ?: WidgetLayout.firstAvailable(
            WidgetSize.ONE_TWO,
            dao.habits().map { it.widget }
        )
        val habit = Habit(
            id = current?.id ?: 0,
            name = draft.name,
            question = current?.question.orEmpty(),
            icon = draft.icon,
            color = draft.color,
            photo = photo ?: current?.photo?.takeUnless { removePhoto },
            targetAnswer = draft.targetAnswer,
            targetDays = current?.targetDays ?: habitGoalStages.first(),
            createdOn = current?.createdOn ?: day,
            widget = widget
        )
        if (current == null) {
            dao.insertHabit(habit)
        } else {
            dao.updateHabit(habit)
        }
        current?.photo?.takeIf { it != habit.photo }
    }

    suspend fun delete(id: Long): String? = database.withTransaction {
        val current = dao.findHabit(id) ?: return@withTransaction null
        dao.deleteHabit(current)
        current.photo
    }

    suspend fun record(entry: DailyEntry): RecordedEntry? = database.withTransaction {
        val habit = dao.findHabit(entry.habitId) ?: return@withTransaction null
        if (entry.day < habit.createdOn || dao.insertEntry(entry) == -1L) {
            return@withTransaction null
        }
        val milestone = if (entry.answer == habit.targetAnswer) saveReachedMilestone(habit) else null
        RecordedEntry(dao.hasPending(entry.day), milestone)
    }

    suspend fun undo(entry: DailyEntry): Boolean = database.withTransaction {
        if (dao.findEntry(entry.habitId, entry.day) != entry) return@withTransaction false
        dao.deleteEntry(entry.habitId, entry.day)
        true
    }

    suspend fun editEntry(habitId: Long, day: Long, answer: Boolean?, note: String): MilestoneNotice? =
        database.withTransaction {
            val habit = dao.findHabit(habitId) ?: return@withTransaction null
            if (day < habit.createdOn) return@withTransaction null
            if (answer == null) {
                dao.deleteEntry(habitId, day)
                return@withTransaction null
            }
            val previouslyCounted = dao.findEntry(habitId, day)?.answer == habit.targetAnswer
            dao.saveEntry(DailyEntry(habitId, day, answer, note.trim()))
            if (answer == habit.targetAnswer && !previouslyCounted) saveReachedMilestone(habit) else null
        }

    private suspend fun saveReachedMilestone(habit: Habit): MilestoneNotice? {
        val days = dao.countGoalDays(habit.id, habit.targetAnswer)
        if (days !in habitGoalStages) return null
        val milestone = HabitMilestone(habit.id, days, System.currentTimeMillis())
        return if (dao.insertMilestone(milestone) == -1L) null else MilestoneNotice(milestone, habit.name)
    }

    suspend fun resize(id: Long, size: WidgetSize): WidgetPosition? = database.withTransaction {
        val habit = dao.findHabit(id) ?: return@withTransaction null
        val occupied = dao.habits().filter { it.id != id }.map { it.widget }
        val preferred = habit.widget.copy(size = size)
        val position = if (WidgetLayout.fits(preferred, occupied)) preferred
        else WidgetLayout.firstAvailable(size, occupied, preferred.page)
        dao.updateHabit(habit.copy(widget = position))
        position
    }

    suspend fun move(id: Long, position: WidgetPosition): Boolean = database.withTransaction {
        val habit = dao.findHabit(id) ?: return@withTransaction false
        position.size == habit.widget.size && updateWidgetPosition(habit, position)
    }

    suspend fun placeWidget(id: Long, from: WidgetPosition, position: WidgetPosition): Boolean = database.withTransaction {
        val habit = dao.findHabit(id) ?: return@withTransaction false
        habit.widget == from && updateWidgetPosition(habit, position)
    }

    private suspend fun updateWidgetPosition(habit: Habit, position: WidgetPosition): Boolean {
        val occupied = dao.habits().filter { it.id != habit.id }.map { it.widget }
        if (!WidgetLayout.fits(position, occupied)) return false
        dao.updateHabit(habit.copy(widget = position))
        return true
    }
}
