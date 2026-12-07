package com.cypherab01.launcher.ui.theme

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.cypherab01.launcher.data.BackgroundStyle

/** A soft "mesh" gradient: a base colour plus three large blurred colour blobs. */
@Immutable
data class MeshPalette(val base: Color, val blobs: List<Color>)

/** Blob centres/radii as fractions of the screen, shared by every palette. */
private val BLOB_LAYOUT = listOf(
    Triple(0.15f, 0.12f, 0.75f),
    Triple(0.95f, 0.45f, 0.70f),
    Triple(0.25f, 0.95f, 0.85f),
)

fun BackgroundStyle.palette(dark: Boolean): MeshPalette? = when (this) {
    BackgroundStyle.AURORA -> if (dark) {
        MeshPalette(Color(0xFF0B1026), listOf(Color(0xFF4B3A9A), Color(0xFF0F6E7E), Color(0xFF8A3468)))
    } else {
        MeshPalette(Color(0xFFEEF0FA), listOf(Color(0xFFC9C3F5), Color(0xFFB4E2EA), Color(0xFFF3C6DD)))
    }
    BackgroundStyle.OCEAN -> if (dark) {
        MeshPalette(Color(0xFF05131D), listOf(Color(0xFF0D5A7A), Color(0xFF1B62B0), Color(0xFF0B8592)))
    } else {
        MeshPalette(Color(0xFFEAF4FA), listOf(Color(0xFFB9DDF2), Color(0xFFC9DEFF), Color(0xFFB7ECEE)))
    }
    BackgroundStyle.EMBER -> if (dark) {
        MeshPalette(Color(0xFF170C08), listOf(Color(0xFF8A3A16), Color(0xFFB0601F), Color(0xFF6A2033)))
    } else {
        MeshPalette(Color(0xFFFBF1EA), listOf(Color(0xFFF6CDB0), Color(0xFFF8DDBC), Color(0xFFEFC5CD)))
    }
    BackgroundStyle.GRAPHITE -> if (dark) {
        MeshPalette(Color(0xFF0D0D10), listOf(Color(0xFF34343C), Color(0xFF1E2A38), Color(0xFF3A322A)))
    } else {
        MeshPalette(Color(0xFFF1F1F4), listOf(Color(0xFFDCDCE4), Color(0xFFD3DEEA), Color(0xFFE9E1D7)))
    }
    BackgroundStyle.SYSTEM -> null
}

/**
 * Draws a mesh background. Brushes are built once per size (drawWithCache) and nothing here
 * reads changing state, so it is drawn once and never recomposes.
 */
@Composable
fun MeshBackground(palette: MeshPalette, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val longSide = maxOf(size.width, size.height)
            val brushes = palette.blobs.zip(BLOB_LAYOUT) { color, (fx, fy, fr) ->
                val center = Offset(size.width * fx, size.height * fy)
                Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = 0.35f), Color.Transparent),
                    center = center,
                    radius = longSide * fr,
                )
            }
            onDrawBehind {
                drawRect(palette.base)
                brushes.forEach { drawRect(it) }
            }
        },
    )
}
