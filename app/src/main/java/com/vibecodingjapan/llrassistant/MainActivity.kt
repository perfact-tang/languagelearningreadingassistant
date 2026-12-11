package com.vibecodingjapan.llrassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vibecodingjapan.llrassistant.ui.screens.AccountDialog
import com.vibecodingjapan.llrassistant.ui.screens.AuthScreen
import com.vibecodingjapan.llrassistant.ui.screens.BatchPreviewScreen
import com.vibecodingjapan.llrassistant.ui.screens.CameraCaptureScreen
import com.vibecodingjapan.llrassistant.ui.screens.ExtractedWordsScreen
import com.vibecodingjapan.llrassistant.ui.screens.HomeScreen
import com.vibecodingjapan.llrassistant.ui.screens.ReadingScreen
import com.vibecodingjapan.llrassistant.ui.screens.VocabularyBookScreen
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.LlrAssistantTheme
import com.vibecodingjapan.llrassistant.ui.theme.PaperBackground
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.viewmodel.AppViewModel

private object Routes {
    const val HOME = "home"
    const val VOCAB_BOOK = "vocab_book"
    const val CAMERA = "camera"
    const val PREVIEW = "preview"
    const val READING = "reading"
    const val SESSION_EXTRACTED = "session_extracted/{sessionId}"
    fun sessionExtracted(sessionId: String) = "session_extracted/$sessionId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LlrAssistantTheme {
                LlrRootApp()
            }
        }
    }
}

