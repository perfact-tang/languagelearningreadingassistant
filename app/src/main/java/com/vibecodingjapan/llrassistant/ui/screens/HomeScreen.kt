package com.vibecodingjapan.llrassistant.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.vibecodingjapan.llrassistant.data.model.ReadingSession
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.data.model.UserProfile
import com.vibecodingjapan.llrassistant.data.model.VocabWord
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmber
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmberSoft
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmber
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmberSoft
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmber
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmberSoft
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoDark
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperBackground
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBg
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenText
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleBg
import com.vibecodingjapan.llrassistant.ui.theme.WordPrevPurpleText
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    geminiConfigLoaded: Boolean,
    hasGeminiApiKey: Boolean,
    selectedLanguage: StudyLanguage,
    sessions: List<ReadingSession>,
    vocabulary: List<VocabWord>,
    englishVocabCount: Int,
    japaneseVocabCount: Int,
    onSelectLanguage: (StudyLanguage) -> Unit,
    onStartCameraCapture: () -> Unit,
    onImportFromGallery: (List<android.net.Uri>) -> Unit,
    onOpenSessionReading: (ReadingSession) -> Unit,
    onOpenSessionExtracted: (ReadingSession) -> Unit,
    onDeleteSession: (ReadingSession) -> Unit,
    onOpenVocabularyTab: () -> Unit,
    onOpenAccountDialog: () -> Unit
) {
    var sessionPendingDelete by remember { mutableStateOf<ReadingSession?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportFromGallery(uris)
        }
    }

    val repeatedWordCount = remember(vocabulary) {
        vocabulary.count { it.markCount >= 2 }
    }

    val heroGradient = remember(selectedLanguage) {
        when (selectedLanguage) {
            StudyLanguage.ENGLISH -> listOf(BrandIndigo, BrandIndigoDark, Color(0xFF1F2764))
            StudyLanguage.JAPANESE -> listOf(Color(0xFF8B2E4A), Color(0xFF6B213C), Color(0xFF47152B))
        }
    }

    val accentColor = if (selectedLanguage == StudyLanguage.ENGLISH) BrandIndigo else Color(0xFF8B2E4A)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBackground),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top greeting header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "阅词书房",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val name = userProfile?.displayName?.ifBlank { "语言学习者" } ?: "语言学习者"
                    Text(
                        text = "你好，$name · 当前为${selectedLanguage.displayName}独立词库",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }

                Surface(
                    onClick = onOpenAccountDialog,
                    shape = CircleShape,
                    color = PaperSurface,
                    border = BorderStroke(1.dp, PaperOutline),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = "账号与设置",
                            tint = BrandIndigo
                        )
                    }
                }
            }
        }

        // Prompt user to configure their own Gemini API Key if not yet set
        if (geminiConfigLoaded && !hasGeminiApiKey) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentAmberSoft),
                    border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(AccentAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = AccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "请先配置您的 Gemini API Key",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "密钥经加密保存在您的云端账户中，配置后即可扫描识别与查词。",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Button(
                            onClick = onOpenAccountDialog,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
                        ) {
                            Text("去配置", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Target Language Selector (Choose before scanning to save tokens & isolate vocabularies)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "选择扫描与学习语言（词库完全独立）",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                LanguageSelectorBar(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                    englishCount = englishVocabCount,
                    japaneseCount = japaneseVocabCount
                )
            }
        }

        // Hero Action Card: Start a new photo reading session in selected language
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(colors = heroGradient))
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Gemini ${selectedLanguage.displayName}书页识别",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = "拍下${selectedLanguage.displayName}资料\n逐词点选，沉淀生词",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (selectedLanguage == StudyLanguage.ENGLISH) {
                            "按顺序拍摄多页英文书页，精准提取英文正文、IPA 音标与中文释义，并自动高亮历次生词。"
                        } else {
                            "支持竖排/横排日语资料扫描，智能分词并标注假名读音与中文释义，独立沉淀日语生词本。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartCameraCapture,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = accentColor
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "拍照学${selectedLanguage.displayName}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "相册导入",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Stats Row (scoped strictly to selectedLanguage)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatMetricCard(
                    title = "${selectedLanguage.displayName}生词",
                    value = vocabulary.size.toString(),
                    icon = Icons.Rounded.BookmarkAdded,
                    iconBg = BrandIndigoContainer,
                    iconTint = BrandIndigo,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVocabularyTab
                )
                StatMetricCard(
                    title = "多次标记",
                    value = repeatedWordCount.toString(),
                    icon = Icons.Rounded.Whatshot,
                    iconBg = WordRemarkRedBg,
                    iconTint = WordRemarkRedText,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVocabularyTab
                )
                StatMetricCard(
                    title = "${selectedLanguage.displayName}批次",
                    value = sessions.size.toString(),
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    iconBg = WordPrevPurpleBg,
                    iconTint = WordPrevPurpleText,
                    modifier = Modifier.weight(1f),
                    onClick = {}
                )
            }
        }

        // Section Header: Recent Reading Sessions for selectedLanguage
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "最近${selectedLanguage.displayName}阅读批次",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                if (sessions.isNotEmpty()) {
                    Text(
                        text = "共 ${sessions.size} 次",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PaperSurface),
                    border = BorderStroke(1.dp, PaperOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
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
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = BrandIndigo,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "还没有${selectedLanguage.displayName}书页阅读记录",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "点击上方「拍照学${selectedLanguage.displayName}」或「相册导入」，拍下${selectedLanguage.displayName}书页即可开始逐词点选学习。",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                SessionHistoryCard(
                    session = session,
                    onOpenReading = { onOpenSessionReading(session) },
                    onOpenExtracted = { onOpenSessionExtracted(session) },
                    onDeleteClick = { sessionPendingDelete = session }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    sessionPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { sessionPendingDelete = null },
            title = { Text("删除该次学习记录？") },
            text = {
                Text("将删除「${target.title}」的书页图片与阅读文本，已保存到${target.language.displayName}生词本的单词记录仍会保留。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(target)
                        sessionPendingDelete = null
                    }
                ) {
                    Text("确认删除", color = WordRemarkRedText)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionPendingDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PaperSurface),
        border = BorderStroke(1.dp, PaperOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary
            )
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: ReadingSession,
    onOpenReading: () -> Unit,
    onOpenExtracted: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val firstImageUrl = session.pages.firstOrNull()?.imageUrl.orEmpty()
    val formattedDate = remember(session.createdAt) {
        if (session.createdAt > 0L) {
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.CHINA).format(Date(session.createdAt))
        } else {
            "刚刚"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReading),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PaperSurface),
        border = BorderStroke(1.dp, PaperOutline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (firstImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = firstImageUrl,
                        contentDescription = "书页缩略图",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 58.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFECE8DF))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandIndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = BrandIndigo
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$formattedDate · ${session.pageCount} 页 · 约 ${session.totalWordCount} 词",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isSaved = session.status == ReadingSession.STATUS_SAVED
                        Surface(
                            color = if (isSaved) WordNewGreenBg else BrandIndigoContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isSaved) "已抽出 ${session.selectedWordKeys.size} 个生词" else "待继续选词",
                                color = if (isSaved) WordNewGreenText else BrandIndigo,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (session.reMarkedWordKeys.isNotEmpty()) {
                            Surface(
                                color = WordRemarkRedBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "重标 ${session.reMarkedWordKeys.size}",
                                    color = WordRemarkRedText,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除记录",
                        tint = InkMuted
                    )
                }
            }

            if (session.selectedWordKeys.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenReading,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, PaperOutline)
                    ) {
                        Text("回到原文阅读", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                    }
                    Button(
                        onClick = onOpenExtracted,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandIndigoContainer,
                            contentColor = BrandIndigo
                        )
                    ) {
                        Text("查看抽出词页", style = MaterialTheme.typography.labelMedium)
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
