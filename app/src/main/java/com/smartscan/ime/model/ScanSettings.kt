package com.smartscan.ime.model

data class ScanSettings(
    val autoEnter: Boolean = true,
    val autoTab: Boolean = false,
    val continuousScan: Boolean = false,
    val beep: Boolean = true,
    val vibrate: Boolean = true,
    val autoCloseScanner: Boolean = true,
    val keepCameraAlive: Boolean = false,
    val prefix: String = "",
    val suffix: String = "",
    val trimSpace: Boolean = true,
    val uppercase: Boolean = false,
    val lowercase: Boolean = false,
    val scanDelayMs: Long = 600L,
    val historyLimit: Int = 300,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val regexReplaceEnabled: Boolean = false,
    val regexPattern: String = "",
    val regexReplacement: String = "",
    val minLength: Int = 0,
    val maxLength: Int = 0,
    val duplicateFilter: Boolean = true
)
