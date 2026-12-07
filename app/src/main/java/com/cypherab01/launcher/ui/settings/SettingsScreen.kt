package com.cypherab01.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.BuildConfig
import com.cypherab01.launcher.PermissionStatus
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.BackgroundStyle
import com.cypherab01.launcher.data.AppKey
import com.cypherab01.launcher.data.HomeWidget
import com.cypherab01.launcher.data.LauncherSettings
import com.cypherab01.launcher.data.SLOT_COUNTS
import com.cypherab01.launcher.data.Slot
import com.cypherab01.launcher.data.SlotRow
import com.cypherab01.launcher.system.ActionStates
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.DialogRow
import com.cypherab01.launcher.ui.LaminarDialog
import com.cypherab01.launcher.ui.SlotView
import com.cypherab01.launcher.ui.setup.PERMISSION_STEPS
import com.cypherab01.launcher.ui.setup.PermissionActions
import com.cypherab01.launcher.ui.theme.LaminarColors
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass
import com.cypherab01.launcher.ui.theme.glassInset
import com.cypherab01.launcher.ui.theme.LocalInsideGlass
import androidx.compose.runtime.CompositionLocalProvider
import com.cypherab01.launcher.ui.theme.MeshBackground
import com.cypherab01.launcher.ui.theme.palette

/** Time zones offered for the home-screen world clock. */
val WORLD_CLOCKS = listOf(
    "Kathmandu" to "Asia/Kathmandu",
    "New Delhi" to "Asia/Kolkata",
    "Dubai" to "Asia/Dubai",
    "Doha" to "Asia/Qatar",
    "Singapore" to "Asia/Singapore",
    "Tokyo" to "Asia/Tokyo",
    "Sydney" to "Australia/Sydney",
    "London" to "Europe/London",
    "Berlin" to "Europe/Berlin",
    "New York" to "America/New_York",
    "Toronto" to "America/Toronto",
    "San Francisco" to "America/Los_Angeles",
)

/** Everything Settings can change, so the screen stays a pure function of state. */
class SettingsCallbacks(
    val onSetClock: (zoneId: String, label: String) -> Unit,
    val onSetCount: (SlotRow, Int) -> Unit,
    val onSwap: (SlotRow, Int, Int) -> Unit,
    val onEditSlot: (SlotRow, Int) -> Unit,
    val onSetWidget: (HomeWidget, Boolean) -> Unit,
    val onSetBackground: (BackgroundStyle) -> Unit,
    val onUngate: (String) -> Unit,
    val onRunSetup: () -> Unit,
    val onClose: () -> Unit,
)

/** iOS-style grouped settings on glass, over the blurred wallpaper. */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    permissions: PermissionStatus,
    apps: List<AppEntry>,
    appsByKey: Map<AppKey, AppEntry>,
    actionStates: ActionStates,
    actions: PermissionActions,
    callbacks: SettingsCallbacks,
) {
    val colors = LocalLaminarColors.current
    var pickingClock by remember { mutableStateOf(false) }
    val gatedApps = remember(settings.gatedPackages, apps) {
        settings.gatedPackages.map { pkg -> pkg to apps.firstOrNull { it.packageName == pkg } }
    }
    val missing = PERMISSION_STEPS.count { !it.granted(permissions) }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(colors.overlayScrim)
            .statusBarsPadding(),
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Settings", color = colors.content, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = callbacks.onClose, modifier = Modifier.glass(colors, CircleShape)) {
                    Icon(Icons.Outlined.Close, "Close", tint = colors.content)
                }
            }
        }

        item {
            Group("Background", if (settings.background == BackgroundStyle.SYSTEM) {
                "Using your phone's wallpaper. Built-in backgrounds keep the glass look consistent."
            } else {
                "Built-in backgrounds are tuned for the glass look and adapt to light and dark mode."
            }) {
                BackgroundPicker(settings.background, callbacks.onSetBackground)
            }
        }

        item {
            Group("Essential apps", "The bottom row. Hold any slot on the home screen to change it.") {
                CountRow(settings.dockCount) { callbacks.onSetCount(SlotRow.DOCK, it) }
                Divider(colors)
                RowEditor(SlotRow.DOCK, settings.row(SlotRow.DOCK), appsByKey, actionStates, callbacks)
            }
        }
        item {
            Group("Widget buttons", "Quick actions like lock, Wi-Fi and brightness. Apps can go here too.") {
                CountRow(settings.actionsCount) { callbacks.onSetCount(SlotRow.ACTIONS, it) }
                Divider(colors)
                RowEditor(SlotRow.ACTIONS, settings.row(SlotRow.ACTIONS), appsByKey, actionStates, callbacks)
            }
        }

        item {
            Group("Widgets", null) {
                HomeWidget.entries.forEachIndexed { i, widget ->
                    if (i > 0) Divider(colors)
                    SettingRow(widget.label, widget.description, onClick = {
                        callbacks.onSetWidget(widget, !settings.shows(widget))
                    }) {
                        GlassSwitch(settings.shows(widget)) { callbacks.onSetWidget(widget, it) }
                    }
                }
                Divider(colors)
                SettingRow("World clock", settings.clockLabel, onClick = { pickingClock = true }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
            }
        }

        item {
            Group("Permissions", if (missing == 0) "Everything is enabled." else "$missing not enabled yet.") {
                SettingRow("Run setup guide", "Walk through each permission again", onClick = callbacks.onRunSetup) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                PERMISSION_STEPS.forEach { step ->
                    Divider(colors)
                    val granted = step.granted(permissions)
                    SettingRow(step.short, null, icon = step.icon, onClick = step.request(actions)) {
                        if (granted) {
                            Icon(Icons.Outlined.CheckCircle, "Enabled", tint = colors.accent)
                        } else {
                            Text("Allow", color = colors.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Group("Code screen", "Apps that ask for a code before opening. Hold an app in the list to add one.") {
                if (gatedApps.isEmpty()) {
                    Text("No apps yet", color = colors.muted, fontSize = 15.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                }
                gatedApps.forEachIndexed { i, (pkg, app) ->
                    if (i > 0) Divider(colors)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (app != null) AppIcon(app, 30.dp) else Spacer(Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(app?.label ?: pkg, color = colors.content, fontSize = 16.sp, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Remove", color = colors.accent, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(Radii.pill).clickable { callbacks.onUngate(pkg) }.padding(8.dp))
                    }
                }
            }
        }

        item {
            Text(
                "Laminar ${BuildConfig.VERSION_NAME}\nSwipe up to search · drag the letters to browse · double-tap to lock · swipe down for notifications",
                color = colors.faint,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            )
        }
    }

    if (pickingClock) {
        LaminarDialog("World clock", onDismiss = { pickingClock = false }) {
            WORLD_CLOCKS.forEach { (label, zone) ->
                DialogRow(label, onClick = {
                    callbacks.onSetClock(zone, label)
                    pickingClock = false
                })
            }
        }
    }
}

@Composable
private fun Group(title: String, footer: String?, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalLaminarColors.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title.uppercase(), color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
        CompositionLocalProvider(LocalInsideGlass provides true) {
            Column(Modifier.fillMaxWidth().glass(colors, Radii.card), content = content)
        }
        if (footer != null) {
            Text(footer, color = colors.faint, fontSize = 12.sp, lineHeight = 16.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp))
        }
    }
}

@Composable
private fun Divider(colors: LaminarColors) {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(colors.faint))
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = colors.content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.content, fontSize = 16.sp)
            subtitle?.let { Text(it, color = colors.muted, fontSize = 13.sp) }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalLaminarColors.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.accent,
            checkedThumbColor = androidx.compose.ui.graphics.Color.White,
            checkedBorderColor = colors.accent,
            uncheckedTrackColor = colors.glassTop,
            uncheckedThumbColor = androidx.compose.ui.graphics.Color.White,
            uncheckedBorderColor = colors.faint,
        ),
    )
}

