package com.vibecodingjapan.llrassistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vibecodingjapan.llrassistant.data.model.SortDirection
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.VocabFilter
import com.vibecodingjapan.llrassistant.data.model.VocabSortField
import com.vibecodingjapan.llrassistant.data.model.VocabWord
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
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBg
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenText
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleBg
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleText
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText

@Composable
fun VocabularyBookScreen(
    selectedLanguage: StudyLanguage,
    vocabulary: List<VocabWord>,
    englishVocabCount: Int,
    japaneseVocabCount: Int,
    query: String,
    filter: VocabFilter,
    sortField: VocabSortField,
    sortDirection: SortDirection,
    speechAccent: SpeechAccent,
    speakingWord: String?,
    onSelectLanguage: (StudyLanguage) -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (VocabFilter) -> Unit,
    onSortFieldChange: (VocabSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onSpeakWord: (String, StudyLanguage) -> Unit,
    onToggleAccent: (SpeechAccent) -> Unit,
    onDeleteWord: (StudyLanguage, String) -> Unit
) {
    val displayedWords = remember(vocabulary, query, filter, sortField, sortDirection) {
        TextTokenizer.filterAndSortVocabulary(
            words = vocabulary,
            query = query,
            filter = filter,
            sortField = sortField,
            direction = sortDirection
        )
    }

    val listState = rememberLazyListState()
    var showContextSentence by remember { mutableStateOf(true) }
    var detailWord by remember { mutableStateOf<VocabWord?>(null) }
    var pendingDeleteWord by remember { mutableStateOf<VocabWord?>(null) }

    // Always scroll back to the top when sort order, filter, search, or language changes
    // so LazyColumn doesn't stay anchored to the previously visible item key.
    LaunchedEffect(selectedLanguage, sortField, sortDirection, filter, query) {
        if (displayedWords.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val directionBadgeText = remember(sortField, sortDirection) {
        when (sortField) {
            VocabSortField.MARK_COUNT, VocabSortField.APPEARANCE_COUNT ->
                if (sortDirection == SortDirection.DESC) "多→少" else "少→多"
            VocabSortField.RECENT ->
                if (sortDirection == SortDirection.DESC) "新→旧" else "旧→新"
            VocabSortField.ALPHABETICAL ->
                if (sortDirection == SortDirection.ASC) "A→Z" else "Z→A"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBackground)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${selectedLanguage.displayName}单词本",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary
                )
                Text(
                    text = "累计 ${vocabulary.size} 词 · 当前 ${displayedWords.size} 词 · ${sortField.label} ($directionBadgeText)",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (selectedLanguage == StudyLanguage.ENGLISH) {
                Surface(
                    onClick = {
                        val next = if (speechAccent == SpeechAccent.US) SpeechAccent.UK else SpeechAccent.US
                        onToggleAccent(next)
                    },
                    shape = CircleShape,
                    color = BrandIndigoContainer
                ) {
                    Text(
                        text = "${speechAccent.label}发音",
                        color = BrandIndigo,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = BrandIndigoContainer
                ) {
                    Text(
                        text = "日语发音",
                        color = BrandIndigo,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Independent EN / JA Vocabulary Bank Switcher
        LanguageSelectorBar(
            selectedLanguage = selectedLanguage,
            onSelectLanguage = onSelectLanguage,
            englishCount = englishVocabCount,
            japaneseCount = japaneseVocabCount,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    if (selectedLanguage == StudyLanguage.ENGLISH) {
                        "搜索英语单词或中文释义…"
                    } else {
                        "搜索日语词汇、假名读音或中文释义…"
                    }
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清除搜索")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter Chips + Show Context Sentence Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VocabFilter.entries.forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { onFilterChange(item) },
                    label = { Text(item.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandIndigoContainer,
                        selectedLabelColor = BrandIndigo
                    )
                )
            }

            FilterChip(
                selected = showContextSentence,
                onClick = { showContextSentence = !showContextSentence },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("例句") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = WordPrevPurpleBg,
                    selectedLabelColor = WordPrevPurpleText,
                    selectedLeadingIconColor = WordPrevPurpleText
                )
            )
        }

        // Sort Controls Bar: tapping active field toggles order; direction button clearly shows order
        Surface(
            color = PaperSurface,
            border = BorderStroke(1.dp, PaperOutline),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VocabSortField.entries.forEach { field ->
                        val selected = sortField == field
                        Surface(
                            onClick = { onSortFieldChange(field) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) BrandIndigo else PaperSurfaceVariant
                        ) {
                            Text(
                                text = field.label,
                                color = if (selected) Color.White else InkSecondary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Asc / Desc Toggle with explicit semantic label
                Surface(
                    onClick = onToggleSortDirection,
                    shape = RoundedCornerShape(10.dp),
                    color = BrandIndigoContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (sortDirection == SortDirection.DESC) {
                                Icons.Rounded.ArrowDownward
                            } else {
                                Icons.Rounded.ArrowUpward
                            },
                            contentDescription = "切换正序或倒序",
                            tint = BrandIndigo,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = directionBadgeText,
                            color = BrandIndigo,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Vocabulary List
        if (displayedWords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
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
                            imageVector = Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = BrandIndigo,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = if (vocabulary.isEmpty()) "${selectedLanguage.displayName}单词本还是空的" else "没有匹配的生词",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = if (vocabulary.isEmpty()) {
                            "完成阅读并保存标记的生词后，系统会自动记录每个词在不同批次中被标记的次数与出现次数。"
                        } else {
                            "试试更换关键词或切换筛选条件。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedWords, key = { it.wordKey }) { item ->
                    VocabBookCard(
                        word = item,
                        showContextSentence = showContextSentence,
                        isSpeaking = speakingWord == item.wordKey || speakingWord == item.word.lowercase(),
                        onSpeak = { onSpeakWord(item.word, item.language) },
                        onClick = { detailWord = item },
                        modifier = Modifier.animateItem()
                    )
                }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }

    // Word Detail Dialog
    detailWord?.let { word ->
        Dialog(onDismissRequest = { detailWord = null }) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PaperSurface),
                border = BorderStroke(1.dp, PaperOutline)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = if (word.language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif,
                                color = InkPrimary
                            )
                            if (word.phonetic.isNotBlank()) {
                                Text(
                                    text = word.phonetic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BrandIndigo
                                )
                            }
                        }

                        Surface(
                            onClick = { onSpeakWord(word.word, word.language) },
                            shape = CircleShape,
                            color = BrandIndigoContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "朗读",
                                    tint = BrandIndigo
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CountPill(
                            text = "不同批次被标记 ${word.markCount} 次",
                            bg = if (word.markCount >= 2) WordRemarkRedBg else WordNewGreenBg,
                            fg = if (word.markCount >= 2) WordRemarkRedText else WordNewGreenText
                        )
                        CountPill(
                            text = "阅读中出现 ${word.appearanceCount} 次",
                            bg = WordPrevPurpleBg,
                            fg = WordPrevPurpleText
                        )
                    }

                    HorizontalDivider(color = PaperOutline)

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (word.partOfSpeech.isNotBlank()) {
                            Surface(color = BrandIndigoContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = word.partOfSpeech,
                                    color = BrandIndigo,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = word.chineseMeaning,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                    }

                    if (word.contextNote.isNotBlank()) {
                        Surface(
                            color = PaperSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = word.contextNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (word.contextSentence.isNotBlank()) {
                        Text(
                            text = "最近例句：\"${word.contextSentence}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            fontFamily = if (word.language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                pendingDeleteWord = word
                                detailWord = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = WordRemarkRedText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("移出生词本", color = WordRemarkRedText)
                        }

                        TextButton(onClick = { detailWord = null }) {
                            Text("关闭", color = BrandIndigo, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingDeleteWord?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWord = null },
            title = { Text("移出生词本？") },
            text = { Text("确定要从单词本中删除「${target.word}」及其累计统计吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWord(target.language, target.wordKey)
                        pendingDeleteWord = null
                    }
                ) {
                    Text("确认移出", color = WordRemarkRedText)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWord = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun VocabBookCard(
    word: VocabWord,
    showContextSentence: Boolean,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val markBadgeBg = when {
        word.markCount >= 3 -> WordRemarkRedBg
        word.markCount == 2 -> WordPrevPurpleBg
        else -> WordNewGreenBg
    }
    val markBadgeFg = when {
        word.markCount >= 3 -> WordRemarkRedText
        word.markCount == 2 -> WordPrevPurpleText
        else -> WordNewGreenText
    }
    val wordFont = if (word.language == StudyLanguage.JAPANESE) FontFamily.SansSerif else FontFamily.Serif

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PaperSurface),
        border = BorderStroke(1.dp, PaperOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = word.word,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = wordFont,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        if (word.phonetic.isNotBlank()) {
                            Text(
                                text = word.phonetic,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandIndigo,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            if (word.partOfSpeech.isNotBlank()) append("${word.partOfSpeech} ")
                            append(word.chineseMeaning)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CountPill(text = "被选 ${word.markCount} 次", bg = markBadgeBg, fg = markBadgeFg)
                        CountPill(text = "出现 ${word.appearanceCount} 次", bg = PaperSurfaceVariant, fg = InkSecondary)
                    }
                }

                Surface(
                    onClick = onSpeak,
                    shape = CircleShape,
                    color = if (isSpeaking) BrandIndigo else BrandIndigoContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "朗读 ${word.word}",
                            tint = if (isSpeaking) Color.White else BrandIndigo,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (showContextSentence && word.contextSentence.isNotBlank()) {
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

@Composable
private fun CountPill(
    text: String,
    bg: Color,
    fg: Color
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
