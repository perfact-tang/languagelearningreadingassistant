package com.vibecodingjapan.llrassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LlrColorScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = BrandIndigoContainer,
    onPrimaryContainer = BrandOnIndigoContainer,
    secondary = AccentAmber,
    onSecondary = Color.White,
    secondaryContainer = AccentAmberSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = SoftLavender,
    onTertiary = Color.White,
    tertiaryContainer = WordPrevPurpleBg,
    onTertiaryContainer = WordPrevPurpleText,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = PaperOutline,
    outlineVariant = Color(0xFFEBE6DC),
    error = DangerRed,
    onError = Color.White,
    errorContainer = WordRemarkRedBg,
    onErrorContainer = WordRemarkRedText
)

@Composable
fun LlrAssistantTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LlrColorScheme,
        typography = AppTypography,
        content = content
    )
}
