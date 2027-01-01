package com.cypherab01.laminar.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

data class CalendarEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int,
    val location: String?,
)

sealed interface CalendarState {
    data object NoPermission : CalendarState
    data class Events(val events: List<CalendarEvent>) : CalendarState
}

/** Reads events from every synced calendar (Google Calendar included). */
class CalendarRepository(private val context: Context) {

    fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CALENDAR,
    ) == PackageManager.PERMISSION_GRANTED

    /** This week's events and those of the next [DAYS_AHEAD] days; [Agenda] sorts them into views. */
    fun upcoming(): CalendarState {
        if (!hasPermission()) return CalendarState.NoPermission
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val from = today.minusDays(6) // the week in view may have started up to six days ago
        val to = today.plusDays(DAYS_AHEAD)
        val dayStart = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val day = 24 * 60 * 60 * 1000L

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            // Widen by a day each side: all-day instances are stored in UTC.
            ContentUris.appendId(it, dayStart - day)
            ContentUris.appendId(it, dayEnd + day)
        }.build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.EVENT_LOCATION,
        )
        val events = mutableListOf<CalendarEvent>()
        runCatching {
            context.contentResolver.query(
                uri, projection,
                "${CalendarContract.Instances.VISIBLE} = 1", null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val ev = CalendarEvent(
                        id = c.getLong(0),
                        title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(No title)",
                        begin = c.getLong(2),
                        end = c.getLong(3),
                        allDay = c.getInt(4) == 1,
                        color = c.getInt(5),
                        location = c.getString(6)?.takeIf { it.isNotBlank() },
                    )
                    if (Agenda.firstDay(ev, zone) <= to && Agenda.lastDay(ev, zone) >= from) events += ev
                }
            }
        }
        return CalendarState.Events(events)
    }

    fun openEvent(event: CalendarEvent) {
        val intent = Intent(Intent.ACTION_VIEW)
            .setData(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /**
     * Opens the calendar's own new-event page with [event] filled in (no calendar permission involved). Google
     * Calendar if it's there, else whichever app takes events. False when none does.
     */
    fun insert(event: NewEvent): Boolean {
        val zone = ZoneId.systemDefault()
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, event.title)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.start == null)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMs(zone))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        event.endMs(zone)?.let { intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
        return runCatching { context.startActivity(Intent(intent).setPackage(GOOGLE_CALENDAR)) }.isSuccess ||
            runCatching { context.startActivity(intent) }.isSuccess
    }

    companion object {
        /** Enough for the rest of any month (BS months have up to 32 days) and for "Next: …" after a quiet spell. */
        const val DAYS_AHEAD = 32L
        private const val GOOGLE_CALENDAR = "com.google.android.calendar"
    }

    fun openCalendarToday() {
        val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").also {
            ContentUris.appendId(it, System.currentTimeMillis())
        }.build()
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
