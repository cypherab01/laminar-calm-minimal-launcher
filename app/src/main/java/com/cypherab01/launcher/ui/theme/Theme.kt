package com.cypherab01.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Retro accent palette (code screen, highlights). */
object Retro {
    val Mustard = Color(0xFFDDA63A)
    val MustardDeep = Color(0xFFC48E22)
    val Brown = Color(0xFF2A1B0C)
    val BrownSoft = Color(0xFF3A2814)
    val Cream = Color(0xFFF3E3C3)
    val Serif = FontFamily.Serif
    val Mono = FontFamily.Monospace
}

/** Colors for content drawn directly over the wallpaper. */
@Immutable
data class LaminarColors(
    val content: Color,
    val muted: Color,
    val line: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    val sheet: Color,
    val chip: Color,
    val accent: Color,
)

private val DarkLaminar = LaminarColors(
    content = Color(0xFFF5F1EA),
    muted = Color(0xB3F5F1EA),
    line = Color(0xCCF5F1EA),
    scrimTop = Color(0x80000000),
    scrimBottom = Color(0xA6000000),
    sheet = Color(0xF2141210),
    chip = Color(0x26FFFFFF),
    accent = Retro.Mustard,
)

private val LightLaminar = LaminarColors(
    content = Color(0xFF1C1814),
    muted = Color(0xB31C1814),
    line = Color(0xCC1C1814),
    scrimTop = Color(0x99FFFDF8),
    scrimBottom = Color(0xC7FFFDF8),
    sheet = Color(0xF7FBF8F2),
    chip = Color(0x1F000000),
    accent = Retro.MustardDeep,
)

val LocalLaminarColors = staticCompositionLocalOf { DarkLaminar }

val BorderWidth = 1.5.dp

@Composable
fun LaminarTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val laminar = if (dark) DarkLaminar else LightLaminar
    val scheme = if (dark) {
        darkColorScheme(
            primary = Retro.Mustard,
            onPrimary = Retro.Brown,
            surface = Color(0xFF1B1916),
            onSurface = laminar.content,
            surfaceContainerHigh = Color(0xFF26231F),
        )
    } else {
        lightColorScheme(
            primary = Retro.MustardDeep,
            onPrimary = Color.White,
            surface = Color(0xFFFBF8F2),
            onSurface = laminar.content,
            surfaceContainerHigh = Color(0xFFF1ECE2),
        )
    }
    CompositionLocalProvider(LocalLaminarColors provides laminar) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
