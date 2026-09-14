package com.smartscan.ime.util

import com.smartscan.ime.model.ScanSettings
import timber.log.Timber

class ScanResultProcessor {
    private var lastCoreText: String? = null
    private var lastAcceptedAt: Long = 0L

    fun process(
        rawText: String,
        settings: ScanSettings,
        now: Long = System.currentTimeMillis(),
        rememberAccepted: Boolean = true
    ): ProcessedScan? {
        var text = rawText

        if (settings.trimSpace) {
            text = text.trim()
        }

        if (settings.regexReplaceEnabled && settings.regexPattern.isNotBlank()) {
            text = try {
                Regex(settings.regexPattern).replace(text, settings.regexReplacement)
            } catch (error: IllegalArgumentException) {
                Timber.w(error, "Invalid scan regex pattern")
                text
            }
        }

        text = when {
            settings.uppercase -> text.uppercase()
            settings.lowercase -> text.lowercase()
            else -> text
        }

        if (settings.minLength > 0 && text.length < settings.minLength) {
            return null
        }

        if (settings.maxLength > 0 && text.length > settings.maxLength) {
            return null
        }

        if (
            settings.duplicateFilter &&
            lastCoreText == text &&
            now - lastAcceptedAt < settings.scanDelayMs.coerceAtLeast(1L)
        ) {
            return null
        }

        if (rememberAccepted) {
            remember(text, now)
        }

        return ProcessedScan(
            committedText = settings.prefix + text + settings.suffix,
            coreText = text
        )
    }

    fun remember(coreText: String, timestamp: Long = System.currentTimeMillis()) {
        lastCoreText = coreText
        lastAcceptedAt = timestamp
    }
}

data class ProcessedScan(
    val committedText: String,
    val coreText: String
)
