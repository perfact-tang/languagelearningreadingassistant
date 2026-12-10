package com.vibecodingjapan.llrassistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecodingjapan.llrassistant.data.model.ReadingSession
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperBackground
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurfaceVariant
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBg
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenText
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleBg
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleText
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText

/**
 * Post-session extracted words review screen showing the words selected in the current reading batch.
 * Global cumulative browsing and sorting lives in VocabularyBookScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractedWordsScreen(
    focusSession: ReadingSession?,
    allVocabulary: List<VocabWord>,
    speechAccent: SpeechAccent,
    speakingWord: String?,
    onBack: () -> Unit,
    onSpeakWord: (String, StudyLanguage) -> Unit,
    onToggleAccent: (SpeechAccent) -> Unit,
    onStartNewCapture: () -> Unit,
    onOpenVocabBook: () -> Unit
) {
    val activeLanguage = focusSession?.language ?: StudyLanguage.ENGLISH
    val vocabByKey = remember(allVocabulary) { allVocabulary.associateBy { it.wordKey } }

    val sessionWords = remember(focusSession, vocabByKey) {
        focusSession?.selectedWordKeys?.mapNotNull { key -> vocabByKey[key] }.orEmpty()
    }
    val reMarkedSet = remember(focusSession) { focusSession?.reMarkedWordKeys?.toSet().orEmpty() }

    Scaffold(
        containerColor = PaperBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "本次${activeLanguage.displayName}抽出词页",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "${focusSession?.title ?: "${activeLanguage.displayName}阅读"} · 共 ${sessionWords.size} 词",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (activeLanguage == StudyLanguage.ENGLISH) {
                        Surface(
                            onClick = {
                                val next = if (speechAccent == SpeechAccent.US) SpeechAccent.UK else SpeechAccent.US
                                onToggleAccent(next)
                            },
                            shape = CircleShape,
                            color = BrandIndigoContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = "${speechAccent.label}发音",
                                color = BrandIndigo,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = BrandIndigoContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = "日语发音",
                                color = BrandIndigo,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperBackground)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (sessionWords.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = PaperSurface),
                        border = BorderStroke(1.dp, PaperOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(BrandIndigoContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = BrandIndigo,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "本次阅读没有标记生词",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "全部已保存的${activeLanguage.displayName}生词都汇总在底部「单词本」中，可随时按次数排序复习。",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onOpenVocabBook,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("前往${activeLanguage.displayName}单词本 (${allVocabulary.size})")
                            }
                        }
                    }
                }
            } else {
                items(sessionWords, key = { it.wordKey }) { word ->
                    ExtractedWordCard(
                        word = word,
                        isSpeaking = speakingWord == word.wordKey || speakingWord == word.word.lowercase(),
                        isReMarkedBadge = word.wordKey in reMarkedSet,
                        onSpeak = { onSpeakWord(word.word, word.language) }
                    )
                }

                // Bottom Action Strip
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onStartNewCapture,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PaperOutline)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("继续拍新书页")
                        }
                        Button(
                            onClick = onOpenVocabBook,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("全部单词本 (${allVocabulary.size})")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun ExtractedWordCard(
    word: VocabWord,
    isSpeaking: Boolean,
    isReMarkedBadge: Boolean,
    onSpeak: () -> Unit
) {
    val wordFont = if (word.language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PaperSurface),
        border = BorderStroke(1.dp, PaperOutline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = word.word,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = wordFont,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        val pillBg = when {
                            isReMarkedBadge || word.markCount >= 3 -> WordRemarkRedBg
                            word.markCount == 2 -> WordPrevPurpleBg
                            else -> WordNewGreenBg
                        }
                        val pillText = when {
                            isReMarkedBadge || word.markCount >= 3 -> WordRemarkRedText
                            word.markCount == 2 -> WordPrevPurpleText
                            else -> WordNewGreenText
                        }
                        Surface(color = pillBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "已标 ${word.markCount} 次",
                                color = pillText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (word.phonetic.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = word.phonetic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandIndigo
                        )
                    }
                }

                // Pronounce Button
                Surface(
                    onClick = onSpeak,
                    shape = CircleShape,
                    color = if (isSpeaking) BrandIndigo else BrandIndigoContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "朗读 ${word.word}",
                            tint = if (isSpeaking) Color.White else BrandIndigo,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // Part of Speech + Chinese Explanation
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (word.partOfSpeech.isNotBlank()) {
                    Surface(
                        color = PaperSurfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = word.partOfSpeech,
                            color = InkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = word.chineseMeaning,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (word.contextSentence.isNotBlank()) {
                Text(
                    text = "“${word.contextSentence}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    fontFamily = wordFont,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
