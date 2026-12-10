package com.vibecodingjapan.llrassistant.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.vibecodingjapan.llrassistant.data.audio.WordSpeaker
import com.vibecodingjapan.llrassistant.data.firebase.AiRepository
import com.vibecodingjapan.llrassistant.data.firebase.AuthRepository
import com.vibecodingjapan.llrassistant.data.firebase.FirestoreRepository
import com.vibecodingjapan.llrassistant.data.firebase.StorageRepository
import com.vibecodingjapan.llrassistant.data.model.CapturedPage
import com.vibecodingjapan.llrassistant.data.model.ReadingSession
import com.vibecodingjapan.llrassistant.data.model.SessionPage
import com.vibecodingjapan.llrassistant.data.model.SortDirection
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.UserProfile
import com.vibecodingjapan.llrassistant.data.model.VocabFilter
import com.vibecodingjapan.llrassistant.data.model.VocabSortField
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.data.model.WordDefinition
import com.vibecodingjapan.llrassistant.data.model.WordToken
import com.vibecodingjapan.llrassistant.data.model.WordVisualState
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ProcessingState(
    val isProcessing: Boolean = false,
    val statusMessage: String = "",
    val completedSteps: Int = 0,
    val totalSteps: Int = 1,
    val errorMessage: String? = null
)

