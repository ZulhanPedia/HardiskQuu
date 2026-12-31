package com.zulhanpedia.hardiskquu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Slate900 = Color(0xFF0F172A)
val Slate600 = Color(0xFF475569)
val Slate100 = Color(0xFFF1F5F9)
val SurfaceBg = Color(0xFFF6F8F9)
val Emerald600 = Color(0xFF0D9488)
val Emerald50 = Color(0xFFECFDF5)

private val HardiskLightColors = lightColorScheme(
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

private val HardiskDarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    secondary = Color(0xFFE2E8F0),
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF162235),
    onSurfaceVariant = Color(0xFF94A3B8)
)

@Composable
fun HardiskQuuTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HardiskDarkColors else HardiskLightColors,
        content = content
    )
}
