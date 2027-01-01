package com.cypherab01.laminar.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.AppKey
import com.cypherab01.laminar.data.AppLimit
import com.cypherab01.laminar.data.LauncherSettings
import com.cypherab01.laminar.data.MAX_DOCK
import com.cypherab01.laminar.data.Slot

/**
 * Choose several apps at once (dock, home apps, code screen). Chosen apps are listed first so
 * the current choice is visible at a glance; the rest follow A–Z. With [max], unchosen apps
 * can't be ticked once the limit is reached. [onDone] gets the keys in the order they were
 * chosen (apps already chosen keep their order, new ones go after).
 */
@Composable
fun AppPickerDialog(
    title: String,
    note: String?,
    apps: List<AppEntry>,
    initial: List<AppKey>,
    max: Int?,
    onDone: (List<AppKey>) -> Unit,
    onDismiss: () -> Unit,
) {
    val chosen = remember { mutableStateListOf<AppKey>().apply { addAll(initial.distinct()) } }
    var query by remember { mutableStateOf("") }
    // Order is fixed when the dialog opens, so rows don't jump while ticking.
    val ordered = remember(apps) {
        val first = initial.toSet()
        apps.filter { it.key in first }.sortedBy { initial.indexOf(it.key) } + apps.filter { it.key !in first }
    }
    val shown = remember(ordered, query) { if (query.isBlank()) ordered else searchApps(ordered, query, fuzzy = false) }
    val full = max != null && chosen.size >= max

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(Modifier.padding(vertical = 18.dp)) {
                Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (max != null) "${chosen.size} / $max" else "${chosen.size}",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                    )
                }
                if (note != null) {
                    Text(note, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp,
                        lineHeight = 19.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(1.dp).heightIn(min = 8.dp))
                run {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Spacer(Modifier.width(8.dp))
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                modifier = Modifier.weight(1f),
                                decorationBox = { field ->
                                    if (query.isEmpty()) {
                                        Text("Search apps", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f), fontSize = 16.sp)
                                    }
                                    field()
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(1.dp).heightIn(min = 6.dp))
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(shown, key = { it.key.encode() }) { app ->
                        val isChosen = app.key in chosen
                        val enabled = isChosen || !full
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = enabled) { if (isChosen) chosen -= app.key else chosen += app.key }
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 22.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, 34.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                app.label, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f),
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = isChosen,
                                enabled = enabled,
                                onCheckedChange = { if (it) chosen += app.key else chosen -= app.key },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(1.dp).heightIn(min = 8.dp))
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onDone(chosen.toList()) }) { Text("Done") }
                }
            }
        }
    }
}

/** Home apps in fill order (bottom row first, left to right), as the picker lists them. */
fun homeAppsInOrder(cells: Map<Int, Slot>): List<AppKey> =
    cells.entries.sortedBy { it.key }.mapNotNull { (it.value as? Slot.App)?.key }

/** How many apps home can take: the visible cells minus widget buttons, never fewer than are placed now. */
fun homeAppCapacity(cells: Map<Int, Slot>, cellCount: Int): Int {
    val buttons = cells.count { (cell, slot) -> slot is Slot.Action && cell < cellCount }
    return maxOf(cellCount - buttons, cells.values.count { it is Slot.App })
}

@Composable
fun HomeAppsPicker(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    cellCount: Int,
    onDone: (List<Slot.App>) -> Unit,
    onDismiss: () -> Unit,
) {
    val cells = if (cellCount > 0) cellCount else settings.homeColumns * 3
    AppPickerDialog(
        title = "Home apps",
        note = "Apps already on home stay where they are; new ones fill empty spots from the bottom.",
        apps = apps,
        initial = homeAppsInOrder(settings.homeCells),
        max = homeAppCapacity(settings.homeCells, cells),
        onDone = { keys -> onDone(keys.map(Slot::App)) },
        onDismiss = onDismiss,
    )
}

@Composable
fun DockAppsPicker(settings: LauncherSettings, apps: List<AppEntry>, onDone: (List<Slot.App>) -> Unit, onDismiss: () -> Unit) {
    AppPickerDialog(
        title = "Dock apps",
        note = "Up to $MAX_DOCK, in the order you tick them. Drag them in the dock to reorder.",
        apps = apps,
        initial = settings.dock.mapNotNull { (it as? Slot.App)?.key },
        max = MAX_DOCK - settings.dock.count { it is Slot.Action },
        onDone = { keys -> onDone(keys.map(Slot::App)) },
        onDismiss = onDismiss,
    )
}

@Composable
fun CodeGatePicker(settings: LauncherSettings, apps: List<AppEntry>, onDone: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val choices = apps.filter { !it.isSettings }.distinctBy { it.packageName }
    AppPickerDialog(
        title = "Code screen",
        note = "These apps show a short pause with a code before they open from Laminar.",
        apps = choices,
        initial = choices.filter { it.packageName in settings.gatedPackages }.map { it.key },
        max = null,
        onDone = { keys -> onDone(keys.mapNotNull { k -> choices.firstOrNull { it.key == k }?.packageName }.toSet()) },
        onDismiss = onDismiss,
    )
}

@Composable
fun HiddenAppsPicker(settings: LauncherSettings, apps: List<AppEntry>, onDone: (Set<AppKey>) -> Unit, onDismiss: () -> Unit) {
    val choices = apps.filter { !it.isSettings }
    val installed = choices.filter { it.key in settings.hiddenApps }.map { it.key }
    AppPickerDialog(
        title = "Hidden apps",
        note = "Ticked apps leave home, the dock, the app list and search.",
        apps = choices,
        initial = installed,
        max = null,
        // Hidden apps that aren't available right now (work profile off, uninstalled) stay hidden.
        onDone = { keys -> onDone(settings.hiddenApps - installed.toSet() + keys) },
        onDismiss = onDismiss,
    )
}

@Composable
fun LimitedAppsPicker(
    limited: Set<String>,
    apps: List<AppEntry>,
    onDone: (selected: Set<String>, offered: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val choices = apps.filter { !it.isSettings }.distinctBy { it.packageName }
    AppPickerDialog(
        title = "Daily open limits",
        note = "New ones start at ${AppLimit.DEFAULT} opens a day. Unticking an app counts from tomorrow.",
        apps = choices,
        initial = choices.filter { it.packageName in limited }.map { it.key },
        max = null,
        onDone = { keys ->
            onDone(keys.map { it.component.packageName }.toSet(), choices.map { it.packageName }.toSet())
        },
        onDismiss = onDismiss,
    )
}
