package dev.proxboss.aoe.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Direction : console d'opérateur de nuit.
 *
 * Thème sombre — noir profond + un seul or.
 *   Fond .............. #000000
 *   Surface ............ #0B0B0B
 *   Surface élevée ..... #171717
 *   Surface creuse ..... #050505
 *   Contour ............ #262626
 *   Contour marqué ..... #3A3A3A
 *   Texte primaire ..... #F5F2EA
 *   Texte secondaire ... #B8B2A6
 *   Texte atténué ...... #8C867B
 *   Accent (or) ........ #E3B341
 *   Sur accent ......... #1A1400
 *
 * Thème clair — blanc + un seul orange.
 *   Fond .............. #FFFFFF
 *   Surface ............ #FFFFFF
 *   Surface élevée ..... #F6F4F1
 *   Surface creuse ..... #EFECE7
 *   Contour ............ #E4E0DA
 *   Contour marqué ..... #CFC9C0
 *   Texte primaire ..... #1A1712
 *   Texte secondaire ... #57514A
 *   Texte atténué ...... #6E675E
 *   Accent (orange) .... #C2410C
 *   Sur accent ......... #FFFFFF
 *
 * Les deux jeux partagent exactement la même structure de rôles.
 */
private object DarkTokens {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF0B0B0B)
    val SurfaceElevated = Color(0xFF171717)
    val SurfaceSunken = Color(0xFF050505)
    val Border = Color(0xFF262626)
    val BorderStrong = Color(0xFF3A3A3A)
    val TextPrimary = Color(0xFFF5F2EA)
    val TextSecondary = Color(0xFFB8B2A6)
    val TextMuted = Color(0xFF8C867B)
    val Accent = Color(0xFFE3B341)
    val OnAccent = Color(0xFF1A1400)
    val AccentContainer = Color(0xFF2A2109)
    val OnAccentContainer = Color(0xFFF5DFA6)
    val Success = Color(0xFF6FBF8B)
    val Warning = Color(0xFFE3B341)
    val Danger = Color(0xFFE06C75)
    val OnDanger = Color(0xFF2A0A0D)
    val DangerContainer = Color(0xFF2A1215)
    val OnDangerContainer = Color(0xFFF3C7CB)
    val TerminalBackground = Color(0xFF050505)
    val TerminalText = Color(0xFFCFC9BE)
    val CodeBackground = Color(0xFF171717)
}

private object LightTokens {
    val Background = Color(0xFFFFFFFF)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFF6F4F1)
    val SurfaceSunken = Color(0xFFEFECE7)
    val Border = Color(0xFFE4E0DA)
    val BorderStrong = Color(0xFFCFC9C0)
    val TextPrimary = Color(0xFF1A1712)
    val TextSecondary = Color(0xFF57514A)
    val TextMuted = Color(0xFF6E675E)
    val Accent = Color(0xFFC2410C)
    val OnAccent = Color(0xFFFFFFFF)
    val AccentContainer = Color(0xFFFDE8DD)
    val OnAccentContainer = Color(0xFF4A1600)
    val Success = Color(0xFF1F7A4D)
    val Warning = Color(0xFFB45309)
    val Danger = Color(0xFFB42318)
    val OnDanger = Color(0xFFFFFFFF)
    val DangerContainer = Color(0xFFFEECEB)
    val OnDangerContainer = Color(0xFF4A0E0A)
    val TerminalBackground = Color(0xFFF1EFEB)
    val TerminalText = Color(0xFF2C2925)
    val CodeBackground = Color(0xFFF1EFEB)
}

/**
 * Tokens propres à AoE que Material n'expose pas : succès, avertissement,
 * terminal et fond de code. Aucun écran ne doit écrire un littéral couleur.
 */
@Immutable
data class AoEColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val terminalBackground: Color,
    val terminalText: Color,
    val codeBackground: Color,
    val surfaceElevated: Color,
    val surfaceSunken: Color,
    val border: Color,
    val borderStrong: Color,
    val accent: Color,
    val onAccent: Color,
)

val LocalAoEColors = staticCompositionLocalOf {
    AoEColors(
        success = DarkTokens.Success,
        warning = DarkTokens.Warning,
        danger = DarkTokens.Danger,
        terminalBackground = DarkTokens.TerminalBackground,
        terminalText = DarkTokens.TerminalText,
        codeBackground = DarkTokens.CodeBackground,
        surfaceElevated = DarkTokens.SurfaceElevated,
        surfaceSunken = DarkTokens.SurfaceSunken,
        border = DarkTokens.Border,
        borderStrong = DarkTokens.BorderStrong,
        accent = DarkTokens.Accent,
        onAccent = DarkTokens.OnAccent,
    )
}

object AoEThemeTokens {
    val colors: AoEColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAoEColors.current
}

