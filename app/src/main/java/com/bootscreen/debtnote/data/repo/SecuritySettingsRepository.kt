package com.bootscreen.debtnote.data.repo

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

private val Context.securityDataStore by preferencesDataStore(name = "security_settings")

data class SecuritySettings(
    val appLockEnabled: Boolean = false,
    val hideDashboardAmounts: Boolean = false,
    val secureRecents: Boolean = false,
    val showNetPosition: Boolean = false,
    val themeMode: String = "SYSTEM",
    val onboardingComplete: Boolean = false
)

@Singleton
class SecuritySettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val appLockKey = booleanPreferencesKey("app_lock_enabled")
    private val hideAmountsKey = booleanPreferencesKey("hide_dashboard_amounts")
    private val secureRecentsKey = booleanPreferencesKey("secure_recents")
    private val showNetPositionKey = booleanPreferencesKey("show_net_position")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val onboardingCompleteKey = booleanPreferencesKey("onboarding_complete")

    val settings: Flow<SecuritySettings> = context.securityDataStore.data.map { prefs ->
        SecuritySettings(
            appLockEnabled = prefs[appLockKey] ?: false,
            hideDashboardAmounts = prefs[hideAmountsKey] ?: false,
            secureRecents = prefs[secureRecentsKey] ?: false,
            showNetPosition = prefs[showNetPositionKey] ?: false,
            themeMode = prefs[themeModeKey] ?: "SYSTEM",
            onboardingComplete = prefs[onboardingCompleteKey] ?: false
        )
    }

    suspend fun get(): SecuritySettings = settings.first()

    suspend fun updateAppLock(enabled: Boolean) {
        context.securityDataStore.edit { it[appLockKey] = enabled }
    }

    suspend fun updateHideDashboardAmounts(enabled: Boolean) {
        context.securityDataStore.edit { it[hideAmountsKey] = enabled }
    }

    suspend fun updateSecureRecents(enabled: Boolean) {
        context.securityDataStore.edit { it[secureRecentsKey] = enabled }
    }

    suspend fun updateShowNetPosition(enabled: Boolean) {
        context.securityDataStore.edit { it[showNetPositionKey] = enabled }
    }

    suspend fun updateThemeMode(mode: String) {
        require(mode in setOf("SYSTEM", "LIGHT", "DARK", "AMOLED"))
        context.securityDataStore.edit { it[themeModeKey] = mode }
    }

    suspend fun completeOnboarding() {
        context.securityDataStore.edit { it[onboardingCompleteKey] = true }
    }
}
