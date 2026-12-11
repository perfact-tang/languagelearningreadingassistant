package com.vibecodingjapan.llrassistant.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseUser
import com.vibecodingjapan.llrassistant.data.model.GeminiUserConfig
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.UserProfile
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmber
import com.vibecodingjapan.llrassistant.ui.theme.AccentAmberSoft
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurfaceVariant
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenBg
import com.vibecodingjapan.llrassistant.ui.theme.WordNewGreenText
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedBg
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountDialog(
    user: FirebaseUser?,
    profile: UserProfile?,
    geminiConfig: GeminiUserConfig,
    hasDecryptedKey: Boolean,
    availableModels: List<String>,
    geminiKeyBusy: Boolean,
    geminiKeyError: String?,
    geminiKeyNotice: String?,
    speechAccent: SpeechAccent,
    onSaveApiKey: (plainKey: String, modelName: String) -> Unit,
    onClearApiKey: () -> Unit,
    onSelectModel: (String) -> Unit,
    onResetUsageStats: () -> Unit,
    onClearGeminiFeedback: () -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var apiKeyInput by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var editingKey by remember(hasDecryptedKey) { mutableStateOf(!hasDecryptedKey) }
    var confirmClearKey by remember { mutableStateOf(false) }
    var confirmResetStats by remember { mutableStateOf(false) }

    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val lastUsedText = remember(geminiConfig.lastUsedAt) {
        if (geminiConfig.lastUsedAt > 0L) {
            SimpleDateFormat("MM/dd HH:mm", Locale.CHINA).format(Date(geminiConfig.lastUsedAt))
        } else {
            "尚无调用记录"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .heightIn(max = 720.dp)
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PaperSurface),
            border = BorderStroke(1.dp, PaperOutline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "账号与朗读设置",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }

                // 1. Account Info
                Surface(
                    color = PaperSurfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = profile?.displayName?.ifBlank { "语言学习者" } ?: "语言学习者",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = user?.email?.ifBlank { "已登录账号" } ?: "已登录账号",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                HorizontalDivider(color = PaperOutline)

                // 2. Gemini API Key Vault (Encrypted in Firestore)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = BrandIndigo,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Gemini API Key",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                        }

                        Surface(
                            color = if (hasDecryptedKey) WordNewGreenBg else AccentAmberSoft,
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (hasDecryptedKey) "已加密保存" else "未配置",
                                color = if (hasDecryptedKey) WordNewGreenText else AccentAmber,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "输入您自己的 Google AI Studio Gemini API Key，应用将使用 AES-256-GCM 加密后存入您的私有云端文档，仅在本机登录态下解密调用。",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    if (hasDecryptedKey && !editingKey) {
                        Surface(
                            color = PaperSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = WordNewGreenText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = geminiConfig.keyFingerprint.ifBlank { "已配置加密密钥" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkPrimary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    TextButton(onClick = {
                                        editingKey = true
                                        onClearGeminiFeedback()
                                    }) {
                                        Text("更换", color = BrandIndigo)
                                    }
                                    TextButton(onClick = { confirmClearKey = true }) {
                                        Text("清除", color = WordRemarkRedText)
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = editingKey || !hasDecryptedKey) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = apiKeyInput,
                                onValueChange = {
                                    apiKeyInput = it
                                    onClearGeminiFeedback()
                                },
                                label = { Text("粘贴 Gemini API Key (AIza...)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { keyVisible = !keyVisible }) {
                                        Icon(
                                            imageVector = if (keyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "切换显示"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        onSaveApiKey(apiKeyInput, geminiConfig.modelName)
                                        apiKeyInput = ""
                                    },
                                    enabled = !geminiKeyBusy && apiKeyInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                                ) {
                                    if (geminiKeyBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("验证并加密中…")
                                    } else {
                                        Text("验证并加密保存")
                                    }
                                }

                                if (hasDecryptedKey) {
                                    OutlinedButton(
                                        onClick = {
                                            editingKey = false
                                            apiKeyInput = ""
                                        },
                                        modifier = Modifier.height(44.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("取消")
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = BrandIndigo,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("前往 Google AI Studio 获取 API Key", color = BrandIndigo)
                            }
                        }
                    }

                    // Model picker chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "使用模型（当前：${geminiConfig.modelName}）",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        val modelChoices = remember(availableModels, geminiConfig.modelName) {
                            (listOf(geminiConfig.modelName) + GeminiUserConfig.PRESET_MODELS + availableModels)
                                .distinct()
                                .take(6)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            modelChoices.forEach { model ->
                                val selected = geminiConfig.modelName == model
                                Surface(
                                    onClick = { onSelectModel(model) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) BrandIndigo else PaperSurfaceVariant
                                ) {
                                    Text(
                                        text = model,
                                        color = if (selected) Color.White else InkSecondary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = !geminiKeyError.isNullOrBlank()) {
                        Surface(
                            color = WordRemarkRedBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = geminiKeyError.orEmpty(),
                                color = WordRemarkRedText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = !geminiKeyNotice.isNullOrBlank()) {
                        Surface(
                            color = WordNewGreenBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = geminiKeyNotice.orEmpty(),
                                color = WordNewGreenText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = PaperOutline)

                // 3. Gemini API Usage Dashboard
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = BrandIndigo,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Gemini API 使用情况",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                        }

                        if (geminiConfig.totalRequests > 0) {
                            TextButton(onClick = { confirmResetStats = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = InkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("清零统计", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UsageSummaryTile(
                            title = "今日用量",
                            primaryValue = "${numberFmt.format(geminiConfig.todayTotalTokens)} tok",
                            subtitle = "调用 ${geminiConfig.todayRequests} 次",
                            bgColor = BrandIndigoContainer,
                            accentColor = BrandIndigo,
                            modifier = Modifier.weight(1f)
                        )
                        UsageSummaryTile(
                            title = "累计用量",
                            primaryValue = "${numberFmt.format(geminiConfig.totalTokens)} tok",
                            subtitle = "调用 ${geminiConfig.totalRequests} 次",
                            bgColor = PaperSurfaceVariant,
                            accentColor = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = PaperSurfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UsageDetailRow("书页 OCR 识别", "${geminiConfig.ocrRequests} 次")
                            UsageDetailRow("单词释义查询", "${geminiConfig.lookupRequests} 次")
                            UsageDetailRow("累计输入 Tokens (Prompt)", numberFmt.format(geminiConfig.promptTokens))
                            UsageDetailRow("累计输出 Tokens (Output)", numberFmt.format(geminiConfig.candidatesTokens))
                            UsageDetailRow(
                                "最近一次调用",
                                if (geminiConfig.lastUsedAt > 0L) {
                                    "$lastUsedText (${numberFmt.format(geminiConfig.lastCallTokens)} tok)"
                                } else {
                                    lastUsedText
                                }
                            )
                        }
                    }

                    Text(
                        text = "以上为本 App 根据每次 Gemini 返回的 usageMetadata 实时统计并同步至云端的精确用量；官方剩余额度、速率限制与账单请前往 Google AI Studio 查看。",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/usage"))
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PaperOutline)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = BrandIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("打开 Google AI Studio 官方用量与配额页", color = BrandIndigo, style = MaterialTheme.typography.labelMedium)
                    }
                }

                HorizontalDivider(color = PaperOutline)

                // 4. English Speech Accent Setting
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "英语单词朗读口音",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeechAccent.entries.forEach { accent ->
                            val selected = speechAccent == accent
                            Surface(
                                onClick = { onSelectAccent(accent) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) BrandIndigoContainer else PaperSurfaceVariant,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) BrandIndigo else PaperOutline
                                )
                            ) {
                                Text(
                                    text = "${accent.label}英语",
                                    color = if (selected) BrandIndigo else InkSecondary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "日语词汇将自动使用标准日语语音（ja-JP）朗读",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }

                HorizontalDivider(color = PaperOutline)

                // 5. Sign Out
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFECDD3))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = WordRemarkRedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("退出登录", color = WordRemarkRedText, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (confirmClearKey) {
        AlertDialog(
            onDismissRequest = { confirmClearKey = false },
            title = { Text("清除已保存的 Gemini API Key？") },
            text = { Text("清除后将无法继续扫描识别书页或查询新词释义，直到您重新配置新的 API Key。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearApiKey()
                        editingKey = true
                        confirmClearKey = false
                    }
                ) {
                    Text("确认清除", color = WordRemarkRedText)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearKey = false }) { Text("取消") }
            }
        )
    }

    if (confirmResetStats) {
        AlertDialog(
            onDismissRequest = { confirmResetStats = false },
            title = { Text("清零 Gemini 用量统计？") },
            text = { Text("仅重置本 App 内的统计计数，不会影响您在 Google AI Studio 的实际配额与账单。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetUsageStats()
                        confirmResetStats = false
                    }
                ) {
                    Text("确认清零", color = WordRemarkRedText)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetStats = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun UsageSummaryTile(
    title: String,
    primaryValue: String,
    subtitle: String,
    bgColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun UsageDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = InkPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
