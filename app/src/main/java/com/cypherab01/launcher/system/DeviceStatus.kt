package com.cypherab01.launcher.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeviceStatus(
    /** 0–100, or null if the OS didn't report it. */
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
    /** Trigger time of the next alarm set in any clock app, or null. */
    val nextAlarmMs: Long? = null,
)

/**
 * Battery level and next alarm for the glance cards. Both come from cheap system calls; a
 * receiver keeps them live only while the home screen is started.
 */
class DeviceStatusRepository(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val _status = MutableStateFlow(DeviceStatus())
    val status: StateFlow<DeviceStatus> = _status.asStateFlow()
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                _status.value = _status.value.withBattery(intent)
            } else {
                _status.value = _status.value.copy(nextAlarmMs = nextAlarm())
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        // ACTION_BATTERY_CHANGED is sticky: registering returns the current value right away.
        val sticky = ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
        var next = _status.value.copy(nextAlarmMs = nextAlarm())
        if (sticky != null) next = next.withBattery(sticky)
        _status.value = next
    }

    fun stop() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    private fun nextAlarm(): Long? = runCatching { alarmManager.nextAlarmClock?.triggerTime }.getOrNull()

    private fun DeviceStatus.withBattery(intent: Intent): DeviceStatus {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return copy(
            batteryPercent = if (level >= 0 && scale > 0) level * 100 / scale else batteryPercent,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
        )
    }
}
