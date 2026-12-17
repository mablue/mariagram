package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Authentic Telegram Android Day & Night Blue Palette
val TgBlue = Color(0xFF3390EC)
val TgBlueDeep = Color(0xFF2AABEE)
val TgNightBlueAccent = Color(0xFF64B5EF)
val TgNightBlueButton = Color(0xFF5288C1)

val TgOnlineGreen = Color(0xFF4FAE4E)
val TgAmberConnecting = Color(0xFFF59E0B)
val TgRoseError = Color(0xFFE53935)

// Day Palette
val TgDayWindowBg = Color(0xFFFFFFFF)
val TgDayGroupedBg = Color(0xFFF1F3F6)
val TgDayTopBar = Color(0xFFFFFFFF)
val TgDayDivider = Color(0xFFE5E8EC)
val TgDayTextPrimary = Color(0xFF1C2733)
val TgDayTextSecondary = Color(0xFF707579)
val TgDayOutBubble = Color(0xFFEEFFDE)
val TgDayInBubble = Color(0xFFFFFFFF)
val TgDayOutMeta = Color(0xFF5FA85B)
val TgDayInMeta = Color(0xFF8E959B)
val TgDayWallpaperStart = Color(0xFFD5E4C3)
val TgDayWallpaperMid = Color(0xFFBBD7B2)
val TgDayWallpaperEnd = Color(0xFF96C29D)

// Night Blue Palette (Telegram Night Blue)
val TgNightWindowBg = Color(0xFF17212B)
val TgNightGroupedBg = Color(0xFF0E1621)
val TgNightTopBar = Color(0xFF17212B)
val TgNightCard = Color(0xFF1E2C3A)
val TgNightCardHigh = Color(0xFF243447)
val TgNightDivider = Color(0xFF0E1621)
val TgNightTextPrimary = Color(0xFFF5F7FA)
val TgNightTextSecondary = Color(0xFF7F91A4)
val TgNightOutBubble = Color(0xFF2B5278)
val TgNightInBubble = Color(0xFF182533)
val TgNightOutMeta = Color(0xFF7FB3E0)
val TgNightInMeta = Color(0xFF6E8296)
val TgNightWallpaperStart = Color(0xFF0C141E)
val TgNightWallpaperMid = Color(0xFF101B28)
val TgNightWallpaperEnd = Color(0xFF0D1723)

@Immutable
data class TelegramColors(
    val isDark: Boolean,
    val accent: Color,
    val windowBg: Color,
    val groupedBg: Color,
    val cardBg: Color,
    val topBarBg: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outBubble: Color,
    val inBubble: Color,
    val outText: Color,
    val inText: Color,
    val outMeta: Color,
    val inMeta: Color,
    val checkmarkTint: Color,
    val unreadBadgeActive: Color,
    val unreadBadgeMuted: Color,
    val pinnedBg: Color,
    val glassNavBg: Color,
    val glassNavBorder: Color,
    val composerBg: Color,
    val composerFieldBg: Color,
    val wallpaperColors: List<Color>,
    val wallpaperPatternTint: Color,
    val datePillBg: Color,
    val datePillText: Color
)

private val TelegramDarkColors = TelegramColors(
    isDark = true,
    accent = TgNightBlueAccent,
    windowBg = TgNightWindowBg,
    groupedBg = TgNightGroupedBg,
    cardBg = TgNightCard,
    topBarBg = TgNightTopBar,
    divider = Color(0xFF101923),
    textPrimary = TgNightTextPrimary,
    textSecondary = TgNightTextSecondary,
    outBubble = TgNightOutBubble,
    inBubble = TgNightInBubble,
    outText = Color.White,
    inText = TgNightTextPrimary,
    outMeta = TgNightOutMeta,
    inMeta = TgNightInMeta,
    checkmarkTint = TgNightBlueAccent,
    unreadBadgeActive = TgNightBlueButton,
    unreadBadgeMuted = Color(0xFF3E5063),
    pinnedBg = Color(0xFF1B2734),
    glassNavBg = Color(0xEA1D2A38),
    glassNavBorder = Color(0xFF2B3E52),
    composerBg = TgNightWindowBg,
    composerFieldBg = Color(0xFF212F3D),
    wallpaperColors = listOf(TgNightWallpaperStart, TgNightWallpaperMid, TgNightWallpaperEnd),
    wallpaperPatternTint = Color(0xFF64B5EF).copy(alpha = 0.06f),
    datePillBg = Color(0x9917212B),
    datePillText = Color.White
)

