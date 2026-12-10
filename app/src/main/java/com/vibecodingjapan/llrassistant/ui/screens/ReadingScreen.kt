package com.vibecodingjapan.llrassistant.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.WordToken
import com.vibecodingjapan.llrassistant.data.model.WordVisualState
import com.vibecodingjapan.llrassistant.data.util.TextTokenizer
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperBackground
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurfaceVariant
import com.vibecodingjapan.llrassistant.ui.theme.WordDefaultBg
import com.vibecodingjapan.llrassistant.ui.theme.WordDefaultBorder
import com.vibecodingjapan.llrassistant.ui.theme.WordDefaultText
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBg
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBorder
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenText
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleBg
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleBorder
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleText
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBorder
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText
import com.vibecodingjapan.llrassistant.ui.viewmodel.ActiveWordCardState
import com.vibecodingjapan.llrassistant.ui.viewmodel.ReadingUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingScreen(
    readingState: ReadingUiState,
    speechAccent: SpeechAccent,
    speakingWord: String?,
    onWordClick: (WordToken) -> Unit,
    onDismissWordCard: () -> Unit,
    onUnselectActiveWord: () -> Unit,
    onRetryWordLookup: () -> Unit,
    onSpeakWord: (String, StudyLanguage) -> Unit,
    onToggleAccent: (SpeechAccent) -> Unit,
    onSaveSelections: () -> Unit,
    onBack: () -> Unit
) {
    val session = readingState.session
    val language = session?.language ?: StudyLanguage.ENGLISH
    var originalImagePreviewUrl by remember { mutableStateOf<String?>(null) }

    val selectedCount = readingState.selectedWordKeys.size
    val reMarkedCount = remember(readingState.selectedWordKeys, readingState.previouslyMarkedKeys) {
        readingState.selectedWordKeys.count { it in readingState.previouslyMarkedKeys }
    }
    val newlySelectedCount = selectedCount - reMarkedCount

    Scaffold(
        containerColor = PaperBackground,
        topBar = {
            Column(modifier = Modifier.background(PaperBackground)) {
                TopAppBar(
                    title = {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = BrandIndigoContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = language.displayName,
                                        color = BrandIndigo,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = session?.title ?: "${language.displayName}阅读学习",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "点击不认识的词查释义，点叉关闭即完成标记",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperBackground)
                )

                // Color State Legend Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendPill("未选", WordDefaultBg, WordDefaultBorder, WordDefaultText)
                    LegendPill("新标生词", WordNewGreenBg, WordNewGreenBorder, WordNewGreenText)
                    LegendPill("曾标过", WordPrevPurpleBg, WordPrevPurpleBorder, WordPrevPurpleText)
                    LegendPill("再次标记", WordRemarkRedBg, WordRemarkRedBorder, WordRemarkRedText)
                }

                HorizontalDivider(color = PaperOutline)
            }
        },
        bottomBar = {
            Surface(
                color = PaperSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, PaperOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!readingState.saveError.isNullOrBlank()) {
                        Text(
                            text = readingState.saveError,
                            color = WordRemarkRedText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "已选 $selectedCount 个生词",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (selectedCount == 0) {
                                    "点选上方灰色或淡紫色单词框"
                                } else {
                                    "新词 $newlySelectedCount · 再次标记 $reMarkedCount"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                        }

                        Button(
                            onClick = onSaveSelections,
                            enabled = !readingState.isSaving && session != null,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                        ) {
                            if (readingState.isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("保存中…")
                            } else {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "保存并抽出",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (session == null || readingState.tokenizedPages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无可阅读文本", color = InkSecondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(readingState.tokenizedPages) { pageIdx, paragraphs ->
                    val pageMeta = session.pages.getOrNull(pageIdx)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = PaperSurface),
                        border = BorderStroke(1.dp, PaperOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Page Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = BrandIndigoContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "第 ${pageIdx + 1} 页 / 共 ${session.pages.size} 页",
                                        color = BrandIndigo,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }

                                if (!pageMeta?.imageUrl.isNullOrBlank()) {
                                    Surface(
                                        onClick = { originalImagePreviewUrl = pageMeta.imageUrl },
                                        shape = CircleShape,
                                        color = PaperSurfaceVariant
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = "查看原图",
                                                tint = InkSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "查看原图",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            if (paragraphs.isEmpty()) {
                                Text(
                                    text = "（本页未识别出${language.displayName}正文）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                            } else {
                                paragraphs.forEachIndexed { parIdx, tokens ->
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        tokens.forEach { token ->
                                            if (token.isWord) {
                                                val visualState = TextTokenizer.computeWordVisualState(
                                                    wordKey = token.wordKey,
                                                    selectedKeysInCurrentSession = readingState.selectedWordKeys,
                                                    previouslyMarkedKeys = readingState.previouslyMarkedKeys
                                                )
                                                InteractiveWordChip(
                                                    text = token.displayText,
                                                    state = visualState,
                                                    language = language,
                                                    onClick = { onWordClick(token) }
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = token.displayText,
                                                        fontSize = 16.sp,
                                                        color = InkSecondary,
                                                        fontFamily = if (language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (parIdx < paragraphs.lastIndex) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    // Word Definition Popup Card (Close with × completes selection)
    readingState.activeWordCard?.let { cardState ->
        WordDefinitionCardDialog(
            card = cardState,
            speechAccent = speechAccent,
            isSpeaking = speakingWord == cardState.wordKey || speakingWord == cardState.displayWord.lowercase(),
            onSpeak = {
                val speakTarget = cardState.definition?.word?.ifBlank { cardState.displayWord } ?: cardState.displayWord
                onSpeakWord(speakTarget, cardState.language)
            },
            onToggleAccent = onToggleAccent,
            onRetry = onRetryWordLookup,
            onUnselect = onUnselectActiveWord,
            onCloseComplete = onDismissWordCard
        )
    }

    // Original Book Page Image Viewer Dialog
    originalImagePreviewUrl?.let { url ->
        Dialog(
            onDismissRequest = { originalImagePreviewUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { originalImagePreviewUrl = null }
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "书页原图",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { originalImagePreviewUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭原图", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun InteractiveWordChip(
    text: String,
    state: WordVisualState,
    language: StudyLanguage,
    onClick: () -> Unit
) {
    val targetBg = when (state) {
        WordVisualState.DEFAULT_GRAY -> WordDefaultBg
        WordVisualState.NEW_GREEN -> WordNewGreenBg
        WordVisualState.PREVIOUSLY_MARKED_PURPLE -> WordPrevPurpleBg
        WordVisualState.REMARKED_RED -> WordRemarkRedBg
    }
    val targetBorder = when (state) {
        WordVisualState.DEFAULT_GRAY -> WordDefaultBorder
        WordVisualState.NEW_GREEN -> WordNewGreenBorder
        WordVisualState.PREVIOUSLY_MARKED_PURPLE -> WordPrevPurpleBorder
        WordVisualState.REMARKED_RED -> WordRemarkRedBorder
    }
    val targetTextColor = when (state) {
        WordVisualState.DEFAULT_GRAY -> WordDefaultText
        WordVisualState.NEW_GREEN -> WordNewGreenText
        WordVisualState.PREVIOUSLY_MARKED_PURPLE -> WordPrevPurpleText
        WordVisualState.REMARKED_RED -> WordRemarkRedText
    }

    val bgColor by animateColorAsState(targetBg, tween(180), label = "word_bg")
    val borderColor by animateColorAsState(targetBorder, tween(180), label = "word_border")
    val textColor by animateColorAsState(targetTextColor, tween(180), label = "word_text")

    val borderWidth = if (state == WordVisualState.DEFAULT_GRAY) 0.8.dp else 1.3.dp

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = if (state == WordVisualState.DEFAULT_GRAY) FontWeight.Normal else FontWeight.SemiBold,
            fontFamily = if (language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun LegendPill(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color
) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(7.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WordDefinitionCardDialog(
    card: ActiveWordCardState,
    speechAccent: SpeechAccent,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onToggleAccent: (SpeechAccent) -> Unit,
    onRetry: () -> Unit,
    onUnselect: () -> Unit,
    onCloseComplete: () -> Unit
) {
    val isReMarked = card.visualState == WordVisualState.REMARKED_RED
    val badgeBg = if (isReMarked) WordRemarkRedBg else WordNewGreenBg
    val badgeText = if (isReMarked) WordRemarkRedText else WordNewGreenText
    val badgeLabel = if (isReMarked) {
        "曾标记 ${card.previousMarkCount} 次 · 本次再次标记"
    } else {
        "已标记为本次新生词"
    }

    Dialog(
        onDismissRequest = onCloseComplete,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = PaperSurface),
            border = BorderStroke(1.dp, PaperOutline),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Status Badge + Prominent Close (×) Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = badgeBg,
                        shape = CircleShape
                    ) {
                        Text(
                            text = badgeLabel,
                            color = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        onClick = onCloseComplete,
                        shape = CircleShape,
                        color = PaperSurfaceVariant,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭并完成选择",
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // English Word + Pronunciation Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.definition?.word?.ifBlank { card.displayWord } ?: card.displayWord,
                            style = MaterialTheme.typography.displaySmall,
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val phonetic = card.definition?.phonetic.orEmpty()
                            if (phonetic.isNotBlank()) {
                                Text(
                                    text = phonetic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrandIndigo,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (card.language == StudyLanguage.ENGLISH) {
                                Surface(
                                    onClick = {
                                        val next = if (speechAccent == SpeechAccent.US) SpeechAccent.UK else SpeechAccent.US
                                        onToggleAccent(next)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = PaperSurfaceVariant
                                ) {
                                    Text(
                                        text = speechAccent.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PaperSurfaceVariant
                                ) {
                                    Text(
                                        text = "日语发音",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onSpeak,
                        shape = CircleShape,
                        color = if (isSpeaking) BrandIndigo else BrandIndigoContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "朗读单词",
                                tint = if (isSpeaking) Color.White else BrandIndigo,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = PaperOutline)

                // Meaning Body
                when {
                    card.isLoading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = BrandIndigo,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "正在获取音标与中文释义…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }

                    !card.errorMessage.isNullOrBlank() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = card.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = WordRemarkRedText
                            )
                            TextButton(onClick = onRetry) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("重试查询")
                            }
                        }
                    }

                    card.definition != null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (card.definition.partOfSpeech.isNotBlank()) {
                                    Surface(
                                        color = BrandIndigoContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = card.definition.partOfSpeech,
                                            color = BrandIndigo,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = card.definition.chineseMeaning,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (card.definition.contextNote.isNotBlank()) {
                                Surface(
                                    color = PaperSurfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "语境释义",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                        Text(
                                            text = card.definition.contextNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (card.sentenceContext.isNotBlank()) {
                    Text(
                        text = "原文：\"${card.sentenceContext}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        fontFamily = FontFamily.Serif,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onUnselect) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            tint = InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("取消标记", color = InkSecondary)
                    }

                    Text(
                        text = "点右上角 × 关闭即完成选词",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
        }
    }
}
