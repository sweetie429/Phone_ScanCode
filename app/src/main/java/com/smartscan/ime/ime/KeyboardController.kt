package com.smartscan.ime.ime

import androidx.annotation.DrawableRes
import com.smartscan.ime.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class KeyboardController {
    private val mutableState = MutableStateFlow(KeyboardState())
    val state: StateFlow<KeyboardState> = mutableState

    fun handle(key: KeySpec): KeyboardCommand? {
        return when (key.action) {
            KeyAction.TEXT -> KeyboardCommand.Commit(key.output)
            KeyAction.SPACE -> KeyboardCommand.Commit(" ")
            KeyAction.BACKSPACE -> KeyboardCommand.Backspace
            KeyAction.ENTER -> KeyboardCommand.Enter
            KeyAction.SHIFT -> {
                mutableState.update { it.copy(shifted = !it.shifted) }
                null
            }
            KeyAction.MODE_LETTERS -> {
                mutableState.update { it.copy(mode = KeyboardMode.LETTERS) }
                null
            }
            KeyAction.MODE_NUMBERS -> {
                mutableState.update { it.copy(mode = KeyboardMode.NUMBERS) }
                null
            }
            KeyAction.MODE_SYMBOLS -> {
                mutableState.update { it.copy(mode = KeyboardMode.SYMBOLS) }
                null
            }
            KeyAction.TOGGLE_CHINESE -> {
                mutableState.update {
                    it.copy(
                        mode = KeyboardMode.LETTERS,
                        shifted = false,
                        inputLanguage = it.inputLanguage.next()
                    )
                }
                KeyboardCommand.LanguageModeChanged
            }
            KeyAction.HEIGHT -> {
                mutableState.update { it.copy(heightLevel = it.heightLevel.next()) }
                null
            }
            KeyAction.LANGUAGE -> KeyboardCommand.Language
            KeyAction.SETTINGS -> KeyboardCommand.Settings
            KeyAction.SCAN -> KeyboardCommand.Scan
        }
    }

    fun rows(state: KeyboardState): List<List<KeySpec>> {
        return when (state.mode) {
            KeyboardMode.LETTERS -> letterRows(state)
            KeyboardMode.NUMBERS -> numberRows(state)
            KeyboardMode.SYMBOLS -> symbolRows(state)
        }
    }

    private fun letterRows(state: KeyboardState): List<List<KeySpec>> {
        fun letters(values: String): List<KeySpec> = values.map { char ->
            val text = if (state.shifted) char.uppercaseChar().toString() else char.toString()
            KeySpec(label = text, output = text)
        }

        return listOf(
            utilityRow(state),
            letters("qwertyuiop"),
            letters("asdfghjkl"),
            listOf(KeySpec("Shift", action = KeyAction.SHIFT, weight = 1.4f)) +
                letters("zxcvbnm") +
                KeySpec("", action = KeyAction.BACKSPACE, iconRes = R.drawable.ic_backspace_24, weight = 1.4f),
            listOf(
                KeySpec("123", action = KeyAction.MODE_NUMBERS, weight = 1.15f),
                KeySpec("Space", action = KeyAction.SPACE, weight = 4.25f),
                KeySpec("Enter", action = KeyAction.ENTER, weight = 1.45f),
                KeySpec("", action = KeyAction.SCAN, iconRes = R.drawable.ic_camera_24, weight = 2.35f)
            )
        )
    }

    private fun numberRows(state: KeyboardState): List<List<KeySpec>> = listOf(
        utilityRow(state),
        "1234567890".map { KeySpec(label = it.toString(), output = it.toString()) },
        "-/:;()&@\"".map { KeySpec(label = it.toString(), output = it.toString()) },
        listOf(
            KeySpec("#+=", action = KeyAction.MODE_SYMBOLS, weight = 1.4f),
            KeySpec(".", output = "."),
            KeySpec(",", output = ","),
            KeySpec("?", output = "?"),
            KeySpec("!", output = "!"),
            KeySpec("'", output = "'"),
            KeySpec("", action = KeyAction.BACKSPACE, iconRes = R.drawable.ic_backspace_24, weight = 1.4f)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_LETTERS, weight = 1.15f),
            KeySpec("Space", action = KeyAction.SPACE, weight = 4.25f),
            KeySpec("Enter", action = KeyAction.ENTER, weight = 1.45f),
            KeySpec("", action = KeyAction.SCAN, iconRes = R.drawable.ic_camera_24, weight = 2.35f)
        )
    )

    private fun symbolRows(state: KeyboardState): List<List<KeySpec>> = listOf(
        utilityRow(state),
        "[]{}#%^*+=".map { KeySpec(label = it.toString(), output = it.toString()) },
        "_\\|~<>$`".map { KeySpec(label = it.toString(), output = it.toString()) },
        listOf(
            KeySpec("123", action = KeyAction.MODE_NUMBERS, weight = 1.4f),
            KeySpec(".", output = "."),
            KeySpec(",", output = ","),
            KeySpec("?", output = "?"),
            KeySpec("!", output = "!"),
            KeySpec(";", output = ";"),
            KeySpec("", action = KeyAction.BACKSPACE, iconRes = R.drawable.ic_backspace_24, weight = 1.4f)
        ),
        listOf(
            KeySpec("ABC", action = KeyAction.MODE_LETTERS, weight = 1.15f),
            KeySpec("Space", action = KeyAction.SPACE, weight = 4.25f),
            KeySpec("Enter", action = KeyAction.ENTER, weight = 1.45f),
            KeySpec("", action = KeyAction.SCAN, iconRes = R.drawable.ic_camera_24, weight = 2.35f)
        )
    )

    private fun utilityRow(state: KeyboardState): List<KeySpec> = listOf(
        KeySpec(state.inputLanguage.toggleLabel, action = KeyAction.TOGGLE_CHINESE, weight = 1f),
        KeySpec("Lang", action = KeyAction.LANGUAGE, weight = 1.55f),
        KeySpec(state.heightLevel.label, action = KeyAction.HEIGHT, weight = 1f),
        KeySpec("", action = KeyAction.SETTINGS, iconRes = R.drawable.ic_settings_24, weight = 1f)
    )
}

