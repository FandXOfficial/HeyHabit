package com.messenger.heyhabit

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.messenger.heyhabit.data.MilestoneNotice

internal class HabitNotifications(private val context: Context) {
    val hasPermission: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    val remindersAllowed: Boolean
        get() {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            return hasPermission && manager.areNotificationsEnabled() &&
                manager.getNotificationChannel(ReminderChannel)?.importance != NotificationManager.IMPORTANCE_NONE
        }

    fun show(notice: MilestoneNotice) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!hasPermission || !manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(
                ChannelId, context.getString(R.string.milestone_channel), NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val days = notice.milestone.days
        val dayCount = context.resources.getQuantityString(R.plurals.habit_day_count, days, days)
        val text = context.getString(R.string.milestone_notification_text, notice.habitName, dayCount)
        val notification = builder(ChannelId)
            .setContentTitle(context.getString(R.string.milestone_reached))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setWhen(notice.milestone.reachedAt)
            .setOnlyAlertOnce(true)
            .build()

        try {
            manager.notify("habit-milestone-${notice.milestone.habitId}", days, notification)
        } catch (_: SecurityException) {
            // Android can revoke notification access between checking it and posting.
        }
    }

    fun showDailyReminder(): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!remindersAllowed) return false
        val title = context.getString(R.string.reminder_title)
        val text = context.getString(R.string.reminder_notification_text)
        manager.createNotificationChannel(
            NotificationChannel(ReminderChannel, title, NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notification = builder(ReminderChannel)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .build()
        return try {
            manager.notify(ReminderChannel, 1, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun builder(channel: String): Notification.Builder {
        val openApp = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.reference_bell)
            .setContentIntent(PendingIntent.getActivity(context, 0, openApp, PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
    }

    private companion object {
        const val ChannelId = "habit_milestones"
        const val ReminderChannel = "daily_reminders"
    }
}
