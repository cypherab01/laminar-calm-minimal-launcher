package com.cypherab01.launcher.data

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap

/** Identifies one launchable activity for one user profile (main or work). */
data class AppKey(val component: ComponentName, val userSerial: Long) {
    fun encode(): String = "${component.flattenToString()}#$userSerial"

    companion object {
        fun decode(raw: String): AppKey? {
            val hash = raw.lastIndexOf('#')
            if (hash <= 0) return null
            val component = ComponentName.unflattenFromString(raw.substring(0, hash)) ?: return null
            val serial = raw.substring(hash + 1).toLongOrNull() ?: return null
            return AppKey(component, serial)
        }
    }
}

data class AppEntry(
    val key: AppKey,
    val label: String,
    val user: UserHandle,
    val isWorkProfile: Boolean,
    val icon: ImageBitmap,
    val info: LauncherActivityInfo,
) {
    val packageName: String get() = key.component.packageName
}

/** "App-like widgets" that can sit in the actions row or dock. */
enum class QuickAction(val id: String, val label: String) {
    LOCK("lock", "Lock screen"),
    WIFI("wifi", "Wi-Fi"),
    MOBILE_DATA("data", "Mobile data"),
    AUTO_BRIGHTNESS("brightness", "Auto-brightness"),
    FLASHLIGHT("flashlight", "Flashlight");

    companion object {
        fun fromId(id: String): QuickAction? = entries.firstOrNull { it.id == id }
    }
}

/** Content of one home-screen slot (actions row or dock). */
sealed interface Slot {
    data object Empty : Slot
    data class App(val key: AppKey) : Slot
    data class Action(val action: QuickAction) : Slot

    fun encode(): String = when (this) {
        Empty -> ""
        is App -> "app:" + key.encode()
        is Action -> "action:" + action.id
    }

    companion object {
        fun decode(raw: String): Slot = when {
            raw.startsWith("app:") -> AppKey.decode(raw.removePrefix("app:"))?.let(::App) ?: Empty
            raw.startsWith("action:") -> QuickAction.fromId(raw.removePrefix("action:"))?.let(::Action) ?: Empty
            else -> Empty
        }
    }
}

enum class SlotRow { ACTIONS, DOCK }

/** Each row stores up to this many slots; the user picks how many are visible (4–6). */
const val MAX_SLOTS = 6
val SLOT_COUNTS = listOf(4, 5, 6)

/** Home widgets that can be shown or hidden from Settings. */
enum class HomeWidget(val id: String, val label: String, val description: String) {
    HEADER("header", "Date & weather", "Date, Nepali date and temperature"),
    INFO_STRIP("info", "Clock & usage", "World clock, longest break, screen time"),
    TODAY("today", "Today", "Today's calendar events"),
    MEDIA("media", "Media", "Now playing with controls");
}

/** Home background: a built-in glass-friendly gradient, or the user's system wallpaper. */
enum class BackgroundStyle(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    OCEAN("ocean", "Ocean"),
    EMBER("ember", "Ember"),
    GRAPHITE("graphite", "Graphite"),
    SYSTEM("system", "Wallpaper");

    companion object {
        val DEFAULT = AURORA
        fun fromId(id: String?): BackgroundStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

data class LauncherSettings(
    /** Always [MAX_SLOTS] long; only the first [actionsCount] are shown. */
    val actionsSlots: List<Slot>,
    /** Always [MAX_SLOTS] long; only the first [dockCount] are shown. */
    val dockSlots: List<Slot>,
    val actionsCount: Int,
    val dockCount: Int,
    val hiddenWidgets: Set<HomeWidget>,
    /** Package names that show the code screen before launching. */
    val gatedPackages: Set<String>,
    val clockZoneId: String,
    val clockLabel: String,
    /** False until the dock has been filled with default apps once. */
    val dockInitialized: Boolean,
    /** False until the first-run setup guide has been finished or skipped. */
    val onboarded: Boolean,
    val background: BackgroundStyle,
) {
    fun allSlots(row: SlotRow): List<Slot> = if (row == SlotRow.ACTIONS) actionsSlots else dockSlots
    fun count(row: SlotRow): Int = if (row == SlotRow.ACTIONS) actionsCount else dockCount
    /** The visible slots of a row. */
    fun row(row: SlotRow): List<Slot> = allSlots(row).take(count(row))
    fun shows(widget: HomeWidget) = widget !in hiddenWidgets
}
