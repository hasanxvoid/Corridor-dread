package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HorrorDarkColorScheme = darkColorScheme(
    primary = BloodCrimson,
    onPrimary = BoneWhite,
    primaryContainer = DeepWine,
    onPrimaryContainer = BoneWhite,
    secondary = FlickerAmber,
    onSecondary = VoidBlack,
    secondaryContainer = DimGold,
    onSecondaryContainer = BoneWhite,
    tertiary = ColdFogBlue,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = BoneWhite,
    surface = CorridorCharcoal,
    onSurface = BoneWhite,
    surfaceVariant = RustSurface,
    onSurfaceVariant = AshGray,
    outline = MutedStone,
    error = BrightScarlet,
    onError = VoidBlack
)

@Composable
fun CorridorDreadTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HorrorDarkColorScheme,
        typography = HorrorTypography,
        content = content
    )
}