private val DarkColors = darkColorScheme(
    primary = DarkTokens.Accent,
    onPrimary = DarkTokens.OnAccent,
    primaryContainer = DarkTokens.AccentContainer,
    onPrimaryContainer = DarkTokens.OnAccentContainer,
    secondary = DarkTokens.TextSecondary,
    onSecondary = DarkTokens.Background,
    secondaryContainer = DarkTokens.SurfaceElevated,
    onSecondaryContainer = DarkTokens.TextPrimary,
    tertiary = DarkTokens.Warning,
    onTertiary = DarkTokens.OnAccent,
    tertiaryContainer = DarkTokens.AccentContainer,
    onTertiaryContainer = DarkTokens.OnAccentContainer,
    background = DarkTokens.Background,
    onBackground = DarkTokens.TextPrimary,
    surface = DarkTokens.Surface,
    onSurface = DarkTokens.TextPrimary,
    surfaceVariant = DarkTokens.SurfaceElevated,
    onSurfaceVariant = DarkTokens.TextSecondary,
    surfaceTint = DarkTokens.Accent,
    inverseSurface = DarkTokens.TextPrimary,
    inverseOnSurface = DarkTokens.Background,
    inversePrimary = Color(0xFF8A6012),
    surfaceDim = DarkTokens.Background,
    surfaceBright = DarkTokens.BorderStrong,
    surfaceContainerLowest = DarkTokens.Background,
    surfaceContainerLow = DarkTokens.Surface,
    surfaceContainer = DarkTokens.Surface,
    surfaceContainerHigh = DarkTokens.SurfaceElevated,
    surfaceContainerHighest = DarkTokens.Border,
    outline = DarkTokens.BorderStrong,
    outlineVariant = DarkTokens.Border,
    scrim = Color(0xFF000000),
    error = DarkTokens.Danger,
    onError = DarkTokens.OnDanger,
    errorContainer = DarkTokens.DangerContainer,
    onErrorContainer = DarkTokens.OnDangerContainer,
)

private val LightColors = lightColorScheme(
    primary = LightTokens.Accent,
    onPrimary = LightTokens.OnAccent,
    primaryContainer = LightTokens.AccentContainer,
    onPrimaryContainer = LightTokens.OnAccentContainer,
    secondary = LightTokens.TextSecondary,
    onSecondary = LightTokens.Background,
    secondaryContainer = LightTokens.SurfaceElevated,
    onSecondaryContainer = LightTokens.TextPrimary,
    tertiary = LightTokens.Warning,
    onTertiary = LightTokens.OnAccent,
    tertiaryContainer = Color(0xFFFEF0D8),
    onTertiaryContainer = Color(0xFF432100),
    background = LightTokens.Background,
    onBackground = LightTokens.TextPrimary,
    surface = LightTokens.Surface,
    onSurface = LightTokens.TextPrimary,
    surfaceVariant = LightTokens.SurfaceElevated,
    onSurfaceVariant = LightTokens.TextSecondary,
    surfaceTint = LightTokens.Accent,
    inverseSurface = LightTokens.TextPrimary,
    inverseOnSurface = LightTokens.Background,
    inversePrimary = Color(0xFFF6B08C),
    surfaceDim = LightTokens.SurfaceSunken,
    surfaceBright = LightTokens.Background,
    surfaceContainerLowest = LightTokens.Background,
    surfaceContainerLow = Color(0xFFFAF8F5),
    surfaceContainer = LightTokens.SurfaceElevated,
    surfaceContainerHigh = LightTokens.SurfaceSunken,
    surfaceContainerHighest = Color(0xFFE9E5DF),
    outline = LightTokens.BorderStrong,
    outlineVariant = LightTokens.Border,
    scrim = Color(0xFF000000),
    error = LightTokens.Danger,
    onError = LightTokens.OnDanger,
    errorContainer = LightTokens.DangerContainer,
    onErrorContainer = LightTokens.OnDangerContainer,
)

private val AoeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.25).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 42.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 34.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val AoeShapes = Shapes(
    // Champs de formulaire Material 3 et menus : rayon de contrôle 14 dp.
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/**
 * Fond d'application : une surface pleine, sans dégradé ni halo.
 * Conservé sous ce nom car MainActivity (hors zone UI) l'appelle.
 */
@Composable
fun SpaceBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        content()
    }
}

@Composable
fun AoETheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (dark) {
        AoEColors(
            success = DarkTokens.Success,
            warning = DarkTokens.Warning,
            danger = DarkTokens.Danger,
            terminalBackground = DarkTokens.TerminalBackground,
            terminalText = DarkTokens.TerminalText,
            codeBackground = DarkTokens.CodeBackground,
            surfaceElevated = DarkTokens.SurfaceElevated,
            surfaceSunken = DarkTokens.SurfaceSunken,
            border = DarkTokens.Border,
            borderStrong = DarkTokens.BorderStrong,
            accent = DarkTokens.Accent,
            onAccent = DarkTokens.OnAccent,
        )
    } else {
        AoEColors(
            success = LightTokens.Success,
            warning = LightTokens.Warning,
            danger = LightTokens.Danger,
            terminalBackground = LightTokens.TerminalBackground,
            terminalText = LightTokens.TerminalText,
            codeBackground = LightTokens.CodeBackground,
            surfaceElevated = LightTokens.SurfaceElevated,
            surfaceSunken = LightTokens.SurfaceSunken,
            border = LightTokens.Border,
            borderStrong = LightTokens.BorderStrong,
            accent = LightTokens.Accent,
            onAccent = LightTokens.OnAccent,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAoEColors provides colors) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AoeTypography,
            shapes = AoeShapes,
            content = content,
        )
    }
}
