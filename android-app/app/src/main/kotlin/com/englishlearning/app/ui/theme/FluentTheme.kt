package com.englishlearning.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FluentColors {
    var isDark by mutableStateOf(false)
    var activeThemeId by mutableStateOf("default")

    // Primary: adapts smoothly to unlocked Cosmetic Themes while keeping Porcelain White purity
    val OneDriveBlue: Color
        get() = when (activeThemeId) {
            "theme_sakura" -> if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777)
            "theme_mint" -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
            "theme_midnight_gold" -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
            else -> if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
        }
    val OneDriveBlueDark: Color
        get() = when (activeThemeId) {
            "theme_sakura" -> if (isDark) Color(0xFFF9A8D4) else Color(0xFF9D174D)
            "theme_mint" -> if (isDark) Color(0xFF5EEAD4) else Color(0xFF115E59)
            "theme_midnight_gold" -> if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)
            else -> if (isDark) Color(0xFFA5B4FC) else Color(0xFF3730A3)
        }
    val OneDriveBlueTint: Color
        get() = when (activeThemeId) {
            "theme_sakura" -> if (isDark) Color(0xFF311427) else Color(0xFFFDF2F8)
            "theme_mint" -> if (isDark) Color(0xFF0E2C29) else Color(0xFFF0FDFA)
            "theme_midnight_gold" -> if (isDark) Color(0xFF291F0B) else Color(0xFFFFFBEB)
            else -> if (isDark) Color(0xFF1E1B4B) else Color(0xFFEEF2FF)
        }
    val OneDriveBlueIndicator: Color
        get() = when (activeThemeId) {
            "theme_sakura" -> if (isDark) Color(0xFF4A1B39) else Color(0xFFFCE7F3)
            "theme_mint" -> if (isDark) Color(0xFF13403B) else Color(0xFFCCFBF1)
            "theme_midnight_gold" -> if (isDark) Color(0xFF3F2E0E) else Color(0xFFFEF3C7)
            else -> if (isDark) Color(0xFF28265E) else Color(0xFFE0E7FF)
        }

    // White-dominant Porcelain Canvas + Elevated Cards adapting to activeThemeId
    val CanvasBackground: Color
        get() = when {
            activeThemeId == "theme_midnight_gold" && isDark -> Color(0xFF0A0906)
            isDark -> Color(0xFF0B0F19)
            activeThemeId == "theme_sakura" -> Color(0xFFFFF8FB)
            activeThemeId == "theme_mint" -> Color(0xFFF4FCFA)
            activeThemeId == "theme_midnight_gold" -> Color(0xFFFFFBF0)
            else -> Color(0xFFF7F8FC)
        }
    val SurfaceCard: Color
        get() = when {
            activeThemeId == "theme_midnight_gold" && isDark -> Color(0xFF17130B)
            isDark -> Color(0xFF131A29)
            else -> Color(0xFFFFFFFF)
        }
    val SubtleSurface: Color
        get() = when {
            activeThemeId == "theme_midnight_gold" && isDark -> Color(0xFF241D0F)
            isDark -> Color(0xFF1A2234)
            activeThemeId == "theme_sakura" -> Color(0xFFFDF0F6)
            activeThemeId == "theme_mint" -> Color(0xFFECFAF7)
            activeThemeId == "theme_midnight_gold" -> Color(0xFFFEF7E4)
            else -> Color(0xFFF1F4F9)
        }
    val SubtleBorder: Color
        get() = when {
            activeThemeId == "theme_midnight_gold" && isDark -> Color(0xFF3B2E16)
            isDark -> Color(0xFF232E45)
            activeThemeId == "theme_sakura" -> Color(0xFFFBCFE8)
            activeThemeId == "theme_mint" -> Color(0xFFA7F3D0)
            activeThemeId == "theme_midnight_gold" -> Color(0xFFFDE68A)
            else -> Color(0xFFE6EAF2)
        }
    val Divider: Color
        get() = when {
            activeThemeId == "theme_midnight_gold" && isDark -> Color(0xFF2C2210)
            isDark -> Color(0xFF1D2638)
            else -> Color(0xFFEEF1F7)
        }

    // Typography
    val TextPrimary: Color get() = if (isDark) Color(0xFFF1F5F9) else Color(0xFF111827)
    val TextSecondary: Color get() = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    // Semantic Accents (Mint Emerald, Warm Gold Amber, Soft Coral Rose, Soft Violet)
    val SuccessGreen: Color get() = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val SuccessTint: Color get() = if (isDark) Color(0xFF0F2922) else Color(0xFFECFDF5)
    val WarningAmber: Color get() = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val WarningTint: Color get() = if (isDark) Color(0xFF2B2110) else Color(0xFFFFFBEB)
    val ErrorRed: Color get() = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48)
    val ErrorTint: Color get() = if (isDark) Color(0xFF2E1520) else Color(0xFFFFF1F2)

    val AccentViolet: Color get() = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val AccentVioletTint: Color get() = if (isDark) Color(0xFF241B42) else Color(0xFFF5F3FF)
    val AccentCyan: Color get() = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val AccentCyanTint: Color get() = if (isDark) Color(0xFF112638) else Color(0xFFF0F9FF)
    val AccentTeal: Color get() = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val AccentTealTint: Color get() = if (isDark) Color(0xFF0F2D2A) else Color(0xFFF0FDFA)
    val AccentCoral: Color get() = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val AccentCoralTint: Color get() = if (isDark) Color(0xFF2E1B0E) else Color(0xFFFFF7ED)
}

