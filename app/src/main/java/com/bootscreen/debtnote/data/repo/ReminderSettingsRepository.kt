package com.bootscreen.debtnote.data.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderSettingsDataStore by preferencesDataStore(name = "reminder_settings")

data class ReminderSettings(
    val overdueEveryDays: Int? = null,
    val overdueLimit: Int = 14,
    val hideSensitiveOnLockScreen: Boolean = true
)

@Singleton
class ReminderSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val intervalKey = intPreferencesKey("overdue_interval_days")
    private val limitKey = intPreferencesKey("overdue_limit")
    private val hideKey = booleanPreferencesKey("hide_sensitive_on_lock_screen")

    val settings: Flow<ReminderSettings> = context.reminderSettingsDataStore.data.map { prefs ->
        ReminderSettings(
            overdueEveryDays = prefs[intervalKey]?.takeIf { it in setOf(1, 2, 7) },
            overdueLimit = (prefs[limitKey] ?: 14).coerceIn(1, 30),
            hideSensitiveOnLockScreen = prefs[hideKey] ?: true
        )
    }

    suspend fun get(): ReminderSettings = settings.first()

    suspend fun update(overdueEveryDays: Int?, hideSensitiveOnLockScreen: Boolean) {
        require(overdueEveryDays == null || overdueEveryDays in setOf(1, 2, 7))
        context.reminderSettingsDataStore.edit { prefs ->
            if (overdueEveryDays == null) prefs.remove(intervalKey) else prefs[intervalKey] = overdueEveryDays
            prefs[limitKey] = 14
            prefs[hideKey] = hideSensitiveOnLockScreen
        }
    }
}
