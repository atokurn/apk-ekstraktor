package com.example.apkvault.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PremiumDarkColorScheme = darkColorScheme(
    primary = VibrantPurple,
    onPrimary = TextOnPrimary,
    primaryContainer = VibrantPurple.copy(alpha = 0.15f),
    onPrimaryContainer = VibrantPurple,
    secondary = VibrantCyan,
    onSecondary = TextOnPrimary,
    secondaryContainer = VibrantCyan.copy(alpha = 0.15f),
    onSecondaryContainer = VibrantCyan,
    tertiary = ElectricPink,
    onTertiary = TextOnPrimary,
    background = DeepSpaceBlack,
    onBackground = TextPrimary,
    surface = SleekCardGray,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceBorder,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    error = CrimsonRed,
    onError = TextOnPrimary
)

@Composable
fun APKVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PremiumDarkColorScheme,
        typography = Typography,
        content = content
    )
}
