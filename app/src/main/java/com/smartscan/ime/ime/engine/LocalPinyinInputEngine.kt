package com.smartscan.ime.ime.engine

import com.smartscan.ime.ime.PinyinEngine

class LocalPinyinInputEngine : ChineseInputEngine {
    private var input = ""
    private var candidates = emptyList<ChineseCandidate>()

    override val name: String = "Smart Local Pinyin"
    override val available: Boolean = true

    override fun inputLetter(letter: Char): ChineseInputState {
        if (letter in 'a'..'z') {
            input += letter
            candidates = buildCandidates(input)
        }
        return currentState()
    }

    override fun backspace(): ChineseInputState {
        if (input.isNotEmpty()) {
            input = input.dropLast(1)
            candidates = buildCandidates(input)
        }
        return currentState()
    }

    override fun selectCandidate(index: Int): ChineseInputState {
        val candidate = candidates.getOrNull(index)?.commitText ?: input
        input = ""
        candidates = emptyList()
        return ChineseInputState(
            committedText = candidate,
            engineName = name
        )
    }

    override fun reset(): ChineseInputState {
        input = ""
        candidates = emptyList()
        return currentState()
    }

    override fun currentState(): ChineseInputState {
        return ChineseInputState(
            composingText = input,
            candidates = candidates,
            engineName = name
        )
    }

    private fun buildCandidates(value: String): List<ChineseCandidate> {
        return PinyinEngine.candidates(value).map { candidate ->
            ChineseCandidate(text = candidate, commitText = candidate)
        }
    }
}
