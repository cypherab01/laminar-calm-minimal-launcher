package com.cypherab01.launcher.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.AzRow
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.GlassSearchField
import com.cypherab01.launcher.ui.home.AppDragState
import com.cypherab01.launcher.ui.home.DragItem
import com.cypherab01.launcher.ui.home.DragSource
import com.cypherab01.launcher.ui.home.Drop
import com.cypherab01.launcher.ui.home.dragSource
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.ui.searchApps
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Motion
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass

private const val MAX_RESULTS = 7

/**
 * Swipe-up search. It stays composed (parked off-screen) while closed, so opening it is just a
 * focus request: the keyboard comes up in the same frame as the overlay, with no first-open
 * composition cost.
 *
 * Empty query → every app A–Z. Typing → best matches right above the field, best one
 * pre-selected so Enter opens it. Long-press any app and drag it onto the home page.
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    apps: List<AppEntry>,
    azRows: List<AzRow>,
    usageMs: Map<String, Long>,
    drag: AppDragState,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onDrop: (Drop?) -> Unit,
    onWebSearch: (String) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(apps, query, usageMs) {
        if (query.isBlank()) emptyList() else searchApps(apps, query, usageMs).take(MAX_RESULTS)
    }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            // Focus + keyboard first, then animate: the keyboard doesn't wait for the animation.
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
            listState.scrollToItem(0)
            progress.animateTo(1f, Motion.smooth)
        } else {
            keyboard?.hide()
            focusManager.clearFocus(force = true)
            progress.animateTo(0f, Motion.smooth)
            query = ""
        }
    }
    // While an app is dragged out to the home page, search fades away (but stays alive so the
    // drag gesture keeps running) and the keyboard gets out of the way.
    val dragging = drag.active
    LaunchedEffect(dragging) { if (dragging) keyboard?.hide() }
    val dragFade by animateFloatAsState(if (dragging) 0f else 1f, Motion.smooth, label = "dragFade")

    fun submit() {
        val top = results.firstOrNull()
        when {
            top != null -> onLaunch(top)
            query.isNotBlank() -> onWebSearch(query.trim())
        }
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
                translationY = (1f - progress.value) * 48.dp.toPx()
            }
            .background(colors.overlayScrim)
            .pointerInput(Unit) { detectTapGestures { onClose() } },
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
            if (query.isBlank()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().glass(colors, Radii.card),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp),
                ) {
                    items(azRows, key = { it.key }, contentType = { it is AzRow.Header }) { row ->
                        when (row) {
                            is AzRow.Header -> Text(
                                row.letter.toString(),
                                color = colors.muted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 2.dp),
                            )
                            is AzRow.App -> AppRow(row.app, selected = false, drag, onLaunch, onMenu, onDrop)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().glass(colors, Radii.card).padding(6.dp)) {
                    // Reverse so the best match sits right above the search field.
                    results.asReversed().forEach { app ->
                        AppRow(app, selected = app == results.first(), drag, onLaunch, onMenu, onDrop)
                    }
                    WebRow(query, selected = results.isEmpty(), onClick = { onWebSearch(query.trim()) })
                }
            }
            Spacer(Modifier.height(10.dp))
            GlassSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search apps",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onGo = { submit() }, onDone = { submit() }),
                fieldModifier = Modifier.focusRequester(focusRequester),
                trailing = {
                    IconButton(onClick = { if (query.isEmpty()) onClose() else query = "" }) {
                        Icon(Icons.Outlined.Close, if (query.isEmpty()) "Close search" else "Clear", tint = colors.muted)
                    }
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
    drag: AppDragState,
    onLaunch: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onDrop: (Drop?) -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .dragSource(
                DragItem(Slot.App(app.key), app, DragSource.Search), drag,
                onTap = { onLaunch(app) }, onMenu = { onMenu(app) }, onDrop = onDrop,
            )
            .clip(Radii.row)
            .then(if (selected) Modifier.background(colors.content.copy(alpha = 0.14f)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, 36.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            app.label,
            color = colors.content,
            fontSize = 17.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardReturn, "Opens on Enter", tint = colors.muted,
                modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun WebRow(query: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(Radii.row)
            .then(if (selected) Modifier.background(colors.content.copy(alpha = 0.14f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Language, null, tint = colors.muted)
        }
        Spacer(Modifier.width(14.dp))
        Text("Search the web for “$query”", color = colors.muted, fontSize = 15.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}
