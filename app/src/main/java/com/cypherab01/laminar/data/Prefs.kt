package com.cypherab01.laminar.data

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

    private fun readHomeColumns(): Int =
        sp.getInt(KEY_HOME_COLUMNS, DEFAULT_HOME_COLUMNS).takeIf { it in HOME_COLUMN_CHOICES } ?: DEFAULT_HOME_COLUMNS

    private fun read(): LauncherSettings = LauncherSettings(
        homeCells = readHomeCells(readHomeColumns()),
        homeColumns = readHomeColumns(),
        dock = readDock(),
        hiddenWidgets = sp.getStringSet(KEY_HIDDEN_WIDGETS, emptySet())!!
            .mapNotNull { id -> HomeWidget.entries.firstOrNull { it.id == id } }.toSet(),
        gatedPackages = sp.getStringSet(KEY_GATED, emptySet())!!.toSet(),
        hiddenApps = sp.getStringSet(KEY_HIDDEN_APPS, emptySet())!!.mapNotNull(AppKey::decode).toSet(),
        clockZoneId = sp.getString(KEY_CLOCK_ZONE, DEFAULT_ZONE)!!,
        clockLabel = sp.getString(KEY_CLOCK_LABEL, DEFAULT_LABEL)!!,
        dockInitialized = sp.contains(KEY_DOCK_ITEMS) || sp.contains(KEY_OLD_DOCK),
        homeInitialized = sp.contains(KEY_HOME_CELLS) || sp.contains(KEY_HOME_ITEMS) ||
            sp.contains(KEY_OLD_HOME_APPS) || sp.contains(KEY_OLD_ACTIONS),
        onboarded = sp.getBoolean(KEY_ONBOARDED, false),
        background = Background.fromId(sp.getString(KEY_BACKGROUND, null)),
        recentBackgrounds = readRecentBackgrounds(),
        dailyBackground = sp.getBoolean(KEY_DAILY_BACKGROUND, false),
        dailyFilter = BackgroundFilter.fromId(sp.getString(KEY_DAILY_FILTER, null)),
        setAsWallpaper = sp.getBoolean(KEY_SET_WALLPAPER, false),
        glanceCards = readGlance(),
        // v0.7 allowed any 1–8; snap to the nearest choice.
        todayRows = sp.getInt(KEY_TODAY_ROWS, DEFAULT_TODAY_ROWS).let { r -> TODAY_ROWS.minBy { kotlin.math.abs(it - r) } },
        agendaView = AgendaView.fromId(sp.getString(KEY_AGENDA_VIEW, null)),
        weekStart = sp.getInt(KEY_WEEK_START, 0).takeIf { it in 1..7 }?.let(java.time.DayOfWeek::of),
        todayOnlyWithEvents = sp.getBoolean(KEY_TODAY_ONLY_WITH_EVENTS, false),
        calendar = CalendarSystem.fromId(sp.getString(KEY_CALENDAR, null)),
        showOtherDate = sp.getBoolean(KEY_SHOW_OTHER_DATE, true),
        showLabels = sp.getBoolean(KEY_SHOW_LABELS, true),
        suggestApps = sp.getBoolean(KEY_SUGGEST_APPS, true),
        showOpens = sp.getBoolean(KEY_SHOW_OPENS, true),
        showPackageNames = sp.getBoolean(KEY_SHOW_PACKAGES, false),
        appLimits = AppLimit.decode(sp.getString(KEY_LIMITS, null)),
        googleSearchBar = sp.getBoolean(KEY_GOOGLE_BAR, false),
        googleWidgetId = sp.getInt(KEY_GOOGLE_WIDGET, 0),
    )

    fun setAgendaView(view: AgendaView) = update { putString(KEY_AGENDA_VIEW, view.id) }
    fun setWeekStart(day: java.time.DayOfWeek?) = update { putInt(KEY_WEEK_START, day?.value ?: 0) }
    fun setTodayRows(rows: Int) = update { putInt(KEY_TODAY_ROWS, rows) }
    fun setTodayOnlyWithEvents(on: Boolean) = update { putBoolean(KEY_TODAY_ONLY_WITH_EVENTS, on) }
    fun setCalendar(calendar: CalendarSystem) = update { putString(KEY_CALENDAR, calendar.id) }
    fun setShowOtherDate(show: Boolean) = update { putBoolean(KEY_SHOW_OTHER_DATE, show) }
    fun setShowLabels(show: Boolean) = update { putBoolean(KEY_SHOW_LABELS, show) }
    fun setSuggestApps(on: Boolean) = update { putBoolean(KEY_SUGGEST_APPS, on) }
    fun setShowOpens(on: Boolean) = update { putBoolean(KEY_SHOW_OPENS, on) }
    fun setShowPackageNames(on: Boolean) = update { putBoolean(KEY_SHOW_PACKAGES, on) }

    /** Asks for [wanted] opens a day (0 = no limit) for each package; see [AppLimit.change] for when it counts. */
    fun setLimits(wanted: Map<String, Int>, today: Long) = update {
        val limits = _settings.value.appLimits.toMutableMap()
        wanted.forEach { (pkg, n) ->
            val next = AppLimit.change(limits[pkg], n, today)
            if (next == null) limits -= pkg else limits[pkg] = next
        }
        // Forget limits whose removal has come into effect.
        putString(KEY_LIMITS, AppLimit.encode(limits.filterValues { it.on(today) > 0 || it.pendingOn(today) != null }))
    }

    /** Apps opened from Laminar on [epochDay]: what limits and counts go by without usage access. */
    fun ownOpens(epochDay: Long): Map<String, Int> =
        if (sp.getLong(KEY_OPENS_DAY, Long.MIN_VALUE) != epochDay) emptyMap()
        else AppLimit.decode(sp.getString(KEY_OPENS, null)).mapValues { it.value.now }

    fun recordOpen(pkg: String, epochDay: Long): Map<String, Int> {
        val opens = ownOpens(epochDay).let { it + (pkg to (it[pkg] ?: 0) + 1) }
        sp.edit {
            putLong(KEY_OPENS_DAY, epochDay)
            putString(KEY_OPENS, AppLimit.encode(opens.mapValues { AppLimit(it.value) }))
        }
        return opens
    }

    fun setGoogleWidgetId(id: Int) = update { putInt(KEY_GOOGLE_WIDGET, id) }
    fun setGoogleSearchBar(on: Boolean) = update { putBoolean(KEY_GOOGLE_BAR, on) }

    /**
     * Apps per home row. Wider keeps every app in place; narrower re-packs them in reading order
     * (see [reflowCells]). False when the placed apps wouldn't fit the narrower grid.
     */
    fun setHomeColumns(columns: Int): Boolean {
        if (columns !in HOME_COLUMN_CHOICES) return false
        val s = _settings.value
        val cells = reflowCells(s.homeCells, s.homeColumns, columns) ?: return false
        update {
            putInt(KEY_HOME_COLUMNS, columns)
            putHome(cells)
        }
        return true
    }

    private fun readGlance(): List<GlanceCard> {
        val stored = sp.getString(KEY_GLANCE, null)?.split('|')
        return List(GLANCE_COUNT) { i -> GlanceCard.fromId(stored?.getOrNull(i)) ?: GlanceCard.DEFAULTS[i] }
    }

    private fun readItems(key: String): List<Slot>? =
        sp.getString(key, null)?.split('|')?.map(Slot::decode)?.filter { it != Slot.Empty }?.distinct()

    /**
     * Home grid. Before v0.5 there was a separate pinned-apps list plus a fixed widget-button
     * row (only the first `count_actions` slots visible); both are folded into the grid, the
     * buttons last so they stay at the bottom where the row used to be.
     */
    private fun readHomeCells(columns: Int): Map<Int, Slot> {
        sp.getString(KEY_HOME_CELLS, null)?.let { raw ->
            return raw.split('|').mapNotNull { entry ->
                val at = entry.indexOf('@')
                if (at <= 0) return@mapNotNull null
                val cell = entry.substring(0, at).toIntOrNull() ?: return@mapNotNull null
                val slot = Slot.decode(entry.substring(at + 1))
                if (slot == Slot.Empty || cell !in 0 until columns * MAX_HOME_ROWS) null else cell to slot
            }.distinctBy { it.second }.toMap()
        }
        // Layouts from before the column setting are 4 wide, which is still the default.
        return listToCells(readHomeList(), DEFAULT_HOME_COLUMNS)
    }

    /** v0.5 stored the grid as an ordered list; earlier versions as pinned apps + a widget-button row. */
    private fun readHomeList(): List<Slot> {
        readItems(KEY_HOME_ITEMS)?.let { return it }
        val oldApps = sp.getString(KEY_OLD_HOME_APPS, "")!!.split('|').mapNotNull(AppKey::decode).map(Slot::App)
        // The old row stored 6 slots with empties; only the first `count` were visible.
        val oldRow = sp.getString(KEY_OLD_ACTIONS, null)?.split('|')?.map(Slot::decode)
            ?.take(sp.getInt(KEY_OLD_ACTIONS_COUNT, 5))?.filter { it != Slot.Empty }
            ?: DEFAULT_ACTIONS
        return (oldApps + oldRow).distinct()
    }

    private fun readDock(): List<Slot> {
        readItems(KEY_DOCK_ITEMS)?.let { return it.take(MAX_DOCK) }
        val raw = sp.getString(KEY_OLD_DOCK, null) ?: return emptyList()
        return raw.split('|').map(Slot::decode).take(sp.getInt(KEY_OLD_DOCK_COUNT, 5))
            .filter { it != Slot.Empty }.distinct().take(MAX_DOCK)
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        sp.edit(action = block)
        _settings.value = read()
    }

    private fun SharedPreferences.Editor.putDock(items: List<Slot>) {
        putString(KEY_DOCK_ITEMS, items.filter { it != Slot.Empty }.take(MAX_DOCK).joinToString("|") { it.encode() })
    }

    private fun SharedPreferences.Editor.putHome(cells: Map<Int, Slot>) {
        putString(KEY_HOME_CELLS, cells.entries.sortedBy { it.key }.joinToString("|") { "${it.key}@${it.value.encode()}" })
    }

    fun writeDock(items: List<Slot>) = update { putDock(items) }
    fun writeHome(cells: Map<Int, Slot>) = update { putHome(cells) }

    /** Replaces the home apps with [selected] at once (see [applyHomeSelection]). [cellCount] = cells visible now. */
    fun chooseHomeApps(selected: List<Slot.App>, cellCount: Int) {
        val s = _settings.value
        update { putHome(applyHomeSelection(s.homeCells, selected, cellCount, s.homeColumns * MAX_HOME_ROWS)) }
    }

    fun chooseDockApps(selected: List<Slot.App>) = update { putDock(applyDockSelection(_settings.value.dock, selected)) }

    /**
     * Puts [item] at [index] in [zone]: a cell on home, a position in the dock. If it's already
     * in another zone it leaves that one (one write). [homeCellCount] = cells visible on this
     * screen, used to find room for a displaced item. False when it doesn't fit.
     */
    fun place(item: Slot, from: Zone?, to: Zone, index: Int, homeCellCount: Int): Boolean {
        val s = _settings.value
        var home = s.homeCells
        var dock = s.dock
        if (from != null && from != to) {
            if (from == Zone.HOME) home = home.filterValues { it != item } else dock = dock - item
        }
        if (to == Zone.HOME) {
            home = placeInCell(home, item, index, homeCellCount, s.homeColumns) ?: return false
        } else {
            dock = placeItem(dock, item, index, MAX_DOCK) ?: return false
        }
        update {
            putHome(home)
            putDock(dock)
        }
        return true
    }

    fun remove(zone: Zone, item: Slot) = update {
        if (zone == Zone.HOME) putHome(_settings.value.homeCells.filterValues { it != item })
        else putDock(_settings.value.dock - item)
    }

    /**
     * Undo of a remove: puts [item] back at [index] in [zone] (its old cell, or position in the dock).
     * If that cell has been taken since, it goes to the first free cell. False when there's no room.
     */
    fun restore(zone: Zone, item: Slot, index: Int): Boolean {
        val s = _settings.value
        if (s.contains(zone, item)) return true
        return if (zone == Zone.HOME) {
            val cell = index.takeIf { it >= 0 && it !in s.homeCells }
                ?: firstFreeCell(s.homeCells, s.homeColumns * MAX_HOME_ROWS) ?: return false
            update { putHome(s.homeCells + (cell to item)) }
            true
        } else {
            val next = placeItem(s.dock, item, index.coerceIn(0, s.dock.size), MAX_DOCK) ?: return false
            update { putDock(next) }
            true
        }
    }

    /** Adds [item] to [zone] if it isn't there yet (home: first free cell from the bottom). False when full. */
    fun add(zone: Zone, item: Slot): Boolean {
        val s = _settings.value
        if (s.contains(zone, item)) return true
        return if (zone == Zone.HOME) {
            val cell = firstFreeCell(s.homeCells, s.homeColumns * MAX_HOME_ROWS) ?: return false
            update { putHome(s.homeCells + (cell to item)) }
            true
        } else {
            val next = placeItem(s.dock, item, Int.MAX_VALUE, MAX_DOCK) ?: return false
            update { putDock(next) }
            true
        }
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

    /** Sets every code-gated app at once (Settings → Code screen → Choose apps). */
    fun setGatedPackages(packages: Set<String>) = update { putStringSet(KEY_GATED, packages) }

    /** Sets every hidden app at once. Hidden apps also leave home and the dock (one write). */
    fun setHiddenApps(keys: Set<AppKey>) = update {
        val s = _settings.value
        fun hidden(slot: Slot) = slot is Slot.App && slot.key in keys
        putStringSet(KEY_HIDDEN_APPS, keys.map { it.encode() }.toSet())
        // Only touch a layout that changes: writing it marks it as set up, which would skip the first-run defaults.
        if (s.homeItems.any(::hidden)) putHome(s.homeCells.filterValues { !hidden(it) })
        if (s.dock.any(::hidden)) putDock(s.dock.filterNot(::hidden))
    }

    fun setClock(zoneId: String, label: String) = update {
        putString(KEY_CLOCK_ZONE, zoneId)
        putString(KEY_CLOCK_LABEL, label)
    }

    fun setOnboarded(done: Boolean) = update { putBoolean(KEY_ONBOARDED, done) }

    fun setBackground(bg: Background) = update { putBackground(bg) }

    /** Recents, newest first; before any change it's just the background in use. */
    private fun readRecentBackgrounds(): List<Background> {
        val ids = sp.getString(KEY_RECENT_BACKGROUNDS, null)?.split('|')?.filter { it.isNotEmpty() }.orEmpty()
        if (ids.isEmpty()) return listOf(Background.fromId(sp.getString(KEY_BACKGROUND, null)))
        return ids.map(Background::fromId).distinct().take(MAX_RECENT_BACKGROUNDS)
    }

    /** Sets the background and moves it to the front of the recents. */
    private fun SharedPreferences.Editor.putBackground(bg: Background) {
        putString(KEY_BACKGROUND, bg.id)
        val recent = (listOf(bg) + _settings.value.recentBackgrounds).distinct().take(MAX_RECENT_BACKGROUNDS)
        putString(KEY_RECENT_BACKGROUNDS, recent.joinToString("|") { it.id })
    }

    /** Turning it on picks today's background right away (and marks today as done). */
    fun setDailyBackground(on: Boolean, epochDay: Long, pick: (BackgroundFilter) -> Background) = update {
        putBoolean(KEY_DAILY_BACKGROUND, on)
        if (on) {
            putBackground(pick(_settings.value.dailyFilter))
            putLong(KEY_DAILY_DAY, epochDay)
        }
    }

    /** Category for the daily background; switches to today's pick from it right away. */
    fun setDailyFilter(filter: BackgroundFilter, epochDay: Long, pick: (BackgroundFilter) -> Background) = update {
        putString(KEY_DAILY_FILTER, filter.id)
        if (_settings.value.dailyBackground) {
            putBackground(pick(filter))
            putLong(KEY_DAILY_DAY, epochDay)
        }
    }

    /** "Change every day": moves to [epochDay]'s background once per day. True if it changed. */
    fun applyDailyBackground(epochDay: Long, pick: (BackgroundFilter) -> Background): Boolean {
        if (!_settings.value.dailyBackground || sp.getLong(KEY_DAILY_DAY, Long.MIN_VALUE) == epochDay) return false
        update {
            putBackground(pick(_settings.value.dailyFilter))
            putLong(KEY_DAILY_DAY, epochDay)
        }
        return true
    }

    /** Turning it on forgets what was applied last, so the current background is written again. */
    fun setSetAsWallpaper(on: Boolean) = update {
        putBoolean(KEY_SET_WALLPAPER, on)
        remove(KEY_WALLPAPER_APPLIED)
    }

    /** `id|dark` of the background last written to the phone's wallpaper (not part of LauncherSettings). */
    fun appliedWallpaper(): String? = sp.getString(KEY_WALLPAPER_APPLIED, null)
    fun setAppliedWallpaper(key: String) = sp.edit { putString(KEY_WALLPAPER_APPLIED, key) }

    fun setGlanceCard(index: Int, card: GlanceCard) {
        if (index !in 0 until GLANCE_COUNT) return
        val cards = _settings.value.glanceCards.toMutableList()
        cards[index] = card
        update { putString(KEY_GLANCE, cards.joinToString("|") { it.id }) }
    }

    // Weather cache (not part of LauncherSettings; read directly).
    fun cachedWeather(): Weather? {
        if (!sp.contains(KEY_W_TIME)) return null
        return Weather(
            temperatureC = sp.getFloat(KEY_W_TEMP, 0f).toDouble(),
            code = sp.getInt(KEY_W_CODE, 0),
            fetchedAt = sp.getLong(KEY_W_TIME, 0),
            highC = if (sp.contains(KEY_W_HIGH)) sp.getFloat(KEY_W_HIGH, 0f).toDouble() else null,
            lowC = if (sp.contains(KEY_W_LOW)) sp.getFloat(KEY_W_LOW, 0f).toDouble() else null,
        )
    }

    fun cacheWeather(w: Weather) = sp.edit {
        putFloat(KEY_W_TEMP, w.temperatureC.toFloat())
        putInt(KEY_W_CODE, w.code)
        putLong(KEY_W_TIME, w.fetchedAt)
        if (w.highC != null) putFloat(KEY_W_HIGH, w.highC.toFloat()) else remove(KEY_W_HIGH)
        if (w.lowC != null) putFloat(KEY_W_LOW, w.lowC.toFloat()) else remove(KEY_W_LOW)
    }

    companion object {
        private const val KEY_HOME_CELLS = "home_cells"
        private const val KEY_HOME_ITEMS = "home_items" // v0.5 list, migration only
        private const val KEY_DOCK_ITEMS = "dock_items"
        // Pre-v0.5 layout keys, read only for migration.
        private const val KEY_OLD_ACTIONS = "slots_actions"
        private const val KEY_OLD_DOCK = "slots_dock"
        private const val KEY_OLD_ACTIONS_COUNT = "count_actions"
        private const val KEY_OLD_DOCK_COUNT = "count_dock"
        private const val KEY_OLD_HOME_APPS = "home_apps"
        private const val KEY_HIDDEN_WIDGETS = "hidden_widgets"
        private const val KEY_HIDDEN_APPS = "hidden_apps"
        private const val KEY_GATED = "gated_packages"
        private const val KEY_CLOCK_ZONE = "clock_zone"
        private const val KEY_CLOCK_LABEL = "clock_label"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_BACKGROUND = "background"
        private const val KEY_DAILY_BACKGROUND = "daily_background"
        private const val KEY_RECENT_BACKGROUNDS = "recent_backgrounds"
        private const val KEY_DAILY_FILTER = "daily_background_filter"
        private const val KEY_DAILY_DAY = "daily_background_day"
        private const val KEY_SET_WALLPAPER = "set_as_wallpaper"
        private const val KEY_WALLPAPER_APPLIED = "wallpaper_applied"
        private const val KEY_GLANCE = "glance_cards"
        private const val KEY_AGENDA_VIEW = "agenda_view"
        private const val KEY_WEEK_START = "week_start"
        private const val KEY_TODAY_ROWS = "today_rows"
        private const val KEY_TODAY_ONLY_WITH_EVENTS = "today_only_with_events"
        private const val KEY_CALENDAR = "calendar"
        private const val KEY_SHOW_OTHER_DATE = "show_other_date"
        private const val KEY_SHOW_LABELS = "show_labels"
        private const val KEY_SUGGEST_APPS = "suggest_apps"
        private const val KEY_SHOW_OPENS = "show_opens"
        private const val KEY_SHOW_PACKAGES = "show_package_names"
        private const val KEY_LIMITS = "app_limits"
        private const val KEY_OPENS = "own_opens"
        private const val KEY_OPENS_DAY = "own_opens_day"
        private const val KEY_GOOGLE_WIDGET = "google_widget_id"
        private const val KEY_GOOGLE_BAR = "google_search_bar"
        private const val KEY_HOME_COLUMNS = "home_columns"
        private const val KEY_W_HIGH = "weather_high"
        private const val KEY_W_LOW = "weather_low"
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
