package com.cypherab01.launcher.data

import android.content.Context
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
        actionsRow = readRow(KEY_ACTIONS) ?: DEFAULT_ACTIONS,
        dock = readRow(KEY_DOCK) ?: List(SLOTS_PER_ROW) { Slot.Empty },
        gatedPackages = sp.getStringSet(KEY_GATED, emptySet())!!.toSet(),
        clockZoneId = sp.getString(KEY_CLOCK_ZONE, DEFAULT_ZONE)!!,
        clockLabel = sp.getString(KEY_CLOCK_LABEL, DEFAULT_LABEL)!!,
        autoKeyboard = sp.getBoolean(KEY_AUTO_KEYBOARD, false),
        dockInitialized = sp.contains(KEY_DOCK),
    )

    private fun readRow(key: String): List<Slot>? {
        val raw = sp.getString(key, null) ?: return null
        val slots = raw.split('|').map(Slot::decode)
        return List(SLOTS_PER_ROW) { slots.getOrElse(it) { Slot.Empty } }
    }

    private fun update(block: android.content.SharedPreferences.Editor.() -> Unit) {
        sp.edit(action = block)
        _settings.value = read()
    }

    fun setSlot(row: SlotRow, index: Int, slot: Slot) {
        val current = _settings.value.row(row).toMutableList()
        current[index] = slot
        writeRow(row, current)
    }

    fun writeRow(row: SlotRow, slots: List<Slot>) = update {
        putString(if (row == SlotRow.ACTIONS) KEY_ACTIONS else KEY_DOCK, slots.joinToString("|") { it.encode() })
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

    fun setAutoKeyboard(enabled: Boolean) = update { putBoolean(KEY_AUTO_KEYBOARD, enabled) }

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
        private const val KEY_GATED = "gated_packages"
        private const val KEY_CLOCK_ZONE = "clock_zone"
        private const val KEY_CLOCK_LABEL = "clock_label"
        private const val KEY_AUTO_KEYBOARD = "auto_keyboard"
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
        ).map(Slot::Action)
    }
}
