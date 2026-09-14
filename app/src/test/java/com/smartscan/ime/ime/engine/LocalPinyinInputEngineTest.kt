package com.smartscan.ime.ime.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPinyinInputEngineTest {
    @Test
    fun inputLetterUpdatesCompositionAndCandidates() {
        val engine = LocalPinyinInputEngine()

        "nihao".forEach { engine.inputLetter(it) }
        val state = engine.currentState()

        assertEquals("nihao", state.composingText)
        assertEquals("你好", state.candidates.first().text)
    }

    @Test
    fun selectCandidateCommitsAndClearsComposition() {
        val engine = LocalPinyinInputEngine()

        "rqm".forEach { engine.inputLetter(it) }
        val selected = engine.selectCandidate(0)
        val afterCommit = engine.currentState()

        assertEquals("容器码", selected.committedText)
        assertTrue(afterCommit.composingText.isBlank())
        assertTrue(afterCommit.candidates.isEmpty())
    }

    @Test
    fun backspaceKeepsStateConsistent() {
        val engine = LocalPinyinInputEngine()

        "ceshi".forEach { engine.inputLetter(it) }
        val state = engine.backspace()

        assertEquals("cesh", state.composingText)
        assertTrue(state.candidates.isNotEmpty())
    }
}
