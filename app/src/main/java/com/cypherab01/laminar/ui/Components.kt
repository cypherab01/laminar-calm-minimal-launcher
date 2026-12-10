package com.cypherab01.laminar.ui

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
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.material3.Button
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
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.AppKey
import com.cypherab01.laminar.data.GlanceCard
import com.cypherab01.laminar.data.QuickAction
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.system.ActionStates
import com.cypherab01.laminar.ui.theme.Inter
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.ui.theme.glassInset
import androidx.compose.ui.graphics.graphicsLayer
import com.cypherab01.laminar.ui.theme.LocalInsideGlass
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

/** WMO weather code → short condition name. */
fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mostly clear"
    2 -> "Partly cloudy"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67, in 80..82 -> "Rain"
    in 71..77, 85, 86 -> "Snow"
    in 95..99 -> "Storm"
    else -> "Weather"
}

@Composable
fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    Image(bitmap = app.icon, contentDescription = app.label, modifier = modifier.size(size))
}

/** Icon size in the dock for [count] items (6 still fit on narrow phones). */
fun dockIconSize(count: Int): Dp = when {
    count >= 6 -> 48.dp
    count == 5 -> 52.dp
    else -> 56.dp
}

/**
 * One placed item (home grid or dock). Apps render their icon; widget buttons render a glass
 * circle that turns solid when "on" (iOS Control Center style).
 *
 * [ghost] draws the Pixel-style drop preview: a soft outline with a faint copy of the icon,
 * showing where the dragged item will land.
 */
@Composable
fun ItemIcon(
    slot: Slot,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    size: Dp,
    modifier: Modifier = Modifier,
    ghost: Boolean = false,
) {
    val colors = LocalLaminarColors.current
    if (ghost) {
        val shape = RoundedCornerShape(size * 0.3f)
        Box(
            modifier
                .size(size)
                .background(colors.content.copy(alpha = 0.10f), shape)
                .border(1.5.dp, colors.content.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.graphicsLayer { alpha = 0.35f }) {
                ItemIcon(slot, appsByKey, states, size * 0.78f)
            }
        }
        return
    }
    when (slot) {
        is Slot.App -> appsByKey[slot.key]?.let { AppIcon(it, size, modifier) } ?: Spacer(modifier.size(size))
        is Slot.Action -> {
            val active = states.isActive(slot.action)
            val base = modifier.size(size).clip(CircleShape)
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
        Slot.Empty -> Spacer(modifier.size(size))
    }
}

/** Label under a home-grid item. */
fun Slot.label(appsByKey: Map<AppKey, AppEntry>): String = when (this) {
    is Slot.App -> appsByKey[key]?.label.orEmpty()
    is Slot.Action -> action.short
    Slot.Empty -> ""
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
                textStyle = TextStyle(color = colors.content, fontSize = 17.sp, fontFamily = Inter),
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

/** Choose what glance card [index] (0–2) shows. */
@Composable
fun GlanceCardDialog(index: Int, current: GlanceCard, onPick: (GlanceCard) -> Unit, onDismiss: () -> Unit) {
    LaminarDialog("Card ${index + 1}", onDismiss) {
        GlanceCard.entries.forEach { card ->
            DialogRow(
                card.label,
                trailing = if (card == current) {
                    { Icon(Icons.Outlined.Check, "Selected", tint = MaterialTheme.colorScheme.primary) }
                } else null,
                onClick = { onPick(card) },
            )
        }
    }
}

/** Long-press-and-release menu for an app (home, dock or search). Placing is done by dragging; these are shortcuts. */
@Composable
fun AppOptionsDialog(
    app: AppEntry,
    onHome: Boolean,
    inDock: Boolean,
    dockFull: Boolean,
    onToggleHome: () -> Unit,
    onToggleDock: () -> Unit,
    gated: Boolean,
    onToggleGate: (Boolean) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    LaminarDialog(app.label, onDismiss) {
        DialogRow(if (onHome) "Remove from home" else "Add to home", onClick = onToggleHome)
        when {
            inDock -> DialogRow("Remove from dock", onClick = onToggleDock)
            dockFull -> DialogRow("Dock is full (6)", onClick = {})
            else -> DialogRow("Add to dock", onClick = onToggleDock)
        }
        // Laminar Settings is part of the launcher: no code gate, info or uninstall for it.
        if (app.isSettings) return@LaminarDialog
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

/** Long-press-and-release menu for a widget button. */
@Composable
fun ActionOptionsDialog(action: QuickAction, onRemove: () -> Unit, onDismiss: () -> Unit) {
    LaminarDialog(action.label, onDismiss) {
        Text(
            "Drag it to move it. More widgets are coming to the home screen.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
        )
        DialogRow("Remove", destructive = true, onClick = onRemove)
    }
}

/**
 * Google Play prominent disclosure for the accessibility service, shown before Laminar opens
 * Accessibility settings from Settings or from double-tap / Lock. [onAgree] opens the settings page;
 * "Not now", Back or tapping outside opens nothing.
 */
@Composable
fun AccessibilityDisclosureDialog(onAgree: () -> Unit, onDismiss: () -> Unit) {
    LaminarDialog("Accessibility permission", onDismiss) {
        Text(
            com.cypherab01.laminar.ui.setup.ACCESSIBILITY_DISCLOSURE,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) { Text("Not now") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onAgree) { Text("Agree") }
        }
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
