package br.com.afinadorviola.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TunerColors = darkColorScheme(
    primary = Color(0xFFACF0CA),
    onPrimary = Color(0xFF0E3826),
    primaryContainer = Color(0xFF254D3A),
    onPrimaryContainer = Color(0xFFD0F9E2),
    secondary = Color(0xFFF3CA97),
    onSecondary = Color(0xFF472A10),
    background = Color(0xFF101714),
    onBackground = Color(0xFFF0F7F1),
    surface = Color(0xFF101714),
    onSurface = Color(0xFFF0F7F1),
    surfaceVariant = Color(0xFF19251F),
    onSurfaceVariant = Color(0xFFBBCEC1),
    outline = Color(0xFF84998C),
    outlineVariant = Color(0xFF43564C),
)

@Composable
internal fun AfinadorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TunerColors, content = content)
}
