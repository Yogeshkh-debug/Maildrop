package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.maildropDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "maildrop_preferences"
)

data class AppPreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val pollIntervalSeconds: Int = 10,
    val backgroundAlertsEnabled: Boolean = true,
    val trackerShieldEnabled: Boolean = true,
    val defaultExpiryHours: Int = 24,
    val savedBaseGmail: String = "",
    val hasCompletedOnboarding: Boolean = false,
    val hasShownSupportPrompt: Boolean = false,
    val dismissedUpdateKey: String = "",
    val notifiedUpdateKey: String = "",
    val customApiBaseUrl: String = "",
    val customApiKey: String = ""
) {
    val effectiveBaseUrl: String
        get() {
            val raw = customApiBaseUrl.trim()
            if (raw.isBlank()) return DEFAULT_API_BASE_URL
            val withScheme = if (raw.startsWith("https://", ignoreCase = true)) raw else "https://$raw"
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://api.mail.tm/"
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val POLL_INTERVAL = intPreferencesKey("poll_interval_seconds")
        val BACKGROUND_ALERTS = booleanPreferencesKey("background_alerts_enabled")
        val TRACKER_SHIELD = booleanPreferencesKey("tracker_shield_enabled")
        val DEFAULT_EXPIRY_HOURS = intPreferencesKey("default_expiry_hours")
        val BASE_GMAIL = stringPreferencesKey("saved_base_gmail")
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding_v5")
        val SUPPORT_PROMPT_SHOWN = booleanPreferencesKey("has_shown_support_prompt_v1")
        val DISMISSED_UPDATE_KEY = stringPreferencesKey("dismissed_update_key")
        val NOTIFIED_UPDATE_KEY = stringPreferencesKey("notified_update_key")
        val CUSTOM_API_BASE_URL = stringPreferencesKey("custom_api_base_url")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
    }

    val preferencesFlow: Flow<AppPreferences> = context.maildropDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME] ?: ThemePreference.SYSTEM.name
        val theme = runCatching { ThemePreference.valueOf(themeName) }
            .getOrDefault(ThemePreference.SYSTEM)
        AppPreferences(
            themePreference = theme,
            pollIntervalSeconds = prefs[Keys.POLL_INTERVAL] ?: 10,
            backgroundAlertsEnabled = prefs[Keys.BACKGROUND_ALERTS] ?: true,
            trackerShieldEnabled = prefs[Keys.TRACKER_SHIELD] ?: true,
            defaultExpiryHours = prefs[Keys.DEFAULT_EXPIRY_HOURS] ?: 24,
            savedBaseGmail = prefs[Keys.BASE_GMAIL] ?: "",
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            hasShownSupportPrompt = prefs[Keys.SUPPORT_PROMPT_SHOWN] ?: false,
            dismissedUpdateKey = prefs[Keys.DISMISSED_UPDATE_KEY] ?: "",
            notifiedUpdateKey = prefs[Keys.NOTIFIED_UPDATE_KEY] ?: "",
            customApiBaseUrl = prefs[Keys.CUSTOM_API_BASE_URL] ?: "",
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: ""
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setTheme(theme: ThemePreference) {
        context.maildropDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setPollIntervalSeconds(seconds: Int) {
        context.maildropDataStore.edit { it[Keys.POLL_INTERVAL] = seconds.coerceIn(5, 60) }
    }

    suspend fun setBackgroundAlertsEnabled(enabled: Boolean) {
        context.maildropDataStore.edit { it[Keys.BACKGROUND_ALERTS] = enabled }
    }

    suspend fun setTrackerShieldEnabled(enabled: Boolean) {
        context.maildropDataStore.edit { it[Keys.TRACKER_SHIELD] = enabled }
    }

    suspend fun setDefaultExpiryHours(hours: Int) {
        context.maildropDataStore.edit { it[Keys.DEFAULT_EXPIRY_HOURS] = hours }
    }

    suspend fun setSavedBaseGmail(email: String) {
        context.maildropDataStore.edit { it[Keys.BASE_GMAIL] = email.trim().lowercase() }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.maildropDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setSupportPromptShown(shown: Boolean) {
        context.maildropDataStore.edit { it[Keys.SUPPORT_PROMPT_SHOWN] = shown }
    }

    suspend fun setDismissedUpdateKey(key: String) {
        context.maildropDataStore.edit { it[Keys.DISMISSED_UPDATE_KEY] = key }
    }

    suspend fun setNotifiedUpdateKey(key: String) {
        context.maildropDataStore.edit { it[Keys.NOTIFIED_UPDATE_KEY] = key }
    }

    suspend fun setCustomApiConfig(baseUrl: String, apiKey: String) {
        context.maildropDataStore.edit {
            it[Keys.CUSTOM_API_BASE_URL] = baseUrl.trim()
            it[Keys.CUSTOM_API_KEY] = apiKey.trim()
        }
    }

    suspend fun clearAll() {
        context.maildropDataStore.edit { it.clear() }
    }
}
