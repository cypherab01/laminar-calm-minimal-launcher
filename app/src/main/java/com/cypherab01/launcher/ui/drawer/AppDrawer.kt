package com.cypherab01.launcher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.DialogRow
import com.cypherab01.launcher.ui.LaminarDialog
import com.cypherab01.launcher.ui.searchApps
import com.cypherab01.launcher.ui.theme.BorderWidth
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider

/** Swipe-up app drawer: search field + alphabetical grid, Pixel-launcher style. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawer(
    apps: List<AppEntry>,
    autoKeyboard: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(apps, query) { searchApps(apps, query) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    val closeDistance = with(LocalDensity.current) { 120.dp.toPx() }

    LaunchedEffect(Unit) {
        if (autoKeyboard) focusRequester.requestFocus()
    }
    DisposableEffect(Unit) {
        onDispose { keyboard?.hide() }
    }

    // Pull down while the grid is already at the top → close the drawer.
    // Any scroll also dismisses the keyboard so more apps are visible.
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y != 0f) {
                    keyboard?.hide()
                    focusManager.clearFocus()
                }
                if (available.y < 0f) pulled = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pulled += available.y
                    if (pulled > closeDistance) {
                        pulled = 0f
                        onClose()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pulled = 0f
                return Velocity.Zero
            }
        }
    }

    fun launchTopHit() {
        results.firstOrNull()?.let(onLaunch)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.sheet)
            .statusBarsPadding()
            .imePadding(),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search apps", fontSize = 17.sp) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Clear") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { launchTopHit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.content,
                unfocusedBorderColor = colors.line,
                focusedTextColor = colors.content,
                unfocusedTextColor = colors.content,
                cursorColor = colors.accent,
                focusedLeadingIconColor = colors.content,
                unfocusedLeadingIconColor = colors.muted,
                focusedPlaceholderColor = colors.muted,
                unfocusedPlaceholderColor = colors.muted,
                focusedTrailingIconColor = colors.content,
                unfocusedTrailingIconColor = colors.content,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .focusRequester(focusRequester),
        )

        if (results.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No apps match “$query”", color = colors.muted)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 80.dp),
            state = gridState,
            contentPadding = PaddingValues(
                start = 8.dp, end = 8.dp, top = 4.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize().nestedScroll(pullToClose),
        ) {
            items(results, key = { it.key.encode() }) { app ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(onClick = { onLaunch(app) }, onLongClick = { onLongPress(app) })
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(app, 52.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        app.label,
                        color = colors.content,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Long-press menu for an app in the drawer. */
@Composable
fun AppOptionsDialog(
    app: AppEntry,
    gated: Boolean,
    onPinToDock: () -> Unit,
    onPinToActions: () -> Unit,
    onToggleGate: (Boolean) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    LaminarDialog(app.label, onDismiss) {
        DialogRow("Put in dock…", onClick = onPinToDock)
        DialogRow("Put in actions row…", onClick = onPinToActions)
        DialogRow(
            "Require code before opening",
            trailing = { Checkbox(checked = gated, onCheckedChange = onToggleGate) },
            onClick = { onToggleGate(!gated) },
        )
        HorizontalDivider(Modifier.padding(vertical = 4.dp), thickness = BorderWidth / 2)
        DialogRow("App info", onClick = onAppInfo)
        if (!app.isWorkProfile) DialogRow("Uninstall", onClick = onUninstall)
    }
}
