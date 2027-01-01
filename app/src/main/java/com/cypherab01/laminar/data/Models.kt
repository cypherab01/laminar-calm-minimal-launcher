package com.cypherab01.laminar.data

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
    /** Laminar's own entry: "Laminar Settings", always last in the A–Z list; opening it opens Settings. */
    val isSettings: Boolean = false,
) {
    val packageName: String get() = key.component.packageName
}

/** Label of Laminar's own entry in the app list. */
const val SETTINGS_LABEL = "Laminar Settings"

/** Widget buttons: actions that sit on the home grid or dock like apps. */
enum class QuickAction(val id: String, val label: String, val short: String = label) {
    LOCK("lock", "Lock screen", "Lock"),
    WIFI("wifi", "Wi-Fi"),
    MOBILE_DATA("data", "Mobile data"),
    AUTO_BRIGHTNESS("brightness", "Auto-brightness", "Auto bright"),
    FLASHLIGHT("flashlight", "Flashlight");

    companion object {
        fun fromId(id: String): QuickAction? = entries.firstOrNull { it.id == id }
    }
}

/** One placed item on the home grid or dock: an app or a widget button. [Empty] only appears while decoding. */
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

/** The two places items live: the free home grid and the dock. */
enum class Zone { HOME, DOCK }

/** The dock holds up to this many items; they spread evenly, no fixed slots. */
const val MAX_DOCK = 6

/** Home widgets that can be shown or hidden from Settings. */
enum class HomeWidget(val id: String, val label: String, val description: String) {
    DATE("date", "Day & date", "Tuesday · 8 December"),
    GLANCE("glance", "Glance cards", "Three small cards at the top"),
    TODAY("today", "Today", "Events today, this week or this month"),
    MEDIA("media", "Media", "Now playing with controls");
}

/** Calendar for the home date header. AD (Gregorian) is the default; BS = Bikram Sambat (Nepali). */
enum class CalendarSystem(val id: String, val label: String) {
    AD("ad", "AD"),
    BS("bs", "BS");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id } ?: AD
    }
}

/** What one of the three glance cards at the top of home shows. */
enum class GlanceCard(val id: String, val label: String) {
    WEATHER("weather", "Weather"),
    SCREEN_TIME("screen_time", "Screen time"),
    NEXT_ALARM("alarm", "Next alarm"),
    BATTERY("battery", "Battery"),
    LONGEST_BREAK("break", "Longest break"),
    UNLOCKS("unlocks", "Unlocks"),
    WORLD_CLOCK("world_clock", "World clock");

    companion object {
        val DEFAULTS = listOf(WEATHER, SCREEN_TIME, NEXT_ALARM)
        fun fromId(id: String?): GlanceCard? = entries.firstOrNull { it.id == id }
    }
}

const val GLANCE_COUNT = 3

/**
 * The home grid has  (one of [HOME_COLUMN_CHOICES], user setting) × up to [MAX_HOME_ROWS]
 * cells; only the rows that fit the screen are shown. Cells are numbered **from the bottom**
 * (cell 0 = bottom-left,  = one row up), so a layout stays put near the thumb on phones
 * of different heights. Cell numbers depend on the column count: see [reflowCells].
 */
const val MAX_HOME_ROWS = 8
const val DEFAULT_HOME_COLUMNS = 4
/** Apps per home row offered in Settings. */
val HOME_COLUMN_CHOICES = listOf(4, 5, 6, 7)

/** Today card height choices, in event rows (Settings). More events scroll inside the card. */
val TODAY_ROWS = listOf(3, 5, 8)

/** Today card height on a fresh install. */
const val DEFAULT_TODAY_ROWS = 3

