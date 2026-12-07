package com.cypherab01.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.BuildConfig
import com.cypherab01.launcher.data.AppEntry
import com.cypherab01.launcher.data.LauncherSettings
import com.cypherab01.launcher.PermissionStatus
import com.cypherab01.launcher.ui.AppIcon
import com.cypherab01.launcher.ui.DialogRow
import com.cypherab01.launcher.ui.LaminarDialog
import com.cypherab01.launcher.ui.SectionLabel
import com.cypherab01.launcher.ui.theme.Retro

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

/** Grant callbacks for each permission row in the setup section. */
class PermissionActions(
    val defaultHome: () -> Unit,
    val usageAccess: () -> Unit,
    val calendar: () -> Unit,
    val location: () -> Unit,
    val notificationAccess: () -> Unit,
    val accessibility: () -> Unit,
    val writeSettings: () -> Unit,
)

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    permissions: PermissionStatus,
    apps: List<AppEntry>,
    actions: PermissionActions,
    onSetClock: (zoneId: String, label: String) -> Unit,
    onSetAutoKeyboard: (Boolean) -> Unit,
    onUngate: (String) -> Unit,
    onClose: () -> Unit,
) {
    var pickingClock by remember { mutableStateOf(false) }
    val gatedApps = settings.gatedPackages.map { pkg -> pkg to apps.firstOrNull { it.packageName == pkg } }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Laminar", fontFamily = Retro.Serif, fontSize = 34.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Close") }
            }
            Text(
                "Double-tap home to lock · swipe up for apps · swipe down for notifications · long-press a dock or action slot to change it",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        item { Section("Setup") }
        item { PermissionRow("Default home app", "Make Laminar your home screen", permissions.isDefaultHome, actions.defaultHome) }
        item { PermissionRow("Usage access", "Screen time, longest break, minutes per app", permissions.usageAccess, actions.usageAccess) }
        item { PermissionRow("Calendar", "Today's events on the home screen", permissions.calendar, actions.calendar) }
        item { PermissionRow("Location", "Local weather (approximate location only)", permissions.location, actions.location) }
        item { PermissionRow("Notification access", "Media card controls (notifications are not read)", permissions.notificationAccess, actions.notificationAccess) }
        item { PermissionRow("Accessibility", "Double-tap to lock and the Lock action", permissions.accessibility, actions.accessibility) }
        item { PermissionRow("Modify system settings", "Auto-brightness action", permissions.writeSettings, actions.writeSettings) }

        item { Section("Home") }
        item {
            SettingRow("World clock", settings.clockLabel, onClick = { pickingClock = true })
        }
        item {
            SettingRow(
                "Open keyboard in app drawer",
                "Start typing as soon as you swipe up",
                onClick = { onSetAutoKeyboard(!settings.autoKeyboard) },
                trailing = { Switch(checked = settings.autoKeyboard, onCheckedChange = onSetAutoKeyboard) },
            )
        }

        item { Section("Code screen") }
        if (gatedApps.isEmpty()) {
            item {
                Text(
                    "No apps need a code yet. Long-press an app in the drawer and choose “Require code before opening”.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        items(gatedApps, key = { it.first }) { (pkg, app) ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app != null) AppIcon(app, 32.dp) else Spacer(Modifier.size(32.dp))
                Spacer(Modifier.width(14.dp))
                Text(app?.label ?: pkg, modifier = Modifier.weight(1f), fontSize = 16.sp)
                TextButton(onClick = { onUngate(pkg) }) { Text("Remove") }
            }
        }

        item { Section("About") }
        item {
            Text(
                "Laminar ${BuildConfig.VERSION_NAME}",
                fontFamily = Retro.Mono,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (pickingClock) {
        LaminarDialog("World clock", onDismiss = { pickingClock = false }) {
            WORLD_CLOCKS.forEach { (label, zone) ->
                DialogRow(label, onClick = {
                    onSetClock(zone, label)
                    pickingClock = false
                })
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Column(Modifier.padding(top = 20.dp)) {
        HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
        SectionLabel(title, Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
    }
}

@Composable
private fun PermissionRow(title: String, subtitle: String, granted: Boolean, onGrant: () -> Unit) {
    SettingRow(
        title, subtitle,
        onClick = onGrant,
        trailing = {
            if (granted) {
                Icon(Icons.Outlined.CheckCircle, "Granted", tint = MaterialTheme.colorScheme.primary)
            } else {
                OutlinedButton(onClick = onGrant) { Text("Allow") }
            }
        },
    )
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            subtitle?.let {
                Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}
