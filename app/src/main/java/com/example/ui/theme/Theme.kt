package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RealWorldColorScheme = darkColorScheme(
    primary = RealAmber,
    onPrimary = ComicInk,
    primaryContainer = RealSurfaceVariant,
    onPrimaryContainer = RealAmberLight,
    secondary = RealBlizzardBlue,
    onSecondary = RealTextPrimary,
    secondaryContainer = RealSurface,
    onSecondaryContainer = RealTextPrimary,
    tertiary = RealCrimsonAccent,
    onTertiary = RealTextPrimary,
    background = RealBackground,
    onBackground = RealTextPrimary,
    surface = RealSurface,
    onSurface = RealTextPrimary,
    surfaceVariant = RealSurfaceVariant,
    onSurfaceVariant = RealTextSecondary,
    outline = ComicInk,
    error = RealCrimsonAccent,
    onError = RealTextPrimary
)

private val EchoWorldColorScheme = darkColorScheme(
    primary = EchoCyan,
    onPrimary = ComicInkEcho,
    primaryContainer = EchoSurfaceVariant,
    onPrimaryContainer = EchoCyan,
    secondary = EchoCrimson,
    onSecondary = EchoTextPrimary,
    secondaryContainer = EchoSurface,
    onSecondaryContainer = EchoTextPrimary,
    tertiary = EchoCrimson,
    onTertiary = EchoTextPrimary,
    background = EchoBackground,
    onBackground = EchoTextPrimary,
    surface = EchoSurface,
    onSurface = EchoTextPrimary,
    surfaceVariant = EchoSurfaceVariant,
    onSurfaceVariant = EchoTextSecondary,
    outline = ComicInkEcho,
    error = EchoCrimson,
    onError = EchoTextPrimary
)

@Composable
fun TwoSidesMirrorTheme(
    isEchoWorld: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isEchoWorld) EchoWorldColorScheme else RealWorldColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DetectiveTypography,
        content = content
    )
}
