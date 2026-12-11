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

    val OneDriveBlue: Color get() = if (isDark) Color(0xFF4BA0FF) else Color(0xFF0078D4)
    val OneDriveBlueDark: Color get() = if (isDark) Color(0xFF7CC0FF) else Color(0xFF106EBE)
    val OneDriveBlueTint: Color get() = if (isDark) Color(0xFF1A2938) else Color(0xFFF3F8FD)
    val OneDriveBlueIndicator: Color get() = if (isDark) Color(0xFF21374D) else Color(0xFFE5F1FB)
    val CanvasBackground: Color get() = if (isDark) Color(0xFF0F141A) else Color(0xFFFFFFFF)
    val SurfaceCard: Color get() = if (isDark) Color(0xFF171E26) else Color(0xFFFFFFFF)
    val SubtleSurface: Color get() = if (isDark) Color(0xFF1E2630) else Color(0xFFF8F9FA)
    val SubtleBorder: Color get() = if (isDark) Color(0xFF2B3642) else Color(0xFFE8EAED)
    val Divider: Color get() = if (isDark) Color(0xFF242E3A) else Color(0xFFF0F2F5)
    val TextPrimary: Color get() = if (isDark) Color(0xFFEBF1F5) else Color(0xFF1F2328)
    val TextSecondary: Color get() = if (isDark) Color(0xFF9AA5B1) else Color(0xFF60666F)
    val SuccessGreen: Color get() = if (isDark) Color(0xFF4ADE80) else Color(0xFF107C10)
    val SuccessTint: Color get() = if (isDark) Color(0xFF132A1C) else Color(0xFFF1F8F1)
    val WarningAmber: Color get() = if (isDark) Color(0xFFFB923C) else Color(0xFFD83B01)
    val WarningTint: Color get() = if (isDark) Color(0xFF2C1E12) else Color(0xFFFFF8E6)
    val ErrorRed: Color get() = if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)
    val ErrorTint: Color get() = if (isDark) Color(0xFF311819) else Color(0xFFFCE8E6)
}

private val FluentLightColorScheme = lightColorScheme(
    primary = Color(0xFF0078D4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3F8FD),
    onPrimaryContainer = Color(0xFF106EBE),
    secondary = Color(0xFF106EBE),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F1FB),
    onSecondaryContainer = Color(0xFF106EBE),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1F2328),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2328),
    surfaceVariant = Color(0xFFF3F8FD),
    onSurfaceVariant = Color(0xFF60666F),
    outline = Color(0xFFE8EAED),
    outlineVariant = Color(0xFFF0F2F5)
)

private val FluentDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4BA0FF),
    onPrimary = Color(0xFF0B1929),
    primaryContainer = Color(0xFF1A2938),
    onPrimaryContainer = Color(0xFF7CC0FF),
    secondary = Color(0xFF7CC0FF),
    onSecondary = Color(0xFF0B1929),
    secondaryContainer = Color(0xFF21374D),
    onSecondaryContainer = Color(0xFF7CC0FF),
    background = Color(0xFF0F141A),
    onBackground = Color(0xFFEBF1F5),
    surface = Color(0xFF171E26),
    onSurface = Color(0xFFEBF1F5),
    surfaceVariant = Color(0xFF1A2938),
    onSurfaceVariant = Color(0xFF9AA5B1),
    outline = Color(0xFF2B3642),
    outlineVariant = Color(0xFF242E3A)
)

private val FluentShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentOneDriveTheme(
    themeMode: Int = 0, // 0: System, 1: Light, 2: Dark
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    FluentColors.isDark = useDark
    MaterialTheme(
        colorScheme = if (useDark) FluentDarkColorScheme else FluentLightColorScheme,
        shapes = FluentShapes,
        content = content
    )
}
