package com.smartscan.ime.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartscan.ime.model.DarkMode
import com.smartscan.ime.model.ScanSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber

private val Context.smartScanSettingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "smart_scan_settings"
)

class SettingsDataStore(private val context: Context) {
    val settings: Flow<ScanSettings> = context.smartScanSettingsStore.data
        .catch { error ->
            if (error is IOException) {
                Timber.w(error, "Settings DataStore read failed")
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences ->
            ScanSettings(
                autoEnter = preferences[Keys.AUTO_ENTER] ?: true,
                autoTab = preferences[Keys.AUTO_TAB] ?: false,
                continuousScan = preferences[Keys.CONTINUOUS_SCAN] ?: false,
                beep = preferences[Keys.BEEP] ?: true,
                vibrate = preferences[Keys.VIBRATE] ?: true,
                autoCloseScanner = preferences[Keys.AUTO_CLOSE_SCANNER] ?: true,
                keepCameraAlive = preferences[Keys.KEEP_CAMERA_ALIVE] ?: false,
                prefix = preferences[Keys.PREFIX].orEmpty(),
                suffix = preferences[Keys.SUFFIX].orEmpty(),
                trimSpace = preferences[Keys.TRIM_SPACE] ?: true,
                uppercase = preferences[Keys.UPPERCASE] ?: false,
                lowercase = preferences[Keys.LOWERCASE] ?: false,
                scanDelayMs = preferences[Keys.SCAN_DELAY_MS] ?: 600L,
                historyLimit = preferences[Keys.HISTORY_LIMIT] ?: 300,
                darkMode = preferences[Keys.DARK_MODE].toDarkMode(),
                regexReplaceEnabled = preferences[Keys.REGEX_REPLACE_ENABLED] ?: false,
                regexPattern = preferences[Keys.REGEX_PATTERN].orEmpty(),
                regexReplacement = preferences[Keys.REGEX_REPLACEMENT].orEmpty(),
                minLength = preferences[Keys.MIN_LENGTH] ?: 0,
                maxLength = preferences[Keys.MAX_LENGTH] ?: 0,
                duplicateFilter = preferences[Keys.DUPLICATE_FILTER] ?: true
            )
        }

    suspend fun setAutoEnter(value: Boolean) = setBoolean(Keys.AUTO_ENTER, value)
    suspend fun setAutoTab(value: Boolean) = setBoolean(Keys.AUTO_TAB, value)
    suspend fun setContinuousScan(value: Boolean) = setBoolean(Keys.CONTINUOUS_SCAN, value)
    suspend fun setBeep(value: Boolean) = setBoolean(Keys.BEEP, value)
    suspend fun setVibrate(value: Boolean) = setBoolean(Keys.VIBRATE, value)
    suspend fun setAutoCloseScanner(value: Boolean) = setBoolean(Keys.AUTO_CLOSE_SCANNER, value)
    suspend fun setKeepCameraAlive(value: Boolean) = setBoolean(Keys.KEEP_CAMERA_ALIVE, value)
    suspend fun setPrefix(value: String) = setString(Keys.PREFIX, value)
    suspend fun setSuffix(value: String) = setString(Keys.SUFFIX, value)
    suspend fun setTrimSpace(value: Boolean) = setBoolean(Keys.TRIM_SPACE, value)
    suspend fun setUppercase(value: Boolean) = setBoolean(Keys.UPPERCASE, value)
    suspend fun setLowercase(value: Boolean) = setBoolean(Keys.LOWERCASE, value)
    suspend fun setScanDelayMs(value: Long) = setLong(Keys.SCAN_DELAY_MS, value.coerceIn(0L, 10_000L))
    suspend fun setHistoryLimit(value: Int) = setInt(Keys.HISTORY_LIMIT, value.coerceIn(10, 10_000))
    suspend fun setDarkMode(value: DarkMode) = setString(Keys.DARK_MODE, value.name)
    suspend fun setRegexReplaceEnabled(value: Boolean) = setBoolean(Keys.REGEX_REPLACE_ENABLED, value)
    suspend fun setRegexPattern(value: String) = setString(Keys.REGEX_PATTERN, value)
    suspend fun setRegexReplacement(value: String) = setString(Keys.REGEX_REPLACEMENT, value)
    suspend fun setMinLength(value: Int) = setInt(Keys.MIN_LENGTH, value.coerceAtLeast(0))
    suspend fun setMaxLength(value: Int) = setInt(Keys.MAX_LENGTH, value.coerceAtLeast(0))
    suspend fun setDuplicateFilter(value: Boolean) = setBoolean(Keys.DUPLICATE_FILTER, value)

    private suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.smartScanSettingsStore.edit { it[key] = value }
    }

    private suspend fun setString(key: Preferences.Key<String>, value: String) {
        context.smartScanSettingsStore.edit { it[key] = value }
    }

    private suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        context.smartScanSettingsStore.edit { it[key] = value }
    }

    private suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        context.smartScanSettingsStore.edit { it[key] = value }
    }

    private object Keys {
        val AUTO_ENTER = booleanPreferencesKey("auto_enter")
        val AUTO_TAB = booleanPreferencesKey("auto_tab")
        val CONTINUOUS_SCAN = booleanPreferencesKey("continuous_scan")
        val BEEP = booleanPreferencesKey("beep")
        val VIBRATE = booleanPreferencesKey("vibrate")
        val AUTO_CLOSE_SCANNER = booleanPreferencesKey("auto_close_scanner")
        val KEEP_CAMERA_ALIVE = booleanPreferencesKey("keep_camera_alive")
        val PREFIX = stringPreferencesKey("prefix")
        val SUFFIX = stringPreferencesKey("suffix")
        val TRIM_SPACE = booleanPreferencesKey("trim_space")
        val UPPERCASE = booleanPreferencesKey("uppercase")
        val LOWERCASE = booleanPreferencesKey("lowercase")
        val SCAN_DELAY_MS = longPreferencesKey("scan_delay_ms")
        val HISTORY_LIMIT = intPreferencesKey("history_limit")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val REGEX_REPLACE_ENABLED = booleanPreferencesKey("regex_replace_enabled")
        val REGEX_PATTERN = stringPreferencesKey("regex_pattern")
        val REGEX_REPLACEMENT = stringPreferencesKey("regex_replacement")
        val MIN_LENGTH = intPreferencesKey("min_length")
        val MAX_LENGTH = intPreferencesKey("max_length")
        val DUPLICATE_FILTER = booleanPreferencesKey("duplicate_filter")
    }
}

private fun String?.toDarkMode(): DarkMode = when (this) {
    DarkMode.LIGHT.name -> DarkMode.LIGHT
    DarkMode.DARK.name -> DarkMode.DARK
    else -> DarkMode.SYSTEM
}
