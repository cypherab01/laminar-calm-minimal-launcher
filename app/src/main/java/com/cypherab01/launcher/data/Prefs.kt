package com.cypherab01.launcher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** SharedPreferences-backed launcher settings, exposed as a StateFlow. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("laminar", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun read(): LauncherSettings = LauncherSettings(
        actionsSlots = readRow(KEY_ACTIONS) ?: DEFAULT_ACTIONS,
        dockSlots = readRow(KEY_DOCK) ?: List(MAX_SLOTS) { Slot.Empty },
        actionsCount = sp.getInt(KEY_ACTIONS_COUNT, 5).coerceIn(SLOT_COUNTS.first(), MAX_SLOTS),
        dockCount = sp.getInt(KEY_DOCK_COUNT, 5).coerceIn(SLOT_COUNTS.first(), MAX_SLOTS),
        hiddenWidgets = sp.getStringSet(KEY_HIDDEN_WIDGETS, emptySet())!!
            .mapNotNull { id -> HomeWidget.entries.firstOrNull { it.id == id } }.toSet(),
        gatedPackages = sp.getStringSet(KEY_GATED, emptySet())!!.toSet(),
        clockZoneId = sp.getString(KEY_CLOCK_ZONE, DEFAULT_ZONE)!!,
        clockLabel = sp.getString(KEY_CLOCK_LABEL, DEFAULT_LABEL)!!,
        dockInitialized = sp.contains(KEY_DOCK),
        onboarded = sp.getBoolean(KEY_ONBOARDED, false),
        background = BackgroundStyle.fromId(sp.getString(KEY_BACKGROUND, null)),
    )

    private fun readRow(key: String): List<Slot>? {
        val raw = sp.getString(key, null) ?: return null
        val slots = raw.split('|').map(Slot::decode)
        return List(MAX_SLOTS) { slots.getOrElse(it) { Slot.Empty } }
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        sp.edit(action = block)
        _settings.value = read()
    }

    private fun rowKey(row: SlotRow) = if (row == SlotRow.ACTIONS) KEY_ACTIONS else KEY_DOCK

    fun writeRow(row: SlotRow, slots: List<Slot>) = update {
        putString(rowKey(row), slots.joinToString("|") { it.encode() })
    }

    fun setSlot(row: SlotRow, index: Int, slot: Slot) {
        val current = _settings.value.allSlots(row).toMutableList()
        current[index] = slot
        writeRow(row, current)
    }

    /** Swaps two slots of a row (used to relocate items). */
    fun swapSlots(row: SlotRow, from: Int, to: Int) {
        val current = _settings.value.allSlots(row).toMutableList()
        if (from !in current.indices || to !in current.indices) return
        current[from] = current[to].also { current[to] = current[from] }
        writeRow(row, current)
    }

    fun setCount(row: SlotRow, count: Int) = update {
        putInt(if (row == SlotRow.ACTIONS) KEY_ACTIONS_COUNT else KEY_DOCK_COUNT, count)
    }

    fun setWidgetVisible(widget: HomeWidget, visible: Boolean) = update {
        val hidden = _settings.value.hiddenWidgets.map { it.id }.toMutableSet()
        if (visible) hidden -= widget.id else hidden += widget.id
        putStringSet(KEY_HIDDEN_WIDGETS, hidden)
    }

    fun setGated(packageName: String, gated: Boolean) = update {
        val set = _settings.value.gatedPackages.toMutableSet()
        if (gated) set += packageName else set -= packageName
        putStringSet(KEY_GATED, set)
    }

    fun setClock(zoneId: String, label: String) = update {
        putString(KEY_CLOCK_ZONE, zoneId)
        putString(KEY_CLOCK_LABEL, label)
    }

    fun setOnboarded(done: Boolean) = update { putBoolean(KEY_ONBOARDED, done) }

    fun setBackground(style: BackgroundStyle) = update { putString(KEY_BACKGROUND, style.id) }

    // Weather cache (not part of LauncherSettings; read directly).
    fun cachedWeather(): Weather? {
        if (!sp.contains(KEY_W_TIME)) return null
        return Weather(
            temperatureC = sp.getFloat(KEY_W_TEMP, 0f).toDouble(),
            code = sp.getInt(KEY_W_CODE, 0),
            fetchedAt = sp.getLong(KEY_W_TIME, 0),
        )
    }

    fun cacheWeather(w: Weather) = sp.edit {
        putFloat(KEY_W_TEMP, w.temperatureC.toFloat())
        putInt(KEY_W_CODE, w.code)
        putLong(KEY_W_TIME, w.fetchedAt)
    }

    companion object {
        private const val KEY_ACTIONS = "slots_actions"
        private const val KEY_DOCK = "slots_dock"
        private const val KEY_ACTIONS_COUNT = "count_actions"
        private const val KEY_DOCK_COUNT = "count_dock"
        private const val KEY_HIDDEN_WIDGETS = "hidden_widgets"
        private const val KEY_GATED = "gated_packages"
        private const val KEY_CLOCK_ZONE = "clock_zone"
        private const val KEY_CLOCK_LABEL = "clock_label"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_BACKGROUND = "background"
        private const val KEY_W_TEMP = "weather_temp"
        private const val KEY_W_CODE = "weather_code"
        private const val KEY_W_TIME = "weather_time"

        const val DEFAULT_ZONE = "Asia/Kathmandu"
        const val DEFAULT_LABEL = "Kathmandu"

        val DEFAULT_ACTIONS: List<Slot> = listOf(
            QuickAction.LOCK,
            QuickAction.WIFI,
            QuickAction.MOBILE_DATA,
            QuickAction.AUTO_BRIGHTNESS,
            QuickAction.FLASHLIGHT,
        ).map<QuickAction, Slot>(Slot::Action) + Slot.Empty
    }
}
