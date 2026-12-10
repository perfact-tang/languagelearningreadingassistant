package com.vibecodingjapan.llrassistant.data.util

import com.vibecodingjapan.llrassistant.data.model.SessionPage
import com.vibecodingjapan.llrassistant.data.model.SortDirection
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.VocabFilter
import com.vibecodingjapan.llrassistant.data.model.VocabSortField
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.data.model.WordToken
import com.vibecodingjapan.llrassistant.data.model.WordVisualState

object TextTokenizer {

    // English: words (including internal apostrophes or hyphens) OR non-whitespace punctuation/numbers
    private val EN_TOKEN_REGEX = Regex(
        """[A-Za-z]+(?:['’\-][A-Za-z]+)*|[^\sA-Za-z]+"""
    )
    private val EN_WORD_REGEX = Regex("""^[A-Za-z]+(?:['’\-][A-Za-z]+)*$""")

    // Japanese: matches Japanese word runs (Kanji/Hiragana/Katakana/iteration/prolonged mark) or Latin word runs,
    // separating out punctuation and digits. Because our Japanese OCR prompt inserts spaces between lexical words,
    // splitting on whitespace first and then separating edge punctuation yields crisp clickable word chips.
    private val JA_CHUNK_REGEX = Regex(
        """[\u3040-\u309F\u30A0-\u30FF\u3400-\u4DBF\u4E00-\u9FFF\uF900-\uFAFF々〆ヵヶー]+|[A-Za-z0-9]+(?:['’\-][A-Za-z0-9]+)*|[^\s\u3040-\u309F\u30A0-\u30FF\u3400-\u4DBF\u4E00-\u9FFF\uF900-\uFAFF々〆ヵヶーA-Za-z0-9]+"""
    )
    private val JA_WORD_REGEX = Regex(
        """^[\u3040-\u309F\u30A0-\u30FF\u3400-\u4DBF\u4E00-\u9FFF\uF900-\uFAFF々〆ヵヶーA-Za-z0-9]+(?:['’\-][A-Za-z0-9]+)*$"""
    )
    private val JA_HAS_LETTER_OR_KANA = Regex(
        """[\u3040-\u309F\u30A0-\u30FF\u3400-\u4DBF\u4E00-\u9FFF\uF900-\uFAFF々〆ヵヶA-Za-z]"""
    )

    private val SENTENCE_SPLIT_REGEX = Regex("""(?<=[.!?。！？])\s*""")

    /**
     * Normalizes a word into a consistent Firestore-safe document ID key for the given study language.
     */
    fun normalizeWordKey(raw: String, language: StudyLanguage = StudyLanguage.ENGLISH): String {
        return when (language) {
            StudyLanguage.ENGLISH -> {
                raw
                    .replace('’', '\'')
                    .replace('‘', '\'')
                    .replace('—', '-')
                    .replace('–', '-')
                    .lowercase()
                    .filter { it in 'a'..'z' || it in '0'..'9' || it == '\'' || it == '-' }
                    .trim('\'', '-')
                    .take(64)
            }

            StudyLanguage.JAPANESE -> {
                val cleaned = raw
                    .replace("/", "")
                    .replace("\\", "")
                    .replace("\u3000", "")
                    .trim()
                    .trim(
                        '。', '、', '！', '？', '「', '」', '『', '』', '（', '）', '・', '…',
                        '.', ',', '!', '?', '"', '\'', '(', ')', '[', ']', ':', ';', '—', '–'
                    )
                if (cleaned.isEmpty() || cleaned == "." || cleaned == ".." || cleaned.startsWith("__")) {
                    ""
                } else if (!JA_HAS_LETTER_OR_KANA.containsMatchIn(cleaned)) {
                    ""
                } else {
                    cleaned.take(64)
                }
            }
        }
    }

