package com.cypherab01.launcher.ui.apps

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass
import kotlin.math.exp
import kotlin.math.roundToInt

/** Flat A–Z list (letter headers + apps) plus where each letter starts. Built once per app-list change. */
@Immutable
class AppIndex(val rows: List<Row>, val letters: List<Char>, val letterStart: IntArray) {
    sealed interface Row {
        data class Header(val letter: Char) : Row
        data class App(val app: AppEntry) : Row
    }

    companion object {
        fun letterOf(label: String): Char {
            val c = label.firstOrNull { !it.isWhitespace() }?.uppercaseChar() ?: return '#'
            return if (c in 'A'..'Z') c else '#'
        }

        fun build(apps: List<AppEntry>): AppIndex {
            // '#' (digits/symbols/non-Latin) first, then A–Z, apps keep their collated order inside.
            val grouped = apps.groupBy { letterOf(it.label) }.toSortedMap(compareBy { if (it == '#') ' ' else it })
            val rows = ArrayList<Row>(apps.size + grouped.size)
            val letters = ArrayList<Char>(grouped.size)
            val starts = IntArray(grouped.size)
            grouped.entries.forEachIndexed { i, (letter, group) ->
                letters += letter
                starts[i] = rows.size
                rows += Row.Header(letter)
                group.mapTo(rows) { Row.App(it) }
            }
            return AppIndex(rows, letters, starts)
        }
    }
}

/**
 * Niagara-style letter rail. Letters near the finger bulge out to the left in a wave; the
 * wave is driven from graphicsLayer (draw phase only), so dragging doesn't recompose letters.
 */
@Composable
fun AlphabetRail(
    letters: List<Char>,
    onTouch: () -> Unit,
    onLetter: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLaminarColors.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val radius = with(density) { 44.dp.toPx() }
    val shift = with(density) { 34.dp.toPx() }
    val bubble = with(density) { 56.dp.toPx() }

    var height by remember { mutableIntStateOf(0) }
    var touchY by remember { mutableFloatStateOf(-1f) }
    val current by remember(letters) {
        derivedStateOf {
            if (touchY < 0f || height == 0 || letters.isEmpty()) -1
            else ((touchY / height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        }
    }

    Box(modifier.width(28.dp)) {
        Column(
            Modifier
                .fillMaxSize()
                .onSizeChanged { height = it.height }
                .pointerInput(letters) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        onTouch()
                        var last = -1
                        fun update(y: Float) {
                            touchY = y.coerceIn(0f, height.toFloat())
                            val idx = current
                            if (idx != last && idx >= 0) {
                                last = idx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLetter(idx)
                            }
                        }
                        update(down.position.y)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            update(change.position.y)
                            change.consume()
                        }
                        touchY = -1f
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEachIndexed { i, letter ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val y = touchY
                            val influence = if (y < 0f || height == 0) 0f else {
                                val center = (i + 0.5f) * height / letters.size
                                val d = (center - y) / radius
                                exp(-d * d)
                            }
                            translationX = -shift * influence
                            scaleX = 1f + 0.9f * influence
                            scaleY = scaleX
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        letter.toString(),
                        fontSize = 11.sp,
                        fontWeight = if (i == current) FontWeight.Bold else FontWeight.Medium,
                        color = if (i == current) colors.content else colors.muted,
                        maxLines = 1,
                    )
                }
            }
        }

        // Glass bubble showing the current letter, following the finger.
        if (current >= 0) {
            Box(
                Modifier
                    .offset { IntOffset((-bubble * 1.6f).roundToInt(), (touchY - bubble / 2).roundToInt()) }
                    .size(56.dp)
                    .glass(colors, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(letters[current].toString(), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
            }
        }
    }
}

/** Full A–Z app list shown on the home page while browsing with the rail. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppList(
    index: AppIndex,
    state: LazyListState,
    contentPadding: PaddingValues,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    val closeDistance = with(LocalDensity.current) { 110.dp.toPx() }
    // Pull down past the top of the list to close it.
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pulled += available.y
                    if (pulled > closeDistance) {
                        pulled = 0f
                        onDismiss()
                    }
                } else if (available.y < 0f) {
                    pulled = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pulled = 0f
                return Velocity.Zero
            }
        }
    }

    LazyColumn(
        state = state,
        contentPadding = contentPadding,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullToClose)
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
    ) {
        items(
            index.rows,
            key = { row ->
                when (row) {
                    is AppIndex.Row.Header -> "h:${row.letter}"
                    is AppIndex.Row.App -> row.app.key.encode()
                }
            },
            contentType = { it::class },
        ) { row ->
            when (row) {
                is AppIndex.Row.Header -> Text(
                    row.letter.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.faint,
                    modifier = Modifier.padding(start = 26.dp, top = 14.dp, bottom = 2.dp),
                )
                is AppIndex.Row.App -> Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(Radii.row)
                        .combinedClickable(onClick = { onLaunch(row.app) }, onLongClick = { onLongPress(row.app) })
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(row.app, 40.dp)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        row.app.label,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
