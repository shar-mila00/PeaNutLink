package com.peanut.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    secondary = EarthyBrown,
    background = BackgroundCream,
    surface = SurfaceLight,
    onPrimary = OnPrimary,
    onSecondary = OnPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun PeanutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
