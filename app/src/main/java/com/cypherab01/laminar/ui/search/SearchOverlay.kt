package com.cypherab01.laminar.ui.search

import android.os.Build

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.sp
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.AzRow
import com.cypherab01.laminar.ui.AppIcon
import com.cypherab01.laminar.ui.GlassSearchField
import com.cypherab01.laminar.ui.home.AppDragState
import com.cypherab01.laminar.ui.home.DragItem
import com.cypherab01.laminar.ui.home.DragSource
import com.cypherab01.laminar.ui.home.Drop
import com.cypherab01.laminar.ui.home.dragSource
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.ui.fadingEdges
import com.cypherab01.laminar.ui.scrollIndicator
import com.cypherab01.laminar.ui.searchHits
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Motion
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.TabularStyle
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.util.Format
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cypherab01.laminar.ui.theme.pressable

private const val MAX_RESULTS = 12

/** What the app list says about each app besides its name. [limits] = today's daily open limits. */
@Immutable
data class AppListInfo(
    val packageNames: Boolean,
    val showOpens: Boolean,
    val opens: Map<String, Int>,
    val usageMs: Map<String, Long>,
    val limits: Map<String, Int>,
)

/**
 * Swipe-up search. It stays composed (parked off-screen) while closed, so opening it is just a
 * focus request: the keyboard comes up in the same frame as the overlay, with no first-open
 * composition cost.
 *
 * It follows the finger: [reveal] is pulled up from home, and swiping down on the list (once it's
 * at its top) or anywhere else on search pushes it back down. Past halfway the keyboard comes up;
 * back below it, it goes away again.
 *
 * Empty query → every app A–Z. Typing → best matches right above the field, best one
 * pre-selected so Enter opens it. Long-press any app and drag it onto the home page.
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    reveal: SearchReveal,
    apps: List<AppEntry>,
    azRows: List<AzRow>,
    usageMs: Map<String, Long>,
    /** Likely next apps, shown above the A–Z list. */
    suggested: List<AppEntry>,
    info: AppListInfo,
    drag: AppDragState,
    onLaunch: (AppEntry) -> Unit,
    onDrop: (Drop?) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    var query by remember { mutableStateOf("") }
    val hits = remember(apps, query, usageMs) {
        if (query.isBlank()) emptyList() else searchHits(apps, query, usageMs).take(MAX_RESULTS)
    }
    val results = remember(hits) { hits.map { it.app } }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val resultsState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val distance = with(LocalDensity.current) { RevealDistance.toPx() }
    val progress = reveal.progress

    LaunchedEffect(visible) {
        reveal.animateTo(visible)
        if (!visible) {
            query = ""
            listState.scrollToItem(0)
        }
    }
    // Keyboard. While a finger moves search (and while it springs to rest after), Android 11+
    // moves the keyboard with it, fraction by fraction, like Pixel Launcher. Otherwise (and as a
    // fallback when the system doesn't grant control) it simply shows or hides.
    //
    // Android hands over the keyboard only once it's connected to the focused field: ~90–170 ms
    // into the swipe on a Pixel, longer when the keyboard app was idle. Until then nothing moves;
    // [ImeControl] then eases the keyboard in instead of jumping to the finger, and if control is
    // refused or still pending at release, the keyboard is shown the normal way at once.
    // (Keeping the field focused while closed would remove the wait, but Compose asks for the
    // keyboard whenever the connection restarts, so it popped up over home on every return.)
    val ime = rememberImeControl()
    val moving = reveal.moving
    val wantKeyboard = reveal.keyboardWanted
    val fingerDown = reveal.dragging
    LaunchedEffect(moving, wantKeyboard) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && moving && ime != null) {
            // Focus first (the field doesn't pop the keyboard up on focus), give its input
            // connection a frame to start (asking sooner gets refused more often), then take over.
            runCatching { focusRequester.requestFocus() }
            withFrameNanos {}
            // Refused (keyboard not connected yet): show it the normal way right away.
            ime.onDenied = { if (reveal.keyboardWanted) keyboard?.show() }
            ime.start(progress.value)
            snapshotFlow { progress.value }.collect { ime.setFraction(it) }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && ime != null && ime.active && ime.finish(wantKeyboard)) {
                if (!wantKeyboard) focusManager.clearFocus(force = true)
                return@LaunchedEffect
            }
            if (wantKeyboard) {
                runCatching { focusRequester.requestFocus() }
                keyboard?.show()
            } else {
                keyboard?.hide()
                focusManager.clearFocus(force = true)
            }
        }
    }
    // Finger lifted and control still hasn't arrived a moment later (keyboard app slow to wake):
    // stop waiting and show the keyboard the normal way, so it never lags far behind search.
    LaunchedEffect(fingerDown) {
        if (fingerDown || Build.VERSION.SDK_INT < Build.VERSION_CODES.R || ime == null) return@LaunchedEffect
        delay(KEYBOARD_GRACE_MS)
        if (ime.active && !ime.ready && reveal.keyboardWanted) {
            ime.finish(true)
            keyboard?.show()
        }
    }
    // The list keeps its place by item, so a row that arrives on top would sit above the edge.
    LaunchedEffect(suggested.isEmpty()) { listState.scrollToItem(0) }
    // Best match stays in view right above the field as the query changes.
    LaunchedEffect(query) { if (query.isNotBlank()) resultsState.scrollToItem(0) }
    // While an app is dragged out to the home page, search fades away (but stays alive so the
    // drag gesture keeps running) and the keyboard gets out of the way.
    val dragging = drag.active
    LaunchedEffect(dragging) { if (dragging) keyboard?.hide() }
    val dragFade by animateFloatAsState(if (dragging) 0f else 1f, Motion.smooth, label = "dragFade")

    // Swiping down pushes search away with the finger; back up restores it. Returns what it used.
    fun pullBy(dy: Float): Float {
        val from = reveal.target
        val to = (from - dy / distance).coerceIn(0f, 1f)
        if (to != from) reveal.dragTo(scope, to)
        return (from - to) * distance
    }
    fun release(velocityY: Float) =
        reveal.settle(scope, -velocityY / distance, isOpen = true, open = {}, close = onClose)

    // Lists hand their leftover downward scroll (at the top) to the pull, and take the pull
    // back first when the finger moves up again.
    val pull = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput && available.y < 0 && reveal.target < 1f) {
                    Offset(0f, pullBy(available.y))
                } else Offset.Zero

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput && available.y > 0) Offset(0f, pullBy(available.y))
                else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (reveal.dragging) { release(available.y); available } else Velocity.Zero
        }
    }

    fun submit() {
        results.firstOrNull()?.let(onLaunch)
    }

    Box(
        Modifier
            .fillMaxSize()
            // Parked off-screen while closed: still composed (instant open) but never hit by touches.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    val parked = !visible && progress.value == 0f
                    placeable.place(0, if (parked) constraints.maxHeight * 3 else 0)
                }
            }
            .graphicsLayer {
                alpha = progress.value * dragFade
                translationY = (1f - progress.value) * 96.dp.toPx()
            }
            .background(colors.overlayScrim)
            .nestedScroll(pull)
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            // Drags on anything that doesn't scroll (field, empty space, a short result list).
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragEnd = { release(tracker.calculateVelocity().y) },
                    onDragCancel = { release(0f) },
                    onVerticalDrag = { change, dy ->
                        tracker.addPointerInputChange(change)
                        change.consume()
                        pullBy(dy)
                    },
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            // weight(fill = false): lists take only what's left after the field, never squeezing it.
            if (query.isBlank()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .glass(colors, Radii.card)
                        .scrollIndicator(listState, colors.content)
                        .fadingEdges(listState),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    if (suggested.isNotEmpty()) {
                        item(key = "suggested") { SuggestedRow(suggested, drag, onLaunch, onDrop) }
                    }
                    items(azRows, key = { it.key }, contentType = { it::class }) { row ->
                        when (row) {
                            is AzRow.Header -> Text(
                                row.letter.toString(),
                                color = colors.muted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 2.dp),
                            )
                            is AzRow.App -> AppRow(row.app, selected = false, info, drag, onLaunch, onDrop)
                            AzRow.Divider -> HorizontalDivider(
                                Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                thickness = 0.5.dp,
                                color = colors.faint,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = resultsState,
                    reverseLayout = true,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .glass(colors, Radii.card)
                        .scrollIndicator(resultsState, colors.content, reverse = true)
                        .fadingEdges(resultsState),
                    contentPadding = PaddingValues(6.dp),
                ) {
                    // Bottom-up: best app match right above the field.
                    items(hits, key = { it.app.key.encode() }) { hit ->
                        AppRow(hit.app, selected = hit.app == results.first(), info, drag, onLaunch, onDrop, hit.match.highlight)
                    }
                    if (hits.isEmpty()) {
                        item(key = "none") {
                            Text("No apps found", color = colors.muted, fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search apps",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrectEnabled = false, showKeyboardOnFocus = false),
                keyboardActions = KeyboardActions(onGo = { submit() }, onDone = { submit() }),
                fieldModifier = Modifier.focusRequester(focusRequester),
                trailing = {
                    // Labelled, so it's clear whether it empties the field or closes search.
                    val clear = query.isNotEmpty()
                    Text(
                        if (clear) "Clear" else "Close",
                        color = colors.muted,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .pressable { if (clear) query = "" else onClose() }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    selected: Boolean,
    info: AppListInfo,
    drag: AppDragState,
    onLaunch: (AppEntry) -> Unit,
    onDrop: (Drop?) -> Unit,
    highlight: List<Int> = emptyList(),
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .dragSource(
                DragItem(Slot.App(app.key), app, DragSource.Search), drag,
                onTap = { onLaunch(app) }, onDrop = onDrop,
            )
            .clip(Radii.row)
            .then(if (selected) Modifier.background(colors.content.copy(alpha = 0.14f)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, 36.dp)
        Spacer(Modifier.width(14.dp))
        // Matched letters in bold, so it's clear why an app is listed (especially "fce" → Facebook).
        val label = remember(app.label, highlight) {
            buildAnnotatedString {
                app.label.forEachIndexed { i, c ->
                    if (i in highlight) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(c) } else append(c)
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = colors.content,
                fontSize = 17.sp,
                fontWeight = if (selected && highlight.isEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (info.packageNames && !app.isSettings) {
                Text(app.packageName, color = colors.faint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (info.showOpens && !app.isSettings) OpensToday(app.packageName, info)
        if (selected) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardReturn, "Opens on Enter", tint = colors.muted,
                modifier = Modifier.size(18.dp))
        }
    }
}

/** `12×` over `34m`, or `3 / 10` with a daily limit (red once it's used up). Nothing for an app not opened today. */
@Composable
private fun OpensToday(packageName: String, info: AppListInfo) {
    val colors = LocalLaminarColors.current
    val opens = info.opens[packageName] ?: 0
    val limit = info.limits[packageName]
    if (opens == 0 && limit == null) return
    val minutes = info.usageMs[packageName] ?: 0L
    Column(
        Modifier.padding(start = 10.dp, end = 4.dp).semantics(mergeDescendants = true) {
            contentDescription = "Opened $opens times today" + if (limit != null) ", limit $limit" else ""
        },
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            if (limit != null) "$opens / $limit" else "$opens×",
            color = if (limit != null && opens >= limit) LimitRed else colors.muted,
            fontSize = 14.sp, fontWeight = FontWeight.Medium, style = TabularStyle,
        )
        if (minutes >= 60_000) Text(Format.duration(minutes), color = colors.faint, fontSize = 11.sp, style = TabularStyle)
    }
}

private val LimitRed = Color(0xFFE5484D)

/** The apps most likely wanted now, as icons in one row. */
@Composable
private fun SuggestedRow(apps: List<AppEntry>, drag: AppDragState, onLaunch: (AppEntry) -> Unit, onDrop: (Drop?) -> Unit) {
    val colors = LocalLaminarColors.current
    Column(Modifier.padding(bottom = 4.dp)) {
        Text("Suggested", color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            apps.forEach { app ->
                key(app.key) {
                    Column(
                        Modifier
                            .weight(1f)
                            .dragSource(DragItem(Slot.App(app.key), app, DragSource.Search), drag,
                                onTap = { onLaunch(app) }, onDrop = onDrop)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppIcon(app, 44.dp)
                        Spacer(Modifier.height(5.dp))
                        Text(app.label, color = colors.content, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // Fewer than a full row: keep the icons the same size, from the left.
            repeat(SUGGESTED_SLOTS - apps.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private const val SUGGESTED_SLOTS = 5

/** How long after release to keep waiting for keyboard control before showing it the normal way. */
private const val KEYBOARD_GRACE_MS = 150L
