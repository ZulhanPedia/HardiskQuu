package com.zulhanpedia.hardiskquu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Slate900 = Color(0xFF0F172A)
val Slate600 = Color(0xFF475569)
val Slate100 = Color(0xFFF1F5F9)
val SurfaceBg = Color(0xFFF6F8F9)
val Emerald600 = Color(0xFF059669)
val Emerald50 = Color(0xFFECFDF5)

private val HardiskColors = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    secondary = Slate900,
    onSecondary = Color.White,
    background = SurfaceBg,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600
)

@Composable
fun HardiskQuuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HardiskColors,
        content = content
    )
}
