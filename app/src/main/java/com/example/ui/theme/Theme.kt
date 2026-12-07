package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = OnSaffronPrimary,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = OnSaffronContainer,
    secondary = KumkumSecondary,
    onSecondary = OnKumkumSecondary,
    secondaryContainer = KumkumContainer,
    onSecondaryContainer = OnKumkumContainer,
    tertiary = TulsiTertiary,
    onTertiary = OnTulsiTertiary,
    tertiaryContainer = TulsiContainer,
    onTertiaryContainer = OnTulsiTertiaryContainer,
    background = SandalwoodBackground,
    onBackground = OnSandalwood,
    surface = SandalwoodSurface,
    onSurface = OnSandalwood,
    surfaceVariant = SandalwoodSurfaceVariant,
    onSurfaceVariant = OnSandalwoodVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorRed,
    onError = OnErrorRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSaffronPrimary,
    onPrimary = DarkOnSaffronPrimary,
    primaryContainer = DarkSaffronContainer,
    onPrimaryContainer = DarkOnSaffronContainer,
    secondary = DarkKumkumSecondary,
    onSecondary = DarkOnKumkumSecondary,
    secondaryContainer = DarkKumkumContainer,
    onSecondaryContainer = DarkOnKumkumContainer,
    tertiary = DarkTulsiTertiary,
    onTertiary = DarkOnTulsiTertiary,
    tertiaryContainer = DarkTulsiContainer,
    onTertiaryContainer = DarkOnTulsiContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkKumkumSecondary,
    onError = DarkOnKumkumSecondary,
    errorContainer = DarkKumkumContainer,
    onErrorContainer = DarkOnKumkumContainer
)

@Composable
fun ShakhaSathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