private val FluentShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentOneDriveTheme(
    themeMode: Int = 0, // 0: System, 1: Light, 2: Dark
    activeThemeId: String = "default",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        activeThemeId == "theme_midnight_gold" && themeMode == 0 -> true
        themeMode == 1 -> false
        themeMode == 2 -> true
        else -> systemDark
    }
    FluentColors.isDark = useDark
    FluentColors.activeThemeId = activeThemeId
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = FluentColors.OneDriveBlue,
            onPrimary = Color(0xFF111827),
            primaryContainer = FluentColors.OneDriveBlueTint,
            onPrimaryContainer = FluentColors.OneDriveBlueDark,
            secondary = FluentColors.AccentViolet,
            onSecondary = Color(0xFF1E1B4B),
            secondaryContainer = FluentColors.AccentVioletTint,
            onSecondaryContainer = Color(0xFFDDD6FE),
            background = FluentColors.CanvasBackground,
            onBackground = FluentColors.TextPrimary,
            surface = FluentColors.SurfaceCard,
            onSurface = FluentColors.TextPrimary,
            surfaceVariant = FluentColors.SubtleSurface,
            onSurfaceVariant = FluentColors.TextSecondary,
            outline = FluentColors.SubtleBorder,
            outlineVariant = FluentColors.Divider
        )
    } else {
        lightColorScheme(
            primary = FluentColors.OneDriveBlue,
            onPrimary = Color.White,
            primaryContainer = FluentColors.OneDriveBlueTint,
            onPrimaryContainer = FluentColors.OneDriveBlueDark,
            secondary = FluentColors.AccentViolet,
            onSecondary = Color.White,
            secondaryContainer = FluentColors.AccentVioletTint,
            onSecondaryContainer = Color(0xFF5B21B6),
            background = FluentColors.CanvasBackground,
            onBackground = FluentColors.TextPrimary,
            surface = FluentColors.SurfaceCard,
            onSurface = FluentColors.TextPrimary,
            surfaceVariant = FluentColors.SubtleSurface,
            onSurfaceVariant = FluentColors.TextSecondary,
            outline = FluentColors.SubtleBorder,
            outlineVariant = FluentColors.Divider
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = FluentShapes,
        content = content
    )
}
