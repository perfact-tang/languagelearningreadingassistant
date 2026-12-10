package com.vibecodingjapan.llrassistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.google.firebase.auth.FirebaseUser
import com.vibecodingjapan.llrassistant.data.model.SpeechAccent
import com.vibecodingjapan.llrassistant.data.model.UserProfile
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigoContainer
import com.vibecodingjapan.llrassistant.ui.theme.InkMuted
import com.vibecodingjapan.llrassistant.ui.theme.InkPrimary
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurfaceVariant
import com.vibecodingjapan.llrassistant.ui.theme.WordRemarkRedText

@Composable
fun AccountDialog(
    user: FirebaseUser?,
    profile: UserProfile?,
    speechAccent: SpeechAccent,
    onSelectAccent: (SpeechAccent) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PaperSurface),
            border = BorderStroke(1.dp, PaperOutline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "账号与朗读设置",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }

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
                            text = user?.email?.ifBlank { "已登录 Firebase 账号" } ?: "已登录 Firebase 账号",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                // English Speech Accent Setting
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
}
