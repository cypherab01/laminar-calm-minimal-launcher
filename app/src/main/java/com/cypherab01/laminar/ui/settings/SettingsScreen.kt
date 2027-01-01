package com.cypherab01.laminar.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.GridView
import androidx.activity.compose.BackHandler
import com.cypherab01.laminar.data.MAX_RECENT_BACKGROUNDS
import com.cypherab01.laminar.data.BackgroundFilter
import com.cypherab01.laminar.ui.theme.CURATED_GENERATED
import com.cypherab01.laminar.ui.theme.galleryFor
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.runtime.LaunchedEffect
import kotlin.random.Random
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.laminar.BuildConfig
import com.cypherab01.laminar.PermissionStatus
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.Background
import com.cypherab01.laminar.data.GENERATED_COUNT
import com.cypherab01.laminar.data.CalendarSystem
import com.cypherab01.laminar.data.AppKey
import com.cypherab01.laminar.data.Agenda
import java.time.DayOfWeek
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.MaterialTheme
import com.cypherab01.laminar.data.AppLimit
import com.cypherab01.laminar.system.LaminarTile
import com.cypherab01.laminar.ui.LimitedAppsPicker
import java.time.LocalDate
import com.cypherab01.laminar.data.GlanceCard
import com.cypherab01.laminar.data.HomeWidget
import com.cypherab01.laminar.data.LauncherSettings
import com.cypherab01.laminar.data.QuickAction
import com.cypherab01.laminar.data.TODAY_ROWS
import com.cypherab01.laminar.data.HOME_COLUMN_CHOICES
import com.cypherab01.laminar.data.Slot
import com.cypherab01.laminar.data.MAX_DOCK
import com.cypherab01.laminar.system.ActionStates
import com.cypherab01.laminar.ui.AppIcon
import com.cypherab01.laminar.ui.CodeGatePicker
import com.cypherab01.laminar.ui.DockAppsPicker
import com.cypherab01.laminar.ui.HiddenAppsPicker
import com.cypherab01.laminar.ui.HomeAppsPicker
import com.cypherab01.laminar.ui.DialogRow
import com.cypherab01.laminar.ui.LaminarDialog
import com.cypherab01.laminar.ui.icon
import com.cypherab01.laminar.ui.setup.PERMISSION_STEPS
import com.cypherab01.laminar.ui.setup.PermissionActions
import com.cypherab01.laminar.ui.theme.LaminarColors
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.ui.theme.glassInset
import com.cypherab01.laminar.ui.theme.LocalInsideGlass
import androidx.compose.runtime.CompositionLocalProvider
import com.cypherab01.laminar.ui.theme.MeshBackground
import com.cypherab01.laminar.ui.theme.palette

/** Time zones offered for the home-screen world clock. */
val WORLD_CLOCKS = listOf(
    "Kathmandu" to "Asia/Kathmandu",
    "New Delhi" to "Asia/Kolkata",
    "Dubai" to "Asia/Dubai",
    "Doha" to "Asia/Qatar",
    "Singapore" to "Asia/Singapore",
    "Tokyo" to "Asia/Tokyo",
    "Sydney" to "Australia/Sydney",
    "London" to "Europe/London",
    "Berlin" to "Europe/Berlin",
    "New York" to "America/New_York",
    "Toronto" to "America/Toronto",
    "San Francisco" to "America/Los_Angeles",
)

/** Laminar's public repository (GPL-3.0). Also in README, the Play listing and PRIVACY.md. */
private const val SOURCE_URL = "https://github.com/cypherab01/laminar-calm-minimal-launcher"

