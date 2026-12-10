package com.vibecodingjapan.llrassistant.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.vibecodingjapan.llrassistant.data.model.CapturedPage
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperBackground
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText
import com.vibecodingjapan.llrassistant.ui.viewmodel.ProcessingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchPreviewScreen(
    pages: List<CapturedPage>,
    targetLanguage: StudyLanguage,
    draftTitle: String,
    processing: ProcessingState,
    onLanguageChange: (StudyLanguage) -> Unit,
    onTitleChange: (String) -> Unit,
    onMovePage: (fromIndex: Int, toIndex: Int) -> Unit,
    onDeletePage: (String) -> Unit,
    onAddMoreCamera: () -> Unit,
    onAddMoreGallery: (List<Uri>) -> Unit,
    onConfirmAndRecognize: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    var inspectedPage by remember { mutableStateOf<CapturedPage?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddMoreGallery(uris)
        }
    }

    Scaffold(
        containerColor = PaperBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "书页预览与排序",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "按此顺序提取${targetLanguage.displayName}内容（共 ${pages.size} 页）",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !processing.isProcessing) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PaperBackground)
            )
        },
        bottomBar = {
            Surface(
                color = PaperSurface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, PaperOutline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddMoreCamera,
                            enabled = !processing.isProcessing,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PaperOutline)
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("补拍书页", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !processing.isProcessing,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PaperOutline)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("相册添加", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Button(
                        onClick = onConfirmAndRecognize,
                        enabled = pages.isNotEmpty() && !processing.isProcessing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pages.isEmpty()) "请先添加至少 1 张书页" else "确认顺序并识别${targetLanguage.displayName}（${pages.size} 页）",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "识别目标语言（先选定语言再识别，节省 Token 且独立入库）",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        LanguageSelectorBar(
                            selectedLanguage = targetLanguage,
                            onSelectLanguage = onLanguageChange,
                            enabled = !processing.isProcessing
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = onTitleChange,
                        label = { Text("本次学习标题（如书名 / 章节）") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!processing.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = WordRemarkRedBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = processing.errorMessage,
                                    color = WordRemarkRedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onClearError) {
                                    Icon(Icons.Rounded.Close, contentDescription = "关闭提示", tint = WordRemarkRedText)
                                }
                            }
                        }
                    }
                }

                if (pages.isEmpty()) {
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
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("暂无书页图片", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "点击下方「补拍书页」或「相册添加」来添加${targetLanguage.displayName}资料照片。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(pages, key = { _, page -> page.id }) { index, page ->
                        PreviewPageItemCard(
                            page = page,
                            displayNumber = index + 1,
                            isFirst = index == 0,
                            isLast = index == pages.lastIndex,
                            onInspect = { inspectedPage = page },
                            onMoveUp = { onMovePage(index, index - 1) },
                            onMoveDown = { onMovePage(index, index + 1) },
                            onDelete = { onDeletePage(page.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // Processing Progress Overlay
            if (processing.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xB8141824)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = PaperSurface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(BrandIndigoContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = BrandIndigo,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "正在识别书页${targetLanguage.displayName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = processing.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            val progress = (processing.completedSteps.toFloat() / processing.totalSteps.coerceAtLeast(1).toFloat())
                                .coerceIn(0.05f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = BrandIndigo,
                                trackColor = BrandIndigoContainer
                            )
                            Text(
                                text = "按页面顺序上传至 Firebase Storage 并提取${targetLanguage.displayName}文本",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // Full-screen photo inspection dialog
    inspectedPage?.let { page ->
        Dialog(
            onDismissRequest = { inspectedPage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.95f))
                    .clickable { inspectedPage = null }
            ) {
                AsyncImage(
                    model = page.uri,
                    contentDescription = "书页大图预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { inspectedPage = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭预览", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PreviewPageItemCard(
    page: CapturedPage,
    displayNumber: Int,
    isFirst: Boolean,
    isLast: Boolean,
    onInspect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PaperSurface),
        border = BorderStroke(1.dp, PaperOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 86.dp, height = 112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFECE8DF))
                    .clickable(onClick = onInspect)
            ) {
                AsyncImage(
                    model = page.uri,
                    contentDescription = "第 $displayNumber 页",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = BrandIndigo,
                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = "#$displayNumber",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "放大查看",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "第 $displayNumber 页",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = "点击图片可查看大图，使用右侧按钮调整识别先后顺序。",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onMoveUp,
                        enabled = !isFirst,
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isFirst) BrandIndigoContainer else Color(0xFFF2EFE9)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "上移",
                                tint = if (!isFirst) BrandIndigo else InkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "上移",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!isFirst) BrandIndigo else InkMuted
                            )
                        }
                    }

                    Surface(
                        onClick = onMoveDown,
                        enabled = !isLast,
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isLast) BrandIndigoContainer else Color(0xFFF2EFE9)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "下移",
                                tint = if (!isLast) BrandIndigo else InkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "下移",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!isLast) BrandIndigo else InkMuted
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除此页",
                    tint = WordRemarkRedText
                )
            }
        }
    }
}
