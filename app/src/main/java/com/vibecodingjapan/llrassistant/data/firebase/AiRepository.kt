package com.vibecodingjapan.llrassistant.data.firebase

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.WordDefinition
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class PageOcrResponse(
    val extractedText: String = ""
)

@Serializable
private data class WordLookupResponse(
    val word: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val chineseMeaning: String = "",
    val contextNote: String = ""
)

@Serializable
private data class BatchLookupResponse(
    val items: List<WordLookupResponse> = emptyList()
)

class AiRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val ocrSchema = Schema.obj(
        properties = mapOf(
            "extractedText" to Schema.string(
                "Clean extracted body text in reading order with paragraphs separated by double newlines."
            )
        )
    )

    private val wordLookupSchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string("Clean display form of the clicked word"),
            "phonetic" to Schema.string("Pronunciation guide (IPA for English; Hiragana + Romaji for Japanese)"),
            "partOfSpeech" to Schema.string("Concise part of speech label"),
            "chineseMeaning" to Schema.string("Clear, concise Simplified Chinese definition(s)"),
            "contextNote" to Schema.string("Brief Simplified Chinese explanation in the sentence context")
        )
    )

    private val batchLookupSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = wordLookupSchema,
                description = "Definitions for each requested word"
            )
        )
    )

    private val ocrModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ocrSchema
                temperature = 0.1f
            }
        )
    }

    private val dictionaryModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wordLookupSchema
                temperature = 0.15f
            }
        )
    }

    private val batchDictionaryModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchLookupSchema
                temperature = 0.15f
            }
        )
    }

    /**
     * Extracts text from a photographed page strictly for the user-selected target language
     * (English or Japanese) to minimize token usage and maximize segmentation quality.
     */
    suspend fun extractTextFromPage(
        bitmap: Bitmap,
        pageNumber: Int,
        language: StudyLanguage
    ): String = withContext(Dispatchers.IO) {
        val prompt = when (language) {
            StudyLanguage.ENGLISH -> buildString {
                appendLine("OCR page $pageNumber of an English book/document.")
                appendLine("Rules:")
                appendLine("1. Extract printed English body text in reading order.")
                appendLine("2. Separate paragraphs with \\n\\n and rejoin hyphenated line breaks.")
                appendLine("3. Omit page numbers, headers/footers, and non-English notes.")
                appendLine("4. Plain text only in JSON field 'extractedText'; empty string if none.")
            }

            StudyLanguage.JAPANESE -> buildString {
                appendLine("OCR page $pageNumber of a Japanese book/document (horizontal or vertical layout).")
                appendLine("Rules:")
                appendLine("1. Extract printed Japanese body text in natural reading order.")
                appendLine("2. Omit furigana ruby glosses, page numbers, headers/footers, and non-Japanese commentary.")
                appendLine("3. Insert a single ASCII space between natural Japanese lexical words/morphemes so learners can tap each word (example: 静かな 朝 に 図書館 で 本 を 読む。).")
                appendLine("4. Preserve paragraphs with \\n\\n. Output plain text only in JSON field 'extractedText'; empty string if none.")
            }
        }

        val inputContent = content {
            image(bitmap)
            text(prompt)
        }

        val response = ocrModel.generateContent(inputContent)
        val rawJson = response.text?.trim().orEmpty()
        if (rawJson.isEmpty()) return@withContext ""

        val parsed = runCatching {
            json.decodeFromString<PageOcrResponse>(rawJson)
        }.getOrNull()

        (parsed?.extractedText ?: rawJson)
            .trim()
            .take(14500)
    }

    /**
     * Looks up pronunciation and Simplified Chinese meaning for a clicked word in the given language.
     */
    suspend fun lookupWord(
        displayWord: String,
        wordKey: String,
        sentenceContext: String,
        language: StudyLanguage
    ): WordDefinition = withContext(Dispatchers.IO) {
        val prompt = when (language) {
            StudyLanguage.ENGLISH -> buildString {
                appendLine("English-to-Chinese learner dictionary lookup.")
                appendLine("Word: \"$displayWord\"")
                if (sentenceContext.isNotBlank()) appendLine("Sentence: \"$sentenceContext\"")
                appendLine("Return JSON: word, phonetic (IPA in slashes e.g. /ɪˈfɛm.ər.əl/), partOfSpeech (e.g. n./v./adj./adv.), chineseMeaning (concise Simplified Chinese, max 3 senses), contextNote (1 short Simplified Chinese sentence).")
            }

            StudyLanguage.JAPANESE -> buildString {
                appendLine("Japanese-to-Chinese learner dictionary lookup.")
                appendLine("Word: \"$displayWord\"")
                if (sentenceContext.isNotBlank()) appendLine("Sentence: \"$sentenceContext\"")
                appendLine("Return JSON:")
                appendLine("- word: clean Japanese display/dictionary form")
                appendLine("- phonetic: Hiragana reading + Romaji in brackets, e.g. ふんいき [fun'iki]")
                appendLine("- partOfSpeech: concise Chinese POS tag (e.g. 名 / 动1 / 动2 / 动3 / 形1 / 形2 / 副 / 助)")
                appendLine("- chineseMeaning: clear, concise Simplified Chinese definition(s)")
                appendLine("- contextNote: 1 short Simplified Chinese note explaining meaning/conjugation in this sentence")
            }
        }

        val response = dictionaryModel.generateContent(prompt)
        val rawJson = response.text?.trim().orEmpty()
        val parsed = json.decodeFromString<WordLookupResponse>(rawJson)

        val fallbackPhonetic = if (language == StudyLanguage.ENGLISH) "/$wordKey/" else displayWord

        WordDefinition(
            wordKey = wordKey,
            word = parsed.word.trim().ifEmpty { displayWord }.take(64),
            phonetic = parsed.phonetic.trim().ifEmpty { fallbackPhonetic }.take(80),
            partOfSpeech = parsed.partOfSpeech.trim().take(40),
            chineseMeaning = parsed.chineseMeaning.trim().ifEmpty { "暂无释义" }.take(380),
            contextNote = parsed.contextNote.trim().take(280)
        )
    }

    /**
     * Batch-looks up multiple words that do not yet have cached definitions.
     */
    suspend fun lookupWordsBatch(
        entries: List<Triple<String, String, String>>, // (wordKey, displayWord, sentenceContext)
        language: StudyLanguage
    ): Map<String, WordDefinition> = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext emptyMap()

        val result = mutableMapOf<String, WordDefinition>()
        val langInstruction = when (language) {
            StudyLanguage.ENGLISH ->
                "English-to-Chinese dictionary batch lookup. Return IPA phonetic, partOfSpeech (n./v./adj.), Simplified Chinese chineseMeaning, and short Chinese contextNote."

            StudyLanguage.JAPANESE ->
                "Japanese-to-Chinese dictionary batch lookup. Return Hiragana + Romaji phonetic (e.g. としょかん [toshokan]), concise Chinese partOfSpeech (名/动/形/副), Simplified Chinese chineseMeaning, and short Chinese contextNote."
        }

        entries.chunked(15).forEach { chunk ->
            val prompt = buildString {
                appendLine(langInstruction)
                chunk.forEachIndexed { idx, (_, word, sentence) ->
                    append("${idx + 1}. word=\"$word\"")
                    if (sentence.isNotBlank()) {
                        append(" | context=\"${sentence.take(150)}\"")
                    }
                    appendLine()
                }
            }

            val response = batchDictionaryModel.generateContent(prompt)
            val rawJson = response.text?.trim().orEmpty()
            val parsed = runCatching {
                json.decodeFromString<BatchLookupResponse>(rawJson)
            }.getOrNull()

            parsed?.items?.forEachIndexed { idx, item ->
                val matchedEntry = chunk.find {
                    TextTokenizer.normalizeWordKey(item.word, language) == it.first
                } ?: chunk.getOrNull(idx)

                if (matchedEntry != null) {
                    val (key, fallbackWord, _) = matchedEntry
                    val fallbackPhonetic = if (language == StudyLanguage.ENGLISH) "/$key/" else fallbackWord
                    result[key] = WordDefinition(
                        wordKey = key,
                        word = item.word.trim().ifEmpty { fallbackWord }.take(64),
                        phonetic = item.phonetic.trim().ifEmpty { fallbackPhonetic }.take(80),
                        partOfSpeech = item.partOfSpeech.trim().take(40),
                        chineseMeaning = item.chineseMeaning.trim().ifEmpty { "暂无释义" }.take(380),
                        contextNote = item.contextNote.trim().take(280)
                    )
                }
            }
        }
        result
    }

    companion object {
        private const val MODEL_NAME = "gemini-3.5-flash-lite"
    }
}
