package com.cypherab01.laminar.ui.theme

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.cypherab01.laminar.data.BackgroundStyle

/** One soft colour blob: centre and radius as fractions of the screen (radius of its long side). */
@Immutable
data class Blob(val color: Color, val x: Float, val y: Float, val r: Float)

/**
 * A soft "mesh" gradient, iOS-wallpaper style: a base colour, a few large blurred colour blobs,
 * a faint diagonal light sheen (what makes glass over it read as lit from the top-left) and a
 * gentle darkening at the bottom so the dock and labels keep their contrast.
 * [accent] is the one accent colour used on this background (DESIGN.md §5).
 */
@Immutable
data class MeshPalette(
    val base: Color,
    val blobs: List<Blob>,
    val accent: Color,
    val sheen: Float = 0.06f,
    val floor: Float = 0.10f,
)

/** The classic three-blob layout (top-left, right, bottom-left). */
private fun classic(a: Color, b: Color, c: Color) = listOf(
    Blob(a, 0.15f, 0.12f, 0.75f),
    Blob(b, 0.95f, 0.45f, 0.70f),
    Blob(c, 0.25f, 0.95f, 0.85f),
)

/** Four blobs, iOS 26-like: a bright bloom near the top, colour sweeping down the sides. */
private fun bloom(top: Color, right: Color, left: Color, bottom: Color) = listOf(
    Blob(left, -0.05f, 0.55f, 0.70f),
    Blob(right, 1.05f, 0.30f, 0.75f),
    Blob(bottom, 0.70f, 1.05f, 0.80f),
    Blob(top, 0.40f, 0.02f, 0.65f),
)

fun BackgroundStyle.palette(dark: Boolean): MeshPalette? = basePalette(dark)?.let {
    // Light backgrounds: a brighter sheen, and only a hint of the bottom darkening (it looks grey otherwise).
    if (dark) it else it.copy(sheen = it.sheen + 0.10f, floor = 0.03f)
}

private fun BackgroundStyle.basePalette(dark: Boolean): MeshPalette? = when (this) {
    BackgroundStyle.AURORA -> if (dark) {
        MeshPalette(Color(0xFF0B1026), classic(Color(0xFF4B3A9A), Color(0xFF0F6E7E), Color(0xFF8A3468)), Color(0xFFA48BFF))
    } else {
        MeshPalette(Color(0xFFEEF0FA), classic(Color(0xFFC9C3F5), Color(0xFFB4E2EA), Color(0xFFF3C6DD)), Color(0xFF6E56CF))
    }
    BackgroundStyle.OCEAN -> if (dark) {
        MeshPalette(Color(0xFF05131D), classic(Color(0xFF0D5A7A), Color(0xFF1B62B0), Color(0xFF0B8592)), Color(0xFF4FB3FF))
    } else {
        MeshPalette(Color(0xFFEAF4FA), classic(Color(0xFFB9DDF2), Color(0xFFC9DEFF), Color(0xFFB7ECEE)), Color(0xFF0A72D1))
    }
    BackgroundStyle.EMBER -> if (dark) {
        MeshPalette(Color(0xFF170C08), classic(Color(0xFF8A3A16), Color(0xFFB0601F), Color(0xFF6A2033)), Color(0xFFFF8A65))
    } else {
        MeshPalette(Color(0xFFFBF1EA), classic(Color(0xFFF6CDB0), Color(0xFFF8DDBC), Color(0xFFEFC5CD)), Color(0xFFD9542B))
    }
    BackgroundStyle.GRAPHITE -> if (dark) {
        MeshPalette(Color(0xFF0D0D10), classic(Color(0xFF34343C), Color(0xFF1E2A38), Color(0xFF3A322A)), Color(0xFF0A84FF))
    } else {
        MeshPalette(Color(0xFFF1F1F4), classic(Color(0xFFDCDCE4), Color(0xFFD3DEEA), Color(0xFFE9E1D7)), Color(0xFF007AFF))
    }
    // Deep navy with a cool light bloom at the top, like a night-mode iOS wallpaper.
    BackgroundStyle.MIDNIGHT -> if (dark) {
        MeshPalette(
            Color(0xFF03050F),
            bloom(Color(0xFF3B5BDB), Color(0xFF1C2E7A), Color(0xFF14365C), Color(0xFF2A1A5E)),
            Color(0xFF7C9BFF), sheen = 0.07f,
        )
    } else {
        MeshPalette(
            Color(0xFFE9EDFB),
            bloom(Color(0xFFB8C7FF), Color(0xFFC6CFF5), Color(0xFFBFD6EE), Color(0xFFD5CBF2)),
            Color(0xFF3355D6),
        )
    }
    // Violet sky melting into a warm orange horizon.
    BackgroundStyle.DUSK -> if (dark) {
        MeshPalette(
            Color(0xFF120A1F),
            bloom(Color(0xFF6B3FA0), Color(0xFF9B3D6E), Color(0xFF3A2A7A), Color(0xFFC0602A)),
            Color(0xFFFFA877),
        )
    } else {
        MeshPalette(
            Color(0xFFF7EEF6),
            bloom(Color(0xFFD9C6F5), Color(0xFFF4C3D8), Color(0xFFCFCBF5), Color(0xFFFBD3B4)),
            Color(0xFFC2541F),
        )
    }
    // Soft pinks and peach.
    BackgroundStyle.BLOOM -> if (dark) {
        MeshPalette(
            Color(0xFF1A0A12),
            bloom(Color(0xFFB0476E), Color(0xFF7A2E5A), Color(0xFF8F4A3A), Color(0xFF5A2A6E)),
            Color(0xFFFF8FB3),
        )
    } else {
        MeshPalette(
            Color(0xFFFCF0F3),
            bloom(Color(0xFFF8C8D8), Color(0xFFF2D0E6), Color(0xFFFAD8C8), Color(0xFFE6D2F2)),
            Color(0xFFC23A6B),
        )
    }
    // Calm greens with a touch of teal.
    BackgroundStyle.SAGE -> if (dark) {
        MeshPalette(
            Color(0xFF07120D),
            bloom(Color(0xFF3F7A5A), Color(0xFF1F5A50), Color(0xFF2E4A2A), Color(0xFF1A4A5E)),
            Color(0xFF7FD6A8),
        )
    } else {
        MeshPalette(
            Color(0xFFEFF5EF),
            bloom(Color(0xFFCDE6D2), Color(0xFFC4E2DC), Color(0xFFDCE8C8), Color(0xFFC6DDE6)),
            Color(0xFF2F7D55),
        )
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
            val brushes = palette.blobs.map { b ->
                Brush.radialGradient(
                    colors = listOf(b.color, b.color.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * b.x, size.height * b.y),
                    radius = longSide * b.r,
                )
            }
            val sheen = Brush.linearGradient(
                listOf(Color.White.copy(alpha = palette.sheen), Color.Transparent, Color.Transparent),
                start = Offset.Zero,
                end = Offset(size.width, size.height * 0.7f),
            )
            val floor = Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = palette.floor)),
                startY = size.height * 0.6f,
                endY = size.height,
            )
            onDrawBehind {
                drawRect(palette.base)
                brushes.forEach { drawRect(it) }
                drawRect(sheen)
                drawRect(floor)
            }
        },
    )
}
