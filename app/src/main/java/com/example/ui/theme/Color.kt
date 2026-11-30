package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Zinc950 = Color(0xFF0A0A0D)
val Zinc900 = Color(0xFF141418)
val Zinc800 = Color(0xFF232329)
val Zinc500 = Color(0xFF767680)
val Zinc400 = Color(0xFFA1A1AA)
val Zinc300 = Color(0xFFD4D4D8)
val Zinc200 = Color(0xFFE4E4E7)
val Zinc100 = Color(0xFFF4F4F6)

val Indigo600 = Color(0xFF3F3F46)
val Indigo500 = Color(0xFF52525B)
val Indigo400 = Color(0xFF818CF8)
val Indigo200 = Color(0xFFC7D2FE)
val Indigo100 = Color(0xFFE0E7FF)

val Sky400 = Color(0xFFD4D4D8)
val Sky300 = Color(0xFFF4F4F5)
val Sky200 = Color(0xFFFFFFFF)

val Emerald600 = Color(0xFF059669)
val Emerald400 = Color(0xFF34D399)
val Emerald300 = Color(0xFF6EE7B7)
val Emerald200 = Color(0xFFA7F3D0)

val Rose500 = Color(0xFFF43F5E)
val Rose400 = Color(0xFFFB7185)
val Rose300 = Color(0xFFFDA4AF)

val Amber400 = Color(0xFFFBBF24)
val Amber300 = Color(0xFFFCD34D)
val Amber200 = Color(0xFFFDE68A)

val Red600 = Color(0xFFDC2626)
val Red400 = Color(0xFFF87171)
val Red300 = Color(0xFFFCA5A5)
val Red200 = Color(0xFFFECACA)

val GlassSurface = Color(0xFFFFFFFF).copy(alpha = 0.055f)
val GlassSurfaceElevated = Color(0xFFFFFFFF).copy(alpha = 0.09f)
val GlassSurfaceStrong = Color(0xFF141418).copy(alpha = 0.94f)
val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.11f)
val GlassBorderStrong = Color(0xFFFFFFFF).copy(alpha = 0.22f)

@Immutable
data class ToMusicColors(
    val isDark: Boolean,
    val background: Color,
    val headerBackground: Color,
    val modalBackground: Color,
    val sheetBackground: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassSurfaceSelected: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val glassRimSelectedTop: Color,
    val glassRimSelectedBottom: Color,
    val hairlineDivider: Color,
    val glassInput: Color,
    val glassBorder: Color,
    val glassBorderStrong: Color,
    val textStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val primaryBtnBg: Color,
    val primaryBtnFg: Color,
    val accentSky: Color,
    val accentSkyText: Color,
    val accentSkySoft: Color,
    val accentIndigo: Color,
    val accentIndigoText: Color,
    val accentRose: Color,
    val accentRoseText: Color,
    val accentEmerald: Color,
    val accentEmeraldText: Color,
    val accentAmber: Color,
    val accentAmberText: Color,
    val accentRed: Color,
    val accentRedText: Color,
    val sliderInactive: Color,
    val handleBar: Color,
    val lyricDim: Color,
    val lyricPeak: Color,
    val ambientOrbAlpha: Float,
    val secondaryOrbAlpha: Float
)

