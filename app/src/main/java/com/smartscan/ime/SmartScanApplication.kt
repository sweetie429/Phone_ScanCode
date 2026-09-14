package com.smartscan.ime

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.smartscan.ime.model.DarkMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

class SmartScanApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        container = AppContainer(this)
        observeTheme()
    }

    private fun observeTheme() {
        applicationScope.launch {
            container.settingsRepository.settings
                .map { it.darkMode }
                .distinctUntilChanged()
                .collect { mode ->
                    AppCompatDelegate.setDefaultNightMode(mode.toNightMode())
                }
        }
    }
}

private fun DarkMode.toNightMode(): Int = when (this) {
    DarkMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    DarkMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
    DarkMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
}
