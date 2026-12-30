package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VoiceClubColorScheme = lightColorScheme(
    primary = ClubBluePrimary,
    onPrimary = Color.White,
    primaryContainer = ClubBlueContainer,
    onPrimaryContainer = ClubBlueDeep,
    secondary = ClubAmberGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = Color(0xFFFFF0C7),
    onSecondaryContainer = Color(0xFF5A3900),
    tertiary = ClubVioletGlow,
    onTertiary = Color.White,
    background = ClubSurfaceLight,
    onBackground = ClubInkPrimary,
    surface = ClubCardLight,
    onSurface = ClubInkPrimary,
    surfaceVariant = Color(0xFFEDF1F8),
    onSurfaceVariant = ClubInkSecondary,
    outline = ClubOutlineLight,
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val VoiceClubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoiceClubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoiceClubColorScheme,
        typography = VoiceClubTypography,
        shapes = VoiceClubShapes,
        content = content
    )
}