data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.LETTERS,
    val shifted: Boolean = false,
    val inputLanguage: InputLanguage = InputLanguage.CHINESE,
    val heightLevel: KeyboardHeightLevel = KeyboardHeightLevel.NORMAL
)

data class KeySpec(
    val label: String,
    val output: String = label,
    val action: KeyAction = KeyAction.TEXT,
    val weight: Float = 1f,
    @param:DrawableRes val iconRes: Int? = null
)

enum class KeyboardMode {
    LETTERS,
    NUMBERS,
    SYMBOLS
}

enum class InputLanguage(val toggleLabel: String) {
    ENGLISH("EN"),
    CHINESE("中");

    fun next(): InputLanguage = when (this) {
        ENGLISH -> CHINESE
        CHINESE -> ENGLISH
    }
}

enum class KeyboardHeightLevel(val label: String, val rowHeightDp: Int, val candidateHeightDp: Int) {
    COMPACT("低", 42, 38),
    NORMAL("中", 48, 42),
    TALL("高", 56, 48);

    fun next(): KeyboardHeightLevel = when (this) {
        COMPACT -> NORMAL
        NORMAL -> TALL
        TALL -> COMPACT
    }
}

enum class KeyAction {
    TEXT,
    SPACE,
    BACKSPACE,
    ENTER,
    SHIFT,
    MODE_LETTERS,
    MODE_NUMBERS,
    MODE_SYMBOLS,
    TOGGLE_CHINESE,
    HEIGHT,
    LANGUAGE,
    SETTINGS,
    SCAN
}

sealed interface KeyboardCommand {
    data class Commit(val text: String) : KeyboardCommand
    data object Backspace : KeyboardCommand
    data object Enter : KeyboardCommand
    data object Language : KeyboardCommand
    data object LanguageModeChanged : KeyboardCommand
    data object Settings : KeyboardCommand
    data object Scan : KeyboardCommand
}
