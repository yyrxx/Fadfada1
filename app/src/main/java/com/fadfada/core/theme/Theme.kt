package com.fadfada.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fadfada.R

/**
 * Semantic design tokens for Fadfada 2026 Premium Design System.
 * All text tokens are calibrated for WCAG AA (≥ 4.5:1) contrast in BOTH Dark and Light modes.
 */
@Immutable
data class FadfadaPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val auraPrimary: Color,
    val auraSecondary: Color,
    val auraTertiary: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val glassFillMuted: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val accentOnTint: Color,
    val navBg: Color,
    val navBorder: Color,
    val navShadow: Color,
    val composerBg: Color,
    val inputBg: Color,
    val inputBgFocused: Color,
    val chipInactiveBg: Color,
    val mediaBackdrop: Color,
    val dangerSoft: Color,
    val successSoft: Color,
    val warningSoft: Color,
    val infoSoft: Color,
    val dialogSurface: Color,
    val sheetSurface: Color,
    val sheetHandle: Color,
) {
    val bgBrush: Brush
        get() = Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom))

    val glassBorderBrush: Brush
        get() = Brush.verticalGradient(listOf(glassBorderTop, glassBorderBottom))
}

val DarkFadfadaPalette = FadfadaPalette(
    isDark = true,
    bgTop = Color(0xFF07060F),
    bgMid = Color(0xFF0C0A1A),
    bgBottom = Color(0xFF130E29),
    auraPrimary = Color(0x478B5CF6),
    auraSecondary = Color(0x383B82F6),
    auraTertiary = Color(0x1E22D3EE),
    glassFill = Color(0x14FFFFFF),           // ~8% frosted white over obsidian
    glassFillElevated = Color(0x1FFFFFFF),   // ~12% elevated glass
    glassFillMuted = Color(0x0CFFFFFF),      // ~5% subtle recessed surface
    glassBorderTop = Color(0x2EFFFFFF),      // crisp top specular rim
    glassBorderBottom = Color(0x10FFFFFF),   // softer bottom rim
    hairline = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFF6F4FF),         // >15:1 on dark surface
    textSecondary = Color(0xFFC4BCDF),       // >9:1 on dark surface
    textTertiary = Color(0xFF9E95BE),        // >5.8:1 on dark surface
    accent = Color(0xFF9F7AEA),
    accentSoft = Color(0x288B5CF6),
    accentBorder = Color(0x669F7AEA),
    accentOnTint = Color(0xFFD8CBFF),        // crisp readable violet text on dark tint
    navBg = Color(0xE8130F26),
    navBorder = Color(0x28FFFFFF),
    navShadow = Color(0x80000000),
    composerBg = Color(0xE60F0C20),
    inputBg = Color(0x12FFFFFF),
    inputBgFocused = Color(0x1AFFFFFF),
    chipInactiveBg = Color(0x12FFFFFF),
    mediaBackdrop = Color(0xFF090714),
    dangerSoft = Color(0x26EF4444),
    successSoft = Color(0x2622C55E),
    warningSoft = Color(0x26F59E0B),
    infoSoft = Color(0x263B82F6),
    dialogSurface = Color(0xFF17122D),
    sheetSurface = Color(0xFF141028),
    sheetHandle = Color(0x40FFFFFF),
)

val LightFadfadaPalette = FadfadaPalette(
    isDark = false,
    bgTop = Color(0xFFFAF9FF),
    bgMid = Color(0xFFF4F1FC),
    bgBottom = Color(0xFFECE6FA),
    auraPrimary = Color(0x288B5CF6),
    auraSecondary = Color(0x203B82F6),
    auraTertiary = Color(0x1422D3EE),
    glassFill = Color(0xEBFFFFFF),           // crisp porcelain glass card
    glassFillElevated = Color(0xFFFFFFFF),
    glassFillMuted = Color(0x0D1A1238),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x181A1238),
    hairline = Color(0x161A1238),
    textPrimary = Color(0xFF151029),         // >15:1 on white/light surface
    textSecondary = Color(0xFF4B4466),       // >7.8:1 on white/light surface
    textTertiary = Color(0xFF665E82),        // >5.4:1 on white/light surface
    accent = Color(0xFF6D28D9),
    accentSoft = Color(0x1A7C3AED),
    accentBorder = Color(0x4D7C3AED),
    accentOnTint = Color(0xFF5B21B6),        // crisp readable violet text on light tint
    navBg = Color(0xF5FFFFFF),
    navBorder = Color(0x1A1A1238),
    navShadow = Color(0x281B1240),
    composerBg = Color(0xF7FFFFFF),
    inputBg = Color(0x0C1A1238),
    inputBgFocused = Color(0xFFFFFFFF),
    chipInactiveBg = Color(0x0D1A1238),
    mediaBackdrop = Color(0xFFEDE8F7),
    dangerSoft = Color(0x1AEF4444),
    successSoft = Color(0x1A16A34A),
    warningSoft = Color(0x1AD97706),
    infoSoft = Color(0x1A2563EB),
    dialogSurface = Color(0xFFFFFFFF),
    sheetSurface = Color(0xFFFFFFFF),
    sheetHandle = Color(0x2E1A1238),
)

object AppColors {
    val Bg = Color(0xFF07060F)
    val Bg2 = Color(0xFF0C0A1A)
    val Bg3 = Color(0xFF130E29)
    val Surface = Color(0xFF15102A)
    val SurfaceAlt = Color(0xFF1D1736)