/** Everything Settings can change, so the screen stays a pure function of state. */
class SettingsCallbacks(
    val onSetClock: (zoneId: String, label: String) -> Unit,
    /** Adds a widget button to home (true) or removes it from home and dock (false). */
    val onSetAction: (QuickAction, Boolean) -> Unit,
    val onSetWidget: (HomeWidget, Boolean) -> Unit,
    val onSetBackground: (Background) -> Unit,
    val onSetDailyBackground: (Boolean) -> Unit,
    val onSetDailyFilter: (BackgroundFilter) -> Unit,
    val onSetSetAsWallpaper: (Boolean) -> Unit,
    val onEditGlance: (Int) -> Unit,
    val onSetTodayRows: (Int) -> Unit,
    /** Null = automatic. */
    val onSetWeekStart: (DayOfWeek?) -> Unit,
    val onSetTodayOnlyWithEvents: (Boolean) -> Unit,
    val onSetCalendar: (CalendarSystem) -> Unit,
    val onSetShowOtherDate: (Boolean) -> Unit,
    val onSetShowLabels: (Boolean) -> Unit,
    val onSetGoogleSearchBar: (Boolean) -> Unit,
    /** Search bar look: Google's own widget (true) or Laminar's plain bar. */
    val onSetGoogleStyle: (Boolean) -> Unit,
    val onSetHomeColumns: (Int) -> Unit,
    val onSetSuggestApps: (Boolean) -> Unit,
    val onSetShowOpens: (Boolean) -> Unit,
    val onSetShowPackageNames: (Boolean) -> Unit,
    /** Packages with a daily open limit, out of those the picker offered. */
    val onChooseLimited: (selected: Set<String>, offered: Set<String>) -> Unit,
    /** Opens a day for a package; 0 removes the limit. */
    val onSetLimit: (String, Int) -> Unit,
    val onAddTile: (LaminarTile) -> Unit,
    val onUngate: (String) -> Unit,
    val onSetGated: (Set<String>) -> Unit,
    val onSetHidden: (Set<AppKey>) -> Unit,
    /** Asks for the phone's fingerprint / PIN, then shows the Hidden apps section. */
    val onUnlockHidden: () -> Unit,
    /** Opens an app from the Hidden apps section. */
    val onLaunch: (AppEntry) -> Unit,
    /** Home apps chosen at once (Settings → Home apps). */
    val onChooseHome: (List<Slot.App>) -> Unit,
    val onChooseDock: (List<Slot.App>) -> Unit,
    val onRunSetup: () -> Unit,
    val onClose: () -> Unit,
)

