package com.cypherab01.launcher.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.GlassSearchField
import com.cypherab01.launcher.ui.searchApps
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass

private const val MAX_RESULTS = 7

/**
 * Swipe-up search on the home page. The keyboard opens immediately, the best match is
 * pre-selected, and Enter opens it — no need to tap the icon (Pixel launcher behaviour).
 * Results sit just above the field, best match closest to the thumb.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchOverlay(
    apps: List<AppEntry>,
    usageMs: Map<String, Long>,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onWebSearch: (String) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(apps, query, usageMs) {
        if (query.isBlank()) emptyList() else searchApps(apps, query, usageMs).take(MAX_RESULTS)
    }
    // Most used today, as zero-typing suggestions.
    val suggestions = remember(apps, usageMs) {
        apps.filter { (usageMs[it.packageName] ?: 0L) > 0L }
            .sortedByDescending { usageMs[it.packageName] }
            .distinctBy { it.packageName }
            .take(5)
    }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }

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
            .background(colors.overlayScrim)
            .pointerInput(Unit) { detectTapGestures { onClose() } },
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            when {
                query.isBlank() && suggestions.isNotEmpty() -> Suggestions(suggestions, onLaunch, onLongPress)
                query.isNotBlank() -> Column(Modifier.fillMaxWidth().glass(colors, Radii.card).padding(6.dp)) {
                    // Reverse so the best match sits right above the search field.
                    results.asReversed().forEach { app ->
                        ResultRow(app, selected = app == results.first(), onLaunch, onLongPress)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResultRow(app: AppEntry, selected: Boolean, onLaunch: (AppEntry) -> Unit, onLongPress: (AppEntry) -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(Radii.row)
            .then(if (selected) Modifier.background(colors.content.copy(alpha = 0.14f)) else Modifier)
            .combinedClickable(onClick = { onLaunch(app) }, onLongClick = { onLongPress(app) })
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Suggestions(apps: List<AppEntry>, onLaunch: (AppEntry) -> Unit, onLongPress: (AppEntry) -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier.fillMaxWidth().glass(colors, Radii.card).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        apps.forEach { app ->
            Column(
                Modifier
                    .width(64.dp)
                    .clip(Radii.row)
                    .combinedClickable(onClick = { onLaunch(app) }, onLongClick = { onLongPress(app) })
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(app, 46.dp)
                Spacer(Modifier.height(6.dp))
                Text(app.label, color = colors.content, fontSize = 11.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
    }
}