    val Violet = Color(0xFF8B5CF6)
    val VioletLight = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF6D28D9)
    val Indigo = Color(0xFF4F46E5)
    val Blue = Color(0xFF3B82F6)
    val Sky = Color(0xFF38BDF8)
    val Cyan = Color(0xFF22D3EE)
    val Pink = Color(0xFFEC4899)
    val Rose = Color(0xFFF43F5E)

    val Danger = Color(0xFFEF4444)
    val Success = Color(0xFF16A34A)
    val SuccessBright = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)

    val DarkText = Color(0xFFF6F4FF)
    val DarkMuted = Color(0xFFC4BCDF)
    val Hairline = Color(0x1FFFFFFF)

    val LightBg = Color(0xFFF6F4FC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightText = Color(0xFF151029)
    val LightMuted = Color(0xFF4B4466)
    val LightHairline = Color(0x161A1238)

    val BrandBrush = Brush.linearGradient(listOf(Violet, Indigo, Blue))
    val BrandWideBrush = Brush.linearGradient(listOf(VioletDeep, Violet, Blue))
    val AccentGlowBrush = Brush.linearGradient(listOf(Pink, Violet, Blue))
    val DarkBgBrush = Brush.verticalGradient(
        listOf(Color(0xFF07060F), Color(0xFF0C0A1A), Color(0xFF130E29)),
    )
    val LightBgBrush = Brush.verticalGradient(
        listOf(Color(0xFFFAF9FF), Color(0xFFF4F1FC), Color(0xFFECE6FA)),
    )
    val StoryRingBrush = Brush.linearGradient(listOf(Cyan, Violet, Pink))
}

enum class ThemePref(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromKey(key: String?): ThemePref = when (key) {
            "light" -> LIGHT
            "system" -> SYSTEM
            else -> DARK
        }
    }
}

val LocalIsDarkTheme = compositionLocalOf { true }
val LocalFadfadaPalette = compositionLocalOf { DarkFadfadaPalette }

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold),
)

private fun buildTypography(isArabic: Boolean, primaryColor: Color): Typography {
    val bodyFamily = if (isArabic) CairoFontFamily else PlusJakartaSansFontFamily
    val base = TextStyle(fontFamily = bodyFamily, color = primaryColor)
    return Typography(
        displaySmall = base.copy(fontWeight = FontWeight.Black, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
        headlineMedium = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
        headlineSmall = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, lineHeight = 28.sp),
        titleLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp),
        titleMedium = base.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp),
        titleSmall = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 20.sp),
        bodyLarge = base.copy(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
        bodyMedium = base.copy(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 21.sp),
        bodySmall = base.copy(fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 17.sp),
        labelLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
        labelMedium = base.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp),
        labelSmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 10.5.sp),
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = AppColors.VioletLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B1F54),
    onPrimaryContainer = Color(0xFFE9E0FF),
    secondary = AppColors.Blue,
    onSecondary = Color.White,
    tertiary = AppColors.Cyan,
    onTertiary = Color(0xFF042630),
    background = AppColors.Bg,
    onBackground = DarkFadfadaPalette.textPrimary,
    surface = DarkFadfadaPalette.sheetSurface,
    onSurface = DarkFadfadaPalette.textPrimary,
    surfaceVariant = AppColors.SurfaceAlt,
    onSurfaceVariant = DarkFadfadaPalette.textSecondary,
    surfaceContainerLowest = Color(0xFF090713),
    surfaceContainerLow = Color(0xFF100C21),
    surfaceContainer = Color(0xFF141028),
    surfaceContainerHigh = Color(0xFF1B1533),
    surfaceContainerHighest = Color(0xFF231C42),
    outline = DarkFadfadaPalette.hairline,
    outlineVariant = Color(0x14FFFFFF),
    error = AppColors.Danger,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = AppColors.VioletDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE6FF),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = AppColors.Indigo,
    onSecondary = Color.White,
    tertiary = AppColors.Blue,
    onTertiary = Color.White,
    background = AppColors.LightBg,
    onBackground = LightFadfadaPalette.textPrimary,
    surface = LightFadfadaPalette.sheetSurface,
    onSurface = LightFadfadaPalette.textPrimary,
    surfaceVariant = Color(0xFFEDE8F8),
    onSurfaceVariant = LightFadfadaPalette.textSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF9FF),
    surfaceContainer = Color(0xFFF4F1FC),
    surfaceContainerHigh = Color(0xFFEDE8F8),
    surfaceContainerHighest = Color(0xFFE5DEF4),
    outline = LightFadfadaPalette.hairline,
    outlineVariant = Color(0x0E1A1238),
    error = AppColors.Danger,
    onError = Color.White,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun FadfadaTheme(
    themePref: ThemePref = ThemePref.DARK,
    isArabic: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePref) {
        ThemePref.DARK -> true
        ThemePref.LIGHT -> false
        ThemePref.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (isDark) DarkFadfadaPalette else LightFadfadaPalette
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalFadfadaPalette provides palette,
        // Critical root fix: ensure every Text/Icon without explicit color uses theme onBackground
        // instead of Compose's default Color.Black.
        LocalContentColor provides palette.textPrimary,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(isArabic = isArabic, primaryColor = palette.textPrimary),
            shapes = AppShapes,
            content = content,
        )
    }
}
