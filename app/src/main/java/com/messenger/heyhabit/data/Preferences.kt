package com.messenger.heyhabit.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

enum class Appearance { DARK, LIGHT, AMBER, OCEAN, FOREST, PLUM, SYSTEM }

data class Preferences(
    val appearance: Appearance = Appearance.DARK,
    val profileName: String = "",
    val avatar: String? = null,
    val avatarCrop: AvatarCrop = AvatarCrop(),
    val reminderMinute: Int? = null,
    val lastReminderDay: Long? = null
)

private val Context.preferences by preferencesDataStore(name = "heyhabit_preferences")

class PreferenceStore(context: Context) {
    private val store = context.applicationContext.preferences
    private val appearance = stringPreferencesKey("appearance")
    private val name = stringPreferencesKey("profile_name")
    private val avatar = stringPreferencesKey("avatar")
    private val avatarX = floatPreferencesKey("avatar_crop_x")
    private val avatarY = floatPreferencesKey("avatar_crop_y")
    private val avatarZoom = floatPreferencesKey("avatar_crop_zoom")
    private val reminderMinute = intPreferencesKey("reminder_minute")
    private val lastReminderDay = longPreferencesKey("last_reminder_day")

    val settings = store.data.map { preferences ->
        Preferences(
            appearance = Appearance.entries.firstOrNull { it.name == preferences[appearance] }
                ?: Appearance.DARK,
            profileName = preferences[name].orEmpty(),
            avatar = preferences[avatar],
            avatarCrop = AvatarCrop(
                centerX = preferences[avatarX] ?: 0.5f,
                centerY = preferences[avatarY] ?: 0.5f,
                zoom = preferences[avatarZoom] ?: 1f
            ),
            reminderMinute = preferences[reminderMinute]?.takeIf { it in 0 until 24 * 60 },
            lastReminderDay = preferences[lastReminderDay]
        )
    }

    suspend fun setAppearance(value: Appearance) {
        store.edit { it[appearance] = value.name }
    }

    suspend fun setReminderMinute(minute: Int?) {
        require(minute == null || minute in 0 until 24 * 60)
        store.edit {
            if (minute == null) it.remove(reminderMinute) else it[reminderMinute] = minute
        }
    }

    suspend fun markReminderSent(day: Long) {
        store.edit { it[lastReminderDay] = day }
    }

    suspend fun saveProfile(name: String, photo: String?, removePhoto: Boolean, crop: AvatarCrop): String? {
        var oldAvatar: String? = null
        store.edit { preferences ->
            preferences[this.name] = name
            if (photo != null || removePhoto) {
                oldAvatar = preferences[avatar]
                if (photo != null) preferences[avatar] = photo else preferences.remove(avatar)
            }
            if (preferences[avatar] != null) {
                preferences[avatarX] = crop.centerX
                preferences[avatarY] = crop.centerY
                preferences[avatarZoom] = crop.zoom
            } else {
                preferences.remove(avatarX)
                preferences.remove(avatarY)
                preferences.remove(avatarZoom)
            }
        }
        return oldAvatar
    }
}
