package com.bikeplay.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object BikePlayColors {
    val OledBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF101318)
    val SurfaceElevated = Color(0xFF1A1F28)
    val CarBlue = Color(0xFF2F80ED)
    val MotorcycleOrange = Color(0xFFFF6D00)
    val EcoGreen = Color(0xFF00C853)
    val AlertRed = Color(0xFFFF3B30)
    val AmberWarn = Color(0xFFFFB300)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF9AA4B2)
}

data class CockpitDimensions(
    val minTouchTarget: Dp = 56.dp,
    val cardCornerRadius: Dp = 20.dp,
    val dockWidth: Dp = 84.dp
)

val LocalCockpitDimensions = staticCompositionLocalOf { CockpitDimensions() }

private val OledColorScheme = darkColorScheme(
    primary = BikePlayColors.CarBlue,
    secondary = BikePlayColors.MotorcycleOrange,
    tertiary = BikePlayColors.EcoGreen,
    background = BikePlayColors.OledBlack,
    surface = BikePlayColors.SurfaceDark,
    surfaceVariant = BikePlayColors.SurfaceElevated,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = BikePlayColors.TextPrimary,
    onSurface = BikePlayColors.TextPrimary,
    onSurfaceVariant = BikePlayColors.TextSecondary,
    error = BikePlayColors.AlertRed
)

private val CockpitTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = BikePlayColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = BikePlayColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = BikePlayColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = BikePlayColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = BikePlayColors.TextSecondary
    )
)

@Composable
fun BikePlayTheme(
    gloveMode: Boolean = true,
    oledTrueBlack: Boolean = true,
    content: @Composable () -> Unit
) {
    val dims = if (gloveMode) {
        CockpitDimensions(minTouchTarget = 64.dp, cardCornerRadius = 22.dp, dockWidth = 88.dp)
    } else {
        CockpitDimensions(minTouchTarget = 48.dp, cardCornerRadius = 18.dp, dockWidth = 76.dp)
    }
    val colors = if (oledTrueBlack) {
        OledColorScheme
    } else {
        OledColorScheme.copy(background = Color(0xFF0B0E14))
    }

    CompositionLocalProvider(LocalCockpitDimensions provides dims) {
        MaterialTheme(
            colorScheme = colors,
            typography = CockpitTypography,
            content = content
        )
    }
}
