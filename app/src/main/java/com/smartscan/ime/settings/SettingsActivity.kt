package com.smartscan.ime.settings

import android.os.Bundle
import android.widget.CompoundButton
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.textfield.TextInputEditText
import com.smartscan.ime.R
import com.smartscan.ime.appContainer
import com.smartscan.ime.databinding.ActivitySettingsBinding
import com.smartscan.ime.model.DarkMode
import com.smartscan.ime.model.ScanSettings
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private var updatingFromState = false

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(appContainer.settingsRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        setupListeners()
        observeSettings()
    }

    private fun observeSettings() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { settings ->
                    render(settings)
                }
            }
        }
    }

    private fun setupListeners() = with(binding) {
        autoEnterSwitch.onChange { viewModel.setAutoEnter(it) }
        autoTabSwitch.onChange { viewModel.setAutoTab(it) }
        continuousScanSwitch.onChange { viewModel.setContinuousScan(it) }
        beepSwitch.onChange { viewModel.setBeep(it) }
        vibrateSwitch.onChange { viewModel.setVibrate(it) }
        autoCloseScannerSwitch.onChange { viewModel.setAutoCloseScanner(it) }
        keepCameraAliveSwitch.onChange { viewModel.setKeepCameraAlive(it) }
        trimSpaceSwitch.onChange { viewModel.setTrimSpace(it) }
        uppercaseSwitch.onChange { viewModel.setUppercase(it) }
        lowercaseSwitch.onChange { viewModel.setLowercase(it) }
        regexReplaceSwitch.onChange { viewModel.setRegexReplaceEnabled(it) }
        duplicateFilterSwitch.onChange { viewModel.setDuplicateFilter(it) }

        prefixInput.doAfterTextChanged { if (!updatingFromState) viewModel.setPrefix(it.toString()) }
        suffixInput.doAfterTextChanged { if (!updatingFromState) viewModel.setSuffix(it.toString()) }
        regexPatternInput.doAfterTextChanged { if (!updatingFromState) viewModel.setRegexPattern(it.toString()) }
        regexReplacementInput.doAfterTextChanged { if (!updatingFromState) viewModel.setRegexReplacement(it.toString()) }
        scanDelayInput.doAfterTextChanged {
            if (!updatingFromState) viewModel.setScanDelayMs(it.toString().toLongOrNull() ?: 0L)
        }
        historyLimitInput.doAfterTextChanged {
            if (!updatingFromState) viewModel.setHistoryLimit(it.toString().toIntOrNull() ?: 10)
        }
        minLengthInput.doAfterTextChanged {
            if (!updatingFromState) viewModel.setMinLength(it.toString().toIntOrNull() ?: 0)
        }
        maxLengthInput.doAfterTextChanged {
            if (!updatingFromState) viewModel.setMaxLength(it.toString().toIntOrNull() ?: 0)
        }

        darkModeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!updatingFromState && isChecked) {
                viewModel.setDarkMode(
                    when (checkedId) {
                        R.id.darkLightButton -> DarkMode.LIGHT
                        R.id.darkDarkButton -> DarkMode.DARK
                        else -> DarkMode.SYSTEM
                    }
                )
            }
        }
    }

    private fun render(settings: ScanSettings) = with(binding) {
        updatingFromState = true
        autoEnterSwitch.setCheckedIfDifferent(settings.autoEnter)
        autoTabSwitch.setCheckedIfDifferent(settings.autoTab)
        continuousScanSwitch.setCheckedIfDifferent(settings.continuousScan)
        beepSwitch.setCheckedIfDifferent(settings.beep)
        vibrateSwitch.setCheckedIfDifferent(settings.vibrate)
        autoCloseScannerSwitch.setCheckedIfDifferent(settings.autoCloseScanner)
        keepCameraAliveSwitch.setCheckedIfDifferent(settings.keepCameraAlive)
        trimSpaceSwitch.setCheckedIfDifferent(settings.trimSpace)
        uppercaseSwitch.setCheckedIfDifferent(settings.uppercase)
        lowercaseSwitch.setCheckedIfDifferent(settings.lowercase)
        regexReplaceSwitch.setCheckedIfDifferent(settings.regexReplaceEnabled)
        duplicateFilterSwitch.setCheckedIfDifferent(settings.duplicateFilter)

        prefixInput.setTextIfDifferent(settings.prefix)
        suffixInput.setTextIfDifferent(settings.suffix)
        regexPatternInput.setTextIfDifferent(settings.regexPattern)
        regexReplacementInput.setTextIfDifferent(settings.regexReplacement)
        scanDelayInput.setTextIfDifferent(settings.scanDelayMs.toString())
        historyLimitInput.setTextIfDifferent(settings.historyLimit.toString())
        minLengthInput.setTextIfDifferent(settings.minLength.toString())
        maxLengthInput.setTextIfDifferent(settings.maxLength.toString())

        val darkButtonId = when (settings.darkMode) {
            DarkMode.SYSTEM -> R.id.darkSystemButton
            DarkMode.LIGHT -> R.id.darkLightButton
            DarkMode.DARK -> R.id.darkDarkButton
        }
        darkModeGroup.check(darkButtonId)
        updatingFromState = false
    }

    private fun CompoundButton.onChange(action: (Boolean) -> Unit) {
        setOnCheckedChangeListener { _, isChecked ->
            if (!updatingFromState) action(isChecked)
        }
    }

    private fun CompoundButton.setCheckedIfDifferent(value: Boolean) {
        if (isChecked != value) {
            isChecked = value
        }
    }

    private fun TextInputEditText.setTextIfDifferent(value: String) {
        if (text?.toString() != value) {
            setText(value)
            setSelection(text?.length ?: 0)
        }
    }
}
