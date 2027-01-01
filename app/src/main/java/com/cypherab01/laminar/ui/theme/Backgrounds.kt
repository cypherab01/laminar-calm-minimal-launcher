package com.cypherab01.laminar.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.cypherab01.laminar.data.Background
import com.cypherab01.laminar.data.BackgroundFilter
import com.cypherab01.laminar.data.BackgroundStyle
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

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
    /** Optional faint line/shape layer over the blobs (generated backgrounds only). */
    val pattern: Pattern? = null,
    /** What a generated background is made of (for filtering and de-duplicating); null for presets. */
    val traits: GenTraits? = null,
)

/** The choices behind a generated background: base [hue], colour [scheme], [muted], [pattern] kind. */
@Immutable
data class GenTraits(val hue: Float, val scheme: Scheme, val muted: Boolean, val pattern: PatternKind?)

enum class Scheme { ANALOGOUS, SPLIT, TRIAD, MONO }

/** What a [Pattern] draws. Kept faint so home stays calm and text stays legible. */
enum class PatternKind { WAVES, RINGS, DUNES }

/**
 * A faint maths pattern over the mesh. Positions are fractions of the screen; [scale] sets line spacing
 * (as a fraction of the long side); [freq]/[phase] shape the sine curves; [layers] carries the colours for DUNES.
 */