data class ActiveWordCardState(
    val wordKey: String,
    val displayWord: String,
    val sentenceContext: String,
    val language: StudyLanguage,
    val visualState: WordVisualState,
    val previousMarkCount: Int,
    val definition: WordDefinition? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class ReadingUiState(
    val session: ReadingSession? = null,
    val tokenizedPages: List<List<List<WordToken>>> = emptyList(),
    val selectedWordKeys: Set<String> = emptySet(),
    val previouslyMarkedKeys: Set<String> = emptySet(),
    val wordDefinitions: Map<String, WordDefinition> = emptyMap(),
    val wordContexts: Map<String, String> = emptyMap(),
    val wordDisplayMap: Map<String, String> = emptyMap(),
    val activeWordCard: ActiveWordCardState? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)

data class AppUiState(
    val authInitialized: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val userProfile: UserProfile? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val selectedLanguage: StudyLanguage = StudyLanguage.ENGLISH,
    val draftLanguage: StudyLanguage = StudyLanguage.ENGLISH,
    val sessions: List<ReadingSession> = emptyList(),
    val englishVocabulary: List<VocabWord> = emptyList(),
    val japaneseVocabulary: List<VocabWord> = emptyList(),
    val capturedPages: List<CapturedPage> = emptyList(),
    val draftTitle: String = "",
    val processing: ProcessingState = ProcessingState(),
    val reading: ReadingUiState = ReadingUiState(),
    val lastSavedSessionId: String? = null,
    val vocabQuery: String = "",
    val vocabFilter: VocabFilter = VocabFilter.ALL,
    val vocabSortField: VocabSortField = VocabSortField.MARK_COUNT,
    val vocabSortDirection: SortDirection = SortDirection.DESC,
    val speechAccent: SpeechAccent = SpeechAccent.US,
    val snackbarMessage: String? = null
) {
    fun vocabularyFor(language: StudyLanguage): List<VocabWord> = when (language) {
        StudyLanguage.ENGLISH -> englishVocabulary
        StudyLanguage.JAPANESE -> japaneseVocabulary
    }

    fun sessionsFor(language: StudyLanguage): List<ReadingSession> =
        sessions.filter { it.language == language }
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val firestoreRepository = FirestoreRepository()
    private val storageRepository = StorageRepository(application.applicationContext)
    private val aiRepository = AiRepository()
    private val wordSpeaker = WordSpeaker(application.applicationContext)

    private val _uiState = MutableStateFlow(
        AppUiState(draftTitle = defaultSessionTitle(StudyLanguage.ENGLISH))
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val speakingWord: StateFlow<String?> = wordSpeaker.speakingWord

    private var userDataJobs: List<Job> = emptyList()

    init {
        observeAuth()
    }

    private fun observeAuth() {
        viewModelScope.launch {
            authRepository.observeAuthUser().collectLatest { user ->
                cancelUserObservers()
                _uiState.update {
                    it.copy(
                        authInitialized = true,
                        currentUser = user,
                        authError = null,
                        authNotice = null,
                        sessions = if (user == null) emptyList() else it.sessions,
                        englishVocabulary = if (user == null) emptyList() else it.englishVocabulary,
                        japaneseVocabulary = if (user == null) emptyList() else it.japaneseVocabulary,
                        userProfile = if (user == null) null else it.userProfile
                    )
                }
                if (user != null) {
                    runCatching { authRepository.ensureUserProfile(user) }
                    startUserObservers(user.uid)
                }
            }
        }
    }

    private fun startUserObservers(uid: String) {
        val profileJob = viewModelScope.launch {
            firestoreRepository.observeUserProfile(uid).collectLatest { profile ->
                _uiState.update { it.copy(userProfile = profile) }
            }
        }
        val sessionsJob = viewModelScope.launch {
            firestoreRepository.observeSessions(uid).collectLatest { sessions ->
                _uiState.update { it.copy(sessions = sessions) }
            }
        }
        val enVocabJob = viewModelScope.launch {
            firestoreRepository.observeVocabulary(uid, StudyLanguage.ENGLISH).collectLatest { vocab ->
                _uiState.update { state ->
                    val updatedReading = if (state.reading.session?.language == StudyLanguage.ENGLISH) {
                        val existingDefs = vocab.associate { it.toWordDefinition() }
                        state.reading.copy(wordDefinitions = existingDefs + state.reading.wordDefinitions)
                    } else {
                        state.reading
                    }
                    state.copy(englishVocabulary = vocab, reading = updatedReading)
                }
            }
        }
        val jaVocabJob = viewModelScope.launch {
            firestoreRepository.observeVocabulary(uid, StudyLanguage.JAPANESE).collectLatest { vocab ->
                _uiState.update { state ->
                    val updatedReading = if (state.reading.session?.language == StudyLanguage.JAPANESE) {
                        val existingDefs = vocab.associate { it.toWordDefinition() }
                        state.reading.copy(wordDefinitions = existingDefs + state.reading.wordDefinitions)
                    } else {
                        state.reading
                    }
                    state.copy(japaneseVocabulary = vocab, reading = updatedReading)
                }
            }
        }
        userDataJobs = listOf(profileJob, sessionsJob, enVocabJob, jaVocabJob)
    }

    private fun VocabWord.toWordDefinition(): Pair<String, WordDefinition> =
        wordKey to WordDefinition(
            wordKey = wordKey,
            word = word,
            phonetic = phonetic,
            partOfSpeech = partOfSpeech,
            chineseMeaning = chineseMeaning,
            contextNote = contextNote
        )

    private fun cancelUserObservers() {
        userDataJobs.forEach { it.cancel() }
        userDataJobs = emptyList()
    }

    // region Language Selection

    fun selectStudyLanguage(language: StudyLanguage) {
        wordSpeaker.stop()
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                vocabQuery = ""
            )
        }
    }

    fun updateDraftLanguage(language: StudyLanguage) {
        _uiState.update { state ->
            val updatedTitle = if (
                state.draftTitle.startsWith("英语阅读 ·") ||
                state.draftTitle.startsWith("日语阅读 ·") ||
                state.draftTitle.isBlank()
            ) {
                defaultSessionTitle(language)
            } else {
                state.draftTitle
            }
            state.copy(
                draftLanguage = language,
                selectedLanguage = language,
                draftTitle = updatedTitle
            )
        }
    }

    // endregion

    // region Authentication (Backend-provisioned Email/Password only)

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(authError = "请输入邮箱和密码", authNotice = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null, authNotice = null) }
            runCatching {
                authRepository.signInWithEmail(email, password)
            }.onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = mapAuthError(err)) }
            }.onSuccess {
                _uiState.update { it.copy(authBusy = false, authError = null) }
            }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(authError = "请先输入您的登录邮箱，再点击重置密码", authNotice = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null, authNotice = null) }
            runCatching {
                authRepository.sendPasswordResetEmail(email)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        authBusy = false,
                        authNotice = "密码重置邮件已发送至 ${email.trim()}，请查收邮箱"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = mapAuthError(err)) }
            }
        }
    }

    fun signOut() {
        wordSpeaker.stop()
        authRepository.signOut()
        _uiState.update {
            it.copy(
                capturedPages = emptyList(),
                reading = ReadingUiState(),
                lastSavedSessionId = null
            )
        }
    }

    fun clearAuthFeedback() {
        _uiState.update { it.copy(authError = null, authNotice = null) }
    }

    private fun mapAuthError(err: Throwable): String {
        val code = (err as? FirebaseAuthException)?.errorCode
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "邮箱格式不正确"
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "邮箱或密码不正确"
            "ERROR_USER_NOT_FOUND" -> "未找到该账号，请确认管理员分发的邮箱地址"
            "ERROR_USER_DISABLED" -> "该账号已被停用，请联系管理员"
            "ERROR_TOO_MANY_REQUESTS" -> "尝试次数过多，请稍后再试"
            "ERROR_NETWORK_REQUEST_FAILED" -> "网络连接失败，请检查网络后重试"
            else -> err.localizedMessage ?: "登录失败，请重试"
        }
    }

    // endregion

    // region Capture & Preview Draft

    fun resetDraftForNewSession(language: StudyLanguage = _uiState.value.selectedLanguage) {
        _uiState.update {
            it.copy(
                selectedLanguage = language,
                draftLanguage = language,
                capturedPages = emptyList(),
                draftTitle = defaultSessionTitle(language),
                processing = ProcessingState()
            )
        }
    }

    fun updateDraftTitle(title: String) {
        _uiState.update { it.copy(draftTitle = title.take(120)) }
    }

    fun addCapturedPage(uri: Uri) {
        _uiState.update { state ->
            val updated = (state.capturedPages + CapturedPage(
                id = UUID.randomUUID().toString(),
                uri = uri,
                pageIndex = state.capturedPages.size
            )).reindexPages()
            state.copy(capturedPages = updated)
        }
    }

    fun replaceLastCapturedPage(uri: Uri) {
        _uiState.update { state ->
            if (state.capturedPages.isEmpty()) {
                val single = listOf(CapturedPage(UUID.randomUUID().toString(), uri, 0))
                state.copy(capturedPages = single)
            } else {
                val updated = state.capturedPages.dropLast(1) + CapturedPage(
                    id = UUID.randomUUID().toString(),
                    uri = uri,
                    pageIndex = state.capturedPages.size - 1
                )
                state.copy(capturedPages = updated.reindexPages())
            }
        }
    }

    fun addGalleryPages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            val additions = uris.mapIndexed { idx, uri ->
                CapturedPage(
                    id = UUID.randomUUID().toString(),
                    uri = uri,
                    pageIndex = state.capturedPages.size + idx
                )
            }
            val combined = (state.capturedPages + additions).take(50).reindexPages()
            state.copy(capturedPages = combined)
        }
    }

    fun removeCapturedPage(pageId: String) {
        _uiState.update { state ->
            val updated = state.capturedPages.filterNot { it.id == pageId }.reindexPages()
            state.copy(capturedPages = updated)
        }
    }

    fun moveCapturedPage(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.capturedPages.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                return@update state
            }
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            state.copy(capturedPages = list.reindexPages())
        }
    }

    private fun List<CapturedPage>.reindexPages(): List<CapturedPage> =
        mapIndexed { index, page -> page.copy(pageIndex = index) }

    // endregion

    // region OCR + Storage Pipeline

    fun processDraftPagesAndStartReading(onReady: (String) -> Unit) {
        val user = _uiState.value.currentUser
        if (user == null) {
            showSnackbar("请先登录后再开始识别")
            return
        }
        val draftPages = _uiState.value.capturedPages
        if (draftPages.isEmpty()) {
            showSnackbar("请至少拍摄或添加一张书页图片")
            return
        }

        val targetLanguage = _uiState.value.draftLanguage
        val sessionId = "ses_${targetLanguage.code}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val title = _uiState.value.draftTitle.trim().ifEmpty { defaultSessionTitle(targetLanguage) }
        val totalSteps = draftPages.size * 2 + 1

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    processing = ProcessingState(
                        isProcessing = true,
                        statusMessage = "准备上传 ${draftPages.size} 张${targetLanguage.displayName}资料照片…",
                        completedSteps = 0,
                        totalSteps = totalSteps,
                        errorMessage = null
                    )
                )
            }

            try {
                val sessionPages = mutableListOf<SessionPage>()
                var completed = 0

                draftPages.forEachIndexed { idx, captured ->
                    val pageNo = idx + 1
                    _uiState.update {
                        it.copy(
                            processing = it.processing.copy(
                                statusMessage = "正在上传第 $pageNo/${draftPages.size} 页到 Firebase Storage…",
                                completedSteps = completed
                            )
                        )
                    }

                    val uploaded = storageRepository.uploadSessionPage(
                        uid = user.uid,
                        sessionId = sessionId,
                        pageIndex = idx,
                        imageUri = captured.uri
                    )
                    completed++

                    _uiState.update {
                        it.copy(
                            processing = it.processing.copy(
                                statusMessage = "Gemini AI 正在识别第 $pageNo/${draftPages.size} 页${targetLanguage.displayName}内容…",
                                completedSteps = completed
                            )
                        )
                    }

                    val extractedText = try {
                        aiRepository.extractTextFromPage(uploaded.bitmap, pageNo, targetLanguage)
                    } finally {
                        if (!uploaded.bitmap.isRecycled) {
                            uploaded.bitmap.recycle()
                        }
                    }
                    completed++

                    sessionPages.add(
                        SessionPage(
                            pageIndex = idx,
                            storagePath = uploaded.storagePath,
                            imageUrl = uploaded.imageUrl,
                            extractedText = extractedText
                        )
                    )
                }

                val hasAnyText = sessionPages.any { it.extractedText.isNotBlank() }
                if (!hasAnyText) {
                    _uiState.update {
                        it.copy(
                            processing = ProcessingState(
                                isProcessing = false,
                                errorMessage = "未能从照片中识别到清晰的${targetLanguage.displayName}内容，请确认目标语言选择正确且文字清晰后重试。"
                            )
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        processing = it.processing.copy(
                            statusMessage = "正在生成交互式${targetLanguage.displayName}阅读页…",
                            completedSteps = completed
                        )
                    )
                }

                val createdSession = firestoreRepository.createReadingSession(
                    uid = user.uid,
                    sessionId = sessionId,
                    language = targetLanguage,
                    title = title,
                    pages = sessionPages
                )

                openSessionForReading(createdSession)

                _uiState.update {
                    it.copy(
                        selectedLanguage = targetLanguage,
                        capturedPages = emptyList(),
                        draftTitle = defaultSessionTitle(targetLanguage),
                        processing = ProcessingState(isProcessing = false)
                    )
                }

                onReady(createdSession.id)
            } catch (e: Exception) {
                val msg = "识别流程失败：${e.localizedMessage ?: "请检查网络和 Firebase AI Logic 配置后重试"}"
                _uiState.update {
                    it.copy(
                        processing = ProcessingState(
                            isProcessing = false,
                            errorMessage = msg
                        )
                    )
                }
            }
        }
    }

    fun clearProcessingError() {
        _uiState.update { it.copy(processing = it.processing.copy(errorMessage = null)) }
    }

    // endregion

    // region Interactive Reading & Word Selection

    fun openSessionForReading(session: ReadingSession) {
        val lang = session.language
        val tokenized = session.pages
            .sortedBy { it.pageIndex }
            .map { page -> TextTokenizer.tokenizePageText(page.pageIndex, page.extractedText, lang) }

        // Strictly use ONLY this language's independent vocabulary bank!
        val vocabList = _uiState.value.vocabularyFor(lang)
        val previouslyMarkedKeys = vocabList
            .filter { vw -> vw.markedSessionIds.any { it != session.id } || (vw.markedSessionIds.isEmpty() && vw.markCount > 0) }
            .map { it.wordKey }
            .toSet()

        val cachedDefs = vocabList.associate { it.toWordDefinition() }

        val contexts = mutableMapOf<String, String>()
        val displays = mutableMapOf<String, String>()
        tokenized.forEach { paragraphs ->
            paragraphs.forEach { tokens ->
                tokens.forEach { token ->
                    if (token.isWord) {
                        contexts.putIfAbsent(token.wordKey, token.sentenceContext)
                        displays.putIfAbsent(token.wordKey, token.displayText)
                    }
                }
            }
        }

        _uiState.update { state ->
            state.copy(
                selectedLanguage = lang,
                reading = ReadingUiState(
                    session = session,
                    tokenizedPages = tokenized,
                    selectedWordKeys = session.selectedWordKeys.toSet(),
                    previouslyMarkedKeys = previouslyMarkedKeys,
                    wordDefinitions = cachedDefs,
                    wordContexts = contexts,
                    wordDisplayMap = displays,
                    activeWordCard = null,
                    isSaving = false,
                    saveError = null
                )
            )
        }
    }

    fun onWordTokenClicked(token: WordToken) {
        if (!token.isWord || token.wordKey.isEmpty()) return

        val readingState = _uiState.value.reading
        val language = readingState.session?.language ?: _uiState.value.selectedLanguage
        val key = token.wordKey
        val updatedSelected = readingState.selectedWordKeys + key
        val visualState = TextTokenizer.computeWordVisualState(
            wordKey = key,
            selectedKeysInCurrentSession = updatedSelected,
            previouslyMarkedKeys = readingState.previouslyMarkedKeys
        )

        val existingVocab = _uiState.value.vocabularyFor(language).find { it.wordKey == key }
        val prevCount = existingVocab?.markedSessionIds
            ?.count { it != readingState.session?.id }
            ?: 0

        val cachedDef = readingState.wordDefinitions[key]

        _uiState.update { state ->
            state.copy(
                reading = state.reading.copy(
                    selectedWordKeys = updatedSelected,
                    wordContexts = state.reading.wordContexts + (key to token.sentenceContext),
                    wordDisplayMap = state.reading.wordDisplayMap + (key to token.displayText),
                    activeWordCard = ActiveWordCardState(
                        wordKey = key,
                        displayWord = cachedDef?.word?.ifEmpty { token.displayText } ?: token.displayText,
                        sentenceContext = token.sentenceContext,
                        language = language,
                        visualState = visualState,
                        previousMarkCount = prevCount,
                        definition = cachedDef,
                        isLoading = cachedDef == null,
                        errorMessage = null
                    )
                )
            )
        }

        if (cachedDef == null) {
            fetchWordDefinition(
                wordKey = key,
                displayWord = token.displayText,
                sentenceContext = token.sentenceContext,
                language = language
            )
        }
    }

    private fun fetchWordDefinition(
        wordKey: String,
        displayWord: String,
        sentenceContext: String,
        language: StudyLanguage
    ) {
        viewModelScope.launch {
            runCatching {
                aiRepository.lookupWord(
                    displayWord = displayWord,
                    wordKey = wordKey,
                    sentenceContext = sentenceContext,
                    language = language
                )
            }.onSuccess { definition ->
                _uiState.update { state ->
                    val currentCard = state.reading.activeWordCard
                    val updatedCard = if (currentCard?.wordKey == wordKey && currentCard.language == language) {
                        currentCard.copy(
                            displayWord = definition.word.ifEmpty { displayWord },
                            definition = definition,
                            isLoading = false,
                            errorMessage = null
                        )
                    } else {
                        currentCard
                    }
                    state.copy(
                        reading = state.reading.copy(
                            wordDefinitions = state.reading.wordDefinitions + (wordKey to definition),
                            activeWordCard = updatedCard
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val currentCard = state.reading.activeWordCard
                    val updatedCard = if (currentCard?.wordKey == wordKey) {
                        currentCard.copy(
                            isLoading = false,
                            errorMessage = "词典查询失败：${err.localizedMessage ?: "请稍后重试"}"
                        )
                    } else {
                        currentCard
                    }
                    state.copy(reading = state.reading.copy(activeWordCard = updatedCard))
                }
            }
        }
    }

    fun retryActiveWordLookup() {
        val card = _uiState.value.reading.activeWordCard ?: return
        _uiState.update { state ->
            state.copy(
                reading = state.reading.copy(
                    activeWordCard = card.copy(isLoading = true, errorMessage = null)
                )
            )
        }
        fetchWordDefinition(card.wordKey, card.displayWord, card.sentenceContext, card.language)
    }

    fun dismissWordCard() {
        wordSpeaker.stop()
        _uiState.update { state ->
            state.copy(reading = state.reading.copy(activeWordCard = null))
        }
    }

    fun unselectActiveWord() {
        val key = _uiState.value.reading.activeWordCard?.wordKey ?: return
        wordSpeaker.stop()
        _uiState.update { state ->
            state.copy(
                reading = state.reading.copy(
                    selectedWordKeys = state.reading.selectedWordKeys - key,
                    activeWordCard = null
                )
            )
        }
    }

    fun saveReadingSession(onSaved: (String) -> Unit) {
        val user = _uiState.value.currentUser ?: return
        val reading = _uiState.value.reading
        val session = reading.session ?: return
        val lang = session.language
        val selectedList = reading.selectedWordKeys.toList()

        viewModelScope.launch {
            _uiState.update {
                it.copy(reading = it.reading.copy(isSaving = true, saveError = null))
            }

            try {
                val currentDefs = reading.wordDefinitions.toMutableMap()
                val missingEntries = selectedList
                    .filter { key -> currentDefs[key] == null }
                    .map { key ->
                        Triple(
                            key,
                            reading.wordDisplayMap[key] ?: key,
                            reading.wordContexts[key].orEmpty()
                        )
                    }

                if (missingEntries.isNotEmpty()) {
                    val fetched = runCatching {
                        aiRepository.lookupWordsBatch(missingEntries, lang)
                    }.getOrDefault(emptyMap())
                    currentDefs.putAll(fetched)
                }

                val existingVocabMap = _uiState.value.vocabularyFor(lang).associateBy { it.wordKey }
                val outcome = firestoreRepository.saveSessionSelections(
                    uid = user.uid,
                    session = session,
                    selectedWordKeys = selectedList,
                    definitions = currentDefs,
                    wordContexts = reading.wordContexts,
                    existingVocabMap = existingVocabMap
                )

                _uiState.update { state ->
                    state.copy(
                        selectedLanguage = lang,
                        reading = state.reading.copy(
                            session = outcome.updatedSession,
                            wordDefinitions = currentDefs,
                            isSaving = false,
                            saveError = null
                        ),
                        lastSavedSessionId = outcome.updatedSession.id
                    )
                }

                val summaryMsg = when {
                    selectedList.isEmpty() -> "已保存本次${lang.displayName}阅读记录"
                    outcome.reMarkedCount > 0 ->
                        "已保存 ${selectedList.size} 个${lang.displayName}生词（新增 ${outcome.newlyAddedCount}，再次标记 ${outcome.reMarkedCount}）"
                    else -> "已成功保存 ${selectedList.size} 个${lang.displayName}生词到${lang.displayName}单词本"
                }
                showSnackbar(summaryMsg)
                onSaved(outcome.updatedSession.id)
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        reading = state.reading.copy(
                            isSaving = false,
                            saveError = "保存失败：${e.localizedMessage ?: "请检查网络后重试"}"
                        )
                    )
                }
            }
        }
    }

    // endregion

    // region Vocabulary Book & Sessions Management

    fun updateVocabQuery(query: String) {
        _uiState.update { it.copy(vocabQuery = query) }
    }

    fun updateVocabFilter(filter: VocabFilter) {
        _uiState.update { it.copy(vocabFilter = filter) }
    }

    fun updateVocabSortField(field: VocabSortField) {
        _uiState.update { state ->
            if (state.vocabSortField == field) {
                val toggled = if (state.vocabSortDirection == SortDirection.DESC) {
                    SortDirection.ASC
                } else {
                    SortDirection.DESC
                }
                state.copy(vocabSortDirection = toggled)
            } else {
                val defaultDir = if (field == VocabSortField.ALPHABETICAL) {
                    SortDirection.ASC
                } else {
                    SortDirection.DESC
                }
                state.copy(
                    vocabSortField = field,
                    vocabSortDirection = defaultDir
                )
            }
        }
    }

    fun toggleVocabSortDirection() {
        _uiState.update { state ->
            val next = if (state.vocabSortDirection == SortDirection.DESC) {
                SortDirection.ASC
            } else {
                SortDirection.DESC
            }
            state.copy(vocabSortDirection = next)
        }
    }

    fun deleteVocabWord(language: StudyLanguage, wordKey: String) {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            runCatching {
                firestoreRepository.deleteVocabWord(uid, language, wordKey)
            }.onSuccess {
                showSnackbar("已从${language.displayName}生词本移除该词")
            }.onFailure { err ->
                showSnackbar("删除失败：${err.localizedMessage ?: "请稍后重试"}")
            }
        }
    }

    fun deleteSession(session: ReadingSession) {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            runCatching {
                storageRepository.deleteSessionPages(session.pages)
                firestoreRepository.deleteSession(uid, session.id)
            }.onSuccess {
                showSnackbar("已删除该阅读批次")
            }.onFailure { err ->
                showSnackbar("删除失败：${err.localizedMessage ?: "请稍后重试"}")
            }
        }
    }

    // endregion

    // region Speech / Pronunciation

    fun speakWord(word: String, language: StudyLanguage) {
        wordSpeaker.speak(word, language, _uiState.value.speechAccent)
    }

    fun setSpeechAccent(accent: SpeechAccent) {
        wordSpeaker.setAccent(accent)
        _uiState.update { it.copy(speechAccent = accent) }
    }

    // endregion

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun defaultSessionTitle(language: StudyLanguage): String {
        val fmt = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
        return "${language.displayName}阅读 · ${fmt.format(Date())}"
    }

    override fun onCleared() {
        cancelUserObservers()
        wordSpeaker.shutdown()
        super.onCleared()
    }
}