@Composable
private fun BackgroundPicker(current: BackgroundStyle, onPick: (BackgroundStyle) -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BackgroundStyle.entries.forEach { style ->
            val selected = style == current
            Column(
                Modifier.clip(Radii.row).clickable { onPick(style) }.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .then(if (selected) Modifier.border(2.dp, colors.accent, CircleShape).padding(4.dp) else Modifier.padding(4.dp))
                        .clip(CircleShape)
                        .border(0.75.dp, colors.faint, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val palette = style.palette(colors.isDark)
                    if (palette != null) {
                        MeshBackground(palette, Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Outlined.Wallpaper, null, tint = colors.content, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(style.label, color = if (selected) colors.content else colors.muted, fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

/** iOS-style segmented control for 4 / 5 / 6 slots. */
@Composable
private fun CountRow(current: Int, onSet: (Int) -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Slots", color = colors.content, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Row(
            Modifier.glassInset(colors, Radii.pill).padding(3.dp),
        ) {
            SLOT_COUNTS.forEach { n ->
                val selected = n == current
                Box(
                    Modifier
                        .clip(Radii.pill)
                        .then(if (selected) Modifier.background(colors.selected) else Modifier)
                        .clickable { onSet(n) }
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text("$n", color = if (selected) colors.onSelected else colors.content,
                        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

/**
 * Shows a row's slots; tap one to select it, then move it left/right or change it.
 * Moving swaps with the neighbour, so the user can relocate anything anywhere.
 */
@Composable
private fun RowEditor(
    row: SlotRow,
    slots: List<Slot>,
    appsByKey: Map<AppKey, AppEntry>,
    states: ActionStates,
    callbacks: SettingsCallbacks,
) {
    val colors = LocalLaminarColors.current
    var selected by remember(row) { mutableIntStateOf(-1) }
    if (selected > slots.lastIndex) selected = -1

    Column(Modifier.padding(vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            slots.forEachIndexed { i, slot ->
                val ring = if (i == selected) Modifier.border(2.dp, colors.accent, CircleShape).padding(4.dp) else Modifier.padding(4.dp)
                Box(ring) {
                    SlotView(slot, appsByKey, states, 42.dp,
                        onClick = { selected = if (selected == i) -1 else i },
                        onLongClick = { callbacks.onEditSlot(row, i) })
                }
            }
        }
        if (selected >= 0) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EditorButton(icon = Icons.AutoMirrored.Outlined.ArrowBack, label = null, enabled = selected > 0) {
                    callbacks.onSwap(row, selected, selected - 1)
                    selected -= 1
                }
                EditorButton(icon = null, label = "Change", enabled = true, modifier = Modifier.weight(1f)) {
                    callbacks.onEditSlot(row, selected)
                }
                EditorButton(icon = Icons.AutoMirrored.Outlined.ArrowForward, label = null, enabled = selected < slots.lastIndex) {
                    callbacks.onSwap(row, selected, selected + 1)
                    selected += 1
                }
            }
        } else {
            Text("Tap a slot to move or change it", color = colors.faint, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
        }
    }
}

@Composable
private fun EditorButton(
    icon: ImageVector?,
    label: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    Box(
        modifier
            .heightIn(min = 40.dp)
            .glassInset(colors, Radii.pill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (enabled) colors.content else colors.faint
        if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        if (label != null) Text(label, color = tint, fontWeight = FontWeight.SemiBold)
    }
}