@Composable
private fun LlrRootApp(
    viewModel: AppViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speakingWord by viewModel.speakingWord.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (!uiState.authInitialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PaperBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BrandIndigo)
        }
        return
    }

    if (uiState.currentUser == null) {
        // Zero Scaffold windowInsets so AuthScreen's own statusBarsPadding + imePadding handles keyboard cleanly
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = PaperBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                AuthScreen(
                    isBusy = uiState.authBusy,
                    errorMessage = uiState.authError,
                    noticeMessage = uiState.authNotice,
                    onSignIn = viewModel::signInWithEmail,
                    onResetPassword = viewModel::sendPasswordResetEmail,
                    onClearFeedback = viewModel::clearAuthFeedback
                )
            }
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showAccountDialog by remember { mutableStateOf(false) }

    val bottomTabs = remember {
        listOf(
            BottomTab(Routes.HOME, "书房", Icons.Rounded.Home),
            BottomTab(Routes.VOCAB_BOOK, "单词本", Icons.Rounded.Bookmarks)
        )
    }

    val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.VOCAB_BOOK)

    Scaffold(
        containerColor = PaperBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = PaperSurface) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navigateToTopTab(navController, tab.route)
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandIndigo,
                                selectedTextColor = BrandIndigo,
                                indicatorColor = BrandIndigoContainer,
                                unselectedIconColor = InkSecondary,
                                unselectedTextColor = InkSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val activeLang = uiState.selectedLanguage
        val activeLangVocab = uiState.vocabularyFor(activeLang)
        val activeLangSessions = uiState.sessionsFor(activeLang)

        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBottomBar) innerPadding else PaddingValues())
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    userProfile = uiState.userProfile,
                    geminiConfigLoaded = uiState.geminiConfigLoaded,
                    hasGeminiApiKey = uiState.hasDecryptedGeminiKey,
                    selectedLanguage = activeLang,
                    sessions = activeLangSessions,
                    vocabulary = activeLangVocab,
                    englishVocabCount = uiState.englishVocabulary.size,
                    japaneseVocabCount = uiState.japaneseVocabulary.size,
                    onSelectLanguage = viewModel::selectStudyLanguage,
                    onStartCameraCapture = {
                        if (!uiState.hasDecryptedGeminiKey) {
                            viewModel.showSnackbar("请先配置您的 Gemini API Key 后再开始拍照识别")
                            showAccountDialog = true
                        } else {
                            viewModel.resetDraftForNewSession(activeLang)
                            navController.navigate(Routes.CAMERA)
                        }
                    },
                    onImportFromGallery = { uris ->
                        if (!uiState.hasDecryptedGeminiKey) {
                            viewModel.showSnackbar("请先配置您的 Gemini API Key 后再导入识别")
                            showAccountDialog = true
                        } else {
                            viewModel.resetDraftForNewSession(activeLang)
                            viewModel.addGalleryPages(uris)
                            navController.navigate(Routes.PREVIEW)
                        }
                    },
                    onOpenSessionReading = { session ->
                        viewModel.openSessionForReading(session)
                        navController.navigate(Routes.READING)
                    },
                    onOpenSessionExtracted = { session ->
                        viewModel.selectStudyLanguage(session.language)
                        navController.navigate(Routes.sessionExtracted(session.id))
                    },
                    onDeleteSession = viewModel::deleteSession,
                    onOpenVocabularyTab = {
                        navigateToTopTab(navController, Routes.VOCAB_BOOK)
                    },
                    onOpenAccountDialog = { showAccountDialog = true }
                )
            }

            composable(Routes.VOCAB_BOOK) {
                VocabularyBookScreen(
                    selectedLanguage = activeLang,
                    vocabulary = activeLangVocab,
                    englishVocabCount = uiState.englishVocabulary.size,
                    japaneseVocabCount = uiState.japaneseVocabulary.size,
                    query = uiState.vocabQuery,
                    filter = uiState.vocabFilter,
                    sortField = uiState.vocabSortField,
                    sortDirection = uiState.vocabSortDirection,
                    speechAccent = uiState.speechAccent,
                    speakingWord = speakingWord,
                    onSelectLanguage = viewModel::selectStudyLanguage,
                    onQueryChange = viewModel::updateVocabQuery,
                    onFilterChange = viewModel::updateVocabFilter,
                    onSortFieldChange = viewModel::updateVocabSortField,
                    onToggleSortDirection = viewModel::toggleVocabSortDirection,
                    onSpeakWord = viewModel::speakWord,
                    onToggleAccent = viewModel::setSpeechAccent,
                    onDeleteWord = viewModel::deleteVocabWord
                )
            }

            composable(Routes.CAMERA) {
                CameraCaptureScreen(
                    targetLanguage = uiState.draftLanguage,
                    capturedPages = uiState.capturedPages,
                    onChangeLanguage = viewModel::updateDraftLanguage,
                    onPhotoCaptured = viewModel::addCapturedPage,
                    onRetakeLastPhoto = viewModel::replaceLastCapturedPage,
                    onRemoveLastPhoto = {
                        uiState.capturedPages.lastOrNull()?.let { viewModel.removeCapturedPage(it.id) }
                    },
                    onAddGalleryPhotos = viewModel::addGalleryPages,
                    onFinishToPreview = {
                        navController.navigate(Routes.PREVIEW) {
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PREVIEW) {
                BatchPreviewScreen(
                    pages = uiState.capturedPages,
                    targetLanguage = uiState.draftLanguage,
                    draftTitle = uiState.draftTitle,
                    processing = uiState.processing,
                    onLanguageChange = viewModel::updateDraftLanguage,
                    onTitleChange = viewModel::updateDraftTitle,
                    onMovePage = viewModel::moveCapturedPage,
                    onDeletePage = viewModel::removeCapturedPage,
                    onAddMoreCamera = {
                        navController.navigate(Routes.CAMERA)
                    },
                    onAddMoreGallery = viewModel::addGalleryPages,
                    onConfirmAndRecognize = {
                        viewModel.processDraftPagesAndStartReading {
                            navController.navigate(Routes.READING) {
                                popUpTo(Routes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onClearError = viewModel::clearProcessingError,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.READING) {
                ReadingScreen(
                    readingState = uiState.reading,
                    speechAccent = uiState.speechAccent,
                    speakingWord = speakingWord,
                    onWordClick = viewModel::onWordTokenClicked,
                    onDismissWordCard = viewModel::dismissWordCard,
                    onUnselectActiveWord = viewModel::unselectActiveWord,
                    onRetryWordLookup = viewModel::retryActiveWordLookup,
                    onSpeakWord = viewModel::speakWord,
                    onToggleAccent = viewModel::setSpeechAccent,
                    onSaveSelections = {
                        viewModel.saveReadingSession { savedSessionId ->
                            navController.navigate(Routes.sessionExtracted(savedSessionId)) {
                                popUpTo(Routes.HOME) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.SESSION_EXTRACTED,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId")
                val focusSession = uiState.sessions.find { it.id == sessionId }
                    ?: uiState.reading.session?.takeIf { it.id == sessionId }
                val sessionLang = focusSession?.language ?: activeLang

                ExtractedWordsScreen(
                    focusSession = focusSession,
                    allVocabulary = uiState.vocabularyFor(sessionLang),
                    speechAccent = uiState.speechAccent,
                    speakingWord = speakingWord,
                    onBack = { navController.popBackStack() },
                    onSpeakWord = viewModel::speakWord,
                    onToggleAccent = viewModel::setSpeechAccent,
                    onStartNewCapture = {
                        if (!uiState.hasDecryptedGeminiKey) {
                            viewModel.showSnackbar("请先配置您的 Gemini API Key 后再拍照识别")
                            showAccountDialog = true
                        } else {
                            viewModel.resetDraftForNewSession(sessionLang)
                            navController.navigate(Routes.CAMERA) {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        }
                    },
                    onOpenVocabBook = {
                        viewModel.selectStudyLanguage(sessionLang)
                        navigateToTopTab(navController, Routes.VOCAB_BOOK)
                    }
                )
            }
        }
    }

    if (showAccountDialog) {
        AccountDialog(
            user = uiState.currentUser,
            profile = uiState.userProfile,
            geminiConfig = uiState.geminiConfig,
            hasDecryptedKey = uiState.hasDecryptedGeminiKey,
            availableModels = uiState.availableGeminiModels,
            geminiKeyBusy = uiState.geminiKeyBusy,
            geminiKeyError = uiState.geminiKeyError,
            geminiKeyNotice = uiState.geminiKeyNotice,
            speechAccent = uiState.speechAccent,
            onSaveApiKey = viewModel::saveAndVerifyGeminiApiKey,
            onClearApiKey = viewModel::clearGeminiApiKey,
            onSelectModel = viewModel::selectGeminiModel,
            onResetUsageStats = viewModel::resetGeminiUsageStats,
            onClearGeminiFeedback = viewModel::clearGeminiKeyFeedback,
            onSelectAccent = viewModel::setSpeechAccent,
            onSignOut = viewModel::signOut,
            onDismiss = {
                viewModel.clearGeminiKeyFeedback()
                showAccountDialog = false
            }
        )
    }
}

private fun navigateToTopTab(navController: NavHostController, route: String) {
    if (route == Routes.HOME) {
        val popped = navController.popBackStack(Routes.HOME, inclusive = false)
        if (!popped) {
            navController.navigate(Routes.HOME) {
                launchSingleTop = true
            }
        }
    } else {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}
