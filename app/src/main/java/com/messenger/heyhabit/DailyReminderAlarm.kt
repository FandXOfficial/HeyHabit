package com.messenger.heyhabit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.messenger.heyhabit.data.PreferenceStore
import com.messenger.heyhabit.data.Preferences
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class ReminderAccess(val notifications: Boolean = false, val exact: Boolean = false)

internal fun nextDailyReminder(now: ZonedDateTime, minute: Int, lastReminderDay: Long?): ZonedDateTime {
    val time = LocalTime.of(minute / 60, minute % 60)
    val today = now.toLocalDate()
    val candidate = today.atTime(time).atZone(now.zone)
    return if (today.toEpochDay() != lastReminderDay && candidate.isAfter(now)) candidate
    else today.plusDays(1).atTime(time).atZone(now.zone)
}

internal object DailyReminderAlarm {
    private const val Action = "com.messenger.heyhabit.DAILY_REMINDER"
    private const val ReminderMinute = "minute"
    private const val ReminderTime = "trigger_millis"
    private const val RequestCode = 1
    private val lock = Mutex()

    fun canScheduleExactly(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    suspend fun setTime(context: Context, minute: Int?) = lock.withLock {
        val store = PreferenceStore(context)
        store.setReminderMinute(minute)
        schedule(context, store.settings.first())
    }

    suspend fun refresh(context: Context, trigger: Intent? = null) = lock.withLock {
        val store = PreferenceStore(context)
        val settings = store.settings.first()
        val now = ZonedDateTime.now()
        val today = now.toLocalDate().toEpochDay()
        val scheduledAt = trigger?.getLongExtra(ReminderTime, -1L) ?: -1L
        val due = settings.reminderMinute != null &&
            trigger?.action == Action &&
            trigger.getIntExtra(ReminderMinute, -1) == settings.reminderMinute &&
            scheduledAt in 1..now.toInstant().toEpochMilli() &&
            Instant.ofEpochMilli(scheduledAt).atZone(now.zone).toLocalDate().toEpochDay() == today &&
            settings.lastReminderDay != today

        if (due && HabitNotifications(context).showDailyReminder()) {
            store.markReminderSent(today)
            schedule(context, settings.copy(lastReminderDay = today))
        } else {
            schedule(context, settings)
        }
    }

    private fun schedule(context: Context, settings: Preferences) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, DailyReminderReceiver::class.java).setAction(Action)
        val minute = settings.reminderMinute
        if (minute == null) {
            PendingIntent.getBroadcast(
                context, RequestCode, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )?.let {
                manager.cancel(it)
                it.cancel()
            }
            return
        }

        val time = nextDailyReminder(ZonedDateTime.now(), minute, settings.lastReminderDay).toInstant().toEpochMilli()
        intent.putExtra(ReminderMinute, minute).putExtra(ReminderTime, time)
        val pending = PendingIntent.getBroadcast(
            context, RequestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (canScheduleExactly(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
                return
            } catch (_: SecurityException) {
                // Access can change while the alarm is being scheduled.
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending)
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                DailyReminderAlarm.refresh(app, intent)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("HeyHabit", "Could not update the daily reminder", error)
            } finally {
                result.finish()
            }
        }
    }
}