/** iOS-style grouped settings on glass, over the blurred wallpaper. */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    permissions: PermissionStatus,
    /** Every app, hidden ones included. */
    apps: List<AppEntry>,
    /** Without hidden apps: what home and the dock can be filled with. */
    visibleApps: List<AppEntry>,
    /** False: hidden apps aren't named anywhere on this screen. */
    hiddenUnlocked: Boolean,
    opensToday: Map<String, Int>,
    addedTiles: Set<LaminarTile>,
    /** Never offered a limit. */
    dialerPackage: String?,
    actions: PermissionActions,
    callbacks: SettingsCallbacks,
    /** Home cells visible on this screen (limits how many home apps can be chosen). */
    homeCellCount: Int,
) {
    val colors = LocalLaminarColors.current
    var pickingClock by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<String?>(null) }
    // While locked, code-gated apps that are hidden are left out here too, but keep their gate.
    val secretGated = remember(settings.gatedPackages, settings.hiddenApps, visibleApps, hiddenUnlocked) {
        if (hiddenUnlocked) emptySet() else {
            val visible = visibleApps.map { it.packageName }.toSet()
            settings.hiddenApps.map { it.component.packageName }.filter { it in settings.gatedPackages && it !in visible }.toSet()
        }
    }
    val gatedApps = remember(settings.gatedPackages, secretGated, apps) {
        (settings.gatedPackages - secretGated).map { pkg -> pkg to apps.firstOrNull { it.packageName == pkg } }
    }
    val hiddenApps = remember(settings.hiddenApps, apps) { apps.filter { it.key in settings.hiddenApps } }
    // Locked again (screen off, app left): don't bring the picker back on the next unlock.
    LaunchedEffect(hiddenUnlocked) { if (!hiddenUnlocked && picking == "hidden") picking = null }
    val today = LocalDate.now().toEpochDay()
    // Hidden apps aren't named here while locked; their limits stay in force.
    val limitChoices = remember(apps, visibleApps, hiddenUnlocked, dialerPackage) {
        (if (hiddenUnlocked) apps else visibleApps).filter { !it.isSettings && it.packageName != dialerPackage }
            .distinctBy { it.packageName }
    }
    val limitedApps = limitChoices.filter { (settings.appLimits[it.packageName]?.on(today) ?: 0) > 0 }
    var pickingWeekStart by remember { mutableStateOf(false) }
    var editingLimit by remember { mutableStateOf<AppEntry?>(null) }
    val missing = PERMISSION_STEPS.count { !it.granted(permissions) }
    var browsingBackgrounds by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // The gallery replaces the list (one translucent layer at a time); the list keeps its scroll.
    if (browsingBackgrounds) {
        BackHandler { browsingBackgrounds = false }
        BackgroundGallery(settings.background, callbacks.onSetBackground, onBack = { browsingBackgrounds = false })
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.overlayScrim)
            .statusBarsPadding(),
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Settings", color = colors.content, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = callbacks.onClose, modifier = Modifier.glass(colors, CircleShape)) {
                    Icon(Icons.Outlined.Close, "Close", tint = colors.content)
                }
            }
        }

        item {
            val usingWallpaper = settings.background == Background.SYSTEM
            Group("Background", when {
                settings.dailyBackground -> "A new background every day, from all of them or one category. Pick one by hand to keep it until tomorrow."
                usingWallpaper -> "Using your phone's wallpaper. Built-in backgrounds keep the glass look consistent."
                else -> "Surprise me and Change every day draw from 100,000 generated backgrounds; Recent keeps the last $MAX_RECENT_BACKGROUNDS."
            }) {
                RecentBackgrounds(settings.background, settings.recentBackgrounds, callbacks.onSetBackground)
                Divider(colors)
                SettingRow("All backgrounds", "Presets and ${CURATED_GENERATED.size} distinct generated ones",
                    icon = Icons.Outlined.GridView, onClick = { browsingBackgrounds = true }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                Divider(colors)
                SettingRow("Surprise me", null, icon = Icons.Outlined.Shuffle, onClick = {
                    callbacks.onSetBackground(Background.Generated(Random.nextInt(GENERATED_COUNT)))
                })
                Divider(colors)
                SettingRow("Change every day", "A fresh generated background each morning",
                    onClick = { callbacks.onSetDailyBackground(!settings.dailyBackground) }) {
                    GlassSwitch(settings.dailyBackground) { callbacks.onSetDailyBackground(it) }
                }
                if (settings.dailyBackground) {
                    Divider(colors)
                    Text("Pick from", color = colors.content, fontSize = 16.sp,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp))
                    CategoryChips(settings.dailyFilter, callbacks.onSetDailyFilter)
                }
                if (!usingWallpaper || settings.dailyBackground) {
                    Divider(colors)
                    SettingRow("Also set as phone wallpaper",
                        "Lock screen too; phone colours follow",
                        onClick = { callbacks.onSetSetAsWallpaper(!settings.setAsWallpaper) }) {
                        GlassSwitch(settings.setAsWallpaper) { callbacks.onSetSetAsWallpaper(it) }
                    }
                }
            }
        }

        item {
            Group("Home", "Fewer apps per row moves your home apps up and left, in order, to fit. " +
                "Search bar style Google is Google's own widget, with the extra buttons it offers.") {
                val homeCount = settings.homeItems.count { it is Slot.App }
                SettingRow("Home apps", "$homeCount on home", onClick = { picking = "home" }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                Divider(colors)
                SettingRow("Dock apps", "${settings.dock.size} of $MAX_DOCK", onClick = { picking = "dock" }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                Divider(colors)
                Segmented("Apps per row", HOME_COLUMN_CHOICES, settings.homeColumns, onSet = callbacks.onSetHomeColumns)
                Divider(colors)
                SettingRow("App labels", "Names under the icons on home", onClick = {
                    callbacks.onSetShowLabels(!settings.showLabels)
                }) {
                    GlassSwitch(settings.showLabels) { callbacks.onSetShowLabels(it) }
                }
                Divider(colors)
                SettingRow("Google search bar", "Above the dock; opens the Google app", onClick = {
                    callbacks.onSetGoogleSearchBar(!settings.googleSearchBar)
                }) {
                    GlassSwitch(settings.googleSearchBar) { callbacks.onSetGoogleSearchBar(it) }
                }
                if (settings.googleSearchBar) {
                    Divider(colors)
                    Segmented("Search bar style", listOf(false, true), settings.googleWidgetId != 0,
                        { if (it) "Google" else "Plain" }, callbacks.onSetGoogleStyle)
                }
            }
        }

        item {
            Group("App list", if (permissions.usageAccess) "Suggestions are worked out on the phone from when you use what. Apps with a code screen or a daily limit are never suggested."
                else "Allow usage access (Permissions, below) for suggestions and full counts. Until then only opens from Laminar are counted.") {
                SettingRow("Suggested apps", "Your likely next apps, above the list", onClick = {
                    callbacks.onSetSuggestApps(!settings.suggestApps)
                }) { GlassSwitch(settings.suggestApps) { callbacks.onSetSuggestApps(it) } }
                Divider(colors)
                SettingRow("Opens today", "How often and how long, beside each app", onClick = {
                    callbacks.onSetShowOpens(!settings.showOpens)
                }) { GlassSwitch(settings.showOpens) { callbacks.onSetShowOpens(it) } }
                Divider(colors)
                SettingRow("Package names", "Under each app's name", onClick = {
                    callbacks.onSetShowPackageNames(!settings.showPackageNames)
                }) { GlassSwitch(settings.showPackageNames) { callbacks.onSetShowPackageNames(it) } }
            }
        }

        item {
            Group("Quick Settings tiles", "Extra buttons for Android's pull-down panel, next to Flashlight and Wi-Fi.") {
                LaminarTile.entries.forEachIndexed { i, tile ->
                    if (i > 0) Divider(colors)
                    SettingRow(tile.label, null, onClick = { callbacks.onAddTile(tile) }) {
                        if (tile in addedTiles) Icon(Icons.Outlined.CheckCircle, "Added", tint = colors.accent)
                        else Text("Add", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Group("Widget buttons", "Quick toggles that sit on home like apps. Drag them anywhere on home or into the dock.") {
                QuickAction.entries.forEachIndexed { i, action ->
                    if (i > 0) Divider(colors)
                    val item = Slot.Action(action)
                    val placed = item in settings.homeItems || item in settings.dock
                    SettingRow(action.label, null, icon = action.icon(true), onClick = { callbacks.onSetAction(action, !placed) }) {
                        GlassSwitch(placed) { callbacks.onSetAction(action, it) }
                    }
                }
            }
        }

        item {
            Group(
                "Widgets",
                "Date: AD is the international (Gregorian) calendar, BS is Bikram Sambat (Nepali). " +
                    "Today card \"With events\" hides the card when nothing is left on today's calendar.",
            ) {
                HomeWidget.entries.forEachIndexed { i, widget ->
                    if (i > 0) Divider(colors)
                    SettingRow(widget.label, widget.description, onClick = {
                        callbacks.onSetWidget(widget, !settings.shows(widget))
                    }) {
                        GlassSwitch(settings.shows(widget)) { callbacks.onSetWidget(widget, it) }
                    }
                }
                Divider(colors)
                Segmented("Date", CalendarSystem.entries, settings.calendar, { it.label }, callbacks.onSetCalendar)
                if (settings.shows(HomeWidget.DATE)) {
                    // The other calendar, small at the right of the date line (BS date → AD too, and the reverse).
                    val other = if (settings.calendar == CalendarSystem.BS) "AD" else "BS"
                    Divider(colors)
                    SettingRow("Also show $other date", "Small, at the right of the date", onClick = {
                        callbacks.onSetShowOtherDate(!settings.showOtherDate)
                    }) {
                        GlassSwitch(settings.showOtherDate) { callbacks.onSetShowOtherDate(it) }
                    }
                }
                if (settings.shows(HomeWidget.TODAY)) {
                    Divider(colors)
                    Segmented(
                        "Show Today card",
                        listOf(false, true),
                        settings.todayOnlyWithEvents,
                        { if (it) "With events" else "Always" },
                        callbacks.onSetTodayOnlyWithEvents,
                    )
                }
                Divider(colors)
                Segmented("Today card events", TODAY_ROWS, settings.todayRows, onSet = callbacks.onSetTodayRows)
                Divider(colors)
                SettingRow("Week starts on", weekDayName(Agenda.weekStart(settings.weekStart, settings.calendar)) +
                    if (settings.weekStart == null) " · automatic" else "", onClick = { pickingWeekStart = true }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
            }
        }

        item {
            Group("Glance cards", "The three cards at the top of home. You can also hold a card to change it.") {
                settings.glanceCards.forEachIndexed { i, card ->
                    if (i > 0) Divider(colors)
                    SettingRow("Card ${i + 1}", card.label, onClick = { callbacks.onEditGlance(i) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                    }
                }
                if (GlanceCard.WORLD_CLOCK in settings.glanceCards) {
                    Divider(colors)
                    SettingRow("World clock city", settings.clockLabel, onClick = { pickingClock = true }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                    }
                }
            }
        }

        item {
            Group("Permissions", if (missing == 0) "Everything is enabled." else "$missing not enabled yet.") {
                SettingRow("Run setup guide", "Walk through each permission again", onClick = callbacks.onRunSetup) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                PERMISSION_STEPS.forEach { step ->
                    Divider(colors)
                    val granted = step.granted(permissions)
                    SettingRow(step.short, null, icon = step.icon, onClick = step.request(actions)) {
                        if (granted) {
                            Icon(Icons.Outlined.CheckCircle, "Enabled", tint = colors.accent)
                        } else {
                            Text("Allow", color = colors.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Group("Code screen", "Apps that ask for a code before opening from Laminar: a short pause before the rest.") {
                SettingRow("Choose apps", if (gatedApps.isEmpty()) "None yet" else "${gatedApps.size} chosen",
                    onClick = { picking = "gate" }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                gatedApps.forEach { (pkg, app) ->
                    Divider(colors)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (app != null) AppIcon(app, 30.dp) else Spacer(Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(app?.label ?: pkg, color = colors.content, fontSize = 16.sp, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Remove", color = colors.accent, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(Radii.pill).clickable { callbacks.onUngate(pkg) }.padding(8.dp))
                    }
                }
            }
        }

        item {
            Group("Daily open limits", "Once an app's opens are used up, Laminar won't open it until tomorrow. Opens from notifications and recents count too, " +
                "but only Laminar refuses. A lower limit counts now; a higher one, or none, only from tomorrow.") {
                SettingRow("Choose apps", if (limitedApps.isEmpty()) "None yet" else "${limitedApps.size} limited",
                    onClick = { picking = "limits" }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                limitedApps.forEach { app ->
                    Divider(colors)
                    val limit = settings.appLimits.getValue(app.packageName)
                    val later = limit.pendingOn(today)?.let { if (it == 0) " · no limit from tomorrow" else " · $it from tomorrow" }.orEmpty()
                    Row(
                        Modifier.fillMaxWidth().clickable { editingLimit = app }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app, 30.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = colors.content, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${opensToday[app.packageName] ?: 0} opened today$later", color = colors.muted, fontSize = 13.sp)
                        }
                        Text("${limit.on(today)} a day", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Group("Hidden apps", "Kept out of home, the dock, the app list and search. Opens with your phone's fingerprint or PIN " +
                "(if it has a screen lock). Android's own settings and recents still show these apps.") {
                if (!hiddenUnlocked) {
                    SettingRow("Show hidden apps", "Locked", icon = Icons.Outlined.Lock, onClick = callbacks.onUnlockHidden) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                    }
                    return@Group
                }
                SettingRow("Choose apps", if (hiddenApps.isEmpty()) "None yet" else "${hiddenApps.size} hidden. Tap one to open it",
                    onClick = { picking = "hidden" }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
                hiddenApps.forEach { app ->
                    Divider(colors)
                    Row(
                        Modifier.fillMaxWidth().clickable { callbacks.onLaunch(app) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app, 30.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(app.label, color = colors.content, fontSize = 16.sp, modifier = Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Unhide", color = colors.accent, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(Radii.pill)
                                .clickable { callbacks.onSetHidden(settings.hiddenApps - app.key) }.padding(8.dp))
                    }
                }
            }
        }

        item {
            val uri = LocalUriHandler.current
            Group("About", "Laminar is free software under the GPL-3.0 license.") {
                SettingRow("Source code", "Open source on GitHub: read it, report issues, contribute", onClick = {
                    runCatching { uri.openUri(SOURCE_URL) }
                }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.faint)
                }
            }
        }

        item {
            Text(
                "Laminar ${BuildConfig.VERSION_NAME}\nSwipe up for all apps · hold an app and drag it onto home · double-tap to lock · swipe down for notifications",
                color = colors.faint,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            )
        }
    }

    when (picking) {
        "home" -> HomeAppsPicker(settings, visibleApps, homeCellCount,
            onDone = { callbacks.onChooseHome(it); picking = null }, onDismiss = { picking = null })
        "dock" -> DockAppsPicker(settings, visibleApps,
            onDone = { callbacks.onChooseDock(it); picking = null }, onDismiss = { picking = null })
        "gate" -> CodeGatePicker(settings, if (hiddenUnlocked) apps else visibleApps,
            onDone = { callbacks.onSetGated(it + secretGated); picking = null }, onDismiss = { picking = null })
        "limits" -> LimitedAppsPicker(limitedApps.map { it.packageName }.toSet(), limitChoices,
            onDone = { selected, offered -> callbacks.onChooseLimited(selected, offered); picking = null },
            onDismiss = { picking = null })
        "hidden" -> if (hiddenUnlocked) HiddenAppsPicker(settings, apps,
            onDone = { callbacks.onSetHidden(it); picking = null }, onDismiss = { picking = null })
    }

    editingLimit?.let { app ->
        LaminarDialog("${app.label}: opens a day", onDismiss = { editingLimit = null }) {
            (AppLimit.CHOICES + 0).forEach { n ->
                DialogRow(if (n == 0) "No limit (from tomorrow)" else "$n", onClick = {
                    callbacks.onSetLimit(app.packageName, n)
                    editingLimit = null
                })
            }
        }
    }

    if (pickingWeekStart) {
        LaminarDialog("Week starts on", onDismiss = { pickingWeekStart = false }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                (listOf<DayOfWeek?>(null, DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)).forEach { day ->
                    DialogRow(
                        if (day == null) "Automatic (${weekDayName(Agenda.weekStart(null, settings.calendar))})" else weekDayName(day),
                        trailing = if (day == settings.weekStart) {
                            { Icon(Icons.Outlined.Check, "Selected", tint = MaterialTheme.colorScheme.primary) }
                        } else null,
                        onClick = { callbacks.onSetWeekStart(day); pickingWeekStart = false },
                    )
                }
            }
        }
    }

    if (pickingClock) {
        LaminarDialog("World clock", onDismiss = { pickingClock = false }) {
            WORLD_CLOCKS.forEach { (label, zone) ->
                DialogRow(label, onClick = {
                    callbacks.onSetClock(zone, label)
                    pickingClock = false
                })
            }
        }
    }
}

private fun weekDayName(day: DayOfWeek) = day.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)

@Composable
private fun Group(title: String, footer: String?, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalLaminarColors.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title.uppercase(), color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
        CompositionLocalProvider(LocalInsideGlass provides true) {
            Column(Modifier.fillMaxWidth().glass(colors, Radii.card), content = content)
        }
        if (footer != null) {
            Text(footer, color = colors.faint, fontSize = 12.sp, lineHeight = 16.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp))
        }
    }
}

@Composable
private fun Divider(colors: LaminarColors) {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(colors.faint))
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = colors.content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.content, fontSize = 16.sp)
            subtitle?.let { Text(it, color = colors.muted, fontSize = 13.sp) }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalLaminarColors.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = colors.accent,
            checkedThumbColor = androidx.compose.ui.graphics.Color.White,
            checkedBorderColor = colors.accent,
            // Off must read clearly on any glass: a visible tinted track, a solid grey thumb and a
            // real outline (white-on-translucent-white used to vanish on light backgrounds).
            uncheckedTrackColor = colors.content.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
            uncheckedThumbColor = colors.content.copy(alpha = if (colors.isDark) 0.70f else 0.55f),
            uncheckedBorderColor = colors.content.copy(alpha = if (colors.isDark) 0.45f else 0.35f),
        ),
    )
}

/** The last backgrounds used, newest first, in a sideways row of small phone-shaped tiles. */
@Composable
private fun RecentBackgrounds(current: Background, recent: List<Background>, onPick: (Background) -> Unit) {
    val colors = LocalLaminarColors.current
    val state = rememberLazyListState()
    // A new pick moves to the front: show it.
    LaunchedEffect(current) { state.animateScrollToItem(0) }
    Text("RECENT", color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp))
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(recent, key = { it.id }) { bg ->
            BackgroundTile(bg, selected = bg == current, width = 58.dp, modifier = Modifier.animateItem()) { onPick(bg) }
        }
    }
}

/**
 * Full-page gallery (Settings → Background → All backgrounds): colour-family chips over a 3-wide grid of
 * phone-shaped tiles. Presets first, then [CURATED_GENERATED] (only clearly different ones).
 */
@Composable
private fun BackgroundGallery(current: Background, onPick: (Background) -> Unit, onBack: () -> Unit) {
    val colors = LocalLaminarColors.current
    var filter by rememberSaveable { mutableStateOf(BackgroundFilter.ALL) }
    val items = remember(filter) { galleryFor(filter) }
    val gridState = rememberLazyGridState()
    LaunchedEffect(filter) { gridState.scrollToItem(0) }
    Column(Modifier.fillMaxSize().background(colors.overlayScrim).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 22.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.glass(colors, CircleShape)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = colors.content)
            }
            Spacer(Modifier.width(12.dp))
            Text("Backgrounds", color = colors.content, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        CategoryChips(filter) { filter = it }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 6.dp,
                bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items, key = { it.id }) { bg ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BackgroundTile(bg, selected = bg == current, width = null) { onPick(bg) }
                    Spacer(Modifier.height(6.dp))
                    Text(bg.label, color = if (bg == current) colors.content else colors.muted, fontSize = 12.sp,
                        fontWeight = if (bg == current) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

/** Background categories as pills in a sideways row (the gallery's filter, and Change every day's source). */
@Composable
private fun CategoryChips(current: BackgroundFilter, onPick: (BackgroundFilter) -> Unit) {
    val colors = LocalLaminarColors.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(BackgroundFilter.entries) { f ->
            val selected = f == current
            Box(
                Modifier
                    .clip(Radii.pill)
                    .then(if (selected) Modifier.background(colors.selected) else Modifier.glassInset(colors, Radii.pill))
                    .clickable { onPick(f) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(f.label, color = if (selected) colors.onSelected else colors.content,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** A background in a small phone shape (screen proportions), with an accent ring when selected. [width] null = fill. */
@Composable
private fun BackgroundTile(
    bg: Background,
    selected: Boolean,
    width: androidx.compose.ui.unit.Dp?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalLaminarColors.current
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .aspectRatio(TILE_ASPECT)
            .then(if (selected) Modifier.border(2.dp, colors.accent, outer) else Modifier)
            .padding(4.dp)
            .clip(inner)
            .border(0.75.dp, colors.faint, inner)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val palette = remember(bg, colors.isDark) { bg.palette(colors.isDark) }
        if (palette != null) {
            MeshBackground(palette, Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().glassInset(colors, inner), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Wallpaper, bg.label, tint = colors.content, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Width : height of a tile, close to a phone screen. */
private const val TILE_ASPECT = 0.56f



/** iOS-style segmented control. */
@Composable
private fun <T> Segmented(
    title: String,
    options: List<T>,
    current: T,
    label: (T) -> String = { it.toString() },
    onSet: (T) -> Unit,
) {
    val colors = LocalLaminarColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = colors.content, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Row(Modifier.glassInset(colors, Radii.pill).padding(3.dp)) {
            options.forEach { n ->
                val selected = n == current
                Box(
                    Modifier
                        .clip(Radii.pill)
                        .then(if (selected) Modifier.background(colors.selected) else Modifier)
                        .clickable { onSet(n) }
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text(label(n), color = if (selected) colors.onSelected else colors.content,
                        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}
