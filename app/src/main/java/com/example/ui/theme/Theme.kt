package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudyPulseExtendedColors(
    val border: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val indigo: Color,
    val indigoContainer: Color,
    val cardElevated: Color
)

val LocalStudyPulseColors = staticCompositionLocalOf {
    StudyPulseExtendedColors(
        border = SubtleBorderDark,
        emerald = EmeraldAccent,
        emeraldContainer = EmeraldAccent.copy(alpha = 0.14f),
        amber = AmberAccent,
        amberContainer = AmberAccent.copy(alpha = 0.14f),
        indigo = ElectricIndigo,
        indigoContainer = ElectricIndigo.copy(alpha = 0.16f),
        cardElevated = MidnightElevated
    )
}

private val StudyPulseDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = ElectricIndigo.copy(alpha = 0.22f),
    onPrimaryContainer = ElectricIndigoBright,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldAccent.copy(alpha = 0.2f),
    onSecondaryContainer = EmeraldSoft,
    tertiary = AmberAccent,
    onTertiary = Color(0xFF1F1600),
    tertiaryContainer = AmberAccent.copy(alpha = 0.2f),
    onTertiaryContainer = AmberSoft,
    background = SoftCharcoal,
    onBackground = TextPrimaryDark,
    surface = MidnightCard,
    onSurface = TextPrimaryDark,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = SubtleBorderDark,
    error = RoseError,
    onError = Color.White
)

private val StudyPulseLightColorScheme = lightColorScheme(
    primary = ElectricIndigoDeep,
    onPrimary = Color.White,
    primaryContainer = ElectricIndigo.copy(alpha = 0.12f),
    onPrimaryContainer = ElectricIndigoDeep,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldAccent.copy(alpha = 0.14f),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberAccent.copy(alpha = 0.15f),
    onTertiaryContainer = Color(0xFF92400E),
    background = CloudBackground,
    onBackground = TextPrimaryLight,
    surface = PureCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SoftSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SubtleBorderLight,
    error = RoseError,
    onError = Color.White
)

private val StudyPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun StudyPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudyPulseDarkColorScheme else StudyPulseLightColorScheme
    val extendedColors = if (darkTheme) {
        StudyPulseExtendedColors(
            border = SubtleBorderDark,
            emerald = EmeraldSoft,
            emeraldContainer = EmeraldAccent.copy(alpha = 0.16f),
            amber = AmberSoft,
            amberContainer = AmberAccent.copy(alpha = 0.16f),
            indigo = ElectricIndigoBright,
            indigoContainer = ElectricIndigo.copy(alpha = 0.18f),
            cardElevated = MidnightElevated
        )
    } else {
        StudyPulseExtendedColors(
            border = SubtleBorderLight,
            emerald = EmeraldAccent,
            emeraldContainer = EmeraldAccent.copy(alpha = 0.12f),
            amber = AmberAccent,
            amberContainer = AmberAccent.copy(alpha = 0.14f),
            indigo = ElectricIndigoDeep,
            indigoContainer = ElectricIndigo.copy(alpha = 0.12f),
            cardElevated = SoftSurfaceLight
        )
    }

    CompositionLocalProvider(LocalStudyPulseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudyPulseTypography,
            shapes = StudyPulseShapes,
            content = content
        )
    }
}
