package com.smartscan.ime

import android.content.Context
import androidx.room.Room
import com.smartscan.ime.datastore.SettingsDataStore
import com.smartscan.ime.history.HistoryDatabase
import com.smartscan.ime.repository.HistoryRepository
import com.smartscan.ime.settings.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val settingsDataStore = SettingsDataStore(appContext)

    val settingsRepository: SettingsRepository = SettingsRepository(settingsDataStore)

    private val historyDatabase: HistoryDatabase = Room.databaseBuilder(
        appContext,
        HistoryDatabase::class.java,
        "smart_scan_history.db"
    ).build()

    val historyRepository: HistoryRepository = HistoryRepository(
        dao = historyDatabase.historyDao(),
        settingsRepository = settingsRepository
    )
}
