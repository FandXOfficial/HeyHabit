package com.messenger.heyhabit.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalDate

enum class HabitIcon {
    CIRCLE, GYM, BOOK, WATER, MOON, WALK, COFFEE, NO_SMOKING, SUN, FOOD, HEART, MEDITATION
}

val habitColors = listOf(
    0xffea2b2b.toInt(), 0xffeba22c.toInt(), 0xffe4ea2b.toInt(), 0xff74ea2b.toInt(),
    0xff25e67b.toInt(), 0xff25e6ce.toInt(), 0xff259de5.toInt(), 0xff2540e4.toInt(),
    0xff8d28e6.toInt(), 0xffe203c2.toInt(), 0xffdb1c68.toInt(), 0xff4a4a4e.toInt()
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val question: String,
    val icon: HabitIcon,
    val color: Int,
    val photo: String?,
    val targetAnswer: Boolean,
    val targetDays: Int,
    val createdOn: Long,
    @Embedded(prefix = "widget_") val widget: WidgetPosition
)

@Entity(
    tableName = "daily_entries",
    primaryKeys = ["habitId", "day"],
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DailyEntry(
    val habitId: Long,
    val day: Long,
    val answer: Boolean,
    val note: String = ""
)

data class HabitWithEntries(
    @Embedded val habit: Habit,
    @Relation(parentColumn = "id", entityColumn = "habitId") val entries: List<DailyEntry>
)

data class HabitDraft(
    val name: String,
    val icon: HabitIcon,
    val color: Int,
    val targetAnswer: Boolean
)

internal val habitGoalStages = listOf(7, 14, 30, 60, 90, 180, 365)

data class HabitProgress(val days: Int, val bestStreak: Int) {
    val goalDays: Int? = habitGoalStages.firstOrNull { it > days }
    val goalFraction: Float? = goalDays?.let { days.toFloat() / it }
}

@Entity(
    tableName = "habit_milestones",
    primaryKeys = ["habitId", "days"],
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HabitMilestone(val habitId: Long, val days: Int, val reachedAt: Long)

data class MilestoneNotice(@Embedded val milestone: HabitMilestone, val habitName: String)

data class RecordedEntry(val hasPending: Boolean, val milestone: MilestoneNotice?)
fun HabitWithEntries.progress(): HabitProgress {
    val matchingDays = entries.filter { it.answer == habit.targetAnswer }.map { it.day }.sorted()
    var best = 0
    var streak = 0
    var previousDay: Long? = null
    for (day in matchingDays) {
        streak = if (previousDay == day - 1) streak + 1 else 1
        best = maxOf(best, streak)
        previousDay = day
    }
    return HabitProgress(matchingDays.size, best)
}

fun HabitWithEntries.entryOn(day: LocalDate): DailyEntry? =
    entries.firstOrNull { it.day == day.toEpochDay() }

fun List<HabitWithEntries>.pendingOn(day: LocalDate): List<HabitWithEntries> =
    filter { it.habit.createdOn <= day.toEpochDay() && it.entryOn(day) == null }
