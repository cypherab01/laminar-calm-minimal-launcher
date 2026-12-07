package com.cypherab01.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.AppKey
import com.cypherab01.launcher.data.QuickAction
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.system.ActionStates
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.glass
import com.cypherab01.launcher.ui.theme.glassInset
import com.cypherab01.launcher.ui.theme.LocalInsideGlass
import androidx.compose.runtime.CompositionLocalProvider

fun QuickAction.icon(active: Boolean): ImageVector = when (this) {
    QuickAction.LOCK -> Icons.Outlined.Lock
    QuickAction.WIFI -> if (active) Icons.Outlined.Wifi else Icons.Outlined.WifiOff
    QuickAction.MOBILE_DATA -> Icons.Outlined.SignalCellularAlt
    QuickAction.AUTO_BRIGHTNESS -> if (active) Icons.Outlined.BrightnessAuto else Icons.Outlined.BrightnessMedium
    QuickAction.FLASHLIGHT -> if (active) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff
}

/** WMO weather code → icon. */
fun weatherIcon(code: Int): ImageVector = when (code) {
    0 -> Icons.Outlined.WbSunny
    1, 2, 3 -> Icons.Outlined.WbCloudy
    in 51..67, in 80..82 -> Icons.Outlined.WaterDrop
    in 71..77, 85, 86 -> Icons.Outlined.AcUnit
    in 95..99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}

@Composable
fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    Image(bitmap = app.icon, contentDescription = app.label, modifier = modifier.size(size))
}

/** Slot size for a row of [count] slots (keeps 6 slots fitting on narrow phones). */
fun slotSize(count: Int): Dp = when {
    count >= 6 -> 46.dp
    count == 5 -> 52.dp
    else -> 56.dp
}

/**
 * One slot of the actions row or dock. Apps render their icon; actions render a glass
 * circle that turns solid when the action is "on" (iOS Control Center style).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SlotView(
    slot: Slot,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalLaminarColors.current
    val base = modifier
        .size(size)
        .clip(CircleShape)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    when (slot) {
        is Slot.App -> {
            val app = appsByKey[slot.key]
            if (app != null) {
                Box(base, contentAlignment = Alignment.Center) { AppIcon(app, size) }
            } else {
                EmptySlot(base)
            }
        }
        is Slot.Action -> {
            val active = states.isActive(slot.action)
            val idle = if (LocalInsideGlass.current) base.glassInset(colors, CircleShape) else base.glass(colors, CircleShape)
            Box(
                if (active) base.background(colors.selected, CircleShape) else idle,
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    slot.action.icon(active),
                    contentDescription = slot.action.label,
                    tint = if (active) colors.onSelected else colors.content,
                    modifier = Modifier.size(size * 0.44f),
                )
            }
        }
        Slot.Empty -> EmptySlot(base)
    }
}

@Composable
private fun EmptySlot(modifier: Modifier) {
    val colors = LocalLaminarColors.current
    Box(modifier.border(1.dp, colors.faint, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Outlined.Add, contentDescription = "Empty slot", tint = colors.faint)
    }
}

/** Glass search field used by the home search and pickers. */
@Composable
fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    fieldModifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = LocalLaminarColors.current
    Row(
        modifier
            .glass(colors, RoundedCornerShape(50))
            .heightIn(min = 52.dp)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = colors.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = colors.faint, fontSize = 17.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.content, fontSize = 17.sp),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = fieldModifier.fillMaxWidth(),
            )
        }
        trailing?.invoke()
    }
}

/** Rounded, clean dialog container used by every Laminar dialog. */
@Composable
fun LaminarDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            CompositionLocalProvider(LocalInsideGlass provides true) {
            Column(Modifier.padding(vertical = 18.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                content()
            }
            }
        }
    }
}

