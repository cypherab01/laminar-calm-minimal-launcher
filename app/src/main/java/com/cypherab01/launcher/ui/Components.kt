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
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.AppKey
import com.cypherab01.launcher.data.QuickAction
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.system.ActionStates
import com.cypherab01.launcher.ui.theme.BorderWidth
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Retro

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

/**
 * One circular slot of the actions row or dock. Apps render their icon; actions render a
 * bordered circle that fills in when the action is "on".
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
) {
    val colors = LocalLaminarColors.current
    val clickMod = Modifier
        .size(size)
        .clip(CircleShape)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    when (slot) {
        is Slot.App -> {
            val app = appsByKey[slot.key]
            if (app != null) {
                Box(clickMod, contentAlignment = Alignment.Center) { AppIcon(app, size) }
            } else {
                EmptySlot(clickMod)
            }
        }
        is Slot.Action -> {
            val active = states.isActive(slot.action)
            Box(
                clickMod
                    .background(if (active) colors.content else Color.Transparent, CircleShape)
                    .border(BorderWidth, colors.line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    slot.action.icon(active),
                    contentDescription = slot.action.label,
                    tint = if (active) colors.sheet.copy(alpha = 1f) else colors.content,
                    modifier = Modifier.size(size * 0.45f),
                )
            }
        }
        Slot.Empty -> EmptySlot(clickMod)
    }
}

@Composable
private fun EmptySlot(modifier: Modifier) {
    val colors = LocalLaminarColors.current
    Box(
        modifier.border(BorderWidth, colors.line.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = "Empty slot", tint = colors.muted)
    }
}

/** Rounded, bordered dialog container used by every Laminar dialog. */
@Composable
fun LaminarDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.border(BorderWidth, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
        ) {
            Column(Modifier.padding(vertical = 16.dp)) {
                Text(
                    title,
                    fontFamily = Retro.Serif,
                    fontSize = 22.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.size(8.dp))
                content()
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
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> { leading(); Spacer(Modifier.width(16.dp)) }
            icon != null -> { Icon(icon, null); Spacer(Modifier.width(16.dp)) }
        }
        Text(text, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}

/** Searchable list of apps. */
@Composable
fun AppPickerDialog(apps: List<AppEntry>, onPick: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    LaminarDialog("Choose app", onDismiss) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Spacer(Modifier.size(8.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(searchApps(apps, query), key = { it.key.encode() }) { app ->
                DialogRow(app.label, leading = { AppIcon(app, 32.dp) }, onClick = { onPick(app) })
            }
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

/** Long-press on a home slot. */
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
            DialogRow("Clear slot", onClick = { onSet(Slot.Empty) })
        }
    }
}

/** Pick which of the 5 slots in a row an app should go into. */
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
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.size(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            slots.forEachIndexed { i, slot ->
                SlotView(slot, appsByKey, states, 48.dp, onClick = { onPick(i) }, onLongClick = { onPick(i) })
            }
        }
        Spacer(Modifier.size(8.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(end = 12.dp)) {
            Text("Cancel")
        }
    }
}

/**
 * Pixel-style app search: prefix matches first, then word-prefix matches,
 * then substring matches, then initials ("gm" → "Google Maps").
 */
fun searchApps(apps: List<AppEntry>, query: String): List<AppEntry> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return apps
    fun rank(app: AppEntry): Int? {
        val label = app.label.lowercase()
        val words = label.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        return when {
            label.startsWith(q) -> 0
            words.any { it.startsWith(q) } -> 1
            label.contains(q) -> 2
            words.joinToString("") { it.take(1) }.startsWith(q) -> 3
            else -> null
        }
    }
    return apps.mapNotNull { app -> rank(app)?.let { it to app } }
        .sortedBy { it.first }
        .map { it.second }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        modifier = modifier,
    )
}