private val TelegramLightColors = TelegramColors(
    isDark = false,
    accent = TgBlue,
    windowBg = TgDayWindowBg,
    groupedBg = TgDayGroupedBg,
    cardBg = Color.White,
    topBarBg = TgDayTopBar,
    divider = TgDayDivider,
    textPrimary = TgDayTextPrimary,
    textSecondary = TgDayTextSecondary,
    outBubble = TgDayOutBubble,
    inBubble = TgDayInBubble,
    outText = Color(0xFF111B21),
    inText = TgDayTextPrimary,
    outMeta = TgDayOutMeta,
    inMeta = TgDayInMeta,
    checkmarkTint = TgOnlineGreen,
    unreadBadgeActive = TgBlue,
    unreadBadgeMuted = Color(0xFFB4BCC4),
    pinnedBg = Color(0xFFF6F8FA),
    glassNavBg = Color(0xF2FFFFFF),
    glassNavBorder = Color(0xFFE0E5EB),
    composerBg = Color.White,
    composerFieldBg = Color(0xFFF1F3F6),
    wallpaperColors = listOf(TgDayWallpaperStart, TgDayWallpaperMid, TgDayWallpaperEnd),
    wallpaperPatternTint = Color(0xFF2F5E44).copy(alpha = 0.09f),
    datePillBg = Color(0x661C2733),
    datePillText = Color.White
)

val LocalTelegramColors = staticCompositionLocalOf { TelegramDarkColors }

private val DarkColorScheme = darkColorScheme(
    primary = TgNightBlueAccent,
    onPrimary = Color(0xFF061B2E),
    primaryContainer = TgNightOutBubble,
    onPrimaryContainer = Color.White,
    secondary = TgNightBlueButton,
    onSecondary = Color.White,
    secondaryContainer = TgNightCardHigh,
    onSecondaryContainer = Color(0xFFD6EAFF),
    tertiary = TgOnlineGreen,
    onTertiary = Color(0xFF03281B),
    background = TgNightWindowBg,
    onBackground = TgNightTextPrimary,
    surface = TgNightWindowBg,
    onSurface = TgNightTextPrimary,
    surfaceVariant = TgNightCard,
    onSurfaceVariant = TgNightTextSecondary,
    surfaceContainerLowest = TgNightGroupedBg,
    surfaceContainerLow = TgNightWindowBg,
    surfaceContainer = TgNightCard,
    surfaceContainerHigh = TgNightCardHigh,
    surfaceContainerHighest = Color(0xFF2A3D52),
    outline = Color(0xFF2D4054),
    outlineVariant = Color(0xFF101923),
    error = TgRoseError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = TgBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F2FD),
    onPrimaryContainer = Color(0xFF0D3C61),
    secondary = TgBlueDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7EEFC),
    onSecondaryContainer = Color(0xFF0A4766),
    tertiary = TgOnlineGreen,
    onTertiary = Color.White,
    background = TgDayWindowBg,
    onBackground = TgDayTextPrimary,
    surface = TgDayWindowBg,
    onSurface = TgDayTextPrimary,
    surfaceVariant = TgDayGroupedBg,
    onSurfaceVariant = TgDayTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color.White,
    surfaceContainerHigh = TgDayGroupedBg,
    surfaceContainerHighest = Color(0xFFE7EBEF),
    outline = TgDayDivider,
    outlineVariant = Color(0xFFECEFF3),
    error = TgRoseError,
    onError = Color.White
)

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

val MariagramTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 14.sp
    )
)

val MariagramShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MariagramTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val tgColors = if (darkTheme) TelegramDarkColors else TelegramLightColors
    CompositionLocalProvider(LocalTelegramColors provides tgColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = MariagramTypography,
            shapes = MariagramShapes,
            content = content
        )
    }
}
