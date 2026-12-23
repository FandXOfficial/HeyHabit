package com.messenger.heyhabit

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.messenger.heyhabit.data.HabitMilestone
import com.messenger.heyhabit.data.MilestoneNotice
import com.messenger.heyhabit.ui.HeyHabitApp
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val model: HabitViewModel by viewModels()
    private val notifications by lazy { HabitNotifications(this) }
    private var reminderAccess by mutableStateOf(ReminderAccess())
    private var waitingForNotificationPermission: MilestoneNotice? = null
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val notice = waitingForNotificationPermission
        waitingForNotificationPermission = null
        if (allowed && notice != null) notifications.show(notice)
        updateReminderAccess()
    }
    private val dateChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = model.refreshDate()
    }

    override fun attachBaseContext(newBase: Context) {
        val language = Configuration().apply { setLocale(Locale.forLanguageTag("ru-RU")) }
        super.attachBaseContext(newBase.createConfigurationContext(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        waitingForNotificationPermission = savedInstanceState?.getBundle(PendingMilestone)?.let { saved ->
            val name = saved.getString("name") ?: return@let null
            MilestoneNotice(
                HabitMilestone(saved.getLong("habitId"), saved.getInt("days"), saved.getLong("reachedAt")),
                name
            )
        }
        enableEdgeToEdge()
        ContextCompat.registerReceiver(
            this,
            dateChanges,
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        setContent {
            HeyHabitApp(model, reminderAccess, ::enableReminderNotifications, ::allowExactReminderTime) { lightBackground ->
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = lightBackground
                    isAppearanceLightNavigationBars = lightBackground
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.reachedMilestones.collect(::onMilestone)
            }
        }
    }

    private fun onMilestone(notice: MilestoneNotice) {
        if (notifications.hasPermission) {
            notifications.show(notice)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val settings = getPreferences(Context.MODE_PRIVATE)
            if (!settings.getBoolean(NotificationPermissionRequested, false)) {
                waitingForNotificationPermission = notice
                settings.edit().putBoolean(NotificationPermissionRequested, true).apply()
                requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun updateReminderAccess() {
        reminderAccess = ReminderAccess(notifications.remindersAllowed, DailyReminderAlarm.canScheduleExactly(this))
    }

    private fun enableReminderNotifications() {
        val settings = getPreferences(Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifications.hasPermission &&
            (!settings.getBoolean(NotificationPermissionRequested, false) ||
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        ) {
            settings.edit().putBoolean(NotificationPermissionRequested, true).apply()
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    private fun allowExactReminderTime() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val app = Uri.fromParts("package", packageName, null)
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        waitingForNotificationPermission?.let { notice ->
            outState.putBundle(PendingMilestone, Bundle().apply {
                putString("name", notice.habitName)
                putLong("habitId", notice.milestone.habitId)
                putInt("days", notice.milestone.days)
                putLong("reachedAt", notice.milestone.reachedAt)
            })
        }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        model.refreshDate()
        updateReminderAccess()
        lifecycleScope.launch {
            try {
                DailyReminderAlarm.refresh(applicationContext)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("HeyHabit", "Could not restore the daily reminder", error)
            }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(dateChanges)
        super.onDestroy()
    }

    private companion object {
        const val PendingMilestone = "pending_milestone"
        const val NotificationPermissionRequested = "notification_permission_requested"
    }
}
