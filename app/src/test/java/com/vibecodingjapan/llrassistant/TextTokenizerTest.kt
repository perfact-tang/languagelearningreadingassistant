package com.vibecodingjapan.llrassistant

import com.vibecodingjapan.llrassistant.data.model.SessionPage
import com.vibecodingjapan.llrassistant.data.model.SortDirection
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.VocabFilter
import com.vibecodingjapan.llrassistant.data.model.VocabSortField
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.data.model.WordVisualState
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextTokenizerTest {

    @Test
    fun normalizeWordKey_english_handlesPunctuationAndCase() {
        assertEquals("ephemeral", TextTokenizer.normalizeWordKey("“Ephemeral,”", StudyLanguage.ENGLISH))
        assertEquals("don't", TextTokenizer.normalizeWordKey("Don’t", StudyLanguage.ENGLISH))
        assertEquals("well-known", TextTokenizer.normalizeWordKey("Well-Known!", StudyLanguage.ENGLISH))
        assertEquals("", TextTokenizer.normalizeWordKey("...", StudyLanguage.ENGLISH))
    }

    @Test
    fun normalizeWordKey_japanese_preservesKanjiKanaAndStripsPunctuation() {
        assertEquals("図書館", TextTokenizer.normalizeWordKey("「図書館」", StudyLanguage.JAPANESE))
        assertEquals("コーヒー", TextTokenizer.normalizeWordKey("コーヒー、", StudyLanguage.JAPANESE))
        assertEquals("静かな", TextTokenizer.normalizeWordKey("静かな。", StudyLanguage.JAPANESE))
        assertEquals("", TextTokenizer.normalizeWordKey("。！？", StudyLanguage.JAPANESE))
        assertEquals("", TextTokenizer.normalizeWordKey("123", StudyLanguage.JAPANESE))
    }

    @Test
    fun tokenizePageText_english_splitsWordsAndPunctuationWithContext() {
        val sample = "Reading builds resilience. Well-known authors don't fear revisions!\n\nSecond paragraph."
        val paragraphs = TextTokenizer.tokenizePageText(0, sample, StudyLanguage.ENGLISH)

        assertEquals(2, paragraphs.size)
        val firstWords = paragraphs[0].filter { it.isWord }
        assertEquals(
            listOf("reading", "builds", "resilience", "well-known", "authors", "don't", "fear", "revisions"),
            firstWords.map { it.wordKey }
        )

        val resilienceToken = firstWords.first { it.wordKey == "resilience" }
        assertTrue(resilienceToken.sentenceContext.contains("Reading builds resilience."))

        val punctuation = paragraphs[0].filterNot { it.isWord }
        assertTrue(punctuation.any { it.displayText == "." })
        assertTrue(punctuation.any { it.displayText == "!" })
    }

    @Test
    fun tokenizePageText_japanese_splitsSpacedWordsAndExtractsCompactContext() {
        val sample = "静かな 朝 に 図書館 で 本 を 読む。\n\n新しい 雰囲気 を 感じる！"
        val paragraphs = TextTokenizer.tokenizePageText(0, sample, StudyLanguage.JAPANESE)

        assertEquals(2, paragraphs.size)
        val firstWords = paragraphs[0].filter { it.isWord }
        assertEquals(
            listOf("静かな", "朝", "に", "図書館", "で", "本", "を", "読む"),
            firstWords.map { it.wordKey }
        )

        val libraryToken = firstWords.first { it.wordKey == "図書館" }
        assertEquals("静かな朝に図書館で本を読む。", libraryToken.sentenceContext)

        val punctuation = paragraphs[0].filterNot { it.isWord }
        assertTrue(punctuation.any { it.displayText == "。" })
    }

    @Test
    fun computeWordVisualState_matchesFourStateSpec() {
        val previouslyMarked = setOf("ephemeral", "ubiquitous")
        val selectedNow = setOf("resilience", "ephemeral")

        assertEquals(
            WordVisualState.DEFAULT_GRAY,
            TextTokenizer.computeWordVisualState("mountain", selectedNow, previouslyMarked)
        )
        assertEquals(
            WordVisualState.NEW_GREEN,
            TextTokenizer.computeWordVisualState("resilience", selectedNow, previouslyMarked)
        )
        assertEquals(
            WordVisualState.PREVIOUSLY_MARKED_PURPLE,
            TextTokenizer.computeWordVisualState("ubiquitous", selectedNow, previouslyMarked)
        )
        assertEquals(
            WordVisualState.REMARKED_RED,
            TextTokenizer.computeWordVisualState("ephemeral", selectedNow, previouslyMarked)
        )
    }

    @Test
    fun extractUniqueWordKeys_supportsBothLanguagesIndependently() {
        val enPages = listOf(
            SessionPage(0, "", "", "Apple banana apple."),
            SessionPage(1, "", "", "Banana cherry!")
        )
        assertEquals(setOf("apple", "banana", "cherry"), TextTokenizer.extractUniqueWordKeys(enPages, StudyLanguage.ENGLISH))
        assertEquals(5, TextTokenizer.countTotalWords(enPages, StudyLanguage.ENGLISH))

        val jaPages = listOf(
            SessionPage(0, "", "", "図書館 で 本 を 読む。"),
            SessionPage(1, "", "", "図書館 の 雰囲気。")
        )
        assertEquals(setOf("図書館", "で", "本", "を", "読む", "の", "雰囲気"), TextTokenizer.extractUniqueWordKeys(jaPages, StudyLanguage.JAPANESE))
        assertEquals(8, TextTokenizer.countTotalWords(jaPages, StudyLanguage.JAPANESE))
    }

    @Test
    fun filterAndSortVocabulary_sortsByMarkCountAndAppearanceCountAscDesc() {
        val list = listOf(
            VocabWord(wordKey = "alpha", word = "alpha", chineseMeaning = "阿尔法", markCount = 1, appearanceCount = 5, lastMarkedAt = 100L),
            VocabWord(wordKey = "beta", word = "beta", chineseMeaning = "贝塔", markCount = 4, appearanceCount = 4, lastMarkedAt = 200L),
            VocabWord(wordKey = "gamma", word = "gamma", chineseMeaning = "伽马", markCount = 2, appearanceCount = 9, lastMarkedAt = 300L)
        )

        val byMarkDesc = TextTokenizer.filterAndSortVocabulary(
            list, "", VocabFilter.ALL, VocabSortField.MARK_COUNT, SortDirection.DESC
        )
        assertEquals(listOf("beta", "gamma", "alpha"), byMarkDesc.map { it.wordKey })

        val byMarkAsc = TextTokenizer.filterAndSortVocabulary(
            list, "", VocabFilter.ALL, VocabSortField.MARK_COUNT, SortDirection.ASC
        )
        assertEquals(listOf("alpha", "gamma", "beta"), byMarkAsc.map { it.wordKey })

        val byAppearDesc = TextTokenizer.filterAndSortVocabulary(
            list, "", VocabFilter.ALL, VocabSortField.APPEARANCE_COUNT, SortDirection.DESC
        )
        assertEquals(listOf("gamma", "alpha", "beta"), byAppearDesc.map { it.wordKey })

        val byAppearAsc = TextTokenizer.filterAndSortVocabulary(
            list, "", VocabFilter.ALL, VocabSortField.APPEARANCE_COUNT, SortDirection.ASC
        )
        assertEquals(listOf("beta", "alpha", "gamma"), byAppearAsc.map { it.wordKey })

        val repeatedOnly = TextTokenizer.filterAndSortVocabulary(
            list, "", VocabFilter.REPEATED, VocabSortField.MARK_COUNT, SortDirection.DESC
        )
        assertEquals(listOf("beta", "gamma"), repeatedOnly.map { it.wordKey })
        assertFalse(repeatedOnly.any { it.wordKey == "alpha" })
    }

    @Test
    fun filterAndSortVocabulary_tiesReverseDeterministicallyAndJapaneseSortsByKana() {
        val sameBatchWords = listOf(
            VocabWord(wordKey = "cherry", word = "cherry", markCount = 1, appearanceCount = 1, lastMarkedAt = 1000L),
            VocabWord(wordKey = "apple", word = "apple", markCount = 1, appearanceCount = 1, lastMarkedAt = 1000L),
            VocabWord(wordKey = "banana", word = "banana", markCount = 1, appearanceCount = 1, lastMarkedAt = 1000L)
        )
        val asc = TextTokenizer.filterAndSortVocabulary(
            sameBatchWords, "", VocabFilter.ALL, VocabSortField.MARK_COUNT, SortDirection.ASC
        )
        val desc = TextTokenizer.filterAndSortVocabulary(
            sameBatchWords, "", VocabFilter.ALL, VocabSortField.MARK_COUNT, SortDirection.DESC
        )
        assertEquals(listOf("apple", "banana", "cherry"), asc.map { it.wordKey })
        assertEquals(listOf("cherry", "banana", "apple"), desc.map { it.wordKey })

        val jaWords = listOf(
            VocabWord(wordKey = "雰囲気", word = "雰囲気", phonetic = "ふんいき [fun'iki]", language = StudyLanguage.JAPANESE),
            VocabWord(wordKey = "朝", word = "朝", phonetic = "あさ [asa]", language = StudyLanguage.JAPANESE),
            VocabWord(wordKey = "図書館", word = "図書館", phonetic = "としょかん [toshokan]", language = StudyLanguage.JAPANESE)
        )
        val jaAsc = TextTokenizer.filterAndSortVocabulary(
            jaWords, "", VocabFilter.ALL, VocabSortField.ALPHABETICAL, SortDirection.ASC
        )
        assertEquals(listOf("朝", "図書館", "雰囲気"), jaAsc.map { it.wordKey })
    }
}
