package com.smartscan.ime.repository

import com.smartscan.ime.history.HistoryDao
import com.smartscan.ime.history.HistoryEntity
import com.smartscan.ime.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class HistoryRepository(
    private val dao: HistoryDao,
    private val settingsRepository: SettingsRepository
) {
    fun search(query: String, limit: Int): Flow<List<HistoryEntity>> = dao.search(query, limit)

    suspend fun add(content: String, format: String) = withContext(Dispatchers.IO) {
        dao.insert(
            HistoryEntity(
                content = content,
                format = format,
                timestamp = System.currentTimeMillis()
            )
        )
        dao.trimToLimit(settingsRepository.settings.first().historyLimit)
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        dao.clear()
    }
}
