package com.vibecodingjapan.llrassistant.data.firebase

import android.graphics.Bitmap
import android.util.Base64
import com.vibecodingjapan.llrassistant.data.model.GeminiTokenUsage
import com.vibecodingjapan.llrassistant.data.model.GeminiUserConfig
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.WordDefinition
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class AiCallResult<T>(
    val data: T,
    val usage: GeminiTokenUsage
)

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

/**
 * Calls Google's Gemini Developer REST API directly using the signed-in user's own
 * decrypted Gemini API key (completely decoupled from Firebase AI Logic), and parses
 * exact token usage from `usageMetadata` on every request.
 */
class AiRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Validates the user's Gemini API key with a free GET /v1beta/models request (0 tokens)
     * and returns available Gemini model IDs if valid.
     */
    suspend fun verifyApiKey(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "请输入 Gemini API Key" }

        val request = Request.Builder()
            .url("$BASE_URL/models?pageSize=50")
            .header("x-goog-api-key", cleanKey)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseGeminiError(response.code, bodyStr))
            }

            val root = runCatching { json.parseToJsonElement(bodyStr).jsonObject }.getOrNull()
            val models = root?.get("models")?.jsonArray?.mapNotNull { elem ->
                val obj = elem.jsonObject
                val name = obj["name"]?.jsonPrimitive?.content.orEmpty().removePrefix("models/")
                val methods = obj["supportedGenerationMethods"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.content }
                    .orEmpty()
                if (name.startsWith("gemini-") && "generateContent" in methods) name else null
            }.orEmpty()

            models
        }
    }

    /**
     * Extracts text from a photographed page strictly for the user-selected target language
     * (English or Japanese) and returns both extracted text and exact token usage.
     */
    suspend fun extractTextFromPage(
        apiKey: String,
        modelName: String,
        bitmap: Bitmap,
        pageNumber: Int,
        language: StudyLanguage
    ): AiCallResult<String> = withContext(Dispatchers.IO) {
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

        val jpegBase64 = bitmapToBase64Jpeg(bitmap)
        val schema = buildJsonObject {
            put("type", "OBJECT")
            put("properties", buildJsonObject {
                put("extractedText", buildJsonObject {
                    put("type", "STRING")
                })
            })
            put("required", buildJsonArray { add(JsonPrimitive("extractedText")) })
        }

        val parts = buildJsonArray {
            add(buildJsonObject {
                put("inlineData", buildJsonObject {
                    put("mimeType", "image/jpeg")
                    put("data", jpegBase64)
                })
            })
            add(buildJsonObject {
                put("text", prompt)
            })
        }

        val (rawText, usage) = callGenerateContent(
            apiKey = apiKey,
            modelName = modelName,
            parts = parts,
            temperature = 0.1,
            responseSchema = schema
        )

        val parsed = runCatching {
            json.decodeFromString<PageOcrResponse>(rawText)
        }.getOrNull()

        val text = (parsed?.extractedText ?: rawText).trim().take(14500)
        AiCallResult(data = text, usage = usage)
    }

    /**
     * Looks up pronunciation and Simplified Chinese meaning for a clicked word.
     */
    suspend fun lookupWord(
        apiKey: String,
        modelName: String,
        displayWord: String,
        wordKey: String,
        sentenceContext: String,
        language: StudyLanguage
    ): AiCallResult<WordDefinition> = withContext(Dispatchers.IO) {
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

        val parts = buildJsonArray {
            add(buildJsonObject { put("text", prompt) })
        }

        val (rawText, usage) = callGenerateContent(
            apiKey = apiKey,
            modelName = modelName,
            parts = parts,
            temperature = 0.15,
            responseSchema = wordSchemaObject()
        )

        val parsed = json.decodeFromString<WordLookupResponse>(rawText)
        val fallbackPhonetic = if (language == StudyLanguage.ENGLISH) "/$wordKey/" else displayWord

        val definition = WordDefinition(
            wordKey = wordKey,
            word = parsed.word.trim().ifEmpty { displayWord }.take(64),
            phonetic = parsed.phonetic.trim().ifEmpty { fallbackPhonetic }.take(80),
            partOfSpeech = parsed.partOfSpeech.trim().take(40),
            chineseMeaning = parsed.chineseMeaning.trim().ifEmpty { "暂无释义" }.take(380),
            contextNote = parsed.contextNote.trim().take(280)
        )
        AiCallResult(data = definition, usage = usage)
    }

    /**
     * Batch-looks up multiple words that do not yet have cached definitions.
     */
    suspend fun lookupWordsBatch(
        apiKey: String,
        modelName: String,
        entries: List<Triple<String, String, String>>,
        language: StudyLanguage
    ): AiCallResult<Map<String, WordDefinition>> = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) {
            return@withContext AiCallResult(emptyMap(), GeminiTokenUsage())
        }

        val result = mutableMapOf<String, WordDefinition>()
        var totalPrompt = 0
        var totalCandidates = 0
        var totalTokens = 0

        val langInstruction = when (language) {
            StudyLanguage.ENGLISH ->
                "English-to-Chinese dictionary batch lookup. Return IPA phonetic, partOfSpeech (n./v./adj.), Simplified Chinese chineseMeaning, and short Chinese contextNote."

            StudyLanguage.JAPANESE ->
                "Japanese-to-Chinese dictionary batch lookup. Return Hiragana + Romaji phonetic (e.g. としょかん [toshokan]), concise Chinese partOfSpeech (名/动/形/副), Simplified Chinese chineseMeaning, and short Chinese contextNote."
        }

        val batchSchema = buildJsonObject {
            put("type", "OBJECT")
            put("properties", buildJsonObject {
                put("items", buildJsonObject {
                    put("type", "ARRAY")
                    put("items", wordSchemaObject())
                })
            })
            put("required", buildJsonArray { add(JsonPrimitive("items")) })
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

            val parts = buildJsonArray {
                add(buildJsonObject { put("text", prompt) })
            }

            val (rawText, usage) = callGenerateContent(
                apiKey = apiKey,
                modelName = modelName,
                parts = parts,
                temperature = 0.15,
                responseSchema = batchSchema
            )

            totalPrompt += usage.promptTokens
            totalCandidates += usage.candidatesTokens
            totalTokens += usage.totalTokens

            val parsed = runCatching {
                json.decodeFromString<BatchLookupResponse>(rawText)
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

        AiCallResult(
            data = result,
            usage = GeminiTokenUsage(
                promptTokens = totalPrompt,
                candidatesTokens = totalCandidates,
                totalTokens = totalTokens
            )
        )
    }

    private fun wordSchemaObject(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        put("properties", buildJsonObject {
            put("word", buildJsonObject { put("type", "STRING") })
            put("phonetic", buildJsonObject { put("type", "STRING") })
            put("partOfSpeech", buildJsonObject { put("type", "STRING") })
            put("chineseMeaning", buildJsonObject { put("type", "STRING") })
            put("contextNote", buildJsonObject { put("type", "STRING") })
        })
        put("required", buildJsonArray {
            add(JsonPrimitive("word"))
            add(JsonPrimitive("phonetic"))
            add(JsonPrimitive("partOfSpeech"))
            add(JsonPrimitive("chineseMeaning"))
            add(JsonPrimitive("contextNote"))
        })
    }

    private fun callGenerateContent(
        apiKey: String,
        modelName: String,
        parts: JsonArray,
        temperature: Double,
        responseSchema: JsonObject
    ): Pair<String, GeminiTokenUsage> {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "请先在右上角「账号与朗读设置」中配置您的 Gemini API Key" }

        val resolvedModel = modelName.trim().removePrefix("models/")
            .ifEmpty { GeminiUserConfig.DEFAULT_MODEL }

        val requestPayload = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("parts", parts)
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", temperature)
                put("responseMimeType", "application/json")
                put("responseSchema", responseSchema)
            })
        }

        val request = Request.Builder()
            .url("$BASE_URL/models/$resolvedModel:generateContent")
            .header("x-goog-api-key", cleanKey)
            .post(requestPayload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseGeminiError(response.code, bodyStr))
            }

            val root = json.parseToJsonElement(bodyStr).jsonObject
            val text = root["candidates"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("content")
                ?.jsonObject?.get("parts")
                ?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("text")
                ?.jsonPrimitive?.content
                ?.trim()
                .orEmpty()

            val usageObj = root["usageMetadata"]?.jsonObject
            val promptTokens = usageObj?.get("promptTokenCount")?.jsonPrimitive?.intOrNull ?: 0
            val candidatesTokens = usageObj?.get("candidatesTokenCount")?.jsonPrimitive?.intOrNull ?: 0
            val totalTokens = usageObj?.get("totalTokenCount")?.jsonPrimitive?.intOrNull
                ?: (promptTokens + candidatesTokens)

            return text to GeminiTokenUsage(
                promptTokens = promptTokens,
                candidatesTokens = candidatesTokens,
                totalTokens = totalTokens
            )
        }
    }

    private fun parseGeminiError(httpCode: Int, bodyStr: String): String {
        val apiMessage = runCatching {
            json.parseToJsonElement(bodyStr)
                .jsonObject["error"]
                ?.jsonObject?.get("message")
                ?.jsonPrimitive?.content
        }.getOrNull().orEmpty()

        return when {
            httpCode == 400 && apiMessage.contains("API key", ignoreCase = true) ->
                "Gemini API Key 无效，请检查后重新保存"
            httpCode == 401 || httpCode == 403 ->
                "Gemini API Key 鉴权失败或权限不足（$httpCode）：${apiMessage.ifBlank { "请检查 Key 是否正确" }}"
            httpCode == 404 ->
                "当前所选 Gemini 模型不可用，请在设置中切换其他模型（${apiMessage.take(120)}）"
            httpCode == 429 ->
                "Gemini API 请求额度已达上限或触发限流（429），请稍后再试或在 Google AI Studio 查看配额"
            apiMessage.isNotBlank() ->
                "Gemini 接口返回错误（$httpCode）：$apiMessage"
            else ->
                "Gemini 接口请求失败（HTTP $httpCode），请检查网络连接"
        }
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val bytes = ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            out.toByteArray()
        }
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    }
}
