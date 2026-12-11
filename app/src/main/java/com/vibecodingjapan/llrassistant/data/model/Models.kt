package com.vibecodingjapan.llrassistant.data.model

import android.net.Uri
import kotlinx.serialization.Serializable

enum class StudyLanguage(
    val code: String,
    val displayName: String,
    val shortCode: String,
    val nativeName: String,
    val vocabCollectionName: String
) {
    ENGLISH(
        code = "en",
        displayName = "英语",
        shortCode = "EN",
        nativeName = "English",
        vocabCollectionName = "vocab_en"
    ),
    JAPANESE(
        code = "ja",
        displayName = "日语",
        shortCode = "JA",
        nativeName = "日本語",
        vocabCollectionName = "vocab_ja"
    );

    companion object {
        fun fromCode(code: String?): StudyLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val isAnonymous: Boolean = false,
    val totalSessions: Int = 0,
    val totalVocabWords: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class CapturedPage(
    val id: String,
    val uri: Uri,
    val pageIndex: Int
)

data class SessionPage(
    val pageIndex: Int = 0,
    val storagePath: String = "",
    val imageUrl: String = "",
    val extractedText: String = ""
)

data class ReadingSession(
    val id: String = "",
    val uid: String = "",
    val language: StudyLanguage = StudyLanguage.ENGLISH,
    val title: String = "",
    val pageCount: Int = 0,
    val pages: List<SessionPage> = emptyList(),
    val selectedWordKeys: List<String> = emptyList(),
    val newlyAddedWordKeys: List<String> = emptyList(),
    val reMarkedWordKeys: List<String> = emptyList(),
    val totalWordCount: Int = 0,
    val status: String = STATUS_READING,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val STATUS_READING = "reading"
        const val STATUS_SAVED = "saved"
    }
}

@Serializable
data class WordDefinition(
    val wordKey: String = "",
    val word: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val chineseMeaning: String = "",
    val contextNote: String = ""
)

data class VocabWord(
    val wordKey: String = "",
    val uid: String = "",
    val language: StudyLanguage = StudyLanguage.ENGLISH,
    val word: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val chineseMeaning: String = "",
    val contextSentence: String = "",
    val contextNote: String = "",
    val markCount: Int = 1,
    val appearanceCount: Int = 1,
    val markedSessionIds: List<String> = emptyList(),
    val appearedSessionIds: List<String> = emptyList(),
    val firstMarkedAt: Long = 0L,
    val lastMarkedAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class WordToken(
    val id: String,
    val displayText: String,
    val isWord: Boolean,
    val wordKey: String,
    val pageIndex: Int,
    val paragraphIndex: Int,
    val sentenceContext: String
)

enum class WordVisualState {
    DEFAULT_GRAY,
    NEW_GREEN,
    PREVIOUSLY_MARKED_PURPLE,
    REMARKED_RED
}

enum class VocabSortField(val label: String) {
    MARK_COUNT("被选次数"),
    APPEARANCE_COUNT("出现次数"),
    RECENT("最近标记"),
    ALPHABETICAL("字母/假名序")
}

enum class SortDirection(val label: String) {
    DESC("倒序"),
    ASC("正序")
}

enum class VocabFilter(val label: String) {
    ALL("全部生词"),
    REPEATED("多次标记 (≥2次)"),
    SINGLE("首次标记")
}

enum class SpeechAccent(val label: String) {
    US("美式"),
    UK("英式")
}

data class GeminiTokenUsage(
    val promptTokens: Int = 0,
    val candidatesTokens: Int = 0,
    val totalTokens: Int = 0
)

enum class GeminiCallType {
    OCR,
    LOOKUP
}

data class GeminiUserConfig(
    val uid: String = "",
    val encryptedApiKey: String = "",
    val keyFingerprint: String = "",
    val modelName: String = DEFAULT_MODEL,
    val totalRequests: Int = 0,
    val ocrRequests: Int = 0,
    val lookupRequests: Int = 0,
    val promptTokens: Long = 0L,
    val candidatesTokens: Long = 0L,
    val totalTokens: Long = 0L,
    val todayDate: String = "",
    val todayRequests: Int = 0,
    val todayTotalTokens: Long = 0L,
    val lastCallTokens: Int = 0,
    val lastUsedAt: Long = 0L,
    val keyUpdatedAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val hasApiKey: Boolean
        get() = encryptedApiKey.isNotBlank()

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        val PRESET_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash-lite",
            "gemini-2.5-flash"
        )
    }
}
