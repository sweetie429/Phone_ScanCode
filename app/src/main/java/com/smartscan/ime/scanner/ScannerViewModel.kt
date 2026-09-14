package com.smartscan.ime.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.smartscan.ime.model.ScanSettings
import com.smartscan.ime.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class ScannerViewModel(settingsRepository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<ScanSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScanSettings()
    )

    private val mutableUiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = mutableUiState.asStateFlow()

    fun onScanResult(result: ScanResult) {
        mutableUiState.update {
            it.copy(
                lastText = result.text,
                lastFormat = result.format,
                scanCount = it.scanCount + 1
            )
        }
    }

    class Factory(
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return ScannerViewModel(settingsRepository) as T
        }
    }
}

data class ScannerUiState(
    val lastText: String = "",
    val lastFormat: String = "",
    val scanCount: Int = 0
)
