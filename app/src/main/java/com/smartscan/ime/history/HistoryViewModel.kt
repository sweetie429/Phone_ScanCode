package com.smartscan.ime.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.smartscan.ime.repository.HistoryRepository
import com.smartscan.ime.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {
    private val query = MutableStateFlow("")

    val uiState: StateFlow<HistoryUiState> = combine(query, settingsRepository.settings) { text, settings ->
        text to settings.historyLimit
    }.flatMapLatest { (text, limit) ->
        historyRepository.search(text, limit).map { items ->
            HistoryUiState(
                query = text,
                items = items
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun setQuery(value: String) {
        query.update { value }
    }

    fun delete(item: HistoryEntity) {
        viewModelScope.launch {
            historyRepository.delete(item.id)
        }
    }

    fun clear() {
        viewModelScope.launch {
            historyRepository.clear()
        }
    }

    class Factory(
        private val historyRepository: HistoryRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return HistoryViewModel(historyRepository, settingsRepository) as T
        }
    }
}

data class HistoryUiState(
    val query: String = "",
    val items: List<HistoryEntity> = emptyList()
)
