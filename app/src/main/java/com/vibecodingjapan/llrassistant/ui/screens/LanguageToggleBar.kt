package com.vibecodingjapan.llrassistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vibecodingjapan.llrassistant.data.model.StudyLanguage
import com.vibecodingjapan.llrassistant.ui.theme.BrandIndigo
import com.vibecodingjapan.llrassistant.ui.theme.InkSecondary
import com.vibecodingjapan.llrassistant.ui.theme.PaperOutline
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurface
import com.vibecodingjapan.llrassistant.ui.theme.PaperSurfaceVariant

@Composable
fun LanguageSelectorBar(
    selectedLanguage: StudyLanguage,
    onSelectLanguage: (StudyLanguage) -> Unit,
    modifier: Modifier = Modifier,
    englishCount: Int? = null,
    japaneseCount: Int? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PaperSurfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StudyLanguage.entries.forEach { lang ->
            val selected = selectedLanguage == lang
            val count = when (lang) {
                StudyLanguage.ENGLISH -> englishCount
                StudyLanguage.JAPANESE -> japaneseCount
            }
            val label = buildString {
                append(lang.displayName)
                append(" ")
                append(lang.nativeName)
                if (count != null) {
                    append(" ($count)")
                }
            }
            Surface(
                onClick = { if (enabled) onSelectLanguage(lang) },
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = if (selected) PaperSurface else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, PaperOutline) else null,
                shadowElevation = if (selected) 1.dp else 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) BrandIndigo else InkSecondary
                    )
                }
            }
        }
    }
}
