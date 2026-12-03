package com.veto.pathoaviaires.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AvianTeal = Color(0xFF0F5257)
private val AvianTealLight = Color(0xFFE0F2F1)
private val MedicalCoral = Color(0xFFD9534F)

private val LightColors = lightColorScheme(
    primary = AvianTeal,
    onPrimary = Color.White,
    primaryContainer = AvianTealLight,
    onPrimaryContainer = Color(0xFF06292C),
    secondary = Color(0xFF2E7D32),
    tertiary = MedicalCoral,
    background = Color(0xFFF7F9F9),
    surface = Color.White
)

@Composable
fun PathoAviairesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
