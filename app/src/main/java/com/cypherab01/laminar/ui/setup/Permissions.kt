package com.cypherab01.laminar.ui.setup

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import com.cypherab01.laminar.PermissionStatus

/** Grant callbacks for each permission, wired up in MainActivity. */
class PermissionActions(
    val defaultHome: () -> Unit,
    val usageAccess: () -> Unit,
    val calendar: () -> Unit,
    val location: () -> Unit,
    val notificationAccess: () -> Unit,
    /** Shows the accessibility prominent disclosure dialog (never the settings page directly). */
    val accessibility: () -> Unit,
    /** Opens Accessibility settings. Only call after the user agreed to [ACCESSIBILITY_DISCLOSURE]. */
    val accessibilitySettings: () -> Unit,
    val writeSettings: () -> Unit,
)

/**
 * Google Play prominent disclosure for the AccessibilityService API. Shown, with Agree / Not now,
 * before Laminar ever opens Accessibility settings: as the setup-guide step and as a dialog from
 * Settings and from double-tap / Lock. Keep it in sync with docs/PRIVACY.md and the Play declaration.
 */
const val ACCESSIBILITY_DISCLOSURE =
    "Laminar uses the Android Accessibility Service API only to lock your screen when you double-tap " +
        "the home screen or tap Lock (on home or in Quick Settings), and to open the notification shade.\n\n" +
        "It does not read screen content, see what you type, or watch other apps. " +
        "Laminar collects and shares no data through this permission."

/** One permission Laminar asks for; shared by the setup guide and Settings → Setup. */
data class PermissionStep(
    val id: String,
    val title: String,
    val why: String,
    val short: String,
    val icon: ImageVector,
    val granted: (PermissionStatus) -> Boolean,
    val request: (PermissionActions) -> () -> Unit,
    /** Setup-guide button label. */
    val consent: String = "Allow",
    /** Setup-guide action when the card itself is the disclosure; defaults to [request]. */
    val consented: ((PermissionActions) -> () -> Unit)? = null,
)

val PERMISSION_STEPS = listOf(
    PermissionStep(
        "home", "Make Laminar your home screen",
        "Pick Laminar as the default home app so the Home button always brings you here.",
        "Default home app", Icons.Outlined.Home, { it.isDefaultHome }, { it.defaultHome },
    ),
    PermissionStep(
        "usage", "See your screen time",
        "Usage access powers Screen time, Longest break, and the minutes shown on the code screen. Nothing leaves your phone.",
        "Usage access", Icons.Outlined.BarChart, { it.usageAccess }, { it.usageAccess },
    ),
    PermissionStep(
        "calendar", "Today's events",
        "Calendar access shows what's left of your day, including Google Calendar events.",
        "Calendar", Icons.Outlined.CalendarMonth, { it.calendar }, { it.calendar },
    ),
    PermissionStep(
        "location", "Local weather",
        "Approximate location is used only to fetch the temperature from Open-Meteo.",
        "Location", Icons.Outlined.LocationOn, { it.location }, { it.location },
    ),
    PermissionStep(
        "media", "Music controls",
        "Notification access lets the media card show what's playing with play/pause. Laminar doesn't read your notifications.",
        "Notification access", Icons.Outlined.MusicNote, { it.notificationAccess }, { it.notificationAccess },
    ),
    PermissionStep(
        "accessibility", "Accessibility permission",
        ACCESSIBILITY_DISCLOSURE,
        "Accessibility", Icons.Outlined.AccessibilityNew, { it.accessibility }, { it.accessibility },
        consent = "Agree",
        consented = { it.accessibilitySettings },
    ),
    PermissionStep(
        "write_settings", "Auto-brightness toggle",
        "Allow Laminar to modify system settings so the auto-brightness button can switch it on and off.",
        "Modify system settings", Icons.Outlined.BrightnessAuto, { it.writeSettings }, { it.writeSettings },
    ),
)
