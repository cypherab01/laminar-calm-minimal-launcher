package com.cypherab01.laminar

import android.app.Application
import android.app.KeyguardManager
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.CalendarSystem
import com.cypherab01.laminar.data.AzRow
import com.cypherab01.laminar.data.buildAzRows
import com.cypherab01.laminar.data.AgendaView
import com.cypherab01.laminar.data.AppKey
import com.cypherab01.laminar.data.AppLimit
import com.cypherab01.laminar.data.AppOpen
import com.cypherab01.laminar.data.AppPredictor
import com.cypherab01.laminar.data.AppRepository
import com.cypherab01.laminar.data.CalendarEvent
import com.cypherab01.laminar.data.CalendarRepository
import com.cypherab01.laminar.data.CalendarState
import com.cypherab01.laminar.data.NewEvent
import com.cypherab01.laminar.data.Background
import com.cypherab01.laminar.data.BackgroundFilter
import com.cypherab01.laminar.data.GlanceCard
import com.cypherab01.laminar.data.HomeWidget
import com.cypherab01.laminar.data.Prefs
import com.cypherab01.laminar.data.QuickAction
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.data.UsageRepository
import com.cypherab01.laminar.data.UsageSummary
import com.cypherab01.laminar.data.WeatherRepository
import com.cypherab01.laminar.data.WeatherState
import com.cypherab01.laminar.system.DeviceStatusRepository
import com.cypherab01.laminar.system.GoogleSearch
import com.cypherab01.laminar.system.GoogleWidget
import com.cypherab01.laminar.system.AddedTiles
import com.cypherab01.laminar.system.LaminarTile
import com.cypherab01.laminar.system.LockAccessibilityService
import com.cypherab01.laminar.system.MediaRepository
import com.cypherab01.laminar.system.QuickActions
import com.cypherab01.laminar.system.WallpaperSync
import com.cypherab01.laminar.ui.theme.dailyBackground
import com.cypherab01.laminar.ui.theme.palette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import com.cypherab01.laminar.system.expandNotificationShade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import com.cypherab01.laminar.system.LaunchOrigin
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PermissionStatus(
    val isDefaultHome: Boolean = false,
    val usageAccess: Boolean = false,
    val calendar: Boolean = false,
    val location: Boolean = false,
    val notificationAccess: Boolean = false,
    val accessibility: Boolean = false,
    val writeSettings: Boolean = false,
)

/** An item just removed from [zone] (home cell or dock position [index]), kept for undo. */
data class RemovedItem(val zone: Zone, val item: Slot, val index: Int, val label: String, val id: Long)

