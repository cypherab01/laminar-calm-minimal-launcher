package com.cypherab01.laminar.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.cypherab01.laminar.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Retro accent palette — kept for the code screen (SmarterPhone-style pause). */
object Retro {
    val Mustard = Color(0xFFDDA63A)
    val Brown = Color(0xFF2A1B0C)
    val Cream = Color(0xFFF3E3C3)
    val Serif = FontFamily.Serif
    val Mono = FontFamily.Monospace
}

/**
 * Colors for content drawn over the wallpaper. Surfaces are "glass": a translucent
 * vertical gradient fill with a brighter top edge, like iOS materials.
 */
@Immutable
data class LaminarColors(
    val content: Color,
    val muted: Color,
    val faint: Color,
    val scrimTop: Color,
    val scrimBottom: Color,
    /** Scrim used under full-page overlays (search, app list, settings). */
    val overlayScrim: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassEdgeTop: Color,
    val glassEdgeBottom: Color,
    /** Fill for "on" states and the selected search result. */
    val selected: Color,
    val onSelected: Color,
    val accent: Color,
    val isDark: Boolean,
)

private val DarkLaminar = LaminarColors(
    content = Color(0xFFFFFFFF),
    muted = Color(0xB3FFFFFF),
    faint = Color(0x66FFFFFF),
    scrimTop = Color(0x33000000),
    scrimBottom = Color(0x66000000),
    overlayScrim = Color(0x66000000),
    glassTop = Color(0x2EFFFFFF),
    glassBottom = Color(0x14FFFFFF),
    glassEdgeTop = Color(0x66FFFFFF),
    glassEdgeBottom = Color(0x14FFFFFF),
    selected = Color(0xF2FFFFFF),
    onSelected = Color(0xFF111111),
    accent = Color(0xFF0A84FF),
    isDark = true,
)

private val LightLaminar = LaminarColors(
    content = Color(0xFF111111),
    muted = Color(0xA6111111),
    faint = Color(0x59111111),
    scrimTop = Color(0x26FFFFFF),
    scrimBottom = Color(0x4DFFFFFF),
    overlayScrim = Color(0x66F2F2F7),
    glassTop = Color(0x99FFFFFF),
    glassBottom = Color(0x66FFFFFF),
    glassEdgeTop = Color(0xE6FFFFFF),
    glassEdgeBottom = Color(0x33FFFFFF),
    selected = Color(0xF2111111),
    onSelected = Color(0xFFFFFFFF),
    accent = Color(0xFF007AFF),
    isDark = false,
)

val LocalLaminarColors = staticCompositionLocalOf { DarkLaminar }

/** Corner radii following iOS-style continuous, generous rounding. */
object Radii {
    val card = RoundedCornerShape(26.dp)
    val tile = RoundedCornerShape(24.dp)
    val pill = RoundedCornerShape(50)
    val dock = RoundedCornerShape(34.dp)
    val sheet = RoundedCornerShape(30.dp)
    val row = RoundedCornerShape(16.dp)
}

/**
 * Glass material, "liquid glass" style: translucent gradient fill, a soft specular glow from the
 * top-left, a lens highlight along the top edge, and a rim light that is bright at the top-left,
 * fades along the sides and catches the light again at the bottom-right (light passing through
 * a thick pane). Pure drawing (no blur of content), all brushes built once per size, so it's cheap
 * enough for every home-screen surface.
 */
fun Modifier.glass(colors: LaminarColors, shape: Shape = Radii.card): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom)), shape)
    // Specular glow + top lens highlight (DESIGN.md §3).
    .drawWithCache {
        val glow = Brush.radialGradient(
            listOf(Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.22f), Color.Transparent),
            center = Offset(size.width * 0.15f, 0f),
            radius = maxOf(size.width, size.height) * 0.9f,
        )
        val lensHeight = minOf(size.height * 0.45f, 36.dp.toPx())
        val lens = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (colors.isDark) 0.07f else 0.16f), Color.Transparent),
            startY = 0f,
            endY = lensHeight,
        )
        onDrawBehind {
            drawRect(glow)
            drawRect(lens, size = size.copy(height = lensHeight))
        }
    }
    .border(
        0.75.dp,
        Brush.linearGradient(
            0f to colors.glassEdgeTop,
            0.45f to colors.glassEdgeBottom,
            0.75f to colors.glassEdgeBottom,
            1f to colors.glassEdgeTop.copy(alpha = colors.glassEdgeTop.alpha * 0.55f),
        ),
        shape,
    )

/**
 * Fill for controls that sit *inside* a glass surface. Stacking glass on glass multiplies
 * the translucency and looks muddy, so nested controls use one flat, subtle tint instead.
 */
fun Modifier.glassInset(colors: LaminarColors, shape: Shape = Radii.pill): Modifier = this
    .clip(shape)
    .background(colors.content.copy(alpha = if (colors.isDark) 0.10f else 0.06f), shape)

/** True inside a glass container (settings groups, dialogs): nested controls use [glassInset]. */
val LocalInsideGlass = staticCompositionLocalOf { false }

/** Tabular numerals so times, durations and temperatures don't jitter as digits change. */
const val TABULAR = "tnum"

/**
 * Inter (rsms/inter v4.1, SIL OFL; licence in docs/licenses): the closest open typeface to
 * Apple's SF Pro. Bundled (not a downloadable font) so home draws in its final font on the
 * very first frame. One variable file; each weight is a point on its `wght` axis.
 */
@OptIn(ExperimentalTextApi::class) // variationSettings: stable behaviour since API 26 (our minSdk)
val Inter = FontFamily(
    listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
        Font(R.font.inter_variable, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    },
)

/** For `style =` on a Text: an explicit style replaces the theme's, so it must carry the family. */
val TabularStyle = TextStyle(fontFamily = Inter, fontFeatureSettings = TABULAR)

private val baseTypography = Typography()

/** Inter everywhere, slightly tighter tracking at large sizes, iOS-like. */
private val LaminarTypography = Typography(
    displayLarge = baseTypography.displayLarge.copy(fontFamily = Inter),
    displayMedium = baseTypography.displayMedium.copy(fontFamily = Inter),
    displaySmall = baseTypography.displaySmall.copy(fontFamily = Inter, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = Inter),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = Inter, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = Inter),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = Inter, fontWeight = FontWeight.SemiBold),
    titleSmall = baseTypography.titleSmall.copy(fontFamily = Inter),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = Inter, letterSpacing = 0.sp),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = Inter, letterSpacing = 0.sp),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = Inter),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = Inter),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = Inter),
    labelSmall = TextStyle(fontFamily = Inter, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
)

@Composable
fun LaminarTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val laminar = if (dark) DarkLaminar else LightLaminar
    val scheme = if (dark) {
        darkColorScheme(
            primary = laminar.accent,
            onPrimary = Color.White,
            surface = Color(0xFF1C1C1E),
            onSurface = Color.White,
            surfaceContainerHigh = Color(0xFF2C2C2E),
            surfaceContainer = Color(0xFF1C1C1E),
        )
    } else {
        lightColorScheme(
            primary = laminar.accent,
            onPrimary = Color.White,
            surface = Color(0xFFF2F2F7),
            onSurface = Color(0xFF111111),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFFFFFFF),
        )
    }
    CompositionLocalProvider(LocalLaminarColors provides laminar) {
        MaterialTheme(colorScheme = scheme, typography = LaminarTypography, content = content)
    }
}
