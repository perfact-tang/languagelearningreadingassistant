package com.vibecodingjapan.llrassistant.data.firebase

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.vibecodingjapan.llrassistant.data.model.GeminiCallType
import com.vibecodingjapan.llrassistant.data.model.GeminiTokenUsage
import com.vibecodingjapan.llrassistant.data.model.GeminiUserConfig
import com.vibecodingjapan.llrassistant.data.model.ReadingSession
import com.vibecodingjapan.llrassistant.data.model.SessionPage
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.UserProfile
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.data.model.WordDefinition
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaveSessionOutcome(
    val updatedSession: ReadingSession,
    val newlyAddedCount: Int,
    val reMarkedCount: Int
)

class FirestoreRepository(
    private val db: FirebaseFirestore = Firebase.firestore
) {

    fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val registration = db.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val profile = UserProfile(
                    uid = snapshot.getString("uid") ?: uid,
                    email = snapshot.getString("email").orEmpty(),
                    displayName = snapshot.getString("displayName").orEmpty(),
                    isAnonymous = snapshot.getBoolean("isAnonymous") ?: false,
                    totalSessions = (snapshot.getLong("totalSessions") ?: 0L).toInt(),
                    totalVocabWords = (snapshot.getLong("totalVocabWords") ?: 0L).toInt(),
                    createdAt = snapshot.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                    updatedAt = snapshot.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                )
                trySend(profile)
            }
        awaitClose { registration.remove() }
    }

    fun observeSessions(uid: String): Flow<List<ReadingSession>> = callbackFlow {
        val registration = db.collection("users").document(uid)
            .collection("sessions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                val list = snapshots?.documents?.mapNotNull { doc ->
                    parseSession(doc.id, doc.data)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Observes a language-isolated vocabulary subcollection (`vocab_en` or `vocab_ja`),
     * guaranteeing English and Japanese vocabularies never mix.
     */
    fun observeVocabulary(uid: String, language: StudyLanguage): Flow<List<VocabWord>> = callbackFlow {
        val registration = db.collection("users").document(uid)
            .collection(language.vocabCollectionName)
            .orderBy("markCount", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                val list = snapshots?.documents?.mapNotNull { doc ->
                    parseVocabWord(doc.id, doc.data, language)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeGeminiConfig(uid: String): Flow<GeminiUserConfig> = callbackFlow {
        val registration = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot == null || !snapshot.exists()) {
                    trySend(GeminiUserConfig(uid = uid))
                    return@addSnapshotListener
                }
                trySend(parseGeminiConfig(uid, snapshot.data))
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveEncryptedGeminiKey(
        uid: String,
        encryptedApiKey: String,
        keyFingerprint: String,
        modelName: String
    ) {
        val ref = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
        val nowMs = System.currentTimeMillis()
        val cleanModel = modelName.trim().ifEmpty { GeminiUserConfig.DEFAULT_MODEL }.take(80)

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) {
                val payload = defaultGeminiSettingsMap(
                    uid = uid,
                    encryptedApiKey = encryptedApiKey.take(2048),
                    keyFingerprint = keyFingerprint.take(40),
                    modelName = cleanModel,
                    keyUpdatedAtMs = nowMs
                )
                tx.set(ref, payload)
            } else {
                tx.update(
                    ref,
                    mapOf(
                        "encryptedApiKey" to encryptedApiKey.take(2048),
                        "keyFingerprint" to keyFingerprint.take(40),
                        "modelName" to cleanModel,
                        "keyUpdatedAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun clearGeminiApiKey(uid: String) {
        val ref = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
        val snap = ref.get().await()
        if (!snap.exists()) return
        ref.update(
            mapOf(
                "encryptedApiKey" to "",
                "keyFingerprint" to "",
                "keyUpdatedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateGeminiModel(uid: String, modelName: String) {
        val ref = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
        val cleanModel = modelName.trim().ifEmpty { GeminiUserConfig.DEFAULT_MODEL }.take(80)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) {
                tx.set(
                    ref,
                    defaultGeminiSettingsMap(
                        uid = uid,
                        encryptedApiKey = "",
                        keyFingerprint = "",
                        modelName = cleanModel,
                        keyUpdatedAtMs = 0L
                    )
                )
            } else {
                tx.update(
                    ref,
                    mapOf(
                        "modelName" to cleanModel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun recordGeminiUsage(
        uid: String,
        callType: GeminiCallType,
        usage: GeminiTokenUsage
    ) {
        val ref = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val addPrompt = usage.promptTokens.coerceAtLeast(0).toLong()
        val addCand = usage.candidatesTokens.coerceAtLeast(0).toLong()
        val addTotal = usage.totalTokens.coerceAtLeast((addPrompt + addCand).toInt()).toLong()

        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val current = if (snap.exists()) parseGeminiConfig(uid, snap.data) else GeminiUserConfig(uid = uid)
            val sameDay = current.todayDate == today
            val nextTodayRequests = (if (sameDay) current.todayRequests else 0) + 1
            val nextTodayTokens = (if (sameDay) current.todayTotalTokens else 0L) + addTotal

            val nextTotalRequests = current.totalRequests + 1
            val nextOcrRequests = current.ocrRequests + if (callType == GeminiCallType.OCR) 1 else 0
            val nextLookupRequests = current.lookupRequests + if (callType == GeminiCallType.LOOKUP) 1 else 0
            val nextPromptTokens = current.promptTokens + addPrompt
            val nextCandTokens = current.candidatesTokens + addCand
            val nextTotalTokens = current.totalTokens + addTotal

            if (!snap.exists()) {
                val payload = defaultGeminiSettingsMap(
                    uid = uid,
                    encryptedApiKey = "",
                    keyFingerprint = "",
                    modelName = GeminiUserConfig.DEFAULT_MODEL,
                    keyUpdatedAtMs = 0L
                ).apply {
                    put("totalRequests", nextTotalRequests)
                    put("ocrRequests", nextOcrRequests)
                    put("lookupRequests", nextLookupRequests)
                    put("promptTokens", nextPromptTokens)
                    put("candidatesTokens", nextCandTokens)
                    put("totalTokens", nextTotalTokens)
                    put("todayDate", today)
                    put("todayRequests", nextTodayRequests)
                    put("todayTotalTokens", nextTodayTokens)
                    put("lastCallTokens", addTotal.toInt())
                    put("lastUsedAtMs", nowMs)
                }
                tx.set(ref, payload)
            } else {
                tx.update(
                    ref,
                    mapOf(
                        "totalRequests" to nextTotalRequests,
                        "ocrRequests" to nextOcrRequests,
                        "lookupRequests" to nextLookupRequests,
                        "promptTokens" to nextPromptTokens,
                        "candidatesTokens" to nextCandTokens,
                        "totalTokens" to nextTotalTokens,
                        "todayDate" to today,
                        "todayRequests" to nextTodayRequests,
                        "todayTotalTokens" to nextTodayTokens,
                        "lastCallTokens" to addTotal.toInt(),
                        "lastUsedAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun resetGeminiUsageStats(uid: String) {
        val ref = db.collection("users").document(uid)
            .collection("settings").document(GEMINI_SETTINGS_DOC)
        val snap = ref.get().await()
        if (!snap.exists()) return
        ref.update(
            mapOf(
                "totalRequests" to 0,
                "ocrRequests" to 0,
                "lookupRequests" to 0,
                "promptTokens" to 0L,
                "candidatesTokens" to 0L,
                "totalTokens" to 0L,
                "todayDate" to todayDateKey(),
                "todayRequests" to 0,
                "todayTotalTokens" to 0L,
                "lastCallTokens" to 0,
                "lastUsedAtMs" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun defaultGeminiSettingsMap(
        uid: String,
        encryptedApiKey: String,
        keyFingerprint: String,
        modelName: String,
        keyUpdatedAtMs: Long
    ): HashMap<String, Any> = hashMapOf(
        "uid" to uid,
        "encryptedApiKey" to encryptedApiKey,
        "keyFingerprint" to keyFingerprint,
        "modelName" to modelName,
        "totalRequests" to 0,
        "ocrRequests" to 0,
        "lookupRequests" to 0,
        "promptTokens" to 0L,
        "candidatesTokens" to 0L,
        "totalTokens" to 0L,
        "todayDate" to todayDateKey(),
        "todayRequests" to 0,
        "todayTotalTokens" to 0L,
        "lastCallTokens" to 0,
        "lastUsedAtMs" to 0L,
        "keyUpdatedAtMs" to keyUpdatedAtMs,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun parseGeminiConfig(uid: String, data: Map<String, Any>?): GeminiUserConfig {
        if (data == null) return GeminiUserConfig(uid = uid)
        val savedDate = data["todayDate"] as? String ?: ""
        val isToday = savedDate == todayDateKey()
        return GeminiUserConfig(
            uid = data["uid"] as? String ?: uid,
            encryptedApiKey = data["encryptedApiKey"] as? String ?: "",
            keyFingerprint = data["keyFingerprint"] as? String ?: "",
            modelName = (data["modelName"] as? String)?.ifBlank { GeminiUserConfig.DEFAULT_MODEL }
                ?: GeminiUserConfig.DEFAULT_MODEL,
            totalRequests = (data["totalRequests"] as? Number)?.toInt() ?: 0,
            ocrRequests = (data["ocrRequests"] as? Number)?.toInt() ?: 0,
            lookupRequests = (data["lookupRequests"] as? Number)?.toInt() ?: 0,
            promptTokens = (data["promptTokens"] as? Number)?.toLong() ?: 0L,
            candidatesTokens = (data["candidatesTokens"] as? Number)?.toLong() ?: 0L,
            totalTokens = (data["totalTokens"] as? Number)?.toLong() ?: 0L,
            todayDate = savedDate,
            todayRequests = if (isToday) (data["todayRequests"] as? Number)?.toInt() ?: 0 else 0,
            todayTotalTokens = if (isToday) (data["todayTotalTokens"] as? Number)?.toLong() ?: 0L else 0L,
            lastCallTokens = (data["lastCallTokens"] as? Number)?.toInt() ?: 0,
            lastUsedAt = (data["lastUsedAtMs"] as? Number)?.toLong() ?: 0L,
            keyUpdatedAt = (data["keyUpdatedAtMs"] as? Number)?.toLong() ?: 0L,
            updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    companion object {
        private const val GEMINI_SETTINGS_DOC = "gemini"
    }

    suspend fun createReadingSession(
        uid: String,
        sessionId: String,
        language: StudyLanguage,
        title: String,
        pages: List<SessionPage>
    ): ReadingSession {
        val cleanTitle = title.trim().ifEmpty { "${language.displayName}阅读学习" }.take(120)
        val totalWords = TextTokenizer.countTotalWords(pages, language)
        val pagesPayload = pages.map { page ->
            hashMapOf(
                "pageIndex" to page.pageIndex,
                "storagePath" to page.storagePath.take(300),
                "imageUrl" to page.imageUrl.take(1000),
                "extractedText" to page.extractedText.take(15000)
            )
        }

        val sessionData = hashMapOf(
            "id" to sessionId,
            "uid" to uid,
            "language" to language.code,
            "title" to cleanTitle,
            "pageCount" to pages.size,
            "pages" to pagesPayload,
            "selectedWordKeys" to emptyList<String>(),
            "newlyAddedWordKeys" to emptyList<String>(),
            "reMarkedWordKeys" to emptyList<String>(),
            "totalWordCount" to totalWords,
            "status" to ReadingSession.STATUS_READING,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("users").document(uid)
            .collection("sessions").document(sessionId)
            .set(sessionData)
            .await()

        val now = System.currentTimeMillis()
        return ReadingSession(
            id = sessionId,
            uid = uid,
            language = language,
            title = cleanTitle,
            pageCount = pages.size,
            pages = pages,
            selectedWordKeys = emptyList(),
            newlyAddedWordKeys = emptyList(),
            reMarkedWordKeys = emptyList(),
            totalWordCount = totalWords,
            status = ReadingSession.STATUS_READING,
            createdAt = now,
            updatedAt = now
        )
    }

    /**
     * Saves the user's selected unknown words into the session's dedicated language vocabulary
     * collection (`vocab_en` or `vocab_ja`), tracking both markCount and appearanceCount across batches.
     */
    suspend fun saveSessionSelections(
        uid: String,
        session: ReadingSession,
        selectedWordKeys: List<String>,
        definitions: Map<String, WordDefinition>,
        wordContexts: Map<String, String>,
        existingVocabMap: Map<String, VocabWord>
    ): SaveSessionOutcome {
        val language = session.language
        val cleanSelected = selectedWordKeys.distinct().take(500)
        val selectedSet = cleanSelected.toSet()
        val allBatchWordKeys = TextTokenizer.extractUniqueWordKeys(session.pages, language)

        val newlyAddedKeys = mutableListOf<String>()
        val reMarkedKeys = mutableListOf<String>()

        val userRef = db.collection("users").document(uid)
        val sessionRef = userRef.collection("sessions").document(session.id)
        val vocabCol = userRef.collection(language.vocabCollectionName)

        // Fetch authoritative server vocabulary map for this language to prevent set()-vs-update()
        // mismatches or stale markCount/appearanceCount regressions against Firestore rules.
        val serverVocabMap = runCatching {
            vocabCol.get().await().documents.mapNotNull { doc ->
                parseVocabWord(doc.id, doc.data, language)
            }.associateBy { it.wordKey }
        }.getOrDefault(existingVocabMap)
        val mergedVocabMap = existingVocabMap + serverVocabMap

        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        // 1. Upsert selected words strictly in this language's collection
        for (wordKey in cleanSelected) {
            val existing = mergedVocabMap[wordKey]
            val def = definitions[wordKey]
            val contextSentence = wordContexts[wordKey].orEmpty().take(600)
            val wordRef = vocabCol.document(wordKey)

            if (existing == null) {
                newlyAddedKeys.add(wordKey)
                val newDoc = hashMapOf(
                    "wordKey" to wordKey,
                    "uid" to uid,
                    "language" to language.code,
                    "word" to (def?.word?.take(64)?.ifEmpty { wordKey } ?: wordKey),
                    "phonetic" to (def?.phonetic?.take(80) ?: ""),
                    "partOfSpeech" to (def?.partOfSpeech?.take(40) ?: ""),
                    "chineseMeaning" to (def?.chineseMeaning?.take(400)?.ifEmpty { "待补充释义" } ?: "待补充释义"),
                    "contextSentence" to contextSentence,
                    "contextNote" to (def?.contextNote?.take(300) ?: ""),
                    "markCount" to 1,
                    "appearanceCount" to 1,
                    "markedSessionIds" to listOf(session.id),
                    "appearedSessionIds" to listOf(session.id),
                    "firstMarkedAt" to FieldValue.serverTimestamp(),
                    "lastMarkedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.set(wordRef, newDoc) }
            } else {
                val hadPriorBatchMark = existing.markedSessionIds.any { it != session.id }
                if (hadPriorBatchMark) {
                    reMarkedKeys.add(wordKey)
                } else {
                    newlyAddedKeys.add(wordKey)
                }

                val updatedMarkedIds = (existing.markedSessionIds + session.id).distinct().take(200)
                val updatedAppearedIds = (existing.appearedSessionIds + session.id).distinct().take(200)
                val newMarkCount = updatedMarkedIds.size.coerceAtLeast(existing.markCount)
                val newAppearanceCount = maxOf(updatedAppearedIds.size, newMarkCount, existing.appearanceCount)

                val resolvedMeaning = (def?.chineseMeaning?.take(400)?.ifEmpty { existing.chineseMeaning }
                    ?: existing.chineseMeaning).ifEmpty { "待补充释义" }

                val updateFields = hashMapOf<String, Any>(
                    "word" to (def?.word?.take(64)?.ifEmpty { existing.word } ?: existing.word).ifEmpty { wordKey },
                    "phonetic" to (def?.phonetic?.take(80)?.ifEmpty { existing.phonetic } ?: existing.phonetic),
                    "partOfSpeech" to (def?.partOfSpeech?.take(40)?.ifEmpty { existing.partOfSpeech } ?: existing.partOfSpeech),
                    "chineseMeaning" to resolvedMeaning,
                    "contextSentence" to contextSentence.ifEmpty { existing.contextSentence }.take(600),
                    "contextNote" to (def?.contextNote?.take(300)?.ifEmpty { existing.contextNote } ?: existing.contextNote),
                    "markCount" to newMarkCount,
                    "appearanceCount" to newAppearanceCount,
                    "markedSessionIds" to updatedMarkedIds,
                    "appearedSessionIds" to updatedAppearedIds,
                    "lastMarkedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.update(wordRef, updateFields) }
            }
        }

        // 2. Track appearanceCount for existing words in THIS language that appeared in this batch
        for ((wordKey, existing) in mergedVocabMap) {
            if (wordKey !in selectedSet && wordKey in allBatchWordKeys) {
                if (session.id !in existing.appearedSessionIds) {
                    val updatedAppearedIds = (existing.appearedSessionIds + session.id).distinct().take(200)
                    val newAppearanceCount = maxOf(updatedAppearedIds.size, existing.appearanceCount + 1)
                    val wordRef = vocabCol.document(wordKey)
                    val updateFields = hashMapOf<String, Any>(
                        "appearanceCount" to newAppearanceCount,
                        "appearedSessionIds" to updatedAppearedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { batch -> batch.update(wordRef, updateFields) }
                }
            }
        }

        // 3. Update the session document (backfilling language for any pre-migration session)
        val sessionUpdate = hashMapOf<String, Any>(
            "language" to language.code,
            "selectedWordKeys" to cleanSelected,
            "newlyAddedWordKeys" to newlyAddedKeys.take(500),
            "reMarkedWordKeys" to reMarkedKeys.take(500),
            "status" to ReadingSession.STATUS_SAVED,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ops.add { batch -> batch.update(sessionRef, sessionUpdate) }

        ops.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { applyOp -> applyOp(batch) }
            batch.commit().await()
        }

        // 4. Refresh aggregate user profile counters
        runCatching {
            val sessionCount = userRef.collection("sessions").get().await().size()
            val enCount = userRef.collection(StudyLanguage.ENGLISH.vocabCollectionName).get().await().size()
            val jaCount = userRef.collection(StudyLanguage.JAPANESE.vocabCollectionName).get().await().size()
            userRef.update(
                mapOf(
                    "totalSessions" to sessionCount,
                    "totalVocabWords" to (enCount + jaCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val updatedSession = session.copy(
            selectedWordKeys = cleanSelected,
            newlyAddedWordKeys = newlyAddedKeys,
            reMarkedWordKeys = reMarkedKeys,
            status = ReadingSession.STATUS_SAVED,
            updatedAt = System.currentTimeMillis()
        )

        return SaveSessionOutcome(
            updatedSession = updatedSession,
            newlyAddedCount = newlyAddedKeys.size,
            reMarkedCount = reMarkedKeys.size
        )
    }

    suspend fun deleteVocabWord(uid: String, language: StudyLanguage, wordKey: String) {
        val userRef = db.collection("users").document(uid)
        userRef.collection(language.vocabCollectionName).document(wordKey).delete().await()
        runCatching {
            val enCount = userRef.collection(StudyLanguage.ENGLISH.vocabCollectionName).get().await().size()
            val jaCount = userRef.collection(StudyLanguage.JAPANESE.vocabCollectionName).get().await().size()
            userRef.update(
                mapOf(
                    "totalVocabWords" to (enCount + jaCount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteSession(uid: String, sessionId: String) {
        val userRef = db.collection("users").document(uid)
        userRef.collection("sessions").document(sessionId).delete().await()
        runCatching {
            val count = userRef.collection("sessions").get().await().size()
            userRef.update(
                mapOf(
                    "totalSessions" to count,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private fun parseSession(docId: String, data: Map<String, Any>?): ReadingSession? {
        if (data == null) return null
        val rawPages = data["pages"] as? List<*> ?: emptyList<Any>()
        val pages = rawPages.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            SessionPage(
                pageIndex = (map["pageIndex"] as? Number)?.toInt() ?: 0,
                storagePath = map["storagePath"] as? String ?: "",
                imageUrl = map["imageUrl"] as? String ?: "",
                extractedText = map["extractedText"] as? String ?: ""
            )
        }.sortedBy { it.pageIndex }

        val lang = StudyLanguage.fromCode(data["language"] as? String)

        return ReadingSession(
            id = data["id"] as? String ?: docId,
            uid = data["uid"] as? String ?: "",
            language = lang,
            title = data["title"] as? String ?: "${lang.displayName}阅读",
            pageCount = (data["pageCount"] as? Number)?.toInt() ?: pages.size,
            pages = pages,
            selectedWordKeys = (data["selectedWordKeys"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            newlyAddedWordKeys = (data["newlyAddedWordKeys"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            reMarkedWordKeys = (data["reMarkedWordKeys"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            totalWordCount = (data["totalWordCount"] as? Number)?.toInt() ?: 0,
            status = data["status"] as? String ?: ReadingSession.STATUS_READING,
            createdAt = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun parseVocabWord(
        docId: String,
        data: Map<String, Any>?,
        fallbackLanguage: StudyLanguage
    ): VocabWord? {
        if (data == null) return null
        val lang = StudyLanguage.fromCode(data["language"] as? String ?: fallbackLanguage.code)
        return VocabWord(
            wordKey = data["wordKey"] as? String ?: docId,
            uid = data["uid"] as? String ?: "",
            language = lang,
            word = data["word"] as? String ?: docId,
            phonetic = data["phonetic"] as? String ?: "",
            partOfSpeech = data["partOfSpeech"] as? String ?: "",
            chineseMeaning = data["chineseMeaning"] as? String ?: "",
            contextSentence = data["contextSentence"] as? String ?: "",
            contextNote = data["contextNote"] as? String ?: "",
            markCount = (data["markCount"] as? Number)?.toInt() ?: 1,
            appearanceCount = (data["appearanceCount"] as? Number)?.toInt() ?: 1,
            markedSessionIds = (data["markedSessionIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            appearedSessionIds = (data["appearedSessionIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
            firstMarkedAt = (data["firstMarkedAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            lastMarkedAt = (data["lastMarkedAt"] as? Timestamp)?.toDate()?.time ?: 0L,
            updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }
}
