package com.fairshare.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B6B4D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA7F5D2),
    secondary = Color(0xFF4D6357),
    surface = Color(0xFFFBFDF9),
    background = Color(0xFFFBFDF9),
)

@Composable
fun FairShareTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
