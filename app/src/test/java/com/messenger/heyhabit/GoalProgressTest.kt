package com.messenger.heyhabit

import com.messenger.heyhabit.data.HabitProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalProgressTest {
    @Test
    fun theTargetAdvancesAtEachMilestone() {
        val nextGoals = mapOf(0 to 7, 7 to 14, 14 to 30, 30 to 60, 60 to 90, 90 to 180, 180 to 365)
        for ((days, nextGoal) in nextGoals) {
            assertEquals(nextGoal, HabitProgress(days, 0).goalDays)
            assertEquals(nextGoal, HabitProgress(nextGoal - 1, 0).goalDays)
        }
    }

    @Test
    fun startingAtTheLastMilestoneOnlyTheDayCounterRemains() {
        for (days in listOf(365, 366, 730)) {
            val progress = HabitProgress(days, 0)
            assertEquals(days, progress.days)
            assertNull(progress.goalDays)
            assertNull(progress.goalFraction)
        }
    }
}