/** What's layered over the home page. Only one at a time. */
enum class Overlay { NONE, SEARCH, SETTINGS }

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext

    val prefs = Prefs(ctx)
    private val appRepo = AppRepository(ctx, viewModelScope)
    private val usageRepo = UsageRepository(ctx)
    private val calendarRepo = CalendarRepository(ctx)
    private val weatherRepo = WeatherRepository(ctx, prefs)
    val mediaRepo = MediaRepository(ctx)
    val googleWidget = GoogleWidget(ctx)
    val quickActions = QuickActions(ctx, onNeedAccessibility = { showAccessibilityDisclosure() })
    val deviceStatusRepo = DeviceStatusRepository(ctx)

    /** Every launchable app, hidden ones included. Lists the user browses use [visibleApps]. */
    val apps: StateFlow<List<AppEntry>> = appRepo.apps
    val settings = prefs.settings

    /** [apps] without the hidden ones: search, the A–Z list and the home/dock pickers. */
    val visibleApps: StateFlow<List<AppEntry>> =
        combine(apps, settings.map { it.hiddenApps }.distinctUntilChanged()) { list, hidden ->
            if (hidden.isEmpty()) list else list.filter { it.key !in hidden }
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val media = mediaRepo.media
    val actionStates = quickActions.states
    val deviceStatus = deviceStatusRepo.status

    /** Apps by key, for resolving dock/action slots. */
    val appsByKey: StateFlow<Map<AppKey, AppEntry>> = apps.map { list ->
        list.associateBy { it.key }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** A–Z rows (letter headers + apps) for the search screen; built off the main thread. */
    val azRows: StateFlow<List<AzRow>> = visibleApps.map(::buildAzRows)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _usage = MutableStateFlow<UsageSummary?>(null)
    val usage = _usage.asStateFlow()

    /** Minutes per package today; used to rank search ties. */
    val usageByPackage: StateFlow<Map<String, Long>> = _usage.map { it?.perPackageMs ?: emptyMap() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _ownOpens = MutableStateFlow(prefs.ownOpens(LocalDate.now().toEpochDay()))

    /**
     * Times each app was opened today, from anywhere (notifications and recents too). Without usage
     * access only Laminar's own launches are known.
     */
    val opensToday: StateFlow<Map<String, Int>> = combine(_usage, _ownOpens) { usage, own ->
        val all = usage?.perPackageOpens.orEmpty()
        (all.keys + own.keys).associateWith { maxOf(all[it] ?: 0, own[it] ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Opens of the days before today, read once a day. */
    private val _history = MutableStateFlow<List<AppOpen>>(emptyList())
    private var historyDay = Long.MIN_VALUE

    /**
     * Likely next apps. Apps with a code screen or a daily limit are never suggested: the point of those is to
     * open them less.
     */
    val suggested: StateFlow<List<AppEntry>> = combine(
        _usage, _history, visibleApps,
        settings.map { Triple(it.suggestApps, it.gatedPackages, it.appLimits.keys) }.distinctUntilChanged(),
    ) { usage, history, visible, (on, gated, limited) ->
        if (!on || usage == null) return@combine emptyList()
        val byPackage = visible.filter { !it.isSettings && !it.isWorkProfile }.groupBy { it.packageName }
        AppPredictor.rank(history + usage.opens, System.currentTimeMillis(), ZoneId.systemDefault()).asSequence()
            .filter { it !in gated && it !in limited }
            .mapNotNull { byPackage[it]?.first() }
            .take(SUGGESTED_COUNT).toList()
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _calendar = MutableStateFlow<CalendarState>(CalendarState.Events(emptyList()))
    val calendar = _calendar.asStateFlow()

    private val _weather = MutableStateFlow(weatherRepo.cached())
    val weather = _weather.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionStatus())
    val permissions = _permissions.asStateFlow()

    private val _overlay = MutableStateFlow(Overlay.NONE)
    val overlay = _overlay.asStateFlow()

    /** Settings → Hidden apps was unlocked; lasts until Settings closes or Laminar leaves the screen. */
    private val _hiddenUnlocked = MutableStateFlow(false)
    val hiddenUnlocked = _hiddenUnlocked.asStateFlow()

    /** Accessibility prominent disclosure dialog is showing (Play policy: shown before the settings page). */
    private val _accessibilityDisclosure = MutableStateFlow(false)
    val accessibilityDisclosure = _accessibilityDisclosure.asStateFlow()

    /** Last item dragged onto Remove, offered for undo for a few seconds (null = no toast). */
    private val _removed = MutableStateFlow<RemovedItem?>(null)
    val removed = _removed.asStateFlow()

    /** "Google app not installed" alert is showing (search bar switched on or tapped without it). */
    private val _googleMissing = MutableStateFlow(false)
    val googleMissing = _googleMissing.asStateFlow()

    /** App whose daily opens are used up, just tapped: an alert says so instead of opening it. */
    private val _blocked = MutableStateFlow<AppEntry?>(null)
    val blocked = _blocked.asStateFlow()
    fun dismissBlocked() { _blocked.value = null }

    /** An app was just opened from Laminar: home plays its "leave" animation behind the opening window. */
    private val _launched = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val launched: SharedFlow<Unit> = _launched.asSharedFlow()

    /** App waiting behind the code screen. */
    private val _gated = MutableStateFlow<AppEntry?>(null)
    val gated = _gated.asStateFlow()

    init {
        // A backup restored on another phone brings an id that means nothing here: back to the plain bar.
        settings.value.googleWidgetId.let { if (it != 0 && !googleWidget.owns(it)) prefs.setGoogleWidgetId(0) }
        viewModelScope.launch { overlay.collect { if (it != Overlay.SETTINGS) lockHidden() } }
        // "Change every day": a new background at midnight while home stays open (resume covers the rest).
        viewModelScope.launch {
            while (true) {
                val now = LocalDateTime.now()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1_000L) + 1_000L)
                applyDailyBackground()
            }
        }
        // Fill the dock and home with the phone's own apps for each role on first run.
        viewModelScope.launch {
            val s = settings.value
            // Only a fresh install gets the new home defaults; an updated install that never
            // changed its home keeps the layout it shows today.
            val freshHome = !s.homeInitialized && !s.onboarded
            if (!s.dockInitialized || freshHome) {
                val loaded = apps.first { it.isNotEmpty() }
                if (!s.dockInitialized) prefs.writeDock(appRepo.defaultDock(loaded))
                if (freshHome) prefs.writeHome(appRepo.defaultHome(loaded, s.homeColumns))
            }
        }
    }

    /** Called on every resume: re-read everything that may have changed while away. */
    fun refresh() {
        applyDailyBackground()
        quickActions.refresh()
        _permissions.value = readPermissions()
        _ownOpens.value = prefs.ownOpens(today())
        viewModelScope.launch {
            _usage.value = withContext(Dispatchers.IO) { usageRepo.today() }
            if (historyDay != today() && usageRepo.hasAccess() && settings.value.suggestApps) {
                historyDay = today()
                _history.value = withContext(Dispatchers.IO) { usageRepo.history() }
            }
        }
        viewModelScope.launch {
            _calendar.value = withContext(Dispatchers.IO) { calendarRepo.upcoming() }
        }
        refreshWeather(force = false)
    }

    fun refreshWeather(force: Boolean) {
        viewModelScope.launch { _weather.value = weatherRepo.refresh(force) }
    }

    private fun readPermissions() = PermissionStatus(
        isDefaultHome = isDefaultHome(),
        usageAccess = usageRepo.hasAccess(),
        calendar = calendarRepo.hasPermission(),
        location = weatherRepo.hasPermission(),
        notificationAccess = mediaRepo.hasAccess(),
        accessibility = LockAccessibilityService.isEnabled(ctx),
        writeSettings = quickActions.canWriteSettings(),
    )

    fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = ctx.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) return roles.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = ctx.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == ctx.packageName
    }

    // --- Navigation -------------------------------------------------------------------------

    fun openSearch() { _overlay.value = Overlay.SEARCH }
    fun openSettings() { _overlay.value = Overlay.SETTINGS }
    fun closeOverlay() { _overlay.value = Overlay.NONE }

    fun showAccessibilityDisclosure() { _accessibilityDisclosure.value = true }
    fun dismissAccessibilityDisclosure() { _accessibilityDisclosure.value = false }

    /** Home button pressed while Laminar is already in front. */
    fun onHomePressed() {
        _gated.value = null
        _overlay.value = Overlay.NONE
    }

    // --- Launching --------------------------------------------------------------------------

    fun launch(app: AppEntry) {
        if (app.isSettings) {
            openSettings()
        } else if (limitReached(app.packageName)) {
            _overlay.value = Overlay.NONE
            LaunchOrigin.clear()
            _blocked.value = app
        } else if (app.packageName in settings.value.gatedPackages) {
            // Search closes (and takes its keyboard with it) just as for a normal launch;
            // the pause screen has its own keypad.
            _overlay.value = Overlay.NONE
            LaunchOrigin.clear() // opens later, from the code screen
            _gated.value = app
        } else {
            launchNow(app)
        }
    }

    fun onGatePassed() {
        val app = _gated.value ?: return
        _gated.value = null
        launchNow(app)
    }

    fun onGateDismissed() { _gated.value = null }

    private fun launchNow(app: AppEntry) {
        if (appRepo.launch(app)) {
            _overlay.value = Overlay.NONE
            _launched.tryEmit(Unit)
            countOpen(app.packageName, app.label)
        }
    }

    private fun limitOf(packageName: String): Int = settings.value.appLimits[packageName]?.on(today()) ?: 0

    private fun limitReached(packageName: String): Boolean {
        val limit = limitOf(packageName)
        return limit > 0 && (opensToday.value[packageName] ?: 0) >= limit
    }

    /** Counts a launch from here; with a limit, a toast says how many are used. */
    private fun countOpen(packageName: String, label: String) {
        val before = opensToday.value[packageName] ?: 0
        val own = prefs.recordOpen(packageName, today())
        _ownOpens.value = own
        val limit = limitOf(packageName)
        if (limit > 0) {
            val used = maxOf(before + 1, own[packageName] ?: 0)
            Toast.makeText(ctx, "$label: $used of $limit opens today", Toast.LENGTH_SHORT).show()
        }
    }

    /** Settings → Daily open limits: [selected] of the [offered] packages have one; new ones start at [AppLimit.DEFAULT]. */
    fun chooseLimited(selected: Set<String>, offered: Set<String>) {
        val limited = settings.value.appLimits.filterValues { it.on(today()) > 0 }.keys
        prefs.setLimits(
            (selected - limited).associateWith { AppLimit.DEFAULT } + ((offered - selected) intersect limited).associateWith { 0 },
            today(),
        )
    }
    fun setLimit(packageName: String, opens: Int) = prefs.setLimits(mapOf(packageName to opens), today())

    /** The phone app is never offered a limit: calls must always be possible. */
    val dialerPackage: String? = ctx.getSystemService(TelecomManager::class.java)?.defaultDialerPackage

    fun launchSlot(slot: Slot) {
        when (slot) {
            is Slot.App -> appsByKey.value[slot.key]?.let(::launch)
            is Slot.Action -> { LaunchOrigin.clear(); quickActions.run(slot.action) }
            Slot.Empty -> Unit
        }
    }

    fun runAction(action: QuickAction) = quickActions.run(action)
    /** True when the screen is being locked (false: Laminar asked for accessibility access instead). */
    fun lockScreen(): Boolean = quickActions.lock()
    fun expandNotifications() = expandNotificationShade(ctx)

    fun appInfo(app: AppEntry) = appRepo.openAppInfo(app)

    /** Android asks for confirmation itself. */
    fun uninstall(app: AppEntry) = appRepo.uninstall(app)

    /** Removes [item] from [zone] and offers undo (a toast with the item's [label]). */
    fun removeWithUndo(zone: Zone, item: Slot, label: String) {
        val s = settings.value
        val index = if (zone == Zone.HOME) {
            s.homeCells.entries.firstOrNull { it.value == item }?.key
        } else {
            s.dock.indexOf(item).takeIf { it >= 0 }
        } ?: return
        prefs.remove(zone, item)
        _removed.value = RemovedItem(zone, item, index, label, System.nanoTime())
    }

    fun undoRemove() {
        val r = _removed.value ?: return
        _removed.value = null
        prefs.restore(r.zone, r.item, r.index)
    }

    /** Hides the undo toast, unless a newer remove replaced [id] meanwhile. */
    fun dismissRemoved(id: Long) {
        if (_removed.value?.id == id) _removed.value = null
    }

    fun usageToday(packageName: String): Long = _usage.value?.perPackageMs?.get(packageName) ?: 0L

    // --- Editing ----------------------------------------------------------------------------

    fun setGated(packageName: String, gated: Boolean) = prefs.setGated(packageName, gated)
    fun setGatedPackages(packages: Set<String>) = prefs.setGatedPackages(packages)
    /**
     * The phone's own "confirm it's you" screen (fingerprint, face, PIN, pattern or password), for a
     * result. Null when the phone has no screen lock, so there's nothing to ask for.
     */
    @Suppress("DEPRECATION") // BiometricPrompt needs API 29+ for the PIN fallback; this covers minSdk 26 too.
    fun confirmOwnerIntent(): Intent? = ctx.getSystemService(KeyguardManager::class.java)
        ?.createConfirmDeviceCredentialIntent("Hidden apps", "Confirm it's you to see them")

    fun unlockHidden() { if (_overlay.value == Overlay.SETTINGS) _hiddenUnlocked.value = true }
    fun lockHidden() { _hiddenUnlocked.value = false }

    fun setHiddenApps(keys: Set<AppKey>) {
        _removed.value = null // an undo could put a now hidden app back on home
        prefs.setHiddenApps(keys)
    }
    fun chooseHomeApps(selected: List<Slot.App>, cellCount: Int) = prefs.chooseHomeApps(selected, cellCount)
    fun chooseDockApps(selected: List<Slot.App>) = prefs.chooseDockApps(selected)
    fun setClock(zoneId: String, label: String) = prefs.setClock(zoneId, label)
    fun setWidgetVisible(widget: HomeWidget, visible: Boolean) = prefs.setWidgetVisible(widget, visible)
    fun setOnboarded(done: Boolean) = prefs.setOnboarded(done)
    fun setBackground(bg: Background) = prefs.setBackground(bg)
    private fun today() = LocalDate.now().toEpochDay()
    private fun applyDailyBackground() = today().let { day -> prefs.applyDailyBackground(day) { dailyBackground(day, it) } }
    fun setDailyBackground(on: Boolean) = today().let { day -> prefs.setDailyBackground(on, day) { dailyBackground(day, it) } }
    fun setDailyFilter(filter: BackgroundFilter) = today().let { day -> prefs.setDailyFilter(filter, day) { dailyBackground(day, it) } }
    fun setSetAsWallpaper(on: Boolean) = prefs.setSetAsWallpaper(on)

    private var wallpaperJob: Job? = null

    /**
     * Writes the current background to the phone's wallpaper when "Also set as phone wallpaper" is on
     * and it isn't there yet (remembered as `id|dark`, so a recreated activity or relaunch doesn't redo it).
     * Waits a moment first so flicking through the picker only writes the one that's kept.
     */
    fun syncWallpaper(dark: Boolean) {
        val s = settings.value
        wallpaperJob?.cancel()
        if (!s.setAsWallpaper) return
        val palette = s.background.palette(dark) ?: return
        val key = "${s.background.id}|$dark"
        if (prefs.appliedWallpaper() == key) return
        wallpaperJob = viewModelScope.launch {
            delay(WALLPAPER_DEBOUNCE_MS)
            if (WallpaperSync.apply(ctx, palette)) prefs.setAppliedWallpaper(key)
        }
    }
    fun setGlanceCard(index: Int, card: GlanceCard) = prefs.setGlanceCard(index, card)
    fun setAgendaView(view: AgendaView) = prefs.setAgendaView(view)
    fun setWeekStart(day: DayOfWeek?) = prefs.setWeekStart(day)
    fun setTodayRows(rows: Int) = prefs.setTodayRows(rows)
    fun setTodayOnlyWithEvents(on: Boolean) = prefs.setTodayOnlyWithEvents(on)
    fun setCalendar(calendar: CalendarSystem) = prefs.setCalendar(calendar)
    fun setShowOtherDate(show: Boolean) = prefs.setShowOtherDate(show)
    fun setSuggestApps(on: Boolean) { prefs.setSuggestApps(on); if (on) refresh() }
    fun setShowOpens(on: Boolean) = prefs.setShowOpens(on)
    fun setShowPackageNames(on: Boolean) = prefs.setShowPackageNames(on)
    val addedTiles = AddedTiles.flow(ctx)
    fun addTile(tile: LaminarTile) = tile.requestAdd(ctx)
    fun setShowLabels(show: Boolean) = prefs.setShowLabels(show)

    /** Switching the bar on without the Google app shows an alert instead, and the switch stays off. */
    fun setGoogleSearchBar(on: Boolean) {
        if (on && !GoogleSearch.isAvailable(ctx)) _googleMissing.value = true else prefs.setGoogleSearchBar(on)
        listenToWidget()
    }

    private var widgetPending = 0
    private var started = false

    /**
     * Search bar style: Laminar's plain bar or Google's own widget. Returns Android's "allow Laminar to
     * show widgets" screen when it must be asked first; its answer goes to [onGoogleWidgetAnswer].
     */
    fun setGoogleStyle(widget: Boolean): Intent? {
        val current = settings.value.googleWidgetId
        if (widget == (current != 0)) return null
        if (!widget) {
            prefs.setGoogleWidgetId(0)
            googleWidget.delete(current)
            listenToWidget()
            return null
        }
        return when (val b = googleWidget.begin()) {
            GoogleWidget.Begin.Unavailable -> { _googleMissing.value = true; null }
            is GoogleWidget.Begin.Ready -> { useWidget(b.id); null }
            is GoogleWidget.Begin.Ask -> { widgetPending = b.id; b.intent }
        }
    }

    fun onGoogleWidgetAnswer(allowed: Boolean) {
        val id = widgetPending
        widgetPending = 0
        if (id != 0 && googleWidget.finish(id, allowed)) useWidget(id)
    }

    private fun useWidget(id: Int) {
        prefs.setGoogleWidgetId(id)
        listenToWidget()
    }

    /** Widget updates only while Laminar is on screen and the widget is in use. */
    fun onScreen(visible: Boolean) {
        started = visible
        listenToWidget()
    }

    private fun listenToWidget() {
        val s = settings.value
        if (started && s.googleSearchBar && s.googleWidgetId != 0) googleWidget.start() else googleWidget.stop()
    }
    fun dismissGoogleMissing() { _googleMissing.value = false }

    fun setHomeColumns(columns: Int) = prefs.setHomeColumns(columns)

    // Home grid + dock layout (apps and widget buttons placed freely).
    /** Places [item] (coming from [from], or from search when null) at cell/position [index] of [to]. */
    fun place(item: Slot, from: Zone?, to: Zone, index: Int, homeCellCount: Int) =
        prefs.place(item, from, to, index, homeCellCount)
    fun remove(zone: Zone, item: Slot) = prefs.remove(zone, item)
    fun add(zone: Zone, item: Slot) = prefs.add(zone, item)

    // --- Glance card targets ----------------------------------------------------------------

    private fun startSafely(intent: Intent): Boolean =
        runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    fun openAlarms() {
        startSafely(Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))
    }

    fun openBattery() {
        if (!startSafely(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))) startSafely(Intent(Settings.ACTION_SETTINGS))
    }

    /** Home search bar tapped. A code-gated Google app goes through the code screen like any other launch. */
    fun openGoogleSearch() {
        val google = apps.value.firstOrNull { it.packageName == GoogleSearch.PACKAGE && !it.isWorkProfile }
        val held = GoogleSearch.PACKAGE in settings.value.gatedPackages || limitReached(GoogleSearch.PACKAGE)
        when {
            google != null && held -> launch(google)
            GoogleSearch.isAvailable(ctx) && GoogleSearch.open(ctx) -> {
                _launched.tryEmit(Unit)
                countOpen(GoogleSearch.PACKAGE, google?.label ?: "Google")
            }
            else -> { LaunchOrigin.clear(); _googleMissing.value = true }
        }
    }

    // --- Calendar ---------------------------------------------------------------------------

    fun openEvent(event: CalendarEvent) = calendarRepo.openEvent(event)
    fun openCalendar() = calendarRepo.openCalendarToday()
    fun addEvent(event: NewEvent) {
        if (!calendarRepo.insert(event)) Toast.makeText(ctx, "No calendar app to add events with", Toast.LENGTH_LONG).show()
    }

    // --- Permission screens -----------------------------------------------------------------

    /**
     * Android 10+: the "Set as default home app" dialog. It must be launched **for a result**
     * (the dialog needs the calling app; a plain startActivity is closed instantly). Null below
     * Android 10 or when the role isn't available: use [homeSettingsIntent].
     */
    fun defaultHomeRoleIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = ctx.getSystemService(RoleManager::class.java) ?: return null
        return if (roles.isRoleAvailable(RoleManager.ROLE_HOME)) roles.createRequestRoleIntent(RoleManager.ROLE_HOME) else null
    }

    /** System "Default home app" settings page: the fallback when the dialog can't be shown. */
    fun homeSettingsIntent() = Intent(Settings.ACTION_HOME_SETTINGS)

    fun usageAccessIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    fun notificationAccessIntent() = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    fun accessibilityIntent() = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    fun writeSettingsIntent() =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}"))

    override fun onCleared() {
        appRepo.close()
        quickActions.close()
        mediaRepo.stop()
        deviceStatusRepo.stop()
    }
}

/** Apps in the app list's Suggested row. */
private const val SUGGESTED_COUNT = 5

/** Quiet time after a background change before it's written to the phone's wallpaper. */
private const val WALLPAPER_DEBOUNCE_MS = 800L