@Immutable
data class Pattern(
    val kind: PatternKind,
    val color: Color,
    val alpha: Float,
    val x: Float,
    val y: Float,
    val scale: Float,
    val freq: Float,
    val phase: Float,
    val layers: List<Color> = emptyList(),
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

fun Background.palette(dark: Boolean): MeshPalette? = when (this) {
    is Background.Preset -> style.palette(dark)
    is Background.Generated -> generatedPalette(index, dark)
}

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


// --- Generated backgrounds ----------------------------------------------------------------------

/**
 * Generated background [index] for light or dark mode: pure maths from the number, so the
 * picker can offer endless backgrounds without shipping a single image. The same index always
 * gives the same picture (light and dark share hues and layout, so it keeps its identity).
 *
 * Recipe: a base hue and a colour scheme (analogous, split-complementary, triad or near-mono)
 * give 3–4 hues; HSL keeps them deep and soft in dark mode, pale and airy in light mode. Blob
 * positions are jittered around the top / sides / bottom so there's always a lit top and a quieter
 * middle for the clock. About half get a faint pattern (waves, rings or dunes).
 */
fun generatedPalette(index: Int, dark: Boolean): MeshPalette {
    val rnd = Random(Background.mix64(index.toLong() + GEN_SALT))
    val hue = rnd.nextFloat() * 360f
    val scheme = rnd.nextInt(10)
    val kind = when {
        scheme < 3 -> Scheme.ANALOGOUS
        scheme < 6 -> Scheme.SPLIT
        scheme < 8 -> Scheme.TRIAD
        else -> Scheme.MONO
    }
    val offsets = when (kind) {
        Scheme.ANALOGOUS -> listOf(0f, 25f, -30f, 50f)
        Scheme.SPLIT -> listOf(0f, 150f, 210f, 30f)
        Scheme.TRIAD -> listOf(0f, 120f, 240f, 60f)
        Scheme.MONO -> listOf(0f, 8f, -8f, 15f)
    }
    val hues = offsets.map { (hue + it + rnd.nextFloat() * 14f - 7f).mod(360f) }
    // About one in eight is muted (graphite-like), the rest are colourful.
    val muted = rnd.nextInt(8) == 0
    val sat = if (muted) 0.10f + rnd.nextFloat() * 0.08f else 0.45f + rnd.nextFloat() * 0.25f

    val blobCount = 3 + rnd.nextInt(2)
    // Anchors: top bloom, right, left, bottom; each jittered.
    val anchors = listOf(
        Triple(0.40f, 0.02f, 0.65f),
        Triple(1.02f, 0.35f, 0.72f),
        Triple(-0.02f, 0.60f, 0.70f),
        Triple(0.65f, 1.02f, 0.80f),
    ).shuffled(rnd).take(blobCount)
    fun jitter(v: Float, amount: Float) = v + (rnd.nextFloat() - 0.5f) * amount
    val geometry = anchors.map { (x, y, r) -> Triple(jitter(x, 0.30f), jitter(y, 0.20f), jitter(r, 0.20f)) }

    // Drawn the same way in both modes, so light and dark get the same layout and pattern.
    val baseShade = rnd.nextFloat()
    val blobShades = List(blobCount) { rnd.nextFloat() }
    val base: Color
    val blobs: List<Blob>
    if (dark) {
        base = hsl(hues[0], sat * 0.6f, 0.035f + baseShade * 0.03f)
        blobs = geometry.mapIndexed { i, (x, y, r) ->
            Blob(toned(hues[i], sat, 0.24f + blobShades[i] * 0.14f, maxLuma = 0.40f), x, y, r)
        }
    } else {
        base = hsl(hues[0], sat * 0.5f, 0.95f)
        blobs = geometry.mapIndexed { i, (x, y, r) ->
            Blob(toned(hues[i], (sat + 0.15f).coerceAtMost(0.85f), 0.80f + blobShades[i] * 0.07f, minLuma = 0.68f), x, y, r)
        }
    }

    // Accent: the scheme's second hue (or the base one when muted, as iOS blue), readable under white text/thumbs.
    // Yellow can't be both readable under a white thumb and not muddy olive, so lean it to amber.
    val accentHue = if (muted) 211f else hues[1].let { if (it in 45f..80f) it - 30f else it }
    val accent = if (dark) toned(accentHue, 0.85f, 0.68f, minLuma = 0.45f) else toned(accentHue, 0.70f, 0.42f, maxLuma = 0.40f)

    val pattern = when (rnd.nextInt(6)) {
        0, 1, 2 -> null
        3 -> Pattern(
            PatternKind.WAVES, lineColor(hues[0], dark), if (dark) 0.09f else 0.13f,
            x = 0f, y = 0.35f + rnd.nextFloat() * 0.35f, scale = 0.018f + rnd.nextFloat() * 0.014f,
            freq = 0.8f + rnd.nextFloat() * 1.4f, phase = rnd.nextFloat() * 2f * PI.toFloat(),
        )
        4 -> Pattern(
            PatternKind.RINGS, lineColor(hues[0], dark), if (dark) 0.10f else 0.14f,
            x = rnd.nextFloat() * 1.2f - 0.1f, y = if (rnd.nextBoolean()) -0.05f else 1.05f,
            scale = 0.045f + rnd.nextFloat() * 0.04f, freq = 0f, phase = 0f,
        )
        else -> Pattern(
            PatternKind.DUNES, lineColor(hues[0], dark), if (dark) 0.30f else 0.35f,
            x = 0f, y = 0.55f + rnd.nextFloat() * 0.12f, scale = 0.03f + rnd.nextFloat() * 0.03f,
            freq = 0.6f + rnd.nextFloat() * 0.9f, phase = rnd.nextFloat() * 2f * PI.toFloat(),
            layers = (1..3).map { i -> blobs[i % blobs.size].color },
        )
    }
    val traits = GenTraits(hues[0], kind, muted, pattern?.kind)
    val palette = MeshPalette(base, blobs, accent, pattern = pattern, traits = traits)
    return if (dark) palette else palette.copy(sheen = palette.sheen + 0.10f, floor = 0.03f)
}

private const val GEN_SALT = 0x4C414D49L // "LAMI"

// --- Browsing ------------------------------------------------------------------------------------

/** How many clearly different generated backgrounds the gallery shows. */
const val CURATED_COUNT = 40

/**
 * A short list of generated backgrounds that look clearly different from each other: walk the
 * numbers in order and keep one only if it's at least [MIN_DISTANCE] from every one kept so far
 * (see [traitDistance]). Only about 40 pass, so that's the gallery. Surprise me and the daily pick
 * still use the whole range; this is only what's worth browsing.
 *
 * The walk takes ~13,000 palettes (too slow for the main thread), so its result is baked into
 * [CURATED_INDICES]; `BackgroundTest` re-runs it and fails if the recipe changed without updating them.
 */
val CURATED_GENERATED: List<Pair<Background.Generated, GenTraits>> by lazy {
    CURATED_INDICES.map { Background.Generated(it) to generatedPalette(it, dark = true).traits!! }
}

/** Re-runs the walk behind [CURATED_INDICES] (tests only). */
internal fun computeCuratedIndices(): List<Int> {
    val kept = ArrayList<GenTraits>(CURATED_COUNT)
    val indices = ArrayList<Int>(CURATED_COUNT)
    var i = 0
    while (kept.size < CURATED_COUNT && i < CURATED_SCAN_LIMIT) {
        val t = generatedPalette(i, dark = true).traits!!
        if (kept.all { traitDistance(it, t) >= MIN_DISTANCE }) {
            kept += t
            indices += i
        }
        i++
    }
    return indices
}

private const val CURATED_SCAN_LIMIT = 20_000
private const val MIN_DISTANCE = 1f

/**
 * How different two generated backgrounds look: 1 ≈ "clearly different". A 60° hue step counts 1,
 * a different pattern 0.7, a different colour scheme 0.5, muted vs colourful 2.
 */
fun traitDistance(a: GenTraits, b: GenTraits): Float {
    val dh = kotlin.math.abs(a.hue - b.hue).let { if (it > 180f) 360f - it else it }
    val hue = if (a.muted && b.muted) 0f else dh / 60f
    return hue +
        (if (a.pattern != b.pattern) 0.7f else 0f) +
        (if (a.scheme != b.scheme) 0.5f else 0f) +
        (if (a.muted != b.muted) 2f else 0f)
}

/** Colour family of a generated background, from its base hue (muted ones are Mono). */
fun GenTraits.family(): BackgroundFilter = when {
    muted -> BackgroundFilter.MONO
    hue < 70f || hue >= 330f -> BackgroundFilter.WARM
    hue < 170f -> BackgroundFilter.GREEN
    else -> BackgroundFilter.COOL
}

private fun BackgroundStyle.family(): BackgroundFilter? = when (this) {
    BackgroundStyle.AURORA, BackgroundStyle.OCEAN, BackgroundStyle.MIDNIGHT -> BackgroundFilter.COOL
    BackgroundStyle.EMBER, BackgroundStyle.DUSK, BackgroundStyle.BLOOM -> BackgroundFilter.WARM
    BackgroundStyle.SAGE -> BackgroundFilter.GREEN
    BackgroundStyle.GRAPHITE -> BackgroundFilter.MONO
    BackgroundStyle.SYSTEM -> null
}

/** Gallery contents for [filter]: matching presets first (Wallpaper only under All), then curated generated ones. */
fun galleryFor(filter: BackgroundFilter): List<Background> {
    val presets = Background.PRESETS.filter { bg ->
        val style = (bg as Background.Preset).style
        filter == BackgroundFilter.ALL || style.family() == filter
    }
    return presets + CURATED_GENERATED.filter { (_, t) -> t.fits(filter) }.map { it.first }
}

/** Whether a generated background belongs to [filter]. Patterned cuts across the colour families. */
fun GenTraits.fits(filter: BackgroundFilter): Boolean = when (filter) {
    BackgroundFilter.ALL -> true
    BackgroundFilter.PATTERNED -> pattern != null
    else -> family() == filter
}

/**
 * [epochDay]'s background for "Change every day", from [filter]'s share of all the generated ones.
 * Tries the day's candidates in order; the rarest category (Mono) is about one in eight, so it takes
 * a handful of palettes on most days and never gets near [DAILY_ATTEMPTS].
 */
fun dailyBackground(epochDay: Long, filter: BackgroundFilter): Background {
    if (filter == BackgroundFilter.ALL) return Background.daily(epochDay)
    return (0 until DAILY_ATTEMPTS).asSequence().map { Background.daily(epochDay, it) }
        .firstOrNull { generatedPalette(it.index, dark = true).traits!!.fits(filter) }
        ?: galleryFor(filter).last()
}

private const val DAILY_ATTEMPTS = 300

private fun hsl(h: Float, s: Float, l: Float) = Color.hsl(h.mod(360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))

/**
 * HSL lightness isn't perceived lightness (yellow at 38 % glows, blue at 38 % is deep), so step the
 * lightness until the colour's luma sits under [maxLuma] / over [minLuma].
 */
private fun toned(h: Float, s: Float, l: Float, maxLuma: Float = 1f, minLuma: Float = 0f): Color {
    var light = l
    var c = hsl(h, s, light)
    repeat(20) {
        val y = luma(c)
        light = when {
            y > maxLuma -> light - 0.02f
            y < minLuma -> light + 0.01f
            else -> return c
        }
        c = hsl(h, s, light)
    }
    return c
}

/** Rec. 709 luma of the (gamma-encoded) colour. */
internal fun luma(c: Color) = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

/** Pattern lines: white on dark, a deep tint of the base hue on light. */
private fun lineColor(hue: Float, dark: Boolean) = if (dark) Color.White else hsl(hue, 0.45f, 0.28f)

// --- Drawing -------------------------------------------------------------------------------------

/**
 * Builds everything a [MeshPalette] needs for [size] once (brushes, pattern paths) and returns the
 * draw call. Shared by the on-screen [MeshBackground] and [renderBackground] (the phone wallpaper).
 */
fun meshPainter(palette: MeshPalette, size: Size): DrawScope.() -> Unit {
    val longSide = maxOf(size.width, size.height)
    val brushes = palette.blobs.map { b ->
        Brush.radialGradient(
            colors = listOf(b.color, b.color.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(size.width * b.x, size.height * b.y),
            radius = (longSide * b.r).coerceAtLeast(1f),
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
    val pattern = palette.pattern?.let { patternPainter(it, size) }
    return {
        drawRect(palette.base)
        brushes.forEach { drawRect(it) }
        pattern?.invoke(this)
        drawRect(sheen)
        drawRect(floor)
    }
}

private fun patternPainter(p: Pattern, size: Size): DrawScope.() -> Unit {
    val w = size.width
    val h = size.height
    val longSide = maxOf(w, h)
    val stroke = Stroke(width = maxOf(1f, min(w, h) * 0.0032f))
    val twoPi = 2f * PI.toFloat()
    val steps = 64
    fun wave(y0: Float, amp: Float, phase: Float, closeToBottom: Boolean) = Path().apply {
        for (s in 0..steps) {
            val x = w * s / steps
            val y = y0 + amp * sin(twoPi * p.freq * s / steps + phase)
            if (s == 0) moveTo(x, y) else lineTo(x, y)
        }
        if (closeToBottom) {
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
    }
    return when (p.kind) {
        PatternKind.WAVES -> {
            val gap = longSide * p.scale
            val lines = 9
            val top = h * p.y - gap * lines / 2f
            val paths = (0 until lines).map { i -> wave(top + i * gap, longSide * 0.03f, p.phase + i * 0.32f, false) }
            val colors = (0 until lines).map { i ->
                // Fade towards both ends of the band.
                val edge = 1f - kotlin.math.abs(i - (lines - 1) / 2f) / ((lines + 1) / 2f)
                p.color.copy(alpha = p.alpha * edge)
            }
            val draw: DrawScope.() -> Unit = { paths.forEachIndexed { i, path -> drawPath(path, colors[i], style = stroke) } }
            draw
        }
        PatternKind.RINGS -> {
            val center = Offset(w * p.x, h * p.y)
            val gap = longSide * p.scale
            val count = (longSide * 1.3f / gap).toInt().coerceIn(1, 40)
            val rings = (1..count).map { k -> gap * k to p.color.copy(alpha = p.alpha * (1f - k.toFloat() / (count + 1))) }
            val draw: DrawScope.() -> Unit = { rings.forEach { (r, c) -> drawCircle(c, r, center, style = stroke) } }
            draw
        }
        PatternKind.DUNES -> {
            val paths = p.layers.mapIndexed { i, _ ->
                wave(h * p.y + i * h * 0.12f, longSide * p.scale, p.phase + i * 1.3f, true)
            }
            val fills = p.layers.map { it.copy(alpha = p.alpha) }
            val draw: DrawScope.() -> Unit = { paths.forEachIndexed { i, path -> drawPath(path, fills[i]) } }
            draw
        }
    }
}

/**
 * Draws a mesh background. Brushes and paths are built once per size (drawWithCache) and nothing
 * here reads changing state, so it is drawn once and never recomposes.
 */
@Composable
fun MeshBackground(palette: MeshPalette, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val paint = meshPainter(palette, size)
            onDrawBehind(paint)
        },
    )
}

/** [palette] as a [width]×[height] bitmap (for the phone wallpaper). Call off the main thread. */
fun renderBackground(palette: MeshPalette, width: Int, height: Int): Bitmap {
    val image = ImageBitmap(width, height)
    val size = Size(width.toFloat(), height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size, meshPainter(palette, size))
    return image.asAndroidBitmap()
}

/** Output of [computeCuratedIndices] for the current recipe. Regenerate if `BackgroundTest` says so. */
internal val CURATED_INDICES = listOf(
    0, 1, 3, 5, 6, 7, 8, 9, 10, 11, 14, 17, 21, 23, 25, 30, 33, 37, 44, 48,
    54, 57, 65, 69, 82, 91, 92, 192, 257, 268, 279, 645, 686, 740, 1814, 2056, 3511, 4323, 8707, 13418,
)