@Composable
fun DialogRow(
    text: String,
    icon: ImageVector? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> { leading(); Spacer(Modifier.width(16.dp)) }
            icon != null -> { Icon(icon, null); Spacer(Modifier.width(16.dp)) }
        }
        Text(
            text,
            fontSize = 16.sp,
            color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/** Searchable list of apps. */
@Composable
fun AppPickerDialog(apps: List<AppEntry>, onPick: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    LaminarDialog("Choose app", onDismiss) {
        PlainSearchField(query, { query = it })
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(searchApps(apps, query), key = { it.key.encode() }) { app ->
                DialogRow(app.label, leading = { AppIcon(app, 32.dp) }, onClick = { onPick(app) })
            }
        }
    }
}

@Composable
private fun PlainSearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Search", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
            BasicTextField(
                value, onValueChange, singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ActionPickerDialog(onPick: (QuickAction) -> Unit, onDismiss: () -> Unit) {
    LaminarDialog("Choose action", onDismiss) {
        QuickAction.entries.forEach { action ->
            DialogRow(action.label, icon = action.icon(true), onClick = { onPick(action) })
        }
    }
}

/** Change what a home slot holds: an app, an action, or nothing. */
@Composable
fun SlotEditDialog(
    title: String,
    apps: List<AppEntry>,
    onSet: (Slot) -> Unit,
    onDismiss: () -> Unit,
) {
    var picking by remember { mutableStateOf<String?>(null) }
    when (picking) {
        "app" -> AppPickerDialog(apps, onPick = { onSet(Slot.App(it.key)) }, onDismiss = onDismiss)
        "action" -> ActionPickerDialog(onPick = { onSet(Slot.Action(it)) }, onDismiss = onDismiss)
        else -> LaminarDialog(title, onDismiss) {
            DialogRow("Choose app…", onClick = { picking = "app" })
            DialogRow("Choose action…", onClick = { picking = "action" })
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            DialogRow("Clear slot", destructive = true, onClick = { onSet(Slot.Empty) })
        }
    }
}

/** Pick which slot of a row an app should go into. */
@Composable
fun SlotIndexPicker(
    title: String,
    slots: List<Slot>,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    LaminarDialog(title, onDismiss) {
        Text(
            "Tap the slot to replace",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            slots.forEachIndexed { i, slot ->
                SlotView(slot, appsByKey, states, 42.dp, onClick = { onPick(i) }, onLongClick = { onPick(i) })
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 12.dp)) {
            Text("Cancel")
        }
    }
}

/** Long-press menu for an app in the list or search results. */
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
        DialogRow("Add to essential apps…", onClick = onPinToDock)
        DialogRow("Add to widget row…", onClick = onPinToActions)
        DialogRow(
            "Require code before opening",
            trailing = { Checkbox(checked = gated, onCheckedChange = onToggleGate) },
            onClick = { onToggleGate(!gated) },
        )
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        DialogRow("App info", onClick = onAppInfo)
        if (!app.isWorkProfile) DialogRow("Uninstall", destructive = true, onClick = onUninstall)
    }
}

/**
 * Pixel-style app search: prefix matches first, then word-prefix matches, then substring
 * matches, then initials ("gm" → "Google Maps"). Ties go to the app used most today, so the
 * app you probably want is first (and auto-selected).
 */
fun searchApps(apps: List<AppEntry>, query: String, usageMs: Map<String, Long> = emptyMap()): List<AppEntry> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return apps
    return apps.mapNotNull { app -> matchRank(app.label, q)?.let { it to app } }
        .sortedWith(compareBy<Pair<Int, AppEntry>> { it.first }.thenByDescending { usageMs[it.second.packageName] ?: 0L })
        .map { it.second }
}

/** 0 = label prefix, 1 = word prefix, 2 = substring, 3 = initials, null = no match. [q] must be lowercase. */
fun matchRank(label: String, q: String): Int? {
    val l = label.lowercase()
    if (l.startsWith(q)) return 0
    val words = l.split(' ', '-', '_', '.', ':').filter { it.isNotEmpty() }
    return when {
        words.any { it.startsWith(q) } -> 1
        l.contains(q) -> 2
        words.joinToString("") { it.take(1) }.startsWith(q) -> 3
        else -> null
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        modifier = modifier,
    )
}
