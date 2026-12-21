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

// Mariagram Origami Flamingo Brand Palette (sampled from launcher vector icon)
val MariagramRoyalBlue = Color(0xFF0068FD)
val MariagramLightPink = Color(0xFFFCB8DD)
val MariagramBlushPink = Color(0xFFFFE0F2)
val MariagramMagenta = Color(0xFFDF196C)
val MariagramRosePink = Color(0xFFFA4F9B)
val MariagramBeakNavy = Color(0xFF1E1B54)

// Primary semantic aliases kept for smooth cross-screen adoption
val TgBlue = MariagramMagenta
val TgBlueDeep = MariagramRosePink
val TgNightBlueAccent = MariagramLightPink
val TgNightBlueButton = MariagramMagenta

val TgOnlineGreen = Color(0xFF34C77B)
val TgAmberConnecting = Color(0xFFF59E0B)
val TgRoseError = Color(0xFFE53955)

// Day Blush Palette (airy white + flamingo light pink)
val TgDayWindowBg = Color(0xFFFFFCFE)
val TgDayGroupedBg = Color(0xFFF8EEF4)
val TgDayTopBar = Color(0xFFFFFCFE)
val TgDayDivider = Color(0xFFEFDDE8)
val TgDayTextPrimary = Color(0xFF1E1B3A)
val TgDayTextSecondary = Color(0xFF756782)
val TgDayOutBubble = Color(0xFFFFE0F0)
val TgDayInBubble = Color(0xFFFFFFFF)
val TgDayOutMeta = Color(0xFFC22067)
val TgDayInMeta = Color(0xFF9487A1)
val TgDayWallpaperStart = Color(0xFFFDE6F2)
val TgDayWallpaperMid = Color(0xFFF6E2F6)
val TgDayWallpaperEnd = Color(0xFFE6ECFF)

// Night Flamingo Palette (deep beak-tip indigo + signature light-pink accents)
val TgNightWindowBg = Color(0xFF151632)
val TgNightGroupedBg = Color(0xFF0E0F24)
val TgNightTopBar = Color(0xFF151632)
val TgNightCard = Color(0xFF1D1F42)
val TgNightCardHigh = Color(0xFF262854)
val TgNightDivider = Color(0xFF282B54)
val TgNightTextPrimary = Color(0xFFFDF6FA)
val TgNightTextSecondary = Color(0xFFB3A9CC)
val TgNightOutBubble = Color(0xFF472053)
val TgNightInBubble = Color(0xFF1E2144)
val TgNightOutMeta = Color(0xFFFCB8DD)
val TgNightInMeta = Color(0xFF978FB5)
val TgNightWallpaperStart = Color(0xFF0E0F24)
val TgNightWallpaperMid = Color(0xFF1A1638)
val TgNightWallpaperEnd = Color(0xFF12122A)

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
    val outBubbleGradient: List<Color>,
    val auroraOrbPrimary: Color,
    val auroraOrbSecondary: Color,
    val auroraOrbTertiary: Color,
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
    divider = Color(0xFF282B59),
    textPrimary = TgNightTextPrimary,
    textSecondary = TgNightTextSecondary,
    outBubble = TgNightOutBubble,
    inBubble = TgNightInBubble,
    outText = Color.White,
    inText = TgNightTextPrimary,
    outMeta = TgNightOutMeta,
    inMeta = TgNightInMeta,
    checkmarkTint = MariagramLightPink,
    unreadBadgeActive = TgNightBlueButton,
    unreadBadgeMuted = Color(0xFF474368),
    pinnedBg = Color(0xFF1A1B3D),
    glassNavBg = Color(0xE817193B),
    glassNavBorder = Color(0x66FCB8DD),
    composerBg = Color(0xF212132D),
    composerFieldBg = Color(0xFF232550),
    wallpaperColors = listOf(Color(0xFF0A0B1D), Color(0xFF161336), Color(0xFF0F1028)),
    wallpaperPatternTint = MariagramLightPink.copy(alpha = 0.058f),
    outBubbleGradient = listOf(Color(0xFF6B2469), Color(0xFF47205E)),
    auroraOrbPrimary = MariagramMagenta.copy(alpha = 0.16f),
    auroraOrbSecondary = MariagramRoyalBlue.copy(alpha = 0.14f),
    auroraOrbTertiary = MariagramRosePink.copy(alpha = 0.11f),
    datePillBg = Color(0xB31B1848),
    datePillText = MariagramBlushPink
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
    outText = Color(0xFF1E1B3A),
    inText = TgDayTextPrimary,
    outMeta = TgDayOutMeta,
    inMeta = TgDayInMeta,
    checkmarkTint = MariagramMagenta,
    unreadBadgeActive = TgBlue,
    unreadBadgeMuted = Color(0xFF8C7887),
    pinnedBg = Color(0xFFFFF2F8),
    glassNavBg = Color(0xF2FFFDFE),
    glassNavBorder = Color(0x88FA4F9B),
    composerBg = Color(0xFAFFFDFE),
    composerFieldBg = Color(0xFFF6E8F1),
    wallpaperColors = listOf(Color(0xFFFDE8F3), Color(0xFFF5E3F9), Color(0xFFE5EEFF)),
    wallpaperPatternTint = MariagramMagenta.copy(alpha = 0.068f),
    outBubbleGradient = listOf(Color(0xFFFFD6EC), Color(0xFFFFE6F4)),
    auroraOrbPrimary = MariagramRosePink.copy(alpha = 0.14f),
    auroraOrbSecondary = MariagramRoyalBlue.copy(alpha = 0.10f),
    auroraOrbTertiary = MariagramLightPink.copy(alpha = 0.22f),
    datePillBg = Color(0xB81E1B54),
    datePillText = Color.White
)

