package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import java.util.Locale

private val ToMusicDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF0A0A0D),
    primaryContainer = Color.White.copy(alpha = 0.16f),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFD4D4DC),
    onSecondary = Color(0xFF0A0A0D),
    secondaryContainer = Color.White.copy(alpha = 0.12f),
    onSecondaryContainer = Color.White,
    tertiary = Emerald400,
    onTertiary = Zinc950,
    background = Color(0xFF0A0A0D),
    onBackground = Color(0xFFEBEBF0),
    surface = Color(0xFF141418),
    onSurface = Color(0xFFEBEBF0),
    surfaceVariant = Color(0xFF232329),
    onSurfaceVariant = Color(0xFF9898A3),
    error = Red600,
    onError = Color.White,
    outline = GlassBorder
)

private val ToMusicLightColorScheme = lightColorScheme(
    primary = Color(0xFF16161B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF16161B).copy(alpha = 0.10f),
    onPrimaryContainer = Color(0xFF111115),
    secondary = Color(0xFF3A3A44),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF16161B).copy(alpha = 0.08f),
    onSecondaryContainer = Color(0xFF111115),
    tertiary = Emerald600,
    onTertiary = Color.White,
    background = Color(0xFFEAEAEF),
    onBackground = Color(0xFF18181D),
    surface = Color(0xFFF5F5F8),
    onSurface = Color(0xFF18181D),
    surfaceVariant = Color(0xFFE0E0E7),
    onSurfaceVariant = Color(0xFF5D5D69),
    error = Red600,
    onError = Color.White,
    outline = Color(0xFF14141A).copy(alpha = 0.12f)
)

fun resolveIsPersian(language: AppLanguage): Boolean {
    return when (language) {
        AppLanguage.FA -> true
        AppLanguage.EN -> false
        AppLanguage.SYSTEM -> Locale.getDefault().language.equals("fa", ignoreCase = true)
    }
}

@Composable
fun resolveIsDarkTheme(themeMode: AppThemeMode): Boolean {
    return when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun ToMusicTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    language: AppLanguage = AppLanguage.SYSTEM,
    content: @Composable () -> Unit
) {
    val isFa = resolveIsPersian(language)
    val isDark = resolveIsDarkTheme(themeMode)
    val colors = if (isDark) DarkToMusicColors else LightToMusicColors
    val strings = if (isFa) FaStrings else EnStrings
    val layoutDirection = if (isFa) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppColors provides colors,
        LocalStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = if (isDark) ToMusicDarkColorScheme else ToMusicLightColorScheme,
            typography = ToMusicTypography,
            content = content
        )
    }
}
