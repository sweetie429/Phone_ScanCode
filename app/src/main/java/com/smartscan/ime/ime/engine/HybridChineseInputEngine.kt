package com.smartscan.ime.ime.engine

import android.content.Context
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import timber.log.Timber

class HybridChineseInputEngine(context: Context) : ChineseInputEngine {
    private val appContext = context.applicationContext
    private val localEngine = LocalPinyinInputEngine()
    private val rimeInitExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "smartscan-rime-init").apply { isDaemon = true }
    }
    @Volatile
    private var rimeEngine: RimeChineseInputEngine? = null
    private var activeEngine: ChineseInputEngine = localEngine
    private var replayText = ""

    override val name: String
        get() = activeEngine.name

    override val available: Boolean = true

    init {
        rimeInitExecutor.execute {
            runCatching { RimeChineseInputEngine(appContext) }
                .onSuccess { engine ->
                    if (engine.available) {
                        rimeEngine = engine
                        Timber.i("Rime engine is ready")
                    }
                }
                .onFailure { error -> Timber.w(error, "Unable to create Rime engine") }
            rimeInitExecutor.shutdown()
        }
    }

    override fun inputLetter(letter: Char): ChineseInputState {
        if (letter !in 'a'..'z') return currentState()
        promoteRimeEngineIfIdle()
        replayText += letter
        return callActiveEngine { inputLetter(letter) }
    }

    override fun backspace(): ChineseInputState {
        if (replayText.isNotEmpty()) {
            replayText = replayText.dropLast(1)
        }
        return callActiveEngine { backspace() }
    }

    override fun selectCandidate(index: Int): ChineseInputState {
        val state = callActiveEngine { selectCandidate(index) }
        if (state.committedText.isNotBlank()) {
            replayText = ""
        }
        return state
    }

    override fun reset(): ChineseInputState {
        replayText = ""
        promoteRimeEngineIfIdle()
        return callActiveEngine { reset() }
    }

    override fun currentState(): ChineseInputState {
        return activeEngine.currentState()
    }

    private fun callActiveEngine(action: ChineseInputEngine.() -> ChineseInputState): ChineseInputState {
        return runCatching { activeEngine.action() }
            .getOrElse { error ->
                Timber.w(error, "Chinese engine %s failed, switching to local engine", activeEngine.name)
                switchToLocalEngine()
            }
    }

    private fun promoteRimeEngineIfIdle() {
        val readyRime = rimeEngine
        if (readyRime?.available == true && replayText.isBlank() && activeEngine !== readyRime) {
            activeEngine = readyRime
        }
    }

    private fun switchToLocalEngine(): ChineseInputState {
        activeEngine = localEngine
        localEngine.reset()
        replayText.forEach { letter ->
            localEngine.inputLetter(letter)
        }
        return localEngine.currentState()
    }
}
