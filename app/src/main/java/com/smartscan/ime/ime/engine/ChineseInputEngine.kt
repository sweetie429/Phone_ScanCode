package com.smartscan.ime.ime.engine

data class ChineseCandidate(
    val text: String,
    val comment: String = "",
    val commitText: String = text
)

data class ChineseInputState(
    val composingText: String = "",
    val candidates: List<ChineseCandidate> = emptyList(),
    val committedText: String = "",
    val engineName: String = ""
) {
    val hasComposition: Boolean
        get() = composingText.isNotBlank() || candidates.isNotEmpty()
}

interface ChineseInputEngine {
    val name: String
    val available: Boolean
    fun inputLetter(letter: Char): ChineseInputState
    fun backspace(): ChineseInputState
    fun selectCandidate(index: Int): ChineseInputState
    fun reset(): ChineseInputState
    fun currentState(): ChineseInputState
}
