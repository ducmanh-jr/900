package com.englishlearning.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FluentColors {
    val OneDriveBlue = Color(0xFF0078D4)
    val OneDriveBlueDark = Color(0xFF106EBE)
    val OneDriveBlueTint = Color(0xFFF3F8FD)
    val OneDriveBlueIndicator = Color(0xFFE5F1FB)
    val CanvasBackground = Color(0xFFFFFFFF)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SubtleSurface = Color(0xFFF8F9FA)
    val SubtleBorder = Color(0xFFE8EAED)
    val Divider = Color(0xFFF0F2F5)
    val TextPrimary = Color(0xFF1F2328)
    val TextSecondary = Color(0xFF60666F)
    val SuccessGreen = Color(0xFF107C10)
    val SuccessTint = Color(0xFFF1F8F1)
    val WarningAmber = Color(0xFFD83B01)
    val WarningTint = Color(0xFFFFF8E6)
    val ErrorRed = Color(0xFFC5221F)
    val ErrorTint = Color(0xFFFCE8E6)
}

private val FluentLightColorScheme = lightColorScheme(
    primary = FluentColors.OneDriveBlue,
    onPrimary = Color.White,
    primaryContainer = FluentColors.OneDriveBlueTint,
    onPrimaryContainer = FluentColors.OneDriveBlueDark,
    secondary = FluentColors.OneDriveBlueDark,
    onSecondary = Color.White,
    secondaryContainer = FluentColors.OneDriveBlueIndicator,
    onSecondaryContainer = FluentColors.OneDriveBlueDark,
    background = FluentColors.CanvasBackground,
    onBackground = FluentColors.TextPrimary,
    surface = FluentColors.SurfaceCard,
    onSurface = FluentColors.TextPrimary,
    surfaceVariant = FluentColors.OneDriveBlueTint,
    onSurfaceVariant = FluentColors.TextSecondary,
    outline = FluentColors.SubtleBorder,
    outlineVariant = FluentColors.Divider
)

private val FluentShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentOneDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FluentLightColorScheme,
        shapes = FluentShapes,
        content = content
    )
}