/** Home background: a built-in glass-friendly gradient, or the user's system wallpaper. */
enum class BackgroundStyle(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    OCEAN("ocean", "Ocean"),
    EMBER("ember", "Ember"),
    GRAPHITE("graphite", "Graphite"),
    MIDNIGHT("midnight", "Midnight"),
    DUSK("dusk", "Dusk"),
    BLOOM("bloom", "Bloom"),
    SAGE("sage", "Sage"),
    SYSTEM("system", "Wallpaper");

    companion object {
        val DEFAULT = AURORA
        fun fromId(id: String?): BackgroundStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Background categories: the gallery's filter chips, and what "Change every day" picks from. [id] is saved, never change it. */
enum class BackgroundFilter(val id: String, val label: String) {
    ALL("all", "All"),
    WARM("warm", "Warm"),
    COOL("cool", "Cool"),
    GREEN("green", "Green"),
    MONO("mono", "Mono"),
    PATTERNED("patterned", "Patterned");

    companion object {
        fun fromId(id: String?): BackgroundFilter = entries.firstOrNull { it.id == id } ?: ALL
    }
}

/** How many generated backgrounds exist (indices `0 until GENERATED_COUNT`): Surprise me and the daily pick use all of them. */
const val GENERATED_COUNT = 100_000

/** Settings → Background → Recent keeps this many. */
const val MAX_RECENT_BACKGROUNDS = 20

/**
 * What's behind home: a hand-tuned [Preset] (or the phone's wallpaper, [BackgroundStyle.SYSTEM]),
 * or a [Generated] one, drawn from its number by maths at run time (nothing stored, no images shipped).
 * [id] is what's saved in prefs: a preset's id, or `gen:<n>`.
 */
sealed interface Background {
    val id: String
    val label: String

    data class Preset(val style: BackgroundStyle) : Background {
        override val id get() = style.id
        override val label get() = style.label
    }

    /** Generated background number [index] (0-based; shown 1-based). */
    data class Generated(val index: Int) : Background {
        override val id get() = "$GEN_PREFIX$index"
        override val label get() = "No. ${index + 1}"
    }

    companion object {
        private const val GEN_PREFIX = "gen:"
        val DEFAULT: Background = Preset(BackgroundStyle.DEFAULT)
        val SYSTEM: Background = Preset(BackgroundStyle.SYSTEM)

        /** Hand-tuned backgrounds in gallery order (Wallpaper last). */
        val PRESETS: List<Background> = BackgroundStyle.entries.map(::Preset)

        fun fromId(id: String?): Background {
            if (id != null && id.startsWith(GEN_PREFIX)) {
                val n = id.removePrefix(GEN_PREFIX).toIntOrNull()
                return if (n != null && n in 0 until GENERATED_COUNT) Generated(n) else DEFAULT
            }
            return Preset(BackgroundStyle.fromId(id))
        }

        /**
         * The [attempt]th candidate for [epochDay]'s background: a generated one picked by the date (same all
         * day, new each day). "Change every day" takes the first that fits its category (`dailyBackground`).
         */
        fun daily(epochDay: Long, attempt: Int = 0): Generated =
            Generated(Math.floorMod(mix64(epochDay + attempt * ATTEMPT_STEP), GENERATED_COUNT.toLong()).toInt())

        /** Far more than any epoch day, so one day's later candidates never repeat another day's. */
        private const val ATTEMPT_STEP = 1_000_003L

        /** SplitMix64 finaliser: neighbouring days land far apart. */
        internal fun mix64(v: Long): Long {
            var z = v + -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
    }
}

data class LauncherSettings(
    /** Home grid: cell index (see [MAX_HOME_ROWS], numbered for [homeColumns]) → item. Cells not in the map are empty. */
    val homeCells: Map<Int, Slot>,
    /** Apps per home row, one of [HOME_COLUMN_CHOICES]. */
    val homeColumns: Int,
    /** Dock items in order, at most [MAX_DOCK]; never [Slot.Empty]. */
    val dock: List<Slot>,
    val hiddenWidgets: Set<HomeWidget>,
    /** Package names that show the code screen before launching. */
    val gatedPackages: Set<String>,
    /** Apps kept out of the app list, search, home and dock; opened from Settings → Hidden apps. */
    val hiddenApps: Set<AppKey> = emptySet(),
    val clockZoneId: String,
    val clockLabel: String,
    /** False until the dock has been filled with default apps once. */
    val dockInitialized: Boolean,
    /** False on a fresh install until the default home layout has been written. */
    val homeInitialized: Boolean,
    /** False until the first-run setup guide has been finished or skipped. */
    val onboarded: Boolean,
    val background: Background,
    /** Backgrounds used most recently, newest first, at most [MAX_RECENT_BACKGROUNDS]. */
    val recentBackgrounds: List<Background> = emptyList(),
    /** Pick a new generated background each day (at midnight / next time home shows). */
    val dailyBackground: Boolean = false,
    /** Category the daily background is picked from. */
    val dailyFilter: BackgroundFilter = BackgroundFilter.ALL,
    /** Also apply the background as the phone's wallpaper + lock screen (system colours follow it on Android 12+). */
    val setAsWallpaper: Boolean = false,
    /** Always [GLANCE_COUNT] long. */
    val glanceCards: List<GlanceCard>,
    /** Today card height in event rows (one of [TODAY_ROWS]); more events scroll inside it. */
    val todayRows: Int,
    /** Today card's view: today, this week or this month. */
    val agendaView: AgendaView = AgendaView.TODAY,
    /** First day of the week; null = by calendar and region (see [Agenda.weekStart]). */
    val weekStart: java.time.DayOfWeek? = null,
    /** Today card shows only while there are events left today (hidden when free or without calendar access). */
    val todayOnlyWithEvents: Boolean = false,
    /** Calendar the home date header uses. */
    val calendar: CalendarSystem,
    /** The other calendar's date in small text at the top right of the date header (BS ↔ AD). On by default. */
    val showOtherDate: Boolean = true,
    /** Names under the icons on the home grid. On by default since 2026-12-14. */
    val showLabels: Boolean,
    /** Row of likely next apps at the top of the app list. Needs usage access. */
    val suggestApps: Boolean = true,
    /** Times opened (and minutes) today beside each app in the app list. */
    val showOpens: Boolean = true,
    /** Package name under each app in the app list. */
    val showPackageNames: Boolean = false,
    /** Daily open limits by package. */
    val appLimits: Map<String, AppLimit> = emptyMap(),
    /** Search bar above the dock that opens the Google app's search. Off by default. */
    val googleSearchBar: Boolean = false,
    /** Id of Google's own search widget, shown instead of Laminar's plain bar; 0 = plain. */
    val googleWidgetId: Int = 0,
) {
    val homeItems: Collection<Slot> get() = homeCells.values
    fun contains(zone: Zone, item: Slot): Boolean = if (zone == Zone.HOME) item in homeCells.values else item in dock
    fun shows(widget: HomeWidget) = widget !in hiddenWidgets
}

/** One row of the A–Z app list in search: a letter header or an app. */
sealed interface AzRow {
    val key: String
    data class Header(val letter: Char) : AzRow { override val key get() = "h:$letter" }
    data class App(val app: AppEntry) : AzRow { override val key get() = app.key.encode() }
    /** Thin line before Laminar Settings at the very end. */
    data object Divider : AzRow { override val key get() = "divider" }
}

/** Letter used to group [label]: its first letter uppercased, or '#' for digits/other scripts. */
fun azLetter(label: String): Char {
    val c = label.trimStart().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (c in 'A'..'Z') c else '#'
}

/** [apps] must already be sorted by label. '#' apps go last. */
fun buildAzRows(apps: List<AppEntry>): List<AzRow> {
    val (own, regular) = apps.partition { it.isSettings }
    val (letters, other) = regular.partition { azLetter(it.label) != '#' }
    val rows = ArrayList<AzRow>(apps.size + 27)
    var last: Char? = null
    for (app in letters + other) {
        val l = azLetter(app.label)
        if (l != last) {
            rows += AzRow.Header(l)
            last = l
        }
        rows += AzRow.App(app)
    }
    if (own.isNotEmpty()) {
        rows += AzRow.Divider
        own.forEach { rows += AzRow.App(it) }
    }
    return rows
}

/**
 * [list] with [item] placed at [index]: moved there if it's already in the list, inserted
 * otherwise. Null when a new item doesn't fit in [max].
 */
fun placeItem(list: List<Slot>, item: Slot, index: Int, max: Int): List<Slot>? {
    val out = list.toMutableList()
    val existed = out.remove(item)
    if (!existed && out.size >= max) return null
    out.add(index.coerceIn(0, out.size), item)
    return out
}

/** Cell ↔ position in a grid [columns] wide. [rowFromBottom] 0 is the bottom row. */
fun homeCell(rowFromBottom: Int, col: Int, columns: Int) = rowFromBottom * columns + col

/**
 * Pixel-style placement on a positional grid: [item] goes into [cell] of [cells]; if it was
 * already on the grid it leaves its old cell. If [cell] is taken by another item, that item moves
 * to the dragged item's old cell (swap) or, for a new item, to the nearest free cell among the
 * first [cellCount]. Null when there's no room.
 */
fun placeInCell(
    cells: Map<Int, Slot>,
    item: Slot,
    cell: Int,
    cellCount: Int,
    columns: Int = DEFAULT_HOME_COLUMNS,
): Map<Int, Slot>? {
    if (cell !in 0 until cellCount) return null
    val out = cells.toMutableMap()
    val from = out.entries.firstOrNull { it.value == item }?.key
    if (from != null) out.remove(from)
    val occupant = out[cell]
    out[cell] = item
    if (occupant != null && occupant != item) {
        val dest = from ?: nearestFreeCell(out, cell, cellCount, columns) ?: return null
        out[dest] = occupant
    }
    return out
}

/** Free cell closest to [near] (grid distance), or null if the first [cellCount] cells are full. */
fun nearestFreeCell(cells: Map<Int, Slot>, near: Int, cellCount: Int, columns: Int): Int? =
    (0 until cellCount).filter { it !in cells }.minWithOrNull(
        compareBy<Int>({
            val dr = it / columns - near / columns
            val dc = it % columns - near % columns
            dr * dr + dc * dc
        }, { it }),
    )

/** First free cell, bottom row first (closest to the thumb). */
fun firstFreeCell(cells: Map<Int, Slot>, cellCount: Int): Int? =
    (0 until cellCount).firstOrNull { it !in cells }

/**
 * An ordered list rendered [columns] per row, bottom-aligned (reading order: top row first) →
 * cells, keeping every item where it would be on screen. Also how pre-0.6 layouts migrate.
 */
fun listToCells(items: List<Slot>, columns: Int = DEFAULT_HOME_COLUMNS): Map<Int, Slot> {
    val list = items.take(columns * MAX_HOME_ROWS)
    val rows = (list.size + columns - 1) / columns
    return list.withIndex().associate { (i, slot) -> homeCell(rows - 1 - i / columns, i % columns, columns) to slot }
}

/**
 * Home cells re-numbered for a grid [to] columns wide (was [from]). Wider: every item keeps its
 * row and column. Narrower: items re-pack in reading order (top-left first), gaps closed.
 * Null when they don't all fit in [to] × [MAX_HOME_ROWS].
 */
fun reflowCells(cells: Map<Int, Slot>, from: Int, to: Int): Map<Int, Slot>? {
    if (from == to) return cells
    if (cells.size > to * MAX_HOME_ROWS) return null
    if (to > from) return cells.mapKeys { (cell, _) -> homeCell(cell / from, cell % from, to) }
    val ordered = cells.entries
        .sortedWith(compareBy({ -(it.key / from) }, { it.key % from }))
        .map { it.value }
    return listToCells(ordered, to)
}

/**
 * Home cells after choosing a new set of apps all at once (setup guide / Settings → Home apps):
 * apps still chosen keep their cells, apps no longer chosen leave, newly chosen apps fill free
 * cells from the bottom-left in [selected] order. Widget buttons are never touched.
 * New apps go into the first [cellCount] cells (those visible), then any cell up to [maxCells].
 */
fun applyHomeSelection(
    cells: Map<Int, Slot>,
    selected: List<Slot.App>,
    cellCount: Int,
    maxCells: Int,
): Map<Int, Slot> = reselectCells(cells, selected, { it is Slot.App }, cellCount, maxCells)

/** [applyHomeSelection] for any item type; only items where [managed] is true are added/removed. */
fun <T> reselectCells(
    cells: Map<Int, T>,
    selected: List<T>,
    managed: (T) -> Boolean,
    cellCount: Int,
    maxCells: Int,
): Map<Int, T> {
    val keep = selected.toSet()
    val out = cells.filterValues { !managed(it) || it in keep }.toMutableMap()
    for (item in selected) {
        if (item in out.values) continue
        val cell = (0 until cellCount).firstOrNull { it !in out }
            ?: (0 until maxCells).firstOrNull { it !in out } ?: break
        out[cell] = item
    }
    return out
}

/** Dock after choosing its apps at once: [selected] order, widget buttons already there kept after them. */
fun applyDockSelection(dock: List<Slot>, selected: List<Slot.App>): List<Slot> =
    (selected + dock.filterIsInstance<Slot.Action>()).distinct().take(MAX_DOCK)
