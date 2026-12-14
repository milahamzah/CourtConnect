package com.example.courtconnect.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = CourtConnectPrimaryBlue,
    secondary = CourtConnectAccentBlue,
    primaryContainer = CourtConnectIceBlue,
    secondaryContainer = CourtConnectLogoDarkBlue,
    tertiary = CourtConnectLogoLightBlue,
    error = CourtConnectDialogCancel,             // Map cancel red to standard error slot
    surfaceVariant = CourtConnectDialogBg,         // Map dialog grey background to surface variant slot
    background = Color.White,
    surface = Color.White
)

@Composable
fun CourtConnectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}