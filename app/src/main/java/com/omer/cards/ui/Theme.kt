package com.omer.cards.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.omer.cards.model.AppUiTheme

private val LightColors = lightColorScheme(
    primary = Color(0xFF0A66C2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F0FF),
    onPrimaryContainer = Color(0xFF063F7A),
    secondary = Color(0xFF0F766E),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEDF1F7),
    onSurfaceVariant = Color(0xFF5A6B82),
    outline = Color(0xFFD8E0EB)
)

private val GrayColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDbe6FE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF334155),
    background = Color(0xFFE3E7EE),
    onBackground = Color(0xFF1E293B),
    surface = Color(0xFFF2F4F8),
    onSurface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFFD6DCE6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFC0C9D6)
)

private val NightColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF163A59),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF34D399),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF283548),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

@Composable
fun BusinessCardMakerTheme(
    uiTheme: AppUiTheme,
    content: @Composable () -> Unit
) {
    val scheme = when (uiTheme) {
        AppUiTheme.LIGHT -> LightColors
        AppUiTheme.GRAY -> GrayColors
        AppUiTheme.NIGHT -> NightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
