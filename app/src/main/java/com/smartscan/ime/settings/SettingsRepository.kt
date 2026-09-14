package com.smartscan.ime.settings

import com.smartscan.ime.datastore.SettingsDataStore
import com.smartscan.ime.model.DarkMode
import com.smartscan.ime.model.ScanSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<ScanSettings> = dataStore.settings

    suspend fun setAutoEnter(value: Boolean) = dataStore.setAutoEnter(value)
    suspend fun setAutoTab(value: Boolean) = dataStore.setAutoTab(value)
    suspend fun setContinuousScan(value: Boolean) = dataStore.setContinuousScan(value)
    suspend fun setBeep(value: Boolean) = dataStore.setBeep(value)
    suspend fun setVibrate(value: Boolean) = dataStore.setVibrate(value)
    suspend fun setAutoCloseScanner(value: Boolean) = dataStore.setAutoCloseScanner(value)
    suspend fun setKeepCameraAlive(value: Boolean) = dataStore.setKeepCameraAlive(value)
    suspend fun setPrefix(value: String) = dataStore.setPrefix(value)
    suspend fun setSuffix(value: String) = dataStore.setSuffix(value)
    suspend fun setTrimSpace(value: Boolean) = dataStore.setTrimSpace(value)
    suspend fun setUppercase(value: Boolean) = dataStore.setUppercase(value)
    suspend fun setLowercase(value: Boolean) = dataStore.setLowercase(value)
    suspend fun setScanDelayMs(value: Long) = dataStore.setScanDelayMs(value)
    suspend fun setHistoryLimit(value: Int) = dataStore.setHistoryLimit(value)
    suspend fun setDarkMode(value: DarkMode) = dataStore.setDarkMode(value)
    suspend fun setRegexReplaceEnabled(value: Boolean) = dataStore.setRegexReplaceEnabled(value)
    suspend fun setRegexPattern(value: String) = dataStore.setRegexPattern(value)
    suspend fun setRegexReplacement(value: String) = dataStore.setRegexReplacement(value)
    suspend fun setMinLength(value: Int) = dataStore.setMinLength(value)
    suspend fun setMaxLength(value: Int) = dataStore.setMaxLength(value)
    suspend fun setDuplicateFilter(value: Boolean) = dataStore.setDuplicateFilter(value)
}