val DarkToMusicColors = ToMusicColors(
    isDark = true,
    background = Color(0xFF070709),
    headerBackground = Color(0xFF09090C).copy(alpha = 0.84f),
    modalBackground = Color(0xFF131317).copy(alpha = 0.92f),
    sheetBackground = Color(0xFF09090C),
    glassSurface = Color.White.copy(alpha = 0.065f),
    glassSurfaceElevated = Color.White.copy(alpha = 0.105f),
    glassSurfaceSelected = Color.White.copy(alpha = 0.175f),
    glassFillTop = Color.White.copy(alpha = 0.14f),
    glassFillBottom = Color.White.copy(alpha = 0.036f),
    glassRimTop = Color.White.copy(alpha = 0.38f),
    glassRimBottom = Color.White.copy(alpha = 0.065f),
    glassRimSelectedTop = Color.White.copy(alpha = 0.68f),
    glassRimSelectedBottom = Color.White.copy(alpha = 0.20f),
    hairlineDivider = Color.White.copy(alpha = 0.095f),
    glassInput = Color.Black.copy(alpha = 0.40f),
    glassBorder = Color.White.copy(alpha = 0.13f),
    glassBorderStrong = Color.White.copy(alpha = 0.30f),
    textStrong = Color(0xFFFAFAFC),
    textPrimary = Color(0xFFEBEBF0),
    textSecondary = Color(0xFFD2D2DA),
    textMuted = Color(0xFF9A9AA6),
    textSubtle = Color(0xFF6B6B76),
    primaryBtnBg = Color(0xFFF6F6F9),
    primaryBtnFg = Color(0xFF09090C),
    accentSky = Color(0xFFE4E4EA),
    accentSkyText = Color(0xFFF5F5F7),
    accentSkySoft = Color(0xFFFFFFFF),
    accentIndigo = Color(0xFFD4D4DC),
    accentIndigoText = Color(0xFFECECF2),
    accentRose = Rose400,
    accentRoseText = Rose300,
    accentEmerald = Emerald400,
    accentEmeraldText = Emerald200,
    accentAmber = Amber400,
    accentAmberText = Amber200,
    accentRed = Red400,
    accentRedText = Red200,
    sliderInactive = Color.White.copy(alpha = 0.14f),
    handleBar = Color.White.copy(alpha = 0.34f),
    lyricDim = Color.White.copy(alpha = 0.28f),
    lyricPeak = Color.White,
    ambientOrbAlpha = 0.095f,
    secondaryOrbAlpha = 0.055f
)

val LightToMusicColors = ToMusicColors(
    isDark = false,
    background = Color(0xFFE5E6EC),
    headerBackground = Color(0xFFF3F4F8).copy(alpha = 0.84f),
    modalBackground = Color(0xFFF6F6FA).copy(alpha = 0.94f),
    sheetBackground = Color(0xFFE8E9EF),
    glassSurface = Color.White.copy(alpha = 0.56f),
    glassSurfaceElevated = Color.White.copy(alpha = 0.74f),
    glassSurfaceSelected = Color.White.copy(alpha = 0.94f),
    glassFillTop = Color.White.copy(alpha = 0.86f),
    glassFillBottom = Color.White.copy(alpha = 0.46f),
    glassRimTop = Color.White.copy(alpha = 0.99f),
    glassRimBottom = Color(0xFF14141A).copy(alpha = 0.13f),
    glassRimSelectedTop = Color(0xFF16161B).copy(alpha = 0.42f),
    glassRimSelectedBottom = Color(0xFF16161B).copy(alpha = 0.20f),
    hairlineDivider = Color(0xFF14141A).copy(alpha = 0.09f),
    glassInput = Color.White.copy(alpha = 0.78f),
    glassBorder = Color(0xFF14141A).copy(alpha = 0.10f),
    glassBorderStrong = Color.White.copy(alpha = 0.98f),
    textStrong = Color(0xFF111115),
    textPrimary = Color(0xFF18181D),
    textSecondary = Color(0xFF3A3A44),
    textMuted = Color(0xFF5D5D69),
    textSubtle = Color(0xFF7B7B88),
    primaryBtnBg = Color(0xFF141418),
    primaryBtnFg = Color(0xFFF8F8FB),
    accentSky = Color(0xFF27272F),
    accentSkyText = Color(0xFF16161B),
    accentSkySoft = Color(0xFF111115),
    accentIndigo = Color(0xFF33333C),
    accentIndigoText = Color(0xFF1E1E24),
    accentRose = Color(0xFFE11D48),
    accentRoseText = Color(0xFFBE123C),
    accentEmerald = Color(0xFF059669),
    accentEmeraldText = Color(0xFF065F46),
    accentAmber = Color(0xFFD97706),
    accentAmberText = Color(0xFF92400E),
    accentRed = Color(0xFFDC2626),
    accentRedText = Color(0xFF991B1B),
    sliderInactive = Color(0xFF14141A).copy(alpha = 0.13f),
    handleBar = Color(0xFF14141A).copy(alpha = 0.28f),
    lyricDim = Color(0xFF14141A).copy(alpha = 0.26f),
    lyricPeak = Color(0xFF111115),
    ambientOrbAlpha = 0.44f,
    secondaryOrbAlpha = 0.26f
)

val LocalAppColors = staticCompositionLocalOf { DarkToMusicColors }

fun accentColorFromHue(hue: Int, saturation: Float = 0.85f, lightness: Float = 0.62f): Color {
    return Color.hsl(hue = hue.toFloat().coerceIn(0f, 360f), saturation = saturation, lightness = lightness)
}
