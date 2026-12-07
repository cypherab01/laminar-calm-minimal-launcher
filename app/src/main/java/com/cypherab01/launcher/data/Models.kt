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

const val SLOTS_PER_ROW = 5

data class LauncherSettings(
    val actionsRow: List<Slot>,
    val dock: List<Slot>,
    /** Package names that show the code screen before launching. */
    val gatedPackages: Set<String>,
    val clockZoneId: String,
    val clockLabel: String,
    val autoKeyboard: Boolean,
    /** False until the dock has been filled with default apps once. */
    val dockInitialized: Boolean,
) {
    fun row(row: SlotRow): List<Slot> = if (row == SlotRow.ACTIONS) actionsRow else dock
}