    /**
     * Tokenizes one page of extracted text into paragraphs of clickable WordTokens.
     */
    fun tokenizePageText(
        pageIndex: Int,
        text: String,
        language: StudyLanguage = StudyLanguage.ENGLISH
    ): List<List<WordToken>> {
        if (text.isBlank()) return emptyList()

        val paragraphs = text
            .replace("\r\n", "\n")
            .split(Regex("""\n\s*\n+|\n"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return when (language) {
            StudyLanguage.ENGLISH -> tokenizeEnglishParagraphs(pageIndex, paragraphs)
            StudyLanguage.JAPANESE -> tokenizeJapaneseParagraphs(pageIndex, paragraphs)
        }
    }

    private fun tokenizeEnglishParagraphs(
        pageIndex: Int,
        paragraphs: List<String>
    ): List<List<WordToken>> {
        val result = mutableListOf<List<WordToken>>()

        paragraphs.forEachIndexed { paragraphIndex, paragraph ->
            val sentences = paragraph.split(SENTENCE_SPLIT_REGEX).filter { it.isNotBlank() }
            val paragraphTokens = mutableListOf<WordToken>()
            var tokenIndex = 0

            for (match in EN_TOKEN_REGEX.findAll(paragraph)) {
                val raw = match.value
                val isEnglishWord = EN_WORD_REGEX.matches(raw)
                val wordKey = if (isEnglishWord) normalizeWordKey(raw, StudyLanguage.ENGLISH) else ""
                val validWord = isEnglishWord && wordKey.isNotEmpty()

                val sentenceContext = if (validWord) {
                    findContainingSentence(paragraph, match.range.first, sentences)
                } else {
                    ""
                }

                paragraphTokens.add(
                    WordToken(
                        id = "p${pageIndex}_par${paragraphIndex}_t${tokenIndex++}",
                        displayText = raw,
                        isWord = validWord,
                        wordKey = wordKey,
                        pageIndex = pageIndex,
                        paragraphIndex = paragraphIndex,
                        sentenceContext = sentenceContext.take(260)
                    )
                )
            }

            if (paragraphTokens.isNotEmpty()) {
                result.add(paragraphTokens)
            }
        }

        return result
    }

    private fun tokenizeJapaneseParagraphs(
        pageIndex: Int,
        paragraphs: List<String>
    ): List<List<WordToken>> {
        val result = mutableListOf<List<WordToken>>()

        paragraphs.forEachIndexed { paragraphIndex, paragraph ->
            // Clean compact version for natural Japanese sentence context display (no artificial spaces)
            val compactParagraph = paragraph.replace(Regex("""\s+"""), "")
            val compactSentences = compactParagraph.split(SENTENCE_SPLIT_REGEX).filter { it.isNotBlank() }
            val paragraphTokens = mutableListOf<WordToken>()
            var tokenIndex = 0
            var compactCursor = 0

            val spacedParts = paragraph.split(Regex("""[\s\u3000]+""")).filter { it.isNotEmpty() }
            for (part in spacedParts) {
                for (match in JA_CHUNK_REGEX.findAll(part)) {
                    val raw = match.value
                    val subPieces = if (raw.length > 12 && JA_WORD_REGEX.matches(raw)) {
                        splitLongJapaneseRun(raw)
                    } else {
                        listOf(raw)
                    }

                    for (piece in subPieces) {
                        val isJaWord = JA_WORD_REGEX.matches(piece) && JA_HAS_LETTER_OR_KANA.containsMatchIn(piece)
                        val wordKey = if (isJaWord) normalizeWordKey(piece, StudyLanguage.JAPANESE) else ""
                        val validWord = isJaWord && wordKey.isNotEmpty()

                        val foundOffset = compactParagraph.indexOf(piece, startIndex = compactCursor).let {
                            if (it >= 0) it else compactCursor
                        }
                        compactCursor = (foundOffset + piece.length).coerceAtMost(compactParagraph.length)

                        val sentenceContext = if (validWord) {
                            findContainingSentence(compactParagraph, foundOffset, compactSentences)
                        } else {
                            ""
                        }

                        paragraphTokens.add(
                            WordToken(
                                id = "p${pageIndex}_par${paragraphIndex}_t${tokenIndex++}",
                                displayText = piece,
                                isWord = validWord,
                                wordKey = wordKey,
                                pageIndex = pageIndex,
                                paragraphIndex = paragraphIndex,
                                sentenceContext = sentenceContext.take(260)
                            )
                        )
                    }
                }
            }

            if (paragraphTokens.isNotEmpty()) {
                result.add(paragraphTokens)
            }
        }

        return result
    }

    /**
     * Fallback splitter if an unspaced Japanese run is very long: splits on script-type transitions
     * (Kanji+okurigana vs Katakana vs standalone Hiragana).
     */
    private fun splitLongJapaneseRun(text: String): List<String> {
        val regex = Regex("""[\u3400-\u9FFF々]+[\u3040-\u309F]*|[\u30A0-\u30FFー]+|[\u3040-\u309F]+|[A-Za-z0-9]+""")
        return regex.findAll(text).map { it.value }.toList().ifEmpty { listOf(text) }
    }

    private fun findContainingSentence(
        paragraph: String,
        charOffset: Int,
        sentences: List<String>
    ): String {
        var cursor = 0
        for (sentence in sentences) {
            val idx = paragraph.indexOf(sentence, startIndex = cursor)
            if (idx >= 0) {
                val end = idx + sentence.length
                if (charOffset in idx..end) {
                    return sentence.trim()
                }
                cursor = end
            }
        }
        return paragraph.take(240).trim()
    }

    /**
     * Returns all distinct normalized word keys appearing across all pages of a batch.
     */
    fun extractUniqueWordKeys(
        pages: List<SessionPage>,
        language: StudyLanguage = StudyLanguage.ENGLISH
    ): Set<String> {
        val keys = LinkedHashSet<String>()
        pages.forEach { page ->
            val paragraphs = tokenizePageText(page.pageIndex, page.extractedText, language)
            paragraphs.forEach { tokens ->
                tokens.forEach { token ->
                    if (token.isWord && token.wordKey.isNotEmpty()) {
                        keys.add(token.wordKey)
                    }
                }
            }
        }
        return keys
    }

    /**
     * Counts total clickable word tokens across all pages.
     */
    fun countTotalWords(
        pages: List<SessionPage>,
        language: StudyLanguage = StudyLanguage.ENGLISH
    ): Int {
        var count = 0
        pages.forEach { page ->
            val paragraphs = tokenizePageText(page.pageIndex, page.extractedText, language)
            paragraphs.forEach { tokens ->
                count += tokens.count { it.isWord }
            }
        }
        return count
    }

    /**
     * Determines the exact 4-state visual appearance of a word chip on the Reading screen:
     * - Default (unseen & unselected) -> DEFAULT_GRAY
     * - Newly selected -> NEW_GREEN
     * - Previously marked in an earlier batch & not yet selected this batch -> PREVIOUSLY_MARKED_PURPLE
     * - Previously marked in an earlier batch & re-selected in this batch -> REMARKED_RED
     */
    fun computeWordVisualState(
        wordKey: String,
        selectedKeysInCurrentSession: Set<String>,
        previouslyMarkedKeys: Set<String>
    ): WordVisualState {
        val isSelected = wordKey in selectedKeysInCurrentSession
        val wasPreviouslyMarked = wordKey in previouslyMarkedKeys
        return when {
            isSelected && wasPreviouslyMarked -> WordVisualState.REMARKED_RED
            isSelected && !wasPreviouslyMarked -> WordVisualState.NEW_GREEN
            !isSelected && wasPreviouslyMarked -> WordVisualState.PREVIOUSLY_MARKED_PURPLE
            else -> WordVisualState.DEFAULT_GRAY
        }
    }

    /**
     * Filters and sorts vocabulary book entries according to search query, filter, sort field, and direction.
     */
    fun filterAndSortVocabulary(
        words: List<VocabWord>,
        query: String,
        filter: VocabFilter,
        sortField: VocabSortField,
        direction: SortDirection
    ): List<VocabWord> {
        val trimmedQuery = query.trim().lowercase()
        val filtered = words.filter { item ->
            val matchesFilter = when (filter) {
                VocabFilter.ALL -> true
                VocabFilter.REPEATED -> item.markCount >= 2
                VocabFilter.SINGLE -> item.markCount == 1
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                item.word.lowercase().contains(trimmedQuery) ||
                    item.wordKey.lowercase().contains(trimmedQuery) ||
                    item.chineseMeaning.lowercase().contains(trimmedQuery) ||
                    item.phonetic.lowercase().contains(trimmedQuery)
            }
            matchesFilter && matchesQuery
        }

        val comparator = when (sortField) {
            VocabSortField.MARK_COUNT -> compareBy<VocabWord>(
                { it.markCount },
                { it.appearanceCount },
                { it.lastMarkedAt },
                { it.wordKey.lowercase() }
            )

            VocabSortField.APPEARANCE_COUNT -> compareBy<VocabWord>(
                { it.appearanceCount },
                { it.markCount },
                { it.lastMarkedAt },
                { it.wordKey.lowercase() }
            )

            VocabSortField.RECENT -> compareBy<VocabWord>(
                { it.lastMarkedAt },
                { it.markCount },
                { it.wordKey.lowercase() }
            )

            VocabSortField.ALPHABETICAL -> compareBy<VocabWord>(
                {
                    if (it.language == StudyLanguage.JAPANESE) {
                        it.phonetic.ifBlank { it.wordKey }.lowercase()
                    } else {
                        it.wordKey.lowercase()
                    }
                },
                { it.wordKey.lowercase() }
            )
        }

        return when (direction) {
            SortDirection.ASC -> filtered.sortedWith(comparator)
            SortDirection.DESC -> filtered.sortedWith(comparator.reversed())
        }
    }
}
