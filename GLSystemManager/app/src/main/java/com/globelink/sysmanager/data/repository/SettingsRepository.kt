package com.globelink.sysmanager.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "gl_settings")

data class AppSettings(
    val autoRefreshIntervalSec: Int = 2,
    val logEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val startOnBoot: Boolean = true,
    val soundEnabled: Boolean = true,
    val accentColor: String = "blue",
    val nightOptimizeEnabled: Boolean = false,
    val floatWidgetEnabled: Boolean = false
)

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            autoRefreshIntervalSec = prefs[KEY_REFRESH_INTERVAL] ?: 2,
            logEnabled = prefs[KEY_LOG_ENABLED] ?: true,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true,
            startOnBoot = prefs[KEY_START_ON_BOOT] ?: true,
            soundEnabled = prefs[KEY_SOUND] ?: true,
            accentColor = prefs[KEY_ACCENT_COLOR] ?: "blue",
            nightOptimizeEnabled = prefs[KEY_NIGHT_OPTIMIZE] ?: false,
            floatWidgetEnabled = prefs[KEY_FLOAT_WIDGET] ?: false
        )
    }

    suspend fun setRefreshInterval(seconds: Int) =
        context.dataStore.edit { it[KEY_REFRESH_INTERVAL] = seconds }

    suspend fun setLogEnabled(v: Boolean) =
        context.dataStore.edit { it[KEY_LOG_ENABLED] = v }

    suspend fun setNotifications(v: Boolean) =
        context.dataStore.edit { it[KEY_NOTIFICATIONS] = v }

    suspend fun setStartOnBoot(v: Boolean) =
        context.dataStore.edit { it[KEY_START_ON_BOOT] = v }

    suspend fun setSound(v: Boolean) =
        context.dataStore.edit { it[KEY_SOUND] = v }

    suspend fun setAccentColor(v: String) =
        context.dataStore.edit { it[KEY_ACCENT_COLOR] = v }

    suspend fun setNightOptimize(v: Boolean) =
        context.dataStore.edit { it[KEY_NIGHT_OPTIMIZE] = v }

    suspend fun setFloatWidget(v: Boolean) =
        context.dataStore.edit { it[KEY_FLOAT_WIDGET] = v }

    companion object {
        val KEY_REFRESH_INTERVAL = intPreferencesKey("refresh_interval")
        val KEY_LOG_ENABLED = booleanPreferencesKey("log_enabled")
        val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications")
        val KEY_START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val KEY_SOUND = booleanPreferencesKey("sound")
        val KEY_ACCENT_COLOR = stringPreferencesKey("accent_color")
        val KEY_NIGHT_OPTIMIZE = booleanPreferencesKey("night_optimize")
        val KEY_FLOAT_WIDGET = booleanPreferencesKey("float_widget")
    }
}
