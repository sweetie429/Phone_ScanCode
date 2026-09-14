package com.smartscan.ime.ime.engine

import android.content.Context
import java.io.File
import mobilebridge.MobileResponse
import mobilebridge.Mobilebridge
import mobilebridge.Session
import mobilebridge.StringList
import timber.log.Timber

class RimeChineseInputEngine(context: Context) : ChineseInputEngine {
    override val name: String = "Rime"

    private val dataDir = File(context.getExternalFilesDir(null) ?: context.filesDir, RIME_DATA_DIR_NAME).apply {
        mkdirs()
    }
    private var session: Session? = null
    private var lastState = ChineseInputState(engineName = name)
    private var initError: Throwable? = null

    override val available: Boolean
        get() = session != null

    init {
        runCatching {
            Mobilebridge.setDebugLoggingEnabled(false)
            Mobilebridge.setAndroidDataDir(dataDir.absolutePath)
            val created = Mobilebridge.newSession(Mobilebridge.GUIDRime)
            val initResponse = created.init()
            check(initResponse.success) { initResponse.error.ifBlank { "Rime init failed" } }
            val activateResponse = created.activate()
            check(activateResponse.success) { activateResponse.error.ifBlank { "Rime activate failed" } }
            session = created
            lastState = activateResponse.toChineseState()
            Timber.i("Rime input engine initialized: %s", dataDir.absolutePath)
        }.onFailure { error ->
            initError = error
            runCatching { session?.close() }
            session = null
            Timber.w(error, "Rime input engine is unavailable")
        }
    }

    override fun inputLetter(letter: Char): ChineseInputState {
        requireAvailable()
        if (letter !in 'a'..'z') return lastState
        return applyResponse(activeSession().keyDown(letter.code.toLong(), letter.code.toLong()))
    }

    override fun backspace(): ChineseInputState {
        requireAvailable()
        return applyResponse(activeSession().keyDown(VK_BACK.toLong(), 0L))
    }

    override fun selectCandidate(index: Int): ChineseInputState {
        requireAvailable()
        return applyResponse(activeSession().selectCandidate(index.toLong()))
    }

    override fun reset(): ChineseInputState {
        requireAvailable()
        return applyResponse(activeSession().keyDown(VK_ESCAPE.toLong(), 0L))
    }

    override fun currentState(): ChineseInputState {
        return lastState
    }

    private fun applyResponse(response: MobileResponse?): ChineseInputState {
        val state = response.toChineseState()
        if (!state.hasComposition && state.committedText.isBlank() && response?.success != true) {
            error(response?.error.orEmpty().ifBlank { "Rime returned unsuccessful response" })
        }
        lastState = state
        return state
    }

    private fun activeSession(): Session {
        return session ?: error(initError?.message ?: "Rime session is not initialized")
    }

    private fun requireAvailable() {
        if (!available) {
            error(initError?.message ?: "Rime input engine is unavailable")
        }
    }

    private fun MobileResponse?.toChineseState(): ChineseInputState {
        if (this == null) {
            return ChineseInputState(engineName = name)
        }

        val candidateEntries = candidateEntries.toKotlinList().mapNotNull { value ->
            val parts = value.split('\t')
            val text = parts.getOrNull(0).orEmpty()
            if (text.isBlank()) {
                null
            } else {
                ChineseCandidate(
                    text = text,
                    comment = parts.getOrNull(1).orEmpty(),
                    commitText = text
                )
            }
        }
        val plainCandidates = candidateList.toKotlinList().map { value ->
            ChineseCandidate(text = value, commitText = value)
        }

        return ChineseInputState(
            composingText = compositionString.orEmpty(),
            candidates = candidateEntries.ifEmpty { plainCandidates }.take(MAX_CANDIDATES),
            committedText = commitString.orEmpty(),
            engineName = name
        )
    }

    private fun StringList?.toKotlinList(): List<String> {
        if (this == null) return emptyList()
        return (0 until len()).map { index -> get(index) }
    }

    private companion object {
        const val RIME_DATA_DIR_NAME = "rime"
        const val MAX_CANDIDATES = 12
        const val VK_BACK = 0x08
        const val VK_ESCAPE = 0x1B
    }
}