val LocalTelegramColors = staticCompositionLocalOf { TelegramDarkColors }

private val DarkColorScheme = darkColorScheme(
    primary = MariagramLightPink,
    onPrimary = MariagramBeakNavy,
    primaryContainer = TgNightOutBubble,
    onPrimaryContainer = MariagramBlushPink,
    secondary = MariagramMagenta,
    onSecondary = Color.White,
    secondaryContainer = TgNightCardHigh,
    onSecondaryContainer = MariagramBlushPink,
    tertiary = MariagramRoyalBlue,
    onTertiary = Color.White,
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
    surfaceContainerHighest = Color(0xFF303366),
    outline = Color(0xFF3A3568),
    outlineVariant = Color(0xFF25274D),
    error = TgRoseError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = MariagramMagenta,
    onPrimary = Color.White,
    primaryContainer = MariagramBlushPink,
    onPrimaryContainer = MariagramBeakNavy,
    secondary = MariagramRoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEBFF),
    onSecondaryContainer = Color(0xFF003285),
    tertiary = MariagramRosePink,
    onTertiary = Color.White,
    background = TgDayWindowBg,
    onBackground = TgDayTextPrimary,
    surface = TgDayWindowBg,
    onSurface = TgDayTextPrimary,
    surfaceVariant = TgDayGroupedBg,
    onSurfaceVariant = TgDayTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF7FB),
    surfaceContainer = Color.White,
    surfaceContainerHigh = TgDayGroupedBg,
    surfaceContainerHighest = Color(0xFFF2E2EC),
    outline = TgDayDivider,
    outlineVariant = Color(0xFFF3E4EE),
    error = TgRoseError,
    onError = Color.White
)

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val MikhakFamily = FontFamily(
    Font(R.font.mikhak_regular, FontWeight.Normal),
    Font(R.font.mikhak_medium, FontWeight.Medium),
    Font(R.font.mikhak_semibold, FontWeight.SemiBold),
    Font(R.font.mikhak_bold, FontWeight.Bold),
    Font(R.font.mikhak_black, FontWeight.ExtraBold),
    Font(R.font.mikhak_black, FontWeight.Black)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

private fun buildTypography(
    family: FontFamily,
    isMikhakRtl: Boolean = false
): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 42.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = if (isMikhakRtl) 36.sp else 33.sp,
        letterSpacing = if (isMikhakRtl) 0.sp else (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = if (isMikhakRtl) 31.sp else 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = if (isMikhakRtl) 29.sp else 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.SemiBold,
        fontSize = if (isMikhakRtl) 15.5.sp else 16.sp,
        lineHeight = if (isMikhakRtl) 24.sp else 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = if (isMikhakRtl) 21.sp else 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.Normal,
        fontSize = if (isMikhakRtl) 15.sp else 15.5.sp,
        lineHeight = if (isMikhakRtl) 24.sp else 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Bold else FontWeight.Normal,
        fontSize = if (isMikhakRtl) 13.5.sp else 14.sp,
        lineHeight = if (isMikhakRtl) 22.sp else 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = if (isMikhakRtl) 19.sp else 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = if (isMikhakRtl) 21.sp else 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Black else FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = if (isMikhakRtl) 18.sp else 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = family,
        fontWeight = if (isMikhakRtl) FontWeight.Bold else FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = if (isMikhakRtl) 17.sp else 15.sp
    )
)

val MariagramTypography = buildTypography(PlusJakartaFamily, isMikhakRtl = false)
val MariagramRtlTypography = buildTypography(MikhakFamily, isMikhakRtl = true)

val MariagramShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MariagramTheme(
    darkTheme: Boolean = true,
    appLanguage: String? = null,
    content: @Composable () -> Unit
) {
    val tgColors = if (darkTheme) TelegramDarkColors else TelegramLightColors
    val isRtlLayout = if (appLanguage != null) {
        LocaleHelper.isRtlLanguage(appLanguage)
    } else {
        androidx.compose.ui.platform.LocalLayoutDirection.current ==
            androidx.compose.ui.unit.LayoutDirection.Rtl
    }
    val typography = if (isRtlLayout) MariagramRtlTypography else MariagramTypography
    CompositionLocalProvider(LocalTelegramColors provides tgColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = typography,
            shapes = MariagramShapes,
            content = content
        )
    }
}
