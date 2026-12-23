package com.messenger.heyhabit

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyReminderAlarmTest {
    @Test
    fun schedulesTheNextOccurrenceInLocalTime() {
        val now = ZonedDateTime.parse("2026-12-01T19:00+03:00[Europe/Moscow]")
        val todayAtEight = now.withHour(20)

        assertEquals(todayAtEight, nextDailyReminder(now, 20 * 60, lastReminderDay = null))
        assertEquals(todayAtEight.plusDays(1), nextDailyReminder(todayAtEight, 20 * 60, lastReminderDay = null))
        assertEquals(
            todayAtEight.plusDays(1),
            nextDailyReminder(now, 20 * 60, lastReminderDay = now.toLocalDate().toEpochDay())
        )
    }

    @Test
    fun keepsTheSelectedWallClockTimeAcrossDaylightSavingChanges() {
        val beforeClockChange = ZonedDateTime.parse("2026-03-28T22:00+01:00[Europe/Berlin]")
        val skippedTime = nextDailyReminder(beforeClockChange, 2 * 60 + 30, lastReminderDay = null)
        assertEquals(ZonedDateTime.parse("2026-03-29T03:30+02:00[Europe/Berlin]"), skippedTime)
        assertEquals(
            ZonedDateTime.parse("2026-03-30T02:30+02:00[Europe/Berlin]"),
            nextDailyReminder(skippedTime, 2 * 60 + 30, lastReminderDay = skippedTime.toLocalDate().toEpochDay())
        )
    }
}
