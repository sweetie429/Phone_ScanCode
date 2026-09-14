package com.smartscan.ime.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinyinEngineTest {
    @Test
    fun keyboardStartsInChineseMode() {
        assertEquals(InputLanguage.CHINESE, KeyboardController().state.value.inputLanguage)
    }

    @Test
    fun phraseCandidatesPreferChineseWords() {
        assertEquals("你好", PinyinEngine.candidates("nihao").first())
        assertTrue(PinyinEngine.candidates("zhongwen").contains("中文"))
        assertTrue(PinyinEngine.candidates("rongqima").contains("容器码"))
        assertTrue(PinyinEngine.candidates("ceshi").contains("测试"))
        assertTrue(PinyinEngine.candidates("xiaomi").contains("小米"))
    }

    @Test
    fun segmentedCandidatesBuildCommonChineseText() {
        assertTrue(PinyinEngine.candidates("wuliao").contains("物料"))
        assertTrue(PinyinEngine.candidates("shuliang").contains("数量"))
    }

    @Test
    fun prefixCandidatesSuggestCommonWordsBeforeTypingFullPinyin() {
        assertTrue(PinyinEngine.candidates("zhongw").contains("中文"))
        assertTrue(PinyinEngine.candidates("shuruf").contains("输入法"))
        assertTrue(PinyinEngine.candidates("tuopanh").contains("托盘号"))
    }

    @Test
    fun initialCandidatesSupportFastWarehouseInput() {
        assertTrue(PinyinEngine.candidates("rqm").contains("容器码"))
        assertTrue(PinyinEngine.candidates("wlbh").contains("物料编号"))
        assertTrue(PinyinEngine.candidates("qywx").contains("企业微信"))
    }
}
