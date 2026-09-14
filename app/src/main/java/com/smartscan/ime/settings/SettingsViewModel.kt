package com.smartscan.ime.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.smartscan.ime.model.DarkMode
import com.smartscan.ime.model.ScanSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {
    val settings: StateFlow<ScanSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScanSettings()
    )

    fun setAutoEnter(value: Boolean) = launch { repository.setAutoEnter(value) }
    fun setAutoTab(value: Boolean) = launch { repository.setAutoTab(value) }
    fun setContinuousScan(value: Boolean) = launch { repository.setContinuousScan(value) }
    fun setBeep(value: Boolean) = launch { repository.setBeep(value) }
    fun setVibrate(value: Boolean) = launch { repository.setVibrate(value) }
    fun setAutoCloseScanner(value: Boolean) = launch { repository.setAutoCloseScanner(value) }
    fun setKeepCameraAlive(value: Boolean) = launch { repository.setKeepCameraAlive(value) }
    fun setPrefix(value: String) = launch { repository.setPrefix(value) }
    fun setSuffix(value: String) = launch { repository.setSuffix(value) }
    fun setTrimSpace(value: Boolean) = launch { repository.setTrimSpace(value) }
    fun setScanDelayMs(value: Long) = launch { repository.setScanDelayMs(value) }
    fun setHistoryLimit(value: Int) = launch { repository.setHistoryLimit(value) }
    fun setDarkMode(value: DarkMode) = launch { repository.setDarkMode(value) }
    fun setRegexReplaceEnabled(value: Boolean) = launch { repository.setRegexReplaceEnabled(value) }
    fun setRegexPattern(value: String) = launch { repository.setRegexPattern(value) }
    fun setRegexReplacement(value: String) = launch { repository.setRegexReplacement(value) }
    fun setMinLength(value: Int) = launch { repository.setMinLength(value) }
    fun setMaxLength(value: Int) = launch { repository.setMaxLength(value) }
    fun setDuplicateFilter(value: Boolean) = launch { repository.setDuplicateFilter(value) }

    fun setUppercase(value: Boolean) = launch {
        repository.setUppercase(value)
        if (value) repository.setLowercase(false)
    }

    fun setLowercase(value: Boolean) = launch {
        repository.setLowercase(value)
        if (value) repository.setUppercase(false)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    class Factory(
        private val repository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return SettingsViewModel(repository) as T
        }
    }
}
