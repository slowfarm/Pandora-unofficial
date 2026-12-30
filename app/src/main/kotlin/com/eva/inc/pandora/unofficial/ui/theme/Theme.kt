package com.eva.inc.pandora.unofficial.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Светлая палитра в духе приложения GWM: белый фон, светло-серые карточки,
// тёмный текст, синий акцент и «холодный» мятный для активных функций.
val Graphite = Color(0xFFF2F4F6)        // фон экранов (light grey)
val Graphite2 = Color(0xFFFFFFFF)       // панели/нижняя навигация (white)
val CardDark = Color(0xFFFFFFFF)        // карточки (white)
val CardDark2 = Color(0xFFF7F8FA)       // вложенные блоки
val SurfaceStroke = Color(0xFFE6E9ED)   // разделители/рамки
val Accent = Color(0xFF2F6BFF)          // синий акцент (GWM)
val AccentSoft = Color(0xFF5B8CFF)
val AccentDim = Color(0xFFE8F0FF)       // светло-синяя подложка
val TextPrimary = Color(0xFF111418)     // почти чёрный текст
val TextSecondary = Color(0xFF6B7480)
val TextTertiary = Color(0xFF9AA2AD)
val Ok = Color(0xFF1DBF73)
val Warn = Color(0xFFF5A623)
val Danger = Color(0xFFE5484D)
val Info = Color(0xFF2F6BFF)

private val LightScheme = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentDim,
    onPrimaryContainer = Color(0xFF1B3FA8),
    secondary = AccentSoft,
    onSecondary = Color.White,
    background = Graphite,
    onBackground = TextPrimary,
    surface = Graphite2,
    onSurface = TextPrimary,
    surfaceVariant = CardDark2,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = CardDark,
    surfaceContainerHigh = CardDark2,
    outline = SurfaceStroke,
    outlineVariant = SurfaceStroke,
    error = Danger,
    onError = Color.White,
)

val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp),
)

object Dimens {
    val screenPadding = 20.dp
    val cardRadius = 24.dp
    val tileRadius = 20.dp
    val buttonHeight = 56.dp
    val gap = 12.dp
    val gapL = 16.dp
    val gapXL = 24.dp
}

@Composable
fun PandoraTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = AppTypography,
        content = content,
    )
}
